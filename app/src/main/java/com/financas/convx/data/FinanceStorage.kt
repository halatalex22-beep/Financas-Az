package com.financas.convx.data

import android.content.Context
import androidx.compose.ui.graphics.Color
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
    val isLoggedIn: Boolean = false
)

class FinanceStorage(context: Context) {
    private val prefs = context.getSharedPreferences("financas_az_prefs", Context.MODE_PRIVATE)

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
            isLoggedIn = prefs.getBoolean("is_logged_in", false)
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
            .apply()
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
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                BudgetEntry(
                    id = o.getString("id"),
                    title = o.getString("title"),
                    category = Category.entries.firstOrNull { it.name == o.optString("category") } ?: Category.OUTROS,
                    type = EntryType.entries.firstOrNull { it.name == o.optString("type") } ?: EntryType.EXPENSE,
                    amount = o.optDouble("amount", 0.0),
                    isFixed = o.optBoolean("isFixed", false),
                    isPending = o.optBoolean("isPending", false),
                    monthKey = o.optString("monthKey", "")
                )
            }
        }.getOrDefault(emptyList())
    }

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
            })
        }
        prefs.edit().putString("entries_json", arr.toString()).apply()
    }

    fun loadDaily(): List<DailyExpense> {
        val raw = prefs.getString("daily_json", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                DailyExpense(
                    id = o.getString("id"),
                    title = o.getString("title"),
                    day = o.optInt("day", 1),
                    amount = o.optDouble("amount", 0.0),
                    category = Category.entries.firstOrNull { it.name == o.optString("category") } ?: Category.OUTROS,
                    monthKey = o.optString("monthKey", "")
                )
            }
        }.getOrDefault(emptyList())
    }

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
            })
        }
        prefs.edit().putString("daily_json", arr.toString()).apply()
    }

    fun loadInstallments(): List<InstallmentItem> {
        val raw = prefs.getString("installments_json", null) ?: return emptyList()
        return runCatching {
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
    }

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
        prefs.edit().putString("installments_json", arr.toString()).apply()
    }

    fun loadInvestments(): List<InvestmentItem> {
        val raw = prefs.getString("investments_json", null) ?: return emptyList()
        return runCatching {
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
    }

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
        prefs.edit().putString("investments_json", arr.toString()).apply()
    }
}
