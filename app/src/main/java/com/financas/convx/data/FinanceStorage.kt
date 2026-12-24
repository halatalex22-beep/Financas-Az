package com.financas.convx.data

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import com.financas.convx.model.*
import com.financas.convx.ui.theme.AccentPreset
import org.json.JSONArray
import org.json.JSONObject

data class UserSettings(
    val isDark: Boolean = true,
    val accent: AccentPreset = AccentPreset.BLUE,
    val userName: String = "Minha Conta",
    val userEmail: String = "",
    val userTagline: String = "Controle financeiro pessoal",
    val hideValues: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val monthlyGoal: Double = 0.0,
    val closingDay: Int = 1,
    val isLoggedIn: Boolean = false,
    val biometricLock: Boolean = false,
    val dueRemindersEnabled: Boolean = true,
    val autoRepeatFixed: Boolean = true,
    val autoSaveBankCaptures: Boolean = false
)

class FinanceStorage(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("financas_az_prefs", Context.MODE_PRIVATE)

    private fun refreshWidget() {
        widgetExecutor.execute {
            runCatching { com.financas.convx.widget.FinancasWidgetProvider.updateAll(appContext) }
            runCatching { com.financas.convx.widget.TodayWidgetProvider.updateAll(appContext) }
        }
    }

    fun loadSettings(): UserSettings {
        val accentName = prefs.getString("accent", AccentPreset.BLUE.name) ?: AccentPreset.BLUE.name
        val accent = AccentPreset.entries.firstOrNull { it.name == accentName } ?: AccentPreset.BLUE
        return UserSettings(
            isDark = prefs.getBoolean("is_dark", true),
            accent = accent,
            userName = prefs.getString("user_name", "Minha Conta") ?: "Minha Conta",
            userEmail = prefs.getString("user_email", "") ?: "",
            userTagline = prefs.getString("user_tagline", "Controle financeiro pessoal") ?: "Controle financeiro pessoal",
            hideValues = prefs.getBoolean("hide_values", false),
            hapticsEnabled = prefs.getBoolean("haptics", true),
            monthlyGoal = prefs.getFloat("monthly_goal", 0f).toDouble(),
            closingDay = prefs.getInt("closing_day", 1).coerceIn(1, 31),
            isLoggedIn = prefs.getBoolean("is_logged_in", false),
            biometricLock = prefs.getBoolean("biometric_lock", false),
            dueRemindersEnabled = prefs.getBoolean("due_reminders", true),
            autoRepeatFixed = prefs.getBoolean("auto_repeat_fixed", true),
            autoSaveBankCaptures = prefs.getBoolean("auto_save_bank_captures", false)
        )
    }

    fun saveSettings(s: UserSettings) {
        prefs.edit()
            .putBoolean("is_dark", s.isDark)
            .putString("accent", s.accent.name)
            .putString("user_name", s.userName)
            .putString("user_email", s.userEmail)
            .putString("user_tagline", s.userTagline)
            .putBoolean("hide_values", s.hideValues)
            .putBoolean("haptics", s.hapticsEnabled)
            .putFloat("monthly_goal", s.monthlyGoal.toFloat())
            .putInt("closing_day", s.closingDay)
            .putBoolean("is_logged_in", s.isLoggedIn)
            .putBoolean("biometric_lock", s.biometricLock)
            .putBoolean("due_reminders", s.dueRemindersEnabled)
            .putBoolean("auto_repeat_fixed", s.autoRepeatFixed)
            .putBoolean("auto_save_bank_captures", s.autoSaveBankCaptures)
            .apply()
        refreshWidget()
    }

    private fun hashPassword(raw: String): String {
        val bytes = java.security.MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun hasRegisteredAccount(): Boolean =
        !prefs.getString("auth_email", null).isNullOrBlank() &&
            !prefs.getString("auth_pass_hash", null).isNullOrBlank()

    fun getRegisteredEmail(): String = prefs.getString("auth_email", "") ?: ""

    fun registerAccount(name: String, email: String, password: String, current: UserSettings): UserSettings {
        val cleanName = name.trim().ifBlank { "Minha Conta" }
        val cleanEmail = email.trim().lowercase()
        prefs.edit()
            .putString("auth_email", cleanEmail)
            .putString("auth_pass_hash", hashPassword(password))
            .apply()
        val updated = current.copy(
            userName = cleanName,
            userEmail = cleanEmail,
            isLoggedIn = true
        )
        saveSettings(updated)
        return updated
    }

    fun authenticate(email: String, password: String): Boolean {
        val savedEmail = prefs.getString("auth_email", "")?.trim()?.lowercase() ?: ""
        val savedHash = prefs.getString("auth_pass_hash", "") ?: ""
        if (savedEmail.isBlank() || savedHash.isBlank()) return false
        return email.trim().lowercase() == savedEmail && hashPassword(password) == savedHash
    }

    fun loadEntries(): List<BudgetEntry> {
        val raw = prefs.getString("entries_json", null) ?: return emptyList()
        return parseEntries(raw)
    }

    private fun parseEntries(raw: String): List<BudgetEntry> = runCatching {
        val arr = JSONArray(raw)
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            val due = o.optInt("dueDay", -1)
            BudgetEntry(
                id = o.getString("id"),
                title = o.getString("title"),
                category = Category.entries.firstOrNull { it.name == o.optString("category") } ?: Category.OUTROS,
                type = EntryType.entries.firstOrNull { it.name == o.optString("type") } ?: EntryType.EXPENSE,
                amount = o.optDouble("amount", 0.0),
                isFixed = o.optBoolean("isFixed", false),
                isPending = o.optBoolean("isPending", false),
                monthKey = o.optString("monthKey", ""),
                wallet = WalletAccount.entries.firstOrNull { it.name == o.optString("wallet") } ?: WalletAccount.PIX,
                dueDay = if (due in 1..31) due else null,
                notes = o.optString("notes", "")
            )
        }
    }.getOrDefault(emptyList())

    fun saveEntries(list: List<BudgetEntry>) {
        val arr = JSONArray()
        list.forEach { e ->
            arr.put(JSONObject().apply {
                put("id", e.id)
                put("title", e.title)
                put("category", e.category.name)
                put("type", e.type.name)
                put("amount", e.amount)
                put("isFixed", e.isFixed)
                put("isPending", e.isPending)
                put("monthKey", e.monthKey)
                put("wallet", e.wallet.name)
                if (e.dueDay != null) put("dueDay", e.dueDay)
                if (e.notes.isNotBlank()) put("notes", e.notes)
            })
        }
        writeTracked("entries", "entries_json", arr)
        refreshWidget()
    }

    fun loadDaily(): List<DailyExpense> {
        val raw = prefs.getString("daily_json", null) ?: return emptyList()
        return parseDaily(raw)
    }

    private fun parseDaily(raw: String): List<DailyExpense> = runCatching {
        val arr = JSONArray(raw)
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            DailyExpense(
                id = o.getString("id"),
                title = o.getString("title"),
                day = o.optInt("day", 1),
                amount = o.optDouble("amount", 0.0),
                category = Category.entries.firstOrNull { it.name == o.optString("category") } ?: Category.OUTROS,
                monthKey = o.optString("monthKey", ""),
                wallet = WalletAccount.entries.firstOrNull { it.name == o.optString("wallet") } ?: WalletAccount.PIX
            )
        }
    }.getOrDefault(emptyList())

    fun saveDaily(list: List<DailyExpense>) {
        val arr = JSONArray()
        list.forEach { d ->
            arr.put(JSONObject().apply {
                put("id", d.id)
                put("title", d.title)
                put("day", d.day)
                put("amount", d.amount)
                put("category", d.category.name)
                put("monthKey", d.monthKey)
                put("wallet", d.wallet.name)
            })
        }
        writeTracked("daily", "daily_json", arr)
    }

    fun loadInstallments(): List<InstallmentItem> {
        val raw = prefs.getString("installments_json", null) ?: return emptyList()
        return parseInstallments(raw)
    }

    private fun parseInstallments(raw: String): List<InstallmentItem> = runCatching {
        val arr = JSONArray(raw)
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            InstallmentItem(
                id = o.getString("id"),
                title = o.getString("title"),
                card = o.optString("card", "Cartão"),
                monthlyAmount = o.optDouble("monthlyAmount", 0.0),
                paid = o.optInt("paid", 0),
                total = o.optInt("total", 1),
                color = Color(o.optInt("color", Color(0xFF0A84FF).toArgb()))
            )
        }
    }.getOrDefault(emptyList())

    fun saveInstallments(list: List<InstallmentItem>) {
        val arr = JSONArray()
        list.forEach { p ->
            arr.put(JSONObject().apply {
                put("id", p.id)
                put("title", p.title)
                put("card", p.card)
                put("monthlyAmount", p.monthlyAmount)
                put("paid", p.paid)
                put("total", p.total)
                put("color", p.color.toArgb())
            })
        }
        writeTracked("installments", "installments_json", arr)
    }

    fun loadInvestments(): List<InvestmentItem> {
        val raw = prefs.getString("investments_json", null) ?: return emptyList()
        return parseInvestments(raw)
    }

    private fun parseInvestments(raw: String): List<InvestmentItem> = runCatching {
        val arr = JSONArray(raw)
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            InvestmentItem(
                id = o.getString("id"),
                name = o.getString("name"),
                kind = o.optString("kind", "Renda Fixa"),
                invested = o.optDouble("invested", 0.0),
                current = o.optDouble("current", 0.0),
                color = Color(o.optInt("color", Color(0xFF10B981).toArgb()))
            )
        }
    }.getOrDefault(emptyList())

    fun saveInvestments(list: List<InvestmentItem>) {
        val arr = JSONArray()
        list.forEach { inv ->
            arr.put(JSONObject().apply {
                put("id", inv.id)
                put("name", inv.name)
                put("kind", inv.kind)
                put("invested", inv.invested)
                put("current", inv.current)
                put("color", inv.color.toArgb())
            })
        }
        writeTracked("investments", "investments_json", arr)
    }

    fun loadGoals(): List<SavingsGoal> {
        val raw = prefs.getString("goals_json", null) ?: return emptyList()
        return parseGoals(raw)
    }

    private fun parseGoals(raw: String): List<SavingsGoal> = runCatching {
        val arr = JSONArray(raw)
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            SavingsGoal(
                id = o.getString("id"),
                name = o.getString("name"),
                targetAmount = o.optDouble("targetAmount", 0.0),
                savedAmount = o.optDouble("savedAmount", 0.0),
                color = Color(o.optInt("color", Color(0xFF0A84FF).toArgb()))
            )
        }
    }.getOrDefault(emptyList())

    fun saveGoals(list: List<SavingsGoal>) {
        val arr = JSONArray()
        list.forEach { g ->
            arr.put(JSONObject().apply {
                put("id", g.id)
                put("name", g.name)
                put("targetAmount", g.targetAmount)
                put("savedAmount", g.savedAmount)
                put("color", g.color.toArgb())
            })
        }
        writeTracked("goals", "goals_json", arr)
    }

    fun loadCategoryLimits(): Map<Category, Double> {
        val raw = prefs.getString("category_limits_json", null) ?: return emptyMap()
        return parseCategoryLimits(raw)
    }

    private fun parseCategoryLimits(raw: String): Map<Category, Double> = runCatching {
        val obj = JSONObject(raw)
        val out = mutableMapOf<Category, Double>()
        Category.entries.forEach { cat ->
            if (obj.has(cat.name)) {
                val v = obj.optDouble(cat.name, 0.0)
                if (v > 0.0) out[cat] = v
            }
        }
        out
    }.getOrDefault(emptyMap())

    fun saveCategoryLimits(limits: Map<Category, Double>) {
        val obj = JSONObject()
        limits.forEach { (cat, value) ->
            if (value > 0.0) obj.put(cat.name, value)
        }
        prefs.edit().putString("category_limits_json", obj.toString()).apply()
    }

    // -------------------------------------------------------------------------
    // Backup Completo JSON & Exportação CSV
    // -------------------------------------------------------------------------

    fun exportAllToJson(): String {
        val root = JSONObject()
        root.put("app", "FinancasAz")
        root.put("version", "1.8.0")
        root.put("exportedAt", System.currentTimeMillis())
        root.put("entries", JSONArray(prefs.getString("entries_json", "[]") ?: "[]"))
        root.put("daily", JSONArray(prefs.getString("daily_json", "[]") ?: "[]"))
        root.put("installments", JSONArray(prefs.getString("installments_json", "[]") ?: "[]"))
        root.put("investments", JSONArray(prefs.getString("investments_json", "[]") ?: "[]"))
        root.put("goals", JSONArray(prefs.getString("goals_json", "[]") ?: "[]"))
        root.put("categoryLimits", JSONObject(prefs.getString("category_limits_json", "{}") ?: "{}"))
        root.put("cards", JSONArray(prefs.getString("cards_json", "[]") ?: "[]"))
        root.put("splits", JSONArray(prefs.getString("splits_json", "[]") ?: "[]"))
        root.put("syncMeta", JSONObject().apply {
            put("itemTs", loadJsonObj(KEY_ITEM_TS))
            put("tombstones", loadJsonObj(KEY_TOMBSTONES))
        })
        val s = loadSettings()
        root.put("settings", JSONObject().apply {
            put("userName", s.userName)
            put("userTagline", s.userTagline)
            put("monthlyGoal", s.monthlyGoal)
            put("closingDay", s.closingDay)
            put("accent", s.accent.name)
            put("isDark", s.isDark)
        })
        return root.toString(2)
    }

    fun importAllFromJson(raw: String): Boolean = runCatching {
        val root = JSONObject(raw)
        if (root.has("entries")) {
            saveEntries(parseEntries(root.getJSONArray("entries").toString()))
        }
        if (root.has("daily")) {
            saveDaily(parseDaily(root.getJSONArray("daily").toString()))
        }
        if (root.has("installments")) {
            saveInstallments(parseInstallments(root.getJSONArray("installments").toString()))
        }
        if (root.has("investments")) {
            saveInvestments(parseInvestments(root.getJSONArray("investments").toString()))
        }
        if (root.has("goals")) {
            saveGoals(parseGoals(root.getJSONArray("goals").toString()))
        }
        if (root.has("categoryLimits")) {
            saveCategoryLimits(parseCategoryLimits(root.getJSONObject("categoryLimits").toString()))
        }
        if (root.has("cards")) {
            saveCards(parseCards(root.getJSONArray("cards").toString()))
        }
        if (root.has("splits")) {
            saveSplits(parseSplits(root.getJSONArray("splits").toString()))
        }
        if (root.has("settings")) {
            val so = root.getJSONObject("settings")
            val cur = loadSettings()
            val accent = AccentPreset.entries.firstOrNull { it.name == so.optString("accent") } ?: cur.accent
            saveSettings(
                cur.copy(
                    userName = so.optString("userName", cur.userName),
                    userTagline = so.optString("userTagline", cur.userTagline),
                    monthlyGoal = so.optDouble("monthlyGoal", cur.monthlyGoal),
                    closingDay = so.optInt("closingDay", cur.closingDay).coerceIn(1, 31),
                    accent = accent
                )
            )
        }
        true
    }.getOrDefault(false)

    fun exportMonthToCsv(
        monthEntries: List<BudgetEntry>,
        monthDaily: List<DailyExpense>,
        monthLabel: String
    ): String = buildString {
        appendLine("Periodo,Origem,Descricao,Categoria,Conta,Tipo,Valor,Fixo,Pendente,Vencimento")
        monthEntries.forEach { e ->
            val safeTitle = e.title.replace("\"", "\"\"")
            appendLine(
                "\"$monthLabel\",Orcamento,\"$safeTitle\",${e.category.label},${e.wallet.label},${e.type.label},${"%.2f".format(java.util.Locale.US, e.amount)},${if (e.isFixed) "Sim" else "Nao"},${if (e.isPending) "Sim" else "Nao"},${e.dueDay ?: ""}"
            )
        }
        monthDaily.forEach { d ->
            val safeTitle = d.title.replace("\"", "\"\"")
            appendLine(
                "\"$monthLabel\",Diario,\"$safeTitle\",${d.category.label},${d.wallet.label},Despesa,${"%.2f".format(java.util.Locale.US, d.amount)},Nao,Nao,Dia ${d.day}"
            )
        }
    }

    // -------------------------------------------------------------------------
    // Fila de Capturas Automáticas de Notificações Bancárias
    // -------------------------------------------------------------------------

    fun loadPendingCaptures(): List<CapturedTransaction> {
        val raw = prefs.getString("pending_captures_json", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                CapturedTransaction(
                    id = o.getString("id"),
                    title = o.getString("title"),
                    amount = o.optDouble("amount", 0.0),
                    type = EntryType.entries.firstOrNull { it.name == o.optString("type") } ?: EntryType.EXPENSE,
                    category = Category.entries.firstOrNull { it.name == o.optString("category") } ?: Category.OUTROS,
                    wallet = WalletAccount.entries.firstOrNull { it.name == o.optString("wallet") } ?: WalletAccount.PIX,
                    sourceBank = o.optString("sourceBank", "Banco"),
                    rawText = o.optString("rawText", ""),
                    timestamp = o.optLong("timestamp", System.currentTimeMillis())
                )
            }
        }.getOrDefault(emptyList())
    }

    fun savePendingCaptures(list: List<CapturedTransaction>) {
        val arr = JSONArray()
        list.take(50).forEach { c ->
            arr.put(JSONObject().apply {
                put("id", c.id)
                put("title", c.title)
                put("amount", c.amount)
                put("type", c.type.name)
                put("category", c.category.name)
                put("wallet", c.wallet.name)
                put("sourceBank", c.sourceBank)
                put("rawText", c.rawText)
                put("timestamp", c.timestamp)
            })
        }
        prefs.edit().putString("pending_captures_json", arr.toString()).apply()
    }

    fun isDuplicateRecentCapture(capture: CapturedTransaction, windowMs: Long = 300_000L): Boolean {
        val now = capture.timestamp
        val normTitle = capture.title.trim().lowercase()
        val raw = prefs.getString("recent_captures_log_json", null)
        if (!raw.isNullOrBlank()) {
            val hit = runCatching {
                val arr = JSONArray(raw)
                (0 until arr.length()).any { i ->
                    val o = arr.getJSONObject(i)
                    val ts = o.optLong("ts", 0L)
                    if (kotlin.math.abs(now - ts) > windowMs) return@any false
                    val sameRaw = o.optString("raw", "") == capture.rawText && capture.rawText.isNotBlank()
                    val sameAmount = kotlin.math.abs(o.optDouble("amt", -1.0) - capture.amount) < 0.01
                    val sameType = o.optString("type", "") == capture.type.name
                    val sameWallet = o.optString("wallet", "") == capture.wallet.name
                    val prevTitle = o.optString("title", "")
                    val similarTitle = normTitle == prevTitle ||
                        (normTitle.length >= 4 && prevTitle.contains(normTitle)) ||
                        (prevTitle.length >= 4 && normTitle.contains(prevTitle))
                    sameRaw || (sameAmount && sameType && (sameWallet || similarTitle))
                }
            }.getOrDefault(false)
            if (hit) return true
        }
        return false
    }

    fun recordRecentCapture(capture: CapturedTransaction) {
        val now = capture.timestamp
        val arr = runCatching {
            JSONArray(prefs.getString("recent_captures_log_json", "[]") ?: "[]")
        }.getOrDefault(JSONArray())
        val kept = JSONArray()
        // Mantém entradas das últimas 24h (máx. 40)
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            if (now - o.optLong("ts", 0L) <= 86_400_000L && kept.length() < 39) {
                kept.put(o)
            }
        }
        kept.put(JSONObject().apply {
            put("ts", capture.timestamp)
            put("amt", capture.amount)
            put("type", capture.type.name)
            put("wallet", capture.wallet.name)
            put("title", capture.title.trim().lowercase())
            put("raw", capture.rawText)
        })
        prefs.edit().putString("recent_captures_log_json", kept.toString()).apply()
    }

    fun addPendingCapture(capture: CapturedTransaction, bypassDedup: Boolean = false): Boolean {
        val current = loadPendingCaptures().toMutableList()
        if (!bypassDedup) {
            val normTitle = capture.title.trim().lowercase()
            val dupInQueue = current.any { existing ->
                val withinWindow = kotlin.math.abs(existing.timestamp - capture.timestamp) <= 300_000L
                if (!withinWindow) return@any false
                val sameRaw = existing.rawText == capture.rawText && capture.rawText.isNotBlank()
                val sameAmount = kotlin.math.abs(existing.amount - capture.amount) < 0.01
                val sameType = existing.type == capture.type
                val sameWallet = existing.wallet == capture.wallet
                val existingNorm = existing.title.trim().lowercase()
                val similarTitle = normTitle == existingNorm ||
                    (normTitle.length >= 4 && existingNorm.contains(normTitle)) ||
                    (existingNorm.length >= 4 && normTitle.contains(existingNorm))
                sameRaw || (sameAmount && sameType && (sameWallet || similarTitle))
            }
            if (dupInQueue || isDuplicateRecentCapture(capture)) return false
            recordRecentCapture(capture)
        }
        current.add(0, capture)
        savePendingCaptures(current)
        return true
    }

    // -------------------------------------------------------------------------
    // Foto de Perfil Local (Galeria)
    // -------------------------------------------------------------------------

    private fun avatarFile(): java.io.File = java.io.File(appContext.filesDir, "profile_avatar.jpg")

    fun saveProfileAvatar(uri: android.net.Uri): Boolean = runCatching {
        // 1. Lê apenas as dimensões para calcular amostragem segura (evita OOM em fotos grandes)
        val boundsOpts = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
        appContext.contentResolver.openInputStream(uri)?.use {
            android.graphics.BitmapFactory.decodeStream(it, null, boundsOpts)
        }
        val maxDim = maxOf(boundsOpts.outWidth, boundsOpts.outHeight).coerceAtLeast(1)
        var sample = 1
        while (maxDim / sample > 720) sample *= 2

        val decodeOpts = android.graphics.BitmapFactory.Options().apply { inSampleSize = sample }
        val decoded = appContext.contentResolver.openInputStream(uri)?.use {
            android.graphics.BitmapFactory.decodeStream(it, null, decodeOpts)
        } ?: return false

        // 2. Corrige orientação EXIF (evita fotos de câmera deitadas)
        val rotationDegrees = runCatching {
            appContext.contentResolver.openInputStream(uri)?.use { stream ->
                when (
                    android.media.ExifInterface(stream).getAttributeInt(
                        android.media.ExifInterface.TAG_ORIENTATION,
                        android.media.ExifInterface.ORIENTATION_NORMAL
                    )
                ) {
                    android.media.ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    android.media.ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    android.media.ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            } ?: 0f
        }.getOrDefault(0f)

        val oriented = if (rotationDegrees != 0f) {
            val matrix = android.graphics.Matrix().apply { postRotate(rotationDegrees) }
            android.graphics.Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
        } else {
            decoded
        }

        // 3. Recorte quadrado centralizado + redimensionamento para 360x360
        val side = minOf(oriented.width, oriented.height)
        val x = (oriented.width - side) / 2
        val y = (oriented.height - side) / 2
        val square = android.graphics.Bitmap.createBitmap(oriented, x, y, side, side)
        val finalBmp = android.graphics.Bitmap.createScaledBitmap(square, 360, 360, true)

        avatarFile().outputStream().use { out ->
            finalBmp.compress(android.graphics.Bitmap.CompressFormat.JPEG, 88, out)
        }
        if (square !== oriented) square.recycle()
        if (finalBmp !== square) finalBmp.recycle()
        if (oriented !== decoded) oriented.recycle()
        decoded.recycle()
        true
    }.getOrDefault(false)

    fun loadProfileAvatarBitmap(): androidx.compose.ui.graphics.ImageBitmap? = runCatching {
        val f = avatarFile()
        if (!f.exists()) return null
        val bmp = android.graphics.BitmapFactory.decodeFile(f.absolutePath) ?: return null
        bmp.asImageBitmap()
    }.getOrNull()

    fun clearProfileAvatar() {
        runCatching { avatarFile().delete() }
    }

    /** Baixa a foto da conta Google (em alta resolução) e salva localmente para uso offline e no dock. */
    fun saveProfileAvatarFromUrl(rawUrl: String): Boolean = runCatching {
        val urlStr = rawUrl.trim()
            .replace("=s96-c", "=s360-c")
            .replace("=s64-c", "=s360-c")
        if (!urlStr.startsWith("https://") && !urlStr.startsWith("http://")) return false
        val conn = (java.net.URL(urlStr).openConnection() as java.net.HttpURLConnection).apply {
            connectTimeout = 8000
            readTimeout = 8000
            instanceFollowRedirects = true
        }
        try {
            if (conn.responseCode !in 200..299) return false
            val decoded = conn.inputStream.use { stream ->
                android.graphics.BitmapFactory.decodeStream(stream)
            } ?: return false
            val side = minOf(decoded.width, decoded.height)
            val x = (decoded.width - side) / 2
            val y = (decoded.height - side) / 2
            val square = android.graphics.Bitmap.createBitmap(decoded, x, y, side, side)
            val finalBmp = android.graphics.Bitmap.createScaledBitmap(square, 360, 360, true)
            avatarFile().outputStream().use { out ->
                finalBmp.compress(android.graphics.Bitmap.CompressFormat.JPEG, 90, out)
            }
            if (square !== decoded) square.recycle()
            if (finalBmp !== square) finalBmp.recycle()
            decoded.recycle()
            true
        } finally {
            conn.disconnect()
        }
    }.getOrDefault(false)

    fun getLastCloudSyncMillis(): Long = prefs.getLong("last_cloud_sync_ms", 0L)

    fun setLastCloudSyncMillis(ts: Long) {
        prefs.edit().putLong("last_cloud_sync_ms", ts).apply()
    }

    // -------------------------------------------------------------------------
    // Sincronização inteligente item a item (sem perder alterações entre aparelhos)
    // -------------------------------------------------------------------------

    private companion object {
        private val widgetExecutor = java.util.concurrent.Executors.newSingleThreadExecutor()
        const val KEY_ITEM_TS = "sync_item_ts_json"
        const val KEY_TOMBSTONES = "sync_tombstones_json"
        const val TOMBSTONE_TTL_MS = 120L * 24 * 60 * 60 * 1000
        val SYNC_COLLECTIONS = listOf(
            "entries" to "entries_json",
            "daily" to "daily_json",
            "installments" to "installments_json",
            "investments" to "investments_json",
            "goals" to "goals_json",
            "cards" to "cards_json",
            "splits" to "splits_json"
        )
    }

    private fun loadJsonObj(key: String): JSONObject =
        runCatching { JSONObject(prefs.getString(key, "{}") ?: "{}") }.getOrDefault(JSONObject())

    private fun loadJsonArr(key: String): JSONArray =
        runCatching { JSONArray(prefs.getString(key, "[]") ?: "[]") }.getOrDefault(JSONArray())

    private fun pruneTombstones(tomb: JSONObject): JSONObject {
        val limit = System.currentTimeMillis() - TOMBSTONE_TTL_MS
        val out = JSONObject()
        tomb.keys().forEach { k -> val t = tomb.optLong(k, 0L); if (t >= limit) out.put(k, t) }
        return out
    }

    /** Salva uma lista registrando quais itens mudaram/foram apagados (para o merge entre aparelhos). */
    private fun writeTracked(kind: String, key: String, arr: JSONArray) {
        val old = loadJsonArr(key)
        val oldMap = HashMap<String, String>()
        for (i in 0 until old.length()) {
            val o = old.optJSONObject(i) ?: continue
            oldMap[o.optString("id")] = o.toString()
        }
        val ts = loadJsonObj(KEY_ITEM_TS)
        val tomb = loadJsonObj(KEY_TOMBSTONES)
        val now = System.currentTimeMillis()
        val newIds = HashSet<String>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val id = o.optString("id")
            newIds.add(id)
            if (oldMap[id] != o.toString()) {
                ts.put("$kind:$id", now)
                tomb.remove("$kind:$id")
            }
        }
        oldMap.keys.forEach { id ->
            if (id !in newIds) {
                tomb.put("$kind:$id", now)
                ts.remove("$kind:$id")
            }
        }
        prefs.edit()
            .putString(key, arr.toString())
            .putString(KEY_ITEM_TS, ts.toString())
            .putString(KEY_TOMBSTONES, pruneTombstones(tomb).toString())
            .apply()
        refreshWidget()
    }

    /**
     * Junta o backup da nuvem com os dados locais item a item:
     * - itens novos dos dois lados são mantidos;
     * - em conflito vence a edição mais recente;
     * - exclusões são respeitadas (tombstones).
     * Retorna true se algo mudou localmente.
     */
    fun mergeFromRemoteJson(raw: String): Boolean = runCatching {
        val root = JSONObject(raw)
        val meta = root.optJSONObject("syncMeta") ?: JSONObject()
        val remoteTs = meta.optJSONObject("itemTs") ?: JSONObject()
        val remoteTomb = meta.optJSONObject("tombstones") ?: JSONObject()
        val localTs = loadJsonObj(KEY_ITEM_TS)
        val localTomb = loadJsonObj(KEY_TOMBSTONES)

        // Tombstones combinados (vale o mais recente)
        val tomb = JSONObject(localTomb.toString())
        remoteTomb.keys().forEach { k ->
            val rt = remoteTomb.optLong(k, 0L)
            if (rt > tomb.optLong(k, 0L)) tomb.put(k, rt)
        }
        val mergedTs = JSONObject(localTs.toString())

        var changed = false
        val editor = prefs.edit()
        SYNC_COLLECTIONS.forEach { (kind, key) ->
            val localArr = loadJsonArr(key)
            val remoteArr = root.optJSONArray(kind) ?: JSONArray()
            val result = LinkedHashMap<String, JSONObject>()
            for (i in 0 until localArr.length()) {
                val o = localArr.optJSONObject(i) ?: continue
                result[o.optString("id")] = o
            }
            for (i in 0 until remoteArr.length()) {
                val ro = remoteArr.optJSONObject(i) ?: continue
                val id = ro.optString("id")
                if (id.isBlank()) continue
                val k = "$kind:$id"
                val rts = remoteTs.optLong(k, 0L)
                val lts = localTs.optLong(k, 0L)
                val local = result[id]
                if (local == null) {
                    if (tomb.optLong(k, 0L) < rts || (rts == 0L && !tomb.has(k))) {
                        result[id] = ro
                        if (rts > 0L) mergedTs.put(k, rts)
                    }
                } else if (rts > lts && local.toString() != ro.toString()) {
                    result[id] = ro
                    mergedTs.put(k, rts)
                }
            }
            // Aplica exclusões
            val toRemove = result.keys.filter { id ->
                val k = "$kind:$id"
                tomb.has(k) && tomb.optLong(k, 0L) >= mergedTs.optLong(k, 0L)
            }
            toRemove.forEach { id -> result.remove(id); mergedTs.remove("$kind:$id") }

            val out = JSONArray()
            result.values.forEach { out.put(it) }
            if (out.toString() != localArr.toString()) {
                changed = true
                editor.putString(key, out.toString())
            }
        }
        editor.putString(KEY_ITEM_TS, mergedTs.toString())
        editor.putString(KEY_TOMBSTONES, pruneTombstones(tomb).toString())
        editor.apply()
        if (changed) refreshWidget()
        changed
    }.getOrDefault(false)

    // -------------------------------------------------------------------------
    // Cartões de crédito (faturas)
    // -------------------------------------------------------------------------

    fun loadCards(): List<CreditCard> = parseCards(prefs.getString("cards_json", "[]") ?: "[]")

    private fun parseCards(raw: String): List<CreditCard> = runCatching {
        val arr = JSONArray(raw)
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            CreditCard(
                id = o.getString("id"),
                name = o.optString("name", "Cartão"),
                wallet = WalletAccount.entries.firstOrNull { it.name == o.optString("wallet") } ?: WalletAccount.CARTAO,
                closingDay = o.optInt("closingDay", 1).coerceIn(1, 31),
                dueDay = o.optInt("dueDay", 10).coerceIn(1, 31),
                limit = o.optDouble("limit", 0.0),
                color = Color(o.optInt("color", Color(0xFF6366F1).toArgb()))
            )
        }
    }.getOrDefault(emptyList())

    fun saveCards(list: List<CreditCard>) {
        val arr = JSONArray()
        list.forEach { c ->
            arr.put(JSONObject().apply {
                put("id", c.id)
                put("name", c.name)
                put("wallet", c.wallet.name)
                put("closingDay", c.closingDay)
                put("dueDay", c.dueDay)
                put("limit", c.limit)
                put("color", c.color.toArgb())
            })
        }
        writeTracked("cards", "cards_json", arr)
    }

    // -------------------------------------------------------------------------
    // Divisão de gastos
    // -------------------------------------------------------------------------

    fun loadSplits(): List<SplitDebt> = parseSplits(prefs.getString("splits_json", "[]") ?: "[]")

    private fun parseSplits(raw: String): List<SplitDebt> = runCatching {
        val arr = JSONArray(raw)
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            SplitDebt(
                id = o.getString("id"),
                person = o.optString("person", "Pessoa"),
                description = o.optString("description", ""),
                amount = o.optDouble("amount", 0.0),
                theyOweMe = o.optBoolean("theyOweMe", true),
                settled = o.optBoolean("settled", false),
                createdAt = o.optLong("createdAt", System.currentTimeMillis())
            )
        }
    }.getOrDefault(emptyList())

    fun saveSplits(list: List<SplitDebt>) {
        val arr = JSONArray()
        list.forEach { d ->
            arr.put(JSONObject().apply {
                put("id", d.id)
                put("person", d.person)
                put("description", d.description)
                put("amount", d.amount)
                put("theyOweMe", d.theyOweMe)
                put("settled", d.settled)
                put("createdAt", d.createdAt)
            })
        }
        writeTracked("splits", "splits_json", arr)
    }

    // -------------------------------------------------------------------------
    // Assinaturas: valores já vistos (para avisar mudança de preço só uma vez)
    // -------------------------------------------------------------------------

    fun getDismissedPriceAlerts(): Set<String> =
        prefs.getStringSet("dismissed_price_alerts", emptySet()) ?: emptySet()

    fun dismissPriceAlert(key: String) {
        val cur = getDismissedPriceAlerts().toMutableSet()
        cur.add(key)
        prefs.edit().putStringSet("dismissed_price_alerts", cur).apply()
    }

    // -------------------------------------------------------------------------
    // Atualizações do app
    // -------------------------------------------------------------------------

    fun getLastUpdateCheck(): Long = prefs.getLong("last_update_check_ms", 0L)

    fun setLastUpdateCheck(ts: Long) {
        prefs.edit().putLong("last_update_check_ms", ts).apply()
    }
}
