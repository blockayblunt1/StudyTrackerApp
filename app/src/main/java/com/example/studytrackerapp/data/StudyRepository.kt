package com.example.studytrackerapp.data

import android.content.Context
import com.example.studytrackerapp.data.local.AppDatabase
import com.example.studytrackerapp.data.local.StudySession
import com.example.studytrackerapp.data.remote.SubjectDto
import com.example.studytrackerapp.data.remote.SubjectService
import com.example.studytrackerapp.di.NetworkModule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.temporal.WeekFields
import java.util.Locale

data class SessionItemUi(
    val id: Long,
    val subjectName: String,
    val subjectIconUrl: String?,
    val dateDisplay: String,
    val durationDisplay: String,
    val focusLevel: Int,
    val notes: String?
)

data class SummaryUi(
    val totalMinutesThisWeek: Int,
    val mostStudiedSubjectThisWeek: String?,
    val averageFocusThisWeek: Double
)

data class SubjectChartData(
    val subjectName: String,
    val totalMinutes: Int,
    val percentage: Float
)

data class StudyRecommendation(
    val title: String,
    val message: String,
    val type: RecommendationType
)

enum class RecommendationType {
    ENCOURAGEMENT,
    WARNING,
    INSIGHT,
    SUGGESTION
}

class StudyRepository(context: Context) {

    private val db = AppDatabase.get(context)
    private val service: SubjectService = NetworkModule.subjectService()

    // in-memory subject icon cache: id -> (name, iconUrl)
    private val subjectCache = MutableStateFlow<Map<String, SubjectDto>>(emptyMap())

    fun observeSessionsUi(): Flow<List<SessionItemUi>> =
        combine(db.sessionDao().observeAll(), subjectCache) { sessions, cache ->
            sessions.map { s ->
                val dto = cache[s.subjectId]
                SessionItemUi(
                    id = s.id,
                    subjectName = s.subjectName,
                    subjectIconUrl = dto?.iconUrl,
                    dateDisplay = LocalDate.ofEpochDay(s.dateEpochDay).toString(),
                    durationDisplay = "${s.durationMinutes} minutes",
                    focusLevel = s.focusLevel,
                    notes = s.notes
                )
            }
        }

    fun observeWeeklySummary(): Flow<SummaryUi> =
        combine(db.sessionDao().observeAll(), subjectCache) { sessions, _ ->
            val (start, end) = currentWeekRange()
            val thisWeek = sessions.filter {
                val d = LocalDate.ofEpochDay(it.dateEpochDay)
                !d.isBefore(start) && !d.isAfter(end)
            }

            val total = thisWeek.sumOf { it.durationMinutes }
            val avgFocus = if (thisWeek.isNotEmpty()) thisWeek.map { it.focusLevel }.average() else 0.0

            val mostStudied = thisWeek
                .groupBy { it.subjectName }
                .maxByOrNull { (_, list) -> list.sumOf { it.durationMinutes } }
                ?.key

            SummaryUi(
                totalMinutesThisWeek = total,
                mostStudiedSubjectThisWeek = mostStudied,
                averageFocusThisWeek = if (avgFocus.isNaN()) 0.0 else avgFocus
            )
        }

    suspend fun refreshSubjects() = withContext(Dispatchers.IO) {
        val subjects = service.getSubjects()
        subjectCache.value = subjects.associateBy { it.id }
    }

    fun getSubjects(): List<SubjectDto> = subjectCache.value.values.toList()

    suspend fun addSession(session: StudySession) = withContext(Dispatchers.IO) {
        db.sessionDao().insert(session)
    }

