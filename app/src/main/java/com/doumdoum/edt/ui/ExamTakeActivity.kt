package com.doumdoum.edt.ui

import android.os.Bundle
import android.os.CountDownTimer
import android.view.View
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.doumdoum.edt.R
import com.doumdoum.edt.databinding.ActivityExamTakeBinding
import com.doumdoum.edt.network.DecelApi
import com.doumdoum.edt.network.Session
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.util.Locale

class ExamTakeActivity : AppCompatActivity() {

    private lateinit var binding: ActivityExamTakeBinding
    private var examId: Long = -1
    private var timer: CountDownTimer? = null
    private val selectedChoices = mutableMapOf<Long, MutableSet<Long>>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ThemeHelper.apply(this)
        binding = ActivityExamTakeBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.toolbar.setNavigationOnClickListener { finish() }
        examId = intent.getLongExtra(EXTRA_EXAM_ID, -1)
        binding.textExamTitle.text = intent.getStringExtra(EXTRA_EXAM_TITLE).orEmpty()
        binding.buttonSubmit.setOnClickListener { submit() }
        binding.buttonBackToExams.setOnClickListener { finish() }
        startExam()
    }

    private fun startExam() {
        val token = Session.token(this) ?: return
        binding.progress.visibility = View.VISIBLE
        lifecycleScope.launch {
            try {
                val start = withContext(Dispatchers.IO) { DecelApi.startExam(token, examId) }
                renderQuestions(start)
            } catch (e: IOException) {
                Toast.makeText(this@ExamTakeActivity, e.message ?: "erreur réseau", Toast.LENGTH_LONG).show()
                finish()
            } finally {
                binding.progress.visibility = View.GONE
            }
        }
    }

    private fun renderQuestions(start: DecelApi.ExamStart) {
        binding.examContent.visibility = View.VISIBLE
        binding.questionsContainer.removeAllViews()
        selectedChoices.clear()

        start.questions.forEach { question ->
            selectedChoices[question.id] = mutableSetOf()
            val card = layoutInflater.inflate(R.layout.item_exam_question, binding.questionsContainer, false)
                as LinearLayout
            card.findViewById<TextView>(R.id.question_text).text =
                getString(R.string.exam_take_question, question.order + 1, question.text)
            val choicesContainer = card.findViewById<LinearLayout>(R.id.choices_container)
            question.choices.forEach { choice ->
                val checkbox = CheckBox(this)
                checkbox.text = choice.label?.let { "$it. ${choice.text}" } ?: choice.text
                checkbox.setOnCheckedChangeListener { _, checked ->
                    val set = selectedChoices[question.id] ?: return@setOnCheckedChangeListener
                    if (checked) set.add(choice.id) else set.remove(choice.id)
                }
                choicesContainer.addView(checkbox)
            }
            binding.questionsContainer.addView(card)
        }

        start.timeRemainingSeconds?.let { seconds ->
            binding.textTimer.visibility = View.VISIBLE
            timer = object : CountDownTimer(seconds * 1000L, 1000L) {
                override fun onTick(millisUntilFinished: Long) {
                    val totalSeconds = millisUntilFinished / 1000
                    binding.textTimer.text = String.format(
                        Locale.getDefault(), "%02d:%02d",
                        totalSeconds / 60, totalSeconds % 60
                    )
                }

                override fun onFinish() {
                    binding.textTimer.text = getString(R.string.exam_take_time_up)
                    binding.buttonSubmit.isEnabled = false
                }
            }.start()
        }
    }

    private fun submit() {
        val token = Session.token(this) ?: return
        val unanswered = selectedChoices.count { it.value.isEmpty() }
        if (unanswered > 0) {
            Toast.makeText(this, getString(R.string.exam_take_answer_all), Toast.LENGTH_SHORT).show()
            return
        }
        binding.progress.visibility = View.VISIBLE
        binding.buttonSubmit.isEnabled = false
        lifecycleScope.launch {
            try {
                val result = withContext(Dispatchers.IO) {
                    DecelApi.submitExam(token, examId, selectedChoices.mapValues { it.value.toList() })
                }
                renderResult(result)
            } catch (e: IOException) {
                Toast.makeText(this@ExamTakeActivity, e.message ?: "erreur réseau", Toast.LENGTH_LONG).show()
                binding.buttonSubmit.isEnabled = true
            } finally {
                binding.progress.visibility = View.GONE
            }
        }
    }

    private fun renderResult(result: DecelApi.ExamSubmitResult) {
        timer?.cancel()
        binding.examContent.visibility = View.GONE
        binding.resultContent.visibility = View.VISIBLE
        binding.textResultEmoji.text = if (result.passed) "🎉" else "😔"
        binding.textResultScore.text = getString(R.string.exam_take_score, result.score)
        binding.textResultPassed.text = getString(
            if (result.passed) R.string.exam_take_passed else R.string.exam_take_failed
        )
        binding.textResultPassed.setTextColor(
            ContextCompat.getColor(
                this,
                if (result.passed) R.color.success_green else R.color.exam_red
            )
        )
        binding.textResultRewards.text = getString(
            R.string.exam_take_rewards, result.correctCount, result.totalQuestions, result.netXp, result.dcEarned
        )
        binding.textResultBest.visibility = if (result.isBestAttempt) View.VISIBLE else View.GONE

        binding.resultQuestions.removeAllViews()
        result.questionResults.forEach { questionResult ->
            val line = TextView(this)
            line.text = getString(
                R.string.exam_take_question_result,
                if (questionResult.isCorrect) "✅" else "❌",
                questionResult.questionText
            )
            line.setPadding(0, 8, 0, 8)
            binding.resultQuestions.addView(line)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        timer?.cancel()
    }

    companion object {
        const val EXTRA_EXAM_ID = "extra_exam_id"
        const val EXTRA_EXAM_TITLE = "extra_exam_title"
    }
}
