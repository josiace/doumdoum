package com.doumdoum.edt.alarm

import android.app.NotificationManager
import android.content.Context

object Dnd {

    private fun manager(context: Context): NotificationManager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    fun granted(context: Context): Boolean = manager(context).isNotificationPolicyAccessGranted

    fun activate(context: Context) {
        val nm = manager(context)
        if (nm.isNotificationPolicyAccessGranted) {
            nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_NONE)
        }
    }

    fun restore(context: Context) {
        val nm = manager(context)
        if (nm.isNotificationPolicyAccessGranted) {
            nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALL)
        }
    }
}