    fun observeRecommendations(): Flow<List<StudyRecommendation>> =
        db.sessionDao().observeAll().map { sessions ->
            val recommendations = mutableListOf<StudyRecommendation>()
            val today = LocalDate.now()
            val sevenDaysAgo = today.minusDays(6)

            // Filter recent sessions
            val recentSessions = sessions.filter {
                val date = LocalDate.ofEpochDay(it.dateEpochDay)
                !date.isBefore(sevenDaysAgo) && !date.isAfter(today)
            }

            if (recentSessions.isEmpty()) {
                recommendations.add(
                    StudyRecommendation(
                        "🎯 Start Your Journey",
                        "No study sessions recorded yet. Add your first session to start tracking your progress!",
                        RecommendationType.SUGGESTION
                    )
                )
                return@map recommendations
            }

            // 1. Analyze focus levels
            val avgFocus = recentSessions.map { it.focusLevel }.average()
            val lowFocusSessions = recentSessions.filter { it.focusLevel <= 2 }
            
            if (lowFocusSessions.size >= 3) {
                val subjects = lowFocusSessions.groupBy { it.subjectName }
                    .maxByOrNull { it.value.size }?.key
                recommendations.add(
                    StudyRecommendation(
                        "⚠️ Low Focus Alert",
                        "You've had ${lowFocusSessions.size} low-focus sessions recently${subjects?.let { ", especially in $it" } ?: ""}. Try shorter study blocks with breaks!",
                        RecommendationType.WARNING
                    )
                )
            } else if (avgFocus >= 4.0) {
                recommendations.add(
                    StudyRecommendation(
                        "🌟 Excellent Focus!",
                        "Your average focus level is ${"%.1f".format(avgFocus)}/5. You're maintaining great concentration!",
                        RecommendationType.ENCOURAGEMENT
                    )
                )
            }

            // 2. Find neglected subjects (from API but not studied)
            val studiedSubjects = recentSessions.map { it.subjectName }.toSet()
            val allSubjects = subjectCache.value.values.map { it.name }.toSet()
            val neglectedSubjects = allSubjects - studiedSubjects
            
            if (neglectedSubjects.isNotEmpty() && neglectedSubjects.size <= 3) {
                recommendations.add(
                    StudyRecommendation(
                        "📚 Don't Forget",
                        "You haven't studied ${neglectedSubjects.joinToString(", ")} recently. Consider reviewing these subjects!",
                        RecommendationType.SUGGESTION
                    )
                )
            }

            // 3. Study streak detection
            val datesStudied = recentSessions.map { LocalDate.ofEpochDay(it.dateEpochDay) }.distinct().sorted()
            var currentStreak = 0
            var maxStreak = 0
            var streakCount = 1

            for (i in 1 until datesStudied.size) {
                if (datesStudied[i].minusDays(1) == datesStudied[i - 1]) {
                    streakCount++
                } else {
                    maxStreak = maxOf(maxStreak, streakCount)
                    streakCount = 1
                }
            }
            maxStreak = maxOf(maxStreak, streakCount)

            if (datesStudied.contains(today)) {
                currentStreak = 1
                var checkDate = today.minusDays(1)
                while (datesStudied.contains(checkDate)) {
                    currentStreak++
                    checkDate = checkDate.minusDays(1)
                }
            }

            if (currentStreak >= 3) {
                recommendations.add(
                    StudyRecommendation(
                        "🔥 ${currentStreak}-Day Streak!",
                        "Amazing! You've studied for $currentStreak consecutive days. Keep the momentum going!",
                        RecommendationType.ENCOURAGEMENT
                    )
                )
            } else if (maxStreak >= 3 && currentStreak == 0 && !datesStudied.contains(today)) {
                recommendations.add(
                    StudyRecommendation(
                        "⏰ Break Your Streak?",
                        "You had a $maxStreak-day streak! Study today to start a new streak.",
                        RecommendationType.SUGGESTION
                    )
                )
            }

            // 4. Subject balance insight
            val subjectTime = recentSessions.groupBy { it.subjectName }
                .mapValues { it.value.sumOf { s -> s.durationMinutes } }
            val mostStudied = subjectTime.maxByOrNull { it.value }
            val leastStudied = subjectTime.minByOrNull { it.value }

            if (subjectTime.size >= 2 && mostStudied != null && leastStudied != null) {
                val ratio = mostStudied.value.toFloat() / leastStudied.value
                if (ratio >= 3) {
                    recommendations.add(
                        StudyRecommendation(
                            "⚖️ Balance Your Studies",
                            "${mostStudied.key} has ${mostStudied.value}min vs ${leastStudied.key} with ${leastStudied.value}min. Try to balance your time!",
                            RecommendationType.INSIGHT
                        )
                    )
                }
            }

            // 5. Total time insight
            val totalMinutes = recentSessions.sumOf { it.durationMinutes }
            if (totalMinutes >= 300) { // 5+ hours
                recommendations.add(
                    StudyRecommendation(
                        "💪 Impressive Work!",
                        "You've studied ${totalMinutes / 60}h ${totalMinutes % 60}m this week. Your dedication is outstanding!",
                        RecommendationType.ENCOURAGEMENT
                    )
                )
            } else if (totalMinutes < 60) {
                recommendations.add(
                    StudyRecommendation(
                        "🎓 Room to Grow",
                        "Only ${totalMinutes}min studied this week. Try to increase your study time gradually!",
                        RecommendationType.SUGGESTION
                    )
                )
            }

            recommendations.take(3) // Return top 3 recommendations
        }

    fun observePieChartData(): Flow<List<SubjectChartData>> =
        db.sessionDao().observeAll().map { sessions ->
            // Filter sessions from last 7 calendar days
            val today = LocalDate.now()
            val sevenDaysAgo = today.minusDays(6) // 7 days including today
            
            val recentSessions = sessions.filter {
                val sessionDate = LocalDate.ofEpochDay(it.dateEpochDay)
                !sessionDate.isBefore(sevenDaysAgo) && !sessionDate.isAfter(today)
            }

            // Aggregate by subject
            val totalMinutes = recentSessions.sumOf { it.durationMinutes }
            if (totalMinutes == 0) return@map emptyList()

            recentSessions
                .groupBy { it.subjectName }
                .map { (subject, sessionList) ->
                    val minutes = sessionList.sumOf { it.durationMinutes }
                    val percentage = (minutes.toFloat() / totalMinutes) * 100f
                    SubjectChartData(subject, minutes, percentage)
                }
                .sortedByDescending { it.totalMinutes }
        }

    private fun currentWeekRange(): Pair<LocalDate, LocalDate> {
        val today = LocalDate.now()
        val wf = WeekFields.of(Locale.getDefault())
        val start = today.with(wf.dayOfWeek(), 1)  // Monday start
        val end = start.plusDays(6)
        return start to end
    }
}
