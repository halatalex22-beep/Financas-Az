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
    val dueDay: Int? = null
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

fun parseAmount(text: String): Double {
    val cleaned = text.trim()
        .replace("R$", "")
        .replace(" ", "")
        .replace(",", ".")
    return cleaned.toDoubleOrNull() ?: 0.0
}
