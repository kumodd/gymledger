package com.gymledger.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.gymledger.app.ui.theme.MonoLabelStyle
import com.gymledger.app.domain.calc.GymCalculators
import com.gymledger.app.domain.model.WorkoutSession
import com.gymledger.app.ui.components.OfflineReadyBadge
import com.gymledger.app.ui.components.PrBadge
import com.gymledger.app.ui.components.formatDurationHuman
import com.gymledger.app.ui.theme.LocalGymColors
import com.gymledger.app.ui.viewmodel.MainUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    uiState: MainUiState,
    onStartPlannedWorkout: (String) -> Unit,
    onStartEmptyWorkout: () -> Unit,
    onResumeActiveWorkout: () -> Unit,
    onDiscardActiveWorkout: () -> Unit,
    onCreateFirstRoutine: () -> Unit,
    onBrowseLibrary: () -> Unit,
    onOpenCalculators: () -> Unit,
    onOpenSessionDetail: (String) -> Unit,
    onOpenAnalytics: () -> Unit,
    onOpenReportsAndBody: (initialTab: Int, openLog: Boolean) -> Unit,
    onDismissMissed: (Long) -> Unit,
    onShiftWeekForward: () -> Unit
) {
    val greeting = uiState.profile?.displayName?.let { "Hi, $it" } ?: "GymLedger"
    val todayPlan = uiState.weeklySnapshot.todayPlanId?.let { id ->
        uiState.plans.firstOrNull { it.id == id }
    }
    val hasHistory = uiState.completedSessions.isNotEmpty()
    val hasPlans = uiState.plans.isNotEmpty()
    var confirmDiscardRecovery by remember { mutableStateOf(false) }

    if (confirmDiscardRecovery) {
        AlertDialog(
            onDismissRequest = { confirmDiscardRecovery = false },
            title = { Text("Discard Unfinished Workout?") },
            text = { Text("All logged sets from this active session will be permanently discarded.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDiscardRecovery = false
                        onDiscardActiveWorkout()
                    },
                    modifier = Modifier.testTag("recovery_confirm_discard_btn")
                ) { Text("Discard", color = LocalGymColors.current.dangerRed) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDiscardRecovery = false }) { Text("Cancel") }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(greeting, fontWeight = FontWeight.Bold)
                        OfflineReadyBadge()
                    }
                },
                actions = {
                    IconButton(
                        onClick = { onOpenReportsAndBody(0, false) },
                        modifier = Modifier.testTag("dashboard_reports_icon_btn")
                    ) {
                        Icon(Icons.Default.Assessment, contentDescription = "Body & Reports")
                    }
                    IconButton(
                        onClick = onOpenCalculators,
                        modifier = Modifier.testTag("dashboard_calculators_btn")
                    ) {
                        Icon(Icons.Default.Calculate, contentDescription = "Gym Calculators")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Priority A: Active Workout Resume Banner
            uiState.inProgressSession?.let { active ->
                val doneSets = active.exercises.sumOf { e -> e.sets.count { it.status.name == "COMPLETED" } }
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dashboard_resume_banner"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "Workout in Progress: ${active.name}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "$doneSets set${if (doneSets == 1) "" else "s"} logged • Auto-saved locally",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onResumeActiveWorkout,
                                modifier = Modifier.weight(1f).testTag("dashboard_resume_btn")
                            ) {
                                Text("Resume Workout")
                            }
                            OutlinedButton(
                                onClick = { confirmDiscardRecovery = true },
                                modifier = Modifier.testTag("dashboard_discard_btn")
                            ) {
                                Text("Discard")
                            }
                        }
                    }
                }
            }

            // Priority B: Missed Session Card (FR-018)
            uiState.weeklySnapshot.missedYesterday?.let { missed ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("missed_session_card"),
                    colors = CardDefaults.cardColors(containerColor = LocalGymColors.current.warmupAmber.copy(alpha = 0.12f)),
                    border = BorderStroke(1.dp, LocalGymColors.current.warmupAmber.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = LocalGymColors.current.warmupAmber, modifier = Modifier.size(18.dp))
                            Text(
                                "Missed ${missed.planName} yesterday",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onStartPlannedWorkout(missed.planId) },
                                modifier = Modifier.testTag("missed_do_today_btn")
                            ) { Text("Do Missed", style = MaterialTheme.typography.labelSmall) }
                            OutlinedButton(
                                onClick = onShiftWeekForward,
                                modifier = Modifier.testTag("missed_shift_week_btn")
                            ) { Text("Shift +1d", style = MaterialTheme.typography.labelSmall) }
                            TextButton(
                                onClick = { onDismissMissed(missed.missedEpochDay) },
                                modifier = Modifier.testTag("missed_skip_btn")
                            ) { Text("Skip", style = MaterialTheme.typography.labelSmall) }
                        }
                    }
                }
            }

            // Empty State (FR-008): Zero completed sessions AND no plans
            if (!hasHistory && !hasPlans) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dashboard_empty_state"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.FitnessCenter,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(36.dp)
                        )
                        Text("Ready for your first session?", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Build a reusable routine, jump straight into an empty workout, or explore 110+ offline exercises.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = onCreateFirstRoutine,
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("empty_create_routine_btn")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Create Your First Routine")
                        }
                        OutlinedButton(
                            onClick = onStartEmptyWorkout,
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("empty_quick_start_btn")
                        ) {
                            Text("Start a Quick Empty Workout")
                        }
                        TextButton(
                            onClick = onBrowseLibrary,
                            modifier = Modifier.fillMaxWidth().testTag("empty_browse_library_btn")
                        ) {
                            Text("Browse Exercise Library")
                        }
                    }
                }
            } else {
                // Hero Card: Today's Planned Workout (or Rest Day)
                val heroGym = LocalGymColors.current
                Card(
                    modifier = Modifier.fillMaxWidth().testTag("dashboard_hero_card"),
                    colors = CardDefaults.cardColors(containerColor = androidx.compose.ui.graphics.Color.Transparent),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    listOf(heroGym.heroGradientStart, heroGym.heroGradientEnd)
                                )
                            )
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (todayPlan != null) {
                            Text("TODAY'S WORKOUT", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            Text(todayPlan.name, style = MaterialTheme.typography.titleLarge)
                            Text(
                                "${todayPlan.exercises.size} exercises • ${todayPlan.splitType.displayName}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            val previewNames = todayPlan.exercises.take(3).mapNotNull {
                                uiState.exercisesById[it.exerciseId]?.name
                            }
                            if (previewNames.isNotEmpty()) {
                                Text(
                                    previewNames.joinToString(" • "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Button(
                                onClick = { onStartPlannedWorkout(todayPlan.id) },
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("dashboard_start_today_btn")
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Start ${todayPlan.name}")
                            }
                        } else {
                            Text("REST DAY", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                            Text("Recovery counts", style = MaterialTheme.typography.titleLarge)
                            Text(
                                "No routine scheduled today. You can still start any routine or a quick empty session.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            val fallbackPlan = uiState.plans.firstOrNull()
                            if (fallbackPlan != null) {
                                Button(
                                    onClick = { onStartPlannedWorkout(fallbackPlan.id) },
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("dashboard_start_any_btn")
                                ) {
                                    Text("Start ${fallbackPlan.name}")
                                }
                            }
                        }
                        OutlinedButton(
                            onClick = onStartEmptyWorkout,
                            modifier = Modifier.fillMaxWidth().height(44.dp).testTag("dashboard_quick_start_btn")
                        ) {
                            Text("Quick Start Empty Workout")
                        }
                    }
                }

                // Quick Actions Strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionTile(
                        icon = Icons.Default.FlashOn,
                        label = "Empty Session",
                        onClick = onStartEmptyWorkout,
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionTile(
                        icon = Icons.Default.Calculate,
                        label = "Plate Calc",
                        onClick = onOpenCalculators,
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionTile(
                        icon = Icons.Default.BarChart,
                        label = "Progress",
                        onClick = onOpenAnalytics,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Weekly Schedule & Consistency Strip (shown when history exists or plans exist)
                if (hasHistory || uiState.schedules.isNotEmpty()) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "${uiState.weeklySnapshot.completedThisWeek} / ${uiState.weeklySnapshot.weeklyTarget} workouts this week",
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.testTag("dashboard_weekly_count")
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Default.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = LocalGymColors.current.warmupAmber,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        "${uiState.weeklySnapshot.activeWeeklyStreak}w streak",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                uiState.weeklySnapshot.weekDays.forEach { day ->
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    when {
                                                        day.isCompleted -> MaterialTheme.colorScheme.secondary
                                                        day.isToday -> MaterialTheme.colorScheme.primaryContainer
                                                        else -> MaterialTheme.colorScheme.surfaceVariant
                                                    }
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (day.isCompleted) {
                                                Icon(
                                                    Icons.Default.Check,
                                                    contentDescription = "Completed",
                                                    tint = MaterialTheme.colorScheme.onSecondary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            } else {
                                                Text(
                                                    day.label,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = if (day.isToday) FontWeight.Bold else FontWeight.Normal,
                                                    color = if (day.isToday) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Box(
                                            modifier = Modifier
                                                .size(5.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (day.plannedPlanId != null) MaterialTheme.colorScheme.primary
                                                    else androidx.compose.ui.graphics.Color.Transparent
                                                )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Recent Activity (last 3)
                if (hasHistory) {
                    Text("Recent Workouts", style = MaterialTheme.typography.titleMedium)
                    uiState.completedSessions.take(3).forEach { session ->
                        RecentSessionRow(
                            session = session,
                            unit = uiState.settings.weightUnit,
                            onClick = { onOpenSessionDetail(session.id) }
                        )
                    }

                    // Phase 2 Summary Cards: Recent PRs & Muscle Volume
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Card(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onOpenAnalytics() }
                                .testTag("dashboard_prs_card"),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Recent PRs", style = MaterialTheme.typography.labelLarge)
                                val topPrs = uiState.personalRecords.take(2)
                                if (topPrs.isEmpty()) {
                                    Text("No PRs yet", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                } else {
                                    topPrs.forEach { pr ->
                                        val exName = uiState.exercisesById[pr.exerciseId]?.name ?: pr.exerciseId
                                        PrBadge("${exName.take(12)} • ${GymCalculators.formatWeight(GymCalculators.kgToUnit(pr.value, uiState.settings.weightUnit))}")
                                    }
                                }
                            }
                        }
                        Card(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onOpenAnalytics() }
                                .testTag("dashboard_volume_card"),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Weekly Volume", style = MaterialTheme.typography.labelLarge)
                                val weeklySets = uiState.completedSessions.take(7).sumOf { s ->
                                    s.exercises.sumOf { e -> e.sets.count { it.status.name == "COMPLETED" && it.setType.name == "WORKING" } }
                                }
                                Text(
                                    "$weeklySets working sets",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text("Tap for Analytics", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            // Compact Body & Weekly Check-In Card (visible in both empty and active states)
            val checkIn = uiState.weeklyCheckInStatus
            val latestWtKg = checkIn.latestMeasurement?.weightKg
            val bodyUnit = uiState.settings.weightUnit
            val bodyUnitLabel = if (bodyUnit == com.gymledger.app.domain.model.WeightUnit.KG) "kg" else "lb"
            val effectiveHt = checkIn.latestMeasurement?.heightCm ?: uiState.profile?.heightCm
            val currentBmi = GymCalculators.calculateBmi(latestWtKg, effectiveHt)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dashboard_body_card"),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, LocalGymColors.current.cardBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(
                                Icons.Default.MonitorWeight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Text("Body & Reports", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                val summaryLine = buildList {
                                    latestWtKg?.let { add("${GymCalculators.formatWeight(GymCalculators.kgToUnit(it, bodyUnit))} $bodyUnitLabel") }
                                    currentBmi?.let { add("BMI ${it.bmi}") }
                                    add(if (checkIn.loggedThisWeek) "Checked in ✓" else "Check-in due")
                                }.joinToString(" • ")
                                Text(summaryLine, style = MonoLabelStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { onOpenReportsAndBody(1, true) },
                            modifier = Modifier.weight(1f).testTag("dashboard_log_body_btn")
                        ) { Text("Log Check-In") }
                        Button(
                            onClick = { onOpenReportsAndBody(0, false) },
                            modifier = Modifier.weight(1f).testTag("dashboard_open_reports_btn")
                        ) { Text("Reports") }
                    }
                }
            }

            Spacer(modifier = Modifier.height(80.dp))
        }
    }
}

@Composable
private fun QuickActionTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, LocalGymColors.current.cardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
        }
    }
}

@Composable
private fun RecentSessionRow(
    session: WorkoutSession,
    unit: com.gymledger.app.domain.model.WeightUnit,
    onClick: () -> Unit
) {
    val dateFmt = remember { SimpleDateFormat("EEE, MMM d", Locale.US) }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(session.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    "${dateFmt.format(Date(session.startedAt))} • ${formatDurationHuman(session.durationSec)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Text(
                    text = GymCalculators.formatVolume(session.totalVolumeKg, unit),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum")
                )
            }
        }
    }
}
