package com.doumdoum.edt.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.doumdoum.edt.data.AppDatabase
import com.doumdoum.edt.widget.NextEventWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED -> Unit
            else -> return
        }
        val pending = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val dao = AppDatabase.get(appContext).eventDao()
                dao.upcoming(System.currentTimeMillis()).forEach { AlarmScheduler.schedule(appContext, it) }
                AlarmScheduler.scheduleDailySummary(appContext)
                NextEventWidgetProvider.refresh(appContext)
            } finally {
                pending.finish()
            }
        }
    }
}
