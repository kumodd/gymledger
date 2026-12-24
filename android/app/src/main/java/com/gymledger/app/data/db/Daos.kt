package com.gymledger.app.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface UserProfileDao {
    @Query("SELECT * FROM user_profile WHERE id = 'local_user' LIMIT 1")
    fun observeProfile(): Flow<UserProfileEntity?>

    @Query("SELECT * FROM user_profile WHERE id = 'local_user' LIMIT 1")
    suspend fun getProfile(): UserProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(profile: UserProfileEntity)

    @androidx.room.Update
    suspend fun update(profile: UserProfileEntity)

    @Query("DELETE FROM user_profile")
    suspend fun deleteAll()
}

@Dao
interface BodyMeasurementDao {
    @Query("SELECT * FROM body_measurements ORDER BY recorded_at DESC")
    fun observeAll(): Flow<List<BodyMeasurementEntity>>

    @Query("SELECT * FROM body_measurements ORDER BY recorded_at DESC")
    suspend fun getAll(): List<BodyMeasurementEntity>

    @Query("SELECT * FROM body_measurements WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): BodyMeasurementEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: BodyMeasurementEntity)

    @androidx.room.Update
    suspend fun update(entity: BodyMeasurementEntity)

    @Query("DELETE FROM body_measurements WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM body_measurements")
    suspend fun deleteAll()
}

@Dao
interface ExerciseDao {
    @Query("SELECT * FROM muscle_groups ORDER BY name ASC")
    suspend fun getAllMuscleGroups(): List<MuscleGroupEntity>

    @Query("SELECT * FROM muscle_groups ORDER BY name ASC")
    fun observeMuscleGroups(): Flow<List<MuscleGroupEntity>>

    @Query("SELECT * FROM equipment ORDER BY name ASC")
    suspend fun getAllEquipment(): List<EquipmentEntity>

