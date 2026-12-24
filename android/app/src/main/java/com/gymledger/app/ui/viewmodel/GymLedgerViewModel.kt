package com.gymledger.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.gymledger.app.GymLedgerApp
import com.gymledger.app.data.billing.BillingPlanOption
import com.gymledger.app.data.billing.LocalPlayBillingEntitlementProvider
import com.gymledger.app.data.db.UserProfileEntity
import com.gymledger.app.data.repo.MuscleGroupVolumeItem
import com.gymledger.app.data.repo.ProgressionPoint
import com.gymledger.app.data.repo.VolumeTrendPoint
import com.gymledger.app.domain.calc.GymCalculators
import com.gymledger.app.domain.engine.BackupPreview
import com.gymledger.app.domain.engine.OverloadEngine
import com.gymledger.app.domain.engine.ReportEngine
import com.gymledger.app.domain.engine.ScheduleEngine
import com.gymledger.app.domain.engine.StarterPlanSpec
import com.gymledger.app.domain.engine.StarterSplitBundle
import com.gymledger.app.domain.model.BodyMeasurement
import com.gymledger.app.domain.model.DomainError
import com.gymledger.app.domain.model.DomainResult
import com.gymledger.app.domain.model.EntitlementTier
import com.gymledger.app.domain.model.Equipment
import com.gymledger.app.domain.model.Exercise
import com.gymledger.app.domain.model.ExerciseLibraryState
import com.gymledger.app.domain.model.ExerciseNote
import com.gymledger.app.domain.model.ExperienceLevel
import com.gymledger.app.domain.model.ImportMode
import com.gymledger.app.domain.model.MuscleGroup
import com.gymledger.app.domain.model.OverloadSuggestion
import com.gymledger.app.domain.model.PeriodReport
import com.gymledger.app.domain.model.PersonalRecord
import com.gymledger.app.domain.model.ReportPeriod
import com.gymledger.app.domain.model.RestTimerState
import com.gymledger.app.domain.model.SetStatus
import com.gymledger.app.domain.model.SetType
import com.gymledger.app.domain.model.TrainingGoal
import com.gymledger.app.domain.model.UncompletedSetsAction
import com.gymledger.app.domain.model.UserProfile
import com.gymledger.app.domain.model.UserSettings
import com.gymledger.app.domain.model.WeeklyCheckInStatus
import com.gymledger.app.domain.model.WeeklyScheduleSnapshot
import com.gymledger.app.domain.model.WeightUnit
import com.gymledger.app.domain.model.WorkoutPlan
import com.gymledger.app.domain.model.WorkoutSchedule
import com.gymledger.app.domain.model.WorkoutSession
import com.gymledger.app.domain.model.WorkoutSet
import com.gymledger.app.domain.model.WorkoutSummary
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId

data class MainUiState(
    val isLoading: Boolean = true,
    val profile: UserProfile? = null,
    val settings: UserSettings = UserSettings(),
    val entitlementTier: EntitlementTier = EntitlementTier.FREE,
    val billingPlans: List<BillingPlanOption> = emptyList(),
    val exercises: List<Exercise> = emptyList(),
    val muscleGroups: List<MuscleGroup> = emptyList(),
    val equipmentList: List<Equipment> = emptyList(),
    val exerciseNotes: Map<String, ExerciseNote> = emptyMap(),
    val plans: List<WorkoutPlan> = emptyList(),
    val schedules: List<WorkoutSchedule> = emptyList(),
    val completedSessions: List<WorkoutSession> = emptyList(),
    val inProgressSession: WorkoutSession? = null,
    val personalRecords: List<PersonalRecord> = emptyList(),
    val weeklySnapshot: WeeklyScheduleSnapshot = WeeklyScheduleSnapshot(null, null, null, emptyList(), 0, 3, 0),
    val restTimer: RestTimerState = RestTimerState(),
    val activeWorkoutMinimized: Boolean = true,
    val showRecoveryModal: Boolean = false,
    val latestSummary: WorkoutSummary? = null,
    val showPaywallModal: Boolean = false,
    val paywallMessage: String? = null,
    val snackbarMessage: String? = null,
    val lastDeletedSet: WorkoutSet? = null,
    val overloadSuggestions: Map<String, OverloadSuggestion> = emptyMap(),
    val prevSetsByExercise: Map<String, List<WorkoutSet>> = emptyMap(),
    val lastBackupAt: Long? = null,
    val dismissedOverloadExercises: Set<String> = emptySet(),
    val isOnlineNow: Boolean = false,
    val bodyMeasurements: List<BodyMeasurement> = emptyList(),
    val weeklyCheckInStatus: WeeklyCheckInStatus = WeeklyCheckInStatus(false, null, 0, null),
    val exerciseLibraryState: ExerciseLibraryState = ExerciseLibraryState(),
    val exerciseLibraryScrollIndex: Int = 0,
    val exerciseLibraryScrollOffset: Int = 0
) {
    val exercisesById: Map<String, Exercise> get() = exercises.associateBy { it.id }
    val musclesById: Map<String, MuscleGroup> get() = muscleGroups.associateBy { it.id }
    val equipmentById: Map<String, Equipment> get() = equipmentList.associateBy { it.id }
    val isOnboardingDone: Boolean get() = profile?.onboardingCompleted == true
    val freePlanLimit: Int get() = LocalPlayBillingEntitlementProvider.FREE_MAX_ACTIVE_ROUTINES
}

