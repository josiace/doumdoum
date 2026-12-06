package com.doumdoum.edt.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.doumdoum.edt.data.AppDatabase
import com.doumdoum.edt.network.Session
import com.doumdoum.edt.widget.NextEventWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId

class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.getBooleanExtra(AlarmScheduler.EXTRA_DND_RESTORE, false)) {
            Dnd.restore(context)
            return
        }
        if (intent.getBooleanExtra(AlarmScheduler.EXTRA_DAILY_SUMMARY, false)) {
            handleDailySummary(context)
            return
        }
        val eventId = intent.getLongExtra(AlarmScheduler.EXTRA_EVENT_ID, -1L)
        if (eventId == -1L) return
        val title = intent.getStringExtra(AlarmScheduler.EXTRA_TITLE) ?: return
        val text = intent.getStringExtra(AlarmScheduler.EXTRA_TEXT) ?: ""
        val isExam = intent.getBooleanExtra(AlarmScheduler.EXTRA_IS_EXAM, false)
        val offset = intent.getIntExtra(AlarmScheduler.EXTRA_OFFSET, 0)
        val sound = intent.getStringExtra(AlarmScheduler.EXTRA_SOUND)
        if (isExam && offset == 0 &&
            Session.flag(context, Session.FLAG_DND_EXAMS, true)
        ) {
            Dnd.activate(context)
        }
        NotificationHelper.show(context, eventId, offset, title, text, isExam, sound)
        NextEventWidgetProvider.refresh(context)
    }

    private fun handleDailySummary(context: Context) {
        val pending = goAsync()
        val appContext = context.applicationContext
        AlarmScheduler.scheduleDailySummary(appContext)
        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (!Session.flag(appContext, Session.FLAG_DAILY_SUMMARY, true)) return@launch
                val zone = ZoneId.systemDefault()
                val day = LocalDate.now().plusDays(1)
                val from = day.atStartOfDay(zone).toInstant().toEpochMilli()
                val to = day.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() - 1
                val events = AppDatabase.get(appContext).eventDao()
                    .upcoming(from)
                    .filter { it.startTime in from..to }
                NotificationHelper.showSummary(appContext, events)
            } finally {
                pending.finish()
            }
        }
    }
}
