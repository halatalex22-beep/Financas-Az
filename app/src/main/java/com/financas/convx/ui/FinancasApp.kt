package com.financas.convx.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.financas.convx.model.*
import com.financas.convx.ui.components.FloatingGlassNavBar
import com.financas.convx.ui.components.GlassChevronIcon
import com.financas.convx.ui.components.LiquidGlassButton
import com.financas.convx.ui.components.LiquidGlassChip
import com.financas.convx.ui.components.LiquidGlassSurface
import com.financas.convx.ui.components.LocalBgBackdrop
import com.financas.convx.ui.theme.ConvxColors
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.shapes.Capsule
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.UUID

private val MONTH_NAMES = listOf(
    "Janeiro", "Fevereiro", "Março", "Abril", "Maio", "Junho",
    "Julho", "Agosto", "Setembro", "Outubro", "Novembro", "Dezembro"
)

private enum class AppScreen {
    HOME,
    MENU,
    OPTIONS,
    ENTRY_FORM,
    DAILY_FORM,
    INSTALLMENT_FORM,
    INVESTMENT_FORM
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FinancasApp(
    isDarkTheme: Boolean = true,
    onToggleTheme: (Boolean) -> Unit = {}
) {
    val now = remember { Calendar.getInstance() }
    val scope = rememberCoroutineScope()
    var isRefreshing by remember { mutableStateOf(false) }
    var currentScreen by remember { mutableStateOf(AppScreen.HOME) }
    var activeTab by remember { mutableStateOf(FinanceTab.ORCAMENTO) }
    var currentMonth by remember { mutableIntStateOf(now.get(Calendar.MONTH)) }
    var currentYear by remember { mutableIntStateOf(now.get(Calendar.YEAR)) }
    var showCategoryDetails by remember { mutableStateOf(false) }

    // Dados do usuário (sem dados fictícios)
    var userName by remember { mutableStateOf("Minha Conta") }
    val entries = remember { mutableStateListOf<BudgetEntry>() }
    val daily = remember { mutableStateListOf<DailyExpense>() }
    val installments = remember { mutableStateListOf<InstallmentItem>() }
    val investments = remember { mutableStateListOf<InvestmentItem>() }

    var editingEntry by remember { mutableStateOf<BudgetEntry?>(null) }

    val currentKey = "$currentYear-$currentMonth"
    val monthEntries = entries.filter { it.monthKey == currentKey }
    val monthDaily = daily.filter { it.monthKey == currentKey }

    // Backdrop 1: captura apenas o fundo ambiente (para botões internos sem recursão)
    val ambientBackdrop = rememberLayerBackdrop()
    // Backdrop 2: captura o fundo + todo o conteúdo rolável (para o header e barra inferior flutuantes!)
    val contentBackdrop = rememberLayerBackdrop()

    CompositionLocalProvider(LocalBgBackdrop provides ambientBackdrop) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Camada de fundo ambiente sutil (dá luz real para o AGSL Liquid Glass refratar!)
            AmbientGlassBackground(
                isDark = isDarkTheme,
                modifier = Modifier
                    .fillMaxSize()
                    .layerBackdrop(ambientBackdrop)
            )

            when (currentScreen) {
                AppScreen.HOME -> {
                    val pullState = rememberPullToRefreshState()

                    Box(modifier = Modifier.fillMaxSize()) {
                        // Conteúdo capturado pelo contentBackdrop para refração real nas barras flutuantes
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .layerBackdrop(contentBackdrop)
                        ) {
                            AmbientGlassBackground(
                                isDark = isDarkTheme,
                                modifier = Modifier.fillMaxSize()
                            )

                            PullToRefreshBox(
                                isRefreshing = isRefreshing,
                                state = pullState,
                                onRefresh = {
                                    scope.launch {
                                        isRefreshing = true
                                        delay(950)
                                        isRefreshing = false
                                    }
                                },
                                indicator = {
                                    // Oculta o indicador padrão feio; usamos nossa cápsula Liquid Glass abaixo
                                },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .statusBarsPadding()
                            ) {
                                LazyColumn(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 16.dp),
                                    contentPadding = PaddingValues(top = 74.dp, bottom = 118.dp),
                                    verticalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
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
                                                modifier = Modifier.size(44.dp),
                                                contentPadding = PaddingValues(0.dp)
                                            ) {
                                                GlassChevronIcon(pointsRight = false, color = ConvxColors.TextPrimary, size = 19.dp)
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
                                                modifier = Modifier.size(44.dp),
                                                contentPadding = PaddingValues(0.dp)
                                            ) {
                                                GlassChevronIcon(pointsRight = true, color = ConvxColors.TextPrimary, size = 19.dp)
                                            }
                                        }
                                    }

                                    // Conteúdo da aba com animação suave + shimmer skeleton durante atualização
                                    item {
                                        AnimatedContent(
                                            targetState = Pair(activeTab, isRefreshing),
                                            transitionSpec = {
                                                fadeIn(tween(240)) togetherWith fadeOut(tween(180))
                                            },
                                            label = "tab_refresh_transition"
                                        ) { (tab, refreshing) ->
                                            if (refreshing) {
                                                RefreshingShimmerContent()
                                            } else {
                                                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                                    when (tab) {
                                                        FinanceTab.ORCAMENTO -> {
                                                            val totalIncome = monthEntries.filter { it.type == EntryType.INCOME && !it.isPending }.sumOf { it.amount }
                                                            val dailyTotal = monthDaily.sumOf { it.amount }
                                                            val totalExpense = monthEntries.filter { it.type == EntryType.EXPENSE && !it.isPending }.sumOf { it.amount } + dailyTotal
                                                            val balance = totalIncome - totalExpense
                                                            val pendingCount = monthEntries.count { it.isPending }
                                                            val pct = if (totalIncome > 0) ((totalExpense / totalIncome) * 100).toInt() else 0

                                                            HeroBalanceCard(
                                                                label = if (balance >= 0) "SALDO DO MÊS" else "FALTA NO MÊS",
                                                                balance = balance,
                                                                subtitle = "$pct% da renda comprometido · $pendingCount pendente(s) · ${formatBRL(dailyTotal)} em diários",
                                                                income = totalIncome,
                                                                expense = totalExpense,
                                                                progress = if (totalIncome > 0) (totalExpense / totalIncome).toFloat().coerceIn(0f, 1f) else 0f
                                                            )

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
                                                                        val expensesByCat = monthEntries
                                                                            .filter { it.type == EntryType.EXPENSE && !it.isPending }
                                                                            .groupBy { it.category }
                                                                        Column(
                                                                            modifier = Modifier.padding(top = 12.dp),
                                                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                                                        ) {
                                                                            if (expensesByCat.isEmpty() && monthDaily.isEmpty()) {
                                                                                Text("Nenhum gasto registrado neste mês.", fontSize = 12.5.sp, color = ConvxColors.TextMuted)
                                                                            } else {
                                                                                expensesByCat.forEach { (cat, list) ->
                                                                                    val sum = list.sumOf { it.amount }
                                                                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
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

                                                            Row(
                                                                modifier = Modifier.fillMaxWidth(),
                                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                                verticalAlignment = Alignment.CenterVertically
                                                            ) {
                                                                Text("Lançamentos", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = ConvxColors.TextPrimary)
                                                                LiquidGlassButton(
                                                                    onClick = {
                                                                        editingEntry = null
                                                                        currentScreen = AppScreen.ENTRY_FORM
                                                                    },
                                                                    isActive = true,
                                                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 9.dp)
                                                                ) {
                                                                    Text("+ Adicionar", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = ConvxColors.ActiveText)
                                                                }
                                                            }

                                                            if (monthEntries.isEmpty()) {
                                                                EmptyStateCard(
                                                                    title = "Nenhum lançamento neste mês",
                                                                    message = "Toque em + Adicionar para registrar sua renda ou suas despesas."
                                                                )
                                                            } else {
                                                                monthEntries.groupBy { it.category }.forEach { (cat, list) ->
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
                                                                                            .clickable {
                                                                                                editingEntry = item
                                                                                                currentScreen = AppScreen.ENTRY_FORM
                                                                                            }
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
                                                                                    if (idx < list.lastIndex) HorizontalDivider(color = ConvxColors.GlassBorderSubtle, thickness = 0.75.dp)
                                                                                }
                                                                            }
                                                                        }
                                                                    }
                                                                }
                                                            }
                                                        }

                                                        FinanceTab.DIARIOS -> {
                                                            val totalDaily = monthDaily.sumOf { it.amount }
                                                            HeroBalanceCard(
                                                                label = "GASTOS DIÁRIOS",
                                                                balance = -totalDaily,
                                                                subtitle = "${monthDaily.size} registro(s) · somado ao Orçamento",
                                                                income = 0.0,
                                                                expense = totalDaily,
                                                                progress = 0f
                                                            )
                                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                                                Text("Registros do mês", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = ConvxColors.TextPrimary)
                                                                LiquidGlassButton(onClick = { currentScreen = AppScreen.DAILY_FORM }, isActive = true, contentPadding = PaddingValues(horizontal = 16.dp, vertical = 9.dp)) {
                                                                    Text("+ Gasto", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = ConvxColors.ActiveText)
                                                                }
                                                            }
                                                            if (monthDaily.isEmpty()) {
                                                                EmptyStateCard("Nenhum gasto diário", "Registre pequenos gastos do dia a dia tocando em + Gasto.")
                                                            } else {
                                                                LiquidGlassSurface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp), tintColor = ConvxColors.Surface, borderColor = ConvxColors.GlassBorderSubtle) {
                                                                    Column {
                                                                        monthDaily.sortedByDescending { it.day }.forEachIndexed { idx, d ->
                                                                            Row(modifier = Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                                                                    Box(Modifier.size(34.dp).background(d.category.color.copy(alpha = 0.18f), RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center) {
                                                                                        Text("${d.day}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = d.category.color)
                                                                                    }
                                                                                    Column {
                                                                                        Text(d.title, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, color = ConvxColors.TextPrimary)
                                                                                        Text(d.category.label, fontSize = 12.sp, color = ConvxColors.TextMuted)
                                                                                    }
                                                                                }
                                                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                                                    Text(formatBRL(d.amount), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = ConvxColors.TextPrimary)
                                                                                    Text("✕", fontSize = 13.sp, color = ConvxColors.AccentCoral, modifier = Modifier.clickable { daily.remove(d) }.padding(4.dp))
                                                                                }
                                                                            }
                                                                            if (idx < monthDaily.lastIndex) HorizontalDivider(color = ConvxColors.GlassBorderSubtle)
                                                                        }
                                                                    }
                                                                }
                                                            }
                                                        }

                                                        FinanceTab.PARCELAS -> {
                                                            val monthlyTotal = installments.filter { it.paid < it.total }.sumOf { it.monthlyAmount }
                                                            val remaining = installments.sumOf { (it.total - it.paid) * it.monthlyAmount }
                                                            HeroBalanceCard("PARCELAS NO MÊS", -monthlyTotal, "Restante total: ${formatBRL(remaining)}", 0.0, monthlyTotal, 0f)
                                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                                                Text("Suas compras", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = ConvxColors.TextPrimary)
                                                                LiquidGlassButton(onClick = { currentScreen = AppScreen.INSTALLMENT_FORM }, isActive = true, contentPadding = PaddingValues(horizontal = 16.dp, vertical = 9.dp)) {
                                                                    Text("+ Parcela", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = ConvxColors.ActiveText)
                                                                }
                                                            }
                                                            if (installments.isEmpty()) {
                                                                EmptyStateCard("Nenhuma compra parcelada", "Adicione suas parcelas de cartão tocando em + Parcela.")
                                                            } else {
                                                                LiquidGlassSurface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp), tintColor = ConvxColors.Surface, borderColor = ConvxColors.GlassBorderSubtle) {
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
                                                                                Box(Modifier.fillMaxWidth().height(5.dp).clip(CircleShape).background(ConvxColors.GlassBorderSubtle)) {
                                                                                    Box(Modifier.fillMaxWidth((p.paid.toFloat() / p.total).coerceIn(0f, 1f)).fillMaxHeight().background(p.color, CircleShape))
                                                                                }
                                                                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                                                                    Text("Remover", fontSize = 12.sp, color = ConvxColors.AccentCoral, modifier = Modifier.clickable { installments.remove(p) }.padding(vertical = 4.dp))
                                                                                    if (p.paid < p.total) {
                                                                                        LiquidGlassButton(onClick = { val i = installments.indexOf(p); if (i >= 0) installments[i] = p.copy(paid = p.paid + 1) }, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)) {
                                                                                            Text("Pagar 1", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = ConvxColors.TextPrimary)
                                                                                        }
                                                                                    } else {
                                                                                        Text("Quitada ✓", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = ConvxColors.AccentEmerald)
                                                                                    }
                                                                                }
                                                                            }
                                                                            if (idx < installments.lastIndex) HorizontalDivider(color = ConvxColors.GlassBorderSubtle)
                                                                        }
                                                                    }
                                                                }
                                                            }
                                                        }

                                                        FinanceTab.INVESTIMENTOS -> {
                                                            val totalCurrent = investments.sumOf { it.current }
                                                            val totalInvested = investments.sumOf { it.invested }
                                                            val profit = totalCurrent - totalInvested
                                                            HeroBalanceCard("PATRIMÔNIO INVESTIDO", totalCurrent, "Lucro acumulado: ${formatBRL(profit, showSign = true)}", totalCurrent, totalInvested, 1f, isPositive = true)
                                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                                                Text("Sua carteira", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = ConvxColors.TextPrimary)
                                                                LiquidGlassButton(onClick = { currentScreen = AppScreen.INVESTMENT_FORM }, isActive = true, contentPadding = PaddingValues(horizontal = 16.dp, vertical = 9.dp)) {
                                                                    Text("+ Aporte", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = ConvxColors.ActiveText)
                                                                }
                                                            }
                                                            if (investments.isEmpty()) {
                                                                EmptyStateCard("Nenhum investimento cadastrado", "Adicione seus aportes e reservas tocando em + Aporte.")
                                                            } else {
                                                                LiquidGlassSurface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp), tintColor = ConvxColors.Surface, borderColor = ConvxColors.GlassBorderSubtle) {
                                                                    Column {
                                                                        investments.forEachIndexed { idx, inv ->
                                                                            val pct = if (inv.invested > 0) ((inv.current - inv.invested) / inv.invested) * 100 else 0.0
                                                                            Row(modifier = Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                                                                    Box(Modifier.width(3.dp).height(28.dp).background(inv.color, CircleShape))
                                                                                    Column {
                                                                                        Text(inv.name, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, color = ConvxColors.TextPrimary)
                                                                                        Text("${inv.kind} · ${formatBRL(inv.invested)}", fontSize = 12.sp, color = ConvxColors.TextMuted)
                                                                                    }
                                                                                }
                                                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                                                    Column(horizontalAlignment = Alignment.End) {
                                                                                        Text(formatBRL(inv.current), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = ConvxColors.TextPrimary)
                                                                                        Text("${if (pct >= 0) "+" else ""}${"%.1f".format(pct)}%", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (pct >= 0) ConvxColors.AccentEmerald else ConvxColors.AccentCoral)
                                                                                    }
                                                                                    Text("✕", fontSize = 13.sp, color = ConvxColors.AccentCoral, modifier = Modifier.clickable { investments.remove(inv) }.padding(4.dp))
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
                                    }
                                }
                            }
                        }

                        // TOPO FLUTUANTE EM LIQUID GLASS REAL (refrata o conteúdo que rola atrás!)
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .fillMaxWidth()
                                .statusBarsPadding()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LiquidGlassButton(
                                onClick = { currentScreen = AppScreen.MENU },
                                backdrop = contentBackdrop,
                                modifier = Modifier.size(48.dp),
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Box(Modifier.width(17.dp).height(2.dp).background(ConvxColors.TextPrimary, CircleShape))
                                    Box(Modifier.width(17.dp).height(2.dp).background(ConvxColors.TextPrimary, CircleShape))
                                }
                            }

                            Text(
                                text = "Finanças Az",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = ConvxColors.TextPrimary
                            )

                            LiquidGlassButton(
                                onClick = { currentScreen = AppScreen.OPTIONS },
                                backdrop = contentBackdrop,
                                modifier = Modifier.size(48.dp),
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Text("•••", color = ConvxColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        // CÁPSULA LIQUID GLASS DE ATUALIZAÇÃO (substitui o spinner padrão feio!)
                        AnimatedVisibility(
                            visible = isRefreshing || pullState.distanceFraction > 0.15f,
                            enter = fadeIn(tween(180)) + slideInVertically { -it },
                            exit = fadeOut(tween(180)) + slideOutVertically { -it },
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .statusBarsPadding()
                                .padding(top = 68.dp)
                        ) {
                            GlassRefreshPill(
                                isRefreshing = isRefreshing,
                                pullProgress = pullState.distanceFraction.coerceIn(0f, 1f),
                                backdrop = contentBackdrop
                            )
                        }

                        // BARRA INFERIOR FLUTUANTE REAL LIQUID GLASS (estilo Convx!)
                        FloatingGlassNavBar(
                            activeTab = activeTab,
                            onSelectTab = { activeTab = it },
                            backdrop = contentBackdrop,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                                .padding(horizontal = 18.dp, vertical = 12.dp)
                        )
                    }
                }

                // FULL-SCREEN: Conta & Menu
                AppScreen.MENU -> {
                    var nameInput by remember { mutableStateOf(userName) }
                    FullScreenPage(title = "Conta & Menu", onBack = { currentScreen = AppScreen.HOME }) {
                        GlassTextField(value = nameInput, onValueChange = { nameInput = it }, label = "Nome da conta")
                        LiquidGlassButton(
                            onClick = {
                                userName = nameInput.ifBlank { "Minha Conta" }
                                currentScreen = AppScreen.HOME
                            },
                            isActive = true,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Salvar nome", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = ConvxColors.ActiveText)
                        }
                        HorizontalDivider(color = ConvxColors.GlassBorderSubtle)
                        Text("Ir para", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = ConvxColors.TextSecondary)
                        FinanceTab.entries.forEach { tab ->
                            LiquidGlassButton(
                                onClick = {
                                    activeTab = tab
                                    currentScreen = AppScreen.HOME
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(tab.label, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = ConvxColors.TextPrimary)
                            }
                        }
                    }
                }

                // FULL-SCREEN: Opções
                AppScreen.OPTIONS -> {
                    FullScreenPage(title = "Opções", onBack = { currentScreen = AppScreen.HOME }) {
                        LiquidGlassSurface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(22.dp),
                            tintColor = ConvxColors.Surface,
                            borderColor = ConvxColors.GlassBorderSubtle,
                            contentPadding = PaddingValues(16.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text("Aparência", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = ConvxColors.TextPrimary)
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    LiquidGlassButton(
                                        onClick = { onToggleTheme(true) },
                                        isActive = isDarkTheme,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Preto", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = if (isDarkTheme) ConvxColors.ActiveText else ConvxColors.TextPrimary)
                                    }
                                    LiquidGlassButton(
                                        onClick = { onToggleTheme(false) },
                                        isActive = !isDarkTheme,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Branco", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = if (!isDarkTheme) ConvxColors.ActiveText else ConvxColors.TextPrimary)
                                    }
                                }
                            }
                        }

                        LiquidGlassSurface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(22.dp),
                            tintColor = ConvxColors.Surface,
                            borderColor = ConvxColors.GlassBorderSubtle,
                            contentPadding = PaddingValues(16.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Conta ativa: $userName", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = ConvxColors.TextPrimary)
                                Text("Mês selecionado: ${MONTH_NAMES[currentMonth]} de $currentYear", fontSize = 13.sp, color = ConvxColors.TextSecondary)
                            }
                        }

                        LiquidGlassButton(
                            onClick = {
                                entries.removeAll { it.monthKey == currentKey }
                                daily.removeAll { it.monthKey == currentKey }
                                currentScreen = AppScreen.HOME
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Limpar dados deste mês", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = ConvxColors.AccentCoral)
                        }

                        LiquidGlassButton(
                            onClick = {
                                entries.clear()
                                daily.clear()
                                installments.clear()
                                investments.clear()
                                currentScreen = AppScreen.HOME
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Zerar todos os dados", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = ConvxColors.AccentCoral)
                        }

                        Text(
                            "Finanças Az · v1.1.0",
                            fontSize = 12.sp,
                            color = ConvxColors.TextMuted,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                        )
                    }
                }

                // FULL-SCREEN: Novo / Editar Lançamento
                AppScreen.ENTRY_FORM -> {
                    val ex = editingEntry
                    var title by remember { mutableStateOf(ex?.title ?: "") }
                    var amountStr by remember { mutableStateOf(if (ex != null && ex.amount > 0) ex.amount.toString() else "") }
                    var type by remember { mutableStateOf(ex?.type ?: EntryType.EXPENSE) }
                    var category by remember { mutableStateOf(ex?.category ?: Category.MORADIA) }
                    var isFixed by remember { mutableStateOf(ex?.isFixed ?: false) }
                    var isPending by remember { mutableStateOf(ex?.isPending ?: false) }

                    FullScreenPage(
                        title = if (ex == null) "Novo lançamento" else "Editar lançamento",
                        onBack = { currentScreen = AppScreen.HOME }
                    ) {
                        GlassTextField(value = title, onValueChange = { title = it }, label = "Descrição")
                        GlassTextField(value = amountStr, onValueChange = { amountStr = it }, label = "Valor (R$)", keyboardType = KeyboardType.Decimal)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            EntryType.entries.forEach { t ->
                                LiquidGlassButton(onClick = { type = t }, isActive = type == t, modifier = Modifier.weight(1f)) {
                                    Text(t.label, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = if (type == t) ConvxColors.ActiveText else ConvxColors.TextPrimary)
                                }
                            }
                        }
                        Text("Categoria", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = ConvxColors.TextSecondary)
                        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Category.entries.forEach { cat ->
                                LiquidGlassButton(onClick = { category = cat }, isActive = category == cat, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)) {
                                    Text(cat.label, fontSize = 12.sp, color = if (category == cat) ConvxColors.ActiveText else ConvxColors.TextPrimary)
                                }
                            }
                        }
                        LiquidGlassSurface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), tintColor = ConvxColors.Surface, borderColor = ConvxColors.GlassBorderSubtle, contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("Gasto / renda fixa", fontSize = 14.sp, color = ConvxColors.TextPrimary)
                                    Switch(checked = isFixed, onCheckedChange = { isFixed = it }, colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = ConvxColors.AccentBlue))
                                }
                                HorizontalDivider(color = ConvxColors.GlassBorderSubtle)
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("Deixar como pendente (a lançar)", fontSize = 14.sp, color = ConvxColors.TextPrimary)
                                    Switch(checked = isPending, onCheckedChange = { isPending = it }, colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = ConvxColors.AccentCoral))
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        LiquidGlassButton(
                            onClick = {
                                if (title.isNotBlank()) {
                                    val item = BudgetEntry(
                                        id = ex?.id ?: UUID.randomUUID().toString(),
                                        title = title.trim(),
                                        category = category,
                                        type = type,
                                        amount = parseAmount(amountStr),
                                        isFixed = isFixed,
                                        isPending = isPending,
                                        monthKey = currentKey
                                    )
                                    if (ex != null) {
                                        val i = entries.indexOf(ex)
                                        if (i >= 0) entries[i] = item
                                    } else entries.add(item)
                                    currentScreen = AppScreen.HOME
                                }
                            },
                            isActive = true,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Salvar lançamento", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = ConvxColors.ActiveText)
                        }
                        if (ex != null) {
                            LiquidGlassButton(
                                onClick = {
                                    entries.remove(ex)
                                    currentScreen = AppScreen.HOME
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Excluir lançamento", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = ConvxColors.AccentCoral)
                            }
                        }
                    }
                }

                // FULL-SCREEN: Novo Gasto Diário
                AppScreen.DAILY_FORM -> {
                    var title by remember { mutableStateOf("") }
                    var amountStr by remember { mutableStateOf("") }
                    var dayStr by remember { mutableStateOf(now.get(Calendar.DAY_OF_MONTH).toString()) }
                    var category by remember { mutableStateOf(Category.ALIMENTACAO) }

                    FullScreenPage(title = "Novo gasto diário", onBack = { currentScreen = AppScreen.HOME }) {
                        GlassTextField(value = title, onValueChange = { title = it }, label = "Descrição")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GlassTextField(value = amountStr, onValueChange = { amountStr = it }, label = "Valor (R$)", keyboardType = KeyboardType.Decimal, modifier = Modifier.weight(1f))
                            GlassTextField(value = dayStr, onValueChange = { dayStr = it }, label = "Dia", keyboardType = KeyboardType.Number, modifier = Modifier.width(96.dp))
                        }
                        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Category.entries.filter { it != Category.RENDA }.forEach { cat ->
                                LiquidGlassButton(onClick = { category = cat }, isActive = category == cat, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)) {
                                    Text(cat.label, fontSize = 12.sp, color = if (category == cat) ConvxColors.ActiveText else ConvxColors.TextPrimary)
                                }
                            }
                        }
                        LiquidGlassButton(
                            onClick = {
                                if (title.isNotBlank()) {
                                    daily.add(DailyExpense(UUID.randomUUID().toString(), title.trim(), dayStr.toIntOrNull()?.coerceIn(1, 31) ?: 1, parseAmount(amountStr), category, currentKey))
                                    currentScreen = AppScreen.HOME
                                }
                            },
                            isActive = true,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Salvar gasto", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = ConvxColors.ActiveText)
                        }
                    }
                }

                // FULL-SCREEN: Nova Parcela
                AppScreen.INSTALLMENT_FORM -> {
                    var title by remember { mutableStateOf("") }
                    var card by remember { mutableStateOf("") }
                    var amountStr by remember { mutableStateOf("") }
                    var totalStr by remember { mutableStateOf("6") }

                    FullScreenPage(title = "Nova compra parcelada", onBack = { currentScreen = AppScreen.HOME }) {
                        GlassTextField(value = title, onValueChange = { title = it }, label = "Compra")
                        GlassTextField(value = card, onValueChange = { card = it }, label = "Cartão / Loja")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GlassTextField(value = amountStr, onValueChange = { amountStr = it }, label = "Valor/mês (R$)", keyboardType = KeyboardType.Decimal, modifier = Modifier.weight(1f))
                            GlassTextField(value = totalStr, onValueChange = { totalStr = it }, label = "Parcelas", keyboardType = KeyboardType.Number, modifier = Modifier.width(100.dp))
                        }
                        LiquidGlassButton(
                            onClick = {
                                if (title.isNotBlank()) {
                                    installments.add(InstallmentItem(UUID.randomUUID().toString(), title.trim(), card.ifBlank { "Cartão" }, parseAmount(amountStr), 0, totalStr.toIntOrNull()?.coerceAtLeast(1) ?: 1, ConvxColors.AccentBlue))
                                    currentScreen = AppScreen.HOME
                                }
                            },
                            isActive = true,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Salvar parcela", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = ConvxColors.ActiveText)
                        }
                    }
                }

                // FULL-SCREEN: Novo Aporte
                AppScreen.INVESTMENT_FORM -> {
                    var name by remember { mutableStateOf("") }
                    var kind by remember { mutableStateOf("Renda Fixa") }
                    var investedStr by remember { mutableStateOf("") }
                    var currentStr by remember { mutableStateOf("") }

                    FullScreenPage(title = "Novo investimento", onBack = { currentScreen = AppScreen.HOME }) {
                        GlassTextField(value = name, onValueChange = { name = it }, label = "Nome")
                        GlassTextField(value = kind, onValueChange = { kind = it }, label = "Tipo (ex: CDB, FII, Tesouro)")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GlassTextField(value = investedStr, onValueChange = { investedStr = it }, label = "Aplicado (R$)", keyboardType = KeyboardType.Decimal, modifier = Modifier.weight(1f))
                            GlassTextField(value = currentStr, onValueChange = { currentStr = it }, label = "Atual (R$)", keyboardType = KeyboardType.Decimal, modifier = Modifier.weight(1f))
                        }
                        LiquidGlassButton(
                            onClick = {
                                if (name.isNotBlank()) {
                                    val inv = parseAmount(investedStr)
                                    val cur = if (currentStr.isBlank()) inv else parseAmount(currentStr)
                                    investments.add(InvestmentItem(UUID.randomUUID().toString(), name.trim(), kind.ifBlank { "Investimento" }, inv, cur, ConvxColors.AccentEmerald))
                                    currentScreen = AppScreen.HOME
                                }
                            },
                            isActive = true,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Salvar aporte", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = ConvxColors.ActiveText)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Fundo ambiente com luzes suaves para que os shaders AGSL de Liquid Glass
 * sempre tenham cor e luminosidade real para refratar nas bordas.
 */
@Composable
private fun AmbientGlassBackground(
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val baseColor = if (isDark) Color(0xFF05060A) else Color(0xFFF3F4F8)
    Canvas(modifier = modifier.background(baseColor)) {
        val w = size.width
        val h = size.height
        if (isDark) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF0A84FF).copy(alpha = 0.16f), Color.Transparent),
                    center = Offset(w * 0.12f, h * 0.08f),
                    radius = w * 0.65f
                ),
                radius = w * 0.65f,
                center = Offset(w * 0.12f, h * 0.08f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF10B981).copy(alpha = 0.14f), Color.Transparent),
                    center = Offset(w * 0.88f, h * 0.14f),
                    radius = w * 0.58f
                ),
                radius = w * 0.58f,
                center = Offset(w * 0.88f, h * 0.14f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF6366F1).copy(alpha = 0.13f), Color.Transparent),
                    center = Offset(w * 0.50f, h * 0.92f),
                    radius = w * 0.72f
                ),
                radius = w * 0.72f,
                center = Offset(w * 0.50f, h * 0.92f)
            )
        } else {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF60A5FA).copy(alpha = 0.16f), Color.Transparent),
                    center = Offset(w * 0.15f, h * 0.08f),
                    radius = w * 0.65f
                ),
                radius = w * 0.65f,
                center = Offset(w * 0.15f, h * 0.08f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF34D399).copy(alpha = 0.14f), Color.Transparent),
                    center = Offset(w * 0.85f, h * 0.18f),
                    radius = w * 0.60f
                ),
                radius = w * 0.60f,
                center = Offset(w * 0.85f, h * 0.18f)
            )
        }
    }
}