class GymLedgerViewModel(private val app: GymLedgerApp) : ViewModel() {

    private val _uiState = MutableStateFlow(MainUiState(billingPlans = app.entitlementProvider.plans))
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private val _exerciseLibraryState = MutableStateFlow(ExerciseLibraryState())
    private var saveLibStateJob: Job? = null
    private var hasHandledInitialRecovery = false

    init {
        viewModelScope.launch {
            _exerciseLibraryState.value = app.settingsDataStore.getExerciseLibraryState()
            app.settingsDataStore.exerciseLibraryStateRawFlow.collect { raw ->
                if (raw == null) {
                    _exerciseLibraryState.value = ExerciseLibraryState()
                    _uiState.update {
                        it.copy(
                            exerciseLibraryState = ExerciseLibraryState(),
                            exerciseLibraryScrollIndex = 0,
                            exerciseLibraryScrollOffset = 0
                        )
                    }
                }
            }
        }
        observeCoreStreams()
    }

    private fun observeCoreStreams() {
        viewModelScope.launch {
            combine(
                app.isSeedReady,
                app.database.userProfileDao().observeProfile(),
                app.settingsDataStore.settingsFlow,
                app.entitlementProvider.tierFlow,
                app.settingsDataStore.scheduleOverrideFlow
            ) { seedReady, profileEntity, settings, tier, override ->
                CorePrefsTuple(seedReady, profileEntity, settings, tier, override)
            }.combine(
                combine(
                    app.exerciseRepository.allExercisesFlow,
                    app.exerciseRepository.muscleGroupsFlow,
                    app.exerciseRepository.equipmentFlow,
                    app.exerciseRepository.exerciseNotesFlow,
                    app.planRepository.activePlansFlow
                ) { ex, mg, eq, notes, plans ->
                    CatalogTuple(ex, mg, eq, notes, plans)
                }
            ) { core, catalog -> core to catalog }
                .combine(
                    combine(
                        app.planRepository.schedulesFlow,
                        app.sessionRepository.completedSessionsFlow,
                        app.sessionRepository.inProgressSessionFlow,
                        app.analyticsRepository.allPrsFlow,
                        app.restTimerController.state
                    ) { scheds, completed, inProg, prs, timer ->
                        SessionTuple(scheds, completed, inProg, prs, timer)
                    }
                ) { pair, session -> Triple(pair.first, pair.second, session) }
                .combine(
                    combine(
                        app.settingsDataStore.lastBackupAtFlow,
                        app.bodyTrackingRepository.allMeasurementsFlow,
                        _exerciseLibraryState
                    ) { lastBackup, measurements, libState -> Triple(lastBackup, measurements, libState) }
                ) { triple, extras ->
                    Pair(triple, extras)
                }
                .collect { (triple, extras) ->
                    val (lastBackup, bodyMeasurements, libState) = extras
                    val (core, catalog, sess) = triple
                    val profile = core.profileEntity?.let {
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
                    }
                    val checkInStatus = ReportEngine.computeWeeklyCheckInStatus(
                        measurements = bodyMeasurements,
                        today = LocalDate.now(),
                        zoneId = ZoneId.systemDefault()
                    )
                    val snapshot = ScheduleEngine.computeWeeklySnapshot(
                        today = LocalDate.now(),
                        plans = catalog.plans,
                        schedules = sess.schedules,
                        completedSessions = sess.completed,
                        weeklyTargetDays = profile?.weeklyTargetDays ?: 3,
                        dismissedMissedEpochDay = core.override.dismissedMissedEpochDay,
                        shiftDays = core.override.shiftDays,
                        shiftExpiresEpochDay = core.override.shiftExpiresEpochDay,
                        zoneId = ZoneId.systemDefault()
                    )

                    val showRecovery = if (!hasHandledInitialRecovery && core.seedReady && profile?.onboardingCompleted == true && sess.inProgress != null) {
                        hasHandledInitialRecovery = true
                        true
                    } else if (sess.inProgress == null) {
                        false
                    } else {
                        _uiState.value.showRecoveryModal
                    }

                    val activeExIds = sess.inProgress?.exercises?.map { it.exerciseId }?.distinct().orEmpty()
                    val overloadMap = mutableMapOf<String, OverloadSuggestion>()
                    val prevSetsMap = mutableMapOf<String, List<WorkoutSet>>()

                    if (activeExIds.isNotEmpty()) {
                        val exById = catalog.exercises.associateBy { it.id }
                        val planExercisesByExId = sess.inProgress?.planId?.let { pId ->
                            catalog.plans.firstOrNull { it.id == pId }?.exercises?.associateBy { it.exerciseId }
                        }.orEmpty()

                        for (exId in activeExIds) {
                            val priors = sess.completed
                                .sortedByDescending { it.completedAt ?: it.startedAt }
                                .mapNotNull { cs ->
                                    val wSets = cs.exercises
                                        .filter { it.exerciseId == exId }
                                        .flatMap { it.sets }
                                        .filter { it.status == SetStatus.COMPLETED && it.setType == SetType.WORKING && it.reps > 0 }
                                    if (wSets.isEmpty()) null
                                    else com.gymledger.app.domain.engine.PriorExerciseSessionData(
                                        cs.id,
                                        cs.completedAt ?: cs.startedAt,
                                        wSets
                                    )
                                }.take(3)
                            prevSetsMap[exId] = priors.firstOrNull()?.workingSets.orEmpty()
                            val exDef = exById[exId] ?: continue
                            val pe = planExercisesByExId[exId]
                            val suggestion = OverloadEngine.evaluate(
                                overloadHintsEnabled = core.settings.overloadHintsEnabled,
                                exerciseType = exDef.exerciseType,
                                targetRepMin = pe?.targetRepMin ?: exDef.suggestedRepMin ?: 8,
                                targetRepMax = pe?.targetRepMax ?: exDef.suggestedRepMax ?: 12,
                                displayUnit = core.settings.weightUnit,
                                priorSessionsNewestFirst = priors
                            )
                            if (suggestion != null) overloadMap[exId] = suggestion
                        }
                    }

                    _uiState.update { prev ->
                        prev.copy(
                            isLoading = !core.seedReady,
                            profile = profile,
                            settings = core.settings,
                            entitlementTier = core.tier,
                            exercises = catalog.exercises,
                            muscleGroups = catalog.muscleGroups,
                            equipmentList = catalog.equipment,
                            exerciseNotes = catalog.notes,
                            plans = catalog.plans,
                            schedules = sess.schedules,
                            completedSessions = sess.completed,
                            inProgressSession = sess.inProgress,
                            personalRecords = sess.prs,
                            weeklySnapshot = snapshot,
                            restTimer = sess.timer,
                            showRecoveryModal = showRecovery,
                            overloadSuggestions = overloadMap,
                            prevSetsByExercise = prevSetsMap,
                            lastBackupAt = lastBackup,
                            isOnlineNow = app.entitlementProvider.isOnline(),
                            bodyMeasurements = bodyMeasurements,
                            weeklyCheckInStatus = checkInStatus,
                            exerciseLibraryState = libState
                        )
                    }
                }
        }
    }

