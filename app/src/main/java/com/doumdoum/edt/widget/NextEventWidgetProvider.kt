package com.doumdoum.edt.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.doumdoum.edt.MainActivity
import com.doumdoum.edt.R
import com.doumdoum.edt.data.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

class NextEventWidgetProvider : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != AppWidgetManager.ACTION_APPWIDGET_UPDATE &&
            intent.action != ACTION_REFRESH
        ) return
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, NextEventWidgetProvider::class.java))
        if (ids.isEmpty()) return
        val pending = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val next = AppDatabase.get(appContext).eventDao()
                    .upcoming(System.currentTimeMillis())
                    .firstOrNull()
                ids.forEach { id -> render(appContext, manager, id, next) }
            } finally {
                pending.finish()
            }
        }
    }

    private fun render(context: Context, manager: AppWidgetManager, id: Int, next: com.doumdoum.edt.data.ScheduleEvent?) {
        val views = RemoteViews(context.packageName, R.layout.widget_next_event)
        if (next == null) {
            views.setViewVisibility(R.id.widget_content, android.view.View.GONE)
            views.setViewVisibility(R.id.widget_empty, android.view.View.VISIBLE)
        } else {
            val zone = ZoneId.systemDefault()
            val dateFmt = DateTimeFormatter.ofPattern("EEE d MMM", Locale.getDefault())
            val timeFmt = DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault())
            val start = Instant.ofEpochMilli(next.startTime).atZone(zone)
            views.setViewVisibility(R.id.widget_content, android.view.View.VISIBLE)
            views.setViewVisibility(R.id.widget_empty, android.view.View.GONE)
            views.setTextViewText(R.id.widget_title, next.title)
            views.setTextViewText(
                R.id.widget_time,
                start.format(dateFmt).replaceFirstChar { it.uppercase(Locale.getDefault()) } +
                    " • " + start.format(timeFmt)
            )
        }
        views.setOnClickPendingIntent(
            R.id.widget_root,
            PendingIntent.getActivity(
                context,
                0,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        )
        manager.updateAppWidget(id, views)
    }

    companion object {
        const val ACTION_REFRESH = "com.decel.mobile.widget.REFRESH"

        fun refresh(context: Context) {
            context.sendBroadcast(
                Intent(context, NextEventWidgetProvider::class.java).setAction(ACTION_REFRESH)
            )
        }
    }
}
