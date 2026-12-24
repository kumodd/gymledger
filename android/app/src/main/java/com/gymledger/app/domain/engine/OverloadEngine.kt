package com.gymledger.app.domain.engine

import com.gymledger.app.domain.calc.GymCalculators
import com.gymledger.app.domain.model.ExerciseType
import com.gymledger.app.domain.model.OverloadSuggestion
import com.gymledger.app.domain.model.OverloadSuggestionType
import com.gymledger.app.domain.model.SetStatus
import com.gymledger.app.domain.model.SetType
import com.gymledger.app.domain.model.WeightUnit
import com.gymledger.app.domain.model.WorkoutSet
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class PriorExerciseSessionData(
    val sessionId: String,
    val completedAtMs: Long,
    val workingSets: List<WorkoutSet>
)

object OverloadEngine {
    const val MAX_GAP_DAYS = 21L
    const val DAY_MS = 86_400_000L

    /**
     * Evaluates transparent, rule-based progressive overload suggestion (LLD §5.6, GTV-07, GTV-08).
     */
    fun evaluate(
        overloadHintsEnabled: Boolean,
        exerciseType: ExerciseType,
        targetRepMin: Int,
        targetRepMax: Int,
        displayUnit: WeightUnit,
        priorSessionsNewestFirst: List<PriorExerciseSessionData>,
        nowMs: Long = System.currentTimeMillis()
    ): OverloadSuggestion? {
        if (!overloadHintsEnabled) return null
        if (exerciseType == ExerciseType.CARDIO || exerciseType == ExerciseType.ISOMETRIC) return null

        // Filter to sessions that have at least one valid COMPLETED WORKING set
        val validSessions = priorSessionsNewestFirst.mapNotNull { session ->
            val validSets = session.workingSets.filter {
                it.status == SetStatus.COMPLETED && it.setType == SetType.WORKING && it.reps > 0
            }
            if (validSets.isEmpty()) null else session.copy(workingSets = validSets)
        }.take(3)

        if (validSessions.isEmpty()) return null

        val last = validSessions.first()
        // Guardrail: Suppress if gap > 21 days (return-from-break safety)
        if (nowMs - last.completedAtMs > MAX_GAP_DAYS * DAY_MS) {
            return null
        }

        val lastWeightKg = last.workingSets.maxOf { it.weightKg }
        val lastWeightDisplay = GymCalculators.kgToUnit(lastWeightKg, displayUnit)
        val unitLabel = if (displayUnit == WeightUnit.KG) "kg" else "lb"
        val dateLabel = SimpleDateFormat("MMM d", Locale.US).format(Date(last.completedAtMs))

        // Rule 1: Weight Increment — ALL working sets in last session met targetRepMax
        val allMetCeiling = last.workingSets.all { it.reps >= targetRepMax }
        if (allMetCeiling && lastWeightKg > 0.0) {
            val isCompound = exerciseType == ExerciseType.COMPOUND
            val incDisplay = if (displayUnit == WeightUnit.KG) {
                if (isCompound) 2.5 else 1.25
            } else {
                if (isCompound) 5.0 else 2.5
            }
            val newDisplay = GymCalculators.round2(lastWeightDisplay + incDisplay)
            val newWeightKg = GymCalculators.toCanonicalKg(newDisplay, displayUnit)
            val repsSummary = last.workingSets.joinToString("/") { it.reps.toString() }
            return OverloadSuggestion(
                type = OverloadSuggestionType.SUGGEST_WEIGHT_INCREASE,
                suggestedWeightKg = newWeightKg,
                suggestedDisplayWeight = newDisplay,
                displayUnit = displayUnit,
                targetRepMin = targetRepMin,
                targetRepMax = targetRepMax,
                title = "Try ${GymCalculators.formatWeight(newDisplay)} $unitLabel × $targetRepMin–$targetRepMax",
                reason = "Based on hitting ${last.workingSets.size} sets ($repsSummary reps) at ${GymCalculators.formatWeight(lastWeightDisplay)} $unitLabel on $dateLabel."
            )
        }

        // Rule 2: Plateau Observation — 3 prior sessions with identical max weight & total reps
        if (validSessions.size == 3) {
            val maxWeights = validSessions.map { s -> GymCalculators.round2(s.workingSets.maxOf { it.weightKg }) }
            val totalReps = validSessions.map { s -> s.workingSets.sumOf { it.reps } }
            if (maxWeights.distinct().size == 1 && totalReps.distinct().size == 1) {
                return OverloadSuggestion(
                    type = OverloadSuggestionType.OBSERVE_PLATEAU,
                    suggestedWeightKg = lastWeightKg,
                    suggestedDisplayWeight = lastWeightDisplay,
                    displayUnit = displayUnit,
                    targetRepMin = targetRepMin,
                    targetRepMax = targetRepMax,
                    title = "Performance steady across last 3 sessions",
                    reason = "Max weight and total reps remained unchanged over your last 3 sessions. Consider reviewing rest, rep target, or exercise variation."
                )
            }
        }

        // Rule 3: Rep Progression — at least 1 set below targetRepMax
        val lowestReps = last.workingSets.minOf { it.reps }
        if (lowestReps < targetRepMax) {
            val setsDesc = last.workingSets.joinToString(", ") { it.reps.toString() }
            return OverloadSuggestion(
                type = OverloadSuggestionType.SUGGEST_REP_INCREASE,
                suggestedWeightKg = lastWeightKg,
                suggestedDisplayWeight = lastWeightDisplay,
                displayUnit = displayUnit,
                targetRepMin = targetRepMin,
                targetRepMax = targetRepMax,
                title = "Aim for +1 rep at ${GymCalculators.formatWeight(lastWeightDisplay)} $unitLabel",
                reason = "Based on logging $setsDesc reps on $dateLabel (target ceiling: $targetRepMax). Keep the same weight and try ${lowestReps + 1} reps on your lowest set."
            )
        }

        return null
    }
}
