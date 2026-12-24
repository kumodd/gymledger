package com.gymledger.app.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.gymledger.app.domain.calc.GymCalculators
import com.gymledger.app.domain.model.Exercise
import com.gymledger.app.domain.model.OverloadSuggestion
import com.gymledger.app.domain.model.SetStatus
import com.gymledger.app.domain.model.SetType
import com.gymledger.app.domain.model.UncompletedSetsAction
import com.gymledger.app.domain.model.WeightUnit
import com.gymledger.app.domain.model.WorkoutExercise
import com.gymledger.app.domain.model.WorkoutSession
import com.gymledger.app.domain.model.WorkoutSet
import com.gymledger.app.ui.components.ExerciseDetailDialog
import com.gymledger.app.ui.components.formatDurationMmSs
import com.gymledger.app.ui.theme.LocalGymColors
import com.gymledger.app.ui.theme.TabularNumericStyle
import com.gymledger.app.ui.viewmodel.MainUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActiveWorkoutScreen(
    uiState: MainUiState,
    session: WorkoutSession,
    onMinimize: () -> Unit,
    onFinish: (UncompletedSetsAction) -> Unit,
    onAbandon: () -> Unit,
    onUpsertSet: (WorkoutSet, Boolean, String?) -> Unit,
    onAddSet: (String) -> Unit,
    onDeleteSet: (WorkoutSet) -> Unit,
    onAddExercise: (String) -> Unit,
    onRemoveExercise: (String) -> Unit,
    onSwapExercise: (workoutExerciseId: String, newExerciseId: String, updateTemplate: Boolean) -> Unit,
    onUpdateSessionNotes: (String) -> Unit,
    onUpdateExerciseNotes: (String, String) -> Unit,
    onSavePinnedNote: (String, String) -> Unit,
    onSetCustomRest: (String, Int?) -> Unit,
    onAcceptOverload: (String, OverloadSuggestion) -> Unit,
    onDismissOverload: (String) -> Unit,
    onOpenCalculators: () -> Unit,
    onOpenExerciseDetail: (String) -> Unit,
    getAlternatives: suspend (String, String?) -> List<Exercise>,
    bottomOverlayPaddingDp: Int = 0
) {
    BackHandler { onMinimize() }

    val unit = uiState.settings.weightUnit
    val unitLabel = if (unit == WeightUnit.KG) "kg" else "lb"
    val weightStep = if (unit == WeightUnit.KG) 2.5 else 5.0

    var elapsedSec by remember(session.id) {
        mutableLongStateOf(((System.currentTimeMillis() - session.startedAt) / 1000L).coerceAtLeast(0L))
    }
    LaunchedEffect(session.id) {
        while (true) {
            elapsedSec = ((System.currentTimeMillis() - session.startedAt) / 1000L).coerceAtLeast(0L)
            delay(1000L)
        }
    }

    var showTopMenu by remember { mutableStateOf(false) }
    var showAddExercisePicker by remember { mutableStateOf(false) }
    var showWorkoutNoteDialog by remember { mutableStateOf(false) }
    var showAbandonConfirm by remember { mutableStateOf(false) }
    var showFinishZeroSetsDialog by remember { mutableStateOf(false) }
    var showFinishPendingDialog by remember { mutableStateOf(false) }
    var detailExercise by remember { mutableStateOf<Exercise?>(null) }
    var swapTargetWe by remember { mutableStateOf<WorkoutExercise?>(null) }
    var restTargetExerciseId by remember { mutableStateOf<String?>(null) }
    var noteTargetWe by remember { mutableStateOf<WorkoutExercise?>(null) }

    if (showAddExercisePicker) {
        ExercisePickerSheet(
            exercises = uiState.exercises.filter { !it.isArchived },
            musclesById = uiState.musclesById.mapValues { it.value.name },
            equipmentList = uiState.equipmentList,
            onSelect = { ex ->
                onAddExercise(ex.id)
                showAddExercisePicker = false
            },
            onDismiss = { showAddExercisePicker = false }
        )
    }

    detailExercise?.let { ex ->
        ExerciseDetailDialog(
            exercise = ex,
            muscleName = uiState.musclesById[ex.primaryMuscleId]?.name.orEmpty(),
            equipmentName = uiState.equipmentById[ex.equipmentId]?.name.orEmpty(),
            onDismiss = { detailExercise = null }
        )
    }

    swapTargetWe?.let { we ->
        ExerciseAlternativesSheet(
            sourceExercise = uiState.exercisesById[we.exerciseId],
            equipmentList = uiState.equipmentList,
            getAlternatives = getAlternatives,
            onSwap = { newExId, updateTemplate ->
                onSwapExercise(we.id, newExId, updateTemplate)
                swapTargetWe = null
            },
            onDismiss = { swapTargetWe = null }
        )
    }

    restTargetExerciseId?.let { exId ->
        val exName = uiState.exercisesById[exId]?.name ?: "Exercise"
        val currentCustom = uiState.exercisesById[exId]?.customRestSec
        AlertDialog(
            onDismissRequest = { restTargetExerciseId = null },
            title = { Text("Rest Timer • $exName") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Override rest timer for this exercise:")
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(60, 90, 120, 180).forEach { sec ->
                            FilterChip(
                                selected = currentCustom == sec,
                                onClick = {
                                    onSetCustomRest(exId, sec)
                                    restTargetExerciseId = null
                                },
                                label = { Text("${sec}s") }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { onSetCustomRest(exId, null); restTargetExerciseId = null }) {
                    Text("Use Default")
                }
            },
            dismissButton = {
                TextButton(onClick = { restTargetExerciseId = null }) { Text("Close") }
            }
        )
    }

    if (showWorkoutNoteDialog) {
        var noteText by remember(session.notes) { mutableStateOf(session.notes ?: "") }
        AlertDialog(
            onDismissRequest = { showWorkoutNoteDialog = false },
            title = { Text("Workout Note") },
            text = {
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { if (it.length <= 1000) noteText = it },
                    placeholder = { Text("e.g., Bench felt strong") },
                    modifier = Modifier.fillMaxWidth().testTag("active_workout_note_input"),
                    maxLines = 4
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateSessionNotes(noteText)
                        showWorkoutNoteDialog = false
                    },
                    modifier = Modifier.testTag("active_workout_note_save")
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showWorkoutNoteDialog = false }) { Text("Cancel") }
            }
        )
    }

    noteTargetWe?.let { we ->
        var exNoteText by remember(we.id) { mutableStateOf(we.notes ?: "") }
        val pinned = uiState.exerciseNotes[we.exerciseId]?.content ?: ""
        var pinnedText by remember(we.exerciseId) { mutableStateOf(pinned) }
        AlertDialog(
            onDismissRequest = { noteTargetWe = null },
            title = { Text(uiState.exercisesById[we.exerciseId]?.name ?: "Exercise Note") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = exNoteText,
                        onValueChange = { if (it.length <= 500) exNoteText = it },
                        label = { Text("This Session Note") },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 3
                    )
                    OutlinedTextField(
                        value = pinnedText,
                        onValueChange = { if (it.length <= 500) pinnedText = it },
                        label = { Text("Pinned Cue (Every Session)") },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 2
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateExerciseNotes(we.id, exNoteText)
                    onSavePinnedNote(we.exerciseId, pinnedText)
                    noteTargetWe = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { noteTargetWe = null }) { Text("Cancel") } }
        )
    }

    if (showAbandonConfirm) {
        AlertDialog(
            onDismissRequest = { showAbandonConfirm = false },
            title = { Text("Abandon Workout?") },
            text = { Text("All sets logged in this session will be discarded.") },
            confirmButton = {
                Button(
                    onClick = { showAbandonConfirm = false; onAbandon() },
                    colors = ButtonDefaults.buttonColors(containerColor = LocalGymColors.current.dangerRed),
                    modifier = Modifier.testTag("active_confirm_abandon_btn")
                ) { Text("Abandon") }
            },
            dismissButton = {
                TextButton(onClick = { showAbandonConfirm = false }) { Text("Keep Logging") }
            }
        )
    }

    if (showFinishZeroSetsDialog) {
        AlertDialog(
            onDismissRequest = { showFinishZeroSetsDialog = false },
            title = { Text("No Completed Sets") },
            text = { Text("Complete at least one set to save this workout, or choose Abandon Workout.") },
            confirmButton = {
                Button(onClick = { showFinishZeroSetsDialog = false }) { Text("Continue Logging") }
            },
            dismissButton = {
                TextButton(
                    onClick = { showFinishZeroSetsDialog = false; showAbandonConfirm = true }
                ) { Text("Abandon", color = LocalGymColors.current.dangerRed) }
            }
        )
    }

    if (showFinishPendingDialog) {
        AlertDialog(
            onDismissRequest = { showFinishPendingDialog = false },
            title = { Text("Uncompleted Sets Remaining") },
            text = { Text("How would you like to handle remaining pending sets?") },
            confirmButton = {
                Button(
                    onClick = {
                        showFinishPendingDialog = false
                        onFinish(UncompletedSetsAction.DISCARD)
                    },
                    modifier = Modifier.testTag("finish_discard_pending_btn")
                ) { Text("Discard & Finish") }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = {
                        showFinishPendingDialog = false
                        onFinish(UncompletedSetsAction.MARK_SKIPPED)
                    },
                    modifier = Modifier.testTag("finish_mark_skipped_btn")
                ) { Text("Mark Skipped") }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onMinimize, modifier = Modifier.testTag("active_minimize_btn")) {
                        Icon(Icons.Default.ExpandMore, contentDescription = "Minimize workout")
                    }
                },
                title = {
                    val doneSets = session.exercises.sumOf { e -> e.sets.count { it.status == SetStatus.COMPLETED } }
                    val totalSets = session.exercises.sumOf { e -> e.sets.size }
                    Column {
                        Text(session.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            "${formatDurationMmSs(elapsedSec.toInt())}  •  $doneSets/$totalSets sets",
                            style = com.gymledger.app.ui.theme.MonoLabelStyle,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.testTag("active_elapsed_clock")
                        )
                    }
                },
                actions = {
                    Button(
                        onClick = {
                            val completed = session.exercises.sumOf { we -> we.sets.count { it.status == SetStatus.COMPLETED } }
                            val pending = session.exercises.sumOf { we -> we.sets.count { it.status == SetStatus.PENDING } }
                            when {
                                completed == 0 -> showFinishZeroSetsDialog = true
                                pending > 0 -> showFinishPendingDialog = true
                                else -> onFinish(UncompletedSetsAction.DISCARD)
                            }
                        },
                        modifier = Modifier.testTag("active_finish_btn")
                    ) { Text("Finish") }

                    Box {
                        IconButton(onClick = { showTopMenu = true }, modifier = Modifier.testTag("active_overflow_btn")) {
                            Icon(Icons.Default.MoreVert, contentDescription = "More options")
                        }
                        DropdownMenu(expanded = showTopMenu, onDismissRequest = { showTopMenu = false }) {
                            DropdownMenuItem(
                                text = { Text("Add Workout Note") },
                                onClick = { showTopMenu = false; showWorkoutNoteDialog = true }
                            )
                            DropdownMenuItem(
                                text = { Text("Plate Calculator") },
                                leadingIcon = { Icon(Icons.Default.Calculate, contentDescription = null) },
                                onClick = { showTopMenu = false; onOpenCalculators() }
                            )
                            DropdownMenuItem(
                                text = { Text("Abandon Workout", color = LocalGymColors.current.dangerRed) },
                                onClick = { showTopMenu = false; showAbandonConfirm = true }
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!session.notes.isNullOrBlank()) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth().clickable { showWorkoutNoteDialog = true }
                    ) {
                        Text(
                            "Note: ${session.notes}",
                            modifier = Modifier.padding(10.dp),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }

            items(session.exercises, key = { it.id }) { we ->
                val exDef = uiState.exercisesById[we.exerciseId]
                val prevSets = uiState.prevSetsByExercise[we.exerciseId].orEmpty()
                val suggestion = uiState.overloadSuggestions[we.exerciseId]
                    ?.takeIf { we.exerciseId !in uiState.dismissedOverloadExercises }
                var exMenuOpen by remember { mutableStateOf(false) }

                Card(
                    modifier = Modifier.fillMaxWidth().testTag("active_ex_card_${exDef?.name ?: we.exerciseId}"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        // Exercise Header
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { if (exDef != null) detailExercise = exDef }
                            ) {
                                Text(
                                    exDef?.name ?: we.exerciseId,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                val pinned = uiState.exerciseNotes[we.exerciseId]?.content
                                if (!pinned.isNullOrBlank()) {
                                    Text(
                                        "Cue: $pinned",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (!we.notes.isNullOrBlank()) {
                                    Text(
                                        "Note: ${we.notes}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = LocalGymColors.current.warmupAmber
                                    )
                                }
                            }
                            Box {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { onOpenExerciseDetail(we.exerciseId) },
                                        modifier = Modifier.testTag("ex_demo_${we.orderIndex}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.PlayCircleOutline,
                                            contentDescription = "Watch exercise form demo",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    IconButton(
                                        onClick = { exMenuOpen = true },
                                        modifier = Modifier.testTag("ex_menu_${we.orderIndex}")
                                    ) {
                                        Icon(Icons.Default.MoreVert, contentDescription = "Exercise options")
                                    }
                                }
                                DropdownMenu(expanded = exMenuOpen, onDismissRequest = { exMenuOpen = false }) {
                                    DropdownMenuItem(
                                        text = { Text("Find Alternative") },
                                        leadingIcon = { Icon(Icons.Default.SwapHoriz, contentDescription = null) },
                                        onClick = { exMenuOpen = false; swapTargetWe = we }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Add / Edit Note") },
                                        onClick = { exMenuOpen = false; noteTargetWe = we }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Set Rest Timer") },
                                        onClick = { exMenuOpen = false; restTargetExerciseId = we.exerciseId }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Remove Exercise", color = LocalGymColors.current.dangerRed) },
                                        onClick = { exMenuOpen = false; onRemoveExercise(we.id) }
                                    )
                                }
                            }
                        }

                        // Inline Progressive Overload Suggestion Chip (Phase 2)
                        if (suggestion != null) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth().testTag("overload_chip_${exDef?.name ?: we.exerciseId}")
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                        Text(suggestion.title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                    }
                                    Text(suggestion.reason, style = MaterialTheme.typography.labelSmall)
                                    Text(
                                        suggestion.disclaimer,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (suggestion.suggestedWeightKg != null && suggestion.type.name == "SUGGEST_WEIGHT_INCREASE") {
                                            TextButton(
                                                onClick = { onAcceptOverload(we.exerciseId, suggestion) },
                                                modifier = Modifier.testTag("overload_accept_${we.orderIndex}")
                                            ) { Text("Accept") }
                                        }
                                        TextButton(
                                            onClick = { onDismissOverload(we.exerciseId) },
                                            modifier = Modifier.testTag("overload_ignore_${we.orderIndex}")
                                        ) { Text("Ignore") }
                                    }
                                }
                            }
                        }

                        // Set Grid Header
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("SET", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(42.dp), textAlign = TextAlign.Center)
                            Text("PREV", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(66.dp), textAlign = TextAlign.Center)
                            Text(unitLabel.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                            Text("REPS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(0.9f), textAlign = TextAlign.Center)
                            if (uiState.settings.showRpeRir) {
                                Text("RPE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(44.dp), textAlign = TextAlign.Center)
                            }
                            Text("✓", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(48.dp), textAlign = TextAlign.Center)
                        }

                        // Set Rows
                        we.sets.sortedBy { it.setNumber }.forEach { set ->
                            val prev = prevSets.getOrNull(set.setNumber - 1) ?: prevSets.lastOrNull()
                            ActiveSetRow(
                                set = set,
                                prevSet = prev,
                                displayUnit = unit,
                                weightStep = weightStep,
                                showRpe = uiState.settings.showRpeRir,
                                exerciseName = exDef?.name ?: we.exerciseId,
                                onUpdate = { updated, triggerTimer ->
                                    onUpsertSet(updated, triggerTimer, we.exerciseId)
                                },
                                onDelete = { onDeleteSet(set) }
                            )
                        }

                        TextButton(
                            onClick = { onAddSet(we.id) },
                            modifier = Modifier.fillMaxWidth().testTag("add_set_${we.orderIndex}")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add Set")
                        }
                    }
                }
            }

            item {
                OutlinedButton(
                    onClick = { showAddExercisePicker = true },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("active_add_exercise_btn")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Text(" Add Exercise")
                }
            }
            item {
                TextButton(
                    onClick = { showAbandonConfirm = true },
                    modifier = Modifier.fillMaxWidth().testTag("active_abandon_btn")
                ) {
                    Text("Abandon Workout", color = LocalGymColors.current.dangerRed)
                }
            }
            item { Spacer(modifier = Modifier.height((80 + bottomOverlayPaddingDp).dp)) }
        }
    }
}

