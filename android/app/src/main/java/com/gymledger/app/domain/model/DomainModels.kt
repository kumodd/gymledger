package com.gymledger.app.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class ExperienceLevel { BEGINNER, INTERMEDIATE, ADVANCED }

@Serializable
enum class TrainingGoal { STRENGTH, HYPERTROPHY, GENERAL, ENDURANCE }

@Serializable
enum class WeightUnit { KG, LB }

@Serializable
enum class AppTheme { SYSTEM, LIGHT, DARK }

@Serializable
enum class ThemePalette(val displayName: String, val tagline: String, val isDark: Boolean) {
    OBSIDIAN_ELECTRIC("Obsidian Volt", "Deep slate & electric sky", true),
    MIDNIGHT_EMERALD("Carbon Emerald", "OLED charcoal & emerald", true),
    CRIMSON_IRON("Iron Forge", "Powerlifting obsidian & ember", true),
    ROYAL_AMETHYST("Hyper Violet", "Deep indigo & neon violet", true),
    DAYLIGHT_SLATE("Daylight Studio", "Crisp porcelain & sapphire", false),
    WARM_SAND("Sandstone Ledger", "Editorial ivory & terracotta", false)
}

@Serializable
enum class ExerciseCategory(val displayName: String) {
    CHEST("Chest"),
    BACK("Back"),
    SHOULDERS("Shoulders"),
    BICEPS("Biceps"),
    TRICEPS("Triceps"),
    LEGS("Legs"),
    GLUTES("Glutes"),
    CORE("Core"),
    FULL_BODY("Full Body"),
    CARDIO("Cardio")
}

@Serializable
enum class ExerciseType(val displayName: String) {
    COMPOUND("Compound"),
    ISOLATION("Isolation"),
    CARDIO("Cardio"),
    BODYWEIGHT("Bodyweight"),
    ISOMETRIC("Isometric")
}

@Serializable
enum class ExerciseSortOrder(val displayName: String) {
    NAME_ASC("A–Z"),
    NAME_DESC("Z–A"),
    MUSCLE("Muscle"),
    VIDEO_FIRST("HD Video First")
}

@Serializable
data class ExerciseLibraryState(
    val query: String = "",
    val selectedCategory: ExerciseCategory? = null,
    val selectedEquipmentId: String? = null,
    val selectedType: ExerciseType? = null,
    val showArchived: Boolean = false,
    val onlyCustom: Boolean = false,
    val onlyWithVideo: Boolean = false,
    val viewMode: Int = 0, // 0 = Organized, 1 = All A-Z
    val sortOrder: ExerciseSortOrder = ExerciseSortOrder.NAME_ASC,
    val filtersExpanded: Boolean = true,
    val collapsedCategories: Set<ExerciseCategory> = emptySet()
) {
    val activeFilterCount: Int
        get() = (if (query.isNotBlank()) 1 else 0) +
            (if (selectedCategory != null) 1 else 0) +
            (if (selectedEquipmentId != null) 1 else 0) +
            (if (selectedType != null) 1 else 0) +
            (if (showArchived) 1 else 0) +
            (if (onlyCustom) 1 else 0) +
            (if (onlyWithVideo) 1 else 0)

    val hasActiveFilter: Boolean get() = activeFilterCount > 0
}

@Serializable
enum class SplitType(val displayName: String) {
    PPL("Push/Pull/Legs"),
    UPPER_LOWER("Upper/Lower"),
    FULL_BODY("Full Body"),
    BRO_SPLIT("Bro Split"),
    CUSTOM("Custom")
}

@Serializable
enum class ScheduleMode { WEEKDAY, ROTATION }

@Serializable
enum class SessionStatus { IN_PROGRESS, COMPLETED, ABANDONED }

@Serializable
enum class SetType { WARMUP, WORKING }

@Serializable
enum class SetStatus { PENDING, COMPLETED, SKIPPED }

@Serializable
enum class RecordType(val displayName: String) {
    MAX_WEIGHT("Max Weight"),
    MAX_REPS_AT_WEIGHT("Max Reps at Weight"),
    EST_1RM("Estimated 1RM"),
    MAX_VOLUME("Max Session Volume")
}

@Serializable
enum class EntitlementTier { FREE, PREMIUM }

@Serializable
enum class UncompletedSetsAction { DISCARD, MARK_SKIPPED }

@Serializable
enum class ImportMode { MERGE, REPLACE }

@Serializable
enum class OverloadSuggestionType {
    NONE,
    SUGGEST_WEIGHT_INCREASE,
    SUGGEST_REP_INCREASE,
    OBSERVE_PLATEAU
}

@Serializable
data class UserProfile(
    val id: String = "local_user",
    val displayName: String? = null,
    val experienceLevel: ExperienceLevel = ExperienceLevel.BEGINNER,
    val primaryGoal: TrainingGoal = TrainingGoal.GENERAL,
    val weeklyTargetDays: Int = 3,
    val onboardingCompleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val age: Int? = null,
    val heightCm: Double? = null,
    val targetWeightKg: Double? = null
)

