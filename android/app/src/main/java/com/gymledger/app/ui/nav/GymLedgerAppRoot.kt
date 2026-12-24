package com.gymledger.app.ui.nav

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import com.gymledger.app.ui.screens.ExerciseDetailScreen
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.gymledger.app.domain.model.TimerPhase
import com.gymledger.app.ui.components.PaywallDialog
import com.gymledger.app.ui.components.RestTimerDock
import com.gymledger.app.ui.components.RestTimerSheet
import com.gymledger.app.ui.components.formatDurationMmSs
import com.gymledger.app.ui.screens.ActiveWorkoutScreen
import com.gymledger.app.ui.screens.AnalyticsScreen
import com.gymledger.app.ui.screens.BodyAndReportsScreen
import com.gymledger.app.ui.screens.CalculatorsScreen
import com.gymledger.app.ui.screens.DashboardScreen
import com.gymledger.app.ui.screens.ExerciseLibraryScreen
import com.gymledger.app.ui.screens.HistoryScreen
import com.gymledger.app.ui.screens.OnboardingScreen
import com.gymledger.app.ui.screens.PlanEditorScreen
import com.gymledger.app.ui.screens.PlannerScreen
import com.gymledger.app.ui.screens.ScheduleScreen
import com.gymledger.app.ui.screens.SessionDetailScreen
import com.gymledger.app.ui.screens.SettingsScreen
import com.gymledger.app.ui.screens.WorkoutSummaryScreen
import com.gymledger.app.ui.theme.LocalGymColors
import com.gymledger.app.ui.viewmodel.GymLedgerViewModel
import com.gymledger.app.ui.viewmodel.MainUiState

enum class AppTab(val label: String, val icon: ImageVector, val testTag: String) {
    HOME("Home", Icons.Default.Home, "nav_home"),
    PLANS("Plans", Icons.AutoMirrored.Filled.ListAlt, "nav_plans"),
    HISTORY("History", Icons.Default.History, "nav_history"),
    EXERCISES("Exercises", Icons.Default.FitnessCenter, "nav_exercises"),
    SETTINGS("Settings", Icons.Default.Settings, "nav_settings")
}

private sealed interface SubRoute {
    data object None : SubRoute
    data class PlanEditor(val planId: String?) : SubRoute
    data object Schedule : SubRoute
    data class SessionDetail(val sessionId: String) : SubRoute
    data object Analytics : SubRoute
    data class ReportsAndBody(val initialTab: Int = 0, val openLogInitially: Boolean = false) : SubRoute
    data object Calculators : SubRoute
    data class ExerciseDetail(val exerciseId: String) : SubRoute
}

