package com.financas.convx.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.financas.convx.MainActivity
import com.financas.convx.R
import com.financas.convx.data.FinanceStorage
import com.financas.convx.model.EntryType
import com.financas.convx.model.formatBRL
import java.util.Calendar

object DueReminderManager {
    private const val CHANNEL_ID = "financas_az_due_reminders"
    private const val NOTIFICATION_ID = 4201
    private const val REQUEST_CODE = 4202

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Lembretes de vencimento",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Avisa sobre contas fixas, faculdade e lançamentos próximos do vencimento"
            }
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            nm?.createNotificationChannel(channel)
        }
    }

    fun scheduleDailyCheck(context: Context) {
        ensureChannel(context)
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, DueReminderReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 9)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        alarm.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            cal.timeInMillis,
            AlarmManager.INTERVAL_DAY,
            pi
        )
    }

    fun cancelDailyCheck(context: Context) {
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, DueReminderReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarm.cancel(pi)
    }

    /**
     * Verifica vencimentos de hoje e dos próximos 2 dias e dispara uma notificação limpa.
     * Retorna a quantidade de contas próximas encontradas.
     */
    fun checkAndNotify(context: Context, notifyEvenIfEmpty: Boolean = false): Int {
        ensureChannel(context)
        val storage = FinanceStorage(context)
        val cal = Calendar.getInstance()
        val today = cal.get(Calendar.DAY_OF_MONTH)
        val currentKey = "${cal.get(Calendar.YEAR)}-${cal.get(Calendar.MONTH)}"

        val upcoming = storage.loadEntries().filter { e ->
            e.monthKey == currentKey &&
                e.type == EntryType.EXPENSE &&
                e.dueDay != null &&
                (e.dueDay - today) in 0..2
        }.sortedBy { it.dueDay }

        if (upcoming.isEmpty() && !notifyEvenIfEmpty) return 0

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return upcoming.size
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPi = PendingIntent.getActivity(
            context,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = when {
            upcoming.isEmpty() -> "Finanças Az · Tudo em dia"
            upcoming.size == 1 -> {
                val item = upcoming.first()
                if (item.dueDay == today) "Vence hoje: ${item.title}"
                else "Vence dia ${item.dueDay}: ${item.title}"
            }
            else -> "${upcoming.size} contas próximas do vencimento"
        }

        val body = if (upcoming.isEmpty()) {
            "Nenhuma conta com vencimento para os próximos 2 dias."
        } else {
            upcoming.joinToString(" · ") { "${it.title} (${formatBRL(it.amount)})" }
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(contentPi)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        }
        return upcoming.size
    }
}

class DueReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val storage = FinanceStorage(context)
        if (storage.loadSettings().dueRemindersEnabled) {
            DueReminderManager.checkAndNotify(context, notifyEvenIfEmpty = false)
        }
    }
}
