package com.financas.convx.notifications

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.financas.convx.data.FinanceStorage
import com.financas.convx.model.*
import java.text.Normalizer
import java.util.Calendar
import java.util.UUID

object BankNotificationParser {
    private data class BankAppInfo(val name: String, val wallet: WalletAccount)

    private val BANK_PACKAGES = mapOf(
        "com.nu.production" to BankAppInfo("Nubank", WalletAccount.NUBANK),
        "br.com.intermedium" to BankAppInfo("Inter", WalletAccount.INTER),
        "com.itau" to BankAppInfo("Itaú", WalletAccount.ITAU),
        "com.itau.pers" to BankAppInfo("Itaú", WalletAccount.ITAU),
        "com.itau.empresas" to BankAppInfo("Itaú", WalletAccount.ITAU),
        "com.mercadopago.wallet" to BankAppInfo("Mercado Pago", WalletAccount.MERCADO_PAGO),
        "com.picpay" to BankAppInfo("PicPay", WalletAccount.PICPAY),
        "com.c6bank.app" to BankAppInfo("C6 Bank", WalletAccount.CARTAO),
        "com.santander.app" to BankAppInfo("Santander", WalletAccount.CARTAO),
        "com.bradesco" to BankAppInfo("Bradesco", WalletAccount.CARTAO),
        "br.com.bb.android" to BankAppInfo("Banco do Brasil", WalletAccount.CARTAO),
        "br.gov.caixa.tem" to BankAppInfo("Caixa Tem", WalletAccount.PIX),
        "br.com.caixa" to BankAppInfo("Caixa", WalletAccount.PIX),
        "com.btg.pactual.digital.mobile" to BankAppInfo("BTG Pactual", WalletAccount.CARTAO),
        "com.xp.carteira" to BankAppInfo("XP", WalletAccount.CARTAO)
    )

    val SUPPORTED_BANKS = listOf(
        "Nubank", "Inter", "Itaú", "Mercado Pago", "PicPay",
        "C6 Bank", "Santander", "Bradesco", "Banco do Brasil", "Caixa", "BTG", "XP"
    )

    private val AMOUNT_REGEX = Regex("""R\$\s*([0-9]{1,3}(?:\.[0-9]{3})*,[0-9]{2}|[0-9]+,[0-9]{2}|[0-9]+\.[0-9]{2})""")

    private val MERCHANT_REGEXES = listOf(
        Regex("""(?:em|no|na)\s+([A-Za-zÀ-ÿ0-9\s\.\-\*&/]{2,42}?)(?:\s+(?:no valor|com|via|pelo|pela|às|as|\.|!|$))""", RegexOption.IGNORE_CASE),
        Regex("""(?:para|de)\s+([A-Za-zÀ-ÿ0-9\s\.\-\*&/]{2,42}?)(?:\s+(?:no valor|via|com|pelo|pela|às|as|\.|!|$))""", RegexOption.IGNORE_CASE)
    )

    fun isSupportedPackage(pkg: String): Boolean = pkg in BANK_PACKAGES

    fun isNotificationListenerEnabled(context: Context): Boolean {
        val enabled = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners") ?: return false
        val flat = ComponentName(context, BankNotificationListener::class.java).flattenToString()
        return enabled.contains(flat) || enabled.contains(context.packageName)
    }

