package com.doumdoum.edt.ui

import android.content.Context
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
import com.doumdoum.edt.databinding.FragmentDecelBinding
import com.doumdoum.edt.network.DecelApi
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException

class DecelFragment : Fragment() {

    private var _binding: FragmentDecelBinding? = null
    private val binding get() = _binding!!

    private val prefs by lazy {
        requireContext().getSharedPreferences("decel_prefs", Context.MODE_PRIVATE)
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDecelBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val adapter = DecelExamAdapter(onAdd = { exam -> addToSchedule(exam) })
        binding.recyclerExams.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerExams.adapter = adapter

        binding.buttonLogin.setOnClickListener { login() }
        binding.buttonRefresh.setOnClickListener { loadExams() }
        binding.buttonLogout.setOnClickListener { confirmLogout() }

        showContent(isLoggedIn())
    }

    override fun onResume() {
        super.onResume()
        if (isLoggedIn()) {
            loadExams()
        }
    }

    private fun isLoggedIn(): Boolean = prefs.getString(KEY_TOKEN, null) != null

    private fun showContent(loggedIn: Boolean) {
        binding.loginLayout.visibility = if (loggedIn) View.GONE else View.VISIBLE
        binding.decelContent.visibility = if (loggedIn) View.VISIBLE else View.GONE
        if (loggedIn) {
            binding.decelWelcome.text = getString(
                R.string.decel_welcome, prefs.getString(KEY_NAME, "") ?: ""
            )
            loadExams()
        }
    }

    private fun login() {
        val email = binding.fieldEmail.text?.toString()?.trim().orEmpty()
        val password = binding.fieldPassword.text?.toString().orEmpty()
        if (email.isEmpty() || password.isEmpty()) return

        val context = requireContext()
        binding.buttonLogin.isEnabled = false
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val result = withContext(Dispatchers.IO) { DecelApi.login(email, password) }
                prefs.edit()
                    .putString(KEY_TOKEN, result.token)
                    .putString(KEY_NAME, result.firstName)
                    .apply()
                showContent(true)
            } catch (e: IOException) {
                val message = if (e.message?.contains("400") == true || e.message?.contains("401") == true) {
                    context.getString(R.string.decel_error_credentials)
                } else {
                    context.getString(R.string.decel_load_error, e.message ?: "erreur réseau")
                }
                Toast.makeText(context, message, Toast.LENGTH_LONG).show()
            } finally {
                binding.buttonLogin.isEnabled = true
            }
        }
    }

    private fun loadExams() {
        val token = prefs.getString(KEY_TOKEN, null) ?: return
        val context = requireContext()
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val exams = withContext(Dispatchers.IO) { DecelApi.getExams(token) }
                (binding.recyclerExams.adapter as? DecelExamAdapter)?.submit(exams)
                binding.decelEmpty.visibility = if (exams.isEmpty()) View.VISIBLE else View.GONE
            } catch (e: IOException) {
                if (e.message?.contains("401") == true) {
                    prefs.edit().clear().apply()
                    showContent(false)
                } else {
                    Toast.makeText(
                        context,
                        context.getString(R.string.decel_load_error, e.message ?: "erreur réseau"),
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    private fun confirmLogout() {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.decel_logout)
            .setMessage(R.string.decel_logout_confirm)
            .setPositiveButton(R.string.decel_logout) { _, _ ->
                prefs.edit().clear().apply()
                showContent(false)
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun addToSchedule(exam: DecelApi.DecelExam) {
        startActivity(
            Intent(requireContext(), EventEditActivity::class.java)
                .putExtra(EventEditActivity.EXTRA_TITLE, exam.title)
                .putExtra(EventEditActivity.EXTRA_SUBJECT, exam.subjectName)
                .putExtra(EventEditActivity.EXTRA_IS_EXAM, true)
        )
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private const val KEY_TOKEN = "token"
        private const val KEY_NAME = "first_name"
    }
}
