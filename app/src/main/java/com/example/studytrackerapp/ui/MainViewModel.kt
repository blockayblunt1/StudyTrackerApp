package com.example.studytrackerapp.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.studytrackerapp.data.SessionItemUi
import com.example.studytrackerapp.data.StudyRecommendation
import com.example.studytrackerapp.data.StudyRepository
import com.example.studytrackerapp.data.SubjectChartData
import com.example.studytrackerapp.data.SummaryUi
import com.example.studytrackerapp.data.remote.SubjectDto
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate

data class HomeUiState(
    val summary: SummaryUi? = null,
    val sessions: List<SessionItemUi> = emptyList(),
    val loading: Boolean = false,
    val error: String? = null
)

data class FilterState(
    val selectedSubject: String? = null,
    val dateFrom: LocalDate? = null,
    val dateTo: LocalDate? = null,
    val focusMin: Int? = null,
    val focusMax: Int? = null,
    val notesSearch: String? = null
)

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = StudyRepository(app.applicationContext)

    private val _loading = MutableStateFlow(false)
    private val _error = MutableStateFlow<String?>(null)
    private val _filterState = MutableStateFlow(FilterState())

    val filterState: StateFlow<FilterState> = _filterState.asStateFlow()
    val subjects = MutableStateFlow<List<SubjectDto>>(emptyList())
    val chartData: StateFlow<List<SubjectChartData>> = repo.observePieChartData()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val recommendations: StateFlow<List<StudyRecommendation>> = repo.observeRecommendations()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val uiState: StateFlow<HomeUiState> =
        combine(
            repo.observeWeeklySummary(),
            repo.observeSessionsUi(),
            _loading,
            _error,
            _filterState
        ) { summary, sessions, loading, error, filter ->
            val filteredSessions = applyFilters(sessions, filter)
            HomeUiState(summary, filteredSessions, loading, error)
        }.stateIn(viewModelScope, SharingStarted.Eagerly, HomeUiState(loading = true))

    init {
        // fetch subject icons on start
        viewModelScope.launch {
            try {
                _loading.value = true
                repo.refreshSubjects()
                subjects.value = repo.getSubjects()
            } catch (e: Exception) {
                _error.value = e.message
            } finally {
                _loading.value = false
            }
        }
    }

    fun setSubjectFilter(subject: String?) {
        _filterState.value = _filterState.value.copy(selectedSubject = subject)
    }

    fun setDateFromFilter(date: LocalDate?) {
        _filterState.value = _filterState.value.copy(dateFrom = date)
    }

    fun setDateToFilter(date: LocalDate?) {
        _filterState.value = _filterState.value.copy(dateTo = date)
    }

    fun setFocusRangeFilter(min: Int?, max: Int?) {
        _filterState.value = _filterState.value.copy(focusMin = min, focusMax = max)
    }

    fun setNotesSearchFilter(search: String?) {
        _filterState.value = _filterState.value.copy(notesSearch = search)
    }

    fun clearFilters() {
        _filterState.value = FilterState()
    }

    private fun applyFilters(
        sessions: List<SessionItemUi>,
        filter: FilterState
    ): List<SessionItemUi> {
        return sessions.filter { session ->
            // Subject filter
            val subjectMatch = filter.selectedSubject?.let {
                if (it == "All") true else session.subjectName.equals(it, ignoreCase = true)
            } ?: true

            // Date range filter
            val dateMatch = try {
                val sessionDate = LocalDate.parse(session.dateDisplay)
                val fromMatch = filter.dateFrom?.let { !sessionDate.isBefore(it) } ?: true
                val toMatch = filter.dateTo?.let { !sessionDate.isAfter(it) } ?: true
                fromMatch && toMatch
            } catch (e: Exception) {
                true
            }

            // Focus level range filter
            val focusMatch = (
                (filter.focusMin?.let { session.focusLevel >= it } ?: true) &&
                (filter.focusMax?.let { session.focusLevel <= it } ?: true)
            )

            // Notes search filter
            val notesMatch = filter.notesSearch?.let { searchText ->
                session.notes?.contains(searchText, ignoreCase = true) ?: false
            } ?: true

            subjectMatch && dateMatch && focusMatch && notesMatch
        }
    }
}
