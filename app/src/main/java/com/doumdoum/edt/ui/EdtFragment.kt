package com.doumdoum.edt.ui

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.doumdoum.edt.R
import com.doumdoum.edt.data.AppDatabase
import com.doumdoum.edt.databinding.FragmentEdtBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class EdtFragment : Fragment() {

    private var _binding: FragmentEdtBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentEdtBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.toggleDay.setOnClickListener { show(MODE_DAY) }
        binding.toggleWeek.setOnClickListener { show(MODE_WEEK) }
        binding.toggleMonth.setOnClickListener { show(MODE_MONTH) }
        binding.buttonStats.setOnClickListener {
            startActivity(Intent(requireContext(), StatsActivity::class.java))
        }
        binding.buttonExport.setOnClickListener { exportIcs() }
        if (savedInstanceState == null) {
            show(MODE_WEEK)
        }
    }

    private fun show(mode: String) {
        binding.toggleDay.alpha = if (mode == MODE_DAY) 1f else 0.45f
        binding.toggleWeek.alpha = if (mode == MODE_WEEK) 1f else 0.45f
        binding.toggleMonth.alpha = if (mode == MODE_MONTH) 1f else 0.45f
        val fragment: Fragment = when (mode) {
            MODE_DAY -> DayFragment()
            MODE_MONTH -> MonthFragment()
            else -> WeekFragment()
        }
        childFragmentManager.beginTransaction()
            .replace(R.id.edt_container, fragment)
            .commit()
    }

    private fun exportIcs() {
        val context = requireContext()
        viewLifecycleOwner.lifecycleScope.launch {
            val events = withContext(Dispatchers.IO) {
                AppDatabase.get(context).eventDao().upcoming(0)
            }
            if (events.isEmpty()) {
                Toast.makeText(context, R.string.export_ics_empty, Toast.LENGTH_SHORT).show()
                return@launch
            }
            try {
                val file = File(context.cacheDir, "decel_edt.ics")
                file.writeText(IcsBuilder.build(events))
                val uri = FileProvider.getUriForFile(
                    context,
                    context.packageName + ".fileprovider",
                    file
                )
                val share = Intent(Intent.ACTION_SEND)
                    .setType("text/calendar")
                    .putExtra(Intent.EXTRA_STREAM, uri)
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                startActivity(Intent.createChooser(share, getString(R.string.edt_export)))
            } catch (e: Exception) {
                Toast.makeText(context, R.string.export_ics_error, Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private const val MODE_DAY = "day"
        private const val MODE_WEEK = "week"
        private const val MODE_MONTH = "month"
    }
}
