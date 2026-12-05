package com.doumdoum.edt.ui

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.doumdoum.edt.R
import com.doumdoum.edt.data.ScheduleEvent
import com.doumdoum.edt.databinding.ItemDayHeaderBinding
import com.doumdoum.edt.databinding.ItemEventBinding
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

sealed class WeekRow {
    data class Header(val date: LocalDate, val examCount: Int) : WeekRow()
    data class Event(val event: ScheduleEvent) : WeekRow()
}

class WeekAdapter(
    private val onClick: (ScheduleEvent) -> Unit,
    private val onDelete: (ScheduleEvent) -> Unit
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    private val rows = mutableListOf<WeekRow>()
    private val dayFormat = DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.getDefault())
    private val timeFormat = DateTimeFormatter.ofPattern("HH:mm")

    fun submit(events: List<ScheduleEvent>) {
        rows.clear()
        val zone = ZoneId.systemDefault()
        events.groupBy { Instant.ofEpochMilli(it.startTime).atZone(zone).toLocalDate() }
            .forEach { (date, dayEvents) ->
                rows.add(WeekRow.Header(date, dayEvents.count { it.isExam }))
                dayEvents.forEach { rows.add(WeekRow.Event(it)) }
            }
        notifyDataSetChanged()
    }

    override fun getItemViewType(position: Int): Int =
        if (rows[position] is WeekRow.Header) TYPE_HEADER else TYPE_EVENT

    override fun getItemCount(): Int = rows.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return if (viewType == TYPE_HEADER) {
            HeaderHolder(ItemDayHeaderBinding.inflate(inflater, parent, false))
        } else {
            EventHolder(ItemEventBinding.inflate(inflater, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val row = rows[position]) {
            is WeekRow.Header -> (holder as HeaderHolder).bind(row)
            is WeekRow.Event -> (holder as EventHolder).bind(row.event)
        }
    }

    private inner class HeaderHolder(
        private val binding: ItemDayHeaderBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(header: WeekRow.Header) {
            binding.dayHeader.text = header.date.format(dayFormat)
                .replaceFirstChar { it.uppercase(Locale.getDefault()) }
            binding.examBadge.visibility = if (header.examCount > 0) View.VISIBLE else View.GONE
            if (header.examCount > 0) {
                binding.examBadge.text = binding.root.resources
                    .getQuantityString(R.plurals.exam_count, header.examCount, header.examCount)
            }
        }
    }

    private inner class EventHolder(
        private val binding: ItemEventBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(event: ScheduleEvent) {
            val context = binding.root.context
            val zone = ZoneId.systemDefault()
            val palette = EventColors.palette(context)

            binding.colorBar.backgroundTintList =
                ColorStateList.valueOf(palette[event.colorIndex % palette.size])
            binding.eventTitle.text = event.title

            val details = listOf(event.subject, event.room, event.teacher).filter { it.isNotBlank() }
            binding.eventDetails.text = details.joinToString(" • ")
            binding.eventDetails.visibility = if (details.isEmpty()) View.GONE else View.VISIBLE

            val start = Instant.ofEpochMilli(event.startTime).atZone(zone)
            val end = Instant.ofEpochMilli(event.endTime).atZone(zone)
            binding.eventTime.text = context.getString(
                R.string.time_range, start.format(timeFormat), end.format(timeFormat)
            )

            binding.examBadge.visibility = if (event.isExam) View.VISIBLE else View.GONE
            binding.root.setOnClickListener { onClick(event) }
            binding.buttonDelete.setOnClickListener { onDelete(event) }
        }
    }

    companion object {
        private const val TYPE_HEADER = 0
        private const val TYPE_EVENT = 1
    }
}
