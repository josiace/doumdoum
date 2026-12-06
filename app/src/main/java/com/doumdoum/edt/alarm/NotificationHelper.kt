package com.doumdoum.edt.alarm

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.net.Uri
import androidx.core.app.NotificationCompat
import com.doumdoum.edt.MainActivity
import com.doumdoum.edt.R
import com.doumdoum.edt.data.ScheduleEvent

object NotificationHelper {

    const val CHANNEL_EVENTS = "event_alarms"
    const val CHANNEL_EXAMS = "exam_alarms"
    const val CHANNEL_SUMMARY = "daily_summary"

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
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_SUMMARY,
                context.getString(R.string.channel_summary),
                NotificationManager.IMPORTANCE_DEFAULT
            )
        )
    }

    fun show(context: Context, eventId: Long, offsetMinutes: Int, title: String, text: String, isExam: Boolean, soundUri: String?) {
        createChannels(context)
        val channelId = if (soundUri != null) {
            "alarm_sound_${soundUri.hashCode()}"
        } else if (isExam) {
            CHANNEL_EXAMS
        } else {
            CHANNEL_EVENTS
        }
        if (soundUri != null) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                channelId,
                context.getString(if (isExam) R.string.channel_exams else R.string.channel_events),
                NotificationManager.IMPORTANCE_HIGH
            )
            channel.setSound(
                Uri.parse(soundUri),
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            manager.createNotificationChannel(channel)
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            (eventId * 1000).toInt(),
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, channelId)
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

    fun showSummary(context: Context, events: List<ScheduleEvent>) {
        createChannels(context)
        val exams = events.count { it.isExam }
        val text = when {
            events.isEmpty() -> context.getString(R.string.summary_empty)
            exams > 0 -> context.getString(R.string.summary_line_exams, events.size, exams)
            else -> context.getString(R.string.summary_line, events.size)
        }
        val notification = NotificationCompat.Builder(context, CHANNEL_SUMMARY)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(R.string.summary_title))
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setAutoCancel(true)
            .setContentIntent(
                PendingIntent.getActivity(
                    context,
                    SUMMARY_NOTIF_ID,
                    Intent(context, MainActivity::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .build()
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(SUMMARY_NOTIF_ID, notification)
    }

    private const val SUMMARY_NOTIF_ID = 42_001
}
