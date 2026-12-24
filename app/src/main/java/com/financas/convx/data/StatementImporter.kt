package com.financas.convx.data

import com.financas.convx.model.*
import com.financas.convx.notifications.BankNotificationParser
import java.util.Calendar
import java.util.UUID
import kotlin.math.abs

object StatementImporter {

    /**
     * Importa extratos bancários nos formatos OFX (Nubank, Inter, Itaú, Bradesco, BB, Santander, Caixa)
     * ou CSV (planilhas e extratos bancários) e converte em BudgetEntry prontos para o Finanças Az.
     */
    fun parseStatement(
        rawContent: String,
        wallet: WalletAccount,
        fallbackYear: Int,
        fallbackMonth: Int
    ): List<BudgetEntry> {
        val trimmed = rawContent.trim()
        if (trimmed.isEmpty()) return emptyList()

        return if (trimmed.contains("<STMTTRN>", ignoreCase = true) || trimmed.contains("<OFX>", ignoreCase = true)) {
            parseOfx(trimmed, wallet, fallbackYear, fallbackMonth)
        } else {
            parseCsv(trimmed, wallet, fallbackYear, fallbackMonth)
        }
    }

    private fun parseOfx(
        raw: String,
        wallet: WalletAccount,
        fallbackYear: Int,
        fallbackMonth: Int
    ): List<BudgetEntry> {
        val blockRegex = Regex("""<STMTTRN>(.*?)</STMTTRN>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
        val results = mutableListOf<BudgetEntry>()

        blockRegex.findAll(raw).forEach { m ->
            val block = m.groupValues[1]
            val amtRaw = extractOfxTag(block, "TRNAMT") ?: return@forEach
            val signedAmount = amtRaw.replace(",", ".").toDoubleOrNull() ?: return@forEach
            if (signedAmount == 0.0) return@forEach

            val memo = extractOfxTag(block, "MEMO")
                ?: extractOfxTag(block, "NAME")
                ?: "Movimentação (${wallet.label})"
            val cleanTitle = memo.replace(Regex("""\s+"""), " ").trim().take(42)

            val dateRaw = extractOfxTag(block, "DTPOSTED").orEmpty()
            val (year, monthZero) = parseOfxDate(dateRaw, fallbackYear, fallbackMonth)
            val type = if (signedAmount > 0) EntryType.INCOME else EntryType.EXPENSE
            val category = BankNotificationParser.inferCategory(cleanTitle, type)

            results.add(
                BudgetEntry(
                    id = UUID.randomUUID().toString(),
                    title = cleanTitle,
                    category = category,
                    type = type,
                    amount = abs(signedAmount),
                    isFixed = false,
                    isPending = false,
                    monthKey = "$year-$monthZero",
                    wallet = wallet
                )
            )
        }
        return results
    }

    private fun extractOfxTag(block: String, tag: String): String? {
        val regex = Regex("""<$tag>([^<\r\n]+)""", RegexOption.IGNORE_CASE)
        return regex.find(block)?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.isNotBlank() }
    }

    private fun parseOfxDate(raw: String, fallbackYear: Int, fallbackMonth: Int): Pair<Int, Int> {
        val digits = raw.filter { it.isDigit() }
        if (digits.length >= 6) {
            val y = digits.substring(0, 4).toIntOrNull()
            val m = digits.substring(4, 6).toIntOrNull()
            if (y != null && y in 2000..2100 && m != null && m in 1..12) {
                return y to (m - 1)
            }
        }
        return fallbackYear to fallbackMonth
    }

    private fun parseCsv(
        raw: String,
        wallet: WalletAccount,
        fallbackYear: Int,
        fallbackMonth: Int
    ): List<BudgetEntry> {
        val lines = raw.lines().map { it.trim() }.filter { it.isNotBlank() }
        if (lines.size < 2) return emptyList()

        val sep = if (lines.first().count { it == ';' } >= lines.first().count { it == ',' }) ';' else ','
        val header = splitCsvLine(lines.first(), sep).map { it.lowercase().trim() }

        val dateIdx = header.indexOfFirst { "data" in it || "date" in it }.takeIf { it >= 0 } ?: 0
        val descIdx = header.indexOfFirst {
            "descr" in it || "title" in it || "titulo" in it || "título" in it ||
                "hist" in it || "estabelecimento" in it || "lancamento" in it || "lançamento" in it
        }.takeIf { it >= 0 } ?: 1
        val valIdx = header.indexOfFirst {
            "valor" in it || "amount" in it || "quantia" in it || "total" in it
        }.takeIf { it >= 0 } ?: (header.size - 1)

        val results = mutableListOf<BudgetEntry>()
        lines.drop(1).forEach { line ->
            val cols = splitCsvLine(line, sep)
            if (cols.size <= maxOf(descIdx, valIdx)) return@forEach

            val rawVal = cols[valIdx].trim()
                .replace("R$", "")
                .replace(" ", "")
            val isNegative = rawVal.startsWith("-") || rawVal.startsWith("(")
            val cleanedNum = rawVal.replace("(", "").replace(")", "").replace("-", "")
            val absVal = parseAmount(cleanedNum)
            if (absVal <= 0.0) return@forEach

            val desc = cols[descIdx].trim().ifBlank { "Lançamento (${wallet.label})" }.take(42)
            val dateCell = cols.getOrNull(dateIdx).orEmpty()
            val (year, monthZero) = parseCsvDate(dateCell, fallbackYear, fallbackMonth)

            // No CSV de faturas (ex: Nubank cartão), valores positivos costumam ser despesas;
            // se houver sinal explícito "-", respeitamos negativo = despesa e positivo = receita.
            val type = if (isNegative) EntryType.EXPENSE else if (rawVal.startsWith("+")) EntryType.INCOME else EntryType.EXPENSE
            val category = BankNotificationParser.inferCategory(desc, type)

            results.add(
                BudgetEntry(
                    id = UUID.randomUUID().toString(),
                    title = desc,
                    category = category,
                    type = type,
                    amount = absVal,
                    isFixed = false,
                    isPending = false,
                    monthKey = "$year-$monthZero",
                    wallet = wallet
                )
            )
        }
        return results
    }

    private fun splitCsvLine(line: String, sep: Char): List<String> {
        val out = mutableListOf<String>()
        val cur = StringBuilder()
        var inQuotes = false
        for (ch in line) {
            when {
                ch == '"' -> inQuotes = !inQuotes
                ch == sep && !inQuotes -> {
                    out.add(cur.toString().trim())
                    cur.clear()
                }
                else -> cur.append(ch)
            }
        }
        out.add(cur.toString().trim())
        return out
    }

    private fun parseCsvDate(raw: String, fallbackYear: Int, fallbackMonth: Int): Pair<Int, Int> {
        // Suporta YYYY-MM-DD ou DD/MM/YYYY
        val iso = Regex("""(\d{4})-(\d{2})-(\d{2})""").find(raw)
        if (iso != null) {
            val y = iso.groupValues[1].toIntOrNull()
            val m = iso.groupValues[2].toIntOrNull()
            if (y != null && m != null && m in 1..12) return y to (m - 1)
        }
        val br = Regex("""(\d{2})/(\d{2})/(\d{4})""").find(raw)
        if (br != null) {
            val m = br.groupValues[2].toIntOrNull()
            val y = br.groupValues[3].toIntOrNull()
            if (y != null && m != null && m in 1..12) return y to (m - 1)
        }
        return fallbackYear to fallbackMonth
    }
}
