package com.gymledger.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gymledger.app.domain.model.RestTimerState
import com.gymledger.app.domain.model.TimerPhase

/**
 * CMP-01: Persistent Collapsed Rest Timer Dock (56dp).
 */
@Composable
fun RestTimerDock(
    state: RestTimerState,
    onExpand: () -> Unit,
    onAdjust: (Int) -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (state.phase != TimerPhase.RUNNING && state.phase != TimerPhase.PAUSED && state.phase != TimerPhase.COMPLETED) return
    val progress = if (state.totalDurationSec > 0) {
        (state.remainingSec.toFloat() / state.totalDurationSec.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("rest_timer_dock")
            .clickable { onExpand() },
        color = MaterialTheme.colorScheme.surfaceVariant,
        tonalElevation = 6.dp,
        shadowElevation = 6.dp
    ) {
        Column {
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp),
                color = if (state.phase == TimerPhase.COMPLETED) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Timer,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = if (state.phase == TimerPhase.COMPLETED) "Rest Done!" else formatDurationMmSs(state.remainingSec),
                            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.testTag("rest_timer_dock_clock")
                        )
                        if (state.exerciseName.isNotBlank()) {
                            Text(
                                text = state.exerciseName,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    TextButton(
                        onClick = { onAdjust(-15) },
                        modifier = Modifier.testTag("rest_timer_dock_minus15")
                    ) { Text("-15s") }
                    TextButton(
                        onClick = { onAdjust(15) },
                        modifier = Modifier.testTag("rest_timer_dock_plus15")
                    ) { Text("+15s") }
                    TextButton(
                        onClick = onSkip,
                        modifier = Modifier.testTag("rest_timer_dock_skip")
                    ) { Text("Skip") }
                }
            }
        }
    }
}

/**
 * CMP-02: Expanded Rest Timer Sheet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RestTimerSheet(
    state: RestTimerState,
    onDismiss: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onAdjust: (Int) -> Unit,
    onReset: () -> Unit,
    onSkip: () -> Unit,
    onStartPreset: (Int) -> Unit
) {
    val progress = if (state.totalDurationSec > 0) {
        (state.remainingSec.toFloat() / state.totalDurationSec.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val activeColor = MaterialTheme.colorScheme.primary

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = if (state.exerciseName.isNotBlank()) "Rest • ${state.exerciseName}" else "Rest Timer",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Box(
                modifier = Modifier.size(210.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(200.dp)) {
                    drawArc(
                        color = trackColor,
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = activeColor,
                        startAngle = -90f,
                        sweepAngle = 360f * progress,
                        useCenter = false,
                        style = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = formatDurationMmSs(state.remainingSec),
                        fontSize = 38.sp,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.displaySmall.copy(fontFeatureSettings = "tnum"),
                        modifier = Modifier
                            .testTag("rest_timer_sheet_clock")
                            .semantics { contentDescription = "Rest timer ${state.remainingSec} seconds remaining" }
                    )
                    Text(
                        text = if (state.phase == TimerPhase.PAUSED) "PAUSED" else "WALL-CLOCK ACCURATE",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { onAdjust(-15) },
                    modifier = Modifier.height(48.dp).testTag("rest_timer_sheet_minus15")
                ) { Text("-15s") }

                FilledIconButton(
                    onClick = { if (state.phase == TimerPhase.PAUSED) onResume() else onPause() },
                    modifier = Modifier
                        .size(56.dp)
                        .testTag("rest_timer_sheet_pause_resume"),
                    shape = CircleShape
                ) {
                    Icon(
                        imageVector = if (state.phase == TimerPhase.PAUSED) Icons.Default.PlayArrow else Icons.Default.Pause,
                        contentDescription = if (state.phase == TimerPhase.PAUSED) "Resume" else "Pause",
                        modifier = Modifier.size(28.dp)
                    )
                }

                OutlinedButton(
                    onClick = { onAdjust(15) },
                    modifier = Modifier.height(48.dp).testTag("rest_timer_sheet_plus15")
                ) { Text("+15s") }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = onReset, modifier = Modifier.testTag("rest_timer_sheet_reset")) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Reset")
                }
                Button(
                    onClick = {
                        onSkip()
                        onDismiss()
                    },
                    modifier = Modifier.testTag("rest_timer_sheet_skip")
                ) {
                    Icon(Icons.Default.SkipNext, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Skip Rest")
                }
            }

            Text("Quick Presets", style = MaterialTheme.typography.labelLarge)
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                listOf(30, 60, 90, 120, 180).forEach { sec ->
                    FilterChip(
                        selected = state.totalDurationSec == sec,
                        onClick = { onStartPreset(sec) },
                        label = { Text("${sec}s", style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.weight(1f).testTag("rest_preset_$sec")
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
