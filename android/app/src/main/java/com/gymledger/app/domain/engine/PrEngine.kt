package com.gymledger.app.domain.engine

import com.gymledger.app.domain.calc.GymCalculators
import com.gymledger.app.domain.model.DomainResult
import com.gymledger.app.domain.model.PersonalRecord
import com.gymledger.app.domain.model.RecordType
import com.gymledger.app.domain.model.SessionStatus
import com.gymledger.app.domain.model.SetStatus
import com.gymledger.app.domain.model.SetType
import com.gymledger.app.domain.model.WorkoutSession
import com.gymledger.app.domain.model.WorkoutSet
import java.util.UUID

object PrEngine {

    /**
     * Evaluates PRs for a single exercise inside a single completed session against existing PRs.
     * Strictly excludes WARMUP, SKIPPED, PENDING, and zero weight/rep entries.
     */
    fun evaluateNewPrsForExercise(
        exerciseId: String,
        sessionId: String,
        achievedAt: Long,
        sessionSets: List<WorkoutSet>,
        existingPrs: List<PersonalRecord>
    ): List<PersonalRecord> {
        val eligible = sessionSets.filter {
            it.status == SetStatus.COMPLETED &&
                it.setType == SetType.WORKING &&
                it.weightKg > 0.0 &&
                it.reps > 0
        }
        if (eligible.isEmpty()) return emptyList()

        val newPrs = mutableListOf<PersonalRecord>()

        // 1. MAX_WEIGHT
        val existingMaxWeight = existingPrs
            .filter { it.recordType == RecordType.MAX_WEIGHT }
            .maxByOrNull { it.value }?.value ?: 0.0
        val bestWeightSet = eligible.maxByOrNull { it.weightKg }!!
        if (bestWeightSet.weightKg > existingMaxWeight + 1e-6) {
            newPrs.add(
                PersonalRecord(
                    id = deterministicPrId(exerciseId, RecordType.MAX_WEIGHT, 0.0),
                    exerciseId = exerciseId,
                    recordType = RecordType.MAX_WEIGHT,
                    value = GymCalculators.round2(bestWeightSet.weightKg),
                    referenceWeightKg = 0.0,
                    achievedAt = achievedAt,
                    sessionId = sessionId,
                    setId = bestWeightSet.id
                )
            )
        }

        // 2. MAX_REPS_AT_WEIGHT
        val byWeight = eligible.groupBy { GymCalculators.round2(it.weightKg) }
        for ((refWeight, setsAtWeight) in byWeight) {
            val bestRepSet = setsAtWeight.maxByOrNull { it.reps }!!
            val existingReps = existingPrs
                .filter {
                    it.recordType == RecordType.MAX_REPS_AT_WEIGHT &&
                        kotlin.math.abs(it.referenceWeightKg - refWeight) < 0.01
                }
                .maxByOrNull { it.value }?.value ?: 0.0
            if (bestRepSet.reps.toDouble() > existingReps + 1e-6) {
                newPrs.add(
                    PersonalRecord(
                        id = deterministicPrId(exerciseId, RecordType.MAX_REPS_AT_WEIGHT, refWeight),
                        exerciseId = exerciseId,
                        recordType = RecordType.MAX_REPS_AT_WEIGHT,
                        value = bestRepSet.reps.toDouble(),
                        referenceWeightKg = refWeight,
                        achievedAt = achievedAt,
                        sessionId = sessionId,
                        setId = bestRepSet.id
                    )
                )
            }
        }

        // 3. EST_1RM (only reps in 1..12 qualify per LLD §5.3 & §5.5)
        val e1rmCandidates = eligible.filter { it.reps in 1..12 }.mapNotNull { set ->
            val res = GymCalculators.calculateEpley1RM(set.weightKg, set.reps)
            if (res is DomainResult.Success) set to res.data.e1rm else null
        }
        val bestE1rmPair = e1rmCandidates.maxByOrNull { it.second }
        if (bestE1rmPair != null) {
            val existingE1rm = existingPrs
                .filter { it.recordType == RecordType.EST_1RM }
                .maxByOrNull { it.value }?.value ?: 0.0
            if (bestE1rmPair.second > existingE1rm + 1e-6) {
                newPrs.add(
                    PersonalRecord(
                        id = deterministicPrId(exerciseId, RecordType.EST_1RM, 0.0),
                        exerciseId = exerciseId,
                        recordType = RecordType.EST_1RM,
                        value = GymCalculators.round2(bestE1rmPair.second),
                        referenceWeightKg = 0.0,
                        achievedAt = achievedAt,
                        sessionId = sessionId,
                        setId = bestE1rmPair.first.id
                    )
                )
            }
        }

        // 4. MAX_VOLUME (total working volume for this exercise in this session)
        val sessionVol = GymCalculators.round2(eligible.sumOf { it.weightKg * it.reps })
        val existingMaxVol = existingPrs
            .filter { it.recordType == RecordType.MAX_VOLUME }
            .maxByOrNull { it.value }?.value ?: 0.0
        if (sessionVol > existingMaxVol + 1e-6) {
            newPrs.add(
                PersonalRecord(
                    id = deterministicPrId(exerciseId, RecordType.MAX_VOLUME, 0.0),
                    exerciseId = exerciseId,
                    recordType = RecordType.MAX_VOLUME,
                    value = sessionVol,
                    referenceWeightKg = 0.0,
                    achievedAt = achievedAt,
                    sessionId = sessionId,
                    setId = null
                )
            )
        }

        return newPrs
    }

    /**
     * Deterministic full replay recomputation for an exercise across all remaining completed sessions
     * ordered chronologically (startedAt ASC). Guarantees GTV-10.
     */
    fun recomputePrsForExercise(
        exerciseId: String,
        completedSessions: List<WorkoutSession>
    ): List<PersonalRecord> {
        val currentMap = mutableMapOf<String, PersonalRecord>()
        val ordered = completedSessions
            .filter { it.status == SessionStatus.COMPLETED }
            .sortedBy { it.startedAt }

        for (session in ordered) {
            val setsForExercise = session.exercises
                .filter { it.exerciseId == exerciseId }
                .flatMap { it.sets }
            if (setsForExercise.isEmpty()) continue

            val newOnes = evaluateNewPrsForExercise(
                exerciseId = exerciseId,
                sessionId = session.id,
                achievedAt = session.completedAt ?: session.startedAt,
                sessionSets = setsForExercise,
                existingPrs = currentMap.values.toList()
            )
            for (pr in newOnes) {
                currentMap[pr.id] = pr
            }
        }
        return currentMap.values.toList()
    }

    private fun deterministicPrId(exerciseId: String, type: RecordType, refWeightKg: Double): String {
        val key = "${exerciseId}_${type.name}_${GymCalculators.round2(refWeightKg)}"
        return UUID.nameUUIDFromBytes(key.toByteArray()).toString()
    }
}
