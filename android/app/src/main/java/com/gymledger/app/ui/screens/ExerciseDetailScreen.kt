package com.gymledger.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.gymledger.app.domain.model.Exercise
import com.gymledger.app.ui.components.ExerciseMotionDemoPlayer
import com.gymledger.app.ui.components.ExerciseMotionThumbnail
import com.gymledger.app.ui.components.categoryAccentColor
import com.gymledger.app.ui.theme.LocalGymColors
import com.gymledger.app.ui.theme.MonoLabelStyle
import com.gymledger.app.ui.viewmodel.MainUiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ExerciseDetailScreen(
    uiState: MainUiState,
    exercise: Exercise,
    onSelectAlternative: (String) -> Unit,
    onToggleArchive: (String, Boolean) -> Unit,
    onBack: () -> Unit
) {
    val gymColors = LocalGymColors.current
    val accent = categoryAccentColor(exercise.category)
    val primaryMuscleName = uiState.musclesById[exercise.primaryMuscleId]?.name.orEmpty()
    val equipmentName = uiState.equipmentById[exercise.equipmentId]?.name.orEmpty()
    val secondaryNames = exercise.secondaryMuscleIds.mapNotNull { uiState.musclesById[it]?.name }

    val listState = rememberLazyListState()
    LaunchedEffect(exercise.id) {
        listState.scrollToItem(0)
    }

    val alternatives = remember(exercise.id, uiState.exercises) {
        exercise.alternativeIds.mapNotNull { id -> uiState.exercisesById[id] }
            .filter { !it.isArchived }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("exercise_detail_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                title = {
                    Column {
                        Text(
                            text = exercise.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Text(
                            text = "${exercise.category.displayName} • $equipmentName",
                            style = MaterialTheme.typography.labelSmall,
                            color = accent
                        )
                    }
                },
                actions = {
                    if (exercise.isCustom) {
                        IconButton(
                            onClick = {
                                onToggleArchive(exercise.id, !exercise.isArchived)
                                onBack()
                            },
                            modifier = Modifier.testTag("exercise_detail_archive_btn")
                        ) {
                            Icon(
                                imageVector = if (exercise.isArchived) Icons.Default.Restore else Icons.Default.Archive,
                                contentDescription = if (exercise.isArchived) "Restore" else "Archive"
                            )
                        }
                    }
                    TextButton(onClick = onBack, modifier = Modifier.testTag("exercise_detail_close_btn")) {
                        Text("Close")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
                .testTag("exercise_detail_list"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Offline Animated Video / GIF Demonstration Player
            item {
                ExerciseMotionDemoPlayer(exercise = exercise)
            }

            // 2. Specs Chips Strip
            item {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SpecChip(label = "PRIMARY", value = primaryMuscleName, accent = accent)
                    SpecChip(label = "EQUIPMENT", value = equipmentName, accent = MaterialTheme.colorScheme.primary)
                    SpecChip(label = "TYPE", value = exercise.exerciseType.displayName, accent = MaterialTheme.colorScheme.secondary)
                    if (exercise.suggestedRepMin != null && exercise.suggestedRepMax != null) {
                        SpecChip(
                            label = "REP RANGE",
                            value = "${exercise.suggestedRepMin}–${exercise.suggestedRepMax}",
                            accent = gymColors.prGold,
                            mono = true
                        )
                    }
                }
            }

            if (secondaryNames.isNotEmpty()) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("Also works:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(secondaryNames.joinToString(" • "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }

            // 3. Starting Position Card
            if (!exercise.startingPosition.isNullOrBlank()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, gymColors.cardBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.FitnessCenter, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                                Text("Starting Position", style = MaterialTheme.typography.titleMedium)
                            }
                            Text(
                                text = exercise.startingPosition,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f)
                            )
                        }
                    }
                }
            }

            // 4. Execution Steps Timeline Card
            if (exercise.executionSteps.isNotEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, gymColors.cardBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.CheckCircleOutline, contentDescription = null, tint = gymColors.completedSetAccent, modifier = Modifier.size(18.dp))
                                Text("Execution Steps", style = MaterialTheme.typography.titleMedium)
                            }
                            exercise.executionSteps.forEachIndexed { idx, step ->
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .background(accent.copy(alpha = 0.18f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${idx + 1}",
                                            style = MonoLabelStyle.copy(fontWeight = FontWeight.Bold),
                                            color = accent
                                        )
                                    }
                                    Text(
                                        text = step,
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.weight(1f).padding(top = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 5. Common Mistakes Alert Card
            if (exercise.commonMistakes.isNotEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = gymColors.warmupAmber.copy(alpha = 0.10f)),
                        border = BorderStroke(1.dp, gymColors.warmupAmber.copy(alpha = 0.4f))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.WarningAmber, contentDescription = null, tint = gymColors.warmupAmber, modifier = Modifier.size(18.dp))
                                Text("Common Mistakes", style = MaterialTheme.typography.titleMedium, color = gymColors.warmupAmber)
                            }
                            exercise.commonMistakes.forEach { mistake ->
                                Text("• $mistake", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }

            // 6. Alternative Exercises Carousel
            if (alternatives.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.SwapHoriz, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Text("Alternative Exercises", style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            "Equipment-based equivalents if a bench or machine is busy (not medical advice).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(alternatives, key = { it.id }) { alt ->
                                val altEq = uiState.equipmentById[alt.equipmentId]?.name.orEmpty()
                                Card(
                                    modifier = Modifier
                                        .width(190.dp)
                                        .clickable { onSelectAlternative(alt.id) }
                                        .testTag("detail_alt_${alt.name}"),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, gymColors.cardBorder)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        ExerciseMotionThumbnail(exercise = alt, modifier = Modifier.size(48.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(alt.name, style = MaterialTheme.typography.titleSmall, maxLines = 2)
                                            Text(altEq, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(32.dp)) }
        }
    }
}

@Composable
private fun SpecChip(
    label: String,
    value: String,
    accent: Color,
    mono: Boolean = false
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = accent.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.3f))
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = accent
            )
            Text(
                text = value,
                style = if (mono) MonoLabelStyle.copy(fontWeight = FontWeight.Bold) else MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
