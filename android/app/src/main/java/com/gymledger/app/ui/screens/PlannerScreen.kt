package com.gymledger.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.gymledger.app.domain.engine.StarterPlanSpec
import com.gymledger.app.domain.engine.StarterTemplates
import com.gymledger.app.domain.model.EntitlementTier
import com.gymledger.app.domain.model.ScheduleMode
import com.gymledger.app.domain.model.WorkoutPlan
import com.gymledger.app.ui.theme.LocalGymColors
import com.gymledger.app.ui.viewmodel.MainUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlannerScreen(
    uiState: MainUiState,
    onCreateRoutine: () -> Unit,
    onEditRoutine: (String) -> Unit,
    onDuplicateRoutine: (String) -> Unit,
    onDeleteRoutine: (String) -> Unit,
    onStartRoutine: (String) -> Unit,
    onOpenSchedule: () -> Unit,
    onCloneStarter: (StarterPlanSpec) -> Unit
) {
    var segment by remember { mutableIntStateOf(0) } // 0 = My Routines, 1 = Starter Templates
    var pendingDeletePlan by remember { mutableStateOf<WorkoutPlan?>(null) }

    val dayLabels = mapOf(1 to "Mon", 2 to "Tue", 3 to "Wed", 4 to "Thu", 5 to "Fri", 6 to "Sat", 7 to "Sun")

    pendingDeletePlan?.let { plan ->
        AlertDialog(
            onDismissRequest = { pendingDeletePlan = null },
            title = { Text("Delete '${plan.name}'?") },
            text = { Text("Past workout history will remain preserved.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteRoutine(plan.id)
                        pendingDeletePlan = null
                    },
                    modifier = Modifier.testTag("planner_confirm_delete_btn")
                ) { Text("Delete", color = LocalGymColors.current.dangerRed) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeletePlan = null }) { Text("Cancel") }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Workout Plans", fontWeight = FontWeight.Bold)
                        if (uiState.entitlementTier == EntitlementTier.FREE) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = MaterialTheme.shapes.small
                            ) {
                                Text(
                                    "${uiState.plans.size} / ${uiState.freePlanLimit}",
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp).testTag("planner_tier_count"),
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                },
                actions = {
                    IconButton(onClick = onOpenSchedule, modifier = Modifier.testTag("planner_schedule_btn")) {
                        Icon(Icons.Default.CalendarMonth, contentDescription = "Schedule")
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onCreateRoutine,
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("New Routine") },
                modifier = Modifier.testTag("planner_new_routine_btn")
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = segment == 0,
                    onClick = { segment = 0 },
                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                    modifier = Modifier.testTag("planner_tab_mine")
                ) { Text("My Routines") }
                SegmentedButton(
                    selected = segment == 1,
                    onClick = { segment = 1 },
                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                    modifier = Modifier.testTag("planner_tab_templates")
                ) { Text("Starter Templates") }
            }

            if (segment == 0) {
                if (uiState.plans.isEmpty()) {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("No routines yet", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Create a custom routine or clone one from Starter Templates.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(uiState.plans, key = { it.id }) { plan ->
                            val planScheds = uiState.schedules.filter { it.planId == plan.id && it.isActive }
                            val schedLabel = when {
                                planScheds.any { it.scheduleMode == ScheduleMode.WEEKDAY } ->
                                    planScheds.mapNotNull { it.dayOfWeek?.let { d -> dayLabels[d] } }.joinToString(", ")
                                planScheds.any { it.scheduleMode == ScheduleMode.ROTATION } ->
                                    "Rotation Day ${planScheds.first().rotationOrder}"
                                else -> "Unscheduled"
                            }
                            Card(
                                modifier = Modifier.fillMaxWidth().testTag("plan_card_${plan.name}"),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(plan.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            Text(
                                                "${plan.splitType.displayName} • ${plan.exercises.size} exercises • $schedLabel",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Row {
                                            IconButton(
                                                onClick = { onEditRoutine(plan.id) },
                                                modifier = Modifier.testTag("plan_edit_${plan.name}")
                                            ) { Icon(Icons.Default.Edit, contentDescription = "Edit") }
                                            IconButton(
                                                onClick = { onDuplicateRoutine(plan.id) },
                                                modifier = Modifier.testTag("plan_dup_${plan.name}")
                                            ) { Icon(Icons.Default.ContentCopy, contentDescription = "Duplicate") }
                                            IconButton(
                                                onClick = { pendingDeletePlan = plan },
                                                modifier = Modifier.testTag("plan_del_${plan.name}")
                                            ) { Icon(Icons.Default.Delete, contentDescription = "Delete") }
                                        }
                                    }
                                    Button(
                                        onClick = { onStartRoutine(plan.id) },
                                        modifier = Modifier.fillMaxWidth().testTag("plan_start_${plan.name}")
                                    ) {
                                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Start Workout")
                                    }
                                }
                            }
                        }
                        item { Spacer(modifier = Modifier.height(80.dp)) }
                    }
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    StarterTemplates.allSplits.forEach { bundle ->
                        item {
                            Text(
                                bundle.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                        }
                        items(bundle.plans) { spec ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(spec.name, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            "${spec.exercises.size} exercises • ${spec.notes}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    OutlinedButton(onClick = { onCloneStarter(spec) }) {
                                        Text("Add")
                                    }
                                }
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(80.dp)) }
                }
            }
        }
    }
}
