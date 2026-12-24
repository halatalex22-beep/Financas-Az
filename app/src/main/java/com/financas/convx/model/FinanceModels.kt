package com.financas.convx.model

import androidx.compose.ui.graphics.Color
import com.financas.convx.ui.theme.ConvxColors
import java.text.NumberFormat
import java.util.Locale

enum class FinanceTab(val label: String) {
    ORCAMENTO("Orçamento"),
    DIARIOS("Diários"),
    PARCELAS("Parcelas"),
    INVESTIMENTOS("Invest.")
}

enum class EntryType(val label: String) {
    INCOME("Receita"),
    EXPENSE("Despesa")
}

enum class Category(val label: String, val color: Color) {
    RENDA("Renda", ConvxColors.AccentEmerald),
    MORADIA("Moradia", ConvxColors.AccentBlue),
    ALIMENTACAO("Alimentação", ConvxColors.AccentAmber),
    ASSINATURAS("Assinaturas", ConvxColors.AccentIndigo),
    FACULDADE("Faculdade", Color(0xFF7C3AED)),
    SAUDE("Saúde", Color(0xFF2DD4BF)),
    TRANSPORTE("Transporte", Color(0xFF38BDF8)),
    LAZER("Lazer", Color(0xFFF472B6)),
    OUTROS("Outros", Color(0xFF94A3B8))
}

enum class WalletAccount(val label: String, val color: Color) {
    PIX("Pix", Color(0xFF10B981)),
    NUBANK("Nubank", Color(0xFF9333EA)),
    INTER("Inter", Color(0xFFFF7A00)),
    ITAU("Itaú", Color(0xFFEC7000)),
    MERCADO_PAGO("Mercado Pago", Color(0xFF00B1EA)),
    PICPAY("PicPay", Color(0xFF21C25E)),
    C6("C6 Bank", Color(0xFF64748B)),
    SANTANDER("Santander", Color(0xFFEC0000)),
    BRADESCO("Bradesco", Color(0xFFCC092F)),
    BB("Banco do Brasil", Color(0xFFEAB308)),
    CAIXA("Caixa", Color(0xFF005CA9)),
    BTG("BTG Pactual", Color(0xFF1E3A8A)),
    XP("XP", Color(0xFFF59E0B)),
    DINHEIRO("Dinheiro", Color(0xFF38BDF8)),
    CARTAO("Cartão", Color(0xFF6366F1))
}

data class BudgetEntry(
    val id: String,
    val title: String,
    val category: Category,
    val type: EntryType,
    val amount: Double,
    val isFixed: Boolean,
    val isPending: Boolean = false,
    val monthKey: String = "",
    val wallet: WalletAccount = WalletAccount.PIX,
    val dueDay: Int? = null,
    val notes: String = ""
)

data class DailyExpense(
    val id: String,
    val title: String,
    val day: Int,
    val amount: Double,
    val category: Category,
    val monthKey: String = "",
    val wallet: WalletAccount = WalletAccount.PIX
)

data class InstallmentItem(
    val id: String,
    val title: String,
    val card: String,
    val monthlyAmount: Double,
    val paid: Int,
    val total: Int,
    val color: Color
)

data class InvestmentItem(
    val id: String,
    val name: String,
    val kind: String,
    val invested: Double,
    val current: Double,
    val color: Color
)

data class SavingsGoal(
    val id: String,
    val name: String,
    val targetAmount: Double,
    val savedAmount: Double,
    val color: Color
)

/** Cartão de crédito com ciclo de fatura (fechamento/vencimento) e limite. */
data class CreditCard(
    val id: String,
    val name: String,
    val wallet: WalletAccount,
    val closingDay: Int,
    val dueDay: Int,
    val limit: Double,
    val color: Color
)