@Serializable
data class BodyMeasurement(
    val id: String,
    val recordedAt: Long,
    val weightKg: Double? = null,
    val enteredWeight: Double? = null,
    val enteredUnit: WeightUnit = WeightUnit.KG,
    val heightCm: Double? = null,
    val bodyFatPct: Double? = null,
    val chestCm: Double? = null,
    val waistCm: Double? = null,
    val hipsCm: Double? = null,
    val armsCm: Double? = null,
    val thighsCm: Double? = null,
    val notes: String? = null
)

data class BmiResult(
    val bmi: Double,
    val category: String
)

enum class ReportPeriod(val displayName: String) {
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
    QUARTERLY("Quarterly"),
    YEARLY("Yearly")
}

data class ReportVolumeBucket(
    val label: String,
    val volumeKg: Double,
    val workoutsCount: Int
)

data class BodyWeightPoint(
    val recordedAt: Long,
    val label: String,
    val weightKg: Double
)

data class BodyDeltaRow(
    val metricName: String,
    val startDisplay: String,
    val latestDisplay: String,
    val deltaDisplay: String,
    val rawDelta: Double
)

data class WeeklyCheckInStatus(
    val loggedThisWeek: Boolean,
    val latestMeasurement: BodyMeasurement?,
    val weeklyStreak: Int,
    val daysSinceLastLog: Int?
)

data class PeriodReport(
    val period: ReportPeriod,
    val periodOffset: Int,
    val rangeLabel: String,
    val startDateIso: String,
    val endDateIso: String,
    val workoutsCount: Int,
    val prevWorkoutsCount: Int,
    val totalVolumeKg: Double,
    val prevTotalVolumeKg: Double,
    val volumeDeltaPct: Double?,
    val totalWorkingSets: Int,
    val totalWorkingReps: Int,
    val totalDurationSec: Int,
    val prsAchievedCount: Int,
    val consistencyPct: Int,
    val targetWorkoutsInPeriod: Int,
    val checkInsCount: Int,
    val latestWeightKg: Double?,
    val startWeightKg: Double?,
    val avgWeightKg: Double?,
    val weightDeltaKg: Double?,
    val targetWeightKg: Double?,
    val effectiveHeightCm: Double?,
    val age: Int?,
    val bmi: BmiResult?,
    val volumeBuckets: List<ReportVolumeBucket>,
    val weightPoints: List<BodyWeightPoint>,
    val measurementDeltas: List<BodyDeltaRow>,
    val recapText: String
)

@Serializable
data class UserSettings(
    val weightUnit: WeightUnit = WeightUnit.KG,
    val defaultRestSec: Int = 90,
    val autoStartTimer: Boolean = true,
    val soundEnabled: Boolean = true,
    val vibrateEnabled: Boolean = true,
    val theme: AppTheme = AppTheme.LIGHT,
    val themePalette: ThemePalette = ThemePalette.DAYLIGHT_SLATE,
    val showRpeRir: Boolean = false,
    val overloadHintsEnabled: Boolean = true,
    val defaultBarWeightKg: Double = 20.0,
    val plateInventoryKg: List<Double> = listOf(25.0, 20.0, 15.0, 10.0, 5.0, 2.5, 1.25),
    val plateInventoryLb: List<Double> = listOf(45.0, 35.0, 25.0, 10.0, 5.0, 2.5)
)

@Serializable
data class MuscleGroup(
    val id: String,
    val name: String,
    val category: String
)

@Serializable
data class Equipment(
    val id: String,
    val name: String
)

@Serializable
data class Exercise(
    val id: String,
    val name: String,
    val category: ExerciseCategory,
    val primaryMuscleId: String,
    val secondaryMuscleIds: List<String> = emptyList(),
    val equipmentId: String,
    val exerciseType: ExerciseType,
    val startingPosition: String? = null,
    val executionSteps: List<String> = emptyList(),
    val commonMistakes: List<String> = emptyList(),
    val suggestedRepMin: Int? = 8,
    val suggestedRepMax: Int? = 12,
    val alternativeIds: List<String> = emptyList(),
    val isCustom: Boolean = false,
    val isArchived: Boolean = false,
    val customRestSec: Int? = null
)

@Serializable
data class WorkoutPlanExercise(
    val id: String,
    val planId: String,
    val exerciseId: String,
    val orderIndex: Int,
    val targetSets: Int = 3,
    val targetRepMin: Int = 8,
    val targetRepMax: Int = 12,
    val targetWeightKg: Double? = null,
    val restSecOverride: Int? = null,
    val notes: String? = null
)

@Serializable
data class WorkoutPlan(
    val id: String,
    val name: String,
    val splitType: SplitType = SplitType.CUSTOM,
    val notes: String? = null,
    val isArchived: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val exercises: List<WorkoutPlanExercise> = emptyList()
)

@Serializable
data class WorkoutSchedule(
    val id: String,
    val planId: String,
    val scheduleMode: ScheduleMode,
    val dayOfWeek: Int? = null, // 1=Mon .. 7=Sun (ISO)
    val rotationOrder: Int? = null, // 1..N
    val isActive: Boolean = true
)

