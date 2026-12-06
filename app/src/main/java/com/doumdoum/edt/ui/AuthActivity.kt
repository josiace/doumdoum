package com.doumdoum.edt.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.doumdoum.edt.MainActivity
import com.doumdoum.edt.R
import com.doumdoum.edt.databinding.ActivityAuthBinding
import com.doumdoum.edt.network.DecelApi
import com.doumdoum.edt.network.Session
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException

class AuthActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAuthBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ThemeHelper.apply(this)
        binding = ActivityAuthBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.linkToRegister.setOnClickListener { switchMode(isLogin = false) }
        binding.linkToLogin.setOnClickListener { switchMode(isLogin = true) }
        binding.buttonLogin.setOnClickListener { login() }
        binding.buttonRegister.setOnClickListener { register() }
        switchMode(isLogin = true)
    }

    private fun switchMode(isLogin: Boolean) {
        binding.loginForm.visibility = if (isLogin) View.VISIBLE else View.GONE
        binding.registerForm.visibility = if (isLogin) View.GONE else View.VISIBLE
    }

    private fun login() {
        val email = binding.authEmail.text?.toString()?.trim().orEmpty()
        val password = binding.authPassword.text?.toString().orEmpty()
        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, R.string.auth_fill_all, Toast.LENGTH_SHORT).show()
            return
        }
        runRequest {
            val result = DecelApi.login(email, password)
            Session.saveAuth(this, result.token, result.user)
            result
        }
    }

    private fun register() {
        val password = binding.regPassword.text?.toString().orEmpty()
        val confirm = binding.regPasswordConfirm.text?.toString().orEmpty()
        val fields = mapOf(
            "email" to binding.regEmail.text?.toString()?.trim().orEmpty(),
            "username" to binding.regUsername.text?.toString()?.trim().orEmpty(),
            "first_name" to binding.regFirstName.text?.toString()?.trim().orEmpty(),
            "last_name" to binding.regLastName.text?.toString()?.trim().orEmpty(),
            "phone_number" to binding.regPhone.text?.toString()?.trim().orEmpty(),
            "country" to binding.regCountry.text?.toString()?.trim().orEmpty(),
            "password" to password,
            "password_confirm" to confirm
        )
        if (fields.values.any { it.isEmpty() }) {
            Toast.makeText(this, R.string.auth_fill_all, Toast.LENGTH_SHORT).show()
            return
        }
        if (password != confirm) {
            Toast.makeText(this, R.string.auth_password_mismatch, Toast.LENGTH_SHORT).show()
            return
        }
        runRequest {
            val result = DecelApi.register(fields)
            Session.saveAuth(this, result.token, result.user)
            result
        }
    }

    private fun runRequest(block: suspend () -> DecelApi.AuthResult) {
        val context = this
        binding.progress.visibility = View.VISIBLE
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) { block() }
                startActivity(Intent(context, MainActivity::class.java))
                finish()
            } catch (e: IOException) {
                Toast.makeText(context, e.message ?: "Erreur réseau", Toast.LENGTH_LONG).show()
            } finally {
                binding.progress.visibility = View.GONE
            }
        }
    }
}
