package com.doumdoum.edt.ui

import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import android.content.Intent
import android.widget.Toast
import com.doumdoum.edt.R
import com.doumdoum.edt.data.AppDatabase
import com.doumdoum.edt.data.ScheduleEvent
import com.doumdoum.edt.databinding.ActivityStatsBinding
import com.doumdoum.edt.network.DecelApi
import com.doumdoum.edt.network.Session
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class StatsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityStatsBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ThemeHelper.apply(this)
        binding = ActivityStatsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.toolbar.setNavigationOnClickListener { finish() }

        binding.buttonLeaderboard.setOnClickListener {
            startActivity(Intent(this, LeaderboardActivity::class.java))
        }

        loadProfile()

        lifecycleScope.launch {
            val events = withContext(Dispatchers.IO) {
                AppDatabase.get(this@StatsActivity).eventDao().upcoming(0)
            }
            render(events)
        }
    }

    private fun loadProfile() {
        val token = Session.token(this) ?: return
        val user = Session.user(this)
        binding.textProfileName.text = getString(
            R.string.profile_full_name,
            user.firstName.ifBlank { user.email },
            user.lastName
        ).trim()
        binding.textProfileEmail.text = user.email
        binding.profileError.visibility = View.GONE
        lifecycleScope.launch {
            try {
                val stats = withContext(Dispatchers.IO) { DecelApi.getProfileStats(token) }
                renderProfile(stats)
            } catch (e: IOException) {
                binding.profileError.visibility = View.VISIBLE
            }
        }
    }

    private fun renderProfile(stats: DecelApi.ProfileStats) {
        binding.textProfileLevel.text = getString(R.string.profile_level_badge, stats.level, stats.totalXp)
        binding.profileXp.text = stats.totalXp.toString()
        binding.profileLevel.text = stats.level.toString()
        binding.profileDc.text = stats.dcBalance.toString()
        binding.profileStreak.text = stats.streakDays.toString()
        binding.profileBadges.text = stats.badgesCount.toString()
        binding.profileExams.text = stats.examsTaken.toString()
        binding.textProfileAvg.text = getString(R.string.profile_avg_score, stats.avgScore)
    }

    private fun render(events: List<ScheduleEvent>) {
        if (events.isEmpty()) {
            binding.textEmpty.visibility = View.VISIBLE
            binding.subjectsLabel.visibility = View.GONE
            return
        }
        val zone = ZoneId.systemDefault()
        val now = System.currentTimeMillis()
        val upcoming = events.count { it.endTime >= now }
        val past = events.size - upcoming
        val exams = events.count { it.isExam }

        binding.statTotal.text = getString(R.string.stats_total_events, events.size)
        binding.statUpcoming.text = getString(R.string.stats_upcoming, upcoming, past)
        binding.statExams.text = getString(R.string.stats_exams, exams)
        binding.statStreak.text = getString(R.string.stats_streak, streak(events, zone))

        val bySubject = events.groupBy { it.subject.ifBlank { getString(R.string.stats_no_subject) } }
        val maxMinutes = bySubject.maxOf { group -> group.value.sumOf { it.endTime - it.startTime } }
            .coerceAtLeast(1L)

        bySubject
            .map { (subject, list) ->
                Triple(subject, list.size, list.sumOf { it.endTime - it.startTime })
            }
            .sortedByDescending { it.third }
            .forEach { (subject, count, minutes) ->
                val row = LinearLayout(this)
                row.orientation = LinearLayout.VERTICAL
                val pad = (8 * resources.displayMetrics.density).toInt()
                row.setPadding(0, pad, 0, pad)

                val label = TextView(this)
                label.text = getString(
                    R.string.stats_subject_line,
                    subject,
                    count,
                    formatHours(minutes)
                )
                label.textSize = 14f
                row.addView(label)

                val bar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal)
                bar.layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
                bar.max = maxMinutes.toInt()
                bar.progress = minutes.toInt()
                row.addView(bar)

                binding.subjectsContainer.addView(row)
            }
    }

    private fun streak(events: List<ScheduleEvent>, zone: ZoneId): Int {
        val days = events.map {
            Instant.ofEpochMilli(it.startTime).atZone(zone).toLocalDate()
        }.toSet()
        var cursor = LocalDate.now(zone)
        if (cursor !in days) cursor = cursor.minusDays(1)
        var streak = 0
        while (cursor in days) {
            streak++
            cursor = cursor.minusDays(1)
        }
        return streak
    }

    private fun formatHours(minutes: Long): String {
        val hours = minutes / 60
        val rest = minutes % 60
        return if (rest == 0L) "${hours}h" else "%dh%02d".format(hours, rest)
    }
}
