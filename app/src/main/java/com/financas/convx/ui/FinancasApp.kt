package com.financas.convx.ui

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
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
import com.financas.convx.data.PdfReportGenerator
import com.financas.convx.data.StatementImporter
import com.financas.convx.data.UserSettings
import com.financas.convx.model.*
import com.financas.convx.notifications.BankNotificationParser
import com.financas.convx.notifications.DueReminderManager
import com.financas.convx.ui.components.CategoryDonutChart
import com.financas.convx.ui.components.DonutSlice
import com.financas.convx.ui.components.FloatingGlassNavBar
import com.financas.convx.ui.components.GlassChevronIcon
import com.financas.convx.ui.components.LiquidGlassButton
import com.financas.convx.ui.components.LiquidGlassChip
import com.financas.convx.ui.components.LiquidGlassSurface
import com.financas.convx.ui.components.LocalBgBackdrop
import com.financas.convx.ui.components.MonthlyBarPoint
import com.financas.convx.ui.components.MonthlyComparisonChart
import com.financas.convx.ui.components.ServiceIconBadge
import com.financas.convx.ui.theme.AccentPreset
import com.financas.convx.ui.theme.ConvxColors
import com.financas.convx.widget.FinancasWidgetProvider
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

internal val MONTH_NAMES = listOf(
    "Janeiro", "Fevereiro", "Março", "Abril", "Maio", "Junho",
    "Julho", "Agosto", "Setembro", "Outubro", "Novembro", "Dezembro"
)

internal val MONTH_SHORT = listOf(
    "Jan", "Fev", "Mar", "Abr", "Mai", "Jun",
    "Jul", "Ago", "Set", "Out", "Nov", "Dez"
)

private enum class EntryFilter(val label: String) {
    ALL("Todos"),
    FIXED("Fixos"),
    VARIABLE("Variáveis"),
    PENDING("Pendentes")
}