/**
 * Cápsula Liquid Glass flutuante exibida ao puxar para atualizar.
 */
@Composable
private fun GlassRefreshPill(
    isRefreshing: Boolean,
    pullProgress: Float,
    backdrop: Backdrop
) {
    val isDark = ConvxColors.IsDark
    val infiniteTransition = rememberInfiniteTransition(label = "refresh_spin")
    val angle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "spinner_angle"
    )

    Row(
        modifier = Modifier
            .drawBackdrop(
                backdrop = backdrop,
                shape = { Capsule() },
                effects = {
                    vibrancy()
                    blur(8f.dp.toPx())
                    lens(10f.dp.toPx(), 18f.dp.toPx(), depthEffect = true, chromaticAberration = true)
                },
                highlight = { Highlight.Default },
                onDrawSurface = {
                    drawRect(if (isDark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.55f))
                }
            )
            .padding(horizontal = 16.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        val ringColor = ConvxColors.AccentBlue
        Canvas(modifier = Modifier.size(16.dp)) {
            val sweep = if (isRefreshing) 260f else (pullProgress * 300f).coerceAtLeast(30f)
            rotate(if (isRefreshing) angle else pullProgress * 220f) {
                drawArc(
                    color = ringColor,
                    startAngle = 0f,
                    sweepAngle = sweep,
                    useCenter = false,
                    style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }
        Text(
            text = if (isRefreshing) "Atualizando..." else "Solte para atualizar",
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = ConvxColors.TextPrimary
        )
    }
}

/**
 * Skeleton animado em shimmer exibido nos cards durante a atualização da página.
 */
@Composable
private fun RefreshingShimmerContent() {
    val isDark = ConvxColors.IsDark
    val infiniteTransition = rememberInfiniteTransition(label = "shimmer")
    val shimmerX by infiniteTransition.animateFloat(
        initialValue = -300f,
        targetValue = 1100f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_x"
    )

    val shimmerBrush = Brush.linearGradient(
        colors = if (isDark) {
            listOf(
                Color.White.copy(alpha = 0.05f),
                Color.White.copy(alpha = 0.14f),
                Color.White.copy(alpha = 0.05f)
            )
        } else {
            listOf(
                Color.Black.copy(alpha = 0.04f),
                Color.Black.copy(alpha = 0.10f),
                Color.Black.copy(alpha = 0.04f)
            )
        },
        start = Offset(shimmerX, 0f),
        end = Offset(shimmerX + 360f, 180f)
    )

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Skeleton do card principal
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(shimmerBrush)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(Modifier.width(100.dp).height(12.dp).clip(CircleShape).background(shimmerBrush))
            Box(Modifier.width(190.dp).height(34.dp).clip(RoundedCornerShape(10.dp)).background(shimmerBrush))
            Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(shimmerBrush))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.weight(1f).height(58.dp).clip(RoundedCornerShape(18.dp)).background(shimmerBrush))
                Box(Modifier.weight(1f).height(58.dp).clip(RoundedCornerShape(18.dp)).background(shimmerBrush))
            }
        }
        // Skeleton dos cards secundários
        Box(Modifier.fillMaxWidth().height(54.dp).clip(RoundedCornerShape(22.dp)).background(shimmerBrush))
        Box(Modifier.fillMaxWidth().height(110.dp).clip(RoundedCornerShape(22.dp)).background(shimmerBrush))
    }
}

