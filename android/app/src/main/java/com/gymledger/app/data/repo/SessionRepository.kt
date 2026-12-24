package com.gymledger.app.data.repo

import androidx.room.withTransaction
import com.gymledger.app.data.db.GymLedgerDatabase
import com.gymledger.app.data.db.PersonalRecordEntity
import com.gymledger.app.data.db.WorkoutExerciseEntity
import com.gymledger.app.data.db.WorkoutPlanExerciseEntity
import com.gymledger.app.data.db.WorkoutSessionEntity
import com.gymledger.app.data.db.WorkoutSetEntity
import com.gymledger.app.data.prefs.SettingsDataStore
import com.gymledger.app.domain.calc.GymCalculators
import com.gymledger.app.domain.engine.PrEngine
import com.gymledger.app.domain.engine.PriorExerciseSessionData
import com.gymledger.app.domain.model.DomainError
import com.gymledger.app.domain.model.DomainResult
import com.gymledger.app.domain.model.ExerciseSummary
import com.gymledger.app.domain.model.PersonalRecord
import com.gymledger.app.domain.model.RecordType
import com.gymledger.app.domain.model.SessionStatus
import com.gymledger.app.domain.model.SetStatus
import com.gymledger.app.domain.model.SetType
import com.gymledger.app.domain.model.UncompletedSetsAction
import com.gymledger.app.domain.model.WeightUnit
import com.gymledger.app.domain.model.WorkoutExercise
import com.gymledger.app.domain.model.WorkoutSession
import com.gymledger.app.domain.model.WorkoutSet
import com.gymledger.app.domain.model.WorkoutSummary
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.util.UUID
import kotlin.math.max

