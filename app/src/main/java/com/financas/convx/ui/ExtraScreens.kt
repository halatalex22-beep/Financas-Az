package com.financas.convx.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.financas.convx.model.*
import com.financas.convx.ui.components.LiquidGlassButton
import com.financas.convx.ui.components.LiquidGlassSurface
import com.financas.convx.ui.theme.ConvxColors
import java.util.Calendar
import java.util.UUID
import kotlin.math.abs

// =========================================================================
// DETECÇÃO DE ASSINATURAS E MUDANÇAS DE PREÇO
// =========================================================================

data class DetectedSubscription(
    val title: String,
    val latestAmount: Double,
    val previousAmount: Double?,
    val monthCount: Int,
    val latestMonthKey: String,
    val category: Category
) {
    val priceChanged: Boolean
        get() = previousAmount != null && abs(latestAmount - previousAmount) >= 1.0 &&
            abs(latestAmount - previousAmount) / previousAmount.coerceAtLeast(1.0) >= 0.03

    val alertKey: String
        get() = "${title.trim().lowercase()}|${"%.2f".format(latestAmount)}"
}

private fun monthOrder(monthKey: String): Int {
    val parts = monthKey.split("-")
    val y = parts.getOrNull(0)?.toIntOrNull() ?: 0
    val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
    return y * 12 + m
}

/**
 * Detecta assinaturas recorrentes a partir de lançamentos de despesa e gastos diários:
 * - Itens na categoria ASSINATURAS (mesmo com 1 mês), OU
 * - Itens com mesmo título normalizado em >= 2 meses diferentes com valores próximos (±15% ou mudança detectável).
 */
fun detectSubscriptions(
    entries: List<BudgetEntry>,
    daily: List<DailyExpense>
): List<DetectedSubscription> {
    data class Rec(val title: String, val amount: Double, val monthKey: String, val category: Category)

    val all = mutableListOf<Rec>()
    entries.filter { it.type == EntryType.EXPENSE }.forEach {
        all.add(Rec(it.title.trim(), it.amount, it.monthKey, it.category))
    }
    daily.forEach {
        all.add(Rec(it.title.trim(), it.amount, it.monthKey, it.category))
    }

    val grouped = all.filter { it.title.isNotEmpty() }
        .groupBy { it.title.lowercase().replace(Regex("\\s+"), " ") }

    val result = mutableListOf<DetectedSubscription>()
    grouped.forEach { (_, items) ->
        val byMonth = items.groupBy { it.monthKey }
            .mapValues { (_, list) -> list.maxBy { it.amount } }
            .toList()
            .sortedBy { monthOrder(it.first) }

        val latest = byMonth.lastOrNull()?.second ?: return@forEach
        val prev = if (byMonth.size >= 2) byMonth[byMonth.size - 2].second else null
        val isSubCat = latest.category == Category.ASSINATURAS

        val isRecurring = if (byMonth.size >= 2 && prev != null) {
            val maxV = maxOf(latest.amount, prev.amount).coerceAtLeast(1.0)
            val diffPct = abs(latest.amount - prev.amount) / maxV
            // Aceita até ±35% para detectar também reajustes de preço em assinaturas
            isSubCat || diffPct <= 0.35
        } else {
            isSubCat
        }

        if (isRecurring) {
            result.add(
                DetectedSubscription(
                    title = latest.title,
                    latestAmount = latest.amount,
                    previousAmount = prev?.amount,
                    monthCount = byMonth.size,
                    latestMonthKey = latest.monthKey,
                    category = latest.category
                )
            )
        }
    }

    return result.sortedWith(
        compareByDescending<DetectedSubscription> { it.priceChanged }
            .thenByDescending { it.latestAmount }
    )
}

// =========================================================================
// 1. TELA DE FATURAS DE CARTÕES DE CRÉDITO (#7)
// =========================================================================

