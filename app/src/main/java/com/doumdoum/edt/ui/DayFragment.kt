package com.doumdoum.edt.ui

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.doumdoum.edt.R
import com.doumdoum.edt.alarm.AlarmScheduler
import com.doumdoum.edt.data.AppDatabase
import com.doumdoum.edt.data.ScheduleEvent
import com.doumdoum.edt.databinding.FragmentDayBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class DayFragment : Fragment() {

    private var _binding: FragmentDayBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDayBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val adapter = WeekAdapter(
            onClick = { event -> openEditor(event.id) },
            onDelete = { event -> confirmDelete(event) }
        )
        binding.recycler.layoutManager = LinearLayoutManager(requireContext())
        binding.recycler.adapter = adapter

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                AppDatabase.get(requireContext()).eventDao().observeAll().collect { events ->
                    val zone = ZoneId.systemDefault()
                    val today = LocalDate.now()
                    val dayEvents = events.filter {
                        Instant.ofEpochMilli(it.startTime).atZone(zone).toLocalDate() == today
                    }
                    adapter.submit(dayEvents)
                    binding.emptyView.visibility =
                        if (dayEvents.isEmpty()) View.VISIBLE else View.GONE
                }
            }
        }
    }

    private fun openEditor(eventId: Long) {
        startActivity(
            Intent(requireContext(), EventEditActivity::class.java)
                .putExtra(EventEditActivity.EXTRA_EVENT_ID, eventId)
        )
    }

    private fun confirmDelete(event: ScheduleEvent) {
        val context: Context = requireContext()
        MaterialAlertDialogBuilder(context)
            .setTitle(R.string.delete_event)
            .setMessage(context.getString(R.string.delete_confirm, event.title))
            .setPositiveButton(R.string.delete) { _, _ ->
                lifecycleScope.launch(Dispatchers.IO) {
                    AlarmScheduler.cancel(context, event)
                    AppDatabase.get(context).eventDao().delete(event)
                }
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