@Composable
fun GymLedgerAppRoot(
    vm: GymLedgerViewModel,
    uiState: MainUiState
) {
    if (uiState.isLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    if (!uiState.isOnboardingDone) {
        OnboardingScreen(
            onComplete = vm::completeOnboarding,
            onSkip = vm::skipOnboarding
        )
        return
    }

    var currentTab by remember { mutableStateOf(AppTab.HOME) }
    var subRoute by remember { mutableStateOf<SubRoute>(SubRoute.None) }
    var showTimerSheet by remember { mutableStateOf(false) }

    BackHandler(enabled = subRoute != SubRoute.None) {
        subRoute = SubRoute.None
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(uiState.snackbarMessage, uiState.lastDeletedSet) {
        val msg = uiState.snackbarMessage ?: return@LaunchedEffect
        val actionLabel = if (uiState.lastDeletedSet != null) "Undo" else null
        val res = snackbarHostState.showSnackbar(
            message = msg,
            actionLabel = actionLabel,
            duration = if (actionLabel != null) SnackbarDuration.Long else SnackbarDuration.Short
        )
        if (res == SnackbarResult.ActionPerformed && uiState.lastDeletedSet != null) {
            vm.undoDeleteSet()
        } else {
            vm.clearSnackbar()
        }
    }

    // Paywall dialog (Phase 2)
    if (uiState.showPaywallModal) {
        PaywallDialog(
            message = uiState.paywallMessage,
            plans = uiState.billingPlans,
            isOnline = uiState.isOnlineNow,
            onPurchase = vm::purchasePlan,
            onRestore = vm::restorePurchases,
            onDismiss = vm::dismissPaywall
        )
    }

    // Crash Recovery Modal (SCR-09B)
    if (uiState.showRecoveryModal && uiState.inProgressSession != null) {
        val active = uiState.inProgressSession
        val loggedCount = active.exercises.sumOf { e -> e.sets.count { it.status.name == "COMPLETED" } }
        AlertDialog(
            onDismissRequest = {},
            title = { Text("Resume Active Workout?") },
            text = {
                Text("Unfinished workout found: '${active.name}' ($loggedCount set${if (loggedCount == 1) "" else "s"} logged).")
            },
            confirmButton = {
                Button(
                    onClick = vm::resumeActiveWorkout,
                    modifier = Modifier.testTag("crash_recovery_resume_btn")
                ) { Text("Resume Workout") }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = vm::dismissRecoveryDiscard,
                    modifier = Modifier.testTag("crash_recovery_discard_btn")
                ) { Text("Discard", color = LocalGymColors.current.dangerRed) }
            }
        )
    }

    // Expanded Rest Timer Sheet (CMP-02)
    if (showTimerSheet && uiState.restTimer.phase != TimerPhase.IDLE) {
        RestTimerSheet(
            state = uiState.restTimer,
            onDismiss = { showTimerSheet = false },
            onPause = vm::pauseRestTimer,
            onResume = vm::resumeRestTimer,
            onAdjust = vm::adjustRestTimer,
            onReset = vm::resetRestTimer,
            onSkip = vm::skipRestTimer,
            onStartPreset = { sec -> vm.startRestTimer(sec, uiState.restTimer.exerciseName) }
        )
    }

    val timerVisible = uiState.restTimer.phase == TimerPhase.RUNNING ||
        uiState.restTimer.phase == TimerPhase.PAUSED ||
        uiState.restTimer.phase == TimerPhase.COMPLETED

    // Post-Workout Summary Overlay (SCR-10)
    val latestSummary = uiState.latestSummary
    if (latestSummary != null && subRoute == SubRoute.None) {
        WorkoutSummaryScreen(
            summary = latestSummary,
            displayUnit = uiState.settings.weightUnit,
            onSaveNotes = { vm.updateHistoricalNotes(latestSummary.session.id, it) },
            onDone = {
                vm.clearLatestSummary()
                currentTab = AppTab.HOME
            }
        )
        return
    }

    // Full-screen Active Workout Overlay (SCR-09)
    val activeSession = uiState.inProgressSession
    if (activeSession != null && !uiState.activeWorkoutMinimized && subRoute !is SubRoute.Calculators && subRoute !is SubRoute.ExerciseDetail) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (timerVisible) {
                    RestTimerDock(
                        state = uiState.restTimer,
                        onExpand = { showTimerSheet = true },
                        onAdjust = vm::adjustRestTimer,
                        onSkip = vm::skipRestTimer
                    )
                }
            }
        ) { inner ->
            Box(modifier = Modifier.fillMaxSize().padding(bottom = inner.calculateBottomPadding())) {
                ActiveWorkoutScreen(
                    uiState = uiState,
                    session = activeSession,
                    onMinimize = vm::minimizeActiveWorkout,
                    onFinish = { action -> vm.finishActiveWorkout(action) {} },
                    onAbandon = { vm.abandonActiveWorkout() },
                    onUpsertSet = vm::upsertSet,
                    onAddSet = vm::addSet,
                    onDeleteSet = vm::deleteSetWithUndo,
                    onAddExercise = vm::addExerciseToActiveSession,
                    onRemoveExercise = vm::removeExerciseFromActiveSession,
                    onSwapExercise = vm::swapExercise,
                    onUpdateSessionNotes = vm::updateActiveSessionNotes,
                    onUpdateExerciseNotes = vm::updateWorkoutExerciseNotes,
                    onSavePinnedNote = vm::saveExerciseNote,
                    onSetCustomRest = vm::setExerciseCustomRest,
                    onAcceptOverload = vm::acceptOverloadSuggestion,
                    onDismissOverload = vm::dismissOverloadSuggestion,
                    onOpenCalculators = { subRoute = SubRoute.Calculators },
                    onOpenExerciseDetail = { exId -> subRoute = SubRoute.ExerciseDetail(exId) },
                    getAlternatives = vm::getAlternatives,
                    bottomOverlayPaddingDp = if (timerVisible) 64 else 0
                )
            }
        }
        return
    }

    // Adaptive Shell (< 600dp BottomBar, >= 600dp NavigationRail)
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        val mainContent: @Composable () -> Unit = {
            when (val r = subRoute) {
                is SubRoute.PlanEditor -> {
                    val existing = r.planId?.let { id -> uiState.plans.firstOrNull { it.id == id } }
                    PlanEditorScreen(
                        uiState = uiState,
                        existingPlan = existing,
                        onSave = { plan, days, cb -> vm.savePlan(plan, days, cb) },
                        onCancel = { subRoute = SubRoute.None }
                    )
                }
                SubRoute.Schedule -> ScheduleScreen(
                    uiState = uiState,
                    onSaveWeekdays = vm::saveWeekdaySchedule,
                    onSaveRotation = vm::saveRotationSchedule,
                    onBack = { subRoute = SubRoute.None }
                )
                is SubRoute.SessionDetail -> {
                    val sess = uiState.completedSessions.firstOrNull { it.id == r.sessionId }
                    if (sess == null) {
                        subRoute = SubRoute.None
                    } else {
                        SessionDetailScreen(
                            uiState = uiState,
                            session = sess,
                            onEditSet = { set -> vm.editHistoricalSet(sess.id, set) },
                            onUpdateNotes = { notes -> vm.updateHistoricalNotes(sess.id, notes) },
                            onDeleteSession = { vm.deleteHistoricalSession(sess.id) { subRoute = SubRoute.None } },
                            onBack = { subRoute = SubRoute.None }
                        )
                    }
                }
                SubRoute.Analytics -> AnalyticsScreen(
                    uiState = uiState,
                    getProgression = vm::getProgression,
                    getWeeklyVolumeTrend = vm::getWeeklyVolumeTrend,
                    getMuscleDistribution = vm::getMuscleDistribution,
                    onOpenReports = { subRoute = SubRoute.ReportsAndBody(initialTab = 0) },
                    onBack = { subRoute = SubRoute.None }
                )
                is SubRoute.ReportsAndBody -> BodyAndReportsScreen(
                    uiState = uiState,
                    initialTab = r.initialTab,
                    openLogDialogInitially = r.openLogInitially,
                    buildPeriodReport = vm::buildPeriodReport,
                    exportReportText = vm::exportPeriodReportText,
                    onSaveBodySpecs = vm::saveProfileBodySpecs,
                    onSaveMeasurement = vm::saveBodyMeasurement,
                    onDeleteMeasurement = vm::deleteBodyMeasurement,
                    onBack = { subRoute = SubRoute.None },
                    onShowMessage = vm::showMessage
                )
                SubRoute.Calculators -> CalculatorsScreen(
                    uiState = uiState,
                    onBack = { subRoute = SubRoute.None }
                )
                is SubRoute.ExerciseDetail -> {
                    val ex = uiState.exercisesById[r.exerciseId]
                    if (ex == null) {
                        subRoute = SubRoute.None
                    } else {
                        ExerciseDetailScreen(
                            uiState = uiState,
                            exercise = ex,
                            onSelectAlternative = { altId -> subRoute = SubRoute.ExerciseDetail(altId) },
                            onToggleArchive = vm::setExerciseArchived,
                            onBack = { subRoute = SubRoute.None }
                        )
                    }
                }
                SubRoute.None -> when (currentTab) {
                    AppTab.HOME -> DashboardScreen(
                        uiState = uiState,
                        onStartPlannedWorkout = { vm.startWorkout(it) },
                        onStartEmptyWorkout = { vm.startWorkout(null, "Quick Workout") },
                        onResumeActiveWorkout = vm::resumeActiveWorkout,
                        onDiscardActiveWorkout = vm::dismissRecoveryDiscard,
                        onCreateFirstRoutine = {
                            vm.attemptCreateNewRoutine { subRoute = SubRoute.PlanEditor(null) }
                        },
                        onBrowseLibrary = { currentTab = AppTab.EXERCISES },
                        onOpenCalculators = { subRoute = SubRoute.Calculators },
                        onOpenSessionDetail = { subRoute = SubRoute.SessionDetail(it) },
                        onOpenAnalytics = { subRoute = SubRoute.Analytics },
                        onOpenReportsAndBody = { tab, openLog -> subRoute = SubRoute.ReportsAndBody(tab, openLog) },
                        onDismissMissed = vm::dismissMissedSession,
                        onShiftWeekForward = vm::shiftWeekForward
                    )
                    AppTab.PLANS -> PlannerScreen(
                        uiState = uiState,
                        onCreateRoutine = {
                            vm.attemptCreateNewRoutine { subRoute = SubRoute.PlanEditor(null) }
                        },
                        onEditRoutine = { subRoute = SubRoute.PlanEditor(it) },
                        onDuplicateRoutine = { vm.duplicatePlan(it) },
                        onDeleteRoutine = vm::deletePlan,
                        onStartRoutine = { vm.startWorkout(it) },
                        onOpenSchedule = { subRoute = SubRoute.Schedule },
                        onCloneStarter = vm::cloneStarterPlan
                    )
                    AppTab.HISTORY -> HistoryScreen(
                        uiState = uiState,
                        onOpenSessionDetail = { subRoute = SubRoute.SessionDetail(it) },
                        onOpenAnalytics = { subRoute = SubRoute.Analytics },
                        onOpenReports = { subRoute = SubRoute.ReportsAndBody(initialTab = 0) }
                    )
                    AppTab.EXERCISES -> ExerciseLibraryScreen(
                        uiState = uiState,
                        onOpenExerciseDetail = { exId -> subRoute = SubRoute.ExerciseDetail(exId) },
                        onSaveCustomExercise = vm::saveCustomExercise,
                        onToggleArchive = vm::setExerciseArchived,
                        onUpdateLibraryState = vm::updateExerciseLibraryState,
                        onResetLibraryFilters = vm::resetExerciseLibraryFilters,
                        onSaveLibraryScroll = vm::saveExerciseLibraryScroll
                    )
                    AppTab.SETTINGS -> SettingsScreen(
                        uiState = uiState,
                        onUpdateSettings = vm::updateSettings,
                        onOpenPaywall = { vm.openPaywall() },
                        onExportJson = vm::exportJsonBackup,
                        onExportCsv = vm::exportCsvLogs,
                        onExportBodyCsv = vm::exportBodyMeasurementsCsv,
                        onOpenBodyAndReports = { subRoute = SubRoute.ReportsAndBody(initialTab = 1) },
                        onValidateImport = vm::validateImport,
                        onPerformImport = vm::performImport,
                        onResetAllData = {
                            vm.resetAllData {
                                currentTab = AppTab.HOME
                                subRoute = SubRoute.None
                            }
                        },
                        onShowMessage = vm::showMessage
                    )
                }
            }
        }

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                Column {
                    // Minimized Active Workout Pill
                    if (activeSession != null && uiState.activeWorkoutMinimized && subRoute == SubRoute.None) {
                        val elapsed = ((System.currentTimeMillis() - activeSession.startedAt) / 1000L).coerceAtLeast(0L).toInt()
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { vm.resumeActiveWorkout() }
                                .testTag("minimized_workout_pill")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .padding(end = 6.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.secondary)
                                            .padding(4.dp)
                                    )
                                    Icon(Icons.Default.PlayArrow, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        "Workout in Progress: ${activeSession.name}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    formatDurationMmSs(elapsed),
                                    style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    // Persistent Rest Timer Dock (CMP-01)
                    if (timerVisible) {
                        RestTimerDock(
                            state = uiState.restTimer,
                            onExpand = { showTimerSheet = true },
                            onAdjust = vm::adjustRestTimer,
                            onSkip = vm::skipRestTimer
                        )
                    }

                    if (!useRail && subRoute == SubRoute.None) {
                        NavigationBar {
                            AppTab.entries.forEach { tab ->
                                NavigationBarItem(
                                    selected = currentTab == tab,
                                    onClick = { currentTab = tab; subRoute = SubRoute.None },
                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                    label = { Text(tab.label) },
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = innerPadding.calculateBottomPadding())
            ) {
                if (useRail && subRoute == SubRoute.None) {
                    NavigationRail {
                        Spacer(modifier = Modifier.height(12.dp))
                        AppTab.entries.forEach { tab ->
                            NavigationRailItem(
                                selected = currentTab == tab,
                                onClick = { currentTab = tab; subRoute = SubRoute.None },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
                Box(modifier = Modifier.weight(1f)) {
                    mainContent()
                }
            }
        }
    }
}