private enum class AppScreen {
    WELCOME,
    LOGIN,
    REGISTER,
    HOME,
    ACCOUNT,
    OPTIONS,
    BANK_SYNC,
    CARDS,
    SPLITS,
    INSIGHTS,
    SHARED_GOALS,
    ENTRY_FORM,
    DAILY_FORM,
    INSTALLMENT_FORM,
    INVESTMENT_FORM,
    GOAL_FORM
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FinancasApp(
    storage: FinanceStorage,
    settings: UserSettings,
    onUpdateSettings: (UserSettings) -> Unit,
    onRequestBiometricAuth: (onSuccess: () -> Unit, onError: (String) -> Unit) -> Unit = { ok, _ -> ok() },
    initialAction: String? = null
) {
    val context = LocalContext.current
    val now = remember { Calendar.getInstance() }
    val scope = rememberCoroutineScope()

    val hasFirebaseSession = remember { com.financas.convx.data.FirebaseSyncManager.currentUser != null }
    val effectiveLoggedIn = settings.isLoggedIn || hasFirebaseSession

    var isUnlocked by remember { mutableStateOf(!settings.biometricLock || !effectiveLoggedIn) }
    var bioError by remember { mutableStateOf<String?>(null) }

    var isRefreshing by remember { mutableStateOf(false) }
    var justRefreshed by remember { mutableStateOf(false) }
    var currentScreen by remember {
        mutableStateOf(
            when {
                !effectiveLoggedIn -> AppScreen.WELCOME
                initialAction == FinancasWidgetProvider.ACTION_NEW_ENTRY -> AppScreen.ENTRY_FORM
                initialAction == FinancasWidgetProvider.ACTION_NEW_DAILY -> AppScreen.DAILY_FORM
                else -> AppScreen.HOME
            }
        )
    }
    var activeTab by remember { mutableStateOf(FinanceTab.ORCAMENTO) }
    var currentMonth by remember { mutableIntStateOf(now.get(Calendar.MONTH)) }
    var currentYear by remember { mutableIntStateOf(now.get(Calendar.YEAR)) }
    var showCategoryDetails by remember { mutableStateOf(false) }

    // Busca, filtros e desfazer exclusão
    var searchQuery by remember { mutableStateOf("") }
    var entryFilter by remember { mutableStateOf(EntryFilter.ALL) }
    var selectedWalletFilter by remember { mutableStateOf<WalletAccount?>(null) }
    var lastDeletedEntry by remember { mutableStateOf<BudgetEntry?>(null) }
    var statusBanner by remember { mutableStateOf<String?>(null) }

    fun showToast(msg: String) {
        statusBanner = msg
        scope.launch {
            delay(3200)
            if (statusBanner == msg) statusBanner = null
        }
    }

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
    val goals = remember { mutableStateListOf<SavingsGoal>().apply { addAll(storage.loadGoals()) } }
    val cards = remember { mutableStateListOf<CreditCard>().apply { addAll(storage.loadCards()) } }
    val splits = remember { mutableStateListOf<SplitDebt>().apply { addAll(storage.loadSplits()) } }
    val categoryLimits = remember { mutableStateMapOf<Category, Double>().apply { putAll(storage.loadCategoryLimits()) } }

    fun persistEntries() = storage.saveEntries(entries.toList())
    fun persistDaily() = storage.saveDaily(daily.toList())
    fun persistInstallments() = storage.saveInstallments(installments.toList())
    fun persistInvestments() = storage.saveInvestments(investments.toList())
    fun persistGoals() = storage.saveGoals(goals.toList())
    fun persistCards() = storage.saveCards(cards.toList())
    fun persistSplits() = storage.saveSplits(splits.toList())
    fun persistCategoryLimits() = storage.saveCategoryLimits(categoryLimits.toMap())

    fun importFixedFromPreviousMonth(targetYear: Int, targetMonth: Int): Int {
        val targetKey = "$targetYear-$targetMonth"
        var y = targetYear
        var m = targetMonth
        var sourceFixed: List<BudgetEntry> = emptyList()
        repeat(12) {
            if (m == 0) { m = 11; y-- } else m--
            val key = "$y-$m"
            val found = entries.filter { it.monthKey == key && it.isFixed }
            if (found.isNotEmpty() && sourceFixed.isEmpty()) {
                sourceFixed = found
            }
        }
        if (sourceFixed.isEmpty()) return 0
        val existingKeys = entries.filter { it.monthKey == targetKey }
            .map { "${it.title.trim().lowercase()}|${it.type.name}" }
            .toSet()
        var added = 0
        sourceFixed.forEach { src ->
            val sig = "${src.title.trim().lowercase()}|${src.type.name}"
            if (sig !in existingKeys) {
                entries.add(
                    src.copy(
                        id = UUID.randomUUID().toString(),
                        monthKey = targetKey,
                        isPending = false
                    )
                )
                added++
            }
        }
        if (added > 0) persistEntries()
        return added
    }

    // Launchers SAF (Backup JSON, Restaurar JSON, Exportar CSV) e Permissão de Notificação
    val exportJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(storage.exportAllToJson().toByteArray(Charsets.UTF_8))
                }
                showToast("Backup JSON salvo com sucesso ✓")
            }.onFailure { showToast("Não foi possível salvar o backup.") }
        }
    }

    val importJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: ""
                if (storage.importAllFromJson(raw)) {
                    entries.clear(); entries.addAll(storage.loadEntries())
                    daily.clear(); daily.addAll(storage.loadDaily())
                    installments.clear(); installments.addAll(storage.loadInstallments())
                    investments.clear(); investments.addAll(storage.loadInvestments())
                    goals.clear(); goals.addAll(storage.loadGoals())
                    cards.clear(); cards.addAll(storage.loadCards())
                    splits.clear(); splits.addAll(storage.loadSplits())
                    categoryLimits.clear(); categoryLimits.putAll(storage.loadCategoryLimits())
                    onUpdateSettings(storage.loadSettings().copy(isLoggedIn = true))
                    showToast("Backup restaurado com sucesso ✓")
                } else {
                    showToast("Arquivo de backup inválido.")
                }
            }.onFailure { showToast("Erro ao ler o arquivo de backup.") }
        }
    }

    val currentKey = "$currentYear-$currentMonth"
    val monthEntries by remember(currentKey) {
        derivedStateOf { entries.filter { it.monthKey == currentKey } }
    }
    val monthDaily by remember(currentKey) {
        derivedStateOf { daily.filter { it.monthKey == currentKey } }
    }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            runCatching {
                val csv = storage.exportMonthToCsv(monthEntries, monthDaily, "${MONTH_NAMES[currentMonth]} $currentYear")
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(csv.toByteArray(Charsets.UTF_8))
                }
                showToast("Planilha CSV exportada ✓")
            }.onFailure { showToast("Erro ao exportar CSV.") }
        }
    }

    val notifPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            DueReminderManager.scheduleDailyCheck(context)
            showToast("Lembretes de vencimento ativados ✓")
        } else {
            showToast("Permissão de notificação negada.")
        }
    }

    LaunchedEffect(settings.biometricLock, settings.isLoggedIn) {
        if (settings.isLoggedIn && settings.biometricLock && !isUnlocked) {
            onRequestBiometricAuth(
                { isUnlocked = true; bioError = null },
                { err -> bioError = err }
            )
        }
    }

    val pendingCaptures = remember { mutableStateListOf<CapturedTransaction>().apply { addAll(storage.loadPendingCaptures()) } }
    var selectedImportWallet by remember { mutableStateOf(WalletAccount.NUBANK) }

    fun refreshPendingCaptures() {
        pendingCaptures.clear()
        pendingCaptures.addAll(storage.loadPendingCaptures())
        // Recarrega entries caso o listener tenha salvo automaticamente em segundo plano
        val latest = storage.loadEntries()
        if (latest.size != entries.size) {
            entries.clear()
            entries.addAll(latest)
        }
    }

    fun approveCapture(cap: CapturedTransaction) {
        entries.add(
            BudgetEntry(
                id = UUID.randomUUID().toString(),
                title = cap.title,
                category = cap.category,
                type = cap.type,
                amount = cap.amount,
                isFixed = false,
                isPending = false,
                monthKey = currentKey,
                wallet = cap.wallet
            )
        )
        persistEntries()
        pendingCaptures.removeAll { it.id == cap.id }
        storage.savePendingCaptures(pendingCaptures.toList())
    }

    val importStatementLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: ""
                val imported = StatementImporter.parseStatement(
                    rawContent = raw,
                    wallet = selectedImportWallet,
                    fallbackYear = currentYear,
                    fallbackMonth = currentMonth
                )
                if (imported.isEmpty()) {
                    showToast("Nenhuma transação encontrada no arquivo.")
                } else {
                    val existingSigs = entries.map {
                        "${it.monthKey}|${it.title.trim().lowercase()}|${"%.2f".format(it.amount)}|${it.type.name}"
                    }.toMutableSet()
                    var added = 0
                    imported.forEach { item ->
                        val sig = "${item.monthKey}|${item.title.trim().lowercase()}|${"%.2f".format(item.amount)}|${item.type.name}"
                        if (sig !in existingSigs) {
                            entries.add(item)
                            existingSigs.add(sig)
                            added++
                        }
                    }
                    if (added > 0) persistEntries()
                    showToast("$added transação(ões) importada(s) do extrato ✓")
                }
            }.onFailure { showToast("Erro ao ler o extrato bancário.") }
        }
    }

    val exportPdfLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    PdfReportGenerator.generateMonthlyReport(
                        output = out,
                        monthLabel = "${MONTH_NAMES[currentMonth]} de $currentYear",
                        accountName = settings.userName,
                        monthEntries = monthEntries,
                        monthDaily = monthDaily
                    )
                }
                showToast("Relatório PDF salvo com sucesso ✓")
            }.onFailure { showToast("Erro ao gerar relatório PDF.") }
        }
    }

    var avatarBitmap by remember { mutableStateOf(storage.loadProfileAvatarBitmap()) }
    val pickAvatarLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            if (storage.saveProfileAvatar(uri)) {
                avatarBitmap = storage.loadProfileAvatarBitmap()
                showToast("Foto de perfil atualizada ✓")
            } else {
                showToast("Não foi possível carregar essa imagem.")
            }
        }
    }

    var firebaseUser by remember { mutableStateOf(com.financas.convx.data.FirebaseSyncManager.currentUser) }
    var isCloudBusy by remember { mutableStateOf(false) }
    var lastCloudSyncMs by remember { mutableStateOf(storage.getLastCloudSyncMillis()) }

    val sharedGoals = remember { mutableStateListOf<SharedGoal>() }
    var isSharedGoalsBusy by remember { mutableStateOf(false) }
    var availableUpdate by remember { mutableStateOf<com.financas.convx.data.AppReleaseInfo?>(null) }
    var updateProgressText by remember { mutableStateOf<String?>(null) }
    var dismissedPriceAlerts by remember { mutableStateOf(storage.getDismissedPriceAlerts()) }

    val installedVersionName = remember {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.8.0"
        }.getOrDefault("1.8.0")
    }

    fun reloadAllFromStorage() {
        entries.clear(); entries.addAll(storage.loadEntries())
        daily.clear(); daily.addAll(storage.loadDaily())
        installments.clear(); installments.addAll(storage.loadInstallments())
        investments.clear(); investments.addAll(storage.loadInvestments())
        goals.clear(); goals.addAll(storage.loadGoals())
        cards.clear(); cards.addAll(storage.loadCards())
        splits.clear(); splits.addAll(storage.loadSplits())
        categoryLimits.clear(); categoryLimits.putAll(storage.loadCategoryLimits())
    }

    fun refreshSharedGoals() {
        if (firebaseUser == null) return
        scope.launch {
            isSharedGoalsBusy = true
            com.financas.convx.data.FirebaseSyncManager.listMySharedGoals().onSuccess { list ->
                sharedGoals.clear()
                sharedGoals.addAll(list)
            }.onFailure {
                showToast("Não foi possível carregar metas compartilhadas.")
            }
            isSharedGoalsBusy = false
        }
    }

    fun startAppUpdateInstall(release: com.financas.convx.data.AppReleaseInfo) {
        if (updateProgressText != null) return
        scope.launch {
            updateProgressText = "Iniciando download..."
            val res = com.financas.convx.data.UpdateManager.downloadAndInstall(context, release) { msg ->
                updateProgressText = msg
            }
            res.onFailure { err ->
                showToast("Erro ao atualizar: ${err.message ?: "tente novamente"}")
            }
            updateProgressText = null
        }
    }

    fun startGoogleSignIn(navigateHomeOnSuccess: Boolean) {
        val activity = context as? android.app.Activity
        if (activity == null) {
            showToast("Não foi possível abrir o login do Google.")
            return
        }
        scope.launch {
            isCloudBusy = true
            val res = com.financas.convx.data.FirebaseSyncManager.signInWithGoogle(activity)
            res.onSuccess { user ->
                firebaseUser = user
                val updated = settings.copy(
                    userName = user.displayName?.takeIf { it.isNotBlank() } ?: settings.userName,
                    userEmail = user.email?.takeIf { it.isNotBlank() } ?: settings.userEmail,
                    isLoggedIn = true
                )
                onUpdateSettings(updated)

                // Baixa foto da conta Google automaticamente (em background)
                val photoUrl = user.photoUrl?.toString()
                if (!photoUrl.isNullOrBlank()) {
                    val downloaded = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                        storage.saveProfileAvatarFromUrl(photoUrl)
                    }
                    if (downloaded) {
                        avatarBitmap = storage.loadProfileAvatarBitmap()
                    }
                }

                // Sincroniza perfil e faz merge inteligente com a nuvem
                com.financas.convx.data.FirebaseSyncManager.syncProfile(user, updated)
                val pullRes = com.financas.convx.data.FirebaseSyncManager.pullBackupIfExists(storage, pushIfMissing = true)
                pullRes.onSuccess { restored ->
                    if (restored) {
                        reloadAllFromStorage()
                        onUpdateSettings(
                            storage.loadSettings().copy(
                                userName = user.displayName?.takeIf { it.isNotBlank() } ?: updated.userName,
                                userEmail = user.email?.takeIf { it.isNotBlank() } ?: updated.userEmail,
                                isLoggedIn = true
                            )
                        )
                        showToast("Conectado ao Google e dados sincronizados ✓")
                    } else {
                        showToast("Conectado ao Google · Backup salvo na nuvem ✓")
                    }
                    lastCloudSyncMs = storage.getLastCloudSyncMillis()
                }.onFailure {
                    showToast("Conectado ao Google ✓ (nuvem aguardando conexão)")
                }

                if (navigateHomeOnSuccess) {
                    currentScreen = AppScreen.HOME
                }
            }.onFailure { err ->
                if (err !is androidx.credentials.exceptions.GetCredentialCancellationException) {
                    showToast("Login Google cancelado ou indisponível.")
                }
            }
            isCloudBusy = false
        }
    }

    // Listener em tempo real do Firestore para receber alterações de outros dispositivos
    DisposableEffect(firebaseUser?.uid) {
        val reg = if (firebaseUser != null) {
            com.financas.convx.data.FirebaseSyncManager.listenForRemoteChanges(storage) {
                scope.launch {
                    reloadAllFromStorage()
                    lastCloudSyncMs = storage.getLastCloudSyncMillis()
                }
            }
        } else null
        onDispose { reg?.remove() }
    }

    // Auto-sync silencioso para Firestore (debounce 2.5s) quando conectado ao Google
    LaunchedEffect(
        firebaseUser?.uid,
        entries.size,
        daily.size,
        installments.size,
        investments.size,
        goals.size,
        cards.size,
        splits.size,
        categoryLimits.size,
        settings
    ) {
        if (firebaseUser != null) {
            kotlinx.coroutines.delay(2500)
            com.financas.convx.data.FirebaseSyncManager.pushBackup(storage).onSuccess {
                lastCloudSyncMs = storage.getLastCloudSyncMillis()
            }
        }
    }

    LaunchedEffect(Unit) {
        if (firebaseUser != null && !settings.isLoggedIn) {
            onUpdateSettings(settings.copy(isLoggedIn = true))
        }
        if (settings.dueRemindersEnabled) {
            DueReminderManager.checkAndNotify(context, notifyEvenIfEmpty = false)
        }
        refreshPendingCaptures()

        // Verificação automática de atualização in-app (1x por dia)
        val nowMs = System.currentTimeMillis()
        if (nowMs - storage.getLastUpdateCheck() >= 24L * 60L * 60L * 1000L) {
            storage.setLastUpdateCheck(nowMs)
            com.financas.convx.data.UpdateManager.checkForUpdate(installedVersionName).onSuccess { info ->
                if (info != null) availableUpdate = info
            }
        }
    }

    var editingEntry by remember { mutableStateOf<BudgetEntry?>(null) }
    var editingCaptureId by remember { mutableStateOf<String?>(null) }
    var editingDaily by remember { mutableStateOf<DailyExpense?>(null) }
    var editingInstallment by remember { mutableStateOf<InstallmentItem?>(null) }
    var editingInvestment by remember { mutableStateOf<InvestmentItem?>(null) }
    var editingGoal by remember { mutableStateOf<SavingsGoal?>(null) }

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

            if (settings.isLoggedIn && settings.biometricLock && !isUnlocked) {
                BiometricLockScreen(
                    userName = settings.userName,
                    errorMessage = bioError,
                    onUnlockClick = {
                        bioError = null
                        onRequestBiometricAuth(
                            { isUnlocked = true; bioError = null },
                            { err -> bioError = err }
                        )
                    }
                )
                return@Box
            }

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
                        },
                        onGoogleSignIn = { startGoogleSignIn(navigateHomeOnSuccess = true) },
                        isGoogleLoading = isCloudBusy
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
                    val showRefreshPill by remember {
                        derivedStateOf { isRefreshing || justRefreshed || pullState.distanceFraction > 0.12f }
                    }
                    val activePriceAlert by remember {
                        derivedStateOf {
                            detectSubscriptions(entries.toList(), daily.toList())
                                .firstOrNull { it.priceChanged && it.alertKey !in dismissedPriceAlerts }
                        }
                    }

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
                                        refreshPendingCaptures()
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
                                            // Overscroll elástico suave lido só na fase de desenho (zero recomposição)
                                            val pullFrac = pullState.distanceFraction.coerceIn(0f, 1.3f)
                                            translationY = pullFrac * 26.dp.toPx()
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
                                                    val nextKey = "$currentYear-$currentMonth"
                                                    if (settings.autoRepeatFixed && entries.none { it.monthKey == nextKey }) {
                                                        val imported = importFixedFromPreviousMonth(currentYear, currentMonth)
                                                        if (imported > 0) {
                                                            showToast("$imported item(ns) fixo(s) repetido(s) automaticamente ✓")
                                                        }
                                                    }
                                                },
                                                modifier = Modifier.size(44.dp),
                                                contentPadding = PaddingValues(0.dp)
                                            ) {
                                                GlassChevronIcon(pointsRight = true, color = ConvxColors.TextPrimary, size = 19.dp)
                                            }
                                        }
                                    }

                                    // Banner de atualização in-app disponível (GitHub Releases)
                                    val pendingUpdate = availableUpdate
                                    if (pendingUpdate != null) {
                                        item {
                                            LiquidGlassSurface(
                                                modifier = Modifier.fillMaxWidth(),
                                                shape = RoundedCornerShape(20.dp),
                                                tintColor = ConvxColors.Accent.copy(alpha = 0.14f),
                                                borderColor = ConvxColors.Accent.copy(alpha = 0.45f),
                                                contentPadding = PaddingValues(14.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            "Atualização v${pendingUpdate.versionName} disponível",
                                                            fontSize = 13.5.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = ConvxColors.TextPrimary
                                                        )
                                                        Text(
                                                            updateProgressText ?: "Toque para baixar e instalar",
                                                            fontSize = 11.5.sp,
                                                            color = ConvxColors.TextSecondary
                                                        )
                                                    }
                                                    LiquidGlassButton(
                                                        onClick = { startAppUpdateInstall(pendingUpdate) },
                                                        isActive = true,
                                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                                                    ) {
                                                        Text(
                                                            if (updateProgressText != null) "Baixando..." else "Instalar",
                                                            fontSize = 12.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = ConvxColors.ActiveText
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    // Alerta de mudança de preço em assinaturas recorrentes (cacheado via derivedStateOf)
                                    val priceAlert = activePriceAlert
                                    if (priceAlert != null && priceAlert.previousAmount != null) {
                                        item {
                                            LiquidGlassSurface(
                                                modifier = Modifier.fillMaxWidth(),
                                                shape = RoundedCornerShape(20.dp),
                                                tintColor = ConvxColors.AccentAmber.copy(alpha = 0.12f),
                                                borderColor = ConvxColors.AccentAmber.copy(alpha = 0.42f),
                                                contentPadding = PaddingValues(14.dp)
                                            ) {
                                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    Text(
                                                        "Reajuste detectado: ${priceAlert.title}",
                                                        fontSize = 13.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = ConvxColors.AccentAmber
                                                    )
                                                    Text(
                                                        "Foi de ${maskMoney(priceAlert.previousAmount)} para ${maskMoney(priceAlert.latestAmount)}.",
                                                        fontSize = 12.sp,
                                                        color = ConvxColors.TextSecondary
                                                    )
                                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                        LiquidGlassButton(
                                                            onClick = { currentScreen = AppScreen.INSIGHTS },
                                                            isActive = true,
                                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                                        ) {
                                                            Text("Ver assinaturas", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = ConvxColors.ActiveText)
                                                        }
                                                        LiquidGlassButton(
                                                            onClick = {
                                                                storage.dismissPriceAlert(priceAlert.alertKey)
                                                                dismissedPriceAlerts = storage.getDismissedPriceAlerts()
                                                            },
                                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                                        ) {
                                                            Text("Dispensar", fontSize = 12.sp, color = ConvxColors.TextSecondary)
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    // Atalhos rápidos para ferramentas avançadas
                                    item {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            listOf(
                                                "Cartões" to AppScreen.CARDS,
                                                "Dividir" to AppScreen.SPLITS,
                                                "Anual" to AppScreen.INSIGHTS,
                                                "Metas Cloud" to AppScreen.SHARED_GOALS
                                            ).forEach { (label, target) ->
                                                LiquidGlassButton(
                                                    onClick = { currentScreen = target },
                                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                                                ) {
                                                    Text(
                                                        text = label,
                                                        fontSize = 12.5.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = ConvxColors.TextPrimary
                                                    )
                                                }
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
                                                                isPositive = balance >= 0,
                                                                hideValues = settings.hideValues,
                                                                monthlyGoal = settings.monthlyGoal,
                                                                spentAmount = totalExpense,
                                                                maskMoney = ::maskMoney
                                                            )

                                                            if (pendingCaptures.isNotEmpty()) {
                                                                LiquidGlassSurface(
                                                                    modifier = Modifier
                                                                        .fillMaxWidth()
                                                                        .clickable { currentScreen = AppScreen.BANK_SYNC },
                                                                    shape = RoundedCornerShape(22.dp),
                                                                    tintColor = ConvxColors.Accent.copy(alpha = if (settings.isDark) 0.18f else 0.12f),
                                                                    borderColor = ConvxColors.Accent.copy(alpha = 0.40f),
                                                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
                                                                ) {
                                                                    Row(
                                                                        modifier = Modifier.fillMaxWidth(),
                                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                                        verticalAlignment = Alignment.CenterVertically
                                                                    ) {
                                                                        Column(Modifier.weight(1f)) {
                                                                            Text(
                                                                                "${pendingCaptures.size} captura(s) bancária(s)",
                                                                                fontSize = 14.sp,
                                                                                fontWeight = FontWeight.Bold,
                                                                                color = ConvxColors.TextPrimary
                                                                            )
                                                                            Text(
                                                                                "Toque para revisar e aprovar em 1 toque",
                                                                                fontSize = 12.sp,
                                                                                color = ConvxColors.TextSecondary
                                                                            )
                                                                        }
                                                                        Text(
                                                                            "Revisar →",
                                                                            fontSize = 13.sp,
                                                                            fontWeight = FontWeight.Bold,
                                                                            color = ConvxColors.Accent
                                                                        )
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
                                                                Column {
                                                                    Row(
                                                                        modifier = Modifier
                                                                            .fillMaxWidth()
                                                                            .clickable { showCategoryDetails = !showCategoryDetails },
                                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                                        verticalAlignment = Alignment.CenterVertically
                                                                    ) {
                                                                        Text("Gráficos e detalhes", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = ConvxColors.TextPrimary)
                                                                        Text(
                                                                            if (showCategoryDetails) "Ocultar ▴" else "Ver gráficos ▾",
                                                                            fontSize = 13.sp,
                                                                            fontWeight = FontWeight.SemiBold,
                                                                            color = ConvxColors.Accent
                                                                        )
                                                                    }
                                                                    AnimatedVisibility(visible = showCategoryDetails) {
                                                                        val categoryTotals = remember(monthEntries, monthDaily) {
                                                                            val map = mutableMapOf<Category, Double>()
                                                                            monthEntries.filter { it.type == EntryType.EXPENSE && !it.isPending }
                                                                                .forEach { map[it.category] = (map[it.category] ?: 0.0) + it.amount }
                                                                            monthDaily.forEach { map[it.category] = (map[it.category] ?: 0.0) + it.amount }
                                                                            map.entries
                                                                                .filter { it.value > 0.0 }
                                                                                .sortedByDescending { it.value }
                                                                                .map { (cat, sum) -> DonutSlice(cat.name, cat.label, sum, cat.color) }
                                                                        }
                                                                        val walletTotals = remember(monthEntries, monthDaily) {
                                                                            val map = mutableMapOf<WalletAccount, Double>()
                                                                            monthEntries.filter { it.type == EntryType.EXPENSE && !it.isPending }
                                                                                .forEach { map[it.wallet] = (map[it.wallet] ?: 0.0) + it.amount }
                                                                            monthDaily.forEach { map[it.wallet] = (map[it.wallet] ?: 0.0) + it.amount }
                                                                            map.entries.filter { it.value > 0.0 }.sortedByDescending { it.value }
                                                                        }
                                                                        val sixMonthPoints = remember(entries.toList(), daily.toList(), currentMonth, currentYear) {
                                                                            (5 downTo 0).map { back ->
                                                                                val cal = Calendar.getInstance().apply {
                                                                                    set(Calendar.YEAR, currentYear)
                                                                                    set(Calendar.MONTH, currentMonth)
                                                                                    add(Calendar.MONTH, -back)
                                                                                }
                                                                                val k = "${cal.get(Calendar.YEAR)}-${cal.get(Calendar.MONTH)}"
                                                                                val inc = entries.filter { it.monthKey == k && it.type == EntryType.INCOME && !it.isPending }.sumOf { it.amount }
                                                                                val exp = entries.filter { it.monthKey == k && it.type == EntryType.EXPENSE && !it.isPending }.sumOf { it.amount } +
                                                                                    daily.filter { it.monthKey == k }.sumOf { it.amount }
                                                                                MonthlyBarPoint(MONTH_SHORT[cal.get(Calendar.MONTH)], inc, exp)
                                                                            }
                                                                        }

                                                                        Column(
                                                                            modifier = Modifier.padding(top = 14.dp),
                                                                            verticalArrangement = Arrangement.spacedBy(16.dp)
                                                                        ) {
                                                                            if (categoryTotals.isEmpty()) {
                                                                                Text("Nenhum gasto registrado neste mês.", fontSize = 12.5.sp, color = ConvxColors.TextMuted)
                                                                            } else {
                                                                                CategoryDonutChart(
                                                                                    slices = categoryTotals,
                                                                                    formatValue = { maskMoney(it) }
                                                                                )
                                                                            }

                                                                            if (walletTotals.isNotEmpty()) {
                                                                                HorizontalDivider(color = ConvxColors.GlassBorderSubtle)
                                                                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                                                    Text("Por conta / cartão", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = ConvxColors.TextPrimary)
                                                                                    walletTotals.forEach { (wallet, sum) ->
                                                                                        Row(
                                                                                            modifier = Modifier.fillMaxWidth(),
                                                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                                                            verticalAlignment = Alignment.CenterVertically
                                                                                        ) {
                                                                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                                                                Box(Modifier.size(8.dp).background(wallet.color, CircleShape))
                                                                                                Text(wallet.label, fontSize = 13.sp, color = ConvxColors.TextPrimary)
                                                                                            }
                                                                                            Text(maskMoney(sum), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = ConvxColors.TextSecondary)
                                                                                        }
                                                                                    }
                                                                                }
                                                                            }

                                                                            HorizontalDivider(color = ConvxColors.GlassBorderSubtle)
                                                                            MonthlyComparisonChart(points = sixMonthPoints)

                                                                            // Projeção dos próximos 3 meses (Fixos + Parcelas ativas)
                                                                            val fixedIncomeProj = monthEntries.filter { it.isFixed && it.type == EntryType.INCOME }.sumOf { it.amount }
                                                                            val fixedExpenseProj = monthEntries.filter { it.isFixed && it.type == EntryType.EXPENSE }.sumOf { it.amount }
                                                                            if (fixedIncomeProj > 0.0 || fixedExpenseProj > 0.0 || installments.any { it.paid < it.total }) {
                                                                                HorizontalDivider(color = ConvxColors.GlassBorderSubtle)
                                                                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                                                    Text("Projeção (próximos 3 meses)", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = ConvxColors.TextPrimary)
                                                                                    (1..3).forEach { ahead ->
                                                                                        val cal = Calendar.getInstance().apply {
                                                                                            set(Calendar.YEAR, currentYear)
                                                                                            set(Calendar.MONTH, currentMonth)
                                                                                            add(Calendar.MONTH, ahead)
                                                                                        }
                                                                                        val mName = "${MONTH_SHORT[cal.get(Calendar.MONTH)]}/${cal.get(Calendar.YEAR) % 100}"
                                                                                        val instAhead = installments
                                                                                            .filter { (it.total - it.paid) >= ahead }
                                                                                            .sumOf { it.monthlyAmount }
                                                                                        val committed = fixedExpenseProj + instAhead
                                                                                        val projBalance = fixedIncomeProj - committed
                                                                                        Row(
                                                                                            modifier = Modifier.fillMaxWidth(),
                                                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                                                            verticalAlignment = Alignment.CenterVertically
                                                                                        ) {
                                                                                            Column {
                                                                                                Text(mName, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = ConvxColors.TextPrimary)
                                                                                                Text("Comprometido: ${maskMoney(committed)}", fontSize = 11.sp, color = ConvxColors.TextMuted)
                                                                                            }
                                                                                            Text(
                                                                                                text = if (fixedIncomeProj > 0.0) maskMoney(projBalance, showSign = true) else maskMoney(-committed),
                                                                                                fontSize = 13.sp,
                                                                                                fontWeight = FontWeight.Bold,
                                                                                                color = if (projBalance >= 0 && fixedIncomeProj > 0.0) ConvxColors.AccentEmerald else ConvxColors.AccentCoral
                                                                                            )
                                                                                        }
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

                                                            // Busca e filtros rápidos
                                                            if (monthEntries.isNotEmpty()) {
                                                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                                    OutlinedTextField(
                                                                        value = searchQuery,
                                                                        onValueChange = { searchQuery = it },
                                                                        placeholder = { Text("Buscar lançamento...", fontSize = 13.sp, color = ConvxColors.TextMuted) },
                                                                        singleLine = true,
                                                                        trailingIcon = if (searchQuery.isNotEmpty()) {
                                                                            {
                                                                                Text(
                                                                                    "✕",
                                                                                    fontSize = 13.sp,
                                                                                    color = ConvxColors.TextMuted,
                                                                                    modifier = Modifier
                                                                                        .clickable { searchQuery = "" }
                                                                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                                                                )
                                                                            }
                                                                        } else null,
                                                                        shape = RoundedCornerShape(16.dp),
                                                                        colors = OutlinedTextFieldDefaults.colors(
                                                                            focusedTextColor = ConvxColors.TextPrimary,
                                                                            unfocusedTextColor = ConvxColors.TextPrimary,
                                                                            focusedContainerColor = ConvxColors.Surface,
                                                                            unfocusedContainerColor = ConvxColors.Surface,
                                                                            focusedBorderColor = ConvxColors.Accent,
                                                                            unfocusedBorderColor = ConvxColors.GlassBorderSubtle
                                                                        ),
                                                                        modifier = Modifier.fillMaxWidth()
                                                                    )

                                                                    Row(
                                                                        modifier = Modifier
                                                                            .fillMaxWidth()
                                                                            .horizontalScroll(rememberScrollState()),
                                                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                                    ) {
                                                                        EntryFilter.entries.forEach { f ->
                                                                            LiquidGlassButton(
                                                                                onClick = { entryFilter = f },
                                                                                isActive = entryFilter == f,
                                                                                contentPadding = PaddingValues(horizontal = 13.dp, vertical = 7.dp)
                                                                            ) {
                                                                                Text(
                                                                                    f.label,
                                                                                    fontSize = 12.sp,
                                                                                    fontWeight = FontWeight.SemiBold,
                                                                                    color = if (entryFilter == f) ConvxColors.ActiveText else ConvxColors.TextPrimary
                                                                                )
                                                                            }
                                                                        }
                                                                        val usedWallets = monthEntries.map { it.wallet }.distinct()
                                                                        if (usedWallets.size > 1) {
                                                                            usedWallets.forEach { w ->
                                                                                val active = selectedWalletFilter == w
                                                                                LiquidGlassButton(
                                                                                    onClick = { selectedWalletFilter = if (active) null else w },
                                                                                    isActive = active,
                                                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
                                                                                ) {
                                                                                    Text(
                                                                                        w.label,
                                                                                        fontSize = 12.sp,
                                                                                        fontWeight = FontWeight.SemiBold,
                                                                                        color = if (active) ConvxColors.ActiveText else w.color
                                                                                    )
                                                                                }
                                                                            }
                                                                        }
                                                                    }
                                                                }
                                                            }

                                                            val filteredEntries = monthEntries.filter { item ->
                                                                val matchQuery = searchQuery.isBlank() ||
                                                                    item.title.contains(searchQuery.trim(), ignoreCase = true) ||
                                                                    item.category.label.contains(searchQuery.trim(), ignoreCase = true) ||
                                                                    item.wallet.label.contains(searchQuery.trim(), ignoreCase = true) ||
                                                                    item.notes.contains(searchQuery.trim(), ignoreCase = true)
                                                                val matchFilter = when (entryFilter) {
                                                                    EntryFilter.ALL -> true
                                                                    EntryFilter.FIXED -> item.isFixed
                                                                    EntryFilter.VARIABLE -> !item.isFixed
                                                                    EntryFilter.PENDING -> item.isPending
                                                                }
                                                                val matchWallet = selectedWalletFilter == null || item.wallet == selectedWalletFilter
                                                                matchQuery && matchFilter && matchWallet
                                                            }

                                                            if (monthEntries.isEmpty()) {
                                                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                                                    EmptyStateCard(
                                                                        title = "Nenhum lançamento neste mês",
                                                                        message = "Toque em + Adicionar ou traga seus lançamentos fixos do mês anterior."
                                                                    )
                                                                    LiquidGlassButton(
                                                                        onClick = {
                                                                            val count = importFixedFromPreviousMonth(currentYear, currentMonth)
                                                                            showToast(
                                                                                if (count > 0) "$count lançamento(s) fixo(s) importado(s) ✓"
                                                                                else "Nenhum lançamento fixo encontrado nos meses anteriores."
                                                                            )
                                                                        },
                                                                        modifier = Modifier.fillMaxWidth()
                                                                    ) {
                                                                        Text("Trazer fixos do mês anterior", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = ConvxColors.Accent)
                                                                    }
                                                                }
                                                            } else if (filteredEntries.isEmpty()) {
                                                                EmptyStateCard(
                                                                    title = "Nenhum resultado encontrado",
                                                                    message = "Tente limpar a busca ou trocar o filtro selecionado."
                                                                )
                                                            } else {
                                                                filteredEntries.groupBy { it.category }.forEach { (cat, list) ->
                                                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                                        val catTotal = list.filter { !it.isPending }.sumOf { it.amount }
                                                                        val catLimit = categoryLimits[cat]
                                                                        Row(
                                                                            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                                                                            horizontalArrangement = Arrangement.SpaceBetween
                                                                        ) {
                                                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                                                Box(Modifier.size(9.dp).background(cat.color, CircleShape))
                                                                                Text(cat.label, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = cat.color)
                                                                            }
                                                                            Text(
                                                                                text = when {
                                                                                    list.any { it.isPending } && catTotal == 0.0 -> "a lançar"
                                                                                    catLimit != null -> "${maskMoney(catTotal)} / ${maskMoney(catLimit)}"
                                                                                    else -> maskMoney(catTotal)
                                                                                },
                                                                                fontSize = 13.sp,
                                                                                color = if (catLimit != null && catTotal > catLimit) ConvxColors.AccentCoral else ConvxColors.TextSecondary
                                                                            )
                                                                        }
                                                                        if (catLimit != null && catLimit > 0.0) {
                                                                            val ratio = (catTotal / catLimit).toFloat().coerceIn(0f, 1f)
                                                                            val barColor = when {
                                                                                catTotal > catLimit -> ConvxColors.AccentCoral
                                                                                ratio >= 0.75f -> ConvxColors.AccentAmber
                                                                                else -> cat.color
                                                                            }
                                                                            Box(
                                                                                Modifier
                                                                                    .fillMaxWidth()
                                                                                    .padding(horizontal = 4.dp)
                                                                                    .height(4.dp)
                                                                                    .clip(CircleShape)
                                                                                    .background(ConvxColors.GlassBorderSubtle)
                                                                            ) {
                                                                                Box(Modifier.fillMaxWidth(ratio).fillMaxHeight().background(barColor, CircleShape))
                                                                            }
                                                                        }
                                                                        LiquidGlassSurface(
                                                                            modifier = Modifier.fillMaxWidth(),
                                                                            shape = RoundedCornerShape(22.dp),
                                                                            tintColor = ConvxColors.Surface,
                                                                            borderColor = ConvxColors.GlassBorderSubtle
                                                                        ) {
                                                                            Column {
                                                                                list.forEachIndexed { idx, item ->
                                                                                    key(item.id) {
                                                                                        val swipeState = rememberSwipeToDismissBoxState(
                                                                                            confirmValueChange = { value ->
                                                                                                when (value) {
                                                                                                    SwipeToDismissBoxValue.StartToEnd -> {
                                                                                                        val index = entries.indexOfFirst { it.id == item.id }
                                                                                                        if (index >= 0) {
                                                                                                            val toggled = entries[index].copy(isPending = !entries[index].isPending)
                                                                                                            entries[index] = toggled
                                                                                                            persistEntries()
                                                                                                            showToast(if (toggled.isPending) "Marcado como pendente" else "Marcado como pago ✓")
                                                                                                        }
                                                                                                        false
                                                                                                    }
                                                                                                    SwipeToDismissBoxValue.EndToStart -> {
                                                                                                        lastDeletedEntry = item
                                                                                                        entries.removeAll { it.id == item.id }
                                                                                                        persistEntries()
                                                                                                        true
                                                                                                    }
                                                                                                    else -> false
                                                                                                }
                                                                                            }
                                                                                        )
                                                                                        SwipeToDismissBox(
                                                                                            state = swipeState,
                                                                                            backgroundContent = {
                                                                                                val dir = swipeState.dismissDirection
                                                                                                val bg = when (dir) {
                                                                                                    SwipeToDismissBoxValue.StartToEnd -> ConvxColors.AccentEmerald.copy(alpha = 0.22f)
                                                                                                    SwipeToDismissBoxValue.EndToStart -> ConvxColors.AccentCoral.copy(alpha = 0.24f)
                                                                                                    else -> Color.Transparent
                                                                                                }
                                                                                                Box(
                                                                                                    modifier = Modifier
                                                                                                        .fillMaxSize()
                                                                                                        .background(bg)
                                                                                                        .padding(horizontal = 20.dp),
                                                                                                    contentAlignment = if (dir == SwipeToDismissBoxValue.StartToEnd) Alignment.CenterStart else Alignment.CenterEnd
                                                                                                ) {
                                                                                                    if (dir == SwipeToDismissBoxValue.StartToEnd) {
                                                                                                        Text(
                                                                                                            if (item.isPending) "Marcar pago ✓" else "Pendente",
                                                                                                            fontSize = 12.5.sp,
                                                                                                            fontWeight = FontWeight.Bold,
                                                                                                            color = ConvxColors.AccentEmerald
                                                                                                        )
                                                                                                    } else if (dir == SwipeToDismissBoxValue.EndToStart) {
                                                                                                        Text(
                                                                                                            "Excluir",
                                                                                                            fontSize = 12.5.sp,
                                                                                                            fontWeight = FontWeight.Bold,
                                                                                                            color = ConvxColors.AccentCoral
                                                                                                        )
                                                                                                    }
                                                                                                }
                                                                                            }
                                                                                        ) {
                                                                                            Row(
                                                                                                modifier = Modifier
                                                                                                    .fillMaxWidth()
                                                                                                    .background(ConvxColors.Surface)
                                                                                                    .clickable {
                                                                                                        editingCaptureId = null
                                                                                                        editingEntry = item
                                                                                                        currentScreen = AppScreen.ENTRY_FORM
                                                                                                    }
                                                                                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                                                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                                                                verticalAlignment = Alignment.CenterVertically
                                                                                            ) {
                                                                                                Row(
                                                                                                    verticalAlignment = Alignment.CenterVertically,
                                                                                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                                                                                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                                                                                                ) {
                                                                                                    ServiceIconBadge(
                                                                                                        title = item.title,
                                                                                                        category = item.category,
                                                                                                        size = 40.dp
                                                                                                    )
                                                                                                    Column {
                                                                                                        Text(item.title, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, color = ConvxColors.TextPrimary)
                                                                                                        val metaLine = buildString {
                                                                                                            append(if (item.isFixed) "FIXO" else "Variável")
                                                                                                            append(" · ")
                                                                                                            append(item.wallet.label)
                                                                                                            if (item.dueDay != null) append(" · Dia ${item.dueDay}")
                                                                                                        }
                                                                                                        Text(
                                                                                                            text = metaLine,
                                                                                                            fontSize = 10.5.sp,
                                                                                                            fontWeight = if (item.isFixed) FontWeight.Bold else FontWeight.Medium,
                                                                                                            color = if (item.isFixed) ConvxColors.Accent else ConvxColors.TextMuted
                                                                                                        )
                                                                                                        if (item.notes.isNotBlank()) {
                                                                                                            Text(
                                                                                                                text = item.notes,
                                                                                                                fontSize = 11.sp,
                                                                                                                color = ConvxColors.TextMuted,
                                                                                                                maxLines = 1
                                                                                                            )
                                                                                                        }
                                                                                                    }
                                                                                                }
                                                                                                AnimatedContent(
                                                                                                    targetState = if (item.isPending) "a lançar" else maskMoney(item.amount),
                                                                                                    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                                                                                                    label = "entry_amount_fade"
                                                                                                ) { txt ->
                                                                                                    Text(
                                                                                                        text = txt,
                                                                                                        fontSize = 14.sp,
                                                                                                        fontWeight = FontWeight.Bold,
                                                                                                        color = when {
                                                                                                            item.isPending -> ConvxColors.AccentCoral
                                                                                                            item.type == EntryType.INCOME -> ConvxColors.AccentEmerald
                                                                                                            else -> ConvxColors.TextPrimary
                                                                                                        }
                                                                                                    )
                                                                                                }
                                                                                            }
                                                                                        }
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
                                                                isPositive = false,
                                                                hideValues = settings.hideValues
                                                            )
                                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                                                Text("Registros do mês", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = ConvxColors.TextPrimary)
                                                                LiquidGlassButton(onClick = { editingDaily = null; currentScreen = AppScreen.DAILY_FORM }, isActive = true, contentPadding = PaddingValues(horizontal = 16.dp, vertical = 9.dp)) {
                                                                    Text("+ Gasto", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = ConvxColors.ActiveText)
                                                                }
                                                            }
                                                            if (monthDaily.isEmpty()) {
                                                                EmptyStateCard("Nenhum gasto diário", "Registre pequenos gastos do dia a dia tocando em + Gasto.")
                                                            } else {
                                                                LiquidGlassSurface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp), tintColor = ConvxColors.Surface, borderColor = ConvxColors.GlassBorderSubtle) {
                                                                    Column {
                                                                        monthDaily.sortedByDescending { it.day }.forEachIndexed { idx, d ->
                                                                            Row(
                                                                                modifier = Modifier
                                                                                    .fillMaxWidth()
                                                                                    .clickable { editingDaily = d; currentScreen = AppScreen.DAILY_FORM }
                                                                                    .padding(16.dp),
                                                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                                                verticalAlignment = Alignment.CenterVertically
                                                                            ) {
                                                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                                                                    ServiceIconBadge(
                                                                                        title = d.title,
                                                                                        category = d.category,
                                                                                        size = 38.dp
                                                                                    )
                                                                                    Column {
                                                                                        Text(d.title, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, color = ConvxColors.TextPrimary)
                                                                                        Text("Dia ${d.day} · ${d.category.label} · ${d.wallet.label}", fontSize = 12.sp, color = ConvxColors.TextMuted)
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
                                                            HeroBalanceCard("PARCELAS NO MÊS", maskMoney(-monthlyTotal), "Restante total: ${maskMoney(remaining)}", maskMoney(0.0), maskMoney(monthlyTotal), 0f, isPositive = false, hideValues = settings.hideValues)
                                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                                                Text("Suas compras", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = ConvxColors.TextPrimary)
                                                                LiquidGlassButton(onClick = { editingInstallment = null; currentScreen = AppScreen.INSTALLMENT_FORM }, isActive = true, contentPadding = PaddingValues(horizontal = 16.dp, vertical = 9.dp)) {
                                                                    Text("+ Parcela", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = ConvxColors.ActiveText)
                                                                }
                                                            }
                                                            if (installments.isEmpty()) {
                                                                EmptyStateCard("Nenhuma compra parcelada", "Adicione suas parcelas de cartão tocando em + Parcela.")
                                                            } else {
                                                                LiquidGlassSurface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp), tintColor = ConvxColors.Surface, borderColor = ConvxColors.GlassBorderSubtle) {
                                                                    Column {
                                                                        installments.forEachIndexed { idx, p ->
                                                                            Column(
                                                                                Modifier
                                                                                    .fillMaxWidth()
                                                                                    .clickable { editingInstallment = p; currentScreen = AppScreen.INSTALLMENT_FORM }
                                                                                    .padding(16.dp),
                                                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                                                            ) {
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
                                                            val totalCurrent = investments.sumOf { it.current } + goals.sumOf { it.savedAmount }
                                                            val totalInvested = investments.sumOf { it.invested } + goals.sumOf { it.savedAmount }
                                                            val profit = totalCurrent - totalInvested
                                                            HeroBalanceCard("PATRIMÔNIO & CAIXINHAS", maskMoney(totalCurrent), "Lucro acumulado: ${maskMoney(profit, showSign = true)}", maskMoney(totalCurrent), maskMoney(totalInvested), 1f, isPositive = true, hideValues = settings.hideValues)
                                                            if (investments.isNotEmpty()) {
                                                                LiquidGlassSurface(
                                                                    modifier = Modifier.fillMaxWidth(),
                                                                    shape = RoundedCornerShape(22.dp),
                                                                    tintColor = ConvxColors.Surface,
                                                                    borderColor = ConvxColors.GlassBorderSubtle,
                                                                    contentPadding = PaddingValues(16.dp)
                                                                ) {
                                                                    val invSlices = investments.filter { it.current > 0.0 }.map {
                                                                        DonutSlice(it.id, it.name, it.current, it.color)
                                                                    }
                                                                    if (invSlices.isNotEmpty()) {
                                                                        CategoryDonutChart(
                                                                            slices = invSlices,
                                                                            formatValue = { maskMoney(it) }
                                                                        )
                                                                    }
                                                                }
                                                            }

                                                            // Caixinhas / Metas de Economia
                                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                                                Text("Caixinhas e metas", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = ConvxColors.TextPrimary)
                                                                LiquidGlassButton(onClick = { editingGoal = null; currentScreen = AppScreen.GOAL_FORM }, isActive = true, contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp)) {
                                                                    Text("+ Caixinha", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = ConvxColors.ActiveText)
                                                                }
                                                            }
                                                            if (goals.isEmpty()) {
                                                                EmptyStateCard("Nenhuma caixinha criada", "Crie metas de economia (ex: Reserva, Viagem, Notebook) tocando em + Caixinha.")
                                                            } else {
                                                                LiquidGlassSurface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp), tintColor = ConvxColors.Surface, borderColor = ConvxColors.GlassBorderSubtle) {
                                                                    Column {
                                                                        goals.forEachIndexed { idx, g ->
                                                                            val ratio = if (g.targetAmount > 0) (g.savedAmount / g.targetAmount).toFloat().coerceIn(0f, 1f) else 0f
                                                                            val pct = (ratio * 100).toInt()
                                                                            Column(
                                                                                Modifier
                                                                                    .fillMaxWidth()
                                                                                    .clickable { editingGoal = g; currentScreen = AppScreen.GOAL_FORM }
                                                                                    .padding(16.dp),
                                                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                                                            ) {
                                                                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                                                                    Column {
                                                                                        Text(g.name, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, color = ConvxColors.TextPrimary)
                                                                                        Text("${maskMoney(g.savedAmount)} de ${maskMoney(g.targetAmount)} ($pct%)", fontSize = 12.sp, color = ConvxColors.TextMuted)
                                                                                    }
                                                                                    LiquidGlassButton(
                                                                                        onClick = {
                                                                                            val i = goals.indexOf(g)
                                                                                            if (i >= 0) {
                                                                                                goals[i] = g.copy(savedAmount = g.savedAmount + 50.0)
                                                                                                persistGoals()
                                                                                                showToast("+R$ 50 guardado em ${g.name} ✓")
                                                                                            }
                                                                                        },
                                                                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                                                                    ) {
                                                                                        Text("+ R$ 50", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = ConvxColors.AccentEmerald)
                                                                                    }
                                                                                }
                                                                                Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(ConvxColors.GlassBorderSubtle)) {
                                                                                    Box(Modifier.fillMaxWidth(ratio).fillMaxHeight().background(g.color, CircleShape))
                                                                                }
                                                                            }
                                                                            if (idx < goals.lastIndex) HorizontalDivider(color = ConvxColors.GlassBorderSubtle)
                                                                        }
                                                                    }
                                                                }
                                                            }

                                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                                                Text("Sua carteira", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = ConvxColors.TextPrimary)
                                                                LiquidGlassButton(onClick = { editingInvestment = null; currentScreen = AppScreen.INVESTMENT_FORM }, isActive = true, contentPadding = PaddingValues(horizontal = 16.dp, vertical = 9.dp)) {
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
                                                                            Row(
                                                                                modifier = Modifier
                                                                                    .fillMaxWidth()
                                                                                    .clickable { editingInvestment = inv; currentScreen = AppScreen.INVESTMENT_FORM }
                                                                                    .padding(16.dp),
                                                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                                                verticalAlignment = Alignment.CenterVertically
                                                                            ) {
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
                                    pullProgress = pullState.distanceFraction.coerceIn(0f, 1f),
                                    backdrop = contentBackdrop
                                )
                            }
                        }

                        // Banner flutuante de Desfazer exclusão / Feedback
                        AnimatedVisibility(
                            visible = lastDeletedEntry != null || statusBanner != null,
                            enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.92f),
                            exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.92f),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                                .padding(start = 18.dp, end = 18.dp, bottom = 92.dp)
                        ) {
                            LiquidGlassSurface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = CircleShape,
                                tintColor = if (settings.isDark) Color(0xEE181A22) else Color(0xF2FFFFFF),
                                borderColor = ConvxColors.GlassBorder,
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val deleted = lastDeletedEntry
                                    if (deleted != null) {
                                        Text(
                                            text = "\"${deleted.title}\" removido",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = ConvxColors.TextPrimary,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = "Desfazer",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = ConvxColors.Accent,
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .clickable {
                                                    entries.add(deleted)
                                                    persistEntries()
                                                    lastDeletedEntry = null
                                                    showToast("Lançamento restaurado ✓")
                                                }
                                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                        Text(
                                            text = "✕",
                                            fontSize = 12.sp,
                                            color = ConvxColors.TextMuted,
                                            modifier = Modifier
                                                .clickable { lastDeletedEntry = null }
                                                .padding(start = 4.dp, end = 2.dp)
                                        )
                                    } else if (statusBanner != null) {
                                        Text(
                                            text = statusBanner!!,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = ConvxColors.TextPrimary,
                                            modifier = Modifier.weight(1f),
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }

                        // DOCK INFERIOR FLUTUANTE LIQUID GLASS + PERFIL SEPARADO (estilo Convx!)
                        FloatingGlassNavBar(
                            activeTab = activeTab,
                            onSelectTab = { activeTab = it },
                            onOpenProfile = { currentScreen = AppScreen.ACCOUNT },
                            backdrop = contentBackdrop,
                            hapticsEnabled = settings.hapticsEnabled,
                            avatarBitmap = avatarBitmap,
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
                        // Card de Perfil com Avatar Liquid Glass (foto da galeria ou iniciais)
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
                                        .size(84.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.linearGradient(
                                                listOf(
                                                    ConvxColors.Accent,
                                                    ConvxColors.AccentEmerald
                                                )
                                            )
                                        )
                                        .border(1.8.dp, Color.White.copy(alpha = 0.40f), CircleShape)
                                        .clickable { pickAvatarLauncher.launch("image/*") },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (avatarBitmap != null) {
                                        androidx.compose.foundation.Image(
                                            bitmap = avatarBitmap!!,
                                            contentDescription = "Foto de perfil",
                                            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Text(
                                            text = initials,
                                            fontSize = 28.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                }
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (avatarBitmap != null) "Alterar foto" else "Escolher foto da galeria",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = ConvxColors.Accent,
                                        modifier = Modifier.clickable { pickAvatarLauncher.launch("image/*") }
                                    )
                                    if (avatarBitmap != null) {
                                        Text(
                                            text = "·",
                                            fontSize = 12.5.sp,
                                            color = ConvxColors.TextMuted
                                        )
                                        Text(
                                            text = "Remover",
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = ConvxColors.AccentCoral,
                                            modifier = Modifier.clickable {
                                                storage.clearProfileAvatar()
                                                avatarBitmap = null
                                                showToast("Foto de perfil removida")
                                            }
                                        )
                                    }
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

                        // Nuvem Firebase & Conta Google (Auth + Firestore + Foto Google)
                        SectionLabel("NUVEM FIREBASE & GOOGLE")
                        LiquidGlassSurface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(24.dp),
                            tintColor = ConvxColors.Surface,
                            borderColor = ConvxColors.GlassBorderSubtle,
                            contentPadding = PaddingValues(16.dp)
                        ) {
                            val connectedUser = firebaseUser
                            if (connectedUser == null) {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text(
                                        text = "Sincronize seus lançamentos, metas e foto de perfil com o Google Firebase.",
                                        fontSize = 13.sp,
                                        lineHeight = 18.sp,
                                        color = ConvxColors.TextSecondary
                                    )
                                    LiquidGlassButton(
                                        onClick = { if (!isCloudBusy) startGoogleSignIn(navigateHomeOnSuccess = false) },
                                        isActive = true,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            GoogleGIcon(modifier = Modifier.size(18.dp))
                                            Text(
                                                text = if (isCloudBusy) "Conectando..." else "Conectar conta Google",
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = ConvxColors.ActiveText
                                            )
                                        }
                                    }
                                }
                            } else {
                                val syncLabel = remember(lastCloudSyncMs) {
                                    if (lastCloudSyncMs <= 0L) "Sincronização automática ativa"
                                    else {
                                        val fmt = java.text.SimpleDateFormat("dd/MM 'às' HH:mm", java.util.Locale("pt", "BR"))
                                        "Último sync: ${fmt.format(java.util.Date(lastCloudSyncMs))}"
                                    }
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .background(ConvxColors.AccentEmerald, CircleShape)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Conectado com Google",
                                                fontSize = 14.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = ConvxColors.TextPrimary
                                            )
                                            Text(
                                                text = connectedUser.email ?: settings.userEmail,
                                                fontSize = 12.sp,
                                                color = ConvxColors.TextSecondary
                                            )
                                            Text(
                                                text = syncLabel,
                                                fontSize = 11.5.sp,
                                                color = ConvxColors.AccentEmerald
                                            )
                                        }
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        LiquidGlassButton(
                                            onClick = {
                                                if (!isCloudBusy) {
                                                    scope.launch {
                                                        isCloudBusy = true
                                                        com.financas.convx.data.FirebaseSyncManager.syncProfile(connectedUser, settings)
                                                        com.financas.convx.data.FirebaseSyncManager.pushBackup(storage)
                                                            .onSuccess {
                                                                lastCloudSyncMs = storage.getLastCloudSyncMillis()
                                                                showToast("Backup enviado para o Firebase ✓")
                                                            }
                                                            .onFailure { showToast("Erro ao sincronizar com a nuvem.") }
                                                        isCloudBusy = false
                                                    }
                                                }
                                            },
                                            isActive = true,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(
                                                text = if (isCloudBusy) "Salvando..." else "Sincronizar",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = ConvxColors.ActiveText
                                            )
                                        }
                                        LiquidGlassButton(
                                            onClick = {
                                                if (!isCloudBusy) {
                                                    scope.launch {
                                                        isCloudBusy = true
                                                        com.financas.convx.data.FirebaseSyncManager.pullBackupIfExists(storage, pushIfMissing = false)
                                                            .onSuccess { restored ->
                                                                if (restored) {
                                                                    reloadAllFromStorage()
                                                                    lastCloudSyncMs = storage.getLastCloudSyncMillis()
                                                                    showToast("Dados restaurados da nuvem ✓")
                                                                } else {
                                                                    showToast("Nenhum backup encontrado na nuvem.")
                                                                }
                                                            }
                                                            .onFailure { showToast("Erro ao restaurar da nuvem.") }
                                                        isCloudBusy = false
                                                    }
                                                }
                                            },
                                            isActive = false,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(
                                                text = "Restaurar",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = ConvxColors.TextPrimary
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        val googlePhoto = connectedUser.photoUrl?.toString()
                                        if (!googlePhoto.isNullOrBlank()) {
                                            Text(
                                                text = "Usar foto do Google",
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = ConvxColors.Accent,
                                                modifier = Modifier.clickable {
                                                    scope.launch {
                                                        val ok = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                                            storage.saveProfileAvatarFromUrl(googlePhoto)
                                                        }
                                                        if (ok) {
                                                            avatarBitmap = storage.loadProfileAvatarBitmap()
                                                            showToast("Foto da conta Google aplicada ✓")
                                                        } else {
                                                            showToast("Não foi possível baixar a foto do Google.")
                                                        }
                                                    }
                                                }
                                            )
                                        } else {
                                            Spacer(modifier = Modifier.width(1.dp))
                                        }
                                        Text(
                                            text = "Desconectar Google",
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = ConvxColors.AccentCoral,
                                            modifier = Modifier.clickable {
                                                scope.launch {
                                                    com.financas.convx.data.FirebaseSyncManager.signOut(context)
                                                    firebaseUser = null
                                                    showToast("Conta Google desconectada")
                                                }
                                            }
                                        )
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
                                onClick = { currentScreen = AppScreen.BANK_SYNC },
                                isActive = true,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Automação Bancária (Notificações & OFX)", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = ConvxColors.ActiveText)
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
                                        Text("Bloqueio por biometria", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = ConvxColors.TextPrimary)
                                        Text("Pede digital, rosto ou senha ao abrir o app", fontSize = 11.5.sp, color = ConvxColors.TextMuted)
                                    }
                                    Switch(
                                        checked = settings.biometricLock,
                                        onCheckedChange = { enable ->
                                            if (enable) {
                                                onRequestBiometricAuth(
                                                    { onUpdateSettings(settings.copy(biometricLock = true)) },
                                                    { }
                                                )
                                            } else {
                                                onUpdateSettings(settings.copy(biometricLock = false))
                                            }
                                        },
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
                                        Text("Lembretes de vencimento", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = ConvxColors.TextPrimary)
                                        Text("Notifica contas com vencimento hoje ou em até 2 dias", fontSize = 11.5.sp, color = ConvxColors.TextMuted)
                                    }
                                    Switch(
                                        checked = settings.dueRemindersEnabled,
                                        onCheckedChange = { enable ->
                                            onUpdateSettings(settings.copy(dueRemindersEnabled = enable))
                                            if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                            }
                                        },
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
                                        Text("Repetir fixos automaticamente", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = ConvxColors.TextPrimary)
                                        Text("Ao avançar para um novo mês, traz itens FIXOS", fontSize = 11.5.sp, color = ConvxColors.TextMuted)
                                    }
                                    Switch(
                                        checked = settings.autoRepeatFixed,
                                        onCheckedChange = { onUpdateSettings(settings.copy(autoRepeatFixed = it)) },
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
                                LiquidGlassButton(
                                    onClick = {
                                        DueReminderManager.checkAndNotify(context, notifyEvenIfEmpty = true)
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Verificar vencimentos agora", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = ConvxColors.Accent)
                                }

                                HorizontalDivider(color = ConvxColors.GlassBorderSubtle)
                                var limitCat by remember { mutableStateOf(Category.ALIMENTACAO) }
                                var limitInput by remember(limitCat) {
                                    mutableStateOf(categoryLimits[limitCat]?.let { if (it > 0) it.toString() else "" } ?: "")
                                }
                                Text("Limite por categoria (opcional)", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = ConvxColors.TextPrimary)
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Category.entries.filter { it != Category.RENDA }.forEach { cat ->
                                        LiquidGlassButton(
                                            onClick = { limitCat = cat },
                                            isActive = limitCat == cat,
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
                                        ) {
                                            Text(cat.label, fontSize = 12.sp, color = if (limitCat == cat) ConvxColors.ActiveText else ConvxColors.TextPrimary)
                                        }
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    GlassTextField(
                                        value = limitInput,
                                        onValueChange = { limitInput = it },
                                        label = "Limite de ${limitCat.label} (R$)",
                                        keyboardType = KeyboardType.Decimal,
                                        modifier = Modifier.weight(1f)
                                    )
                                    LiquidGlassButton(
                                        onClick = {
                                            val v = parseAmount(limitInput)
                                            if (v > 0.0) categoryLimits[limitCat] = v else categoryLimits.remove(limitCat)
                                            persistCategoryLimits()
                                            showToast(if (v > 0.0) "Limite de ${limitCat.label} salvo ✓" else "Limite removido")
                                        },
                                        isActive = true,
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp)
                                    ) {
                                        Text("OK", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = ConvxColors.ActiveText)
                                    }
                                }
                            }
                        }

                        // 3.5 Ferramentas Avançadas
                        SectionLabel("FERRAMENTAS")
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            LiquidGlassButton(
                                onClick = { currentScreen = AppScreen.CARDS },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Cartões e Faturas (${cards.size})", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = ConvxColors.TextPrimary)
                            }
                            LiquidGlassButton(
                                onClick = { currentScreen = AppScreen.SPLITS },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Dividir Gastos (${splits.count { !it.settled }} pendentes)", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = ConvxColors.TextPrimary)
                            }
                            LiquidGlassButton(
                                onClick = { currentScreen = AppScreen.INSIGHTS },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Relatório Anual & Assinaturas", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = ConvxColors.AccentIndigo)
                            }
                            LiquidGlassButton(
                                onClick = { currentScreen = AppScreen.SHARED_GOALS },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Metas Compartilhadas (Firebase)", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = ConvxColors.AccentEmerald)
                            }
                            LiquidGlassButton(
                                onClick = {
                                    val existing = availableUpdate
                                    if (existing != null) {
                                        startAppUpdateInstall(existing)
                                    } else {
                                        scope.launch {
                                            showToast("Verificando atualizações...")
                                            storage.setLastUpdateCheck(System.currentTimeMillis())
                                            com.financas.convx.data.UpdateManager.checkForUpdate(installedVersionName)
                                                .onSuccess { info ->
                                                    if (info != null) {
                                                        availableUpdate = info
                                                        showToast("Nova versão v${info.versionName} encontrada! Toque novamente para instalar.")
                                                    } else {
                                                        showToast("Você já está na versão mais recente (v$installedVersionName) ✓")
                                                    }
                                                }
                                                .onFailure {
                                                    showToast("Não foi possível verificar atualizações agora.")
                                                }
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                val updLabel = when {
                                    updateProgressText != null -> updateProgressText!!
                                    availableUpdate != null -> "Instalar atualização v${availableUpdate!!.versionName}"
                                    else -> "Verificar atualizações do app"
                                }
                                Text(updLabel, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = ConvxColors.Accent)
                            }
                        }

                        // 4. Dados & Backup
                        SectionLabel("DADOS E BACKUP")
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            LiquidGlassButton(
                                onClick = { currentScreen = AppScreen.BANK_SYNC },
                                isActive = true,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Automação Bancária (Notificações & OFX)", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = ConvxColors.ActiveText)
                            }

                            LiquidGlassButton(
                                onClick = {
                                    exportPdfLauncher.launch("FinancasAz_${MONTH_SHORT[currentMonth]}_$currentYear.pdf")
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Gerar relatório do mês (.pdf)", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = ConvxColors.AccentEmerald)
                            }

                            LiquidGlassButton(
                                onClick = {
                                    exportJsonLauncher.launch("financas_az_backup.json")
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Exportar backup completo (.json)", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = ConvxColors.TextPrimary)
                            }

                            LiquidGlassButton(
                                onClick = {
                                    importJsonLauncher.launch(arrayOf("application/json", "*/*"))
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Restaurar backup (.json)", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = ConvxColors.Accent)
                            }

                            LiquidGlassButton(
                                onClick = {
                                    exportCsvLauncher.launch("financas_az_${MONTH_SHORT[currentMonth].lowercase()}_$currentYear.csv")
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Exportar mês em planilha (.csv)", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = ConvxColors.TextPrimary)
                            }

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
                                        goals.clear(); persistGoals()
                                        cards.clear(); persistCards()
                                        splits.clear(); persistSplits()
                                        categoryLimits.clear(); persistCategoryLimits()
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
                            "Finanças Az · v1.8.1 · Firebase + Local",
                            fontSize = 12.sp,
                            color = ConvxColors.TextMuted,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
                        )
                    }
                }

                // FULL-SCREEN: Cartões e Faturas
                AppScreen.CARDS -> {
                    CardsScreen(
                        cards = cards.toList(),
                        entries = entries.toList(),
                        daily = daily.toList(),
                        installments = installments.toList(),
                        currentYear = currentYear,
                        currentMonth = currentMonth,
                        maskMoney = { maskMoney(it) },
                        onSaveCard = { card ->
                            val idx = cards.indexOfFirst { it.id == card.id }
                            if (idx >= 0) cards[idx] = card else cards.add(card)
                            persistCards()
                            showToast("Cartão salvo ✓")
                        },
                        onDeleteCard = { card ->
                            cards.removeAll { it.id == card.id }
                            persistCards()
                            showToast("Cartão removido")
                        },
                        onBack = { currentScreen = AppScreen.HOME }
                    )
                }

                // FULL-SCREEN: Dividir Gastos
                AppScreen.SPLITS -> {
                    SplitsScreen(
                        splits = splits.toList(),
                        maskMoney = { maskMoney(it) },
                        onAddSplit = { item ->
                            splits.add(0, item)
                            persistSplits()
                            showToast("Acerto adicionado ✓")
                        },
                        onToggleSettled = { item ->
                            val idx = splits.indexOfFirst { it.id == item.id }
                            if (idx >= 0) {
                                splits[idx] = item.copy(settled = !item.settled)
                                persistSplits()
                            }
                        },
                        onDeleteSplit = { item ->
                            splits.removeAll { it.id == item.id }
                            persistSplits()
                        },
                        onBack = { currentScreen = AppScreen.HOME }
                    )
                }

                // FULL-SCREEN: Relatório Anual e Assinaturas
                AppScreen.INSIGHTS -> {
                    InsightsScreen(
                        entries = entries.toList(),
                        daily = daily.toList(),
                        initialYear = currentYear,
                        maskMoney = { maskMoney(it) },
                        onBack = { currentScreen = AppScreen.HOME }
                    )
                }

                // FULL-SCREEN: Metas Compartilhadas (Firebase)
                AppScreen.SHARED_GOALS -> {
                    SharedGoalsScreen(
                        isSignedIn = firebaseUser != null,
                        currentUid = firebaseUser?.uid,
                        goals = sharedGoals.toList(),
                        isLoading = isSharedGoalsBusy,
                        maskMoney = { maskMoney(it) },
                        onSignInClick = { startGoogleSignIn(navigateHomeOnSuccess = false) },
                        onRefresh = { refreshSharedGoals() },
                        onCreateGoal = { gName, gTarget ->
                            scope.launch {
                                isSharedGoalsBusy = true
                                com.financas.convx.data.FirebaseSyncManager.createSharedGoal(
                                    name = gName,
                                    targetAmount = gTarget,
                                    ownerName = settings.userName
                                ).onSuccess { created ->
                                    sharedGoals.add(0, created)
                                    showToast("Meta criada! Código: ${created.code} ✓")
                                }.onFailure { err ->
                                    showToast(err.message ?: "Erro ao criar meta")
                                }
                                isSharedGoalsBusy = false
                            }
                        },
                        onJoinGoal = { code ->
                            scope.launch {
                                isSharedGoalsBusy = true
                                com.financas.convx.data.FirebaseSyncManager.joinSharedGoal(code)
                                    .onSuccess { joined ->
                                        if (sharedGoals.none { it.code == joined.code }) {
                                            sharedGoals.add(0, joined)
                                        }
                                        showToast("Você entrou em \"${joined.name}\" ✓")
                                    }
                                    .onFailure { err ->
                                        showToast(err.message ?: "Código inválido ou não encontrado")
                                    }
                                isSharedGoalsBusy = false
                            }
                        },
                        onContribute = { goal, add ->
                            scope.launch {
                                isSharedGoalsBusy = true
                                val newSaved = goal.savedAmount + add
                                com.financas.convx.data.FirebaseSyncManager.contributeSharedGoal(goal.code, newSaved)
                                    .onSuccess {
                                        val idx = sharedGoals.indexOfFirst { it.code == goal.code }
                                        if (idx >= 0) sharedGoals[idx] = goal.copy(savedAmount = newSaved)
                                        showToast("Aporte registrado ✓")
                                    }
                                    .onFailure {
                                        showToast("Não foi possível registrar o aporte.")
                                    }
                                isSharedGoalsBusy = false
                            }
                        },
                        onDeleteGoal = { goal ->
                            scope.launch {
                                isSharedGoalsBusy = true
                                com.financas.convx.data.FirebaseSyncManager.deleteSharedGoal(goal.code)
                                    .onSuccess {
                                        sharedGoals.removeAll { it.code == goal.code }
                                        showToast("Meta compartilhada removida")
                                    }
                                    .onFailure {
                                        showToast("Apenas o criador pode excluir esta meta.")
                                    }
                                isSharedGoalsBusy = false
                            }
                        },
                        onShowToast = { showToast(it) },
                        onBack = { currentScreen = AppScreen.HOME }
                    )
                }

                // FULL-SCREEN: Automação Bancária (Notificações + Extrato OFX/CSV)
                AppScreen.BANK_SYNC -> {
                    BankSyncScreen(
                        settings = settings,
                        pendingCaptures = pendingCaptures.toList(),
                        selectedImportWallet = selectedImportWallet,
                        onSelectImportWallet = { selectedImportWallet = it },
                        onUpdateSettings = onUpdateSettings,
                        onApproveCapture = { cap ->
                            approveCapture(cap)
                            showToast("\"${cap.title}\" lançado no mês ✓")
                        },
                        onEditCapture = { cap ->
                            editingCaptureId = cap.id
                            editingEntry = BudgetEntry(
                                id = UUID.randomUUID().toString(),
                                title = cap.title,
                                category = cap.category,
                                type = cap.type,
                                amount = cap.amount,
                                isFixed = false,
                                isPending = false,
                                monthKey = currentKey,
                                wallet = cap.wallet,
                                notes = "Via ${cap.sourceBank}"
                            )
                            currentScreen = AppScreen.ENTRY_FORM
                        },
                        onApproveAll = {
                            val total = pendingCaptures.size
                            pendingCaptures.toList().forEach { approveCapture(it) }
                            showToast("$total lançamento(s) aprovado(s) ✓")
                        },
                        onDismissCapture = { cap ->
                            pendingCaptures.removeAll { it.id == cap.id }
                            storage.savePendingCaptures(pendingCaptures.toList())
                        },
                        onSimulateCapture = {
                            val sample = BankNotificationParser.createSampleCapture()
                            storage.addPendingCapture(sample, bypassDedup = true)
                            refreshPendingCaptures()
                            showToast("Notificação de teste capturada (${sample.sourceBank})")
                        },
                        onImportStatementClick = {
                            importStatementLauncher.launch(arrayOf("*/*"))
                        },
                        onRefreshCaptures = { refreshPendingCaptures() },
                        onBack = { currentScreen = AppScreen.HOME }
                    )
                }

                // FULL-SCREEN: Novo / Editar Lançamento
                AppScreen.ENTRY_FORM -> {
                    val ex = editingEntry
                    val fromCapture = editingCaptureId != null
                    var title by remember(ex?.id, editingCaptureId) { mutableStateOf(ex?.title ?: "") }
                    var amountStr by remember(ex?.id, editingCaptureId) { mutableStateOf(if (ex != null && ex.amount > 0) ex.amount.toString() else "") }
                    var type by remember(ex?.id, editingCaptureId) { mutableStateOf(ex?.type ?: EntryType.EXPENSE) }
                    var category by remember(ex?.id, editingCaptureId) { mutableStateOf(ex?.category ?: Category.MORADIA) }
                    var wallet by remember(ex?.id, editingCaptureId) { mutableStateOf(ex?.wallet ?: WalletAccount.PIX) }
                    var dueDayStr by remember(ex?.id, editingCaptureId) { mutableStateOf(ex?.dueDay?.toString() ?: "") }
                    var notes by remember(ex?.id, editingCaptureId) { mutableStateOf(ex?.notes ?: "") }
                    var isFixed by remember(ex?.id, editingCaptureId) { mutableStateOf(ex?.isFixed ?: false) }
                    var isPending by remember(ex?.id, editingCaptureId) { mutableStateOf(ex?.isPending ?: false) }

                    FullScreenPage(
                        title = when {
                            fromCapture -> "Revisar captura"
                            ex == null -> "Novo lançamento"
                            else -> "Editar lançamento"
                        },
                        onBack = {
                            editingCaptureId = null
                            currentScreen = if (fromCapture) AppScreen.BANK_SYNC else AppScreen.HOME
                        }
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
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GlassTextField(
                                value = amountStr,
                                onValueChange = { amountStr = it },
                                label = "Valor (R$ ou ex: 45+12,50)",
                                keyboardType = KeyboardType.Text,
                                modifier = Modifier.weight(1f)
                            )
                            GlassTextField(
                                value = dueDayStr,
                                onValueChange = { if (it.length <= 2) dueDayStr = it.filter { c -> c.isDigit() } },
                                label = "Venc. (dia)",
                                keyboardType = KeyboardType.Number,
                                modifier = Modifier.width(108.dp)
                            )
                        }
                        // Calculadora rápida (+ - × ÷) e prévia do resultado
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            listOf("+", "-", "×", "÷").forEach { op ->
                                LiquidGlassButton(
                                    onClick = { amountStr += op },
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                                ) {
                                    Text(op, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = ConvxColors.Accent)
                                }
                            }
                            if (hasMathOperator(amountStr)) {
                                Text(
                                    text = "= ${formatBRL(parseAmount(amountStr))}",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ConvxColors.AccentEmerald,
                                    modifier = Modifier.padding(start = 4.dp)
                                )
                            }
                        }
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
                        Text("Conta / Cartão", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = ConvxColors.TextSecondary)
                        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            WalletAccount.entries.forEach { w ->
                                LiquidGlassButton(onClick = { wallet = w }, isActive = wallet == w, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Box(Modifier.size(7.dp).background(if (wallet == w) ConvxColors.ActiveText else w.color, CircleShape))
                                        Text(w.label, fontSize = 12.sp, color = if (wallet == w) ConvxColors.ActiveText else ConvxColors.TextPrimary)
                                    }
                                }
                            }
                        }
                        GlassTextField(
                            value = notes,
                            onValueChange = { notes = it },
                            label = "Observação / nota (opcional)"
                        )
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
                                    val parsedDue = dueDayStr.toIntOrNull()?.takeIf { it in 1..31 }
                                    val item = BudgetEntry(
                                        id = if (fromCapture || ex == null) UUID.randomUUID().toString() else ex.id,
                                        title = title.trim(),
                                        category = category,
                                        type = type,
                                        amount = parseAmount(amountStr),
                                        isFixed = isFixed,
                                        isPending = isPending,
                                        monthKey = currentKey,
                                        wallet = wallet,
                                        dueDay = parsedDue,
                                        notes = notes.trim()
                                    )
                                    if (!fromCapture && ex != null) {
                                        val i = entries.indexOf(ex)
                                        if (i >= 0) entries[i] = item else entries.add(item)
                                    } else {
                                        entries.add(item)
                                    }
                                    persistEntries()
                                    val capId = editingCaptureId
                                    if (capId != null) {
                                        pendingCaptures.removeAll { it.id == capId }
                                        storage.savePendingCaptures(pendingCaptures.toList())
                                        editingCaptureId = null
                                        showToast("Captura aprovada e lançada ✓")
                                    }
                                    currentScreen = AppScreen.HOME
                                }
                            },
                            isActive = true,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (fromCapture) "Aprovar e salvar ✓" else "Salvar lançamento", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = ConvxColors.ActiveText)
                        }
                        if (ex != null && !fromCapture) {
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

                // FULL-SCREEN: Novo / Editar Gasto Diário
                AppScreen.DAILY_FORM -> {
                    val ex = editingDaily
                    var title by remember(ex?.id) { mutableStateOf(ex?.title ?: "") }
                    var amountStr by remember(ex?.id) { mutableStateOf(if (ex != null && ex.amount > 0) ex.amount.toString() else "") }
                    var dayStr by remember(ex?.id) { mutableStateOf(ex?.day?.toString() ?: now.get(Calendar.DAY_OF_MONTH).toString()) }
                    var category by remember(ex?.id) { mutableStateOf(ex?.category ?: Category.ALIMENTACAO) }
                    var wallet by remember(ex?.id) { mutableStateOf(ex?.wallet ?: WalletAccount.PIX) }

                    FullScreenPage(
                        title = if (ex == null) "Novo gasto diário" else "Editar gasto diário",
                        onBack = { editingDaily = null; currentScreen = AppScreen.HOME }
                    ) {
                        GlassTextField(value = title, onValueChange = { title = it }, label = "Descrição")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GlassTextField(value = amountStr, onValueChange = { amountStr = it }, label = "Valor (R$)", keyboardType = KeyboardType.Text, modifier = Modifier.weight(1f))
                            GlassTextField(value = dayStr, onValueChange = { dayStr = it }, label = "Dia", keyboardType = KeyboardType.Number, modifier = Modifier.width(96.dp))
                        }
                        if (hasMathOperator(amountStr)) {
                            Text("= ${formatBRL(parseAmount(amountStr))}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = ConvxColors.AccentEmerald)
                        }
                        Text("Categoria", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = ConvxColors.TextSecondary)
                        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Category.entries.filter { it != Category.RENDA }.forEach { cat ->
                                LiquidGlassButton(onClick = { category = cat }, isActive = category == cat, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)) {
                                    Text(cat.label, fontSize = 12.sp, color = if (category == cat) ConvxColors.ActiveText else ConvxColors.TextPrimary)
                                }
                            }
                        }
                        Text("Conta / Cartão", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = ConvxColors.TextSecondary)
                        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            WalletAccount.entries.forEach { w ->
                                LiquidGlassButton(onClick = { wallet = w }, isActive = wallet == w, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)) {
                                    Text(w.label, fontSize = 12.sp, color = if (wallet == w) ConvxColors.ActiveText else ConvxColors.TextPrimary)
                                }
                            }
                        }
                        LiquidGlassButton(
                            onClick = {
                                if (title.isNotBlank()) {
                                    val item = DailyExpense(
                                        id = ex?.id ?: UUID.randomUUID().toString(),
                                        title = title.trim(),
                                        day = dayStr.toIntOrNull()?.coerceIn(1, 31) ?: 1,
                                        amount = parseAmount(amountStr),
                                        category = category,
                                        monthKey = ex?.monthKey ?: currentKey,
                                        wallet = wallet
                                    )
                                    if (ex != null) {
                                        val i = daily.indexOf(ex)
                                        if (i >= 0) daily[i] = item else daily.add(item)
                                    } else daily.add(item)
                                    persistDaily()
                                    editingDaily = null
                                    currentScreen = AppScreen.HOME
                                }
                            },
                            isActive = true,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Salvar gasto", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = ConvxColors.ActiveText)
                        }
                        if (ex != null) {
                            LiquidGlassButton(
                                onClick = {
                                    daily.remove(ex); persistDaily()
                                    editingDaily = null; currentScreen = AppScreen.HOME
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Excluir gasto", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = ConvxColors.AccentCoral)
                            }
                        }
                    }
                }

                // FULL-SCREEN: Nova / Editar Parcela
                AppScreen.INSTALLMENT_FORM -> {
                    val ex = editingInstallment
                    var title by remember(ex?.id) { mutableStateOf(ex?.title ?: "") }
                    var card by remember(ex?.id) { mutableStateOf(ex?.card ?: "") }
                    var amountStr by remember(ex?.id) { mutableStateOf(if (ex != null && ex.monthlyAmount > 0) ex.monthlyAmount.toString() else "") }
                    var paidStr by remember(ex?.id) { mutableStateOf(ex?.paid?.toString() ?: "0") }
                    var totalStr by remember(ex?.id) { mutableStateOf(ex?.total?.toString() ?: "6") }

                    FullScreenPage(
                        title = if (ex == null) "Nova compra parcelada" else "Editar parcela",
                        onBack = { editingInstallment = null; currentScreen = AppScreen.HOME }
                    ) {
                        GlassTextField(value = title, onValueChange = { title = it }, label = "Compra")
                        GlassTextField(value = card, onValueChange = { card = it }, label = "Cartão / Loja")
                        GlassTextField(value = amountStr, onValueChange = { amountStr = it }, label = "Valor/mês (R$)", keyboardType = KeyboardType.Text)
                        if (hasMathOperator(amountStr)) {
                            Text("= ${formatBRL(parseAmount(amountStr))}/mês", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = ConvxColors.AccentEmerald)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GlassTextField(value = paidStr, onValueChange = { paidStr = it }, label = "Pagas", keyboardType = KeyboardType.Number, modifier = Modifier.weight(1f))
                            GlassTextField(value = totalStr, onValueChange = { totalStr = it }, label = "Total", keyboardType = KeyboardType.Number, modifier = Modifier.weight(1f))
                        }
                        LiquidGlassButton(
                            onClick = {
                                if (title.isNotBlank()) {
                                    val tot = totalStr.toIntOrNull()?.coerceAtLeast(1) ?: 1
                                    val pd = paidStr.toIntOrNull()?.coerceIn(0, tot) ?: 0
                                    val item = InstallmentItem(
                                        id = ex?.id ?: UUID.randomUUID().toString(),
                                        title = title.trim(),
                                        card = card.ifBlank { "Cartão" },
                                        monthlyAmount = parseAmount(amountStr),
                                        paid = pd,
                                        total = tot,
                                        color = ex?.color ?: settings.accent.color
                                    )
                                    if (ex != null) {
                                        val i = installments.indexOf(ex)
                                        if (i >= 0) installments[i] = item else installments.add(item)
                                    } else installments.add(item)
                                    persistInstallments()
                                    editingInstallment = null
                                    currentScreen = AppScreen.HOME
                                }
                            },
                            isActive = true,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Salvar parcela", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = ConvxColors.ActiveText)
                        }
                        if (ex != null) {
                            LiquidGlassButton(
                                onClick = {
                                    installments.remove(ex); persistInstallments()
                                    editingInstallment = null; currentScreen = AppScreen.HOME
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Excluir parcela", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = ConvxColors.AccentCoral)
                            }
                        }
                    }
                }

                // FULL-SCREEN: Novo / Editar Aporte
                AppScreen.INVESTMENT_FORM -> {
                    val ex = editingInvestment
                    var name by remember(ex?.id) { mutableStateOf(ex?.name ?: "") }
                    var kind by remember(ex?.id) { mutableStateOf(ex?.kind ?: "Renda Fixa") }
                    var investedStr by remember(ex?.id) { mutableStateOf(if (ex != null && ex.invested > 0) ex.invested.toString() else "") }
                    var currentStr by remember(ex?.id) { mutableStateOf(if (ex != null && ex.current > 0) ex.current.toString() else "") }

                    FullScreenPage(
                        title = if (ex == null) "Novo investimento" else "Editar investimento",
                        onBack = { editingInvestment = null; currentScreen = AppScreen.HOME }
                    ) {
                        GlassTextField(value = name, onValueChange = { name = it }, label = "Nome")
                        GlassTextField(value = kind, onValueChange = { kind = it }, label = "Tipo (ex: CDB, FII, Tesouro)")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GlassTextField(value = investedStr, onValueChange = { investedStr = it }, label = "Aplicado (R$)", keyboardType = KeyboardType.Text, modifier = Modifier.weight(1f))
                            GlassTextField(value = currentStr, onValueChange = { currentStr = it }, label = "Atual (R$)", keyboardType = KeyboardType.Text, modifier = Modifier.weight(1f))
                        }
                        LiquidGlassButton(
                            onClick = {
                                if (name.isNotBlank()) {
                                    val inv = parseAmount(investedStr)
                                    val cur = if (currentStr.isBlank()) inv else parseAmount(currentStr)
                                    val item = InvestmentItem(
                                        id = ex?.id ?: UUID.randomUUID().toString(),
                                        name = name.trim(),
                                        kind = kind.ifBlank { "Investimento" },
                                        invested = inv,
                                        current = cur,
                                        color = ex?.color ?: ConvxColors.AccentEmerald
                                    )
                                    if (ex != null) {
                                        val i = investments.indexOf(ex)
                                        if (i >= 0) investments[i] = item else investments.add(item)
                                    } else investments.add(item)
                                    persistInvestments()
                                    editingInvestment = null
                                    currentScreen = AppScreen.HOME
                                }
                            },
                            isActive = true,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Salvar aporte", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = ConvxColors.ActiveText)
                        }
                        if (ex != null) {
                            LiquidGlassButton(
                                onClick = {
                                    investments.remove(ex); persistInvestments()
                                    editingInvestment = null; currentScreen = AppScreen.HOME
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Excluir investimento", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = ConvxColors.AccentCoral)
                            }
                        }
                    }
                }

                // FULL-SCREEN: Nova / Editar Caixinha (Meta de Economia)
                AppScreen.GOAL_FORM -> {
                    val ex = editingGoal
                    var name by remember(ex?.id) { mutableStateOf(ex?.name ?: "") }
                    var targetStr by remember(ex?.id) { mutableStateOf(if (ex != null && ex.targetAmount > 0) ex.targetAmount.toString() else "") }
                    var savedStr by remember(ex?.id) { mutableStateOf(if (ex != null && ex.savedAmount > 0) ex.savedAmount.toString() else "") }

                    FullScreenPage(
                        title = if (ex == null) "Nova caixinha" else "Editar caixinha",
                        onBack = { editingGoal = null; currentScreen = AppScreen.HOME }
                    ) {
                        GlassTextField(value = name, onValueChange = { name = it }, label = "Objetivo (ex: Reserva, Viagem, Notebook)")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GlassTextField(value = savedStr, onValueChange = { savedStr = it }, label = "Guardado (R$)", keyboardType = KeyboardType.Text, modifier = Modifier.weight(1f))
                            GlassTextField(value = targetStr, onValueChange = { targetStr = it }, label = "Meta (R$)", keyboardType = KeyboardType.Text, modifier = Modifier.weight(1f))
                        }
                        LiquidGlassButton(
                            onClick = {
                                if (name.isNotBlank()) {
                                    val item = SavingsGoal(
                                        id = ex?.id ?: UUID.randomUUID().toString(),
                                        name = name.trim(),
                                        targetAmount = parseAmount(targetStr).coerceAtLeast(1.0),
                                        savedAmount = parseAmount(savedStr),
                                        color = ex?.color ?: settings.accent.color
                                    )
                                    if (ex != null) {
                                        val i = goals.indexOf(ex)
                                        if (i >= 0) goals[i] = item else goals.add(item)
                                    } else goals.add(item)
                                    persistGoals()
                                    editingGoal = null
                                    currentScreen = AppScreen.HOME
                                }
                            },
                            isActive = true,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Salvar caixinha", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = ConvxColors.ActiveText)
                        }
                        if (ex != null) {
                            LiquidGlassButton(
                                onClick = {
                                    goals.remove(ex); persistGoals()
                                    editingGoal = null; currentScreen = AppScreen.HOME
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Excluir caixinha", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = ConvxColors.AccentCoral)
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
internal fun SectionLabel(text: String) {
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
internal fun StatMiniCard(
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
    Box(
        modifier = modifier
            .background(baseColor)
            .drawWithCache {
                val w = size.width
                val h = size.height
                if (isDark) {
                    val c1 = Offset(w * 0.12f, h * 0.08f)
                    val r1 = (w * 0.65f).coerceAtLeast(1f)
                    val b1 = Brush.radialGradient(listOf(accentColor.copy(alpha = 0.17f), Color.Transparent), c1, r1)

                    val c2 = Offset(w * 0.88f, h * 0.14f)
                    val r2 = (w * 0.58f).coerceAtLeast(1f)
                    val b2 = Brush.radialGradient(listOf(Color(0xFF10B981).copy(alpha = 0.14f), Color.Transparent), c2, r2)

                    val c3 = Offset(w * 0.50f, h * 0.93f)
                    val r3 = (w * 0.72f).coerceAtLeast(1f)
                    val b3 = Brush.radialGradient(listOf(accentColor.copy(alpha = 0.15f), Color.Transparent), c3, r3)

                    onDrawBehind {
                        drawCircle(brush = b1, radius = r1, center = c1)
                        drawCircle(brush = b2, radius = r2, center = c2)
                        drawCircle(brush = b3, radius = r3, center = c3)
                    }
                } else {
                    val c1 = Offset(w * 0.15f, h * 0.08f)
                    val r1 = (w * 0.65f).coerceAtLeast(1f)
                    val b1 = Brush.radialGradient(listOf(accentColor.copy(alpha = 0.16f), Color.Transparent), c1, r1)

                    val c2 = Offset(w * 0.85f, h * 0.18f)
                    val r2 = (w * 0.60f).coerceAtLeast(1f)
                    val b2 = Brush.radialGradient(listOf(Color(0xFF34D399).copy(alpha = 0.14f), Color.Transparent), c2, r2)

                    onDrawBehind {
                        drawCircle(brush = b1, radius = r1, center = c1)
                        drawCircle(brush = b2, radius = r2, center = c2)
                    }
                }
            }
    )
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
internal fun EmptyStateCard(title: String, message: String) {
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
internal fun GlassTextField(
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
    isPositive: Boolean,
    hideValues: Boolean = false,
    monthlyGoal: Double = 0.0,
    spentAmount: Double = 0.0,
    maskMoney: (Double) -> String = { formatBRL(it) }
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
        AnimatedContent(
            targetState = Pair(hideValues, balanceText),
            transitionSpec = {
                (fadeIn(tween(220)) + scaleIn(initialScale = 0.94f, animationSpec = tween(220)))
                    .togetherWith(fadeOut(tween(150)) + scaleOut(targetScale = 0.96f, animationSpec = tween(150)))
            },
            label = "hero_balance_anim"
        ) { (_, text) ->
            Text(text, fontSize = 36.sp, fontWeight = FontWeight.Bold, color = if (isPositive) ConvxColors.AccentEmerald else ConvxColors.TextPrimary)
        }
        Box(Modifier.fillMaxWidth().height(5.dp).clip(CircleShape).background(ConvxColors.GlassBorderSubtle)) {
            Box(Modifier.fillMaxWidth(progress.coerceIn(0f, 1f)).fillMaxHeight().background(if (isPositive) ConvxColors.AccentEmerald else ConvxColors.Accent, CircleShape))
        }
        Text(subtitle, fontSize = 12.5.sp, color = ConvxColors.TextSecondary)

        if (monthlyGoal > 0.0) {
            val goalRatio = (spentAmount / monthlyGoal).toFloat().coerceIn(0f, 1f)
            val goalPct = ((spentAmount / monthlyGoal) * 100).toInt()
            val remaining = (monthlyGoal - spentAmount).coerceAtLeast(0.0)
            val goalColor = when {
                goalPct >= 95 -> ConvxColors.AccentCoral
                goalPct >= 70 -> ConvxColors.AccentAmber
                else -> ConvxColors.AccentEmerald
            }
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Meta mensal ($goalPct%)", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = goalColor)
                    Text(
                        if (spentAmount <= monthlyGoal) "Resta ${maskMoney(remaining)}" else "Acima da meta!",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = ConvxColors.TextSecondary
                    )
                }
                Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(ConvxColors.GlassBorderSubtle)) {
                    Box(Modifier.fillMaxWidth(goalRatio).fillMaxHeight().background(goalColor, CircleShape))
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            LiquidGlassChip(modifier = Modifier.weight(1f)) {
                Column {
                    Text("ENTRA", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = ConvxColors.TextMuted)
                    AnimatedContent(
                        targetState = incomeText,
                        transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(140)) },
                        label = "hero_inc_anim"
                    ) { txt ->
                        Text(txt, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = ConvxColors.AccentEmerald)
                    }
                }
            }
            LiquidGlassChip(modifier = Modifier.weight(1f)) {
                Column {
                    Text("SAI", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = ConvxColors.TextMuted)
                    AnimatedContent(
                        targetState = expenseText,
                        transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(140)) },
                        label = "hero_exp_anim"
                    ) { txt ->
                        Text(txt, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = ConvxColors.TextPrimary)
                    }
                }
            }
        }
    }
}