class SessionRepository(
    private val db: GymLedgerDatabase,
    private val settingsDataStore: SettingsDataStore,
    private val exerciseRepository: ExerciseRepository
) {
    private val sessionDao = db.sessionDao()
    private val planDao = db.planDao()
    private val prDao = db.personalRecordDao()

    val inProgressSessionFlow: Flow<WorkoutSession?> = combine(
        sessionDao.observeInProgressSession(),
        sessionDao.observeAllWorkoutExercises(),
        sessionDao.observeAllSets()
    ) { entity, allWeList, allSetsList ->
        entity?.let { s ->
            val weForSession = allWeList.filter { it.sessionId == s.id }.sortedBy { it.orderIndex }
            val setsByWe = allSetsList.groupBy { it.workoutExerciseId }
            s.toDomain(
                weForSession.map { we ->
                    we.toDomain(setsByWe[we.id].orEmpty().sortedBy { it.setNumber })
                }
            )
        }
    }

    val completedSessionsFlow: Flow<List<WorkoutSession>> = combine(
        sessionDao.observeCompletedSessions(),
        sessionDao.observeAllWorkoutExercises(),
        sessionDao.observeAllSets()
    ) { list, allWeList, allSetsList ->
        val allWe = allWeList.groupBy { it.sessionId }
        val allSets = allSetsList.groupBy { it.workoutExerciseId }
        list.map { s ->
            s.toDomain(
                allWe[s.id].orEmpty().sortedBy { it.orderIndex }.map { we ->
                    we.toDomain(allSets[we.id].orEmpty().sortedBy { it.setNumber })
                }
            )
        }
    }

    suspend fun getInProgressSession(): WorkoutSession? {
        return sessionDao.getInProgressSession()?.let { buildFullSession(it) }
    }

    suspend fun getSessionById(sessionId: String): WorkoutSession? {
        return sessionDao.getSessionById(sessionId)?.let { buildFullSession(it) }
    }

    suspend fun getAllCompletedSessions(): List<WorkoutSession> {
        val sessions = sessionDao.getCompletedSessions()
        val allWe = sessionDao.getAllWorkoutExercises().groupBy { it.sessionId }
        val allSets = sessionDao.getAllSets().groupBy { it.workoutExerciseId }
        return sessions.map { s ->
            s.toDomain(
                allWe[s.id].orEmpty().sortedBy { it.orderIndex }.map { we ->
                    we.toDomain(allSets[we.id].orEmpty().sortedBy { it.setNumber })
                }
            )
        }
    }

    /**
     * Enforces single IN_PROGRESS session invariant (LLD §6.1).
     */
    suspend fun startWorkout(planId: String?, customName: String = "Quick Workout"): DomainResult<WorkoutSession> {
        val existing = getInProgressSession()
        if (existing != null) {
            return DomainResult.Success(existing)
        }
        val settings = settingsDataStore.getSettings()
        val now = System.currentTimeMillis()
        val sessionId = UUID.randomUUID().toString()
        val plan = planId?.let { planDao.getPlanById(it) }
        val planExercises = planId?.let { planDao.getExercisesForPlan(it).sortedBy { pe -> pe.orderIndex } }.orEmpty()

        val workoutName = plan?.name ?: customName
        val sessionEntity = WorkoutSessionEntity(
            id = sessionId,
            planId = plan?.id,
            name = workoutName,
            status = SessionStatus.IN_PROGRESS.name,
            startedAt = now,
            completedAt = null,
            durationSec = 0,
            totalVolumeKg = 0.0,
            notes = null
        )

        db.withTransaction {
            sessionDao.upsertSession(sessionEntity)
            planExercises.forEachIndexed { idx, pe ->
                val weId = UUID.randomUUID().toString()
                sessionDao.upsertWorkoutExercise(
                    WorkoutExerciseEntity(
                        id = weId,
                        sessionId = sessionId,
                        exerciseId = pe.exerciseId,
                        orderIndex = idx,
                        notes = pe.notes
                    )
                )
                val priorSets = getLastCompletedWorkingSets(pe.exerciseId)
                val defaultUnit = settings.weightUnit
                val sets = (1..pe.targetSets).map { setNum ->
                    val prev = priorSets.getOrNull(setNum - 1) ?: priorSets.lastOrNull()
                    val weightKg = prev?.weightKg ?: pe.targetWeightKg ?: 0.0
                    val enteredWeight = when {
                        prev != null -> GymCalculators.displayWeight(prev.weightKg, prev.enteredWeight, prev.enteredUnit, defaultUnit)
                        pe.targetWeightKg != null -> GymCalculators.kgToUnit(pe.targetWeightKg, defaultUnit)
                        else -> 0.0
                    }
                    val reps = prev?.reps ?: pe.targetRepMin
                    WorkoutSetEntity(
                        id = UUID.randomUUID().toString(),
                        workoutExerciseId = weId,
                        setNumber = setNum,
                        setType = SetType.WORKING.name,
                        status = SetStatus.PENDING.name,
                        weightKg = weightKg,
                        enteredWeight = enteredWeight,
                        enteredUnit = defaultUnit.name,
                        reps = reps,
                        rpe = null,
                        rir = null,
                        completedAt = null
                    )
                }
                sessionDao.upsertSets(sets)
            }
        }
        return DomainResult.Success(buildFullSession(sessionEntity))
    }

    suspend fun getPriorSessionsForExercise(exerciseId: String, limit: Int = 3): List<PriorExerciseSessionData> {
        val completed = getAllCompletedSessions().sortedByDescending { it.completedAt ?: it.startedAt }
        return completed.mapNotNull { session ->
            val workingSets = session.exercises
                .filter { it.exerciseId == exerciseId }
                .flatMap { it.sets }
                .filter { it.status == SetStatus.COMPLETED && it.setType == SetType.WORKING && it.reps > 0 }
            if (workingSets.isEmpty()) null
            else PriorExerciseSessionData(
                sessionId = session.id,
                completedAtMs = session.completedAt ?: session.startedAt,
                workingSets = workingSets
            )
        }.take(limit)
    }

    suspend fun getLastCompletedWorkingSets(exerciseId: String): List<WorkoutSet> {
        return getPriorSessionsForExercise(exerciseId, limit = 1).firstOrNull()?.workingSets.orEmpty()
    }

    suspend fun upsertSet(set: WorkoutSet): DomainResult<WorkoutSet> {
        val err = GymCalculators.validateSetInput(set.weightKg, set.reps, set.rpe, set.rir)
        if (err != null) return DomainResult.Failure(err)
        val canonicalKg = GymCalculators.toCanonicalKg(set.enteredWeight, set.enteredUnit)
        val normalized = set.copy(
            weightKg = canonicalKg,
            completedAt = if (set.status == SetStatus.COMPLETED) (set.completedAt ?: System.currentTimeMillis()) else null
        )
        val existing = sessionDao.getSetById(normalized.id)
        if (existing != null) sessionDao.updateSet(normalized.toEntity())
        else sessionDao.upsertSet(normalized.toEntity())
        return DomainResult.Success(normalized)
    }

    suspend fun addSetToWorkoutExercise(workoutExerciseId: String): WorkoutSet {
        val existing = sessionDao.getSetsForWorkoutExercise(workoutExerciseId).sortedBy { it.setNumber }
        val settings = settingsDataStore.getSettings()
        val template = existing.lastOrNull()
        val nextNum = (template?.setNumber ?: 0) + 1
        val newSet = WorkoutSet(
            id = UUID.randomUUID().toString(),
            workoutExerciseId = workoutExerciseId,
            setNumber = nextNum,
            setType = SetType.WORKING,
            status = SetStatus.PENDING,
            weightKg = template?.weightKg ?: 0.0,
            enteredWeight = template?.enteredWeight ?: 0.0,
            enteredUnit = template?.let { runCatching { WeightUnit.valueOf(it.enteredUnit) }.getOrNull() } ?: settings.weightUnit,
            reps = template?.reps ?: 8
        )
        sessionDao.upsertSet(newSet.toEntity())
        return newSet
    }

    suspend fun deleteSet(setId: String) {
        val target = sessionDao.getSetById(setId) ?: return
        db.withTransaction {
            sessionDao.deleteSet(setId)
            val remaining = sessionDao.getSetsForWorkoutExercise(target.workoutExerciseId).sortedBy { it.setNumber }
            remaining.forEachIndexed { idx, s ->
                if (s.setNumber != idx + 1) {
                    sessionDao.updateSet(s.copy(setNumber = idx + 1))
                }
            }
        }
    }

    suspend fun restoreDeletedSet(set: WorkoutSet) {
        db.withTransaction {
            sessionDao.upsertSet(set.toEntity())
            val all = sessionDao.getSetsForWorkoutExercise(set.workoutExerciseId).sortedBy { it.setNumber }
            all.forEachIndexed { idx, s ->
                if (s.setNumber != idx + 1) {
                    sessionDao.updateSet(s.copy(setNumber = idx + 1))
                }
            }
        }
    }

    suspend fun addExerciseToSession(sessionId: String, exerciseId: String): WorkoutExercise {
        val existing = sessionDao.getExercisesForSession(sessionId)
        val settings = settingsDataStore.getSettings()
        val weId = UUID.randomUUID().toString()
        val we = WorkoutExerciseEntity(
            id = weId,
            sessionId = sessionId,
            exerciseId = exerciseId,
            orderIndex = existing.size,
            notes = null
        )
        val prev = getLastCompletedWorkingSets(exerciseId).firstOrNull()
        val exDef = exerciseRepository.getExerciseById(exerciseId)
        val firstSet = WorkoutSetEntity(
            id = UUID.randomUUID().toString(),
            workoutExerciseId = weId,
            setNumber = 1,
            setType = SetType.WORKING.name,
            status = SetStatus.PENDING.name,
            weightKg = prev?.weightKg ?: 0.0,
            enteredWeight = prev?.let {
                GymCalculators.displayWeight(it.weightKg, it.enteredWeight, it.enteredUnit, settings.weightUnit)
            } ?: 0.0,
            enteredUnit = settings.weightUnit.name,
            reps = prev?.reps ?: (exDef?.suggestedRepMin ?: 10),
            rpe = null,
            rir = null,
            completedAt = null
        )
        db.withTransaction {
            sessionDao.upsertWorkoutExercise(we)
            sessionDao.upsertSet(firstSet)
        }
        return we.toDomain(listOf(firstSet))
    }

    suspend fun removeExerciseFromSession(workoutExerciseId: String) {
        sessionDao.deleteWorkoutExercise(workoutExerciseId)
    }

    suspend fun swapExerciseInSession(
        sessionId: String,
        workoutExerciseId: String,
        newExerciseId: String,
        updatePlanTemplate: Boolean
    ) {
        val we = sessionDao.getWorkoutExerciseById(workoutExerciseId) ?: return
        val oldExerciseId = we.exerciseId
        db.withTransaction {
            sessionDao.updateWorkoutExercise(we.copy(exerciseId = newExerciseId))
            if (updatePlanTemplate) {
                val sess = sessionDao.getSessionById(sessionId)
                val planId = sess?.planId
                if (planId != null) {
                    val planExercises = planDao.getExercisesForPlan(planId)
                    val updated = planExercises.map { pe ->
                        if (pe.exerciseId == oldExerciseId) pe.copy(exerciseId = newExerciseId) else pe
                    }
                    planDao.upsertPlanExercises(updated)
                }
            }
        }
    }

    suspend fun updateSessionNotes(sessionId: String, notes: String) {
        val s = sessionDao.getSessionById(sessionId) ?: return
        sessionDao.updateSession(s.copy(notes = notes.trim().take(1000)))
    }

    suspend fun updateWorkoutExerciseNotes(workoutExerciseId: String, notes: String) {
        val we = sessionDao.getWorkoutExerciseById(workoutExerciseId) ?: return
        sessionDao.updateWorkoutExercise(we.copy(notes = notes.trim().take(500)))
    }

    suspend fun getRestDurationForExercise(sessionId: String, exerciseId: String): Int {
        val settings = settingsDataStore.getSettings()
        val session = sessionDao.getSessionById(sessionId)
        val planOverride = session?.planId?.let { pId ->
            planDao.getExercisesForPlan(pId).firstOrNull { it.exerciseId == exerciseId }?.restSecOverride
        }
        if (planOverride != null) return planOverride
        val exCustom = exerciseRepository.getExerciseById(exerciseId)?.customRestSec
        return exCustom ?: settings.defaultRestSec
    }

    suspend fun finishWorkout(
        sessionId: String,
        uncompletedAction: UncompletedSetsAction
    ): DomainResult<WorkoutSummary> {
        val rawSession = getSessionById(sessionId)
            ?: return DomainResult.Failure(DomainError.NotFound("WorkoutSession", sessionId))

        val completedCount = rawSession.exercises.sumOf { we ->
            we.sets.count { it.status == SetStatus.COMPLETED }
        }
        if (completedCount == 0) {
            return DomainResult.Failure(
                DomainError.ValidationError(
                    "sets",
                    "Complete at least one set to save this workout, or choose Abandon Workout."
                )
            )
        }

        val now = System.currentTimeMillis()
        val durationSec = max(0, ((now - rawSession.startedAt) / 1000L).toInt())

        val newPrs = mutableListOf<PersonalRecord>()
        lateinit var finalizedSession: WorkoutSession

        db.withTransaction {
            // Apply pending-set handling
            val updatedExercises = rawSession.exercises.map { we ->
                val keptSets = when (uncompletedAction) {
                    UncompletedSetsAction.DISCARD -> {
                        val toDelete = we.sets.filter { it.status == SetStatus.PENDING }
                        toDelete.forEach { sessionDao.deleteSet(it.id) }
                        we.sets.filter { it.status != SetStatus.PENDING }.mapIndexed { idx, s ->
                            val fixed = s.copy(setNumber = idx + 1)
                            sessionDao.updateSet(fixed.toEntity())
                            fixed
                        }
                    }
                    UncompletedSetsAction.MARK_SKIPPED -> {
                        we.sets.map { s ->
                            if (s.status == SetStatus.PENDING) {
                                val skipped = s.copy(status = SetStatus.SKIPPED)
                                sessionDao.updateSet(skipped.toEntity())
                                skipped
                            } else s
                        }
                    }
                }
                we.copy(sets = keptSets)
            }

            val allSets = updatedExercises.flatMap { it.sets }
            val volumeResult = GymCalculators.computeSessionVolume(allSets)

            val finishedEntity = WorkoutSessionEntity(
                id = rawSession.id,
                planId = rawSession.planId,
                name = rawSession.name,
                status = SessionStatus.COMPLETED.name,
                startedAt = rawSession.startedAt,
                completedAt = now,
                durationSec = durationSec,
                totalVolumeKg = volumeResult.totalVolumeKg,
                notes = rawSession.notes
            )
            sessionDao.updateSession(finishedEntity)

            finalizedSession = rawSession.copy(
                status = SessionStatus.COMPLETED,
                completedAt = now,
                durationSec = durationSec,
                totalVolumeKg = volumeResult.totalVolumeKg,
                exercises = updatedExercises
            )

            // Evaluate PRs incrementally per unique exercise
            val uniqueExerciseIds = updatedExercises.map { it.exerciseId }.distinct()
            for (exId in uniqueExerciseIds) {
                val existing = prDao.getPrsForExercise(exId).map { it.toDomain() }
                val exSets = updatedExercises.filter { it.exerciseId == exId }.flatMap { it.sets }
                val found = PrEngine.evaluateNewPrsForExercise(
                    exerciseId = exId,
                    sessionId = finalizedSession.id,
                    achievedAt = now,
                    sessionSets = exSets,
                    existingPrs = existing
                )
                if (found.isNotEmpty()) {
                    prDao.upsertPrs(found.map { it.toEntity() })
                    newPrs.addAll(found)
                }
            }
        }

        val summary = buildWorkoutSummary(finalizedSession, newPrs)
        return DomainResult.Success(summary)
    }

    suspend fun abandonSession(sessionId: String) {
        val s = sessionDao.getSessionById(sessionId) ?: return
        sessionDao.updateSession(s.copy(status = SessionStatus.ABANDONED.name))
    }

    /**
     * Edits a historical completed workout, recalculates totalVolumeKg, and deterministically
     * replays PRs for every affected exercise inside a single transaction (FR-036, GTV-10).
     */
    suspend fun editHistoricalSet(sessionId: String, updatedSet: WorkoutSet): DomainResult<WorkoutSummary> {
        val err = GymCalculators.validateSetInput(updatedSet.weightKg, updatedSet.reps, updatedSet.rpe, updatedSet.rir)
        if (err != null) return DomainResult.Failure(err)

        val canonicalKg = GymCalculators.toCanonicalKg(updatedSet.enteredWeight, updatedSet.enteredUnit)
        val normalized = updatedSet.copy(weightKg = canonicalKg)

        var affectedExerciseIds = emptyList<String>()
        db.withTransaction {
            sessionDao.updateSet(normalized.toEntity())
            val entity = sessionDao.getSessionById(sessionId) ?: return@withTransaction
            val full = buildFullSession(entity)
            val vol = GymCalculators.computeSessionVolume(full.exercises.flatMap { it.sets })
            sessionDao.updateSession(entity.copy(totalVolumeKg = vol.totalVolumeKg))
            affectedExerciseIds = full.exercises.map { it.exerciseId }.distinct()
            recomputePrsForExercisesLocked(affectedExerciseIds)
        }
        val refreshed = getSessionById(sessionId)
            ?: return DomainResult.Failure(DomainError.NotFound("WorkoutSession", sessionId))
        return DomainResult.Success(buildWorkoutSummary(refreshed, emptyList()))
    }

    suspend fun deleteSession(sessionId: String) {
        db.withTransaction {
            val exercises = sessionDao.getExercisesForSession(sessionId).map { it.exerciseId }.distinct()
            sessionDao.deleteSession(sessionId)
            recomputePrsForExercisesLocked(exercises)
        }
    }

    suspend fun recomputeAllPersonalRecords() {
        db.withTransaction {
            val allCompleted = getAllCompletedSessions()
            val allExerciseIds = allCompleted.flatMap { s -> s.exercises.map { it.exerciseId } }.distinct()
            prDao.deleteAllPrs()
            for (exId in allExerciseIds) {
                val recomputed = PrEngine.recomputePrsForExercise(exId, allCompleted)
                if (recomputed.isNotEmpty()) {
                    prDao.upsertPrs(recomputed.map { it.toEntity() })
                }
            }
        }
    }

    private suspend fun recomputePrsForExercisesLocked(exerciseIds: List<String>) {
        if (exerciseIds.isEmpty()) return
        val allCompleted = getAllCompletedSessions()
        for (exId in exerciseIds) {
            prDao.deletePrsForExercise(exId)
            val recomputed = PrEngine.recomputePrsForExercise(exId, allCompleted)
            if (recomputed.isNotEmpty()) {
                prDao.upsertPrs(recomputed.map { it.toEntity() })
            }
        }
    }

    suspend fun buildWorkoutSummary(
        session: WorkoutSession,
        newPrs: List<PersonalRecord>
    ): WorkoutSummary {
        val allExercises = exerciseRepository.getAllExercises().associateBy { it.id }
        val volCalc = GymCalculators.computeSessionVolume(session.exercises.flatMap { it.sets })
        val prsByExercise = newPrs.groupBy { it.exerciseId }

        val exSummaries = session.exercises.map { we ->
            val name = allExercises[we.exerciseId]?.name ?: we.exerciseId
            val workingCompleted = we.sets.filter {
                it.status == SetStatus.COMPLETED && it.setType == SetType.WORKING && it.reps > 0
            }
            val exVol = GymCalculators.computeSessionVolume(we.sets)
            val hasWeighted = workingCompleted.any { it.weightKg > 0.0 }
            ExerciseSummary(
                exerciseId = we.exerciseId,
                exerciseName = name,
                completedWorkingSets = workingCompleted,
                volumeKg = exVol.totalVolumeKg,
                isBodyweightOnly = workingCompleted.isNotEmpty() && !hasWeighted,
                excludedWarmupCount = exVol.warmupSetsCount,
                excludedSkippedCount = exVol.skippedSetsCount,
                newPrTypes = prsByExercise[we.exerciseId].orEmpty().map { it.recordType }
            )
        }

        val previousSamePlan = if (session.planId != null) {
            getAllCompletedSessions()
                .filter { it.planId == session.planId && it.id != session.id && it.startedAt < session.startedAt }
                .maxByOrNull { it.startedAt }
        } else null
        val delta = previousSamePlan?.let { GymCalculators.round2(volCalc.totalVolumeKg - it.totalVolumeKg) }

        return WorkoutSummary(
            session = session,
            totalVolumeKg = volCalc.totalVolumeKg,
            completedWorkingSets = volCalc.completedWorkingSets,
            totalWorkingReps = volCalc.totalWorkingReps,
            completedExercisesCount = exSummaries.count { it.completedWorkingSets.isNotEmpty() },
            exerciseSummaries = exSummaries,
            newPrs = newPrs,
            previousVolumeDeltaKg = delta
        )
    }

    private suspend fun buildFullSession(entity: WorkoutSessionEntity): WorkoutSession {
        val weList = sessionDao.getExercisesForSession(entity.id).sortedBy { it.orderIndex }
        val domainExercises = weList.map { we ->
            val sets = sessionDao.getSetsForWorkoutExercise(we.id).sortedBy { it.setNumber }
            we.toDomain(sets)
        }
        return entity.toDomain(domainExercises)
    }

    private fun WorkoutSessionEntity.toDomain(exercises: List<WorkoutExercise>): WorkoutSession =
        WorkoutSession(
            id = id,
            planId = planId,
            name = name,
            status = runCatching { SessionStatus.valueOf(status) }.getOrDefault(SessionStatus.IN_PROGRESS),
            startedAt = startedAt,
            completedAt = completedAt,
            durationSec = durationSec,
            totalVolumeKg = totalVolumeKg,
            notes = notes,
            exercises = exercises
        )

    private fun WorkoutExerciseEntity.toDomain(sets: List<WorkoutSetEntity>): WorkoutExercise =
        WorkoutExercise(
            id = id,
            sessionId = sessionId,
            exerciseId = exerciseId,
            orderIndex = orderIndex,
            notes = notes,
            sets = sets.map { it.toDomain() }
        )

    private fun WorkoutSetEntity.toDomain(): WorkoutSet = WorkoutSet(
        id = id,
        workoutExerciseId = workoutExerciseId,
        setNumber = setNumber,
        setType = runCatching { SetType.valueOf(setType) }.getOrDefault(SetType.WORKING),
        status = runCatching { SetStatus.valueOf(status) }.getOrDefault(SetStatus.PENDING),
        weightKg = weightKg,
        enteredWeight = enteredWeight,
        enteredUnit = runCatching { WeightUnit.valueOf(enteredUnit) }.getOrDefault(WeightUnit.KG),
        reps = reps,
        rpe = rpe,
        rir = rir,
        completedAt = completedAt
    )

    private fun WorkoutSet.toEntity(): WorkoutSetEntity = WorkoutSetEntity(
        id = id,
        workoutExerciseId = workoutExerciseId,
        setNumber = setNumber,
        setType = setType.name,
        status = status.name,
        weightKg = weightKg,
        enteredWeight = enteredWeight,
        enteredUnit = enteredUnit.name,
        reps = reps,
        rpe = rpe,
        rir = rir,
        completedAt = completedAt
    )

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

    private fun PersonalRecord.toEntity(): PersonalRecordEntity = PersonalRecordEntity(
        id = id,
        exerciseId = exerciseId,
        recordType = recordType.name,
        value = value,
        referenceWeightKg = referenceWeightKg,
        achievedAt = achievedAt,
        sessionId = sessionId,
        setId = setId
    )
}
