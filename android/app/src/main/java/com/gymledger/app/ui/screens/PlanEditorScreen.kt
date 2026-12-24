package com.gymledger.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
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
import com.gymledger.app.domain.model.DomainError
import com.gymledger.app.domain.model.DomainResult
import com.gymledger.app.domain.model.Exercise
import com.gymledger.app.domain.model.ExerciseCategory
import com.gymledger.app.domain.model.ExerciseType
import com.gymledger.app.domain.model.SplitType
import com.gymledger.app.domain.model.WeightUnit
import com.gymledger.app.domain.model.WorkoutPlan
import com.gymledger.app.domain.model.WorkoutPlanExercise
import com.gymledger.app.ui.viewmodel.MainUiState
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlanEditorScreen(
    uiState: MainUiState,
    existingPlan: WorkoutPlan?,
    onSave: (WorkoutPlan, List<Int>, (DomainResult<WorkoutPlan>) -> Unit) -> Unit,
    onCancel: () -> Unit
) {
    val unit = uiState.settings.weightUnit
    val unitLabel = if (unit == WeightUnit.KG) "kg" else "lb"
    val planId = remember(existingPlan?.id) { existingPlan?.id ?: UUID.randomUUID().toString() }

    var name by remember(existingPlan?.id) { mutableStateOf(existingPlan?.name ?: "") }
    var splitType by remember(existingPlan?.id) { mutableStateOf(existingPlan?.splitType ?: SplitType.CUSTOM) }
    var notes by remember(existingPlan?.id) { mutableStateOf(existingPlan?.notes ?: "") }
    var validationError by remember { mutableStateOf<String?>(null) }

    val initialDays = remember(existingPlan?.id, uiState.schedules) {
        if (existingPlan == null) emptyList()
        else uiState.schedules.filter { it.planId == existingPlan.id && it.dayOfWeek != null }.mapNotNull { it.dayOfWeek }
    }
    val selectedDays = remember(existingPlan?.id) { mutableStateListOf<Int>().apply { addAll(initialDays) } }

    val items = remember(existingPlan?.id) {
        mutableStateListOf<WorkoutPlanExercise>().apply {
            if (existingPlan != null) addAll(existingPlan.exercises.sortedBy { it.orderIndex })
        }
    }

    var showPicker by remember { mutableStateOf(false) }

    if (showPicker) {
        ExercisePickerSheet(
            exercises = uiState.exercises.filter { !it.isArchived },
            musclesById = uiState.musclesById.mapValues { it.value.name },
            equipmentList = uiState.equipmentList,
            onSelect = { ex ->
                items.add(
                    WorkoutPlanExercise(
                        id = UUID.randomUUID().toString(),
                        planId = planId,
                        exerciseId = ex.id,
                        orderIndex = items.size,
                        targetSets = 3,
                        targetRepMin = ex.suggestedRepMin ?: 8,
                        targetRepMax = ex.suggestedRepMax ?: 12,
                        targetWeightKg = null,
                        restSecOverride = null,
                        notes = null
                    )
                )
                validationError = null
                showPicker = false
            },
            onDismiss = { showPicker = false }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (existingPlan == null) "New Routine" else "Edit Routine") },
                navigationIcon = {
                    IconButton(onClick = onCancel, modifier = Modifier.testTag("editor_cancel_btn")) {
                        Icon(Icons.Default.Close, contentDescription = "Cancel")
                    }
                },
                actions = {
                    Button(
                        onClick = {
                            if (name.trim().isEmpty()) {
                                validationError = "Please enter a routine name."
                                return@Button
                            }
                            if (items.isEmpty()) {
                                validationError = "Add at least one exercise before saving."
                                return@Button
                            }
                            val plan = WorkoutPlan(
                                id = planId,
                                name = name.trim(),
                                splitType = splitType,
                                notes = notes.trim().takeIf { it.isNotEmpty() },
                                createdAt = existingPlan?.createdAt ?: System.currentTimeMillis(),
                                updatedAt = System.currentTimeMillis(),
                                exercises = items.mapIndexed { idx, pe -> pe.copy(orderIndex = idx) }
                            )
                            onSave(plan, selectedDays.toList()) { res ->
                                if (res is DomainResult.Failure) {
                                    validationError = when (val err = res.error) {
                                        is DomainError.ValidationError -> err.message
                                        is DomainError.LimitExceeded -> err.message
                                        else -> "Unable to save routine"
                                    }
                                } else {
                                    onCancel()
                                }
                            }
                        },
                        modifier = Modifier.padding(end = 8.dp).testTag("editor_save_btn")
                    ) {
                        Text("Save")
                    }
                }
            )
        },
        bottomBar = {
            Surface(tonalElevation = 4.dp) {
                Button(
                    onClick = { showPicker = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .height(50.dp)
                        .testTag("editor_add_exercise_btn")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Text(" Add Exercise")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (validationError != null) {
                Surface(
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        validationError!!,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(10.dp).testTag("editor_validation_error"),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {

            item {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 80) name = it; validationError = null },
                    label = { Text("Routine Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("editor_name_input")
                )
            }

            item {
                Text("Split Type", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(SplitType.entries) { st ->
                        FilterChip(
                            selected = splitType == st,
                            onClick = { splitType = st },
                            label = { Text(st.displayName) },
                            modifier = Modifier.testTag("editor_split_${st.name}")
                        )
                    }
                }
            }

            item {
                Text("Schedule Weekdays", style = MaterialTheme.typography.labelLarge)
                val labels = listOf(1 to "M", 2 to "T", 3 to "W", 4 to "T", 5 to "F", 6 to "S", 7 to "S")
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                    labels.forEach { (dow, lbl) ->
                        FilterChip(
                            selected = dow in selectedDays,
                            onClick = {
                                if (dow in selectedDays) selectedDays.remove(dow) else selectedDays.add(dow)
                            },
                            label = { Text(lbl) },
                            modifier = Modifier.weight(1f).testTag("editor_day_$dow")
                        )
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = notes,
                    onValueChange = { if (it.length <= 1000) notes = it },
                    label = { Text("Routine Notes (optional)") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3
                )
            }

            item {
                Text("Exercises (${items.size})", style = MaterialTheme.typography.titleMedium)
            }

            itemsIndexed(items, key = { _, item -> item.id }) { idx, pe ->
                val exDef = uiState.exercisesById[pe.exerciseId]
                var weightText by remember(pe.id) {
                    mutableStateOf(
                        pe.targetWeightKg?.let { GymCalculators.formatWeight(GymCalculators.kgToUnit(it, unit)) } ?: ""
                    )
                }
                var restText by remember(pe.id) {
                    mutableStateOf(pe.restSecOverride?.toString() ?: "")
                }

                Card(
                    modifier = Modifier.fillMaxWidth().testTag("editor_ex_item_$idx"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "${idx + 1}. ${exDef?.name ?: pe.exerciseId}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                val eqName = exDef?.let { uiState.equipmentById[it.equipmentId]?.name } ?: ""
                                Text(eqName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Row {
                                IconButton(
                                    enabled = idx > 0,
                                    onClick = {
                                        val tmp = items[idx]
                                        items[idx] = items[idx - 1]
                                        items[idx - 1] = tmp
                                    },
                                    modifier = Modifier.testTag("editor_move_up_$idx")
                                ) { Icon(Icons.Default.ArrowUpward, contentDescription = "Move Up") }
                                IconButton(
                                    enabled = idx < items.lastIndex,
                                    onClick = {
                                        val tmp = items[idx]
                                        items[idx] = items[idx + 1]
                                        items[idx + 1] = tmp
                                    },
                                    modifier = Modifier.testTag("editor_move_down_$idx")
                                ) { Icon(Icons.Default.ArrowDownward, contentDescription = "Move Down") }
                                IconButton(
                                    onClick = { items.removeAt(idx) },
                                    modifier = Modifier.testTag("editor_remove_ex_$idx")
                                ) { Icon(Icons.Default.Delete, contentDescription = "Remove") }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = pe.targetSets.toString(),
                                onValueChange = { v ->
                                    val n = v.filter { it.isDigit() }.toIntOrNull() ?: return@OutlinedTextField
                                    items[idx] = pe.copy(targetSets = n.coerceIn(1, 20))
                                },
                                label = { Text("Sets") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = pe.targetRepMin.toString(),
                                onValueChange = { v ->
                                    val n = v.filter { it.isDigit() }.toIntOrNull() ?: return@OutlinedTextField
                                    items[idx] = pe.copy(targetRepMin = n.coerceIn(1, 100), targetRepMax = maxOf(n, pe.targetRepMax))
                                },
                                label = { Text("Min") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = pe.targetRepMax.toString(),
                                onValueChange = { v ->
                                    val n = v.filter { it.isDigit() }.toIntOrNull() ?: return@OutlinedTextField
                                    items[idx] = pe.copy(targetRepMax = maxOf(pe.targetRepMin, n.coerceIn(1, 100)))
                                },
                                label = { Text("Max") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = weightText,
                                onValueChange = { v ->
                                    weightText = v
                                    val d = v.toDoubleOrNull()
                                    items[idx] = pe.copy(targetWeightKg = d?.let { GymCalculators.toCanonicalKg(it, unit) })
                                },
                                label = { Text("Target ($unitLabel)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = restText,
                                onValueChange = { v ->
                                    val clean = v.filter { it.isDigit() }
                                    restText = clean
                                    items[idx] = pe.copy(restSecOverride = clean.toIntOrNull()?.coerceIn(10, 600))
                                },
                                label = { Text("Rest (s)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(80.dp)) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExercisePickerSheet(
    exercises: List<Exercise>,
    musclesById: Map<String, String>,
    equipmentList: List<com.gymledger.app.domain.model.Equipment>,
    onSelect: (Exercise) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var selectedCat by remember { mutableStateOf<ExerciseCategory?>(null) }
    var selectedEqId by remember { mutableStateOf<String?>(null) }
    var selectedType by remember { mutableStateOf<ExerciseType?>(null) }

    val filtered = remember(exercises, query, selectedCat, selectedEqId, selectedType) {
        val q = query.trim().lowercase()
        exercises.filter { ex ->
            (q.isEmpty() || ex.name.lowercase().contains(q)) &&
                (selectedCat == null || ex.category == selectedCat) &&
                (selectedEqId == null || ex.equipmentId == selectedEqId) &&
                (selectedType == null || ex.exerciseType == selectedType)
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(540.dp)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Add Exercise", style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                placeholder = { Text("Search exercises...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("picker_search_input")
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(ExerciseCategory.entries) { cat ->
                    FilterChip(
                        selected = selectedCat == cat,
                        onClick = { selectedCat = if (selectedCat == cat) null else cat },
                        label = { Text(cat.displayName) }
                    )
                }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(equipmentList) { eq ->
                    FilterChip(
                        selected = selectedEqId == eq.id,
                        onClick = { selectedEqId = if (selectedEqId == eq.id) null else eq.id },
                        label = { Text(eq.name) }
                    )
                }
                items(ExerciseType.entries) { t ->
                    FilterChip(
                        selected = selectedType == t,
                        onClick = { selectedType = if (selectedType == t) null else t },
                        label = { Text(t.displayName) }
                    )
                }
            }
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(filtered, key = { it.id }) { ex ->
                    val eqName = equipmentList.firstOrNull { it.id == ex.equipmentId }?.name.orEmpty()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(ex) }
                            .padding(vertical = 12.dp, horizontal = 4.dp)
                            .testTag("picker_item_${ex.name}"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ex.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${ex.category.displayName} • ${musclesById[ex.primaryMuscleId].orEmpty()} • $eqName",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(onClick = { onSelect(ex) }) { Text("Add") }
                    }
                }
            }
        }
    }
}
