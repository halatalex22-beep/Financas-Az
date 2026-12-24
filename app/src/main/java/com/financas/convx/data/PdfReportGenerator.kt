package com.financas.convx.data

import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.financas.convx.model.*
import java.io.OutputStream

object PdfReportGenerator {

    /**
     * Gera um relatório mensal A4 limpo em PDF nativo do Android (sem dependências externas).
     */
    fun generateMonthlyReport(
        output: OutputStream,
        monthLabel: String,
        accountName: String,
        monthEntries: List<BudgetEntry>,
        monthDaily: List<DailyExpense>
    ) {
        val doc = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val margin = 36f

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#11131A")
            textSize = 22f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#5B6275")
            textSize = 11.5f
        }
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#0A84FF")
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#1E2430")
            textSize = 10.5f
        }
        val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#11131A")
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#7A8296")
            textSize = 9.5f
        }
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#E3E7F0")
            strokeWidth = 1f
        }
        val cardBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#F4F6FB")
        }

        val totalIncome = monthEntries.filter { it.type == EntryType.INCOME && !it.isPending }.sumOf { it.amount }
        val dailyTotal = monthDaily.sumOf { it.amount }
        val totalExpense = monthEntries.filter { it.type == EntryType.EXPENSE && !it.isPending }.sumOf { it.amount } + dailyTotal
        val balance = totalIncome - totalExpense

        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var canvas = page.canvas
        var y = 52f

        fun ensureSpace(needed: Float) {
            if (y + needed > pageHeight - 44f) {
                doc.finishPage(page)
                pageNum++
                page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                canvas = page.canvas
                y = 48f
            }
        }

        // Cabeçalho
        canvas.drawText("Finanças Az", margin, y, titlePaint)
        canvas.drawText("Relatório Mensal · $monthLabel · $accountName", margin, y + 18f, subtitlePaint)
        y += 38f

        // Cards de resumo (Entra / Sai / Saldo)
        val cardW = (pageWidth - margin * 2 - 20f) / 3f
        val cards = listOf(
            Triple("ENTRADAS", formatBRL(totalIncome), AndroidColor.parseColor("#10B981")),
            Triple("SAÍDAS", formatBRL(totalExpense), AndroidColor.parseColor("#EF4444")),
            Triple("SALDO", formatBRL(balance), if (balance >= 0) AndroidColor.parseColor("#0A84FF") else AndroidColor.parseColor("#EF4444"))
        )
        cards.forEachIndexed { idx, (lbl, valStr, colorInt) ->
            val left = margin + idx * (cardW + 10f)
            val rect = RectF(left, y, left + cardW, y + 54f)
            canvas.drawRoundRect(rect, 12f, 12f, cardBgPaint)
            canvas.drawText(lbl, left + 12f, y + 19f, mutedPaint)
            val valPaint = Paint(boldPaint).apply {
                color = colorInt
                textSize = 14f
            }
            canvas.drawText(valStr, left + 12f, y + 40f, valPaint)
        }
        y += 76f

        // Resumo por categoria
        val catTotals = mutableMapOf<Category, Double>()
        monthEntries.filter { it.type == EntryType.EXPENSE && !it.isPending }.forEach {
            catTotals[it.category] = (catTotals[it.category] ?: 0.0) + it.amount
        }
        monthDaily.forEach {
            catTotals[it.category] = (catTotals[it.category] ?: 0.0) + it.amount
        }
        if (catTotals.isNotEmpty()) {
            canvas.drawText("GASTOS POR CATEGORIA", margin, y, sectionPaint)
            y += 16f
            catTotals.entries.sortedByDescending { it.value }.forEach { (cat, sum) ->
                ensureSpace(20f)
                canvas.drawText(cat.label, margin, y, bodyPaint)
                val amtStr = formatBRL(sum)
                val tw = boldPaint.measureText(amtStr)
                canvas.drawText(amtStr, pageWidth - margin - tw, y, boldPaint)
                y += 16f
            }
            y += 10f
            canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
            y += 20f
        }

        // Lista de lançamentos do orçamento
        ensureSpace(32f)
        canvas.drawText("LANÇAMENTOS DO ORÇAMENTO (${monthEntries.size})", margin, y, sectionPaint)
        y += 18f
        if (monthEntries.isEmpty()) {
            canvas.drawText("Nenhum lançamento registrado neste mês.", margin, y, mutedPaint)
            y += 20f
        } else {
            monthEntries.forEach { e ->
                ensureSpace(28f)
                val meta = buildString {
                    append(e.category.label)
                    append(" · ")
                    append(e.wallet.label)
                    if (e.isFixed) append(" · FIXO")
                    if (e.isPending) append(" · PENDENTE")
                    if (e.dueDay != null) append(" · Dia ${e.dueDay}")
                }
                canvas.drawText(e.title.take(44), margin, y, boldPaint)
                val amtStr = if (e.isPending) "a lançar" else formatBRL(if (e.type == EntryType.INCOME) e.amount else -e.amount, showSign = true)
                val amtPaint = Paint(boldPaint).apply {
                    color = when {
                        e.isPending -> AndroidColor.parseColor("#F43F5E")
                        e.type == EntryType.INCOME -> AndroidColor.parseColor("#10B981")
                        else -> AndroidColor.parseColor("#11131A")
                    }
                }
                canvas.drawText(amtStr, pageWidth - margin - amtPaint.measureText(amtStr), y, amtPaint)
                y += 12f
                canvas.drawText(meta, margin, y, mutedPaint)
                y += 14f
            }
        }

        // Gastos diários
        if (monthDaily.isNotEmpty()) {
            y += 8f
            ensureSpace(32f)
            canvas.drawText("GASTOS DIÁRIOS (${monthDaily.size})", margin, y, sectionPaint)
            y += 18f
            monthDaily.sortedByDescending { it.day }.forEach { d ->
                ensureSpace(22f)
                canvas.drawText("${d.title.take(40)} (Dia ${d.day} · ${d.wallet.label})", margin, y, bodyPaint)
                val amtStr = formatBRL(-d.amount)
                canvas.drawText(amtStr, pageWidth - margin - boldPaint.measureText(amtStr), y, boldPaint)
                y += 16f
            }
        }

        doc.finishPage(page)
        doc.writeTo(output)
        doc.close()
    }
}
