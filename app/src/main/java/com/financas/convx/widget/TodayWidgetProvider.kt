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
import com.financas.convx.model.formatBRL
import java.util.Calendar

/**
 * Widget "Gastos de Hoje" com botão rápido "+" para registrar um gasto diário em 1 toque.
 */
class TodayWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { widgetId ->
            updateSingleWidget(context, appWidgetManager, widgetId)
        }
    }

    companion object {
        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, TodayWidgetProvider::class.java)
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
            val today = cal.get(Calendar.DAY_OF_MONTH)

            val todayItems = storage.loadDaily().filter { it.monthKey == key && it.day == today }
            val todayTotal = todayItems.sumOf { it.amount }
            val countLabel = when (todayItems.size) {
                0 -> "Nenhum gasto hoje"
                1 -> "1 lançamento hoje"
                else -> "${todayItems.size} lançamentos hoje"
            }

            val amountText = if (settings.hideValues) "R$ ••••" else formatBRL(todayTotal)

            val views = RemoteViews(context.packageName, R.layout.widget_today)
            views.setTextViewText(R.id.today_widget_amount, amountText)
            views.setTextViewText(R.id.today_widget_count, countLabel)

            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openPi = PendingIntent.getActivity(
                context,
                2001,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.today_widget_root, openPi)

            val addDailyIntent = Intent(context, MainActivity::class.java).apply {
                action = FinancasWidgetProvider.ACTION_NEW_DAILY
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val addDailyPi = PendingIntent.getActivity(
                context,
                2002,
                addDailyIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.today_widget_add_btn, addDailyPi)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
