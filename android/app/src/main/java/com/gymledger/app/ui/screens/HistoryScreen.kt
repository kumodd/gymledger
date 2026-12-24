package com.gymledger.app.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.gymledger.app.domain.calc.GymCalculators
import com.gymledger.app.domain.model.WorkoutSession
import com.gymledger.app.ui.components.formatDurationHuman
import com.gymledger.app.ui.viewmodel.MainUiState
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    uiState: MainUiState,
    onOpenSessionDetail: (String) -> Unit,
    onOpenAnalytics: () -> Unit,
    onOpenReports: () -> Unit
) {
    var viewMode by remember { mutableIntStateOf(0) } // 0=List, 1=Calendar
    var query by remember { mutableStateOf("") }
    var compareA by remember { mutableStateOf<WorkoutSession?>(null) }
    var compareB by remember { mutableStateOf<WorkoutSession?>(null) }
    var compareMode by remember { mutableStateOf(false) }

    val dateFmt = remember { SimpleDateFormat("EEE, MMM d • h:mm a", Locale.US) }

    val filtered = remember(uiState.completedSessions, query, uiState.exercisesById) {
        val q = query.trim().lowercase()
        uiState.completedSessions.filter { s ->
            q.isEmpty() ||
                s.name.lowercase().contains(q) ||
                (s.notes?.lowercase()?.contains(q) == true) ||
                s.exercises.any { we ->
                    uiState.exercisesById[we.exerciseId]?.name?.lowercase()?.contains(q) == true
                }
        }
    }

    if (compareA != null && compareB != null) {
        val a = compareA!!
        val b = compareB!!
        AlertDialog(
            onDismissRequest = { compareA = null; compareB = null; compareMode = false },
            title = { Text("Side-by-Side Comparison") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(a.name, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text(b.name, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(GymCalculators.formatVolume(a.totalVolumeKg, uiState.settings.weightUnit), modifier = Modifier.weight(1f))
                        Text(GymCalculators.formatVolume(b.totalVolumeKg, uiState.settings.weightUnit), modifier = Modifier.weight(1f))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(formatDurationHuman(a.durationSec), modifier = Modifier.weight(1f))
                        Text(formatDurationHuman(b.durationSec), modifier = Modifier.weight(1f))
                    }
                    val delta = b.totalVolumeKg - a.totalVolumeKg
                    Text(
                        "Volume Difference: ${if (delta >= 0) "+" else ""}${GymCalculators.formatVolume(delta, uiState.settings.weightUnit)}",
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { compareA = null; compareB = null; compareMode = false }) { Text("Close") }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("History", fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(
                        onClick = {
                            compareMode = !compareMode
                            compareA = null
                            compareB = null
                        },
                        modifier = Modifier.testTag("history_compare_btn")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.CompareArrows,
                            contentDescription = "Compare Sessions",
                            tint = if (compareMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(
                        onClick = onOpenReports,
                        modifier = Modifier.testTag("history_reports_btn")
                    ) {
                        Icon(Icons.Default.Assessment, contentDescription = "Multi-Period Reports")
                    }
                    IconButton(
                        onClick = onOpenAnalytics,
                        modifier = Modifier.testTag("history_analytics_btn")
                    ) {
                        Icon(Icons.Default.BarChart, contentDescription = "Progress Analytics")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = viewMode == 0,
                    onClick = { viewMode = 0 },
                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                    modifier = Modifier.testTag("history_tab_list")
                ) { Text("List") }
                SegmentedButton(
                    selected = viewMode == 1,
                    onClick = { viewMode = 1 },
                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                    modifier = Modifier.testTag("history_tab_calendar")
                ) { Text("Calendar") }
            }

            if (compareMode) {
                Text(
                    if (compareA == null) "Select first workout to compare" else "Select second workout to compare with '${compareA!!.name}'",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (viewMode == 0) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    placeholder = { Text("Search by exercise, routine, or note...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("history_search_input")
                )
                if (filtered.isEmpty()) {
                    Text(
                        "No completed workouts match.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 12.dp)
                    )
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(filtered, key = { it.id }) { session ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (compareMode) {
                                            if (compareA == null) compareA = session
                                            else if (compareA!!.id != session.id) compareB = session
                                        } else {
                                            onOpenSessionDetail(session.id)
                                        }
                                    }
                                    .testTag("history_item_${session.name}"),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(session.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text(
                                            "${dateFmt.format(Date(session.startedAt))} • ${formatDurationHuman(session.durationSec)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            "${session.exercises.size} exercises",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        GymCalculators.formatVolume(session.totalVolumeKg, uiState.settings.weightUnit),
                                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                        item { Spacer(modifier = Modifier.height(80.dp)) }
                    }
                }
            } else {
                MonthlyCalendarView(
                    completedSessions = uiState.completedSessions,
                    onSelectDaySession = { onOpenSessionDetail(it.id) }
                )
            }
        }
    }
}

@Composable
private fun MonthlyCalendarView(
    completedSessions: List<WorkoutSession>,
    onSelectDaySession: (WorkoutSession) -> Unit
) {
    val ym = remember { YearMonth.now() }
    val zone = ZoneId.systemDefault()
    val sessionsByDate = remember(completedSessions) {
        completedSessions.groupBy { s ->
            Instant.ofEpochMilli(s.completedAt ?: s.startedAt).atZone(zone).toLocalDate()
        }
    }
    val days = remember(ym) { (1..ym.lengthOfMonth()).map { ym.atDay(it) } }
    val today = LocalDate.now()

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            "${ym.month.name.lowercase().replaceFirstChar { it.uppercase() }} ${ym.year}",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        LazyVerticalGrid(
            columns = GridCells.Fixed(7),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(days) { date ->
                val daySessions = sessionsByDate[date].orEmpty()
                val hasWorkout = daySessions.isNotEmpty()
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                hasWorkout -> MaterialTheme.colorScheme.secondary
                                date == today -> MaterialTheme.colorScheme.primaryContainer
                                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                            }
                        )
                        .clickable(enabled = hasWorkout) {
                            daySessions.firstOrNull()?.let(onSelectDaySession)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        date.dayOfMonth.toString(),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (hasWorkout) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}
