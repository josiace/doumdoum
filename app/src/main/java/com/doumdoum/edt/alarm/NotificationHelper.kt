package com.doumdoum.edt.alarm

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.doumdoum.edt.MainActivity
import com.doumdoum.edt.R

object NotificationHelper {

    const val CHANNEL_EVENTS = "event_alarms"
    const val CHANNEL_EXAMS = "exam_alarms"

    fun createChannels(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_EVENTS,
                context.getString(R.string.channel_events),
                NotificationManager.IMPORTANCE_DEFAULT
            )
        )
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_EXAMS,
                context.getString(R.string.channel_exams),
                NotificationManager.IMPORTANCE_HIGH
            )
        )
    }

    fun show(context: Context, eventId: Long, offsetMinutes: Int, title: String, text: String, isExam: Boolean) {
        createChannels(context)
        val contentIntent = PendingIntent.getActivity(
            context,
            (eventId * 1000).toInt(),
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, if (isExam) CHANNEL_EXAMS else CHANNEL_EVENTS)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(if (isExam) NotificationCompat.CATEGORY_ALARM else NotificationCompat.CATEGORY_REMINDER)
            .build()
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify((eventId * 1000 + offsetMinutes).toInt(), notification)
    }
}