    @Query("SELECT * FROM equipment ORDER BY name ASC")
    fun observeEquipment(): Flow<List<EquipmentEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMuscleGroups(items: List<MuscleGroupEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertEquipment(items: List<EquipmentEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertExercisesIgnore(items: List<ExerciseEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExercise(item: ExerciseEntity)

    @androidx.room.Update
    suspend fun updateExercise(item: ExerciseEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSecondaryMusclesIgnore(items: List<ExerciseSecondaryMuscleEntity>)

    @Query("DELETE FROM exercise_secondary_muscles WHERE exercise_id = :exerciseId")
    suspend fun deleteSecondaryMusclesFor(exerciseId: String)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAlternativesIgnore(items: List<ExerciseAlternativeEntity>)

    @Query("DELETE FROM exercise_alternatives WHERE exercise_id = :exerciseId")
    suspend fun deleteAlternativesFor(exerciseId: String)

    @Query("SELECT * FROM exercises ORDER BY name ASC")
    fun observeAllExercises(): Flow<List<ExerciseEntity>>

    @Query("SELECT * FROM exercises ORDER BY name ASC")
    suspend fun getAllExercises(): List<ExerciseEntity>

    @Query("SELECT * FROM exercises WHERE is_custom = 1")
    suspend fun getCustomExercises(): List<ExerciseEntity>

    @Query("SELECT * FROM exercises WHERE id = :id LIMIT 1")
    suspend fun getExerciseById(id: String): ExerciseEntity?

    @Query("SELECT * FROM exercise_secondary_muscles")
    suspend fun getAllSecondaryMuscles(): List<ExerciseSecondaryMuscleEntity>

    @Query("SELECT muscle_group_id FROM exercise_secondary_muscles WHERE exercise_id = :exerciseId")
    suspend fun getSecondaryMusclesFor(exerciseId: String): List<String>

    @Query("SELECT * FROM exercise_alternatives")
    suspend fun getAllAlternatives(): List<ExerciseAlternativeEntity>

    @Query("SELECT alternative_id FROM exercise_alternatives WHERE exercise_id = :exerciseId")
    suspend fun getAlternativesFor(exerciseId: String): List<String>

    @Query("UPDATE exercises SET is_archived = :archived WHERE id = :id")
    suspend fun setArchived(id: String, archived: Boolean)

    @Query("UPDATE exercises SET custom_rest_sec = :restSec WHERE id = :id")
    suspend fun updateCustomRestSec(id: String, restSec: Int?)

    @Query("SELECT * FROM exercise_notes")
    fun observeAllExerciseNotes(): Flow<List<ExerciseNoteEntity>>

    @Query("SELECT * FROM exercise_notes")
    suspend fun getAllExerciseNotes(): List<ExerciseNoteEntity>

    @Query("SELECT * FROM exercise_notes WHERE exercise_id = :exerciseId LIMIT 1")
    suspend fun getNoteForExercise(exerciseId: String): ExerciseNoteEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNote(note: ExerciseNoteEntity)

    @Query("DELETE FROM exercise_notes WHERE exercise_id = :exerciseId")
    suspend fun deleteNoteForExercise(exerciseId: String)

    @Query("DELETE FROM exercise_notes")
    suspend fun deleteAllNotes()

    @Query("DELETE FROM exercises WHERE is_custom = 1")
    suspend fun deleteAllCustomExercises()
}

@Dao
interface PlanDao {
    @Query("SELECT * FROM workout_plans WHERE is_archived = 0 ORDER BY updated_at DESC")
    fun observeActivePlans(): Flow<List<WorkoutPlanEntity>>

    @Query("SELECT * FROM workout_plans WHERE is_archived = 0 ORDER BY updated_at DESC")
    suspend fun getActivePlans(): List<WorkoutPlanEntity>

    @Query("SELECT * FROM workout_plans WHERE id = :id LIMIT 1")
    suspend fun getPlanById(id: String): WorkoutPlanEntity?

    @Query("SELECT COUNT(*) FROM workout_plans WHERE is_archived = 0")
    suspend fun countActivePlans(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlan(plan: WorkoutPlanEntity)

    @androidx.room.Update
    suspend fun updatePlan(plan: WorkoutPlanEntity)

    @Query("DELETE FROM workout_plans WHERE id = :id")
    suspend fun deletePlan(id: String)

    @Query("SELECT * FROM workout_plan_exercises ORDER BY plan_id, order_index ASC")
    fun observeAllPlanExercises(): Flow<List<WorkoutPlanExerciseEntity>>

    @Query("SELECT * FROM workout_plan_exercises WHERE plan_id = :planId ORDER BY order_index ASC")
    suspend fun getExercisesForPlan(planId: String): List<WorkoutPlanExerciseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlanExercises(items: List<WorkoutPlanExerciseEntity>)

    @Query("DELETE FROM workout_plan_exercises WHERE plan_id = :planId")
    suspend fun deleteExercisesForPlan(planId: String)

    @Query("SELECT * FROM workout_schedules WHERE is_active = 1")
    fun observeActiveSchedules(): Flow<List<WorkoutScheduleEntity>>

    @Query("SELECT * FROM workout_schedules")
    suspend fun getAllSchedules(): List<WorkoutScheduleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSchedules(items: List<WorkoutScheduleEntity>)

    @Query("DELETE FROM workout_schedules WHERE schedule_mode = :mode")
    suspend fun deleteSchedulesByMode(mode: String)

    @Query("DELETE FROM workout_schedules WHERE plan_id = :planId")
    suspend fun deleteSchedulesForPlan(planId: String)

    @Query("DELETE FROM workout_schedules")
    suspend fun deleteAllSchedules()

    @Query("DELETE FROM workout_plans")
    suspend fun deleteAllPlans()
}

@Dao
interface SessionDao {
    @Query("SELECT * FROM workout_sessions WHERE status = 'IN_PROGRESS' ORDER BY started_at DESC LIMIT 1")
    fun observeInProgressSession(): Flow<WorkoutSessionEntity?>

    @Query("SELECT * FROM workout_sessions WHERE status = 'IN_PROGRESS' ORDER BY started_at DESC LIMIT 1")
    suspend fun getInProgressSession(): WorkoutSessionEntity?

    @Query("SELECT * FROM workout_sessions WHERE status = 'COMPLETED' ORDER BY started_at DESC")
    fun observeCompletedSessions(): Flow<List<WorkoutSessionEntity>>

    @Query("SELECT * FROM workout_sessions WHERE status = 'COMPLETED' ORDER BY started_at DESC")
    suspend fun getCompletedSessions(): List<WorkoutSessionEntity>

    @Query("SELECT * FROM workout_sessions WHERE id = :id LIMIT 1")
    suspend fun getSessionById(id: String): WorkoutSessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSession(session: WorkoutSessionEntity)

    @androidx.room.Update
    suspend fun updateSession(session: WorkoutSessionEntity)

    @Query("DELETE FROM workout_sessions WHERE id = :id")
    suspend fun deleteSession(id: String)

    @Query("SELECT * FROM workout_exercises WHERE session_id = :sessionId ORDER BY order_index ASC")
    suspend fun getExercisesForSession(sessionId: String): List<WorkoutExerciseEntity>

    @Query("SELECT * FROM workout_exercises ORDER BY session_id, order_index ASC")
    fun observeAllWorkoutExercises(): Flow<List<WorkoutExerciseEntity>>

    @Query("SELECT * FROM workout_exercises ORDER BY session_id, order_index ASC")
    suspend fun getAllWorkoutExercises(): List<WorkoutExerciseEntity>

    @Query("SELECT * FROM workout_exercises WHERE id = :id LIMIT 1")
    suspend fun getWorkoutExerciseById(id: String): WorkoutExerciseEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWorkoutExercise(item: WorkoutExerciseEntity)

    @androidx.room.Update
    suspend fun updateWorkoutExercise(item: WorkoutExerciseEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWorkoutExercises(items: List<WorkoutExerciseEntity>)

    @Query("DELETE FROM workout_exercises WHERE id = :id")
    suspend fun deleteWorkoutExercise(id: String)

    @Query("SELECT * FROM workout_sets WHERE workout_exercise_id = :workoutExerciseId ORDER BY set_number ASC")
    suspend fun getSetsForWorkoutExercise(workoutExerciseId: String): List<WorkoutSetEntity>

    @Query("SELECT * FROM workout_sets ORDER BY workout_exercise_id, set_number ASC")
    fun observeAllSets(): Flow<List<WorkoutSetEntity>>

    @Query("SELECT * FROM workout_sets ORDER BY workout_exercise_id, set_number ASC")
    suspend fun getAllSets(): List<WorkoutSetEntity>

    @Query("SELECT * FROM workout_sets WHERE id = :setId LIMIT 1")
    suspend fun getSetById(setId: String): WorkoutSetEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSet(set: WorkoutSetEntity)

    @androidx.room.Update
    suspend fun updateSet(set: WorkoutSetEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSets(sets: List<WorkoutSetEntity>)

    @Query("DELETE FROM workout_sets WHERE id = :setId")
    suspend fun deleteSet(setId: String)

    @Query("DELETE FROM workout_sessions")
    suspend fun deleteAllSessions()
}

@Dao
interface PersonalRecordDao {
    @Query("SELECT * FROM personal_records ORDER BY achieved_at DESC")
    fun observeAllPrs(): Flow<List<PersonalRecordEntity>>

    @Query("SELECT * FROM personal_records ORDER BY achieved_at DESC")
    suspend fun getAllPrs(): List<PersonalRecordEntity>

    @Query("SELECT * FROM personal_records WHERE exercise_id = :exerciseId")
    suspend fun getPrsForExercise(exerciseId: String): List<PersonalRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPrs(items: List<PersonalRecordEntity>)

    @Query("DELETE FROM personal_records WHERE exercise_id = :exerciseId")
    suspend fun deletePrsForExercise(exerciseId: String)

    @Query("DELETE FROM personal_records")
    suspend fun deleteAllPrs()
}