/** Gasto dividido com outra pessoa (quem me deve / a quem eu devo). */
data class SplitDebt(
    val id: String,
    val person: String,
    val description: String,
    val amount: Double,
    val theyOweMe: Boolean,
    val settled: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

/** Caixinha compartilhada no Firestore (/sharedGoals/{code}). */
data class SharedGoal(
    val code: String,
    val name: String,
    val targetAmount: Double,
    val savedAmount: Double,
    val ownerId: String,
    val ownerName: String,
    val memberCount: Int
)

data class CapturedTransaction(
    val id: String,
    val title: String,
    val amount: Double,
    val type: EntryType,
    val category: Category,
    val wallet: WalletAccount,
    val sourceBank: String,
    val rawText: String,
    val timestamp: Long = System.currentTimeMillis()
)

fun formatBRL(value: Double, showSign: Boolean = false): String {
    val nf = NumberFormat.getCurrencyInstance(Locale("pt", "BR"))
    val formatted = nf.format(kotlin.math.abs(value))
    return when {
        value < 0 -> "-$formatted"
        showSign && value > 0 -> "+$formatted"
        else -> formatted
    }
}

/**
 * Converte números em formato BR/US ou expressões matemáticas simples (+, -, *, /, x, ×, ÷)
 * ex: "45+12,50" -> 57.5, "180/3" -> 60.0, "1.250,00" -> 1250.0
 */
fun parseAmount(raw: String): Double {
    val cleaned = raw.trim()
        .replace("R$", "")
        .replace(" ", "")
        .replace("×", "*")
        .replace("x", "*")
        .replace("X", "*")
        .replace("÷", "/")
    if (cleaned.isEmpty()) return 0.0

    // Verifica se há operador matemático (exceto sinal negativo no início)
    val hasExpr = cleaned.drop(1).any { it == '+' || it == '-' || it == '*' || it == '/' }
    if (!hasExpr) {
        return parseSingleNumber(cleaned)
    }

    return runCatching {
        evaluateSimpleExpression(cleaned).takeIf { it.isFinite() && it >= 0.0 } ?: 0.0
    }.getOrDefault(0.0)
}

fun hasMathOperator(raw: String): Boolean {
    val s = raw.trim().replace(" ", "")
    return s.length > 2 && s.drop(1).any { it in listOf('+', '-', '*', '/', 'x', 'X', '×', '÷') }
}

private fun parseSingleNumber(token: String): Double {
    val s = token.trim()
    if (s.isEmpty()) return 0.0
    val normalized = when {
        s.contains(",") && s.contains(".") -> s.replace(".", "").replace(",", ".")
        s.contains(",") -> s.replace(",", ".")
        else -> s
    }
    return normalized.toDoubleOrNull() ?: 0.0
}

private fun evaluateSimpleExpression(expr: String): Double {
    // Tokeniza números e operadores (+, -, *, /)
    val numbers = mutableListOf<Double>()
    val ops = mutableListOf<Char>()
    val buf = StringBuilder()

    for (i in expr.indices) {
        val ch = expr[i]
        if ((ch == '+' || ch == '-' || ch == '*' || ch == '/') && buf.isNotEmpty()) {
            numbers.add(parseSingleNumber(buf.toString()))
            buf.clear()
            ops.add(ch)
        } else {
            buf.append(ch)
        }
    }
    if (buf.isNotEmpty()) {
        numbers.add(parseSingleNumber(buf.toString()))
    }
    if (numbers.isEmpty()) return 0.0

    // Primeiro resolve * e /
    var i = 0
    while (i < ops.size && i + 1 < numbers.size) {
        val op = ops[i]
        if (op == '*' || op == '/') {
            val a = numbers[i]
            val b = numbers[i + 1]
            val res = if (op == '*') a * b else if (b != 0.0) a / b else 0.0
            numbers[i] = res
            numbers.removeAt(i + 1)
            ops.removeAt(i)
        } else {
            i++
        }
    }

    // Depois resolve + e -
    var acc = numbers[0]
    for (j in ops.indices) {
        if (j + 1 >= numbers.size) break
        acc = if (ops[j] == '+') acc + numbers[j + 1] else acc - numbers[j + 1]
    }
    return acc
}
