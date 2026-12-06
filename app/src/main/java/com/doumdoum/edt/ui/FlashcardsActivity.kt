package com.doumdoum.edt.ui

import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.doumdoum.edt.R
import com.doumdoum.edt.data.AppDatabase
import com.doumdoum.edt.data.FlashcardProgress
import com.doumdoum.edt.databinding.ActivityFlashcardsBinding
import com.doumdoum.edt.network.DecelApi
import com.doumdoum.edt.network.Session
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import kotlin.random.Random

class FlashcardsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityFlashcardsBinding
    private var examId: Long = -1
    private val queue = ArrayDeque<DecelApi.Flashcard>()
    private val boxes = mutableMapOf<Long, Int>()
    private var revealed = false
    private var reviewed = 0
    private var repeatsLeft = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ThemeHelper.apply(this)
        binding = ActivityFlashcardsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.toolbar.setNavigationOnClickListener { finish() }
        examId = intent.getLongExtra(EXTRA_EXAM_ID, -1)
        binding.textExamTitle.text = intent.getStringExtra(EXTRA_EXAM_TITLE).orEmpty()

        binding.buttonReveal.setOnClickListener { reveal() }
        binding.buttonKnown.setOnClickListener { answer(true) }
        binding.buttonAgain.setOnClickListener { answer(false) }
        binding.buttonFinish.setOnClickListener { finish() }

        load()
    }

    private fun load() {
        val token = Session.token(this) ?: return
        binding.progress.visibility = View.VISIBLE
        lifecycleScope.launch {
            try {
                val flashcards = withContext(Dispatchers.IO) { DecelApi.getFlashcards(token, examId) }
                val saved = withContext(Dispatchers.IO) {
                    AppDatabase.get(this@FlashcardsActivity).flashcardDao().forExam(examId)
                }
                boxes.putAll(saved.associate { it.questionId to it.box })
                repeatsLeft = flashcards.questions.size
                val shuffled = flashcards.questions.shuffled(Random(System.currentTimeMillis()))
                queue.clear()
                queue.addAll(shuffled.sortedBy { boxes[it.id] ?: 0 })
                showCurrent()
            } catch (e: IOException) {
                Toast.makeText(this@FlashcardsActivity, R.string.flashcards_error, Toast.LENGTH_LONG).show()
                finish()
            } finally {
                binding.progress.visibility = View.GONE
            }
        }
    }

    private fun showCurrent() {
        val card = queue.firstOrNull()
        if (card == null) {
            showDone()
            return
        }
        revealed = false
        binding.cardContent.visibility = View.VISIBLE
        binding.doneContent.visibility = View.GONE
        binding.textProgress.text = getString(R.string.flashcards_progress, reviewed + 1)
        binding.textQuestion.text = card.text
        binding.choicesContainer.removeAllViews()
        val density = resources.displayMetrics.density
        card.choices.forEach { choice ->
            val view = TextView(this)
            view.text = getString(R.string.flashcards_choice, choice.label, choice.text)
            view.textSize = 15f
            view.setPadding(
                (12 * density).toInt(), (10 * density).toInt(),
                (12 * density).toInt(), (10 * density).toInt()
            )
            view.tag = choice
            binding.choicesContainer.addView(view)
        }
        binding.buttonReveal.visibility = View.VISIBLE
        binding.buttonKnown.visibility = View.GONE
        binding.buttonAgain.visibility = View.GONE
    }

    private fun reveal() {
        if (revealed) return
        revealed = true
        val correctColor = ContextCompat.getColor(this, R.color.success_green)
        val mutedColor = ContextCompat.getColor(this, R.color.text_secondary)
        for (index in 0 until binding.choicesContainer.childCount) {
            val view = binding.choicesContainer.getChildAt(index) as TextView
            val choice = view.tag as DecelApi.FlashcardChoice
            view.text = if (choice.isCorrect) {
                getString(R.string.flashcards_choice_correct, choice.label, choice.text)
            } else {
                view.text
            }
            view.setTextColor(if (choice.isCorrect) correctColor else mutedColor)
        }
        binding.buttonReveal.visibility = View.GONE
        binding.buttonKnown.visibility = View.VISIBLE
        binding.buttonAgain.visibility = View.VISIBLE
    }

    private fun answer(known: Boolean) {
        val card = queue.removeFirstOrNull() ?: return
        reviewed++
        val newBox = if (known) ((boxes[card.id] ?: 0) + 1).coerceAtMost(5) else 0
        boxes[card.id] = newBox
        lifecycleScope.launch {
            withContext(Dispatchers.IO) {
                AppDatabase.get(this@FlashcardsActivity).flashcardDao().upsert(
                    FlashcardProgress(
                        questionId = card.id,
                        examId = examId,
                        box = newBox,
                        updatedAt = System.currentTimeMillis()
                    )
                )
            }
        }
        if (!known) {
            if (repeatsLeft > 0) {
                repeatsLeft--
                queue.addLast(card)
            }
        }
        showCurrent()
    }

    private fun showDone() {
        binding.cardContent.visibility = View.GONE
        binding.doneContent.visibility = View.VISIBLE
        binding.textDone.text = getString(R.string.flashcards_done, reviewed)
    }

    companion object {
        const val EXTRA_EXAM_ID = "extra_exam_id"
        const val EXTRA_EXAM_TITLE = "extra_exam_title"
    }
}
