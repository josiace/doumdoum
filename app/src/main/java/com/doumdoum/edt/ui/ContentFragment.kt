package com.doumdoum.edt.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.doumdoum.edt.R
import com.doumdoum.edt.databinding.FragmentContentBinding
import com.doumdoum.edt.network.DecelApi
import com.doumdoum.edt.network.Session
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException

class ContentFragment : Fragment() {

    private var _binding: FragmentContentBinding? = null
    private val binding get() = _binding!!

    private var showCourses = true

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentContentBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val adapter = ContentAdapter(onOpen = { item -> showDetails(item) })
        binding.recyclerContent.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerContent.adapter = adapter

        binding.tabCourses.setOnClickListener { selectTab(courses = true) }
        binding.tabTds.setOnClickListener { selectTab(courses = false) }
    }

    override fun onResume() {
        super.onResume()
        load()
    }

    private fun selectTab(courses: Boolean) {
        showCourses = courses
        load()
    }

    private fun load() {
        val token = Session.token(requireContext()) ?: return
        val context = requireContext()
        binding.tabCourses.alpha = if (showCourses) 1f else 0.45f
        binding.tabTds.alpha = if (showCourses) 0.45f else 1f
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val items = if (showCourses) {
                    withContext(Dispatchers.IO) { DecelApi.getCourses(context, token) }
                } else {
                    withContext(Dispatchers.IO) { DecelApi.getTDs(context, token) }
                }
                (binding.recyclerContent.adapter as? ContentAdapter)?.submit(items)
                binding.contentEmpty.visibility =
                    if (items.isEmpty()) View.VISIBLE else View.GONE
            } catch (e: IOException) {
                if (e.message?.contains("401") == true) {
                    Session.clear(context)
                    startActivity(android.content.Intent(context, AuthActivity::class.java))
                    requireActivity().finish()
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

    private fun showDetails(item: DecelApi.ContentItem) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(item.title)
            .setMessage(item.description.ifBlank { getString(R.string.content_no_description) })
            .setPositiveButton(android.R.string.ok, null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