    // ---- Onboarding & Profile ----

    fun completeOnboarding(
        displayName: String?,
        level: ExperienceLevel,
        goal: TrainingGoal,
        unit: WeightUnit,
        weeklyTarget: Int,
        starterSplit: StarterSplitBundle?
    ) {
        viewModelScope.launch {
            val cleanName = displayName?.trim()?.take(50)?.takeIf { it.isNotEmpty() }
            app.database.userProfileDao().upsert(
                UserProfileEntity(
                    id = "local_user",
                    displayName = cleanName,
                    experienceLevel = level.name,
                    primaryGoal = goal.name,
                    weeklyTargetDays = weeklyTarget.coerceIn(1, 7),
                    onboardingCompleted = true,
                    createdAt = System.currentTimeMillis()
                )
            )
            val curSettings = app.settingsDataStore.getSettings()
            app.settingsDataStore.updateSettings(curSettings.copy(weightUnit = unit))
            if (starterSplit != null) {
                app.planRepository.cloneStarterSplit(starterSplit)
            }
            hasHandledInitialRecovery = true
        }
    }

    fun skipOnboarding() {
        completeOnboarding(
            displayName = null,
            level = ExperienceLevel.BEGINNER,
            goal = TrainingGoal.GENERAL,
            unit = WeightUnit.KG,
            weeklyTarget = 3,
            starterSplit = null
        )
    }

