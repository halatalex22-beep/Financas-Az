package com.financas.convx.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.financas.convx.data.FinanceStorage
import com.financas.convx.data.UserSettings
import com.financas.convx.model.*
import com.financas.convx.ui.components.FloatingGlassNavBar
import com.financas.convx.ui.components.GlassChevronIcon
import com.financas.convx.ui.components.LiquidGlassButton
import com.financas.convx.ui.components.LiquidGlassChip
import com.financas.convx.ui.components.LiquidGlassSurface
import com.financas.convx.ui.components.LocalBgBackdrop
import com.financas.convx.ui.components.ServiceIconBadge
import com.financas.convx.ui.theme.AccentPreset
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
    WELCOME,
    LOGIN,
    REGISTER,
    HOME,
    ACCOUNT,
    OPTIONS,
    ENTRY_FORM,
    DAILY_FORM,
    INSTALLMENT_FORM,
    INVESTMENT_FORM
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FinancasApp(
    storage: FinanceStorage,
    settings: UserSettings,
    onUpdateSettings: (UserSettings) -> Unit
) {
    val context = LocalContext.current
    val now = remember { Calendar.getInstance() }
    val scope = rememberCoroutineScope()

    var isRefreshing by remember { mutableStateOf(false) }
    var justRefreshed by remember { mutableStateOf(false) }
    var currentScreen by remember {
        mutableStateOf(if (settings.isLoggedIn) AppScreen.HOME else AppScreen.WELCOME)
    }
    var activeTab by remember { mutableStateOf(FinanceTab.ORCAMENTO) }
    var currentMonth by remember { mutableIntStateOf(now.get(Calendar.MONTH)) }
    var currentYear by remember { mutableIntStateOf(now.get(Calendar.YEAR)) }
    var showCategoryDetails by remember { mutableStateOf(false) }

    BackHandler(enabled = currentScreen != AppScreen.HOME && currentScreen != AppScreen.WELCOME) {
        currentScreen = when (currentScreen) {
            AppScreen.LOGIN, AppScreen.REGISTER -> AppScreen.WELCOME
            else -> AppScreen.HOME
        }
    }

    // Dados persistidos no aparelho (sem dados fictícios)
    val entries = remember { mutableStateListOf<BudgetEntry>().apply { addAll(storage.loadEntries()) } }
    val daily = remember { mutableStateListOf<DailyExpense>().apply { addAll(storage.loadDaily()) } }
    val installments = remember { mutableStateListOf<InstallmentItem>().apply { addAll(storage.loadInstallments()) } }
    val investments = remember { mutableStateListOf<InvestmentItem>().apply { addAll(storage.loadInvestments()) } }

    fun persistEntries() = storage.saveEntries(entries.toList())
    fun persistDaily() = storage.saveDaily(daily.toList())
    fun persistInstallments() = storage.saveInstallments(installments.toList())
    fun persistInvestments() = storage.saveInvestments(investments.toList())

    var editingEntry by remember { mutableStateOf<BudgetEntry?>(null) }

    val currentKey = "$currentYear-$currentMonth"
    val monthEntries = entries.filter { it.monthKey == currentKey }
    val monthDaily = daily.filter { it.monthKey == currentKey }

    fun maskMoney(value: Double, showSign: Boolean = false): String =
        if (settings.hideValues) "R$ ••••" else formatBRL(value, showSign)

    val ambientBackdrop = rememberLayerBackdrop()
    val contentBackdrop = rememberLayerBackdrop()

    CompositionLocalProvider(LocalBgBackdrop provides ambientBackdrop) {
        Box(modifier = Modifier.fillMaxSize()) {
            AmbientGlassBackground(
                isDark = settings.isDark,
                accentColor = settings.accent.color,
                modifier = Modifier
                    .fillMaxSize()
                    .layerBackdrop(ambientBackdrop)
            )

            AnimatedContent(
                targetState = currentScreen,
                transitionSpec = {
                    val authScreens = setOf(AppScreen.WELCOME, AppScreen.LOGIN, AppScreen.REGISTER)
                    val switchingAuthToApp = (initialState in authScreens) != (targetState in authScreens)
                    val isBack = targetState == AppScreen.HOME ||
                        (targetState == AppScreen.WELCOME && initialState in authScreens)

                    when {
                        switchingAuthToApp -> {
                            (fadeIn(tween(300, easing = FastOutSlowInEasing)) +
                                scaleIn(initialScale = 0.94f, animationSpec = tween(300, easing = FastOutSlowInEasing)))
                                .togetherWith(
                                    fadeOut(tween(220)) +
                                        scaleOut(targetScale = 1.04f, animationSpec = tween(220))
                                )
                        }
                        isBack -> {
                            (slideInHorizontally(tween(280, easing = FastOutSlowInEasing)) { -it / 4 } +
                                fadeIn(tween(240, easing = FastOutSlowInEasing)) +
                                scaleIn(initialScale = 0.96f, animationSpec = tween(280, easing = FastOutSlowInEasing)))
                                .togetherWith(
                                    slideOutHorizontally(tween(260, easing = FastOutSlowInEasing)) { it / 3 } +
                                        fadeOut(tween(200)) +
                                        scaleOut(targetScale = 0.97f, animationSpec = tween(240))
                                )
                        }
                        else -> {
                            (slideInHorizontally(tween(280, easing = FastOutSlowInEasing)) { it / 3 } +
                                fadeIn(tween(240, easing = FastOutSlowInEasing)) +
                                scaleIn(initialScale = 0.97f, animationSpec = tween(280, easing = FastOutSlowInEasing)))
                                .togetherWith(
                                    slideOutHorizontally(tween(260, easing = FastOutSlowInEasing)) { -it / 4 } +
                                        fadeOut(tween(200)) +
                                        scaleOut(targetScale = 0.96f, animationSpec = tween(240))
                                )
                        }
                    }
                },
                label = "screen_transition"
            ) { screen ->
                when (screen) {
                AppScreen.WELCOME -> {
                    WelcomeScreen(
                        hasExistingAccount = storage.hasRegisteredAccount(),
                        onGoToLogin = { currentScreen = AppScreen.LOGIN },
                        onGoToRegister = { currentScreen = AppScreen.REGISTER },
                        onContinueGuest = {
                            onUpdateSettings(settings.copy(isLoggedIn = true))
                            currentScreen = AppScreen.HOME
                        }
                    )
                }

                AppScreen.LOGIN -> {
                    LoginScreen(
                        initialEmail = storage.getRegisteredEmail().ifBlank { settings.userEmail },
                        hasRegisteredAccount = storage.hasRegisteredAccount(),
                        onBack = { currentScreen = AppScreen.WELCOME },
                        onLogin = { email, password ->
                            when {
                                email.isBlank() || !email.contains("@") -> "Informe um e-mail válido."
                                password.isBlank() -> "Digite sua senha."
                                !storage.hasRegisteredAccount() -> "Nenhuma conta cadastrada ainda. Toque em Criar conta."
                                !storage.authenticate(email, password) -> "E-mail ou senha incorretos."
                                else -> {
                                    onUpdateSettings(
                                        settings.copy(
                                            userEmail = email.trim().lowercase(),
                                            isLoggedIn = true
                                        )
                                    )
                                    currentScreen = AppScreen.HOME
                                    null
                                }
                            }
                        },
                        onGoToRegister = { currentScreen = AppScreen.REGISTER }
                    )
                }

                AppScreen.REGISTER -> {
                    RegisterScreen(
                        onBack = { currentScreen = AppScreen.WELCOME },
                        onRegister = { name, email, password ->
                            when {
                                name.trim().length < 2 -> "Digite seu nome."
                                email.isBlank() || !email.contains("@") -> "Informe um e-mail válido."
                                password.length < 4 -> "A senha precisa ter pelo menos 4 caracteres."
                                else -> {
                                    val updated = storage.registerAccount(name, email, password, settings)
                                    onUpdateSettings(updated)
                                    currentScreen = AppScreen.HOME
                                    null
                                }
                            }
                        },
                        onGoToLogin = { currentScreen = AppScreen.LOGIN }
                    )
                }

                AppScreen.HOME -> {
                    val pullState = rememberPullToRefreshState()
                    val pullFraction = pullState.distanceFraction.coerceIn(0f, 1.3f)
                    val showRefreshPill = isRefreshing || justRefreshed || pullFraction > 0.12f

                    Box(modifier = Modifier.fillMaxSize()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .layerBackdrop(contentBackdrop)
                        ) {
                            AmbientGlassBackground(
                                isDark = settings.isDark,
                                accentColor = settings.accent.color,
                                modifier = Modifier.fillMaxSize()
                            )

                            val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
                            val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

                            PullToRefreshBox(
                                isRefreshing = isRefreshing,
                                state = pullState,
                                onRefresh = {
                                    scope.launch {
                                        isRefreshing = true
                                        justRefreshed = false
                                        delay(850)
                                        isRefreshing = false
                                        justRefreshed = true
                                        delay(950)
                                        justRefreshed = false
                                    }
                                },
                                indicator = { /* Usamos nossa Dynamic Island Liquid Glass no topo */ },
                                modifier = Modifier.fillMaxSize()
                            ) {
                                LazyColumn(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            // Overscroll elástico suave ao puxar para atualizar
                                            translationY = pullFraction * 26.dp.toPx()
                                        }
                                        .padding(horizontal = 16.dp),
                                    contentPadding = PaddingValues(
                                        top = topInset + 14.dp,
                                        bottom = bottomInset + 108.dp
                                    ),
                                    verticalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    // Título grande rolável (estilo iOS / Convx — nunca sobrepõe o mês!)
                                    item {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(46.dp)
                                                .padding(end = 56.dp),
                                            contentAlignment = Alignment.CenterStart
                                        ) {
                                            Text(
                                                text = "Finanças Az",
                                                fontSize = 26.sp,
                                                fontWeight = FontWeight.Bold,
                                                letterSpacing = (-0.5).sp,
                                                color = ConvxColors.TextPrimary,
                                                modifier = Modifier.padding(start = 4.dp)
                                            )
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

                                    // Conteúdo da aba com shimmer skeleton durante atualização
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

                                                            val referenceLimit = if (totalIncome > 0) totalIncome else settings.monthlyGoal
                                                            val pct = if (referenceLimit > 0) ((totalExpense / referenceLimit) * 100).toInt() else 0
                                                            val subtitle = if (totalIncome == 0.0 && settings.monthlyGoal > 0) {
                                                                "$pct% da meta (${maskMoney(settings.monthlyGoal)}) · $pendingCount pendente(s)"
                                                            } else {
                                                                "$pct% da renda comprometido · $pendingCount pendente(s) · ${maskMoney(dailyTotal)} em diários"
                                                            }

                                                            HeroBalanceCard(
                                                                label = if (balance >= 0) "SALDO DO MÊS" else "FALTA NO MÊS",
                                                                balanceText = maskMoney(balance),
                                                                subtitle = subtitle,
                                                                incomeText = maskMoney(totalIncome),
                                                                expenseText = maskMoney(totalExpense),
                                                                progress = if (referenceLimit > 0) (totalExpense / referenceLimit).toFloat().coerceIn(0f, 1f) else 0f,
                                                                isPositive = balance >= 0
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
                                                                            color = ConvxColors.Accent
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
                                                                                        Text(maskMoney(sum), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = ConvxColors.TextSecondary)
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
                                                                                if (list.any { it.isPending } && catTotal == 0.0) "a lançar" else maskMoney(catTotal),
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
                                                                                            ServiceIconBadge(
                                                                                                title = item.title,
                                                                                                category = item.category,
                                                                                                size = 40.dp
                                                                                            )
                                                                                            Column {
                                                                                                Text(item.title, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, color = ConvxColors.TextPrimary)
                                                                                                Text(
                                                                                                    if (item.isFixed) "FIXO" else "Variável",
                                                                                                    fontSize = 10.sp,
                                                                                                    fontWeight = FontWeight.Bold,
                                                                                                    color = if (item.isFixed) ConvxColors.Accent else ConvxColors.TextMuted
                                                                                                )
                                                                                            }
                                                                                        }
                                                                                        Text(
                                                                                            text = if (item.isPending) "a lançar" else maskMoney(item.amount),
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
                                                                balanceText = maskMoney(-totalDaily),
                                                                subtitle = "${monthDaily.size} registro(s) · somado ao Orçamento",
                                                                incomeText = maskMoney(0.0),
                                                                expenseText = maskMoney(totalDaily),
                                                                progress = 0f,
                                                                isPositive = false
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
                                                                                    ServiceIconBadge(
                                                                                        title = d.title,
                                                                                        category = d.category,
                                                                                        size = 38.dp
                                                                                    )
                                                                                    Column {
                                                                                        Text(d.title, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, color = ConvxColors.TextPrimary)
                                                                                        Text("Dia ${d.day} · ${d.category.label}", fontSize = 12.sp, color = ConvxColors.TextMuted)
                                                                                    }
                                                                                }
                                                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                                                    Text(maskMoney(d.amount), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = ConvxColors.TextPrimary)
                                                                                    Text("✕", fontSize = 13.sp, color = ConvxColors.AccentCoral, modifier = Modifier.clickable { daily.remove(d); persistDaily() }.padding(4.dp))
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
                                                            HeroBalanceCard("PARCELAS NO MÊS", maskMoney(-monthlyTotal), "Restante total: ${maskMoney(remaining)}", maskMoney(0.0), maskMoney(monthlyTotal), 0f, isPositive = false)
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
                                                                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                                                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                                                                        ServiceIconBadge(
                                                                                            title = "${p.title} ${p.card}",
                                                                                            size = 38.dp
                                                                                        )
                                                                                        Column {
                                                                                            Text(p.title, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, color = ConvxColors.TextPrimary)
                                                                                            Text("${p.card} · ${p.paid}/${p.total} parcelas", fontSize = 12.sp, color = ConvxColors.TextMuted)
                                                                                        }
                                                                                    }
                                                                                    Text("${maskMoney(p.monthlyAmount)}/mês", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = ConvxColors.TextPrimary)
                                                                                }
                                                                                Box(Modifier.fillMaxWidth().height(5.dp).clip(CircleShape).background(ConvxColors.GlassBorderSubtle)) {
                                                                                    Box(Modifier.fillMaxWidth((p.paid.toFloat() / p.total).coerceIn(0f, 1f)).fillMaxHeight().background(p.color, CircleShape))
                                                                                }
                                                                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                                                                    Text("Remover", fontSize = 12.sp, color = ConvxColors.AccentCoral, modifier = Modifier.clickable { installments.remove(p); persistInstallments() }.padding(vertical = 4.dp))
                                                                                    if (p.paid < p.total) {
                                                                                        LiquidGlassButton(onClick = { val i = installments.indexOf(p); if (i >= 0) { installments[i] = p.copy(paid = p.paid + 1); persistInstallments() } }, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)) {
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
                                                            HeroBalanceCard("PATRIMÔNIO INVESTIDO", maskMoney(totalCurrent), "Lucro acumulado: ${maskMoney(profit, showSign = true)}", maskMoney(totalCurrent), maskMoney(totalInvested), 1f, isPositive = true)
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
                                                                                    ServiceIconBadge(
                                                                                        title = "${inv.name} ${inv.kind}",
                                                                                        category = Category.RENDA,
                                                                                        size = 38.dp
                                                                                    )
                                                                                    Column {
                                                                                        Text(inv.name, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, color = ConvxColors.TextPrimary)
                                                                                        Text("${inv.kind} · ${maskMoney(inv.invested)}", fontSize = 12.sp, color = ConvxColors.TextMuted)
                                                                                    }
                                                                                }
                                                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                                                    Column(horizontalAlignment = Alignment.End) {
                                                                                        Text(maskMoney(inv.current), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = ConvxColors.TextPrimary)
                                                                                        Text("${if (pct >= 0) "+" else ""}${"%.1f".format(pct)}%", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (pct >= 0) ConvxColors.AccentEmerald else ConvxColors.AccentCoral)
                                                                                    }
                                                                                    Text("✕", fontSize = 13.sp, color = ConvxColors.AccentCoral, modifier = Modifier.clickable { investments.remove(inv); persistInvestments() }.padding(4.dp))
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

                        // Fade suave apenas na área da barra de status para o relógio ficar legível
                        val scrimColor = if (settings.isDark) Color(0xFF05060A) else Color(0xFFF3F4F8)
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .fillMaxWidth()
                                .windowInsetsTopHeight(WindowInsets.statusBars)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(scrimColor.copy(alpha = 0.85f), Color.Transparent)
                                    )
                                )
                        )

                        // Controles flutuantes do topo (olhinho + ••• à direita + cápsula de atualização)
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .fillMaxWidth()
                                .statusBarsPadding()
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                        ) {
                            Row(
                                modifier = Modifier.align(Alignment.CenterEnd),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                LiquidGlassButton(
                                    onClick = { onUpdateSettings(settings.copy(hideValues = !settings.hideValues)) },
                                    backdrop = contentBackdrop,
                                    modifier = Modifier.size(46.dp),
                                    contentPadding = PaddingValues(0.dp)
                                ) {
                                    GlassEyeIcon(
                                        hidden = settings.hideValues,
                                        color = ConvxColors.TextPrimary,
                                        size = 20.dp
                                    )
                                }
                                LiquidGlassButton(
                                    onClick = { currentScreen = AppScreen.OPTIONS },
                                    backdrop = contentBackdrop,
                                    modifier = Modifier.size(46.dp),
                                    contentPadding = PaddingValues(0.dp)
                                ) {
                                    Text("•••", color = ConvxColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            AnimatedVisibility(
                                visible = showRefreshPill,
                                enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.88f),
                                exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.88f),
                                modifier = Modifier.align(Alignment.Center)
                            ) {
                                GlassRefreshPill(
                                    isRefreshing = isRefreshing,
                                    justRefreshed = justRefreshed,
                                    pullProgress = pullFraction.coerceIn(0f, 1f),
                                    backdrop = contentBackdrop
                                )
                            }
                        }

                        // DOCK INFERIOR FLUTUANTE LIQUID GLASS + PERFIL SEPARADO (estilo Convx!)
                        FloatingGlassNavBar(
                            activeTab = activeTab,
                            onSelectTab = { activeTab = it },
                            onOpenProfile = { currentScreen = AppScreen.ACCOUNT },
                            backdrop = contentBackdrop,
                            hapticsEnabled = settings.hapticsEnabled,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                                .padding(horizontal = 14.dp, vertical = 14.dp)
                        )
                    }
                }

                // FULL-SCREEN REDESENHADA: Minha Conta (Perfil + Estatísticas + Atalhos úteis)
                AppScreen.ACCOUNT -> {
                    var nameInput by remember { mutableStateOf(settings.userName) }
                    var taglineInput by remember { mutableStateOf(settings.userTagline) }
                    var savedFeedback by remember { mutableStateOf(false) }

                    val initials = nameInput
                        .trim()
                        .split(" ")
                        .filter { it.isNotBlank() }
                        .take(2)
                        .joinToString("") { it.first().uppercase() }
                        .ifBlank { "AZ" }

                    val totalInvested = investments.sumOf { it.current }
                    val openInstallments = installments.count { it.paid < it.total }

                    FullScreenPage(title = "Minha Conta", onBack = { currentScreen = AppScreen.HOME }) {
                        // Card de Perfil com Avatar Liquid Glass
                        LiquidGlassSurface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(26.dp),
                            tintColor = ConvxColors.Surface,
                            borderColor = ConvxColors.GlassBorderSubtle,
                            contentPadding = PaddingValues(20.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(76.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.linearGradient(
                                                listOf(
                                                    ConvxColors.Accent,
                                                    ConvxColors.AccentEmerald
                                                )
                                            )
                                        )
                                        .border(1.5.dp, Color.White.copy(alpha = 0.35f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = initials,
                                        fontSize = 26.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(settings.userName, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = ConvxColors.TextPrimary)
                                    Text(settings.userTagline, fontSize = 12.5.sp, color = ConvxColors.TextSecondary)
                                    if (settings.userEmail.isNotBlank()) {
                                        Text(settings.userEmail, fontSize = 12.sp, color = ConvxColors.TextMuted)
                                    }
                                }
                            }
                        }

                        // Resumo Geral da Conta (métricas reais 2x2)
                        SectionLabel("RESUMO DA CONTA")
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                StatMiniCard(
                                    label = "Lançamentos (mês)",
                                    value = "${monthEntries.size}",
                                    accent = ConvxColors.Accent,
                                    modifier = Modifier.weight(1f)
                                )
                                StatMiniCard(
                                    label = "Diários (mês)",
                                    value = "${monthDaily.size}",
                                    accent = ConvxColors.AccentAmber,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                StatMiniCard(
                                    label = "Parcelas ativas",
                                    value = "$openInstallments",
                                    accent = ConvxColors.AccentIndigo,
                                    modifier = Modifier.weight(1f)
                                )
                                StatMiniCard(
                                    label = "Investido",
                                    value = maskMoney(totalInvested),
                                    accent = ConvxColors.AccentEmerald,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        // Editar Perfil
                        SectionLabel("PERFIL")
                        LiquidGlassSurface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(24.dp),
                            tintColor = ConvxColors.Surface,
                            borderColor = ConvxColors.GlassBorderSubtle,
                            contentPadding = PaddingValues(16.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                GlassTextField(value = nameInput, onValueChange = { nameInput = it; savedFeedback = false }, label = "Nome da conta")
                                GlassTextField(value = taglineInput, onValueChange = { taglineInput = it; savedFeedback = false }, label = "Objetivo / subtítulo")
                                LiquidGlassButton(
                                    onClick = {
                                        onUpdateSettings(
                                            settings.copy(
                                                userName = nameInput.ifBlank { "Minha Conta" },
                                                userTagline = taglineInput.ifBlank { "Controle financeiro pessoal" }
                                            )
                                        )
                                        savedFeedback = true
                                    },
                                    isActive = true,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        if (savedFeedback) "Perfil salvo ✓" else "Salvar alterações",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = ConvxColors.ActiveText
                                    )
                                }
                            }
                        }

                        // Ações Rápidas (úteis, sem duplicar o dock!)
                        SectionLabel("AÇÕES RÁPIDAS")
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                LiquidGlassButton(
                                    onClick = { editingEntry = null; currentScreen = AppScreen.ENTRY_FORM },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("+ Lançamento", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = ConvxColors.TextPrimary)
                                }
                                LiquidGlassButton(
                                    onClick = { currentScreen = AppScreen.DAILY_FORM },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("+ Gasto diário", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = ConvxColors.TextPrimary)
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                LiquidGlassButton(
                                    onClick = { currentScreen = AppScreen.INSTALLMENT_FORM },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("+ Parcela", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = ConvxColors.TextPrimary)
                                }
                                LiquidGlassButton(
                                    onClick = { currentScreen = AppScreen.INVESTMENT_FORM },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("+ Aporte", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = ConvxColors.TextPrimary)
                                }
                            }
                            LiquidGlassButton(
                                onClick = { currentScreen = AppScreen.OPTIONS },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Abrir Opções e Aparência", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = ConvxColors.Accent)
                            }
                            LiquidGlassButton(
                                onClick = {
                                    onUpdateSettings(settings.copy(isLoggedIn = false))
                                    currentScreen = AppScreen.WELCOME
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Sair da conta", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = ConvxColors.AccentCoral)
                            }
                        }
                    }
                }

                // FULL-SCREEN REDESENHADA: Opções (Estilo iOS Settings / Convx)
                AppScreen.OPTIONS -> {
                    var goalInput by remember { mutableStateOf(if (settings.monthlyGoal > 0) settings.monthlyGoal.toString() else "") }
                    var copiedSummary by remember { mutableStateOf(false) }
                    var confirmClearAll by remember { mutableStateOf(false) }

                    FullScreenPage(title = "Opções", onBack = { currentScreen = AppScreen.HOME }) {
                        // 1. Aparência (Tema + Cor de Destaque)
                        SectionLabel("APARÊNCIA")
                        LiquidGlassSurface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(24.dp),
                            tintColor = ConvxColors.Surface,
                            borderColor = ConvxColors.GlassBorderSubtle,
                            contentPadding = PaddingValues(16.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                Text("Tema", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = ConvxColors.TextPrimary)
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    LiquidGlassButton(
                                        onClick = { onUpdateSettings(settings.copy(isDark = true)) },
                                        isActive = settings.isDark,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Preto", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = if (settings.isDark) ConvxColors.ActiveText else ConvxColors.TextPrimary)
                                    }
                                    LiquidGlassButton(
                                        onClick = { onUpdateSettings(settings.copy(isDark = false)) },
                                        isActive = !settings.isDark,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Branco", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = if (!settings.isDark) ConvxColors.ActiveText else ConvxColors.TextPrimary)
                                    }
                                }

                                HorizontalDivider(color = ConvxColors.GlassBorderSubtle)
                                Text("Cor de destaque", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = ConvxColors.TextPrimary)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    AccentPreset.entries.forEach { preset ->
                                        val selected = settings.accent == preset
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(
                                                    if (selected) preset.color.copy(alpha = 0.16f)
                                                    else Color.Transparent
                                                )
                                                .border(
                                                    width = if (selected) 1.2.dp else 0.75.dp,
                                                    color = if (selected) preset.color else ConvxColors.GlassBorderSubtle,
                                                    shape = RoundedCornerShape(16.dp)
                                                )
                                                .clickable { onUpdateSettings(settings.copy(accent = preset)) }
                                                .padding(vertical = 10.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Box(Modifier.size(20.dp).background(preset.color, CircleShape))
                                            Text(preset.label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = ConvxColors.TextPrimary)
                                        }
                                    }
                                }
                            }
                        }

                        // 2. Privacidade & Experiência
                        SectionLabel("PRIVACIDADE E EXPERIÊNCIA")
                        LiquidGlassSurface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(24.dp),
                            tintColor = ConvxColors.Surface,
                            borderColor = ConvxColors.GlassBorderSubtle,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f).padding(end = 12.dp)) {
                                        Text("Ocultar valores (R$ ••••)", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = ConvxColors.TextPrimary)
                                        Text("Esconde saldos e lançamentos na tela principal", fontSize = 11.5.sp, color = ConvxColors.TextMuted)
                                    }
                                    Switch(
                                        checked = settings.hideValues,
                                        onCheckedChange = { onUpdateSettings(settings.copy(hideValues = it)) },
                                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = ConvxColors.Accent)
                                    )
                                }
                                HorizontalDivider(color = ConvxColors.GlassBorderSubtle)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f).padding(end = 12.dp)) {
                                        Text("Feedback tátil (vibração)", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = ConvxColors.TextPrimary)
                                        Text("Sensação física ao deslizar o dock Liquid Glass", fontSize = 11.5.sp, color = ConvxColors.TextMuted)
                                    }
                                    Switch(
                                        checked = settings.hapticsEnabled,
                                        onCheckedChange = { onUpdateSettings(settings.copy(hapticsEnabled = it)) },
                                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = ConvxColors.Accent)
                                    )
                                }
                            }
                        }

                        // 3. Planejamento Financeiro
                        SectionLabel("PLANEJAMENTO")
                        LiquidGlassSurface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(24.dp),
                            tintColor = ConvxColors.Surface,
                            borderColor = ConvxColors.GlassBorderSubtle,
                            contentPadding = PaddingValues(16.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    GlassTextField(
                                        value = goalInput,
                                        onValueChange = { goalInput = it },
                                        label = "Meta mensal de gastos (R$)",
                                        keyboardType = KeyboardType.Decimal,
                                        modifier = Modifier.weight(1f)
                                    )
                                    LiquidGlassButton(
                                        onClick = { onUpdateSettings(settings.copy(monthlyGoal = parseAmount(goalInput))) },
                                        isActive = true,
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp)
                                    ) {
                                        Text("OK", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = ConvxColors.ActiveText)
                                    }
                                }
                                Text("Dia de fechamento do ciclo: dia ${settings.closingDay}", fontSize = 12.5.sp, color = ConvxColors.TextSecondary)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(1, 5, 10, 15, 25).forEach { day ->
                                        LiquidGlassButton(
                                            onClick = { onUpdateSettings(settings.copy(closingDay = day)) },
                                            isActive = settings.closingDay == day,
                                            modifier = Modifier.weight(1f),
                                            contentPadding = PaddingValues(vertical = 8.dp)
                                        ) {
                                            Text("$day", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = if (settings.closingDay == day) ConvxColors.ActiveText else ConvxColors.TextPrimary)
                                        }
                                    }
                                }
                            }
                        }

                        // 4. Dados & Backup
                        SectionLabel("DADOS E BACKUP")
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            LiquidGlassButton(
                                onClick = {
                                    val inc = monthEntries.filter { it.type == EntryType.INCOME && !it.isPending }.sumOf { it.amount }
                                    val exp = monthEntries.filter { it.type == EntryType.EXPENSE && !it.isPending }.sumOf { it.amount } + monthDaily.sumOf { it.amount }
                                    val summary = buildString {
                                        appendLine("Finanças Az — ${MONTH_NAMES[currentMonth]} de $currentYear")
                                        appendLine("Conta: ${settings.userName}")
                                        appendLine("Entradas: ${formatBRL(inc)}")
                                        appendLine("Saídas: ${formatBRL(exp)}")
                                        appendLine("Saldo: ${formatBRL(inc - exp)}")
                                    }
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    cm?.setPrimaryClip(ClipData.newPlainText("Resumo Finanças Az", summary))
                                    copiedSummary = true
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    if (copiedSummary) "Resumo copiado para a área de transferência ✓" else "Copiar resumo do mês",
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (copiedSummary) ConvxColors.AccentEmerald else ConvxColors.TextPrimary
                                )
                            }

                            LiquidGlassButton(
                                onClick = {
                                    entries.removeAll { it.monthKey == currentKey }
                                    daily.removeAll { it.monthKey == currentKey }
                                    persistEntries()
                                    persistDaily()
                                    currentScreen = AppScreen.HOME
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Limpar dados de ${MONTH_NAMES[currentMonth]}", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = ConvxColors.AccentCoral)
                            }

                            LiquidGlassButton(
                                onClick = {
                                    if (!confirmClearAll) {
                                        confirmClearAll = true
                                    } else {
                                        entries.clear(); persistEntries()
                                        daily.clear(); persistDaily()
                                        installments.clear(); persistInstallments()
                                        investments.clear(); persistInvestments()
                                        confirmClearAll = false
                                        currentScreen = AppScreen.HOME
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    if (confirmClearAll) "Toque novamente para confirmar (apagar tudo)" else "Zerar todos os dados",
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = ConvxColors.AccentCoral
                                )
                            }
                        }

                        Text(
                            "Finanças Az · v1.3.6 · Dados salvos localmente",
                            fontSize = 12.sp,
                            color = ConvxColors.TextMuted,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ServiceIconBadge(
                                title = title,
                                category = category,
                                size = 50.dp
                            )
                            GlassTextField(
                                value = title,
                                onValueChange = { title = it },
                                label = "Descrição (ex: Antigravity, Claude, Spotify)",
                                modifier = Modifier.weight(1f)
                            )
                        }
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
                                    Switch(checked = isFixed, onCheckedChange = { isFixed = it }, colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = ConvxColors.Accent))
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
                                    persistEntries()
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
                                    persistEntries()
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
                                    persistDaily()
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
                                    installments.add(InstallmentItem(UUID.randomUUID().toString(), title.trim(), card.ifBlank { "Cartão" }, parseAmount(amountStr), 0, totalStr.toIntOrNull()?.coerceAtLeast(1) ?: 1, settings.accent.color))
                                    persistInstallments()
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
                                    persistInvestments()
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
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        fontSize = 11.5.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.sp,
        color = ConvxColors.TextMuted,
        modifier = Modifier.padding(start = 6.dp, top = 2.dp)
    )
}

