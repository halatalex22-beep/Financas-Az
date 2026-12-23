package com.financas.convx.model

import androidx.compose.ui.graphics.Color
import com.financas.convx.ui.theme.ConvxColors
import java.text.NumberFormat
import java.util.Locale

enum class FinanceTab(val label: String) {
    ORCAMENTO("Orçamento"),
    DIARIOS("Diários"),
    PARCELAS("Parcelas"),
    INVESTIMENTOS("Investimentos")
}

enum class EntryType { INCOME, EXPENSE }

enum class Category(val label: String, val color: Color) {
    RENDA("Renda", ConvxColors.AccentEmerald),
    MORADIA("Moradia", ConvxColors.AccentBlue),
    ALIMENTACAO("Alimentação", ConvxColors.AccentAmber),
    ASSINATURAS("Assinaturas", ConvxColors.AccentIndigo),
    SAUDE("Saúde", Color(0xFF2DD4BF)),
    LAZER("Lazer", Color(0xFFF472B6))
}

data class BudgetEntry(
    val id: String,
    val title: String,
    val category: Category,
    val type: EntryType,
    val amount: Double,
    val isFixed: Boolean,
    val isPending: Boolean = false
)

data class DailyExpense(
    val id: String,
    val title: String,
    val day: Int,
    val amount: Double,
    val category: Category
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

fun formatBRL(value: Double, showSign: Boolean = false): String {
    val nf = NumberFormat.getCurrencyInstance(Locale("pt", "BR"))
    val formatted = nf.format(kotlin.math.abs(value))
    return when {
        value < 0 -> "-$formatted"
        showSign && value > 0 -> "+$formatted"
        else -> formatted
    }
}

object SampleData {
    val initialEntries = listOf(
        BudgetEntry("e1", "Renda mensal", Category.RENDA, EntryType.INCOME, 0.0, isFixed = true, isPending = true),
        BudgetEntry("e2", "Aluguel + Condomínio", Category.MORADIA, EntryType.EXPENSE, 1016.85, isFixed = true),
        BudgetEntry("e3", "Energia elétrica", Category.MORADIA, EntryType.EXPENSE, 159.06, isFixed = true),
        BudgetEntry("e4", "Mercado do mês", Category.ALIMENTACAO, EntryType.EXPENSE, 642.50, isFixed = false),
        BudgetEntry("e5", "Internet & Celular", Category.ASSINATURAS, EntryType.EXPENSE, 189.90, isFixed = true),
        BudgetEntry("e6", "Academia", Category.SAUDE, EntryType.EXPENSE, 150.00, isFixed = true)
    )

    val initialDaily = listOf(
        DailyExpense("d1", "Café da padaria", day = 2, amount = 10.00, category = Category.ALIMENTACAO)
    )

    val initialInstallments = listOf(
        InstallmentItem("p1", "Notebook Trabalho", "Nubank", 300.00, 4, 12, ConvxColors.AccentBlue),
        InstallmentItem("p2", "Passagem Aérea", "Inter", 240.00, 3, 6, ConvxColors.AccentEmerald),
        InstallmentItem("p3", "Tênis Corrida", "Nubank", 119.98, 1, 5, ConvxColors.AccentIndigo)
    )

    val initialInvestments = listOf(
        InvestmentItem("i1", "Reserva de Emergência", "Tesouro Selic", 12500.00, 13410.50, ConvxColors.AccentEmerald),
        InvestmentItem("i2", "CDB 110% CDI", "Renda Fixa", 5000.00, 5480.20, ConvxColors.AccentBlue),
        InvestmentItem("i3", "FIIs Mensais", "Fundos Imob.", 3200.00, 3345.80, Color(0xFF38BDF8))
    )
}
