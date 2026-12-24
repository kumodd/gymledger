package com.gymledger.app.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.gymledger.app.data.repo.MuscleGroupVolumeItem
import com.gymledger.app.data.repo.ProgressionPoint
import com.gymledger.app.data.repo.VolumeTrendPoint
import com.gymledger.app.domain.calc.GymCalculators
import com.gymledger.app.domain.model.WeightUnit
import com.gymledger.app.ui.components.PrBadge
import com.gymledger.app.ui.viewmodel.MainUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalyticsScreen(
    uiState: MainUiState,
    getProgression: (String) -> List<ProgressionPoint>,
    getWeeklyVolumeTrend: () -> List<VolumeTrendPoint>,
    getMuscleDistribution: (Boolean) -> List<MuscleGroupVolumeItem>,
    onOpenReports: () -> Unit,
    onBack: () -> Unit
) {
    val unit = uiState.settings.weightUnit
    val unitLabel = if (unit == WeightUnit.KG) "kg" else "lb"

    val loggedExerciseIds = remember(uiState.completedSessions) {
        uiState.completedSessions.flatMap { s -> s.exercises.map { it.exerciseId } }.distinct()
    }
    var selectedExId by remember(loggedExerciseIds) {
        mutableStateOf(loggedExerciseIds.firstOrNull())
    }
    var includeSecondaryHalf by remember { mutableStateOf(false) }

    val progressionPoints = remember(selectedExId, uiState.completedSessions) {
        selectedExId?.let(getProgression).orEmpty()
    }
    val volumeTrend = remember(uiState.completedSessions) { getWeeklyVolumeTrend() }
    val muscleDist = remember(uiState.completedSessions, includeSecondaryHalf) {
        getMuscleDistribution(includeSecondaryHalf)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                },
                title = { Text("Progress & PRs", fontWeight = FontWeight.Bold) },
                actions = {
                    TextButton(
                        onClick = onOpenReports,
                        modifier = Modifier.testTag("analytics_open_reports_btn")
                    ) { Text("Reports") }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    "Note: Estimated metrics such as e1RM (Epley formula) are mathematical approximations from logged sets, not guaranteed physical measurements.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Personal Records Explorer
            item {
                Card(
                    modifier = Modifier.fillMaxWidth().testTag("analytics_prs_card"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Personal Records (${uiState.personalRecords.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        if (uiState.personalRecords.isEmpty()) {
                            Text("Complete a workout with working sets to track PRs.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            uiState.personalRecords.take(12).forEach { pr ->
                                val exName = uiState.exercisesById[pr.exerciseId]?.name ?: pr.exerciseId
                                val valStr = when (pr.recordType.name) {
                                    "MAX_REPS_AT_WEIGHT" -> "${pr.value.toInt()} reps @ ${GymCalculators.formatWeight(GymCalculators.kgToUnit(pr.referenceWeightKg, unit))} $unitLabel"
                                    "MAX_VOLUME" -> GymCalculators.formatVolume(pr.value, unit)
                                    else -> "${GymCalculators.formatWeight(GymCalculators.kgToUnit(pr.value, unit))} $unitLabel"
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(exName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                        Text(pr.recordType.displayName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    PrBadge(valStr)
                                }
                            }
                        }
                    }
                }
            }

            // Exercise Weight & e1RM Progression
            if (loggedExerciseIds.isNotEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Exercise Progression", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(loggedExerciseIds) { id ->
                                    FilterChip(
                                        selected = selectedExId == id,
                                        onClick = { selectedExId = id },
                                        label = { Text(uiState.exercisesById[id]?.name ?: id) }
                                    )
                                }
                            }
                            if (progressionPoints.isNotEmpty()) {
                                val lineColor = MaterialTheme.colorScheme.primary
                                val e1rmColor = MaterialTheme.colorScheme.secondary
                                SimpleLineChart(
                                    seriesA = progressionPoints.map { GymCalculators.kgToUnit(it.maxWeightKg, unit) },
                                    seriesB = progressionPoints.map { GymCalculators.kgToUnit(it.est1rmKg, unit) },
                                    colorA = lineColor,
                                    colorB = e1rmColor
                                )
                                Text(
                                    "Blue: Max Weight • Green: Est. 1RM ($unitLabel)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Weekly Volume Trend
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Weekly Volume Trend", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        val maxVol = (volumeTrend.maxOfOrNull { it.volumeKg } ?: 1.0).coerceAtLeast(1.0)
                        volumeTrend.forEach { pt ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(pt.label, style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(0.22f))
                                LinearProgressIndicator(
                                    progress = { (pt.volumeKg / maxVol).toFloat().coerceIn(0f, 1f) },
                                    modifier = Modifier.weight(0.48f).height(8.dp)
                                )
                                Text(
                                    GymCalculators.formatVolume(pt.volumeKg, unit),
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    modifier = Modifier.weight(0.30f)
                                )
                            }
                        }
                    }
                }
            }

            // Muscle-Group Distribution
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Weekly Muscle Distribution", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("0.5× Sec", style = MaterialTheme.typography.labelSmall)
                                Switch(
                                    checked = includeSecondaryHalf,
                                    onCheckedChange = { includeSecondaryHalf = it },
                                    modifier = Modifier.testTag("analytics_secondary_toggle")
                                )
                            }
                        }
                        if (muscleDist.isEmpty()) {
                            Text("No working sets logged this week yet.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            val maxSets = muscleDist.maxOf { it.effectiveSets }.coerceAtLeast(1.0)
                            muscleDist.forEach { item ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(item.categoryName, style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(0.28f))
                                    LinearProgressIndicator(
                                        progress = { (item.effectiveSets / maxSets).toFloat() },
                                        modifier = Modifier.weight(0.52f).height(8.dp),
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                    Text("${GymCalculators.formatWeight(item.effectiveSets)} sets", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(0.20f))
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(60.dp)) }
        }
    }
}

@Composable
private fun SimpleLineChart(
    seriesA: List<Double>,
    seriesB: List<Double>,
    colorA: Color,
    colorB: Color
) {
    val allVals = (seriesA + seriesB)
    val minV = (allVals.minOrNull() ?: 0.0) * 0.9
    val maxV = (allVals.maxOrNull() ?: 1.0).coerceAtLeast(minV + 1.0)

    Canvas(modifier = Modifier.fillMaxWidth().height(150.dp).padding(vertical = 8.dp)) {
        val w = size.width
        val h = size.height

        fun plot(values: List<Double>, color: Color) {
            if (values.isEmpty()) return
            if (values.size == 1) {
                val y = h - ((values[0] - minV) / (maxV - minV)).toFloat() * h
                drawCircle(color = color, radius = 8f, center = Offset(w / 2f, y))
                return
            }
            val path = Path()
            values.forEachIndexed { idx, v ->
                val x = idx.toFloat() / (values.size - 1).toFloat() * w
                val y = h - ((v - minV) / (maxV - minV)).toFloat() * h
                if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                drawCircle(color = color, radius = 6f, center = Offset(x, y))
            }
            drawPath(path = path, color = color, style = Stroke(width = 4f))
        }

        plot(seriesB, colorB)
        plot(seriesA, colorA)
    }
}
