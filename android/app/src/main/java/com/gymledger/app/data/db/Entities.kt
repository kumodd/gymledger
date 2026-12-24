package com.gymledger.app.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey val id: String = "local_user",
    @ColumnInfo(name = "display_name") val displayName: String?,
    @ColumnInfo(name = "experience_level") val experienceLevel: String,
    @ColumnInfo(name = "primary_goal") val primaryGoal: String,
    @ColumnInfo(name = "weekly_target_days") val weeklyTargetDays: Int,
    @ColumnInfo(name = "onboarding_completed") val onboardingCompleted: Boolean = false,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "age") val age: Int? = null,
    @ColumnInfo(name = "height_cm") val heightCm: Double? = null,
    @ColumnInfo(name = "target_weight_kg") val targetWeightKg: Double? = null
)

@Entity(
    tableName = "body_measurements",
    indices = [Index(value = ["recorded_at"])]
)
data class BodyMeasurementEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "recorded_at") val recordedAt: Long,
    @ColumnInfo(name = "weight_kg") val weightKg: Double?,
    @ColumnInfo(name = "entered_weight") val enteredWeight: Double?,
    @ColumnInfo(name = "entered_unit") val enteredUnit: String,
    @ColumnInfo(name = "height_cm") val heightCm: Double?,
    @ColumnInfo(name = "body_fat_pct") val bodyFatPct: Double?,
    @ColumnInfo(name = "chest_cm") val chestCm: Double?,
    @ColumnInfo(name = "waist_cm") val waistCm: Double?,
    @ColumnInfo(name = "hips_cm") val hipsCm: Double?,
    @ColumnInfo(name = "arms_cm") val armsCm: Double?,
    @ColumnInfo(name = "thighs_cm") val thighsCm: Double?,
    val notes: String?
)

@Entity(
    tableName = "muscle_groups",
    indices = [Index(value = ["name"], unique = true)]
)
data class MuscleGroupEntity(
    @PrimaryKey val id: String,
    val name: String,
    val category: String
)

@Entity(
    tableName = "equipment",
    indices = [Index(value = ["name"], unique = true)]
)
data class EquipmentEntity(
    @PrimaryKey val id: String,
    val name: String
)

@Entity(
    tableName = "exercises",
    foreignKeys = [
        ForeignKey(entity = MuscleGroupEntity::class, parentColumns = ["id"], childColumns = ["primary_muscle_id"]),
        ForeignKey(entity = EquipmentEntity::class, parentColumns = ["id"], childColumns = ["equipment_id"])
    ],
    indices = [
        Index(value = ["name"]),
        Index(value = ["primary_muscle_id", "equipment_id", "exercise_type"]),
        Index(value = ["equipment_id"]),
        Index(value = ["category"])
    ]
)
data class ExerciseEntity(
    @PrimaryKey val id: String,
    val name: String,
    val category: String,
    @ColumnInfo(name = "primary_muscle_id") val primaryMuscleId: String,
    @ColumnInfo(name = "equipment_id") val equipmentId: String,
    @ColumnInfo(name = "exercise_type") val exerciseType: String,
    @ColumnInfo(name = "starting_position") val startingPosition: String?,
    @ColumnInfo(name = "execution_steps_json") val executionStepsJson: String,
    @ColumnInfo(name = "common_mistakes_json") val commonMistakesJson: String,
    @ColumnInfo(name = "suggested_rep_min") val suggestedRepMin: Int?,
    @ColumnInfo(name = "suggested_rep_max") val suggestedRepMax: Int?,
    @ColumnInfo(name = "is_custom") val isCustom: Boolean = false,
    @ColumnInfo(name = "is_archived") val isArchived: Boolean = false,
    @ColumnInfo(name = "custom_rest_sec") val customRestSec: Int? = null
)

