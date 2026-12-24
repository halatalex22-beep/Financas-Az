package com.financas.convx.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.financas.convx.MainActivity
import com.financas.convx.R
import com.financas.convx.data.FinanceStorage
import com.financas.convx.model.EntryType
import com.financas.convx.model.formatBRL
import java.util.Calendar

class FinancasWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { widgetId ->
            updateSingleWidget(context, appWidgetManager, widgetId)
        }
    }

    companion object {
        const val ACTION_NEW_ENTRY = "com.financas.convx.ACTION_NEW_ENTRY"
        const val ACTION_NEW_DAILY = "com.financas.convx.ACTION_NEW_DAILY"

        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, FinancasWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            ids.forEach { id -> updateSingleWidget(context, manager, id) }
        }

        private fun updateSingleWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val storage = FinanceStorage(context)
            val settings = storage.loadSettings()
            val cal = Calendar.getInstance()
            val key = "${cal.get(Calendar.YEAR)}-${cal.get(Calendar.MONTH)}"

            val monthEntries = storage.loadEntries().filter { it.monthKey == key }
            val monthDaily = storage.loadDaily().filter { it.monthKey == key }

            val income = monthEntries.filter { it.type == EntryType.INCOME && !it.isPending }.sumOf { it.amount }
            val expense = monthEntries.filter { it.type == EntryType.EXPENSE && !it.isPending }.sumOf { it.amount } +
                monthDaily.sumOf { it.amount }
            val balance = income - expense

            fun fmt(v: Double): String = if (settings.hideValues) "R$ ••••" else formatBRL(v)

            val views = RemoteViews(context.packageName, R.layout.widget_financas_az)
            views.setTextViewText(R.id.widget_balance, fmt(balance))
            views.setTextViewText(R.id.widget_income, "Entra: ${fmt(income)}")
            views.setTextViewText(R.id.widget_expense, "Sai: ${fmt(expense)}")

            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openPi = PendingIntent.getActivity(
                context,
                1001,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, openPi)

            val addIntent = Intent(context, MainActivity::class.java).apply {
                action = ACTION_NEW_ENTRY
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val addPi = PendingIntent.getActivity(
                context,
                1002,
                addIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_add_btn, addPi)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
