package com.doumdoum.edt.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val eventId = intent.getLongExtra(AlarmScheduler.EXTRA_EVENT_ID, -1L)
        if (eventId == -1L) return
        val title = intent.getStringExtra(AlarmScheduler.EXTRA_TITLE) ?: return
        val text = intent.getStringExtra(AlarmScheduler.EXTRA_TEXT) ?: ""
        val isExam = intent.getBooleanExtra(AlarmScheduler.EXTRA_IS_EXAM, false)
        val offset = intent.getIntExtra(AlarmScheduler.EXTRA_OFFSET, 0)
        val sound = intent.getStringExtra(AlarmScheduler.EXTRA_SOUND)
        NotificationHelper.show(context, eventId, offset, title, text, isExam, sound)
    }
}