@Composable
private fun ActiveSetRow(
    set: WorkoutSet,
    prevSet: WorkoutSet?,
    displayUnit: WeightUnit,
    weightStep: Double,
    showRpe: Boolean,
    exerciseName: String,
    onUpdate: (WorkoutSet, Boolean) -> Unit,
    onDelete: () -> Unit
) {
    val gymColors = LocalGymColors.current
    val currentDisplayWeight = GymCalculators.displayWeight(set.weightKg, set.enteredWeight, set.enteredUnit, displayUnit)
    var weightText by remember(set.id, set.weightKg, displayUnit) {
        mutableStateOf(if (currentDisplayWeight == 0.0 && set.status == SetStatus.PENDING) "" else GymCalculators.formatWeight(currentDisplayWeight))
    }
    var repsText by remember(set.id, set.reps) {
        mutableStateOf(if (set.reps == 0 && set.status == SetStatus.PENDING) "" else set.reps.toString())
    }
    var rpeText by remember(set.id, set.rpe) {
        mutableStateOf(set.rpe?.toString() ?: "")
    }
    var showSteppers by remember { mutableStateOf(false) }

    val rowBg = when {
        set.status == SetStatus.COMPLETED && set.setType == SetType.WORKING -> gymColors.completedSetSurface
        set.status == SetStatus.COMPLETED && set.setType == SetType.WARMUP -> gymColors.warmupAmber.copy(alpha = 0.14f)
        set.status == SetStatus.SKIPPED -> gymColors.skippedGray.copy(alpha = 0.15f)
        else -> Color.Transparent
    }

    val badgeLabel = when {
        set.status == SetStatus.SKIPPED -> "S"
        set.setType == SetType.WARMUP -> "W"
        else -> set.setNumber.toString()
    }
    val badgeColor = when {
        set.status == SetStatus.SKIPPED -> gymColors.skippedGray
        set.setType == SetType.WARMUP -> gymColors.warmupAmber
        else -> MaterialTheme.colorScheme.surfaceVariant
    }

    val prevLabel = if (prevSet != null) {
        val pw = GymCalculators.displayWeight(prevSet.weightKg, prevSet.enteredWeight, prevSet.enteredUnit, displayUnit)
        "${GymCalculators.formatWeight(pw)}×${prevSet.reps}"
    } else "—"

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(rowBg, RoundedCornerShape(10.dp))
            .padding(vertical = 4.dp, horizontal = 2.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().height(52.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Set Type Badge: Cycles Working -> Warm-up -> Skipped
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = badgeColor,
                modifier = Modifier
                    .size(44.dp)
                    .clickable {
                        val next = when {
                            set.status == SetStatus.SKIPPED -> set.copy(setType = SetType.WORKING, status = SetStatus.PENDING)
                            set.setType == SetType.WORKING -> set.copy(setType = SetType.WARMUP, status = SetStatus.PENDING)
                            else -> set.copy(setType = SetType.WORKING, status = SetStatus.SKIPPED)
                        }
                        onUpdate(next, false)
                    }
                    .testTag("set_badge_${set.setNumber}")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        badgeLabel,
                        fontWeight = FontWeight.Bold,
                        color = if (set.setType == SetType.WARMUP || set.status == SetStatus.SKIPPED) Color.White else MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Prev column (tap to pre-fill)
            Text(
                text = prevLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .width(64.dp)
                    .clickable(enabled = prevSet != null) {
                        if (prevSet != null) {
                            val pw = GymCalculators.displayWeight(prevSet.weightKg, prevSet.enteredWeight, prevSet.enteredUnit, displayUnit)
                            weightText = GymCalculators.formatWeight(pw)
                            repsText = prevSet.reps.toString()
                            onUpdate(
                                set.copy(
                                    enteredWeight = pw,
                                    enteredUnit = displayUnit,
                                    weightKg = GymCalculators.toCanonicalKg(pw, displayUnit),
                                    reps = prevSet.reps
                                ),
                                false
                            )
                        }
                    }
                    .testTag("set_prev_${set.setNumber}")
            )

            // Weight Input
            OutlinedTextField(
                value = weightText,
                onValueChange = { raw ->
                    val filtered = raw.filter { it.isDigit() || it == '.' }
                    if (filtered.count { it == '.' } <= 1) {
                        weightText = filtered
                        val d = filtered.toDoubleOrNull() ?: 0.0
                        onUpdate(
                            set.copy(
                                enteredWeight = d,
                                enteredUnit = displayUnit,
                                weightKg = GymCalculators.toCanonicalKg(d, displayUnit)
                            ),
                            false
                        )
                    }
                },
                placeholder = { Text(GymCalculators.formatWeight(currentDisplayWeight), textAlign = TextAlign.Center) },
                singleLine = true,
                textStyle = TabularNumericStyle.copy(textAlign = TextAlign.Center),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .clickable { showSteppers = !showSteppers }
                    .testTag("set_weight_${set.setNumber}")
            )

            // Reps Input
            OutlinedTextField(
                value = repsText,
                onValueChange = { raw ->
                    val filtered = raw.filter { it.isDigit() }
                    repsText = filtered
                    val r = filtered.toIntOrNull() ?: 0
                    onUpdate(set.copy(reps = r), false)
                },
                placeholder = { Text(set.reps.toString(), textAlign = TextAlign.Center) },
                singleLine = true,
                textStyle = TabularNumericStyle.copy(textAlign = TextAlign.Center),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier
                    .weight(0.9f)
                    .height(50.dp)
                    .testTag("set_reps_${set.setNumber}")
            )

            if (showRpe) {
                OutlinedTextField(
                    value = rpeText,
                    onValueChange = { raw ->
                        val f = raw.filter { it.isDigit() || it == '.' }
                        rpeText = f
                        val d = f.toDoubleOrNull()
                        if (d == null || (d in 6.0..10.0 && (d * 2) % 1.0 == 0.0)) {
                            onUpdate(set.copy(rpe = d), false)
                        }
                    },
                    placeholder = { Text("—") },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(textAlign = TextAlign.Center, fontFeatureSettings = "tnum"),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.width(44.dp).height(50.dp).testTag("set_rpe_${set.setNumber}")
                )
            }

            // 48dp Complete Checkmark
            val isCompleted = set.status == SetStatus.COMPLETED
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (isCompleted) gymColors.completedSetAccent else MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .size(48.dp)
                    .clickable {
                        val w = weightText.toDoubleOrNull() ?: currentDisplayWeight
                        val r = repsText.toIntOrNull() ?: set.reps
                        val newStatus = if (isCompleted) SetStatus.PENDING else SetStatus.COMPLETED
                        val updated = set.copy(
                            status = newStatus,
                            enteredWeight = w,
                            enteredUnit = displayUnit,
                            weightKg = GymCalculators.toCanonicalKg(w, displayUnit),
                            reps = r,
                            completedAt = if (newStatus == SetStatus.COMPLETED) System.currentTimeMillis() else null
                        )
                        onUpdate(updated, newStatus == SetStatus.COMPLETED)
                    }
                    .semantics {
                        contentDescription = "Mark set ${set.setNumber} of $exerciseName ${if (isCompleted) "incomplete" else "complete"}"
                    }
                    .testTag("set_check_${set.setNumber}")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = if (isCompleted) Color.Black else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Quick steppers & Delete row (expandable via badge long/row tap or compact strip)
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                TextButton(
                    onClick = {
                        val nextW = ((weightText.toDoubleOrNull() ?: currentDisplayWeight) - weightStep).coerceAtLeast(0.0)
                        weightText = GymCalculators.formatWeight(nextW)
                        onUpdate(set.copy(enteredWeight = nextW, enteredUnit = displayUnit, weightKg = GymCalculators.toCanonicalKg(nextW, displayUnit)), false)
                    },
                    modifier = Modifier.height(34.dp).testTag("set_w_minus_${set.setNumber}")
                ) { Text("-${GymCalculators.formatWeight(weightStep)}", style = MaterialTheme.typography.labelSmall) }
                TextButton(
                    onClick = {
                        val nextW = (weightText.toDoubleOrNull() ?: currentDisplayWeight) + weightStep
                        weightText = GymCalculators.formatWeight(nextW)
                        onUpdate(set.copy(enteredWeight = nextW, enteredUnit = displayUnit, weightKg = GymCalculators.toCanonicalKg(nextW, displayUnit)), false)
                    },
                    modifier = Modifier.height(34.dp).testTag("set_w_plus_${set.setNumber}")
                ) { Text("+${GymCalculators.formatWeight(weightStep)}", style = MaterialTheme.typography.labelSmall) }
                TextButton(
                    onClick = {
                        val nextR = ((repsText.toIntOrNull() ?: set.reps) - 1).coerceAtLeast(0)
                        repsText = nextR.toString()
                        onUpdate(set.copy(reps = nextR), false)
                    },
                    modifier = Modifier.height(34.dp)
                ) { Text("-1r", style = MaterialTheme.typography.labelSmall) }
                TextButton(
                    onClick = {
                        val nextR = (repsText.toIntOrNull() ?: set.reps) + 1
                        repsText = nextR.toString()
                        onUpdate(set.copy(reps = nextR), false)
                    },
                    modifier = Modifier.height(34.dp)
                ) { Text("+1r", style = MaterialTheme.typography.labelSmall) }
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(34.dp).testTag("set_delete_${set.setNumber}")
            ) {
                Icon(Icons.Default.Delete, contentDescription = "Delete set", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExerciseAlternativesSheet(
    sourceExercise: Exercise?,
    equipmentList: List<com.gymledger.app.domain.model.Equipment>,
    getAlternatives: suspend (String, String?) -> List<Exercise>,
    onSwap: (String, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedEqId by remember { mutableStateOf<String?>(null) }
    var alternatives by remember { mutableStateOf<List<Exercise>>(emptyList()) }
    var chosenAlt by remember { mutableStateOf<Exercise?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(sourceExercise?.id, selectedEqId) {
        if (sourceExercise != null) {
            alternatives = getAlternatives(sourceExercise.id, selectedEqId)
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Find Alternative for ${sourceExercise?.name ?: ""}", style = MaterialTheme.typography.titleLarge)
            Text(
                "Equipment-based equivalents only, not medical or injury-rehabilitation substitutions.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(equipmentList) { eq ->
                    FilterChip(
                        selected = selectedEqId == eq.id,
                        onClick = { selectedEqId = if (selectedEqId == eq.id) null else eq.id },
                        label = { Text(eq.name) },
                        modifier = Modifier.testTag("alt_filter_${eq.name}")
                    )
                }
            }
            if (chosenAlt != null) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Swap with ${chosenAlt!!.name}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Button(
                            onClick = { onSwap(chosenAlt!!.id, false) },
                            modifier = Modifier.fillMaxWidth().testTag("alt_swap_session_only")
                        ) { Text("Swap for This Session Only") }
                        OutlinedButton(
                            onClick = { onSwap(chosenAlt!!.id, true) },
                            modifier = Modifier.fillMaxWidth().testTag("alt_swap_update_plan")
                        ) { Text("Update Routine Template") }
                    }
                }
            }
            LazyColumn(modifier = Modifier.height(280.dp)) {
                items(alternatives, key = { it.id }) { alt ->
                    val eqName = equipmentList.firstOrNull { it.id == alt.equipmentId }?.name.orEmpty()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { chosenAlt = alt }
                            .padding(vertical = 10.dp)
                            .testTag("alt_item_${alt.name}"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(alt.name, style = MaterialTheme.typography.titleMedium)
                            Text(eqName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        TextButton(onClick = { chosenAlt = alt }) { Text("Select") }
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