@Serializable
data class WorkoutSet(
    val id: String,
    val workoutExerciseId: String,
    val setNumber: Int,
    val setType: SetType = SetType.WORKING,
    val status: SetStatus = SetStatus.PENDING,
    val weightKg: Double = 0.0,
    val enteredWeight: Double = 0.0,
    val enteredUnit: WeightUnit = WeightUnit.KG,
    val reps: Int = 0,
    val rpe: Double? = null,
    val rir: Int? = null,
    val completedAt: Long? = null
)

@Serializable
data class WorkoutExercise(
    val id: String,
    val sessionId: String,
    val exerciseId: String,
    val orderIndex: Int,
    val notes: String? = null,
    val sets: List<WorkoutSet> = emptyList()
)

@Serializable
data class WorkoutSession(
    val id: String,
    val planId: String? = null,
    val name: String,
    val status: SessionStatus = SessionStatus.IN_PROGRESS,
    val startedAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null,
    val durationSec: Int = 0,
    val totalVolumeKg: Double = 0.0,
    val notes: String? = null,
    val exercises: List<WorkoutExercise> = emptyList()
)

@Serializable
data class PersonalRecord(
    val id: String,
    val exerciseId: String,
    val recordType: RecordType,
    val value: Double,
    val referenceWeightKg: Double = 0.0,
    val achievedAt: Long,
    val sessionId: String,
    val setId: String? = null
)

@Serializable
data class ExerciseNote(
    val id: String,
    val exerciseId: String,
    val content: String,
    val updatedAt: Long = System.currentTimeMillis()
)

data class VolumeCalculationResult(
    val totalVolumeKg: Double,
    val completedWorkingSets: Int,
    val totalWorkingReps: Int,
    val warmupSetsCount: Int,
    val skippedSetsCount: Int,
    val bodyweightWorkingSetsCount: Int
)

data class E1rmResult(
    val e1rm: Double,
    val isHighRepWarning: Boolean,
    val isPrEligible: Boolean
)

data class PlateCalculationResult(
    val platesPerSide: List<Double>,
    val achievedWeight: Double,
    val remainderTotal: Double,
    val isExact: Boolean
)

data class OverloadSuggestion(
    val type: OverloadSuggestionType,
    val suggestedWeightKg: Double? = null,
    val suggestedDisplayWeight: Double? = null,
    val displayUnit: WeightUnit = WeightUnit.KG,
    val targetRepMin: Int? = null,
    val targetRepMax: Int? = null,
    val title: String = "",
    val reason: String = "",
    val disclaimer: String = "Rule-based estimate from your logged history, not medical advice."
)

data class ExerciseSummary(
    val exerciseId: String,
    val exerciseName: String,
    val completedWorkingSets: List<WorkoutSet>,
    val volumeKg: Double,
    val isBodyweightOnly: Boolean,
    val excludedWarmupCount: Int,
    val excludedSkippedCount: Int,
    val newPrTypes: List<RecordType> = emptyList()
)

data class WorkoutSummary(
    val session: WorkoutSession,
    val totalVolumeKg: Double,
    val completedWorkingSets: Int,
    val totalWorkingReps: Int,
    val completedExercisesCount: Int,
    val exerciseSummaries: List<ExerciseSummary>,
    val newPrs: List<PersonalRecord> = emptyList(),
    val previousVolumeDeltaKg: Double? = null
)

data class DayStripItem(
    val dayOfWeek: Int, // 1=Mon..7=Sun
    val label: String,
    val epochDay: Long,
    val isToday: Boolean,
    val isCompleted: Boolean,
    val plannedPlanId: String?,
    val plannedPlanName: String?
)

data class MissedSessionInfo(
    val planId: String,
    val planName: String,
    val missedEpochDay: Long
)

data class WeeklyScheduleSnapshot(
    val todayPlanId: String?,
    val todayPlanName: String?,
    val missedYesterday: MissedSessionInfo?,
    val weekDays: List<DayStripItem>,
    val completedThisWeek: Int,
    val weeklyTarget: Int,
    val activeWeeklyStreak: Int
)

enum class TimerPhase { IDLE, RUNNING, PAUSED, COMPLETED }

data class RestTimerState(
    val phase: TimerPhase = TimerPhase.IDLE,
    val endEpochMs: Long? = null,
    val pausedRemainingMs: Long? = null,
    val totalDurationSec: Int = 90,
    val exerciseName: String = "",
    val remainingSec: Int = 0
)

sealed interface DomainError {
    data class ValidationError(val field: String, val message: String) : DomainError
    data class NotFound(val entity: String, val id: String) : DomainError
    data class StorageError(val message: String) : DomainError
    data class LimitExceeded(val limit: Int, val message: String) : DomainError
    data class CorruptImport(val reason: String) : DomainError
    data class OfflineUnavailable(val message: String) : DomainError
}

sealed interface DomainResult<out T> {
    data class Success<T>(val data: T) : DomainResult<T>
    data class Failure(val error: DomainError) : DomainResult<Nothing>
}
