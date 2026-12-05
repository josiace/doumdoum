package com.doumdoum.edt.ui

import android.content.Intent
import android.content.res.ColorStateList
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.doumdoum.edt.R
import com.doumdoum.edt.data.AppDatabase
import com.doumdoum.edt.data.ScheduleEvent
import com.doumdoum.edt.databinding.FragmentMonthBinding
import com.doumdoum.edt.databinding.ItemDayCellBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

class MonthFragment : Fragment() {

    private var _binding: FragmentMonthBinding? = null
    private val binding get() = _binding!!

    private var currentMonth: YearMonth = YearMonth.now()
    private var eventsByDate: Map<LocalDate, List<ScheduleEvent>> = emptyMap()

    private val monthFormat = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())
    private val dayFormat = DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.getDefault())
    private val timeFormat = DateTimeFormatter.ofPattern("HH:mm")

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentMonthBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.buttonPrevious.setOnClickListener {
            currentMonth = currentMonth.minusMonths(1)
            renderMonth()
        }
        binding.buttonNext.setOnClickListener {
            currentMonth = currentMonth.plusMonths(1)
            renderMonth()
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                AppDatabase.get(requireContext()).eventDao().observeAll().collect { events ->
                    val zone = ZoneId.systemDefault()
                    eventsByDate = events.groupBy {
                        Instant.ofEpochMilli(it.startTime).atZone(zone).toLocalDate()
                    }
                    renderMonth()
                }
            }
        }
    }

    private fun renderMonth() {
        binding.monthTitle.text = currentMonth.format(monthFormat)
            .replaceFirstChar { it.uppercase(Locale.getDefault()) }
        binding.calendarGrid.removeAllViews()

        listOf("L", "M", "M", "J", "V", "S", "D").forEach { label ->
            val header = TextView(requireContext()).apply {
                text = label
                gravity = android.view.Gravity.CENTER
                setTextColor(ContextCompat.getColor(requireContext(), R.color.primary))
            }
            binding.calendarGrid.addView(header, cellParams())
        }

        val firstDay = currentMonth.atDay(1)
        val start = firstDay.minusDays(((firstDay.dayOfWeek.value + 6) % 7).toLong())
        for (i in 0 until 42) {
            addCell(start.plusDays(i.toLong()))
        }
    }

    private fun addCell(day: LocalDate) {
        val cellBinding = ItemDayCellBinding.inflate(layoutInflater, binding.calendarGrid, false)
        binding.calendarGrid.addView(cellBinding.root, cellParams())

        cellBinding.dayText.text = day.dayOfMonth.toString()
        if (day.month != currentMonth.month) {
            cellBinding.root.alpha = 0.35f
        }
        if (day == LocalDate.now()) {
            cellBinding.dayText.background =
                ContextCompat.getDrawable(requireContext(), R.drawable.bg_today_circle)
        }

        val events = eventsByDate[day].orEmpty()
        val palette = EventColors.palette(requireContext())
        val dotSize = (8 * resources.displayMetrics.density).toInt()
        events.take(4).forEach { event ->
            val dot = View(requireContext())
            dot.layoutParams = LinearLayout.LayoutParams(dotSize, dotSize).apply {
                marginEnd = dotSize / 3
            }
            dot.background = ContextCompat.getDrawable(requireContext(), R.drawable.dot_circle)
            val color = if (event.isExam) {
                ContextCompat.getColor(requireContext(), R.color.exam_red)
            } else {
                palette[event.colorIndex % palette.size]
            }
            dot.backgroundTintList = ColorStateList.valueOf(color)
            cellBinding.dotsContainer.addView(dot)
        }

        if (events.isNotEmpty()) {
            cellBinding.root.setOnClickListener { showDayDialog(day, events) }
        }
    }

    private fun cellParams(): GridLayout.LayoutParams {
        val params = GridLayout.LayoutParams(
            GridLayout.spec(GridLayout.UNDEFINED, 1f),
            GridLayout.spec(GridLayout.UNDEFINED, 1f)
        )
        params.width = 0
        return params
    }

    private fun showDayDialog(day: LocalDate, events: List<ScheduleEvent>) {
        val zone = ZoneId.systemDefault()
        val labels = events.map { event ->
            val time = Instant.ofEpochMilli(event.startTime).atZone(zone).format(timeFormat)
            val exam = if (event.isExam) " 📝" else ""
            "$time — ${event.title}$exam"
        }
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(day.format(dayFormat).replaceFirstChar { it.uppercase(Locale.getDefault()) })
            .setItems(labels.toTypedArray()) { _, which ->
                startActivity(
                    Intent(requireContext(), EventEditActivity::class.java)
                        .putExtra(EventEditActivity.EXTRA_EVENT_ID, events[which].id)
                )
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