@Composable
private fun StatMiniCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    LiquidGlassSurface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        tintColor = ConvxColors.Surface,
        borderColor = ConvxColors.GlassBorderSubtle,
        contentPadding = PaddingValues(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.size(7.dp).background(accent, CircleShape))
                Text(label, fontSize = 11.sp, color = ConvxColors.TextMuted, maxLines = 1)
            }
            Text(value, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = ConvxColors.TextPrimary, maxLines = 1)
        }
    }
}

@Composable
private fun AmbientGlassBackground(
    isDark: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val baseColor = if (isDark) Color(0xFF05060A) else Color(0xFFF3F4F8)
    Canvas(modifier = modifier.background(baseColor)) {
        val w = size.width
        val h = size.height
        if (isDark) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accentColor.copy(alpha = 0.17f), Color.Transparent),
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
                    colors = listOf(accentColor.copy(alpha = 0.15f), Color.Transparent),
                    center = Offset(w * 0.50f, h * 0.93f),
                    radius = w * 0.72f
                ),
                radius = w * 0.72f,
                center = Offset(w * 0.50f, h * 0.93f)
            )
        } else {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accentColor.copy(alpha = 0.16f), Color.Transparent),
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
 * Cápsula Dynamic-Island Liquid Glass no centro do topo (sem sobrepor o mês!).
 */
