package com.example.studytrackerapp.ui

import android.app.DatePickerDialog
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.studytrackerapp.databinding.ActivityAddSessionBinding
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class AddSessionActivity : AppCompatActivity() {

    private lateinit var b: ActivityAddSessionBinding
    private val vm: AddSessionViewModel by viewModels()
    private var selectedDate: LocalDate = LocalDate.now()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityAddSessionBinding.inflate(layoutInflater)
        setContentView(b.root)

        // Setup toolbar
        b.toolbar.setNavigationOnClickListener {
            finish()
        }

        // Setup date picker
        b.etDate.setText(selectedDate.format(DateTimeFormatter.ISO_LOCAL_DATE))
        b.etDate.setOnClickListener {
            showDatePicker()
        }

        // Observe subjects from ViewModel
        lifecycleScope.launch {
            vm.subjects.collect { subjects ->
                val subjectNames = subjects.map { it.name }
                val adapter = ArrayAdapter(
                    this@AddSessionActivity,
                    android.R.layout.simple_dropdown_item_1line,
                    subjectNames
                )
                b.etSubject.setAdapter(adapter)
            }
        }

        // Save button
        b.btnSave.setOnClickListener {
            saveSession()
        }
    }

    private fun showDatePicker() {
        val picker = DatePickerDialog(
            this,
            { _, year, month, dayOfMonth ->
                selectedDate = LocalDate.of(year, month + 1, dayOfMonth)
                b.etDate.setText(selectedDate.format(DateTimeFormatter.ISO_LOCAL_DATE))
            },
            selectedDate.year,
            selectedDate.monthValue - 1,
            selectedDate.dayOfMonth
        )
        picker.show()
    }

    private fun saveSession() {
        // Get form values
        val subjectName = b.etSubject.text.toString().trim()
        val durationStr = b.etDuration.text.toString().trim()
        val focusLevel = b.ratingFocusLevel.rating.toInt()
        val notes = b.etNotes.text.toString().trim()

        // Validate
        var isValid = true

        if (subjectName.isEmpty()) {
            b.subjectInputLayout.error = "Subject is required"
            isValid = false
        } else {
            b.subjectInputLayout.error = null
        }

        if (durationStr.isEmpty()) {
            b.durationInputLayout.error = "Duration is required"
            isValid = false
        } else {
            val duration = durationStr.toIntOrNull()
            if (duration == null || duration <= 0) {
                b.durationInputLayout.error = "Duration must be greater than 0"
                isValid = false
            } else {
                b.durationInputLayout.error = null
            }
        }

        if (focusLevel == 0) {
            Toast.makeText(this, "Please select a focus level", Toast.LENGTH_SHORT).show()
            isValid = false
        }

        if (!isValid) return

        // Save session
        val duration = durationStr.toInt()
        lifecycleScope.launch {
            try {
                vm.saveSession(
                    subjectName = subjectName,
                    date = selectedDate,
                    durationMinutes = duration,
                    focusLevel = focusLevel,
                    notes = notes.ifEmpty { null }
                )
                Toast.makeText(this@AddSessionActivity, "Session saved!", Toast.LENGTH_SHORT).show()
                finish()
            } catch (e: Exception) {
                Toast.makeText(this@AddSessionActivity, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