@Composable
private fun FullScreenPage(
    title: String,
    onBack: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LiquidGlassButton(
                onClick = onBack,
                modifier = Modifier.size(44.dp),
                contentPadding = PaddingValues(0.dp)
            ) {
                GlassChevronIcon(pointsRight = false, color = ConvxColors.TextPrimary, size = 19.dp)
            }
            Text(title, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = ConvxColors.TextPrimary)
        }
        content()
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun EmptyStateCard(title: String, message: String) {
    LiquidGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        tintColor = ConvxColors.Surface,
        borderColor = ConvxColors.GlassBorderSubtle,
        contentPadding = PaddingValues(24.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, color = ConvxColors.TextPrimary, textAlign = TextAlign.Center)
            Text(message, fontSize = 12.5.sp, color = ConvxColors.TextMuted, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun GlassTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier.fillMaxWidth(),
    keyboardType: KeyboardType = KeyboardType.Text
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, fontSize = 12.sp) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = ConvxColors.TextPrimary,
            unfocusedTextColor = ConvxColors.TextPrimary,
            focusedBorderColor = ConvxColors.AccentBlue,
            unfocusedBorderColor = ConvxColors.GlassBorder,
            focusedLabelColor = ConvxColors.AccentBlue,
            unfocusedLabelColor = ConvxColors.TextMuted
        ),
        modifier = modifier
    )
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
    val isDark = ConvxColors.IsDark
    val bgBrush = when {
        isDark && isPositive -> Brush.verticalGradient(listOf(Color(0xFF10241D).copy(alpha = 0.88f), Color(0xFF0D1412).copy(alpha = 0.90f)))
        isDark -> Brush.verticalGradient(listOf(Color(0xFF1B1C22).copy(alpha = 0.88f), Color(0xFF101114).copy(alpha = 0.90f)))
        isPositive -> Brush.verticalGradient(listOf(Color(0xFFE9FBF3), Color(0xFFDDF5EB)))
        else -> Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFECEEF4)))
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(bgBrush)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp, color = ConvxColors.TextSecondary)
        Text(formatBRL(balance), fontSize = 36.sp, fontWeight = FontWeight.Bold, color = if (isPositive) ConvxColors.AccentEmerald else ConvxColors.TextPrimary)
        Box(Modifier.fillMaxWidth().height(5.dp).clip(CircleShape).background(ConvxColors.GlassBorderSubtle)) {
            Box(Modifier.fillMaxWidth(progress.coerceIn(0f, 1f)).fillMaxHeight().background(if (isPositive) ConvxColors.AccentEmerald else ConvxColors.AccentBlue, CircleShape))
        }
        Text(subtitle, fontSize = 12.5.sp, color = ConvxColors.TextSecondary)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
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
