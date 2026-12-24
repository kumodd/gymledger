package com.gymledger.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.gymledger.app.domain.model.ScheduleMode
import com.gymledger.app.ui.viewmodel.MainUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleScreen(
    uiState: MainUiState,
    onSaveWeekdays: (Map<Int, String?>) -> Unit,
    onSaveRotation: (List<String>) -> Unit,
    onBack: () -> Unit
) {
    var mode by remember {
        mutableIntStateOf(
            if (uiState.schedules.any { it.scheduleMode == ScheduleMode.ROTATION }) 1 else 0
        )
    }
    val dayNames = listOf(1 to "Monday", 2 to "Tuesday", 3 to "Wednesday", 4 to "Thursday", 5 to "Friday", 6 to "Saturday", 7 to "Sunday")
    val dayMap = remember(uiState.schedules) {
        mutableStateMapOf<Int, String?>().apply {
            uiState.schedules.filter { it.scheduleMode == ScheduleMode.WEEKDAY && it.dayOfWeek != null }
                .forEach { put(it.dayOfWeek!!, it.planId) }
        }
    }
    val rotationList = remember(uiState.schedules, uiState.plans) {
        mutableStateListOf<String>().apply {
            val saved = uiState.schedules
                .filter { it.scheduleMode == ScheduleMode.ROTATION && it.rotationOrder != null }
                .sortedBy { it.rotationOrder }
                .map { it.planId }
            if (saved.isNotEmpty()) addAll(saved) else addAll(uiState.plans.map { it.id })
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Workout Schedule") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                }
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
                    selected = mode == 0,
                    onClick = { mode = 0 },
                    shape = SegmentedButtonDefaults.itemShape(0, 2)
                ) { Text("Fixed Weekdays") }
                SegmentedButton(
                    selected = mode == 1,
                    onClick = { mode = 1 },
                    shape = SegmentedButtonDefaults.itemShape(1, 2)
                ) { Text("Rotating Sequence") }
            }

            if (mode == 0) {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                    items(dayNames) { (dow, label) ->
                        var expanded by remember { mutableStateOf(false) }
                        val selectedPlanName = dayMap[dow]?.let { id ->
                            uiState.plans.firstOrNull { it.id == id }?.name
                        } ?: "Rest Day"
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(label, style = MaterialTheme.typography.titleMedium)
                                OutlinedButton(onClick = { expanded = true }) {
                                    Text(selectedPlanName)
                                }
                                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                                    DropdownMenuItem(
                                        text = { Text("Rest Day") },
                                        onClick = { dayMap[dow] = null; expanded = false }
                                    )
                                    uiState.plans.forEach { plan ->
                                        DropdownMenuItem(
                                            text = { Text(plan.name) },
                                            onClick = { dayMap[dow] = plan.id; expanded = false }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                Button(
                    onClick = { onSaveWeekdays(dayMap.toMap()); onBack() },
                    modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp).height(50.dp).testTag("schedule_save_btn")
                ) { Text("Save Weekday Schedule") }
            } else {
                Text(
                    "Missed days automatically hold your place in the rotation.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                    itemsIndexed(rotationList) { idx, planId ->
                        val planName = uiState.plans.firstOrNull { it.id == planId }?.name ?: planId
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Day ${idx + 1}: $planName", style = MaterialTheme.typography.titleMedium)
                                Row {
                                    IconButton(
                                        enabled = idx > 0,
                                        onClick = {
                                            val tmp = rotationList[idx]
                                            rotationList[idx] = rotationList[idx - 1]
                                            rotationList[idx - 1] = tmp
                                        }
                                    ) { Icon(Icons.Default.ArrowUpward, contentDescription = "Move Up") }
                                    IconButton(
                                        enabled = idx < rotationList.lastIndex,
                                        onClick = {
                                            val tmp = rotationList[idx]
                                            rotationList[idx] = rotationList[idx + 1]
                                            rotationList[idx + 1] = tmp
                                        }
                                    ) { Icon(Icons.Default.ArrowDownward, contentDescription = "Move Down") }
                                }
                            }
                        }
                    }
                }
                Button(
                    onClick = { onSaveRotation(rotationList.toList()); onBack() },
                    modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp).height(50.dp)
                ) { Text("Save Rotation Order") }
            }
            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}
