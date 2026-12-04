package com.bus.schedule

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.SystemClock
import android.widget.RemoteViews

class BusWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            updateWidget(context, appWidgetManager, appWidgetId)
        }
        scheduleNextMinuteUpdate(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_UPDATE_WIDGET) {
            updateAllWidgets(context)
            scheduleNextMinuteUpdate(context)
        }
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.cancel(getUpdatePendingIntent(context))
    }

    companion object {
        const val ACTION_UPDATE_WIDGET = "com.bus.schedule.ACTION_UPDATE_WIDGET"

        fun updateAllWidgets(context: Context) {
            val mgr = AppWidgetManager.getInstance(context)
            val ids = mgr.getAppWidgetIds(ComponentName(context, BusWidgetProvider::class.java))
            for (id in ids) {
                updateWidget(context, mgr, id)
            }
        }

        private fun getUpdatePendingIntent(context: Context): PendingIntent {
            val intent = Intent(context, BusWidgetProvider::class.java).apply {
                action = ACTION_UPDATE_WIDGET
            }
            return PendingIntent.getBroadcast(
                context,
                1001,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        fun scheduleNextMinuteUpdate(context: Context) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val now = System.currentTimeMillis()
            val nextMinute = ((now / 60_000L) + 1L) * 60_000L
            try {
                alarmManager.set(AlarmManager.RTC, nextMinute, getUpdatePendingIntent(context))
            } catch (_: Exception) {
            }
        }

        private fun bindColumn(
            views: RemoteViews,
            st: DirectionStatus,
            idChrono: Int,
            pastIds: IntArray,
            nextIds: IntArray
        ) {
            val badgeColor = when (st.statusType) {
                "break" -> Color.parseColor("#FCD34D")
                "last" -> Color.parseColor("#FDBA74")
                "ended" -> Color.parseColor("#CBD5E1")
                else -> Color.parseColor("#FFFFFF")
            }
            views.setTextColor(idChrono, badgeColor)

            if (st.statusType == "ended") {
                views.setChronometerCountDown(idChrono, false)
                views.setChronometer(idChrono, SystemClock.elapsedRealtime(), "завтра ${st.next6[0]}", false)
            } else {
                val targetBase = SystemClock.elapsedRealtime() + st.diffSec * 1000L
                val formatStr = when (st.statusType) {
                    "break" -> "Пер. %s"
                    "last" -> "Посл. %s"
                    else -> "через %s"
                }
                views.setChronometerCountDown(idChrono, true)
                views.setChronometer(idChrono, targetBase, formatStr, true)
            }

            for (i in pastIds.indices) {
                views.setTextViewText(pastIds[i], st.past3[i])
            }
            for (i in nextIds.indices) {
                views.setTextViewText(nextIds[i], st.next6[i])
            }
        }

        fun updateWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
            val views = RemoteViews(context.packageName, R.layout.widget_bus)

            bindColumn(
                views, BusData.getStatus(BusData.ZAKHAROVA_49),
                R.id.tv49ZBadge,
                intArrayOf(R.id.tv49ZPast1, R.id.tv49ZPast2, R.id.tv49ZPast3),
                intArrayOf(R.id.tv49ZNext1, R.id.tv49ZNext2, R.id.tv49ZNext3, R.id.tv49ZNext4, R.id.tv49ZNext5, R.id.tv49ZNext6)
            )
            bindColumn(
                views, BusData.getStatus(BusData.RADIOGORKA_49),
                R.id.tv49RBadge,
                intArrayOf(R.id.tv49RPast1, R.id.tv49RPast2, R.id.tv49RPast3),
                intArrayOf(R.id.tv49RNext1, R.id.tv49RNext2, R.id.tv49RNext3, R.id.tv49RNext4, R.id.tv49RNext5, R.id.tv49RNext6)
            )
            bindColumn(
                views, BusData.getStatus(BusData.ZAKHAROVA_55),
                R.id.tv55ZBadge,
                intArrayOf(R.id.tv55ZPast1, R.id.tv55ZPast2, R.id.tv55ZPast3),
                intArrayOf(R.id.tv55ZNext1, R.id.tv55ZNext2, R.id.tv55ZNext3, R.id.tv55ZNext4, R.id.tv55ZNext5, R.id.tv55ZNext6)
            )
            bindColumn(
                views, BusData.getStatus(BusData.RADIOGORKA_55),
                R.id.tv55RBadge,
                intArrayOf(R.id.tv55RPast1, R.id.tv55RPast2, R.id.tv55RPast3),
                intArrayOf(R.id.tv55RNext1, R.id.tv55RNext2, R.id.tv55RNext3, R.id.tv55RNext4, R.id.tv55RNext5, R.id.tv55RNext6)
            )

            val launchIntent = Intent(context, MainActivity::class.java)
            val pendingLaunch = PendingIntent.getActivity(
                context, 0, launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widgetRoot, pendingLaunch)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
