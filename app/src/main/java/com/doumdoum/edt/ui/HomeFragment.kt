package com.doumdoum.edt.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.doumdoum.edt.R
import com.doumdoum.edt.databinding.FragmentHomeBinding
import com.doumdoum.edt.network.DecelApi
import com.doumdoum.edt.network.Session
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.buttonWallet.setOnClickListener {
            startActivity(Intent(requireContext(), WalletActivity::class.java))
        }
        binding.buttonSettings.setOnClickListener {
            startActivity(Intent(requireContext(), SettingsActivity::class.java))
        }
        if (Session.user(requireContext()).isStaff) {
            binding.buttonAdmin.visibility = View.VISIBLE
            binding.buttonAdmin.setOnClickListener {
                startActivity(Intent(requireContext(), AdminActivity::class.java))
            }
        }
        binding.buttonLogout.setOnClickListener { confirmLogout() }
        binding.cardReferral.setOnClickListener { copyReferralCode() }
    }

    override fun onResume() {
        super.onResume()
        renderUser(Session.user(requireContext()))
        refreshProfile()
        loadReferralCode()
    }

    private fun renderUser(user: DecelApi.User) {
        val name = listOf(user.firstName, user.lastName).filter { it.isNotBlank() }
            .joinToString(" ").ifBlank { user.email }
        binding.textWelcome.text = getString(R.string.home_welcome, name)
        binding.textEmail.text = user.email
        binding.textLevel.text = getString(R.string.home_level, user.level)
        binding.textXp.text = getString(R.string.home_xp, user.xp)
        binding.textBalance.text = getString(R.string.home_dc_balance, user.dcBalance)
    }

    private fun refreshProfile() {
        val token = Session.token(requireContext()) ?: return
        val context = requireContext()
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val user = withContext(Dispatchers.IO) { DecelApi.me(token) }
                Session.updateUser(context, user)
                renderUser(user)
            } catch (e: IOException) {
                if (e.message?.contains("401") == true) {
                    Session.clear(context)
                    startActivity(Intent(context, AuthActivity::class.java))
                    requireActivity().finish()
                }
            }
        }
    }

    private fun loadReferralCode() {
        val token = Session.token(requireContext()) ?: return
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val code = withContext(Dispatchers.IO) { DecelApi.myReferralCode(token) }
                binding.textReferral.text = code.ifBlank { getString(R.string.home_no_referral) }
            } catch (e: IOException) {
                binding.textReferral.text = getString(R.string.home_no_referral)
            }
        }
    }

    private fun copyReferralCode() {
        val code = binding.textReferral.text?.toString().orEmpty()
        if (code.isBlank() || code == getString(R.string.home_no_referral)) return
        val clipboard = requireContext().getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("DECEL", code))
        Toast.makeText(requireContext(), R.string.home_referral_copied, Toast.LENGTH_SHORT).show()
    }

    private fun confirmLogout() {
        val context = requireContext()
        MaterialAlertDialogBuilder(context)
            .setTitle(R.string.decel_logout)
            .setMessage(R.string.decel_logout_confirm)
            .setPositiveButton(R.string.decel_logout) { _, _ ->
                Session.clear(context)
                startActivity(Intent(context, AuthActivity::class.java))
                requireActivity().finish()
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
