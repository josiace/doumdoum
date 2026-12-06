package com.doumdoum.edt.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.doumdoum.edt.R
import com.doumdoum.edt.data.ScheduleEvent
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

object AlarmScheduler {

    const val EXTRA_EVENT_ID = "extra_event_id"
    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_TEXT = "extra_text"
    const val EXTRA_IS_EXAM = "extra_is_exam"
    const val EXTRA_OFFSET = "extra_offset"
    const val EXTRA_SOUND = "extra_sound"
    const val EXTRA_DND_RESTORE = "extra_dnd_restore"
    const val EXTRA_DAILY_SUMMARY = "extra_daily_summary"

    const val DND_RESTORE_OFFSET = 900

    private val EXAM_REMINDER_MINUTES = listOf(15, 60, 24 * 60)
    private val ALL_OFFSETS = EXAM_REMINDER_MINUTES + listOf(0, DND_RESTORE_OFFSET)

    private const val SUMMARY_REQUEST_CODE = 999_001

    private val timeFormat = DateTimeFormatter.ofPattern("HH:mm")

    fun requestCode(eventId: Long, offsetMinutes: Int): Int =
        (eventId * 1000 + offsetMinutes).toInt()

    private fun offsetsFor(event: ScheduleEvent): List<Int> =
        if (event.isExam) EXAM_REMINDER_MINUTES + listOf(0, DND_RESTORE_OFFSET) else listOf(0)

    fun schedule(context: Context, event: ScheduleEvent) {
        val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        offsetsFor(event).forEach { offset ->
            val triggerAt = if (offset == DND_RESTORE_OFFSET) {
                event.endTime + 60_000L
            } else {
                event.startTime - offset * 60_000L
            }
            if (triggerAt <= System.currentTimeMillis()) return@forEach
            val pending = pendingIntent(context, event, offset)
            val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || manager.canScheduleExactAlarms()
            if (canExact) {
                manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
            } else {
                manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
            }
        }
    }

    fun cancel(context: Context, event: ScheduleEvent) {
        val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        ALL_OFFSETS.forEach { offset ->
            manager.cancel(pendingIntent(context, event, offset))
        }
    }

    fun scheduleDailySummary(context: Context) {
        val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        var next = LocalDate.now().atTime(20, 0)
        if (!next.isAfter(LocalDateTime.now())) next = next.plusDays(1)
        val triggerAt = next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || manager.canScheduleExactAlarms()
        if (canExact) {
            manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, summaryPendingIntent(context))
        } else {
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, summaryPendingIntent(context))
        }
    }

    fun cancelDailySummary(context: Context) {
        val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        manager.cancel(summaryPendingIntent(context))
    }

    private fun summaryPendingIntent(context: Context): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            SUMMARY_REQUEST_CODE,
            Intent(context, AlarmReceiver::class.java).putExtra(EXTRA_DAILY_SUMMARY, true),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    private fun pendingIntent(context: Context, event: ScheduleEvent, offsetMinutes: Int): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra(EXTRA_EVENT_ID, event.id)
            putExtra(EXTRA_TITLE, titleFor(context, event, offsetMinutes))
            putExtra(EXTRA_TEXT, textFor(context, event, offsetMinutes))
            putExtra(EXTRA_IS_EXAM, event.isExam)
            putExtra(EXTRA_OFFSET, offsetMinutes)
            putExtra(EXTRA_SOUND, event.soundUri)
            putExtra(EXTRA_DND_RESTORE, offsetMinutes == DND_RESTORE_OFFSET)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode(event.id, offsetMinutes),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun titleFor(context: Context, event: ScheduleEvent, offsetMinutes: Int): String {
        val base = if (event.isExam) {
            context.getString(R.string.notif_exam_prefix, event.title)
        } else {
            event.title
        }
        return if (offsetMinutes == 0) base else context.getString(R.string.notif_reminder_prefix, base)
    }

    private fun textFor(context: Context, event: ScheduleEvent, offsetMinutes: Int): String {
        val start = Instant.ofEpochMilli(event.startTime).atZone(ZoneId.systemDefault())
        val place = if (event.room.isNotBlank()) " • " + event.room else ""
        return if (offsetMinutes == 0) {
            context.getString(R.string.notif_starts_at, start.format(timeFormat)) + place
        } else {
            context.getString(R.string.notif_exam_in, reminderLabel(context, offsetMinutes), start.format(timeFormat)) + place
        }
    }

    private fun reminderLabel(context: Context, minutes: Int): String = when (minutes) {
        24 * 60 -> context.getString(R.string.remind_tomorrow)
        60 -> context.getString(R.string.remind_1h)
        15 -> context.getString(R.string.remind_15min)
        else -> context.getString(R.string.remind_generic, minutes)
    }
}
