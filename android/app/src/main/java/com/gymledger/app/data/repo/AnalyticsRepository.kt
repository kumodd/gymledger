package com.gymledger.app.data.repo

import com.gymledger.app.data.db.GymLedgerDatabase
import com.gymledger.app.data.db.PersonalRecordEntity
import com.gymledger.app.domain.calc.GymCalculators
import com.gymledger.app.domain.model.DomainResult
import com.gymledger.app.domain.model.Exercise
import com.gymledger.app.domain.model.PersonalRecord
import com.gymledger.app.domain.model.RecordType
import com.gymledger.app.domain.model.SetStatus
import com.gymledger.app.domain.model.SetType
import com.gymledger.app.domain.model.WorkoutSession
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

data class ProgressionPoint(
    val epochMs: Long,
    val label: String,
    val maxWeightKg: Double,
    val est1rmKg: Double,
    val volumeKg: Double
)

data class VolumeTrendPoint(
    val label: String,
    val volumeKg: Double,
    val sessionsCount: Int
)

data class MuscleGroupVolumeItem(
    val categoryName: String,
    val effectiveSets: Double
)

class AnalyticsRepository(private val db: GymLedgerDatabase) {
    private val prDao = db.personalRecordDao()

    val allPrsFlow: Flow<List<PersonalRecord>> = prDao.observeAllPrs().map { list ->
        list.map { it.toDomain() }
    }

    suspend fun getAllPrs(): List<PersonalRecord> = prDao.getAllPrs().map { it.toDomain() }

    fun buildExerciseProgression(
        exerciseId: String,
        completedSessions: List<WorkoutSession>
    ): List<ProgressionPoint> {
        val formatter = java.text.SimpleDateFormat("MMM d", java.util.Locale.US)
        return completedSessions
            .sortedBy { it.startedAt }
            .mapNotNull { session ->
                val working = session.exercises
                    .filter { it.exerciseId == exerciseId }
                    .flatMap { it.sets }
                    .filter {
                        it.status == SetStatus.COMPLETED &&
                            it.setType == SetType.WORKING &&
                            it.weightKg > 0.0 &&
                            it.reps > 0
                    }
                if (working.isEmpty()) null
                else {
                    val maxW = working.maxOf { it.weightKg }
                    val bestE1rm = working.filter { it.reps in 1..12 }.mapNotNull { s ->
                        val r = GymCalculators.calculateEpley1RM(s.weightKg, s.reps)
                        if (r is DomainResult.Success) r.data.e1rm else null
                    }.maxOrNull() ?: maxW
                    val vol = GymCalculators.round2(working.sumOf { it.weightKg * it.reps })
                    ProgressionPoint(
                        epochMs = session.startedAt,
                        label = formatter.format(java.util.Date(session.startedAt)),
                        maxWeightKg = GymCalculators.round2(maxW),
                        est1rmKg = GymCalculators.round2(bestE1rm),
                        volumeKg = vol
                    )
                }
            }
    }

    fun buildWeeklyVolumeTrend(
        completedSessions: List<WorkoutSession>,
        weeksCount: Int = 6,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<VolumeTrendPoint> {
        val today = LocalDate.now(zoneId)
        val currentWeekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val formatter = java.time.format.DateTimeFormatter.ofPattern("MMM d")
        return (weeksCount - 1 downTo 0).map { weeksAgo ->
            val start = currentWeekStart.minusWeeks(weeksAgo.toLong())
            val end = start.plusDays(6)
            val matching = completedSessions.filter { s ->
                val d = Instant.ofEpochMilli(s.completedAt ?: s.startedAt).atZone(zoneId).toLocalDate()
                !d.isBefore(start) && !d.isAfter(end)
            }
            VolumeTrendPoint(
                label = start.format(formatter),
                volumeKg = GymCalculators.round2(matching.sumOf { it.totalVolumeKg }),
                sessionsCount = matching.size
            )
        }
    }

    fun buildWeeklyMuscleDistribution(
        completedSessions: List<WorkoutSession>,
        exercisesById: Map<String, Exercise>,
        muscleCategoriesById: Map<String, String>,
        includeSecondaryHalfCredit: Boolean,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<MuscleGroupVolumeItem> {
        val weekStart = LocalDate.now(zoneId).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val counts = mutableMapOf<String, Double>()

        val thisWeek = completedSessions.filter { s ->
            val d = Instant.ofEpochMilli(s.completedAt ?: s.startedAt).atZone(zoneId).toLocalDate()
            !d.isBefore(weekStart)
        }

        for (session in thisWeek) {
            for (we in session.exercises) {
                val ex = exercisesById[we.exerciseId] ?: continue
                val workingCount = we.sets.count {
                    it.status == SetStatus.COMPLETED && it.setType == SetType.WORKING && it.reps > 0
                }
                if (workingCount == 0) continue

                val primCat = ex.category.displayName
                counts[primCat] = (counts[primCat] ?: 0.0) + workingCount.toDouble()

                if (includeSecondaryHalfCredit) {
                    val secCats = ex.secondaryMuscleIds
                        .mapNotNull { muscleCategoriesById[it] }
                        .distinct()
                        .filter { it != primCat }
                    for (cat in secCats) {
                        counts[cat] = (counts[cat] ?: 0.0) + workingCount * 0.5
                    }
                }
            }
        }
        return counts.entries
            .map { MuscleGroupVolumeItem(it.key, GymCalculators.round2(it.value)) }
            .sortedByDescending { it.effectiveSets }
    }

    private fun PersonalRecordEntity.toDomain(): PersonalRecord = PersonalRecord(
        id = id,
        exerciseId = exerciseId,
        recordType = runCatching { RecordType.valueOf(recordType) }.getOrDefault(RecordType.MAX_WEIGHT),
        value = value,
        referenceWeightKg = referenceWeightKg,
        achievedAt = achievedAt,
        sessionId = sessionId,
        setId = setId
    )
}
