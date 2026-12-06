package com.doumdoum.edt.ui

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import com.doumdoum.edt.R
import com.doumdoum.edt.alarm.AlarmScheduler
import com.doumdoum.edt.alarm.Dnd
import com.doumdoum.edt.databinding.ActivitySettingsBinding
import com.doumdoum.edt.network.Session

class SettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySettingsBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ThemeHelper.apply(this)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.toolbar.setNavigationOnClickListener { finish() }

        binding.switchBiometric.isChecked = Session.flag(this, Session.FLAG_BIOMETRIC, false)
        binding.switchDynamic.isChecked = Session.flag(this, Session.FLAG_DYNAMIC_COLORS, false)
        binding.switchDnd.isChecked = Session.flag(this, Session.FLAG_DND_EXAMS, true)
        binding.switchSummary.isChecked = Session.flag(this, Session.FLAG_DAILY_SUMMARY, true)

        binding.switchBiometric.setOnCheckedChangeListener { _, checked ->
            Session.setFlag(this, Session.FLAG_BIOMETRIC, checked)
        }
        binding.switchDynamic.setOnCheckedChangeListener { _, checked ->
            Session.setFlag(this, Session.FLAG_DYNAMIC_COLORS, checked)
        }
        binding.switchDnd.setOnCheckedChangeListener { _, checked ->
            Session.setFlag(this, Session.FLAG_DND_EXAMS, checked)
        }
        binding.switchSummary.setOnCheckedChangeListener { _, checked ->
            Session.setFlag(this, Session.FLAG_DAILY_SUMMARY, checked)
            if (checked) AlarmScheduler.scheduleDailySummary(this)
            else AlarmScheduler.cancelDailySummary(this)
        }
        binding.buttonDndAccess.setOnClickListener {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
        }
    }

    override fun onResume() {
        super.onResume()
        val granted = Dnd.granted(this)
        binding.buttonDndAccess.visibility = if (granted) View.GONE else View.VISIBLE
        if (!granted) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALL)
        }
    }
}
