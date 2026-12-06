package com.doumdoum.edt

import android.Manifest
import android.app.AlarmManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import android.view.View
import androidx.fragment.app.Fragment
import com.doumdoum.edt.alarm.NotificationHelper
import com.doumdoum.edt.databinding.ActivityMainBinding
import com.doumdoum.edt.network.Session
import com.doumdoum.edt.ui.ContentFragment
import com.doumdoum.edt.ui.EdtFragment
import com.doumdoum.edt.ui.ExamsFragment
import com.doumdoum.edt.ui.HomeFragment
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        if (Session.token(this) == null) {
            startActivity(Intent(this, com.doumdoum.edt.ui.AuthActivity::class.java))
            finish()
            return
        }

        NotificationHelper.createChannels(this)
        requestNotificationPermissionIfNeeded()
        checkExactAlarmPermission()

        if (savedInstanceState == null) {
            show(HomeFragment())
        }
        updateFab(false)

        binding.bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> {
                    show(HomeFragment())
                    updateFab(false)
                    true
                }
                R.id.nav_exams -> {
                    show(ExamsFragment())
                    updateFab(false)
                    true
                }
                R.id.nav_content -> {
                    show(ContentFragment())
                    updateFab(false)
                    true
                }
                R.id.nav_edt -> {
                    show(EdtFragment())
                    updateFab(true)
                    true
                }
                else -> false
            }
        }

        binding.fabAdd.setOnClickListener {
            startActivity(Intent(this, com.doumdoum.edt.ui.EventEditActivity::class.java))
        }
    }

    private fun show(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, fragment)
            .commit()
    }

    private fun updateFab(visible: Boolean) {
        binding.fabAdd.visibility = if (visible) View.VISIBLE else View.GONE
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun checkExactAlarmPermission() {
        if (Build.VERSION.SDK_INT >= 31) {
            val alarmManager = getSystemService(AlarmManager::class.java)
            if (alarmManager?.canScheduleExactAlarms() == false) {
                MaterialAlertDialogBuilder(this)
                    .setTitle(R.string.exact_alarm_title)
                    .setMessage(R.string.exact_alarm_message)
                    .setPositiveButton(R.string.open_settings) { _, _ ->
                        startActivity(
                            Intent(
                                Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                Uri.parse("package:$packageName")
                            )
                        )
                    }
                    .setNegativeButton(android.R.string.cancel, null)
                    .show()
            }
        }
    }
}
