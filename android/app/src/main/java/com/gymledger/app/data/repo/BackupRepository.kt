package com.gymledger.app.data.repo

import android.content.Context
import androidx.room.withTransaction
import com.gymledger.app.data.db.DatabaseSeeder
import com.gymledger.app.data.db.ExerciseAlternativeEntity
import com.gymledger.app.data.db.ExerciseEntity
import com.gymledger.app.data.db.ExerciseNoteEntity
import com.gymledger.app.data.db.ExerciseSecondaryMuscleEntity
import com.gymledger.app.data.db.GymLedgerDatabase
import com.gymledger.app.data.db.UserProfileEntity
import com.gymledger.app.data.repo.BodyTrackingRepository.Companion.toEntity
import com.gymledger.app.data.db.WorkoutExerciseEntity
import com.gymledger.app.data.db.WorkoutPlanEntity
import com.gymledger.app.data.db.WorkoutPlanExerciseEntity
import com.gymledger.app.data.db.WorkoutScheduleEntity
import com.gymledger.app.data.db.WorkoutSessionEntity
import com.gymledger.app.data.db.WorkoutSetEntity
import com.gymledger.app.data.prefs.SettingsDataStore
import com.gymledger.app.domain.engine.BackupPayloadV1
import com.gymledger.app.domain.engine.BackupPreview
import com.gymledger.app.domain.engine.BackupSerializer
import com.gymledger.app.domain.model.DomainError
import com.gymledger.app.domain.model.DomainResult
import com.gymledger.app.domain.model.ExerciseNote
import com.gymledger.app.domain.model.ExperienceLevel
import com.gymledger.app.domain.model.ImportMode
import com.gymledger.app.domain.model.TrainingGoal
import com.gymledger.app.domain.model.UserProfile
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class BackupRepository(
    private val context: Context,
    private val db: GymLedgerDatabase,
    private val settingsDataStore: SettingsDataStore,
    private val exerciseRepository: ExerciseRepository,
    private val planRepository: PlanRepository,
    private val sessionRepository: SessionRepository,
    private val bodyTrackingRepository: BodyTrackingRepository
) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun exportJsonBackupString(): String {
        val profileEntity = db.userProfileDao().getProfile()
        val profile = profileEntity?.let {
            UserProfile(
                id = it.id,
                displayName = it.displayName,
                experienceLevel = runCatching { ExperienceLevel.valueOf(it.experienceLevel) }.getOrDefault(ExperienceLevel.BEGINNER),
                primaryGoal = runCatching { TrainingGoal.valueOf(it.primaryGoal) }.getOrDefault(TrainingGoal.GENERAL),
                weeklyTargetDays = it.weeklyTargetDays,
                onboardingCompleted = it.onboardingCompleted,
                createdAt = it.createdAt,
                age = it.age,
                heightCm = it.heightCm,
                targetWeightKg = it.targetWeightKg
            )
        } ?: UserProfile()

        val settings = settingsDataStore.getSettings()
        val customExercises = exerciseRepository.getAllExercises().filter { it.isCustom }
        val plans = planRepository.getAllActivePlans()
        val schedules = planRepository.getAllSchedules()
        val sessions = sessionRepository.getAllCompletedSessions()
        val notes = db.exerciseDao().getAllExerciseNotes().map {
            ExerciseNote(it.id, it.exerciseId, it.content, it.updatedAt)
        }
        val bodyMeasurements = bodyTrackingRepository.getAllMeasurements()

        val payload = BackupPayloadV1(
            profile = profile,
            settings = settings,
            customExercises = customExercises,
            workoutPlans = plans,
            workoutSchedules = schedules,
            workoutSessions = sessions,
            exerciseNotes = notes,
            bodyMeasurements = bodyMeasurements
        )
        val jsonString = BackupSerializer.serializeBackup(payload)
        settingsDataStore.setLastBackupAt(System.currentTimeMillis())
        return jsonString
    }

    suspend fun exportCsvString(): String {
        val sessions = sessionRepository.getAllCompletedSessions()
        val exercisesById = exerciseRepository.getAllExercises().associateBy { it.id }
        val musclesById = exerciseRepository.getMuscleGroups().associate { it.id to it.name }
        val equipmentById = exerciseRepository.getEquipment().associate { it.id to it.name }
        return BackupSerializer.exportSessionsToCsv(sessions, exercisesById, musclesById, equipmentById)
    }

    suspend fun exportBodyMeasurementsCsvString(): String {
        return BackupSerializer.exportBodyMeasurementsToCsv(bodyTrackingRepository.getAllMeasurements())
    }

    fun validateImportJson(rawJson: String): DomainResult<BackupPreview> {
        return BackupSerializer.parseAndValidate(rawJson)
    }

    suspend fun executeImport(preview: BackupPreview, mode: ImportMode): DomainResult<Unit> {
        return try {
            val p = preview.backup.payload
            db.withTransaction {
                if (mode == ImportMode.REPLACE) {
                    db.personalRecordDao().deleteAllPrs()
                    db.sessionDao().deleteAllSessions()
                    db.planDao().deleteAllSchedules()
                    db.planDao().deleteAllPlans()
                    db.exerciseDao().deleteAllNotes()
                    db.exerciseDao().deleteAllCustomExercises()
                    db.bodyMeasurementDao().deleteAll()
                }

                // Restore profile on REPLACE or if missing
                if (mode == ImportMode.REPLACE || db.userProfileDao().getProfile() == null) {
                    db.userProfileDao().upsert(
                        UserProfileEntity(
                            id = "local_user",
                            displayName = p.profile.displayName,
                            experienceLevel = p.profile.experienceLevel.name,
                            primaryGoal = p.profile.primaryGoal.name,
                            weeklyTargetDays = p.profile.weeklyTargetDays.coerceIn(1, 7),
                            onboardingCompleted = p.profile.onboardingCompleted,
                            createdAt = p.profile.createdAt,
                            age = p.profile.age,
                            heightCm = p.profile.heightCm,
                            targetWeightKg = p.profile.targetWeightKg
                        )
                    )
                }

                // Custom exercises
                val existingExIds = db.exerciseDao().getAllExercises().map { it.id }.toSet()
                for (ex in p.customExercises) {
                    if (mode == ImportMode.REPLACE || ex.id !in existingExIds) {
                        db.exerciseDao().upsertExercise(
                            ExerciseEntity(
                                id = ex.id,
                                name = ex.name,
                                category = ex.category.name,
                                primaryMuscleId = ex.primaryMuscleId,
                                equipmentId = ex.equipmentId,
                                exerciseType = ex.exerciseType.name,
                                startingPosition = ex.startingPosition,
                                executionStepsJson = json.encodeToString(ex.executionSteps),
                                commonMistakesJson = json.encodeToString(ex.commonMistakes),
                                suggestedRepMin = ex.suggestedRepMin,
                                suggestedRepMax = ex.suggestedRepMax,
                                isCustom = true,
                                isArchived = ex.isArchived,
                                customRestSec = ex.customRestSec
                            )
                        )
                        if (ex.secondaryMuscleIds.isNotEmpty()) {
                            db.exerciseDao().insertSecondaryMusclesIgnore(
                                ex.secondaryMuscleIds.map { ExerciseSecondaryMuscleEntity(ex.id, it) }
                            )
                        }
                        if (ex.alternativeIds.isNotEmpty()) {
                            val validIds = existingExIds + p.customExercises.map { it.id }
                            db.exerciseDao().insertAlternativesIgnore(
                                ex.alternativeIds.filter { it in validIds }
                                    .map { ExerciseAlternativeEntity(ex.id, it) }
                            )
                        }
                    }
                }

                // Plans
                val existingPlanIds = db.planDao().getActivePlans().map { it.id }.toSet()
                for (plan in p.workoutPlans) {
                    if (mode == ImportMode.REPLACE || plan.id !in existingPlanIds) {
                        db.planDao().upsertPlan(
                            WorkoutPlanEntity(
                                id = plan.id,
                                name = plan.name,
                                splitType = plan.splitType.name,
                                notes = plan.notes,
                                isArchived = plan.isArchived,
                                createdAt = plan.createdAt,
                                updatedAt = plan.updatedAt
                            )
                        )
                        db.planDao().deleteExercisesForPlan(plan.id)
                        db.planDao().upsertPlanExercises(
                            plan.exercises.mapIndexed { idx, pe ->
                                WorkoutPlanExerciseEntity(
                                    id = pe.id,
                                    planId = plan.id,
                                    exerciseId = pe.exerciseId,
                                    orderIndex = idx,
                                    targetSets = pe.targetSets,
                                    targetRepMin = pe.targetRepMin,
                                    targetRepMax = pe.targetRepMax,
                                    targetWeightKg = pe.targetWeightKg,
                                    restSecOverride = pe.restSecOverride,
                                    notes = pe.notes
                                )
                            }
                        )
                    }
                }

                // Schedules
                val existingSchedIds = db.planDao().getAllSchedules().map { it.id }.toSet()
                val importedScheds = p.workoutSchedules
                    .filter { mode == ImportMode.REPLACE || it.id !in existingSchedIds }
                    .map { s ->
                        WorkoutScheduleEntity(
                            id = s.id,
                            planId = s.planId,
                            scheduleMode = s.scheduleMode.name,
                            dayOfWeek = s.dayOfWeek,
                            rotationOrder = s.rotationOrder,
                            isActive = s.isActive
                        )
                    }
                if (importedScheds.isNotEmpty()) db.planDao().upsertSchedules(importedScheds)

                // Completed sessions
                val existingSessIds = db.sessionDao().getCompletedSessions().map { it.id }.toSet()
                for (sess in p.workoutSessions) {
                    if (mode == ImportMode.REPLACE || sess.id !in existingSessIds) {
                        val validPlanId = sess.planId?.takeIf { db.planDao().getPlanById(it) != null }
                        db.sessionDao().upsertSession(
                            WorkoutSessionEntity(
                                id = sess.id,
                                planId = validPlanId,
                                name = sess.name,
                                status = sess.status.name,
                                startedAt = sess.startedAt,
                                completedAt = sess.completedAt,
                                durationSec = sess.durationSec,
                                totalVolumeKg = sess.totalVolumeKg,
                                notes = sess.notes
                            )
                        )
                        for (we in sess.exercises) {
                            db.sessionDao().upsertWorkoutExercise(
                                WorkoutExerciseEntity(
                                    id = we.id,
                                    sessionId = sess.id,
                                    exerciseId = we.exerciseId,
                                    orderIndex = we.orderIndex,
                                    notes = we.notes
                                )
                            )
                            db.sessionDao().upsertSets(
                                we.sets.map { st ->
                                    WorkoutSetEntity(
                                        id = st.id,
                                        workoutExerciseId = we.id,
                                        setNumber = st.setNumber,
                                        setType = st.setType.name,
                                        status = st.status.name,
                                        weightKg = st.weightKg,
                                        enteredWeight = st.enteredWeight,
                                        enteredUnit = st.enteredUnit.name,
                                        reps = st.reps,
                                        rpe = st.rpe,
                                        rir = st.rir,
                                        completedAt = st.completedAt
                                    )
                                }
                            )
                        }
                    }
                }

                // Exercise Notes (keep newer updatedAt on merge)
                for (note in p.exerciseNotes) {
                    val existing = db.exerciseDao().getNoteForExercise(note.exerciseId)
                    if (mode == ImportMode.REPLACE || existing == null || note.updatedAt > existing.updatedAt) {
                        db.exerciseDao().upsertNote(
                            ExerciseNoteEntity(
                                id = note.id,
                                exerciseId = note.exerciseId,
                                content = note.content,
                                updatedAt = note.updatedAt
                            )
                        )
                    }
                }

                // Body Measurements
                val existingBmIds = db.bodyMeasurementDao().getAll().map { it.id }.toSet()
                for (bm in p.bodyMeasurements) {
                    if (mode == ImportMode.REPLACE || bm.id !in existingBmIds) {
                        db.bodyMeasurementDao().insert(bm.toEntity())
                    }
                }
            }

            if (mode == ImportMode.REPLACE) {
                settingsDataStore.updateSettings(p.settings)
            }
            sessionRepository.recomputeAllPersonalRecords()
            DomainResult.Success(Unit)
        } catch (e: Exception) {
            DomainResult.Failure(DomainError.StorageError("Import failed safely: ${e.message ?: "unknown error"}"))
        }
    }

    /**
     * Complete local data erasure (FR-055, SEC-007).
     * Clears all user tables + DataStore and keeps seeded library ready for fresh onboarding.
     */
    suspend fun resetAllLocalData() {
        db.withTransaction {
            db.personalRecordDao().deleteAllPrs()
            db.sessionDao().deleteAllSessions()
            db.planDao().deleteAllSchedules()
            db.planDao().deleteAllPlans()
            db.exerciseDao().deleteAllNotes()
            db.exerciseDao().deleteAllCustomExercises()
            db.bodyMeasurementDao().deleteAll()
            db.userProfileDao().deleteAll()
        }
        settingsDataStore.clearAll()
        DatabaseSeeder.seedIfNeeded(context, db)
        settingsDataStore.setSeedVersion(DatabaseSeeder.CURRENT_SEED_VERSION)
    }
}