@Composable
private fun GlassRefreshPill(
    isRefreshing: Boolean,
    justRefreshed: Boolean,
    pullProgress: Float,
    backdrop: Backdrop
) {
    val isDark = ConvxColors.IsDark
    val infiniteTransition = rememberInfiniteTransition(label = "refresh_spin")
    val angle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "spinner_angle"
    )

    val label = when {
        justRefreshed -> "Atualizado"
        isRefreshing -> "Atualizando..."
        pullProgress >= 0.85f -> "Solte para atualizar"
        else -> "Puxe para atualizar"
    }

    Row(
        modifier = Modifier
            .drawBackdrop(
                backdrop = backdrop,
                shape = { Capsule() },
                effects = {
                    vibrancy()
                    blur(10f.dp.toPx())
                    lens(10f.dp.toPx(), 18f.dp.toPx(), depthEffect = true, chromaticAberration = true)
                },
                highlight = { Highlight.Default },
                onDrawSurface = {
                    drawRect(if (isDark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.60f))
                }
            )
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (justRefreshed) {
            Text("✓", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = ConvxColors.AccentEmerald)
        } else {
            val ringColor = ConvxColors.Accent
            Canvas(modifier = Modifier.size(15.dp)) {
                val sweep = if (isRefreshing) 260f else (pullProgress * 300f).coerceAtLeast(35f)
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
        }
        Text(
            text = label,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (justRefreshed) ConvxColors.AccentEmerald else ConvxColors.TextPrimary
        )
    }
}

