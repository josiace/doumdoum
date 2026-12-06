package com.doumdoum.edt.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.doumdoum.edt.R
import com.doumdoum.edt.databinding.FragmentEdtBinding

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
        binding.toggleWeek.setOnClickListener { show(week = true) }
        binding.toggleMonth.setOnClickListener { show(week = false) }
        if (savedInstanceState == null) {
            show(week = true)
        }
    }

    private fun show(week: Boolean) {
        binding.toggleWeek.alpha = if (week) 1f else 0.45f
        binding.toggleMonth.alpha = if (week) 0.45f else 1f
        val fragment: Fragment = if (week) WeekFragment() else MonthFragment()
        childFragmentManager.beginTransaction()
            .replace(R.id.edt_container, fragment)
            .commit()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
