package com.doumdoum.edt.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.content.res.ColorStateList
import android.media.RingtoneManager
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.IntentCompat
import androidx.lifecycle.lifecycleScope
import com.doumdoum.edt.R
import com.doumdoum.edt.alarm.AlarmScheduler
import com.doumdoum.edt.data.AppDatabase
import com.doumdoum.edt.data.ScheduleEvent
import com.doumdoum.edt.databinding.ActivityEventEditBinding
import com.doumdoum.edt.widget.NextEventWidgetProvider
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

class EventEditActivity : AppCompatActivity() {

    private lateinit var binding: ActivityEventEditBinding

    private var loadedEvent: ScheduleEvent? = null
    private var date: LocalDate = LocalDate.now()
    private var startTime: LocalTime = LocalTime.of(8, 0)
    private var endTime: LocalTime = LocalTime.of(9, 0)
    private var selectedColor = 0
    private var soundUri: String? = null
    private lateinit var paletteViews: List<View>

    private val dao by lazy { AppDatabase.get(this).eventDao() }
    private val dateFormat = DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.getDefault())
    private val timeFormat = DateTimeFormatter.ofPattern("HH:mm")

    private val ringtonePicker =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val uri = result.data?.let {
                IntentCompat.getParcelableExtra(it, RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
            }
            if (uri != null) {
                soundUri = uri.toString()
                refreshSoundField()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ThemeHelper.apply(this)
        binding = ActivityEventEditBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.toolbar.setNavigationOnClickListener { finish() }
        binding.toolbar.title = getString(R.string.new_event)

        binding.fieldDate.setOnClickListener { showDatePicker() }
        binding.fieldStart.setOnClickListener { showTimePicker(isStart = true) }
        binding.fieldEnd.setOnClickListener { showTimePicker(isStart = false) }
        binding.fieldSound.setOnClickListener { showSoundDialog() }
        refreshSoundField()

        binding.checkboxExam.setOnCheckedChangeListener { _, checked ->
            binding.examNote.visibility = if (checked) View.VISIBLE else View.GONE
        }
        binding.buttonSave.setOnClickListener { save() }
        binding.buttonDelete.setOnClickListener { delete() }

        buildPalette()
        refreshDateTimeFields()

        val eventId = intent.getLongExtra(EXTRA_EVENT_ID, -1L)
        if (eventId != -1L) {
            binding.toolbar.title = getString(R.string.edit_event)
            binding.buttonDelete.visibility = View.VISIBLE
            lifecycleScope.launch(Dispatchers.IO) {
                val event = dao.getById(eventId)
                withContext(Dispatchers.Main) {
                    event?.let { fill(it) }
                }
            }
        } else {
            applyPrefill()
        }
    }

    private fun applyPrefill() {
        val title = intent.getStringExtra(EXTRA_TITLE)
        if (title.isNullOrBlank()) return
        binding.fieldTitle.setText(title)
        intent.getStringExtra(EXTRA_SUBJECT)?.let { binding.fieldSubject.setText(it) }
        val isExam = intent.getBooleanExtra(EXTRA_IS_EXAM, false)
        binding.checkboxExam.isChecked = isExam
    }

    private fun fill(event: ScheduleEvent) {
        loadedEvent = event
        binding.fieldTitle.setText(event.title)
        binding.fieldSubject.setText(event.subject)
        binding.fieldRoom.setText(event.room)
        binding.fieldTeacher.setText(event.teacher)
        binding.checkboxExam.isChecked = event.isExam
        selectedColor = event.colorIndex
        soundUri = event.soundUri
        refreshSoundField()
        updatePaletteSelection()

        val zone = ZoneId.systemDefault()
        date = Instant.ofEpochMilli(event.startTime).atZone(zone).toLocalDate()
        startTime = Instant.ofEpochMilli(event.startTime).atZone(zone).toLocalTime()
            .truncatedTo(ChronoUnit.MINUTES)
        endTime = Instant.ofEpochMilli(event.endTime).atZone(zone).toLocalTime()
            .truncatedTo(ChronoUnit.MINUTES)
        refreshDateTimeFields()
    }

    private fun showDatePicker() {
        DatePickerDialog(
            this,
            { _, year, month, dayOfMonth ->
                date = LocalDate.of(year, month + 1, dayOfMonth)
                refreshDateTimeFields()
            },
            date.year, date.monthValue - 1, date.dayOfMonth
        ).show()
    }

    private fun showTimePicker(isStart: Boolean) {
        val current = if (isStart) startTime else endTime
        TimePickerDialog(
            this,
            { _, hourOfDay, minute ->
                val picked = LocalTime.of(hourOfDay, minute)
                if (isStart) startTime = picked else endTime = picked
                refreshDateTimeFields()
            },
            current.hour, current.minute, true
        ).show()
    }

    private fun showSoundDialog() {
        val options = arrayOf(
            getString(R.string.sound_default),
            getString(R.string.choose_ringtone)
        )
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.field_sound)
            .setItems(options) { _, which ->
                when (which) {
                    0 -> {
                        soundUri = null
                        refreshSoundField()
                    }
                    1 -> {
                        val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                            putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_NOTIFICATION)
                            putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                            putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                            soundUri?.let {
                                putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, Uri.parse(it))
                            }
                        }
                        ringtonePicker.launch(intent)
                    }
                }
            }
            .show()
    }

    private fun refreshSoundField() {
        binding.fieldSound.setText(
            if (soundUri == null) {
                getString(R.string.sound_default)
            } else {
                ringtoneName(soundUri)
            }
        )
    }

    private fun ringtoneName(uri: String?): String = try {
        RingtoneManager.getRingtone(this, Uri.parse(uri))?.getTitle(this)
            ?: getString(R.string.sound_default)
    } catch (e: Exception) {
        getString(R.string.sound_default)
    }

    private fun refreshDateTimeFields() {
        binding.fieldDate.setText(
            date.format(dateFormat).replaceFirstChar { it.uppercase(Locale.getDefault()) }
        )
        binding.fieldStart.setText(startTime.format(timeFormat))
        binding.fieldEnd.setText(endTime.format(timeFormat))
    }

    private fun buildPalette() {
        val palette = EventColors.palette(this)
        val size = (40 * resources.displayMetrics.density).toInt()
        val margin = (4 * resources.displayMetrics.density).toInt()
        paletteViews = palette.mapIndexed { index, color ->
            val view = View(this)
            view.layoutParams = LinearLayout.LayoutParams(size, size).apply {
                marginEnd = margin
            }
            view.setBackgroundResource(R.drawable.color_option_bg)
            view.backgroundTintList = ColorStateList.valueOf(color)
            view.contentDescription = getString(R.string.color_option, index + 1)
            view.setOnClickListener {
                selectedColor = index
                updatePaletteSelection()
            }
            binding.paletteContainer.addView(view)
            view
        }
        updatePaletteSelection()
    }

    private fun updatePaletteSelection() {
        if (!::paletteViews.isInitialized) return
        paletteViews.forEachIndexed { index, view ->
            view.setBackgroundResource(
                if (index == selectedColor) R.drawable.color_option_selected
                else R.drawable.color_option_bg
            )
        }
    }

    private fun save() {
        val title = binding.fieldTitle.text?.toString()?.trim().orEmpty()
        if (title.isEmpty()) {
            binding.layoutTitle.error = getString(R.string.error_title_required)
            return
        }
        val start = date.atTime(startTime)
        val end = date.atTime(endTime)
        if (!end.isAfter(start)) {
            Toast.makeText(this, R.string.error_end_before_start, Toast.LENGTH_SHORT).show()
            return
        }

        val zone = ZoneId.systemDefault()
        val context = this
        val startMillis = start.atZone(zone).toInstant().toEpochMilli()
        val endMillis = end.atZone(zone).toInstant().toEpochMilli()
        lifecycleScope.launch {
            val conflicts = withContext(Dispatchers.IO) {
                dao.overlapping(startMillis, endMillis, loadedEvent?.id ?: 0)
            }
            if (conflicts.isEmpty()) {
                persist(title, startMillis, endMillis)
            } else {
                MaterialAlertDialogBuilder(context)
                    .setTitle(R.string.conflict_title)
                    .setMessage(context.getString(R.string.conflict_message, conflicts.first().title))
                    .setPositiveButton(R.string.save) { _, _ -> persist(title, startMillis, endMillis) }
                    .setNegativeButton(android.R.string.cancel, null)
                    .show()
            }
        }
    }

    private fun persist(title: String, startMillis: Long, endMillis: Long) {
        val zone = ZoneId.systemDefault()
        val context = this
        lifecycleScope.launch(Dispatchers.IO) {
            val existing = loadedEvent
            if (existing != null) {
                AlarmScheduler.cancel(context, existing)
            }
            val event = ScheduleEvent(
                id = existing?.id ?: 0,
                title = title,
                subject = binding.fieldSubject.text?.toString()?.trim().orEmpty(),
                room = binding.fieldRoom.text?.toString()?.trim().orEmpty(),
                teacher = binding.fieldTeacher.text?.toString()?.trim().orEmpty(),
                startTime = startMillis,
                endTime = endMillis,
                isExam = binding.checkboxExam.isChecked,
                colorIndex = selectedColor,
                soundUri = soundUri
            )
            val id = if (existing == null) {
                dao.insert(event)
            } else {
                dao.update(event)
                event.id
            }
            AlarmScheduler.schedule(context, event.copy(id = id))
            NextEventWidgetProvider.refresh(context)
            withContext(Dispatchers.Main) { finish() }
        }
    }

    private fun delete() {
        val event = loadedEvent ?: return
        val context = this
        lifecycleScope.launch(Dispatchers.IO) {
            AlarmScheduler.cancel(context, event)
            dao.delete(event)
            NextEventWidgetProvider.refresh(context)
            withContext(Dispatchers.Main) { finish() }
        }
    }

    companion object {
        const val EXTRA_EVENT_ID = "extra_event_id"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_SUBJECT = "extra_subject"
        const val EXTRA_IS_EXAM = "extra_is_exam"
    }
}