    fun openNotificationListenerSettings(context: Context) {
        val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    private fun String.norm(): String {
        val nfd = Normalizer.normalize(this.lowercase().trim(), Normalizer.Form.NFD)
        return nfd.replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
    }

    fun inferCategory(title: String, type: EntryType): Category {
        if (type == EntryType.INCOME) return Category.RENDA
        val t = title.norm()
        return when {
            "spotify" in t || "youtube" in t || "netflix" in t || "disney" in t || "prime" in t ||
                "amazon" in t || "apple" in t || "hbo" in t || "twitch" in t || "antigravity" in t ||
                "claude" in t || "openai" in t || "chatgpt" in t || "gemini" in t || "cursor" in t ||
                "copilot" in t || "opencode" in t || "perplexity" in t -> Category.ASSINATURAS
            "faculdade" in t || "mensalidade" in t || "universidade" in t || "curso" in t ||
                "escola" in t || "alura" in t || "udemy" in t || "fiap" in t || "puc" in t ||
                "unip" in t || "estacio" in t -> Category.FACULDADE
            "uber" in t || "99" in t || "posto" in t || "gasolina" in t || "shell" in t ||
                "ipiranga" in t || "combustivel" in t || "estacionamento" in t || "pedagio" in t -> Category.TRANSPORTE
            "ifood" in t || "rappi" in t || "mercado" in t || "supermercado" in t || "padaria" in t ||
                "restaurante" in t || "lanchonete" in t || "burger" in t || "pizza" in t ||
                "cafe" in t || "mc donalds" in t || "mcdonalds" in t -> Category.ALIMENTACAO
            "farmacia" in t || "drogaria" in t || "academia" in t || "smartfit" in t ||
                "clinica" in t || "hospital" in t || "medico" in t -> Category.SAUDE
            "aluguel" in t || "condominio" in t || "energia" in t || "luz" in t ||
                "enel" in t || "agua" in t || "sabesp" in t || "internet" in t ||
                "vivo" in t || "claro" in t || "tim" in t -> Category.MORADIA
            "steam" in t || "playstation" in t || "xbox" in t || "cinema" in t || "ingresso" in t -> Category.LAZER
            else -> Category.OUTROS
        }
    }

    fun parseNotification(
        packageName: String,
        title: String,
        body: String
    ): CapturedTransaction? {
        val bank = BANK_PACKAGES[packageName] ?: return null
        val fullText = "$title $body".trim()
        val match = AMOUNT_REGEX.find(fullText) ?: return null
        val amount = parseAmount(match.groupValues[1])
        if (amount <= 0.0) return null

        val lower = fullText.norm()
        // Ignora alertas informativos que não são transações efetivas
        if ("fatura fechada" in lower || "limite disponivel" in lower || "oferta" in lower || "promocao" in lower) {
            return null
        }

        val isIncome = "recebeu" in lower || "recebida" in lower || "recebido" in lower ||
            "deposito" in lower || "estorno" in lower || "cashback" in lower || "credito em conta" in lower
        val type = if (isIncome) EntryType.INCOME else EntryType.EXPENSE

        val merchant = MERCHANT_REGEXES.firstNotNullOfOrNull { regex ->
            regex.find(body)?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.length >= 2 }
                ?: regex.find(fullText)?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.length >= 2 }
        }

        val cleanTitle = merchant
            ?.replace(Regex("""\s+"""), " ")
            ?.trimEnd('.', ',', '-', ' ')
            ?.take(38)
            ?: when {
                "pix" in lower && isIncome -> "Pix recebido (${bank.name})"
                "pix" in lower -> "Pix enviado (${bank.name})"
                isIncome -> "Entrada (${bank.name})"
                else -> "Compra (${bank.name})"
            }

        val category = inferCategory(cleanTitle, type)

        return CapturedTransaction(
            id = UUID.randomUUID().toString(),
            title = cleanTitle,
            amount = amount,
            type = type,
            category = category,
            wallet = bank.wallet,
            sourceBank = bank.name,
            rawText = fullText.take(180)
        )
    }

    fun createSampleCapture(): CapturedTransaction {
        val samples = listOf(
            Triple("com.nu.production", "Compra aprovada", "Compra de R$ 25,50 aprovada em Antigravity no cartão."),
            Triple("br.com.intermedium", "Pix enviado", "Você enviou um Pix de R$ 42,90 para iFood."),
            Triple("com.itau", "Compra no débito", "Compra aprovada de R$ 85,00 em Posto Shell."),
            Triple("com.nu.production", "Transferência recebida", "Você recebeu uma transferência Pix de R$ 350,00 de Cliente Freela.")
        )
        val (pkg, t, b) = samples.random()
        return parseNotification(pkg, t, b) ?: CapturedTransaction(
            id = UUID.randomUUID().toString(),
            title = "Spotify",
            amount = 21.90,
            type = EntryType.EXPENSE,
            category = Category.ASSINATURAS,
            wallet = WalletAccount.NUBANK,
            sourceBank = "Nubank",
            rawText = "Compra de R$ 21,90 aprovada em Spotify"
        )
    }
}

class BankNotificationListener : NotificationListenerService() {
    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val notification = sbn?.notification ?: return
        val pkg = sbn.packageName ?: return
        if (!BankNotificationParser.isSupportedPackage(pkg)) return

        val extras = notification.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
            ?: extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        if (text.isBlank()) return

        val capture = BankNotificationParser.parseNotification(pkg, title, text) ?: return
        val storage = FinanceStorage(applicationContext)
        val settings = storage.loadSettings()

        // Blindagem contra notificações duplicadas do mesmo banco/compra em até 5 minutos
        if (storage.isDuplicateRecentCapture(capture)) return

        if (settings.autoSaveBankCaptures) {
            val cal = Calendar.getInstance()
            val monthKey = "${cal.get(Calendar.YEAR)}-${cal.get(Calendar.MONTH)}"
            val existing = storage.loadEntries().toMutableList()
            existing.add(
                BudgetEntry(
                    id = UUID.randomUUID().toString(),
                    title = capture.title,
                    category = capture.category,
                    type = capture.type,
                    amount = capture.amount,
                    isFixed = false,
                    isPending = false,
                    monthKey = monthKey,
                    wallet = capture.wallet
                )
            )
            storage.saveEntries(existing)
            storage.recordRecentCapture(capture)
        } else {
            storage.addPendingCapture(capture)
        }
    }
}
