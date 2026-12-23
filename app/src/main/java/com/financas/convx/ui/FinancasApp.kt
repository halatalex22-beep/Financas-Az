package com.financas.convx.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.financas.convx.model.*
import com.financas.convx.ui.components.LiquidGlassButton
import com.financas.convx.ui.components.LiquidGlassChip
import com.financas.convx.ui.components.LiquidGlassSurface
import com.financas.convx.ui.theme.ConvxColors

private val MONTH_NAMES = listOf(
    "Janeiro", "Fevereiro", "Março", "Abril", "Maio", "Junho",
    "Julho", "Agosto", "Setembro", "Outubro", "Novembro", "Dezembro"
)

@Composable
fun FinancasApp() {
    var activeTab by remember { mutableStateOf(FinanceTab.ORCAMENTO) }
    var currentMonth by remember { mutableIntStateOf(0) }
    var currentYear by remember { mutableIntStateOf(2027) }
    var showCategoryDetails by remember { mutableStateOf(false) }

    val entries = remember { mutableStateListOf(*SampleData.initialEntries.toTypedArray()) }
    val daily = remember { mutableStateListOf(*SampleData.initialDaily.toTypedArray()) }
    val installments = remember { mutableStateListOf(*SampleData.initialInstallments.toTypedArray()) }
    val investments = remember { mutableStateListOf(*SampleData.initialInvestments.toTypedArray()) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ConvxColors.Background)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = 12.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LiquidGlassButton(
                        onClick = {},
                        modifier = Modifier.size(42.dp),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Box(Modifier.width(16.dp).height(1.8.dp).background(Color.White, CircleShape))
                            Box(Modifier.width(16.dp).height(1.8.dp).background(Color.White, CircleShape))
                        }
                    }

                    Text(
                        text = "Finanças",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = ConvxColors.TextPrimary
                    )

                    LiquidGlassButton(
                        onClick = {},
                        modifier = Modifier.size(42.dp),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Text("•••", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Liquid Glass Pill Navigation Capsule (estilo Convx)
            item {
                LiquidGlassSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = CircleShape,
                    tintColor = Color.White.copy(alpha = 0.06f),
                    borderColor = Color.White.copy(alpha = 0.16f),
                    contentPadding = PaddingValues(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FinanceTab.entries.forEach { tab ->
                            val isActive = tab == activeTab
                            LiquidGlassButton(
                                onClick = { activeTab = tab },
                                modifier = Modifier.weight(1f),
                                isActive = isActive,
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 9.dp)
                            ) {
                                Text(
                                    text = tab.label,
                                    fontSize = 11.5.sp,
                                    maxLines = 1,
                                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isActive) Color.Black else ConvxColors.TextPrimary
                                )
                            }
                        }
                    }
                }
            }

            // Month Selector
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LiquidGlassButton(
                        onClick = {
                            if (currentMonth == 0) { currentMonth = 11; currentYear-- }
                            else currentMonth--
                        },
                        modifier = Modifier.size(36.dp),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Text("‹", color = Color.White, fontSize = 20.sp)
                    }

                    Text(
                        text = "${MONTH_NAMES[currentMonth]} de $currentYear",
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = ConvxColors.TextPrimary
                    )

                    LiquidGlassButton(
                        onClick = {
                            if (currentMonth == 11) { currentMonth = 0; currentYear++ }
                            else currentMonth++
                        },
                        modifier = Modifier.size(36.dp),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Text("›", color = Color.White, fontSize = 20.sp)
                    }
                }
            }

            when (activeTab) {
                FinanceTab.ORCAMENTO -> {
                    item {
                        val totalIncome = entries.filter { it.type == EntryType.INCOME && !it.isPending }.sumOf { it.amount }
                        val dailyTotal = daily.sumOf { it.amount }
                        val totalExpense = entries.filter { it.type == EntryType.EXPENSE }.sumOf { it.amount } + dailyTotal
                        val balance = totalIncome - totalExpense
                        val pendingCount = entries.count { it.isPending }
                        val pct = if (totalIncome > 0) ((totalExpense / totalIncome) * 100).toInt() else 0

                        HeroBalanceCard(
                            label = if (balance >= 0) "SOBRA NO MÊS" else "FALTA NO MÊS",
                            balance = balance,
                            subtitle = "$pct% da renda comprometido · $pendingCount item a lançar · inclui ${formatBRL(dailyTotal)} de diários",
                            income = totalIncome,
                            expense = totalExpense,
                            progress = if (totalIncome > 0) (totalExpense / totalIncome).toFloat().coerceIn(0f, 1f) else 1f
                        )
                    }

                    item {
                        LiquidGlassSurface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(22.dp),
                            tintColor = ConvxColors.Surface,
                            borderColor = ConvxColors.GlassBorderSubtle,
                            contentPadding = PaddingValues(16.dp)
                        ) {
                            Column {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { showCategoryDetails = !showCategoryDetails },
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Gastos por categoria", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = ConvxColors.TextPrimary)
                                    Text(
                                        if (showCategoryDetails) "Ocultar ▴" else "Ver detalhes ▾",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = ConvxColors.AccentBlue
                                    )
                                }
                                AnimatedVisibility(visible = showCategoryDetails) {
                                    Column(
                                        modifier = Modifier.padding(top = 12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        entries.filter { it.type == EntryType.EXPENSE }
                                            .groupBy { it.category }
                                            .forEach { (cat, list) ->
                                                val sum = list.sumOf { it.amount }
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                        Box(Modifier.size(8.dp).background(cat.color, CircleShape))
                                                        Text(cat.label, fontSize = 13.sp, color = ConvxColors.TextPrimary)
                                                    }
                                                    Text(formatBRL(sum), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = ConvxColors.TextSecondary)
                                                }
                                            }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Lançamentos", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = ConvxColors.TextPrimary)
                            LiquidGlassButton(
                                onClick = {
                                    entries.add(
                                        BudgetEntry(
                                            id = "e_${entries.size + 1}",
                                            title = "Novo gasto",
                                            category = Category.LAZER,
                                            type = EntryType.EXPENSE,
                                            amount = 45.00,
                                            isFixed = false
                                        )
                                    )
                                },
                                isActive = true,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 7.dp)
                            ) {
                                Text("+ Adicionar", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                            }
                        }
                    }

                    val grouped = entries.groupBy { it.category }
                    grouped.forEach { (cat, list) ->
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Box(Modifier.size(9.dp).background(cat.color, CircleShape))
                                        Text(cat.label, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = cat.color)
                                    }
                                    val catTotal = list.filter { !it.isPending }.sumOf { it.amount }
                                    Text(
                                        if (list.any { it.isPending } && catTotal == 0.0) "a lançar" else formatBRL(catTotal),
                                        fontSize = 13.sp,
                                        color = ConvxColors.TextSecondary
                                    )
                                }

                                LiquidGlassSurface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(22.dp),
                                    tintColor = ConvxColors.Surface,
                                    borderColor = ConvxColors.GlassBorderSubtle
                                ) {
                                    Column {
                                        list.forEachIndexed { idx, item ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                                    Box(Modifier.width(3.dp).height(26.dp).background(cat.color, CircleShape))
                                                    Column {
                                                        Text(item.title, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, color = ConvxColors.TextPrimary)
                                                        Text(
                                                            if (item.isFixed) "FIXO" else "Variável",
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = if (item.isFixed) ConvxColors.AccentBlue else ConvxColors.TextMuted
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = if (item.isPending) "a lançar" else formatBRL(item.amount),
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = when {
                                                        item.isPending -> ConvxColors.AccentCoral
                                                        item.type == EntryType.INCOME -> ConvxColors.AccentEmerald
                                                        else -> ConvxColors.TextPrimary
                                                    }
                                                )
                                            }
                                            if (idx < list.lastIndex) {
                                                HorizontalDivider(color = ConvxColors.GlassBorderSubtle, thickness = 0.75.dp)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                FinanceTab.DIARIOS -> {
                    item {
                        val totalDaily = daily.sumOf { it.amount }
                        HeroBalanceCard(
                            label = "GASTOS DIÁRIOS",
                            balance = -totalDaily,
                            subtitle = "${daily.size} registro(s) · somado ao Orçamento",
                            income = 0.0,
                            expense = totalDaily,
                            progress = 1f
                        )
                    }
                    item {
                        LiquidGlassSurface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(22.dp),
                            tintColor = ConvxColors.Surface,
                            borderColor = ConvxColors.GlassBorderSubtle
                        ) {
                            Column {
                                daily.forEachIndexed { idx, d ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                            Box(
                                                Modifier.size(34.dp).background(d.category.color.copy(alpha = 0.18f), RoundedCornerShape(10.dp)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text("${d.day}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = d.category.color)
                                            }
                                            Column {
                                                Text(d.title, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, color = ConvxColors.TextPrimary)
                                                Text(d.category.label, fontSize = 12.sp, color = ConvxColors.TextMuted)
                                            }
                                        }
                                        Text(formatBRL(d.amount), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = ConvxColors.TextPrimary)
                                    }
                                    if (idx < daily.lastIndex) HorizontalDivider(color = ConvxColors.GlassBorderSubtle)
                                }
                            }
                        }
                    }
                }

                FinanceTab.PARCELAS -> {
                    item {
                        val monthlyTotal = installments.filter { it.paid < it.total }.sumOf { it.monthlyAmount }
                        val remaining = installments.sumOf { (it.total - it.paid) * it.monthlyAmount }
                        HeroBalanceCard(
                            label = "PARCELAS NO MÊS",
                            balance = -monthlyTotal,
                            subtitle = "Restante total: ${formatBRL(remaining)}",
                            income = 0.0,
                            expense = monthlyTotal,
                            progress = 0.65f
                        )
                    }
                    item {
                        LiquidGlassSurface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(22.dp),
                            tintColor = ConvxColors.Surface,
                            borderColor = ConvxColors.GlassBorderSubtle
                        ) {
                            Column {
                                installments.forEachIndexed { idx, p ->
                                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Column {
                                                Text(p.title, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, color = ConvxColors.TextPrimary)
                                                Text("${p.card} · ${p.paid}/${p.total} parcelas", fontSize = 12.sp, color = ConvxColors.TextMuted)
                                            }
                                            Text("${formatBRL(p.monthlyAmount)}/mês", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = ConvxColors.TextPrimary)
                                        }
                                        Box(Modifier.fillMaxWidth().height(5.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.08f))) {
                                            Box(Modifier.fillMaxWidth(p.paid.toFloat() / p.total).fillMaxHeight().background(p.color, CircleShape))
                                        }
                                    }
                                    if (idx < installments.lastIndex) HorizontalDivider(color = ConvxColors.GlassBorderSubtle)
                                }
                            }
                        }
                    }
                }

                FinanceTab.INVESTIMENTOS -> {
                    item {
                        val totalCurrent = investments.sumOf { it.current }
                        val totalInvested = investments.sumOf { it.invested }
                        val profit = totalCurrent - totalInvested
                        HeroBalanceCard(
                            label = "PATRIMÔNIO INVESTIDO",
                            balance = totalCurrent,
                            subtitle = "Lucro acumulado: ${formatBRL(profit, showSign = true)}",
                            income = totalCurrent,
                            expense = totalInvested,
                            progress = 1f,
                            isPositive = true
                        )
                    }
                    item {
                        LiquidGlassSurface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(22.dp),
                            tintColor = ConvxColors.Surface,
                            borderColor = ConvxColors.GlassBorderSubtle
                        ) {
                            Column {
                                investments.forEachIndexed { idx, inv ->
                                    val pct = ((inv.current - inv.invested) / inv.invested) * 100
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                            Box(Modifier.width(3.dp).height(28.dp).background(inv.color, CircleShape))
                                            Column {
                                                Text(inv.name, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, color = ConvxColors.TextPrimary)
                                                Text("${inv.kind} · ${formatBRL(inv.invested)}", fontSize = 12.sp, color = ConvxColors.TextMuted)
                                            }
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(formatBRL(inv.current), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = ConvxColors.TextPrimary)
                                            Text("+${"%.1f".format(pct)}%", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = ConvxColors.AccentEmerald)
                                        }
                                    }
                                    if (idx < investments.lastIndex) HorizontalDivider(color = ConvxColors.GlassBorderSubtle)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroBalanceCard(
    label: String,
    balance: Double,
    subtitle: String,
    income: Double,
    expense: Double,
    progress: Float,
    isPositive: Boolean = balance >= 0
) {
    val bgBrush = if (isPositive) {
        Brush.verticalGradient(listOf(Color(0xFF10241D), Color(0xFF0D1412)))
    } else {
        Brush.verticalGradient(listOf(Color(0xFF1B1C22), Color(0xFF101114)))
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(bgBrush)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.sp,
            color = ConvxColors.TextSecondary
        )
        Text(
            text = formatBRL(balance),
            fontSize = 36.sp,
            fontWeight = FontWeight.Bold,
            color = if (isPositive) ConvxColors.AccentEmerald else ConvxColors.TextPrimary
        )
        Box(
            Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.08f))
        ) {
            Box(
                Modifier
                    .fillMaxWidth(progress.coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .background(if (isPositive) ConvxColors.AccentEmerald else ConvxColors.AccentBlue, CircleShape)
            )
        }
        Text(subtitle, fontSize = 12.5.sp, color = ConvxColors.TextSecondary)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            LiquidGlassChip(modifier = Modifier.weight(1f)) {
                Column {
                    Text("ENTRA", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = ConvxColors.TextMuted)
                    Text(formatBRL(income), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = ConvxColors.AccentEmerald)
                }
            }
            LiquidGlassChip(modifier = Modifier.weight(1f)) {
                Column {
                    Text("SAI", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = ConvxColors.TextMuted)
                    Text(formatBRL(expense), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = ConvxColors.TextPrimary)
                }
            }
        }
    }
}
