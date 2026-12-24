package com.gymledger.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import com.gymledger.app.domain.calc.GymCalculators
import com.gymledger.app.domain.model.WeightUnit
import com.gymledger.app.domain.model.WorkoutSummary
import com.gymledger.app.ui.components.PrBadge
import com.gymledger.app.ui.components.formatDurationHuman
import com.gymledger.app.ui.theme.LocalGymColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutSummaryScreen(
    summary: WorkoutSummary,
    displayUnit: WeightUnit,
    onSaveNotes: (String) -> Unit,
    onDone: () -> Unit
) {
    val dateFmt = remember { SimpleDateFormat("EEE, MMM d • h:mm a", Locale.US) }
    var notes by remember(summary.session.id) { mutableStateOf(summary.session.notes ?: "") }
    val unitLabel = if (displayUnit == WeightUnit.KG) "kg" else "lb"

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Workout Summary", fontWeight = FontWeight.Bold) })
        },
        bottomBar = {
            Surface(tonalElevation = 4.dp) {
                Button(
                    onClick = {
                        if (notes != (summary.session.notes ?: "")) onSaveNotes(notes)
                        onDone()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .height(52.dp)
                        .testTag("summary_done_btn")
                ) {
                    Text("Done", style = MaterialTheme.typography.titleMedium)
                }
            }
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
                val gymColors = LocalGymColors.current
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = androidx.compose.ui.graphics.Color.Transparent),
                    border = BorderStroke(1.dp, gymColors.completedSetAccent.copy(alpha = 0.4f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Brush.linearGradient(listOf(gymColors.heroGradientStart, gymColors.completedSetSurface)))
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = gymColors.completedSetAccent)
                            Text(summary.session.name, style = MaterialTheme.typography.displaySmall)
                        }
                        Text(
                            "${dateFmt.format(Date(summary.session.startedAt))} • ${formatDurationHuman(summary.session.durationSec)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (summary.newPrs.isNotEmpty()) {
                item {
                    Surface(
                        color = LocalGymColors.current.prGold.copy(alpha = 0.14f),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth().testTag("summary_pr_banner")
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                "${summary.newPrs.size} New Personal Record${if (summary.newPrs.size == 1) "" else "s"}!",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = LocalGymColors.current.prGold
                            )
                            Text(
                                summary.newPrs.joinToString(" • ") { it.recordType.displayName },
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            }

            // 4-Card KPI Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SummaryKpiCard(
                            label = "Total Volume",
                            value = GymCalculators.formatVolume(summary.totalVolumeKg, displayUnit),
                            delta = summary.previousVolumeDeltaKg?.let { d ->
                                val sign = if (d >= 0) "+" else ""
                                "$sign${GymCalculators.formatVolume(d, displayUnit)} vs last"
                            },
                            modifier = Modifier.weight(1f).testTag("summary_total_volume")
                        )
                        SummaryKpiCard(
                            label = "Working Sets",
                            value = summary.completedWorkingSets.toString(),
                            delta = null,
                            modifier = Modifier.weight(1f).testTag("summary_working_sets")
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SummaryKpiCard(
                            label = "Working Reps",
                            value = summary.totalWorkingReps.toString(),
                            delta = null,
                            modifier = Modifier.weight(1f).testTag("summary_working_reps")
                        )
                        SummaryKpiCard(
                            label = "Exercises",
                            value = summary.completedExercisesCount.toString(),
                            delta = null,
                            modifier = Modifier.weight(1f).testTag("summary_exercises_count")
                        )
                    }
                }
            }

            item {
                Text("Exercise Breakdown", style = MaterialTheme.typography.titleMedium)
            }

            items(summary.exerciseSummaries) { ex ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(ex.exerciseName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                if (ex.isBodyweightOnly) "Bodyweight" else GymCalculators.formatVolume(ex.volumeKg, displayUnit),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (ex.newPrTypes.isNotEmpty()) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                ex.newPrTypes.distinct().forEach { type -> PrBadge(type.displayName) }
                            }
                        }
                        ex.completedWorkingSets.forEach { s ->
                            val w = GymCalculators.displayWeight(s.weightKg, s.enteredWeight, s.enteredUnit, displayUnit)
                            val txt = if (s.weightKg <= 0.0) "Bodyweight × ${s.reps}" else "${GymCalculators.formatWeight(w)} $unitLabel × ${s.reps}"
                            Text("Set ${s.setNumber}: $txt", style = MaterialTheme.typography.bodyMedium)
                        }
                        val excludedParts = buildList {
                            if (ex.excludedWarmupCount > 0) add("${ex.excludedWarmupCount} warm-up")
                            if (ex.excludedSkippedCount > 0) add("${ex.excludedSkippedCount} skipped")
                        }
                        if (excludedParts.isNotEmpty()) {
                            Text(
                                "${excludedParts.joinToString(", ")} excluded from volume",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = notes,
                    onValueChange = { if (it.length <= 1000) notes = it },
                    label = { Text("Workout Notes") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 4
                )
            }
            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun SummaryKpiCard(
    label: String,
    value: String,
    delta: String?,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                value,
                style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.Bold
            )
            if (delta != null) {
                Text(delta, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
            }
        }
    }
}