    fun updateProfile(displayName: String?, level: ExperienceLevel, goal: TrainingGoal, weeklyTarget: Int) {
        viewModelScope.launch {
            val existing = app.database.userProfileDao().getProfile()
            app.database.userProfileDao().upsert(
                UserProfileEntity(
                    id = "local_user",
                    displayName = displayName?.trim()?.take(50)?.takeIf { it.isNotEmpty() },
                    experienceLevel = level.name,
                    primaryGoal = goal.name,
                    weeklyTargetDays = weeklyTarget.coerceIn(1, 7),
                    onboardingCompleted = true,
                    createdAt = existing?.createdAt ?: System.currentTimeMillis(),
                    age = existing?.age,
                    heightCm = existing?.heightCm,
                    targetWeightKg = existing?.targetWeightKg
                )
            )
            showMessage("Profile updated")
        }
    }

    // ---- Body Tracking & Multi-Period Reports ----

    fun saveProfileBodySpecs(
        displayName: String?,
        age: Int?,
        heightCm: Double?,
        targetWeightKg: Double?,
        onDone: (Boolean) -> Unit = {}
    ) {
        viewModelScope.launch {
            when (val res = app.bodyTrackingRepository.saveBodySpecs(age, heightCm, targetWeightKg, displayName)) {
                is DomainResult.Success -> {
                    showMessage("Body profile saved")
                    onDone(true)
                }
                is DomainResult.Failure -> {
                    showMessage(errorToMessage(res.error))
                    onDone(false)
                }
            }
        }
    }