@Composable
private fun RefreshingShimmerContent() {
    val isDark = ConvxColors.IsDark
    val infiniteTransition = rememberInfiniteTransition(label = "shimmer")
    val shimmerX by infiniteTransition.animateFloat(
        initialValue = -300f,
        targetValue = 1100f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 950, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_x"
    )

    val shimmerBrush = Brush.linearGradient(
        colors = if (isDark) {
            listOf(Color.White.copy(alpha = 0.05f), Color.White.copy(alpha = 0.14f), Color.White.copy(alpha = 0.05f))
        } else {
            listOf(Color.Black.copy(alpha = 0.04f), Color.Black.copy(alpha = 0.10f), Color.Black.copy(alpha = 0.04f))
        },
        start = Offset(shimmerX, 0f),
        end = Offset(shimmerX + 360f, 180f)
    )

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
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
        Box(Modifier.fillMaxWidth().height(54.dp).clip(RoundedCornerShape(22.dp)).background(shimmerBrush))
        Box(Modifier.fillMaxWidth().height(110.dp).clip(RoundedCornerShape(22.dp)).background(shimmerBrush))
    }
}

@Composable
internal fun FullScreenPage(
    title: String,
    onBack: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val pageBackdrop = rememberLayerBackdrop()
    val scrollState = rememberScrollState()
    val isDark = ConvxColors.IsDark
    val accentColor = ConvxColors.Accent
    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(modifier = Modifier.fillMaxSize()) {
        // Conteúdo full-bleed edge-to-edge (passa por trás da status bar e do botão flutuante)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(pageBackdrop)
        ) {
            AmbientGlassBackground(
                isDark = isDark,
                accentColor = accentColor,
                modifier = Modifier.fillMaxSize()
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 16.dp)
                    .imePadding(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Spacer(Modifier.height(topInset + 14.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .padding(start = 58.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(
                        text = title,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = ConvxColors.TextPrimary
                    )
                }
                content()
                Spacer(Modifier.height(bottomInset + 32.dp))
            }
        }

        // Botão voltar Liquid Glass flutuante (mesmo estilo do ••• no Dashboard)
        LiquidGlassButton(
            onClick = onBack,
            backdrop = pageBackdrop,
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(start = 16.dp, top = 14.dp)
                .size(46.dp),
            contentPadding = PaddingValues(0.dp)
        ) {
            GlassChevronIcon(pointsRight = false, color = ConvxColors.TextPrimary, size = 19.dp)
        }
    }
}

@Composable
private fun GlassEyeIcon(
    hidden: Boolean,
    color: Color,
    size: androidx.compose.ui.unit.Dp = 20.dp
) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = Stroke(width = w * 0.095f, cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round)

        val eyePath = androidx.compose.ui.graphics.Path().apply {
            moveTo(w * 0.08f, h * 0.50f)
            quadraticTo(w * 0.50f, h * 0.12f, w * 0.92f, h * 0.50f)
            quadraticTo(w * 0.50f, h * 0.88f, w * 0.08f, h * 0.50f)
            close()
        }
        drawPath(eyePath, color = color, style = stroke)

        if (!hidden) {
            drawCircle(
                color = color,
                radius = w * 0.145f,
                center = Offset(w * 0.50f, h * 0.50f)
            )
        } else {
            drawCircle(
                color = color.copy(alpha = 0.45f),
                radius = w * 0.13f,
                center = Offset(w * 0.50f, h * 0.50f),
                style = stroke
            )
            drawLine(
                color = color,
                start = Offset(w * 0.18f, h * 0.82f),
                end = Offset(w * 0.82f, h * 0.18f),
                strokeWidth = w * 0.105f,
                cap = StrokeCap.Round
            )
        }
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
            focusedBorderColor = ConvxColors.Accent,
            unfocusedBorderColor = ConvxColors.GlassBorder,
            focusedLabelColor = ConvxColors.Accent,
            unfocusedLabelColor = ConvxColors.TextMuted
        ),
        modifier = modifier
    )
}