@Entity(
    tableName = "exercise_secondary_muscles",
    primaryKeys = ["exercise_id", "muscle_group_id"],
    foreignKeys = [
        ForeignKey(
            entity = ExerciseEntity::class,
            parentColumns = ["id"],
            childColumns = ["exercise_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = MuscleGroupEntity::class,
            parentColumns = ["id"],
            childColumns = ["muscle_group_id"]
        )
    ],
    indices = [Index("muscle_group_id")]
)
data class ExerciseSecondaryMuscleEntity(
    @ColumnInfo(name = "exercise_id") val exerciseId: String,
    @ColumnInfo(name = "muscle_group_id") val muscleGroupId: String
)

@Entity(
    tableName = "exercise_alternatives",
    primaryKeys = ["exercise_id", "alternative_id"],
    foreignKeys = [
        ForeignKey(
            entity = ExerciseEntity::class,
            parentColumns = ["id"],
            childColumns = ["exercise_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ExerciseEntity::class,
            parentColumns = ["id"],
            childColumns = ["alternative_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("alternative_id")]
)
data class ExerciseAlternativeEntity(
    @ColumnInfo(name = "exercise_id") val exerciseId: String,
    @ColumnInfo(name = "alternative_id") val alternativeId: String
)

@Entity(
    tableName = "workout_plans",
    indices = [Index(value = ["is_archived", "updated_at"])]
)
data class WorkoutPlanEntity(
    @PrimaryKey val id: String,
    val name: String,
    @ColumnInfo(name = "split_type") val splitType: String,
    val notes: String?,
    @ColumnInfo(name = "is_archived") val isArchived: Boolean = false,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long
)

@Entity(
    tableName = "workout_plan_exercises",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutPlanEntity::class,
            parentColumns = ["id"],
            childColumns = ["plan_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ExerciseEntity::class,
            parentColumns = ["id"],
            childColumns = ["exercise_id"]
        )
    ],
    indices = [Index(value = ["plan_id", "order_index"]), Index("exercise_id")]
)
data class WorkoutPlanExerciseEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "plan_id") val planId: String,
    @ColumnInfo(name = "exercise_id") val exerciseId: String,
    @ColumnInfo(name = "order_index") val orderIndex: Int,
    @ColumnInfo(name = "target_sets") val targetSets: Int,
    @ColumnInfo(name = "target_rep_min") val targetRepMin: Int,
    @ColumnInfo(name = "target_rep_max") val targetRepMax: Int,
    @ColumnInfo(name = "target_weight_kg") val targetWeightKg: Double?,
    @ColumnInfo(name = "rest_sec_override") val restSecOverride: Int?,
    val notes: String?
)

@Entity(
    tableName = "workout_schedules",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutPlanEntity::class,
            parentColumns = ["id"],
            childColumns = ["plan_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["schedule_mode", "day_of_week"]),
        Index(value = ["schedule_mode", "rotation_order"]),
        Index("plan_id")
    ]
)
data class WorkoutScheduleEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "plan_id") val planId: String,
    @ColumnInfo(name = "schedule_mode") val scheduleMode: String,
    @ColumnInfo(name = "day_of_week") val dayOfWeek: Int?,
    @ColumnInfo(name = "rotation_order") val rotationOrder: Int?,
    @ColumnInfo(name = "is_active") val isActive: Boolean = true
)

@Entity(
    tableName = "workout_sessions",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutPlanEntity::class,
            parentColumns = ["id"],
            childColumns = ["plan_id"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["status"]),
        Index(value = ["started_at"]),
        Index(value = ["plan_id", "started_at"])
    ]
)
data class WorkoutSessionEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "plan_id") val planId: String?,
    val name: String,
    val status: String,
    @ColumnInfo(name = "started_at") val startedAt: Long,
    @ColumnInfo(name = "completed_at") val completedAt: Long?,
    @ColumnInfo(name = "duration_sec") val durationSec: Int = 0,
    @ColumnInfo(name = "total_volume_kg") val totalVolumeKg: Double = 0.0,
    val notes: String?
)

@Entity(
    tableName = "workout_exercises",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["session_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ExerciseEntity::class,
            parentColumns = ["id"],
            childColumns = ["exercise_id"]
        )
    ],
    indices = [Index(value = ["session_id", "order_index"]), Index("exercise_id")]
)
data class WorkoutExerciseEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "session_id") val sessionId: String,
    @ColumnInfo(name = "exercise_id") val exerciseId: String,
    @ColumnInfo(name = "order_index") val orderIndex: Int,
    val notes: String?
)

@Entity(
    tableName = "workout_sets",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutExerciseEntity::class,
            parentColumns = ["id"],
            childColumns = ["workout_exercise_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["workout_exercise_id", "set_number"]), Index("status")]
)
data class WorkoutSetEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "workout_exercise_id") val workoutExerciseId: String,
    @ColumnInfo(name = "set_number") val setNumber: Int,
    @ColumnInfo(name = "set_type") val setType: String,
    val status: String,
    @ColumnInfo(name = "weight_kg") val weightKg: Double,
    @ColumnInfo(name = "entered_weight") val enteredWeight: Double,
    @ColumnInfo(name = "entered_unit") val enteredUnit: String,
    val reps: Int,
    val rpe: Double?,
    val rir: Int?,
    @ColumnInfo(name = "completed_at") val completedAt: Long?
)

@Entity(
    tableName = "personal_records",
    foreignKeys = [
        ForeignKey(
            entity = ExerciseEntity::class,
            parentColumns = ["id"],
            childColumns = ["exercise_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = WorkoutSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["session_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = WorkoutSetEntity::class,
            parentColumns = ["id"],
            childColumns = ["set_id"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["exercise_id", "record_type", "reference_weight_kg"], unique = true),
        Index("session_id"),
        Index("set_id")
    ]
)
data class PersonalRecordEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "exercise_id") val exerciseId: String,
    @ColumnInfo(name = "record_type") val recordType: String,
    val value: Double,
    @ColumnInfo(name = "reference_weight_kg") val referenceWeightKg: Double = 0.0,
    @ColumnInfo(name = "achieved_at") val achievedAt: Long,
    @ColumnInfo(name = "session_id") val sessionId: String,
    @ColumnInfo(name = "set_id") val setId: String?
)

@Entity(
    tableName = "exercise_notes",
    foreignKeys = [
        ForeignKey(
            entity = ExerciseEntity::class,
            parentColumns = ["id"],
            childColumns = ["exercise_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["exercise_id"], unique = true)]
)
data class ExerciseNoteEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "exercise_id") val exerciseId: String,
    val content: String,
    @ColumnInfo(name = "updated_at") val updatedAt: Long
)
