package com.doumdoum.edt.ui

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.doumdoum.edt.R
import com.doumdoum.edt.databinding.FragmentExamsBinding
import com.doumdoum.edt.network.DecelApi
import com.doumdoum.edt.network.Session
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

class ExamsFragment : Fragment() {

    private var _binding: FragmentExamsBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentExamsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val adapter = ExamsAdapter(
            onPlan = { exam -> planExam(exam) },
            onTake = { exam -> takeExam(exam) },
            onRevise = { exam -> reviseExam(exam) }
        )
        binding.recyclerExams.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerExams.adapter = adapter

        binding.buttonRefresh.setOnClickListener { load() }
        binding.buttonSessions.setOnClickListener { showSessions() }
    }

    override fun onResume() {
        super.onResume()
        load()
    }

    private fun load() {
        val token = Session.token(requireContext()) ?: return
        val context = requireContext()
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val exams = withContext(Dispatchers.IO) { DecelApi.getExams(context, token) }
                (binding.recyclerExams.adapter as? ExamsAdapter)?.submit(exams)
                binding.examsEmpty.visibility = if (exams.isEmpty()) View.VISIBLE else View.GONE
            } catch (e: IOException) {
                handleAuthError(context, e)
            }
        }
    }

    private fun showSessions() {
        val token = Session.token(requireContext()) ?: return
        val context = requireContext()
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val sessions = withContext(Dispatchers.IO) { DecelApi.getSessions(token) }
                if (sessions.isEmpty()) {
                    Toast.makeText(context, R.string.exams_no_sessions, Toast.LENGTH_SHORT).show()
                    return@launch
                }
                val dateFmt = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault())
                val lines = sessions.map { session ->
                    val date = session.completedAt?.let {
                        try {
                            OffsetDateTime.parse(it).format(dateFmt)
                        } catch (e: Exception) {
                            ""
                        }
                    } ?: ""
                    val result = if (session.passed) "✅" else "❌"
                    "$result ${session.examTitle} — ${session.score}/100 ($date)"
                }
                MaterialAlertDialogBuilder(context)
                    .setTitle(R.string.exams_sessions_title)
                    .setItems(lines.toTypedArray(), null)
                    .setPositiveButton(android.R.string.ok, null)
                    .show()
            } catch (e: IOException) {
                handleAuthError(context, e)
            }
        }
    }

    private fun reviseExam(exam: DecelApi.Exam) {
        val intent = Intent(requireContext(), FlashcardsActivity::class.java)
            .putExtra(FlashcardsActivity.EXTRA_EXAM_ID, exam.id)
            .putExtra(FlashcardsActivity.EXTRA_EXAM_TITLE, exam.title)
        startActivity(intent)
    }

    private fun takeExam(exam: DecelApi.Exam) {
        startActivity(
            Intent(requireContext(), ExamTakeActivity::class.java)
                .putExtra(ExamTakeActivity.EXTRA_EXAM_ID, exam.id)
                .putExtra(ExamTakeActivity.EXTRA_EXAM_TITLE, exam.title)
        )
    }

    private fun planExam(exam: DecelApi.Exam) {
        startActivity(
            Intent(requireContext(), EventEditActivity::class.java)
                .putExtra(EventEditActivity.EXTRA_TITLE, exam.title)
                .putExtra(EventEditActivity.EXTRA_SUBJECT, exam.subjectName)
                .putExtra(EventEditActivity.EXTRA_IS_EXAM, true)
        )
    }

    private fun handleAuthError(context: android.content.Context, e: IOException) {
        if (e.message?.contains("401") == true) {
            Session.clear(context)
            startActivity(Intent(context, AuthActivity::class.java))
            requireActivity().finish()
        } else {
            Toast.makeText(
                context,
                context.getString(R.string.decel_load_error, e.message ?: "erreur réseau"),
                Toast.LENGTH_LONG
            ).show()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