@Composable
fun CardsScreen(
    cards: List<CreditCard>,
    entries: List<BudgetEntry>,
    daily: List<DailyExpense>,
    installments: List<InstallmentItem>,
    currentYear: Int,
    currentMonth: Int,
    maskMoney: (Double) -> String,
    onSaveCard: (CreditCard) -> Unit,
    onDeleteCard: (CreditCard) -> Unit,
    onBack: () -> Unit
) {
    var showForm by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<CreditCard?>(null) }

    var name by remember { mutableStateOf("") }
    var wallet by remember { mutableStateOf(WalletAccount.NUBANK) }
    var closingDay by remember { mutableStateOf("5") }
    var dueDay by remember { mutableStateOf("12") }
    var limitText by remember { mutableStateOf("") }

    fun openForm(card: CreditCard?) {
        editing = card
        name = card?.name ?: ""
        wallet = card?.wallet ?: WalletAccount.NUBANK
        closingDay = (card?.closingDay ?: 5).toString()
        dueDay = (card?.dueDay ?: 12).toString()
        limitText = card?.limit?.let { if (it > 0) "%.2f".format(it).replace(".", ",") else "" } ?: ""
        showForm = true
    }

    val currentKey = "$currentYear-$currentMonth"
    val nextMonth = if (currentMonth == 11) 0 else currentMonth + 1
    val nextYear = if (currentMonth == 11) currentYear + 1 else currentYear
    val nextKey = "$nextYear-$nextMonth"
    val prevMonth = if (currentMonth == 0) 11 else currentMonth - 1
    val prevYear = if (currentMonth == 0) currentYear - 1 else currentYear
    val prevKey = "$prevYear-$prevMonth"

    val todayCal = remember { Calendar.getInstance() }
    val todayDay = todayCal.get(Calendar.DAY_OF_MONTH)

    fun computeInvoices(card: CreditCard): Pair<Double, Double> {
        // Fatura atual:
        // - Gastos diários do mês anterior após closingDay + gastos diários do mês atual até closingDay
        val dailyCurrent = daily.filter { it.wallet == card.wallet }.sumOf { d ->
            when {
                d.monthKey == prevKey && d.day > card.closingDay -> d.amount
                d.monthKey == currentKey && d.day <= card.closingDay -> d.amount
                else -> 0.0
            }
        }
        // - Gastos diários do mês atual após closingDay vão para a próxima fatura
        val dailyNext = daily.filter { it.wallet == card.wallet }.sumOf { d ->
            when {
                d.monthKey == currentKey && d.day > card.closingDay -> d.amount
                d.monthKey == nextKey && d.day <= card.closingDay -> d.amount
                else -> 0.0
            }
        }
        // - Despesas de orçamento no mês atual e próximo vinculadas à mesma carteira
        val budgetCurrent = entries.filter {
            it.type == EntryType.EXPENSE && it.wallet == card.wallet && it.monthKey == currentKey
        }.sumOf { it.amount }
        val budgetNext = entries.filter {
            it.type == EntryType.EXPENSE && it.wallet == card.wallet && it.monthKey == nextKey
        }.sumOf { it.amount }

        // - Parcelas ativas cujo nome do cartão coincide (ignore case)
        val matchingInst = installments.filter {
            it.paid < it.total && (
                it.card.equals(card.name, ignoreCase = true) ||
                    it.card.equals(card.wallet.label, ignoreCase = true)
                )
        }
        val instCurrent = matchingInst.sumOf { it.monthlyAmount }
        val instNext = matchingInst.filter { it.paid + 1 < it.total }.sumOf { it.monthlyAmount }

        return (dailyCurrent + budgetCurrent + instCurrent) to (dailyNext + budgetNext + instNext)
    }

    FullScreenPage(
        title = "Cartões e Faturas",
        onBack = {
            if (showForm) showForm = false else onBack()
        }
    ) {
        if (showForm) {
            SectionLabel(if (editing == null) "NOVO CARTÃO" else "EDITAR CARTÃO")
            LiquidGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                tintColor = ConvxColors.Surface,
                borderColor = ConvxColors.GlassBorderSubtle,
                contentPadding = PaddingValues(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    GlassTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = "Nome do cartão (ex: Nubank Ultravioleta)"
                    )

                    Text("Carteira vinculada", fontSize = 12.sp, color = ConvxColors.TextSecondary, fontWeight = FontWeight.SemiBold)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        WalletAccount.entries.forEach { w ->
                            val sel = wallet == w
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (sel) w.color.copy(alpha = 0.22f) else ConvxColors.Surface)
                                    .border(
                                        1.dp,
                                        if (sel) w.color else ConvxColors.GlassBorderSubtle,
                                        CircleShape
                                    )
                                    .clickable { wallet = w }
                                    .padding(horizontal = 12.dp, vertical = 7.dp)
                            ) {
                                Text(
                                    text = w.label,
                                    fontSize = 12.sp,
                                    fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                    color = if (sel) w.color else ConvxColors.TextSecondary
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GlassTextField(
                            value = closingDay,
                            onValueChange = { closingDay = it.filter(Char::isDigit).take(2) },
                            label = "Dia fechamento",
                            keyboardType = KeyboardType.Number,
                            modifier = Modifier.weight(1f)
                        )
                        GlassTextField(
                            value = dueDay,
                            onValueChange = { dueDay = it.filter(Char::isDigit).take(2) },
                            label = "Dia vencimento",
                            keyboardType = KeyboardType.Number,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    GlassTextField(
                        value = limitText,
                        onValueChange = { limitText = it },
                        label = "Limite total (R$)",
                        keyboardType = KeyboardType.Decimal
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        LiquidGlassButton(
                            onClick = { showForm = false },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Cancelar", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = ConvxColors.TextSecondary)
                        }
                        LiquidGlassButton(
                            onClick = {
                                val cleanName = name.trim().ifBlank { wallet.label }
                                val cDay = (closingDay.toIntOrNull() ?: 5).coerceIn(1, 31)
                                val dDay = (dueDay.toIntOrNull() ?: 12).coerceIn(1, 31)
                                val lim = limitText.replace(".", "").replace(",", ".").toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                                onSaveCard(
                                    CreditCard(
                                        id = editing?.id ?: UUID.randomUUID().toString(),
                                        name = cleanName,
                                        wallet = wallet,
                                        closingDay = cDay,
                                        dueDay = dDay,
                                        limit = lim,
                                        color = wallet.color
                                    )
                                )
                                showForm = false
                            },
                            isActive = true,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Salvar cartão", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = ConvxColors.ActiveText)
                        }
                    }
                }
            }
        } else {
            val totalCurrent = cards.sumOf { computeInvoices(it).first }
            val totalNext = cards.sumOf { computeInvoices(it).second }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatMiniCard(
                    label = "Fatura atual (${MONTH_SHORT[currentMonth]})",
                    value = maskMoney(totalCurrent),
                    accent = ConvxColors.AccentCoral,
                    modifier = Modifier.weight(1f)
                )
                StatMiniCard(
                    label = "Próxima (${MONTH_SHORT[nextMonth]})",
                    value = maskMoney(totalNext),
                    accent = ConvxColors.AccentAmber,
                    modifier = Modifier.weight(1f)
                )
            }

            LiquidGlassButton(
                onClick = { openForm(null) },
                isActive = true,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("+ Adicionar cartão de crédito", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = ConvxColors.ActiveText)
            }

            if (cards.isEmpty()) {
                EmptyStateCard(
                    title = "Nenhum cartão cadastrado",
                    message = "Adicione seus cartões com dia de fechamento, vencimento e limite para acompanhar a fatura atual e a próxima automaticamente."
                )
            } else {
                SectionLabel("SEUS CARTÕES (${cards.size})")
                cards.forEach { card ->
                    val (currInv, nextInv) = computeInvoices(card)
                    val usedTotal = currInv + nextInv
                    val available = (card.limit - usedTotal).coerceAtLeast(0.0)
                    val usageFrac = if (card.limit > 0) (usedTotal / card.limit).toFloat().coerceIn(0f, 1f) else 0f
                    val daysToDue = if (card.dueDay >= todayDay) card.dueDay - todayDay else (30 - todayDay + card.dueDay)

                    LiquidGlassSurface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        tintColor = ConvxColors.Surface,
                        borderColor = card.color.copy(alpha = 0.35f),
                        contentPadding = PaddingValues(16.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .background(card.color, CircleShape)
                                    )
                                    Column {
                                        Text(card.name, fontSize = 15.5.sp, fontWeight = FontWeight.Bold, color = ConvxColors.TextPrimary)
                                        Text(
                                            "${card.wallet.label} · Fecha dia ${card.closingDay} · Vence dia ${card.dueDay} (em ${daysToDue}d)",
                                            fontSize = 11.5.sp,
                                            color = ConvxColors.TextMuted
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("Fatura atual", fontSize = 11.sp, color = ConvxColors.TextMuted)
                                    Text(maskMoney(currInv), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = ConvxColors.TextPrimary)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("Próxima fatura", fontSize = 11.sp, color = ConvxColors.TextMuted)
                                    Text(maskMoney(nextInv), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = ConvxColors.AccentAmber)
                                }
                            }

                            if (card.limit > 0) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(7.dp)
                                            .clip(CircleShape)
                                            .background(ConvxColors.GlassBorderSubtle)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(usageFrac)
                                                .fillMaxHeight()
                                                .clip(CircleShape)
                                                .background(if (usageFrac > 0.85f) ConvxColors.AccentCoral else card.color)
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            "Limite disponível: ${maskMoney(available)}",
                                            fontSize = 11.5.sp,
                                            color = ConvxColors.AccentEmerald,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            "Total: ${maskMoney(card.limit)}",
                                            fontSize = 11.5.sp,
                                            color = ConvxColors.TextMuted
                                        )
                                    }
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                LiquidGlassButton(
                                    onClick = { openForm(card) },
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(vertical = 8.dp)
                                ) {
                                    Text("Editar", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = ConvxColors.TextPrimary)
                                }
                                LiquidGlassButton(
                                    onClick = { onDeleteCard(card) },
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(vertical = 8.dp)
                                ) {
                                    Text("Remover", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = ConvxColors.AccentCoral)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// 2. TELA DE DIVIDIR GASTOS (#8)
// =========================================================================

@Composable
fun SplitsScreen(
    splits: List<SplitDebt>,
    maskMoney: (Double) -> String,
    onAddSplit: (SplitDebt) -> Unit,
    onToggleSettled: (SplitDebt) -> Unit,
    onDeleteSplit: (SplitDebt) -> Unit,
    onBack: () -> Unit
) {
    var person by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var theyOweMe by remember { mutableStateOf(true) }
    var showSettled by remember { mutableStateOf(false) }

    val toReceive = splits.filter { it.theyOweMe && !it.settled }.sumOf { it.amount }
    val toPay = splits.filter { !it.theyOweMe && !it.settled }.sumOf { it.amount }
    val visibleList = splits.filter { if (showSettled) true else !it.settled }
        .sortedWith(compareBy<SplitDebt> { it.settled }.thenByDescending { it.createdAt })

    FullScreenPage(
        title = "Dividir Gastos",
        onBack = onBack
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatMiniCard(
                label = "A receber",
                value = maskMoney(toReceive),
                accent = ConvxColors.AccentEmerald,
                modifier = Modifier.weight(1f)
            )
            StatMiniCard(
                label = "A pagar",
                value = maskMoney(toPay),
                accent = ConvxColors.AccentCoral,
                modifier = Modifier.weight(1f)
            )
        }

        SectionLabel("NOVO ACERTO")
        LiquidGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            tintColor = ConvxColors.Surface,
            borderColor = ConvxColors.GlassBorderSubtle,
            contentPadding = PaddingValues(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LiquidGlassButton(
                        onClick = { theyOweMe = true },
                        isActive = theyOweMe,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = 10.dp)
                    ) {
                        Text(
                            "Me devem",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (theyOweMe) ConvxColors.ActiveText else ConvxColors.TextSecondary
                        )
                    }
                    LiquidGlassButton(
                        onClick = { theyOweMe = false },
                        isActive = !theyOweMe,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = 10.dp)
                    ) {
                        Text(
                            "Eu devo",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (!theyOweMe) ConvxColors.ActiveText else ConvxColors.TextSecondary
                        )
                    }
                }

                GlassTextField(
                    value = person,
                    onValueChange = { person = it },
                    label = "Pessoa (ex: João, Maria)"
                )
                GlassTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = "Descrição (ex: Jantar, Uber, Viagem)"
                )
                GlassTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = "Valor (R$)",
                    keyboardType = KeyboardType.Decimal
                )

                LiquidGlassButton(
                    onClick = {
                        val p = person.trim()
                        val v = amountText.replace(".", "").replace(",", ".").toDoubleOrNull() ?: 0.0
                        if (p.isNotEmpty() && v > 0.0) {
                            onAddSplit(
                                SplitDebt(
                                    id = UUID.randomUUID().toString(),
                                    person = p,
                                    description = description.trim().ifBlank { "Acerto" },
                                    amount = v,
                                    theyOweMe = theyOweMe
                                )
                            )
                            person = ""
                            description = ""
                            amountText = ""
                        }
                    },
                    isActive = true,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Adicionar acerto", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = ConvxColors.ActiveText)
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionLabel("PENDÊNCIAS (${visibleList.size})")
            Text(
                text = if (showSettled) "Ocultar pagos" else "Mostrar pagos",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = ConvxColors.Accent,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable { showSettled = !showSettled }
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }

        if (visibleList.isEmpty()) {
            EmptyStateCard(
                title = "Tudo acertado",
                message = "Nenhum gasto dividido pendente no momento."
            )
        } else {
            visibleList.forEach { item ->
                val accent = if (item.theyOweMe) ConvxColors.AccentEmerald else ConvxColors.AccentCoral
                LiquidGlassSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    tintColor = ConvxColors.Surface,
                    borderColor = ConvxColors.GlassBorderSubtle,
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.person,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (item.settled) ConvxColors.TextMuted else ConvxColors.TextPrimary,
                                    textDecoration = if (item.settled) TextDecoration.LineThrough else TextDecoration.None
                                )
                                Text(
                                    text = "${if (item.theyOweMe) "Te deve" else "Você deve"} · ${item.description}",
                                    fontSize = 12.sp,
                                    color = ConvxColors.TextSecondary
                                )
                            }
                            Text(
                                text = maskMoney(item.amount),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (item.settled) ConvxColors.TextMuted else accent
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            LiquidGlassButton(
                                onClick = { onToggleSettled(item) },
                                isActive = !item.settled,
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(vertical = 8.dp)
                            ) {
                                Text(
                                    if (item.settled) "Reabrir" else "Marcar como pago ✓",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (!item.settled) ConvxColors.ActiveText else ConvxColors.TextPrimary
                                )
                            }
                            LiquidGlassButton(
                                onClick = { onDeleteSplit(item) },
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text("Excluir", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = ConvxColors.AccentCoral)
                            }
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// 3. TELA DE RELATÓRIO ANUAL & ASSINATURAS (#5 e #6)
// =========================================================================

@Composable
fun InsightsScreen(
    entries: List<BudgetEntry>,
    daily: List<DailyExpense>,
    initialYear: Int,
    maskMoney: (Double) -> String,
    onBack: () -> Unit
) {
    var selectedYear by remember { mutableIntStateOf(initialYear) }

    // 12 meses: (income, expense)
    val monthlyTotals = remember(entries, daily, selectedYear) {
        (0..11).map { m ->
            val key = "$selectedYear-$m"
            val inc = entries.filter { it.monthKey == key && it.type == EntryType.INCOME && !it.isPending }
                .sumOf { it.amount }
            val exp = entries.filter { it.monthKey == key && it.type == EntryType.EXPENSE && !it.isPending }
                .sumOf { it.amount } + daily.filter { it.monthKey == key }.sumOf { it.amount }
            inc to exp
        }
    }

    val yearIncome = monthlyTotals.sumOf { it.first }
    val yearExpense = monthlyTotals.sumOf { it.second }
    val activeMonths = monthlyTotals.count { it.first > 0.0 || it.second > 0.0 }.coerceAtLeast(1)

    // Top 5 despesas do ano
    val topExpenses = remember(entries, daily, selectedYear) {
        val list = mutableListOf<Triple<String, Category, Double>>()
        entries.filter { it.monthKey.startsWith("$selectedYear-") && it.type == EntryType.EXPENSE }
            .forEach { list.add(Triple(it.title, it.category, it.amount)) }
        daily.filter { it.monthKey.startsWith("$selectedYear-") }
            .forEach { list.add(Triple(it.title, it.category, it.amount)) }
        list.sortedByDescending { it.third }.take(5)
    }

    // Média mensal por categoria
    val categoryAverages = remember(entries, daily, selectedYear, activeMonths) {
        val map = mutableMapOf<Category, Double>()
        entries.filter { it.monthKey.startsWith("$selectedYear-") && it.type == EntryType.EXPENSE }
            .forEach { map[it.category] = (map[it.category] ?: 0.0) + it.amount }
        daily.filter { it.monthKey.startsWith("$selectedYear-") }
            .forEach { map[it.category] = (map[it.category] ?: 0.0) + it.amount }
        map.entries
            .map { it.key to (it.value / activeMonths) }
            .sortedByDescending { it.second }
    }

    // Assinaturas detectadas
    val subscriptions = remember(entries, daily) { detectSubscriptions(entries, daily) }
    val monthlySubsTotal = subscriptions.sumOf { it.latestAmount }

    FullScreenPage(
        title = "Anual e Assinaturas",
        onBack = onBack
    ) {
        // Seletor de ano
        LiquidGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            tintColor = ConvxColors.Surface,
            borderColor = ConvxColors.GlassBorderSubtle,
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LiquidGlassButton(
                    onClick = { selectedYear-- },
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text("‹", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = ConvxColors.TextPrimary)
                }
                Text(
                    text = "Resumo de $selectedYear",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = ConvxColors.TextPrimary
                )
                LiquidGlassButton(
                    onClick = { selectedYear++ },
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text("›", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = ConvxColors.TextPrimary)
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatMiniCard(
                label = "Entradas ($selectedYear)",
                value = maskMoney(yearIncome),
                accent = ConvxColors.AccentEmerald,
                modifier = Modifier.weight(1f)
            )
            StatMiniCard(
                label = "Saídas ($selectedYear)",
                value = maskMoney(yearExpense),
                accent = ConvxColors.AccentCoral,
                modifier = Modifier.weight(1f)
            )
        }

        // Gráfico 12 meses (Entradas x Saídas)
        SectionLabel("EVOLUÇÃO MENSAL (12 MESES)")
        LiquidGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            tintColor = ConvxColors.Surface,
            borderColor = ConvxColors.GlassBorderSubtle,
            contentPadding = PaddingValues(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val maxVal = monthlyTotals.maxOfOrNull { maxOf(it.first, it.second) }?.coerceAtLeast(1.0) ?: 1.0
                val incColor = ConvxColors.AccentEmerald
                val expColor = ConvxColors.AccentCoral
                val trackColor = ConvxColors.GlassBorderSubtle

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                ) {
                    val colW = size.width / 12f
                    val barW = (colW * 0.32f).coerceAtLeast(4f)
                    val gap = 2f
                    val chartH = size.height - 6f

                    monthlyTotals.forEachIndexed { idx, (inc, exp) ->
                        val cx = idx * colW + colW * 0.5f
                        // Fundo sutil
                        drawRoundRect(
                            color = trackColor.copy(alpha = 0.25f),
                            topLeft = Offset(cx - barW - gap * 0.5f, 0f),
                            size = Size(barW * 2 + gap, chartH),
                            cornerRadius = CornerRadius(6f, 6f)
                        )
                        val incH = ((inc / maxVal).toFloat() * chartH).coerceAtLeast(if (inc > 0) 4f else 0f)
                        val expH = ((exp / maxVal).toFloat() * chartH).coerceAtLeast(if (exp > 0) 4f else 0f)
                        if (incH > 0f) {
                            drawRoundRect(
                                color = incColor,
                                topLeft = Offset(cx - barW - gap * 0.5f, chartH - incH),
                                size = Size(barW, incH),
                                cornerRadius = CornerRadius(4f, 4f)
                            )
                        }
                        if (expH > 0f) {
                            drawRoundRect(
                                color = expColor,
                                topLeft = Offset(cx + gap * 0.5f, chartH - expH),
                                size = Size(barW, expH),
                                cornerRadius = CornerRadius(4f, 4f)
                            )
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth()) {
                    MONTH_SHORT.forEach { m ->
                        Text(
                            text = m.take(1),
                            fontSize = 10.sp,
                            color = ConvxColors.TextMuted,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("● Entradas", fontSize = 11.sp, color = ConvxColors.AccentEmerald, fontWeight = FontWeight.SemiBold)
                    Text(
                        "Saldo anual: ${maskMoney(yearIncome - yearExpense)}",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (yearIncome >= yearExpense) ConvxColors.AccentEmerald else ConvxColors.AccentCoral
                    )
                    Text("● Saídas", fontSize = 11.sp, color = ConvxColors.AccentCoral, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // Top 5 maiores gastos
        SectionLabel("TOP 5 MAIORES GASTOS DE $selectedYear")
        if (topExpenses.isEmpty()) {
            EmptyStateCard("Sem despesas em $selectedYear", "Lance despesas para ver o ranking do ano.")
        } else {
            LiquidGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                tintColor = ConvxColors.Surface,
                borderColor = ConvxColors.GlassBorderSubtle,
                contentPadding = PaddingValues(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    topExpenses.forEachIndexed { idx, (title, cat, amount) ->
                        if (idx > 0) HorizontalDivider(color = ConvxColors.GlassBorderSubtle)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("#${idx + 1}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = ConvxColors.Accent)
                                Column {
                                    Text(title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = ConvxColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(cat.label, fontSize = 11.sp, color = cat.color)
                                }
                            }
                            Text(maskMoney(amount), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = ConvxColors.AccentCoral)
                        }
                    }
                }
            }
        }

        // Média mensal por categoria
        if (categoryAverages.isNotEmpty()) {
            SectionLabel("MÉDIA MENSAL POR CATEGORIA ($activeMonths MÊS/ES)")
            LiquidGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                tintColor = ConvxColors.Surface,
                borderColor = ConvxColors.GlassBorderSubtle,
                contentPadding = PaddingValues(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val maxAvg = categoryAverages.first().second.coerceAtLeast(1.0)
                    categoryAverages.forEach { (cat, avg) ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(cat.label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = ConvxColors.TextPrimary)
                                Text("${maskMoney(avg)}/mês", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = cat.color)
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(CircleShape)
                                    .background(ConvxColors.GlassBorderSubtle)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth((avg / maxAvg).toFloat().coerceIn(0.05f, 1f))
                                        .fillMaxHeight()
                                        .clip(CircleShape)
                                        .background(cat.color)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Assinaturas detectadas
        SectionLabel("ASSINATURAS DETECTADAS (${subscriptions.size})")
        if (subscriptions.isEmpty()) {
            EmptyStateCard(
                title = "Nenhuma assinatura detectada",
                message = "Gastos que se repetem em 2+ meses com valor parecido ou na categoria Assinaturas aparecem aqui automaticamente."
            )
        } else {
            LiquidGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                tintColor = ConvxColors.Surface,
                borderColor = ConvxColors.GlassBorderSubtle,
                contentPadding = PaddingValues(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Total estimado/mês", fontSize = 12.sp, color = ConvxColors.TextMuted)
                        Text(maskMoney(monthlySubsTotal), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = ConvxColors.AccentIndigo)
                    }
                    HorizontalDivider(color = ConvxColors.GlassBorderSubtle)
                    subscriptions.forEachIndexed { idx, sub ->
                        if (idx > 0) HorizontalDivider(color = ConvxColors.GlassBorderSubtle)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(sub.title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = ConvxColors.TextPrimary)
                                Text(
                                    text = if (sub.priceChanged && sub.previousAmount != null) {
                                        val diff = sub.latestAmount - sub.previousAmount
                                        val arrow = if (diff > 0) "subiu" else "baixou"
                                        "Valor $arrow de ${maskMoney(sub.previousAmount)} · ${sub.monthCount} mês(es)"
                                    } else {
                                        "${sub.category.label} · ${sub.monthCount} mês(es)"
                                    },
                                    fontSize = 11.5.sp,
                                    color = if (sub.priceChanged) ConvxColors.AccentAmber else ConvxColors.TextMuted
                                )
                            }
                            Text(maskMoney(sub.latestAmount), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = ConvxColors.TextPrimary)
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// 4. TELA DE METAS COMPARTILHADAS NO FIREBASE (#9)
// =========================================================================

@Composable
fun SharedGoalsScreen(
    isSignedIn: Boolean,
    currentUid: String?,
    goals: List<SharedGoal>,
    isLoading: Boolean,
    maskMoney: (Double) -> String,
    onSignInClick: () -> Unit,
    onRefresh: () -> Unit,
    onCreateGoal: (name: String, target: Double) -> Unit,
    onJoinGoal: (code: String) -> Unit,
    onContribute: (goal: SharedGoal, addAmount: Double) -> Unit,
    onDeleteGoal: (goal: SharedGoal) -> Unit,
    onShowToast: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var newName by remember { mutableStateOf("") }
    var newTarget by remember { mutableStateOf("") }
    var joinCode by remember { mutableStateOf("") }
    var contribAmounts by remember { mutableStateOf<Map<String, String>>(emptyMap()) }

    LaunchedEffect(isSignedIn) {
        if (isSignedIn) onRefresh()
    }

    FullScreenPage(
        title = "Metas Compartilhadas",
        onBack = onBack
    ) {
        if (!isSignedIn) {
            LiquidGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                tintColor = ConvxColors.Surface,
                borderColor = ConvxColors.GlassBorderSubtle,
                contentPadding = PaddingValues(20.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "Conecte com Google para compartilhar metas",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = ConvxColors.TextPrimary,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        "Crie uma meta em conjunto com família ou amigos usando um código de convite exclusivo protegido no Firebase.",
                        fontSize = 13.sp,
                        color = ConvxColors.TextSecondary,
                        textAlign = TextAlign.Center
                    )
                    LiquidGlassButton(
                        onClick = onSignInClick,
                        isActive = true,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Continuar com Google", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = ConvxColors.ActiveText)
                    }
                }
            }
            return@FullScreenPage
        }

        // Criar nova meta compartilhada
        SectionLabel("CRIAR META EM CONJUNTO")
        LiquidGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            tintColor = ConvxColors.Surface,
            borderColor = ConvxColors.GlassBorderSubtle,
            contentPadding = PaddingValues(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = "Nome da meta (ex: Viagem em casal)"
                )
                GlassTextField(
                    value = newTarget,
                    onValueChange = { newTarget = it },
                    label = "Valor objetivo (R$)",
                    keyboardType = KeyboardType.Decimal
                )
                LiquidGlassButton(
                    onClick = {
                        val v = newTarget.replace(".", "").replace(",", ".").toDoubleOrNull() ?: 0.0
                        if (newName.trim().isNotEmpty() && v > 0.0) {
                            onCreateGoal(newName.trim(), v)
                            newName = ""
                            newTarget = ""
                        } else {
                            onShowToast("Informe o nome e um valor válido.")
                        }
                    },
                    isActive = true,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        if (isLoading) "Processando..." else "Criar meta e gerar código",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = ConvxColors.ActiveText
                    )
                }
            }
        }

        // Entrar por código
        SectionLabel("ENTRAR COM CÓDIGO DE CONVITE")
        LiquidGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            tintColor = ConvxColors.Surface,
            borderColor = ConvxColors.GlassBorderSubtle,
            contentPadding = PaddingValues(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GlassTextField(
                    value = joinCode,
                    onValueChange = { joinCode = it.uppercase().take(12) },
                    label = "Código (ex: A7K9P2QX)",
                    modifier = Modifier.weight(1f)
                )
                LiquidGlassButton(
                    onClick = {
                        if (joinCode.trim().length >= 6) {
                            onJoinGoal(joinCode.trim())
                            joinCode = ""
                        } else {
                            onShowToast("Digite o código de convite completo.")
                        }
                    },
                    isActive = true,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Text("Entrar", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = ConvxColors.ActiveText)
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionLabel("MINHAS METAS COMPARTILHADAS (${goals.size})")
            Text(
                text = if (isLoading) "Atualizando..." else "Atualizar",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = ConvxColors.Accent,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable { onRefresh() }
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }

        if (goals.isEmpty()) {
            EmptyStateCard(
                title = "Nenhuma meta compartilhada",
                message = "Crie uma meta acima ou peça o código de convite para participar de uma meta existente."
            )
        } else {
            goals.forEach { goal ->
                val pct = if (goal.targetAmount > 0) (goal.savedAmount / goal.targetAmount).toFloat().coerceIn(0f, 1f) else 0f
                val isOwner = currentUid != null && goal.ownerId == currentUid
                val inputVal = contribAmounts[goal.code] ?: ""

                LiquidGlassSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    tintColor = ConvxColors.Surface,
                    borderColor = ConvxColors.GlassBorderSubtle,
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(goal.name, fontSize = 15.5.sp, fontWeight = FontWeight.Bold, color = ConvxColors.TextPrimary)
                                Text(
                                    "Criada por ${goal.ownerName} · ${goal.memberCount} participante(s)",
                                    fontSize = 11.5.sp,
                                    color = ConvxColors.TextMuted
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(ConvxColors.Accent.copy(alpha = 0.16f))
                                    .clickable {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        cm?.setPrimaryClip(ClipData.newPlainText("Código Finanças Az", goal.code))
                                        onShowToast("Código ${goal.code} copiado ✓")
                                    }
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = "Código: ${goal.code}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ConvxColors.Accent
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(CircleShape)
                                .background(ConvxColors.GlassBorderSubtle)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(pct)
                                    .fillMaxHeight()
                                    .clip(CircleShape)
                                    .background(ConvxColors.AccentEmerald)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "${maskMoney(goal.savedAmount)} de ${maskMoney(goal.targetAmount)}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = ConvxColors.TextPrimary
                            )
                            Text(
                                "${(pct * 100).toInt()}%",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = ConvxColors.AccentEmerald
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            GlassTextField(
                                value = inputVal,
                                onValueChange = { contribAmounts = contribAmounts + (goal.code to it) },
                                label = "Aportar (R$)",
                                keyboardType = KeyboardType.Decimal,
                                modifier = Modifier.weight(1f)
                            )
                            LiquidGlassButton(
                                onClick = {
                                    val add = inputVal.replace(".", "").replace(",", ".").toDoubleOrNull() ?: 0.0
                                    if (add > 0.0) {
                                        onContribute(goal, add)
                                        contribAmounts = contribAmounts - goal.code
                                    }
                                },
                                isActive = true,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp)
                            ) {
                                Text("+ Aportar", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = ConvxColors.ActiveText)
                            }
                        }

                        if (isOwner) {
                            LiquidGlassButton(
                                onClick = { onDeleteGoal(goal) },
                                modifier = Modifier.fillMaxWidth(),
                                contentPadding = PaddingValues(vertical = 8.dp)
                            ) {
                                Text("Excluir meta compartilhada", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = ConvxColors.AccentCoral)
                            }
                        }
                    }
                }
            }
        }
    }
}
