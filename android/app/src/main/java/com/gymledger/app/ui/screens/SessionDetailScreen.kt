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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.gymledger.app.domain.calc.GymCalculators
import com.gymledger.app.domain.model.WeightUnit
import com.gymledger.app.domain.model.WorkoutSession
import com.gymledger.app.domain.model.WorkoutSet
import com.gymledger.app.ui.components.formatDurationHuman
import com.gymledger.app.ui.theme.LocalGymColors
import com.gymledger.app.ui.viewmodel.MainUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SessionDetailScreen(
    uiState: MainUiState,
    session: WorkoutSession,
    onEditSet: (WorkoutSet) -> Unit,
    onUpdateNotes: (String) -> Unit,
    onDeleteSession: () -> Unit,
    onBack: () -> Unit
) {
    val unit = uiState.settings.weightUnit
    val unitLabel = if (unit == WeightUnit.KG) "kg" else "lb"
    var confirmDelete by remember { mutableStateOf(false) }
    var editingSet by remember { mutableStateOf<WorkoutSet?>(null) }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete Workout?") },
            text = { Text("This permanently removes '${session.name}' and recalculates affected Personal Records.") },
            confirmButton = {
                TextButton(
                    onClick = { confirmDelete = false; onDeleteSession() },
                    modifier = Modifier.testTag("detail_confirm_delete_btn")
                ) { Text("Delete", color = LocalGymColors.current.dangerRed) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } }
        )
    }

    editingSet?.let { set ->
        val displayW = GymCalculators.displayWeight(set.weightKg, set.enteredWeight, set.enteredUnit, unit)
        var wText by remember(set.id) { mutableStateOf(GymCalculators.formatWeight(displayW)) }
        var rText by remember(set.id) { mutableStateOf(set.reps.toString()) }
        AlertDialog(
            onDismissRequest = { editingSet = null },
            title = { Text("Edit Set ${set.setNumber}") },
            text = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = wText,
                        onValueChange = { wText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Weight ($unitLabel)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f).testTag("edit_set_weight_input")
                    )
                    OutlinedTextField(
                        value = rText,
                        onValueChange = { rText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Reps") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f).testTag("edit_set_reps_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val w = wText.toDoubleOrNull() ?: displayW
                        val r = rText.toIntOrNull() ?: set.reps
                        onEditSet(
                            set.copy(
                                enteredWeight = w,
                                enteredUnit = unit,
                                weightKg = GymCalculators.toCanonicalKg(w, unit),
                                reps = r
                            )
                        )
                        editingSet = null
                    },
                    modifier = Modifier.testTag("edit_set_save_btn")
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editingSet = null }) { Text("Cancel") } }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                },
                title = { Text(session.name, fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(
                        onClick = { confirmDelete = true },
                        modifier = Modifier.testTag("detail_delete_btn")
                    ) { Icon(Icons.Default.Delete, contentDescription = "Delete workout") }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Total Volume", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                GymCalculators.formatVolume(session.totalVolumeKg, unit),
                                style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.testTag("detail_total_volume")
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Duration", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(formatDurationHuman(session.durationSec), style = MaterialTheme.typography.titleLarge)
                        }
                    }
                }
            }

            items(session.exercises, key = { it.id }) { we ->
                val exName = uiState.exercisesById[we.exerciseId]?.name ?: we.exerciseId
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(exName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        we.sets.sortedBy { it.setNumber }.forEach { set ->
                            val dw = GymCalculators.displayWeight(set.weightKg, set.enteredWeight, set.enteredUnit, unit)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Set ${set.setNumber} (${set.setType.name.lowercase().replaceFirstChar { it.uppercase() }}, ${set.status.name.lowercase()}): " +
                                        "${if (set.weightKg <= 0.0) "Bodyweight" else "${GymCalculators.formatWeight(dw)} $unitLabel"} × ${set.reps}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { editingSet = set },
                                    modifier = Modifier.testTag("detail_edit_set_${we.orderIndex}_${set.setNumber}")
                                ) { Icon(Icons.Default.Edit, contentDescription = "Edit set") }
                            }
                        }
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(60.dp)) }
        }
    }
}
