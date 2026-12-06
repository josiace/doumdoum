package com.doumdoum.edt.ui

import com.doumdoum.edt.data.ScheduleEvent
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

object IcsBuilder {

    private val utcFormat =
        DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'").withZone(ZoneId.of("UTC"))

    fun build(events: List<ScheduleEvent>): String {
        val lines = mutableListOf(
            "BEGIN:VCALENDAR",
            "VERSION:2.0",
            "PRODID:-//DECEL//Emploi du temps//FR",
            "CALSCALE:GREGORIAN"
        )
        events.forEach { event ->
            lines += "BEGIN:VEVENT"
            lines += "UID:decel-event-${event.id}@doumdoum"
            lines += "DTSTAMP:${utcFormat.format(Instant.now())}"
            lines += "DTSTART:${utcFormat.format(Instant.ofEpochMilli(event.startTime))}"
            lines += "DTEND:${utcFormat.format(Instant.ofEpochMilli(event.endTime))}"
            lines += "SUMMARY:${escape(event.title)}"
            if (event.room.isNotBlank()) lines += "LOCATION:${escape(event.room)}"
            val description = listOf(event.subject, event.teacher)
                .filter { it.isNotBlank() }
                .joinToString(" • ")
            if (description.isNotBlank()) lines += "DESCRIPTION:${escape(description)}"
            if (event.isExam) lines += "CATEGORIES:EXAM"
            lines += "END:VEVENT"
        }
        lines += "END:VCALENDAR"
        return lines.joinToString("\r\n")
    }

    private fun escape(value: String): String = value
        .replace("\\", "\\\\")
        .replace(";", "\\;")
        .replace(",", "\\,")
        .replace("\n", "\\n")
}