@Composable
private fun HeroBalanceCard(
    label: String,
    balanceText: String,
    subtitle: String,
    incomeText: String,
    expenseText: String,
    progress: Float,
    isPositive: Boolean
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
        Text(balanceText, fontSize = 36.sp, fontWeight = FontWeight.Bold, color = if (isPositive) ConvxColors.AccentEmerald else ConvxColors.TextPrimary)
        Box(Modifier.fillMaxWidth().height(5.dp).clip(CircleShape).background(ConvxColors.GlassBorderSubtle)) {
            Box(Modifier.fillMaxWidth(progress.coerceIn(0f, 1f)).fillMaxHeight().background(if (isPositive) ConvxColors.AccentEmerald else ConvxColors.Accent, CircleShape))
        }
        Text(subtitle, fontSize = 12.5.sp, color = ConvxColors.TextSecondary)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            LiquidGlassChip(modifier = Modifier.weight(1f)) {
                Column {
                    Text("ENTRA", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = ConvxColors.TextMuted)
                    Text(incomeText, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = ConvxColors.AccentEmerald)
                }
            }
            LiquidGlassChip(modifier = Modifier.weight(1f)) {
                Column {
                    Text("SAI", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = ConvxColors.TextMuted)
                    Text(expenseText, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = ConvxColors.TextPrimary)
                }
            }
        }
    }
}