    fun saveBodyMeasurement(measurement: BodyMeasurement, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            when (val res = app.bodyTrackingRepository.saveMeasurement(measurement)) {
                is DomainResult.Success -> {
                    showMessage("Body check-in saved")
                    onDone(true)
                }
                is DomainResult.Failure -> {
                    showMessage(errorToMessage(res.error))
                    onDone(false)
                }
            }
        }
    }

    fun deleteBodyMeasurement(id: String) {
        viewModelScope.launch {
            app.bodyTrackingRepository.deleteMeasurement(id)
            showMessage("Check-in deleted")
        }
    }

    fun buildPeriodReport(period: ReportPeriod, periodOffset: Int): PeriodReport {
        val state = _uiState.value
        return ReportEngine.buildPeriodReport(
            period = period,
            periodOffset = periodOffset,
            today = LocalDate.now(),
            profile = state.profile,
            completedSessions = state.completedSessions,
            personalRecords = state.personalRecords,
            bodyMeasurements = state.bodyMeasurements,
            displayUnit = state.settings.weightUnit,
            zoneId = ZoneId.systemDefault()
        )
    }

    fun exportPeriodReportText(period: ReportPeriod, periodOffset: Int): String {
        val report = buildPeriodReport(period, periodOffset)
        return ReportEngine.formatReportAsPlainText(report, _uiState.value.settings.weightUnit)
    }

    suspend fun exportBodyMeasurementsCsv(): String =
        app.backupRepository.exportBodyMeasurementsCsvString()

    fun updateSettings(settings: UserSettings) {
        viewModelScope.launch {
            app.settingsDataStore.updateSettings(settings)
        }
    }

    // ---- Schedule / Missed Session ----

    fun dismissMissedSession(missedEpochDay: Long) {
        viewModelScope.launch {
            app.settingsDataStore.setDismissedMissedDay(missedEpochDay)
        }
    }

    fun shiftWeekForward() {
        viewModelScope.launch {
            val today = LocalDate.now()
            val weekEnd = today.plusDays((7 - today.dayOfWeek.value).toLong())
            app.settingsDataStore.setWeekShift(shiftDays = 1, expiresEpochDay = weekEnd.toEpochDay())
            showMessage("Schedule shifted forward by 1 day for this week")
        }
    }

    fun saveWeekdaySchedule(dayToPlanId: Map<Int, String?>) {
        viewModelScope.launch {
            app.planRepository.saveWeekdaySchedules(dayToPlanId)
            showMessage("Weekday schedule saved")
        }
    }

    fun saveRotationSchedule(orderedPlanIds: List<String>) {
        viewModelScope.launch {
            app.planRepository.saveRotationSchedules(orderedPlanIds)
            showMessage("Rotation schedule saved")
        }
    }

    // ---- Exercises ----

    fun saveCustomExercise(exercise: Exercise, onDone: (DomainResult<Exercise>) -> Unit = {}) {
        viewModelScope.launch {
            val res = app.exerciseRepository.upsertCustomExercise(exercise)
            when (res) {
                is DomainResult.Success -> showMessage("Saved ${res.data.name}")
                is DomainResult.Failure -> showMessage(errorToMessage(res.error))
            }
            onDone(res)
        }
    }

    fun setExerciseArchived(exerciseId: String, archived: Boolean) {
        viewModelScope.launch {
            app.exerciseRepository.setArchived(exerciseId, archived)
            showMessage(if (archived) "Exercise archived (history preserved)" else "Exercise restored")
        }
    }

    fun saveExerciseNote(exerciseId: String, content: String) {
        viewModelScope.launch {
            app.exerciseRepository.saveExerciseNote(exerciseId, content)
            showMessage("Exercise note saved")
        }
    }

    fun setExerciseCustomRest(exerciseId: String, restSec: Int?) {
        viewModelScope.launch {
            app.exerciseRepository.updateCustomRestSec(exerciseId, restSec)
            showMessage(if (restSec != null) "Rest override set to ${restSec}s" else "Rest reset to global default")
        }
    }

    // ---- Exercise Library Persistent State ----

    fun updateExerciseLibraryState(
        resetScroll: Boolean = false,
        transform: (ExerciseLibraryState) -> ExerciseLibraryState
    ) {
        val next = transform(_exerciseLibraryState.value)
        _exerciseLibraryState.value = next
        _uiState.update { prev ->
            prev.copy(
                exerciseLibraryState = next,
                exerciseLibraryScrollIndex = if (resetScroll) 0 else prev.exerciseLibraryScrollIndex,
                exerciseLibraryScrollOffset = if (resetScroll) 0 else prev.exerciseLibraryScrollOffset
            )
        }
        saveLibStateJob?.cancel()
        saveLibStateJob = viewModelScope.launch {
            delay(80)
            app.settingsDataStore.saveExerciseLibraryState(next)
        }
    }

    fun resetExerciseLibraryFilters() {
        updateExerciseLibraryState(resetScroll = true) { current ->
            current.copy(
                query = "",
                selectedCategory = null,
                selectedEquipmentId = null,
                selectedType = null,
                showArchived = false,
                onlyCustom = false,
                onlyWithVideo = false
            )
        }
    }

    fun saveExerciseLibraryScroll(index: Int, offset: Int) {
        _uiState.update {
            it.copy(
                exerciseLibraryScrollIndex = index.coerceAtLeast(0),
                exerciseLibraryScrollOffset = offset.coerceAtLeast(0)
            )
        }
    }

    suspend fun getAlternatives(exerciseId: String, equipmentFilterId: String? = null): List<Exercise> =
        app.exerciseRepository.getAlternatives(exerciseId, equipmentFilterId)

    // ---- Plans ----

    fun savePlan(
        plan: WorkoutPlan,
        assignedWeekdays: List<Int>? = null,
        onResult: (DomainResult<WorkoutPlan>) -> Unit
    ) {
        viewModelScope.launch {
            val res = app.planRepository.savePlan(plan, assignedWeekdays)
            if (res is DomainResult.Failure && res.error is DomainError.LimitExceeded) {
                _uiState.update {
                    it.copy(showPaywallModal = true, paywallMessage = res.error.message)
                }
            } else if (res is DomainResult.Success) {
                showMessage("Routine '${res.data.name}' saved")
            }
            onResult(res)
        }
    }

    fun duplicatePlan(planId: String, newName: String? = null) {
        viewModelScope.launch {
            when (val res = app.planRepository.duplicatePlan(planId, newName)) {
                is DomainResult.Success -> showMessage("Duplicated as '${res.data.name}'")
                is DomainResult.Failure -> {
                    if (res.error is DomainError.LimitExceeded) {
                        _uiState.update { it.copy(showPaywallModal = true, paywallMessage = res.error.message) }
                    } else showMessage(errorToMessage(res.error))
                }
            }
        }
    }

    fun deletePlan(planId: String) {
        viewModelScope.launch {
            app.planRepository.deletePlan(planId)
            showMessage("Routine deleted")
        }
    }

    fun cloneStarterPlan(spec: StarterPlanSpec) {
        viewModelScope.launch {
            when (val res = app.planRepository.cloneSingleStarterPlan(spec)) {
                is DomainResult.Success -> showMessage("Added '${res.data.name}' to your routines")
                is DomainResult.Failure -> {
                    if (res.error is DomainError.LimitExceeded) {
                        _uiState.update { it.copy(showPaywallModal = true, paywallMessage = res.error.message) }
                    } else showMessage(errorToMessage(res.error))
                }
            }
        }
    }

    fun attemptCreateNewRoutine(onAllowed: () -> Unit) {
        val state = _uiState.value
        if (state.entitlementTier == EntitlementTier.FREE && state.plans.size >= state.freePlanLimit) {
            _uiState.update {
                it.copy(
                    showPaywallModal = true,
                    paywallMessage = "Free plan supports up to ${state.freePlanLimit} active routines. Upgrade to Pro for unlimited routines."
                )
            }
        } else {
            onAllowed()
        }
    }

    // ---- Active Workout Session ----

    fun startWorkout(planId: String?, customName: String = "Quick Workout", onStarted: () -> Unit = {}) {
        viewModelScope.launch {
            val res = app.sessionRepository.startWorkout(planId, customName)
            if (res is DomainResult.Success) {
                _uiState.update {
                    it.copy(
                        activeWorkoutMinimized = false,
                        showRecoveryModal = false,
                        dismissedOverloadExercises = emptySet(),
                        latestSummary = null
                    )
                }
                onStarted()
            }
        }
    }

    fun resumeActiveWorkout() {
        _uiState.update { it.copy(activeWorkoutMinimized = false, showRecoveryModal = false) }
    }

    fun minimizeActiveWorkout() {
        _uiState.update { it.copy(activeWorkoutMinimized = true) }
    }

    fun dismissRecoveryDiscard() {
        val sess = _uiState.value.inProgressSession ?: return
        viewModelScope.launch {
            app.sessionRepository.abandonSession(sess.id)
            app.restTimerController.skip()
            _uiState.update { it.copy(showRecoveryModal = false, activeWorkoutMinimized = true) }
            showMessage("Unfinished session discarded")
        }
    }

    fun upsertSet(set: WorkoutSet, triggerTimerOnComplete: Boolean = false, exerciseIdForTimer: String? = null) {
        viewModelScope.launch {
            val res = app.sessionRepository.upsertSet(set)
            if (res is DomainResult.Success && triggerTimerOnComplete && set.status == SetStatus.COMPLETED) {
                val settings = _uiState.value.settings
                val session = _uiState.value.inProgressSession
                if (settings.autoStartTimer && session != null && exerciseIdForTimer != null && set.setType == SetType.WORKING) {
                    val dur = app.sessionRepository.getRestDurationForExercise(session.id, exerciseIdForTimer)
                    val exName = _uiState.value.exercisesById[exerciseIdForTimer]?.name.orEmpty()
                    app.restTimerController.start(dur, exName)
                }
            } else if (res is DomainResult.Failure) {
                showMessage(errorToMessage(res.error))
            }
        }
    }

    fun addSet(workoutExerciseId: String) {
        viewModelScope.launch {
            app.sessionRepository.addSetToWorkoutExercise(workoutExerciseId)
        }
    }

    fun deleteSetWithUndo(set: WorkoutSet) {
        viewModelScope.launch {
            app.sessionRepository.deleteSet(set.id)
            _uiState.update { it.copy(lastDeletedSet = set, snackbarMessage = "Set deleted") }
        }
    }

    fun undoDeleteSet() {
        val last = _uiState.value.lastDeletedSet ?: return
        viewModelScope.launch {
            app.sessionRepository.restoreDeletedSet(last)
            _uiState.update { it.copy(lastDeletedSet = null, snackbarMessage = "Set restored") }
        }
    }

    fun addExerciseToActiveSession(exerciseId: String) {
        val sess = _uiState.value.inProgressSession ?: return
        viewModelScope.launch {
            app.sessionRepository.addExerciseToSession(sess.id, exerciseId)
        }
    }

    fun removeExerciseFromActiveSession(workoutExerciseId: String) {
        viewModelScope.launch {
            app.sessionRepository.removeExerciseFromSession(workoutExerciseId)
            showMessage("Exercise removed from session")
        }
    }

    fun swapExercise(workoutExerciseId: String, newExerciseId: String, updatePlanTemplate: Boolean) {
        val sess = _uiState.value.inProgressSession ?: return
        viewModelScope.launch {
            app.sessionRepository.swapExerciseInSession(sess.id, workoutExerciseId, newExerciseId, updatePlanTemplate)
            val msg = if (updatePlanTemplate) "Swapped & updated routine template" else "Swapped for this session only"
            showMessage(msg)
        }
    }

    fun updateActiveSessionNotes(notes: String) {
        val sess = _uiState.value.inProgressSession ?: return
        viewModelScope.launch {
            app.sessionRepository.updateSessionNotes(sess.id, notes)
        }
    }

    fun updateWorkoutExerciseNotes(workoutExerciseId: String, notes: String) {
        viewModelScope.launch {
            app.sessionRepository.updateWorkoutExerciseNotes(workoutExerciseId, notes)
        }
    }

    fun acceptOverloadSuggestion(exerciseId: String, suggestion: OverloadSuggestion) {
        val sess = _uiState.value.inProgressSession ?: return
        val we = sess.exercises.firstOrNull { it.exerciseId == exerciseId } ?: return
        val weightKg = suggestion.suggestedWeightKg ?: return
        val displayUnit = _uiState.value.settings.weightUnit
        val displayWeight = suggestion.suggestedDisplayWeight ?: GymCalculators.kgToUnit(weightKg, displayUnit)
        viewModelScope.launch {
            for (set in we.sets) {
                if (set.status == SetStatus.PENDING && set.setType == SetType.WORKING) {
                    app.sessionRepository.upsertSet(
                        set.copy(
                            weightKg = weightKg,
                            enteredWeight = displayWeight,
                            enteredUnit = displayUnit
                        )
                    )
                }
            }
            _uiState.update {
                it.copy(dismissedOverloadExercises = it.dismissedOverloadExercises + exerciseId)
            }
            showMessage("Target updated to ${GymCalculators.formatWeight(displayWeight)} ${if (displayUnit == WeightUnit.KG) "kg" else "lb"}")
        }
    }

    fun dismissOverloadSuggestion(exerciseId: String) {
        _uiState.update {
            it.copy(dismissedOverloadExercises = it.dismissedOverloadExercises + exerciseId)
        }
    }

    fun finishActiveWorkout(uncompletedAction: UncompletedSetsAction, onFinished: (WorkoutSummary) -> Unit) {
        val sess = _uiState.value.inProgressSession ?: return
        viewModelScope.launch {
            when (val res = app.sessionRepository.finishWorkout(sess.id, uncompletedAction)) {
                is DomainResult.Success -> {
                    app.restTimerController.skip()
                    _uiState.update {
                        it.copy(
                            latestSummary = res.data,
                            activeWorkoutMinimized = true,
                            showRecoveryModal = false
                        )
                    }
                    onFinished(res.data)
                }
                is DomainResult.Failure -> showMessage(errorToMessage(res.error))
            }
        }
    }

    fun clearLatestSummary() {
        _uiState.update { it.copy(latestSummary = null) }
    }

    fun abandonActiveWorkout(onDone: () -> Unit = {}) {
        val sess = _uiState.value.inProgressSession ?: return
        viewModelScope.launch {
            app.sessionRepository.abandonSession(sess.id)
            app.restTimerController.skip()
            _uiState.update { it.copy(activeWorkoutMinimized = true, showRecoveryModal = false) }
            showMessage("Workout abandoned")
            onDone()
        }
    }

    // ---- Rest Timer Controls ----

    fun startRestTimer(durationSec: Int, exerciseName: String = "") = app.restTimerController.start(durationSec, exerciseName)
    fun pauseRestTimer() = app.restTimerController.pause()
    fun resumeRestTimer() = app.restTimerController.resume()
    fun adjustRestTimer(deltaSec: Int) = app.restTimerController.adjust(deltaSec)
    fun resetRestTimer() = app.restTimerController.reset()
    fun skipRestTimer() = app.restTimerController.skip()

    // ---- History & Summary Editing ----

    fun editHistoricalSet(sessionId: String, updatedSet: WorkoutSet) {
        viewModelScope.launch {
            when (val res = app.sessionRepository.editHistoricalSet(sessionId, updatedSet)) {
                is DomainResult.Success -> {
                    if (_uiState.value.latestSummary?.session?.id == sessionId) {
                        _uiState.update { it.copy(latestSummary = res.data) }
                    }
                    showMessage("Set updated & PRs recalculated")
                }
                is DomainResult.Failure -> showMessage(errorToMessage(res.error))
            }
        }
    }

    fun updateHistoricalNotes(sessionId: String, notes: String) {
        viewModelScope.launch {
            app.sessionRepository.updateSessionNotes(sessionId, notes)
            showMessage("Notes saved")
        }
    }

    fun deleteHistoricalSession(sessionId: String, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            app.sessionRepository.deleteSession(sessionId)
            showMessage("Workout deleted")
            onDeleted()
        }
    }

    // ---- Analytics Helpers ----

    fun getProgression(exerciseId: String): List<ProgressionPoint> =
        app.analyticsRepository.buildExerciseProgression(exerciseId, _uiState.value.completedSessions)

    fun getWeeklyVolumeTrend(): List<VolumeTrendPoint> =
        app.analyticsRepository.buildWeeklyVolumeTrend(_uiState.value.completedSessions)

    fun getMuscleDistribution(includeSecondaryHalf: Boolean): List<MuscleGroupVolumeItem> {
        val state = _uiState.value
        val mgCat = state.muscleGroups.associate { it.id to it.category.lowercase().replaceFirstChar { c -> c.uppercase() }.replace("_", " ") }
        return app.analyticsRepository.buildWeeklyMuscleDistribution(
            completedSessions = state.completedSessions,
            exercisesById = state.exercisesById,
            muscleCategoriesById = mgCat,
            includeSecondaryHalfCredit = includeSecondaryHalf
        )
    }

    // ---- Billing / Paywall ----

    fun openPaywall(message: String? = null) {
        _uiState.update {
            it.copy(
                showPaywallModal = true,
                paywallMessage = message,
                isOnlineNow = app.entitlementProvider.isOnline()
            )
        }
    }

    fun dismissPaywall() {
        _uiState.update { it.copy(showPaywallModal = false, paywallMessage = null) }
    }

    fun purchasePlan(sku: String) {
        viewModelScope.launch {
            when (val res = app.entitlementProvider.purchase(sku)) {
                is DomainResult.Success -> {
                    _uiState.update { it.copy(showPaywallModal = false, paywallMessage = null) }
                    showMessage("GymLedger Pro unlocked! Cached for offline use.")
                }
                is DomainResult.Failure -> showMessage(errorToMessage(res.error))
            }
        }
    }

    fun restorePurchases() {
        viewModelScope.launch {
            when (val res = app.entitlementProvider.restorePurchases()) {
                is DomainResult.Success -> showMessage(
                    if (res.data == EntitlementTier.PREMIUM) "Pro entitlement restored!" else "No active Pro purchase found."
                )
                is DomainResult.Failure -> showMessage(errorToMessage(res.error))
            }
        }
    }

    // ---- Backup & Reset ----

    suspend fun exportJsonBackup(): String = app.backupRepository.exportJsonBackupString()
    suspend fun exportCsvLogs(): String = app.backupRepository.exportCsvString()
    fun validateImport(rawJson: String): DomainResult<BackupPreview> = app.backupRepository.validateImportJson(rawJson)

    fun performImport(preview: BackupPreview, mode: ImportMode, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            when (val res = app.backupRepository.executeImport(preview, mode)) {
                is DomainResult.Success -> {
                    showMessage("Backup imported successfully")
                    onDone(true)
                }
                is DomainResult.Failure -> {
                    showMessage(errorToMessage(res.error))
                    onDone(false)
                }
            }
        }
    }

    fun resetAllData(onDone: () -> Unit = {}) {
        viewModelScope.launch {
            app.restTimerController.skip()
            saveLibStateJob?.cancel()
            _exerciseLibraryState.value = ExerciseLibraryState()
            app.backupRepository.resetAllLocalData()
            hasHandledInitialRecovery = false
            _uiState.update {
                it.copy(
                    activeWorkoutMinimized = true,
                    showRecoveryModal = false,
                    latestSummary = null,
                    showPaywallModal = false,
                    dismissedOverloadExercises = emptySet(),
                    exerciseLibraryState = ExerciseLibraryState(),
                    exerciseLibraryScrollIndex = 0,
                    exerciseLibraryScrollOffset = 0
                )
            }
            showMessage("All local data erased")
            onDone()
        }
    }

    fun showMessage(msg: String) {
        _uiState.update { it.copy(snackbarMessage = msg, lastDeletedSet = null) }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null, lastDeletedSet = null) }
    }

    private fun errorToMessage(err: DomainError): String = when (err) {
        is DomainError.ValidationError -> err.message
        is DomainError.NotFound -> "${err.entity} not found"
        is DomainError.StorageError -> err.message
        is DomainError.LimitExceeded -> err.message
        is DomainError.CorruptImport -> err.reason
        is DomainError.OfflineUnavailable -> err.message
    }

    private data class CorePrefsTuple(
        val seedReady: Boolean,
        val profileEntity: UserProfileEntity?,
        val settings: UserSettings,
        val tier: EntitlementTier,
        val override: com.gymledger.app.data.prefs.ScheduleOverridePrefs
    )

    private data class CatalogTuple(
        val exercises: List<Exercise>,
        val muscleGroups: List<MuscleGroup>,
        val equipment: List<Equipment>,
        val notes: Map<String, ExerciseNote>,
        val plans: List<WorkoutPlan>
    )

    private data class SessionTuple(
        val schedules: List<WorkoutSchedule>,
        val completed: List<WorkoutSession>,
        val inProgress: WorkoutSession?,
        val prs: List<PersonalRecord>,
        val timer: RestTimerState
    )

    class Factory(private val app: GymLedgerApp) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return GymLedgerViewModel(app) as T
        }
    }
}
