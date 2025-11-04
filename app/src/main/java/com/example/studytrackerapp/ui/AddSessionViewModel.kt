package com.example.studytrackerapp.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.studytrackerapp.data.StudyRepository
import com.example.studytrackerapp.data.local.StudySession
import com.example.studytrackerapp.data.remote.SubjectDto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate

class AddSessionViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = StudyRepository(app.applicationContext)

    private val _subjects = MutableStateFlow<List<SubjectDto>>(emptyList())
    val subjects: StateFlow<List<SubjectDto>> = _subjects.asStateFlow()

    init {
        viewModelScope.launch {
            try {
                repo.refreshSubjects()
                _subjects.value = repo.getSubjects()
            } catch (e: Exception) {
                // Handle error silently or expose error state if needed
            }
        }
    }

    suspend fun saveSession(
        subjectName: String,
        date: LocalDate,
        durationMinutes: Int,
        focusLevel: Int,
        notes: String?
    ) {
        // Find matching subject from cache, or use "0" as default ID
        val subject = _subjects.value.find { it.name.equals(subjectName, ignoreCase = true) }
        val subjectId = subject?.id ?: "0"

        val session = StudySession(
            subjectId = subjectId,
            subjectName = subjectName,
            dateEpochDay = date.toEpochDay(),
            durationMinutes = durationMinutes,
            focusLevel = focusLevel,
            notes = notes
        )

        repo.addSession(session)
    }
}
