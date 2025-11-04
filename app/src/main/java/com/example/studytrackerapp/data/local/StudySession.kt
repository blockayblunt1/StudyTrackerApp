package com.example.studytrackerapp.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "study_sessions")
data class StudySession(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subjectId: String,            // matches the API subject id
    val subjectName: String,          // denormalize for quick display
    val dateEpochDay: Long,           // LocalDate.toEpochDay()
    val durationMinutes: Int,         // e.g., 45
    val focusLevel: Int,              // 1..5
    val notes: String? = null         // optional reflection/notes
)
