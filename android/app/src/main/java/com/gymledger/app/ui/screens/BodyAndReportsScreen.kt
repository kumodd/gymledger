package com.gymledger.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gymledger.app.domain.calc.GymCalculators
import com.gymledger.app.domain.model.BodyDeltaRow
import com.gymledger.app.domain.model.BodyMeasurement
import com.gymledger.app.domain.model.BodyWeightPoint
import com.gymledger.app.domain.model.PeriodReport
import com.gymledger.app.domain.model.ReportPeriod
import com.gymledger.app.domain.model.ReportVolumeBucket
import com.gymledger.app.domain.model.WeightUnit
import com.gymledger.app.ui.components.formatDurationHuman
import com.gymledger.app.ui.theme.LocalGymColors
import com.gymledger.app.ui.theme.MonoLabelStyle
import com.gymledger.app.ui.viewmodel.MainUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BodyAndReportsScreen(
    uiState: MainUiState,
    initialTab: Int = 0,
    openLogDialogInitially: Boolean = false,
    buildPeriodReport: (ReportPeriod, Int) -> PeriodReport,
    exportReportText: (ReportPeriod, Int) -> String,
    onSaveBodySpecs: (displayName: String?, age: Int?, heightCm: Double?, targetWeightKg: Double?, onDone: (Boolean) -> Unit) -> Unit,
    onSaveMeasurement: (BodyMeasurement, (Boolean) -> Unit) -> Unit,
    onDeleteMeasurement: (String) -> Unit,
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val unit = uiState.settings.weightUnit
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) } // 0=Reports, 1=Body Log
    var selectedPeriod by remember { mutableStateOf(ReportPeriod.WEEKLY) }
    var periodOffset by remember { mutableIntStateOf(0) }

    var showSpecsDialog by remember { mutableStateOf(false) }
    var editingMeasurement by remember { mutableStateOf<BodyMeasurement?>(null) }
    var showMeasurementDialog by remember(openLogDialogInitially) { mutableStateOf(openLogDialogInitially) }
    var deletingMeasurement by remember { mutableStateOf<BodyMeasurement?>(null) }

    val report = remember(
        selectedPeriod,
        periodOffset,
        uiState.completedSessions,
        uiState.personalRecords,
        uiState.bodyMeasurements,
        uiState.profile,
        unit
    ) {
        buildPeriodReport(selectedPeriod, periodOffset)
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri != null) {
            val content = exportReportText(selectedPeriod, periodOffset)
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { it.write(content.toByteArray(Charsets.UTF_8)) }
            }.onSuccess { onShowMessage("Report exported") }
                .onFailure { onShowMessage("Failed to export report") }
        }
    }

    if (showSpecsDialog) {
        EditPersonaSpecsDialog(
            uiState = uiState,
            onDismiss = { showSpecsDialog = false },
            onSave = { name, age, heightCm, targetKg ->
                onSaveBodySpecs(name, age, heightCm, targetKg) { ok ->
                    if (ok) showSpecsDialog = false
                }
            }
        )
    }

    if (showMeasurementDialog) {
        BodyMeasurementDialog(
            existing = editingMeasurement,
            profileHeightCm = uiState.profile?.heightCm,
            unit = unit,
            onDismiss = {
                showMeasurementDialog = false
                editingMeasurement = null
            },
            onSave = { m ->
                onSaveMeasurement(m) { ok ->
                    if (ok) {
                        showMeasurementDialog = false
                        editingMeasurement = null
                    }
                }
            }
        )
    }

    deletingMeasurement?.let { target ->
        AlertDialog(
            onDismissRequest = { deletingMeasurement = null },
            title = { Text("Delete Check-In?") },
            text = { Text("This body measurement entry will be permanently removed from this device.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteMeasurement(target.id)
                        deletingMeasurement = null
                    }
                ) { Text("Delete", color = LocalGymColors.current.dangerRed) }
            },
            dismissButton = {
                TextButton(onClick = { deletingMeasurement = null }) { Text("Cancel") }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("body_reports_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                title = { Text("Body & Reports", fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(
                        onClick = {
                            val fileTag = "${selectedPeriod.name.lowercase()}_${report.startDateIso}"
                            exportLauncher.launch("gymledger_report_$fileTag.txt")
                        },
                        modifier = Modifier.testTag("reports_export_btn")
                    ) {
                        Icon(Icons.Default.FileDownload, contentDescription = "Export Report")
                    }
                    TextButton(
                        onClick = {
                            editingMeasurement = null
                            showMeasurementDialog = true
                        },
                        modifier = Modifier.testTag("body_log_add_btn")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(2.dp))
                        Text("Log")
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                    modifier = Modifier.testTag("reports_tab_btn")
                ) { Text("Reports") }
                SegmentedButton(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                    modifier = Modifier.testTag("body_log_tab_btn")
                ) { Text("Body Log") }
            }

            if (selectedTab == 0) {
                ReportsTabContent(
                    report = report,
                    selectedPeriod = selectedPeriod,
                    periodOffset = periodOffset,
                    unit = unit,
                    onSelectPeriod = {
                        selectedPeriod = it
                        periodOffset = 0
                    },
                    onPrev = { periodOffset -= 1 },
                    onNext = { if (periodOffset < 0) periodOffset += 1 }
                )
            } else {
                BodyLogTabContent(
                    uiState = uiState,
                    onEditSpecs = { showSpecsDialog = true },
                    onLogCheckIn = {
                        editingMeasurement = null
                        showMeasurementDialog = true
                    },
                    onEditMeasurement = {
                        editingMeasurement = it
                        showMeasurementDialog = true
                    },
                    onDeleteMeasurement = { deletingMeasurement = it }
                )
            }
        }
    }
}

@Composable
private fun ReportsTabContent(
    report: PeriodReport,
    selectedPeriod: ReportPeriod,
    periodOffset: Int,
    unit: WeightUnit,
    onSelectPeriod: (ReportPeriod) -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit
) {
    val unitLabel = if (unit == WeightUnit.KG) "kg" else "lb"
    val gym = LocalGymColors.current

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Pinned 5-Period Selector
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("report_period_row"),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(ReportPeriod.entries) { period ->
                FilterChip(
                    selected = selectedPeriod == period,
                    onClick = { onSelectPeriod(period) },
                    label = { Text(period.displayName) },
                    modifier = Modifier.testTag("report_period_${period.name}")
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("reports_list"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Date Range Navigator
            item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, gym.cardBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onPrev, modifier = Modifier.testTag("report_prev_btn")) {
                        Icon(Icons.Default.ChevronLeft, contentDescription = "Previous Period")
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = report.rangeLabel,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.testTag("report_range_label")
                        )
                        Text(
                            text = if (periodOffset == 0) "Current ${selectedPeriod.displayName}" else "${selectedPeriod.displayName} Report",
                            style = MonoLabelStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onNext,
                        enabled = periodOffset < 0,
                        modifier = Modifier.testTag("report_next_btn")
                    ) {
                        Icon(Icons.Default.ChevronRight, contentDescription = "Next Period")
                    }
                }
            }
        }

        // Deterministic Plain-English Recap Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("report_recap_card"),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(listOf(gym.heroGradientStart, gym.heroGradientEnd)))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "${selectedPeriod.displayName.uppercase()} RECAP",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = report.recapText,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Consistency: ${report.workoutsCount}/${report.targetWorkoutsInPeriod}",
                            style = MonoLabelStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "${report.consistencyPct}%",
                            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    LinearProgressIndicator(
                        progress = { (report.consistencyPct / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(8.dp)
                    )
                }
            }
        }

        // Training KPI Grid (3 rows × 2 cols)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Training Summary", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                val deltaBadge = report.volumeDeltaPct?.let {
                    val sign = if (it >= 0) "+" else ""
                    "$sign${GymCalculators.formatWeight(it)}% vs prior"
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KpiStatCard(
                        title = "Workouts",
                        value = "${report.workoutsCount}",
                        subtitle = "Target ${report.targetWorkoutsInPeriod}",
                        modifier = Modifier.weight(1f)
                    )
                    KpiStatCard(
                        title = "Total Volume",
                        value = GymCalculators.formatVolume(report.totalVolumeKg, unit),
                        subtitle = deltaBadge ?: "No prior data",
                        subtitleColor = when {
                            report.volumeDeltaPct == null -> MaterialTheme.colorScheme.onSurfaceVariant
                            report.volumeDeltaPct >= 0 -> MaterialTheme.colorScheme.secondary
                            else -> gym.warmupAmber
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KpiStatCard(
                        title = "Working Sets",
                        value = "${report.totalWorkingSets}",
                        subtitle = "${report.totalWorkingReps} total reps",
                        modifier = Modifier.weight(1f)
                    )
                    KpiStatCard(
                        title = "Training Time",
                        value = formatDurationHuman(report.totalDurationSec),
                        subtitle = "${report.prsAchievedCount} new PR${if (report.prsAchievedCount == 1) "" else "s"}",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Body Snapshot Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("report_body_snapshot_card"),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, gym.cardBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Body Snapshot", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            "${report.checkInsCount} check-in${if (report.checkInsCount == 1) "" else "s"}",
                            style = MonoLabelStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        BodyStatMini(
                            label = "Latest Wt",
                            value = report.latestWeightKg?.let {
                                "${GymCalculators.formatWeight(GymCalculators.kgToUnit(it, unit))} $unitLabel"
                            } ?: "—",
                            modifier = Modifier.weight(1f)
                        )
                        BodyStatMini(
                            label = "Avg Wt",
                            value = report.avgWeightKg?.let {
                                "${GymCalculators.formatWeight(GymCalculators.kgToUnit(it, unit))} $unitLabel"
                            } ?: "—",
                            modifier = Modifier.weight(1f)
                        )
                        BodyStatMini(
                            label = "Change",
                            value = report.weightDeltaKg?.let { d ->
                                val sign = if (d > 0) "+" else if (d < 0) "-" else ""
                                "$sign${GymCalculators.formatWeight(GymCalculators.kgToUnit(abs(d), unit))} $unitLabel"
                            } ?: "—",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        BodyStatMini(
                            label = "BMI",
                            value = report.bmi?.let { "${it.bmi} (${it.category})" } ?: "—",
                            modifier = Modifier.weight(1.3f)
                        )
                        BodyStatMini(
                            label = "Height",
                            value = report.effectiveHeightCm?.let { GymCalculators.formatHeight(it, unit) } ?: "—",
                            modifier = Modifier.weight(0.9f)
                        )
                        BodyStatMini(
                            label = "Age",
                            value = report.age?.let { "$it yrs" } ?: "—",
                            modifier = Modifier.weight(0.8f)
                        )
                    }
                    if (report.targetWeightKg != null && report.latestWeightKg != null) {
                        val diffKg = report.latestWeightKg - report.targetWeightKg
                        val diffDisp = GymCalculators.formatWeight(GymCalculators.kgToUnit(abs(diffKg), unit))
                        val goalStr = GymCalculators.formatWeight(GymCalculators.kgToUnit(report.targetWeightKg, unit))
                        val status = when {
                            abs(diffKg) < 0.2 -> "At your target weight ($goalStr $unitLabel)!"
                            diffKg > 0 -> "$diffDisp $unitLabel above goal ($goalStr $unitLabel)"
                            else -> "$diffDisp $unitLabel below goal ($goalStr $unitLabel)"
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Goal Progress: $status",
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                    Text(
                        "BMI is a general mathematical ratio and does not distinguish muscle mass from body fat; not medical advice.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Training Volume Bar Chart
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, gym.cardBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "${selectedPeriod.displayName} Volume Trend",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    VolumeBarChart(
                        buckets = report.volumeBuckets,
                        barColor = MaterialTheme.colorScheme.primary,
                        emptyBarColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                }
            }
        }

        // Body Weight Trend Line Chart
        if (report.weightPoints.isNotEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, gym.cardBorder)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Body Weight Trend ($unitLabel)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        BodyWeightTrendChart(
                            points = report.weightPoints,
                            targetWeightKg = report.targetWeightKg,
                            lineColor = MaterialTheme.colorScheme.secondary,
                            goalColor = gym.warmupAmber
                        )
                        if (report.targetWeightKg != null) {
                            Text(
                                "Dashed line: Goal weight (${GymCalculators.formatWeight(GymCalculators.kgToUnit(report.targetWeightKg, unit))} $unitLabel)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Measurements Delta Table
        if (report.measurementDeltas.isNotEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, gym.cardBorder)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Measurement Changes", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Text("Metric", style = MonoLabelStyle, modifier = Modifier.weight(1.2f), color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Start", style = MonoLabelStyle, modifier = Modifier.weight(1f), textAlign = TextAlign.End, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Latest", style = MonoLabelStyle, modifier = Modifier.weight(1f), textAlign = TextAlign.End, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Delta", style = MonoLabelStyle, modifier = Modifier.weight(1f), textAlign = TextAlign.End, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        HorizontalDivider()
                        report.measurementDeltas.forEach { row ->
                            MeasurementDeltaRowView(row)
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(64.dp)) }
        }
    }
}

@Composable
private fun BodyLogTabContent(
    uiState: MainUiState,
    onEditSpecs: () -> Unit,
    onLogCheckIn: () -> Unit,
    onEditMeasurement: (BodyMeasurement) -> Unit,
    onDeleteMeasurement: (BodyMeasurement) -> Unit
) {
    val unit = uiState.settings.weightUnit
    val unitLabel = if (unit == WeightUnit.KG) "kg" else "lb"
    val status = uiState.weeklyCheckInStatus
    val profile = uiState.profile
    val gym = LocalGymColors.current
    val dateFmt = remember { SimpleDateFormat("EEE, MMM d, yyyy • h:mm a", Locale.US) }

    val latestWeightKg = status.latestMeasurement?.weightKg
    val effectiveHeightCm = status.latestMeasurement?.heightCm ?: profile?.heightCm
    val bmi = GymCalculators.calculateBmi(latestWeightKg, effectiveHeightCm)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Persona Specs Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("persona_specs_card"),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, gym.cardBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column {
                                Text("Personal Body Profile", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                profile?.displayName?.let {
                                    Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                        OutlinedButton(
                            onClick = onEditSpecs,
                            modifier = Modifier.testTag("edit_persona_specs_btn")
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Edit Specs")
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        BodyStatMini(
                            label = "Age",
                            value = profile?.age?.let { "$it yrs" } ?: "Not set",
                            modifier = Modifier.weight(1f)
                        )
                        BodyStatMini(
                            label = "Height / Length",
                            value = profile?.heightCm?.let { GymCalculators.formatHeight(it, unit) } ?: "Not set",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        BodyStatMini(
                            label = "Goal Weight",
                            value = profile?.targetWeightKg?.let {
                                "${GymCalculators.formatWeight(GymCalculators.kgToUnit(it, unit))} $unitLabel"
                            } ?: "Not set",
                            modifier = Modifier.weight(1f)
                        )
                        BodyStatMini(
                            label = "Current BMI",
                            value = bmi?.let { "${it.bmi} • ${it.category}" } ?: "Log wt & ht",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Text(
                        "BMI is a non-medical estimate and does not distinguish muscle from body fat.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Weekly Check-In Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("weekly_checkin_card"),
                colors = CardDefaults.cardColors(
                    containerColor = if (status.loggedThisWeek)
                        MaterialTheme.colorScheme.secondary.copy(alpha = 0.12f)
                    else
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                ),
                border = BorderStroke(
                    1.dp,
                    if (status.loggedThisWeek) MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)
                    else MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                )
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(
                                imageVector = if (status.loggedThisWeek) Icons.Default.CheckCircle else Icons.Default.Schedule,
                                contentDescription = null,
                                tint = if (status.loggedThisWeek) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = if (status.loggedThisWeek) "Logged this week ✓" else "Weekly check-in due",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.testTag("weekly_checkin_status_text")
                            )
                        }
                        if (status.weeklyStreak > 0) {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    "${status.weeklyStreak}w streak",
                                    style = MonoLabelStyle,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = status.daysSinceLastLog?.let { d ->
                            if (d == 0) "Last check-in: Today" else "Last check-in: $d day${if (d == 1) "" else "s"} ago"
                        } ?: "Track your body weight, height, body fat %, and measurements weekly.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = onLogCheckIn,
                        modifier = Modifier.fillMaxWidth().testTag("log_checkin_btn")
                    ) {
                        Icon(Icons.Default.MonitorWeight, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Log Body Check-In")
                    }
                }
            }
        }

        // History Header
        item {
            Text(
                "Check-In History (${uiState.bodyMeasurements.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        if (uiState.bodyMeasurements.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Text(
                        "No body check-ins recorded yet. Tap \"Log Body Check-In\" to start tracking trends over time.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(uiState.bodyMeasurements, key = { it.id }) { entry ->
                val entryHeight = entry.heightCm ?: profile?.heightCm
                val entryBmi = GymCalculators.calculateBmi(entry.weightKg, entryHeight)
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("body_entry_${entry.id}"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, gym.cardBorder)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = entry.weightKg?.let { wtKg ->
                                        val disp = GymCalculators.displayWeight(
                                            weightKg = wtKg,
                                            enteredWeight = entry.enteredWeight ?: wtKg,
                                            enteredUnit = entry.enteredUnit,
                                            displayUnit = unit
                                        )
                                        "${GymCalculators.formatWeight(disp)} $unitLabel"
                                    } ?: "Body Measurements",
                                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = dateFmt.format(Date(entry.recordedAt)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row {
                                IconButton(onClick = { onEditMeasurement(entry) }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit Check-In", modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onDeleteMeasurement(entry) }) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = "Delete Check-In",
                                        tint = gym.dangerRed,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        val badges = buildList {
                            entryBmi?.let { add("BMI ${it.bmi}") }
                            entry.heightCm?.let { add("Ht ${GymCalculators.formatHeight(it, unit)}") }
                            entry.bodyFatPct?.let { add("BF ${GymCalculators.formatWeight(it)}%") }
                            entry.chestCm?.let { add("Chest ${GymCalculators.formatLength(it, unit)}") }
                            entry.waistCm?.let { add("Waist ${GymCalculators.formatLength(it, unit)}") }
                            entry.hipsCm?.let { add("Hips ${GymCalculators.formatLength(it, unit)}") }
                            entry.armsCm?.let { add("Arms ${GymCalculators.formatLength(it, unit)}") }
                            entry.thighsCm?.let { add("Thighs ${GymCalculators.formatLength(it, unit)}") }
                        }
                        if (badges.isNotEmpty()) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(badges) { label ->
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = label,
                                            style = MonoLabelStyle,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                        entry.notes?.takeIf { it.isNotBlank() }?.let { n ->
                            Text(n, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(64.dp)) }
    }
}

@Composable
private fun KpiStatCard(
    title: String,
    value: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    subtitleColor: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, LocalGymColors.current.cardBorder)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                value,
                style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(subtitle, style = MonoLabelStyle, color = subtitleColor, maxLines = 1)
        }
    }
}

@Composable
private fun BodyStatMini(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun MeasurementDeltaRowView(row: BodyDeltaRow) {
    val gym = LocalGymColors.current
    val deltaColor = when {
        row.deltaDisplay == "—" -> MaterialTheme.colorScheme.onSurfaceVariant
        row.rawDelta > 0 -> MaterialTheme.colorScheme.primary
        row.rawDelta < 0 -> MaterialTheme.colorScheme.secondary
        else -> gym.cardBorder
    }
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(row.metricName, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1.2f))
        Text(row.startDisplay, style = MonoLabelStyle, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
        Text(row.latestDisplay, style = MonoLabelStyle, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
        Text(row.deltaDisplay, style = MonoLabelStyle, color = deltaColor, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
    }
}

@Composable
private fun VolumeBarChart(
    buckets: List<ReportVolumeBucket>,
    barColor: Color,
    emptyBarColor: Color
) {
    if (buckets.isEmpty()) {
        Text("No volume data for this period.", style = MaterialTheme.typography.bodySmall)
        return
    }
    val maxVol = (buckets.maxOfOrNull { it.volumeKg } ?: 0.0).coerceAtLeast(1.0)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Canvas(modifier = Modifier.fillMaxWidth().height(130.dp)) {
            val count = buckets.size
            val slotW = size.width / count.toFloat()
            val barW = (slotW * 0.6f).coerceAtLeast(6f)
            val padTop = 8f
            val chartH = size.height - padTop
            buckets.forEachIndexed { idx, bucket ->
                val ratio = (bucket.volumeKg / maxVol).toFloat().coerceIn(0f, 1f)
                val barH = if (bucket.volumeKg > 0.0) (chartH * ratio).coerceAtLeast(8f) else 6f
                val left = idx * slotW + (slotW - barW) / 2f
                val top = size.height - barH
                drawRoundRect(
                    color = if (bucket.volumeKg > 0.0) barColor else emptyBarColor,
                    topLeft = Offset(left, top),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(6f, 6f)
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth()) {
            buckets.forEach { b ->
                Text(
                    text = b.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun BodyWeightTrendChart(
    points: List<BodyWeightPoint>,
    targetWeightKg: Double?,
    lineColor: Color,
    goalColor: Color
) {
    val allVals = buildList {
        addAll(points.map { it.weightKg })
        targetWeightKg?.let { add(it) }
    }
    val minV = (allVals.minOrNull() ?: 0.0) - 1.5
    val maxV = ((allVals.maxOrNull() ?: 1.0) + 1.5).coerceAtLeast(minV + 2.0)

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Canvas(modifier = Modifier.fillMaxWidth().height(140.dp).padding(vertical = 6.dp)) {
            val w = size.width
            val h = size.height
            fun yFor(v: Double): Float = h - (((v - minV) / (maxV - minV)).toFloat() * h).coerceIn(0f, h)

            targetWeightKg?.let { goal ->
                val gy = yFor(goal)
                drawLine(
                    color = goalColor,
                    start = Offset(0f, gy),
                    end = Offset(w, gy),
                    strokeWidth = 3f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                )
            }

            if (points.size == 1) {
                drawCircle(color = lineColor, radius = 9f, center = Offset(w / 2f, yFor(points[0].weightKg)))
            } else {
                val path = Path()
                points.forEachIndexed { idx, pt ->
                    val x = idx.toFloat() / (points.size - 1).toFloat() * w
                    val y = yFor(pt.weightKg)
                    if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    drawCircle(color = lineColor, radius = 6f, center = Offset(x, y))
                }
                drawPath(path = path, color = lineColor, style = Stroke(width = 4f))
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(points.first().label, style = MonoLabelStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (points.size > 1) {
                Text(points.last().label, style = MonoLabelStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun EditPersonaSpecsDialog(
    uiState: MainUiState,
    onDismiss: () -> Unit,
    onSave: (displayName: String?, age: Int?, heightCm: Double?, targetWeightKg: Double?) -> Unit
) {
    val unit = uiState.settings.weightUnit
    val profile = uiState.profile
    val weightLabel = if (unit == WeightUnit.KG) "kg" else "lb"

    var nameText by remember { mutableStateOf(profile?.displayName.orEmpty()) }
    var ageText by remember { mutableStateOf(profile?.age?.toString().orEmpty()) }
    var heightCmText by remember {
        mutableStateOf(profile?.heightCm?.let { GymCalculators.formatWeight(it) }.orEmpty())
    }
    var heightFtText by remember {
        mutableStateOf(profile?.heightCm?.let { GymCalculators.cmToFeetInches(it).first.toString() }.orEmpty())
    }
    var heightInText by remember {
        mutableStateOf(profile?.heightCm?.let { GymCalculators.formatWeight(GymCalculators.cmToFeetInches(it).second) }.orEmpty())
    }
    var targetWeightText by remember {
        mutableStateOf(profile?.targetWeightKg?.let { GymCalculators.formatWeight(GymCalculators.kgToUnit(it, unit)) }.orEmpty())
    }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Body Profile") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = nameText,
                    onValueChange = { nameText = it },
                    label = { Text("Display Name (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("input_persona_name")
                )
                OutlinedTextField(
                    value = ageText,
                    onValueChange = { ageText = it.filter { c -> c.isDigit() } },
                    label = { Text("Age (years)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("input_persona_age")
                )
                if (unit == WeightUnit.KG) {
                    OutlinedTextField(
                        value = heightCmText,
                        onValueChange = { heightCmText = it },
                        label = { Text("Height / Length (cm)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("input_persona_height")
                    )
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = heightFtText,
                            onValueChange = { heightFtText = it.filter { c -> c.isDigit() } },
                            label = { Text("Height (ft)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("input_persona_height_ft")
                        )
                        OutlinedTextField(
                            value = heightInText,
                            onValueChange = { heightInText = it },
                            label = { Text("Inches (in)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("input_persona_height_in")
                        )
                    }
                }
                OutlinedTextField(
                    value = targetWeightText,
                    onValueChange = { targetWeightText = it },
                    label = { Text("Target Weight ($weightLabel)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("input_persona_target_weight")
                )
                errorText?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val age = ageText.trim().takeIf { it.isNotEmpty() }?.toIntOrNull()
                    if (ageText.isNotBlank() && age == null) {
                        errorText = "Enter a valid integer age."
                        return@Button
                    }
                    val heightCm = if (unit == WeightUnit.KG) {
                        heightCmText.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()
                    } else {
                        val ft = heightFtText.trim().toIntOrNull()
                        val inch = heightInText.trim().toDoubleOrNull() ?: 0.0
                        if (ft != null) GymCalculators.feetInchesToCm(ft, inch) else null
                    }
                    val targetKg = targetWeightText.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()?.let {
                        GymCalculators.toCanonicalKg(it, unit)
                    }
                    val err = GymCalculators.validateBodySpecs(age, heightCm, targetKg)
                    if (err != null) {
                        errorText = err.message
                        return@Button
                    }
                    errorText = null
                    onSave(nameText.trim(), age, heightCm, targetKg)
                },
                modifier = Modifier.testTag("save_persona_specs_btn")
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun BodyMeasurementDialog(
    existing: BodyMeasurement?,
    profileHeightCm: Double?,
    unit: WeightUnit,
    onDismiss: () -> Unit,
    onSave: (BodyMeasurement) -> Unit
) {
    val wtLabel = if (unit == WeightUnit.KG) "kg" else "lb"
    val lenLabel = if (unit == WeightUnit.KG) "cm" else "in"

    fun fmtLen(cm: Double?): String = cm?.let {
        GymCalculators.formatWeight(if (unit == WeightUnit.KG) it else GymCalculators.cmToInches(it))
    }.orEmpty()

    fun parseLenToCm(text: String): Double? {
        val v = text.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull() ?: return null
        return if (unit == WeightUnit.KG) GymCalculators.round2(v) else GymCalculators.inchesToCm(v)
    }

    var weightText by remember {
        mutableStateOf(
            existing?.weightKg?.let { wt ->
                val disp = GymCalculators.displayWeight(wt, existing.enteredWeight ?: wt, existing.enteredUnit, unit)
                GymCalculators.formatWeight(disp)
            }.orEmpty()
        )
    }
    var heightText by remember {
        mutableStateOf(
            (existing?.heightCm ?: profileHeightCm)?.let { GymCalculators.formatWeight(it) }.orEmpty()
        )
    }
    var bodyFatText by remember {
        mutableStateOf(existing?.bodyFatPct?.let { GymCalculators.formatWeight(it) }.orEmpty())
    }
    var chestText by remember { mutableStateOf(fmtLen(existing?.chestCm)) }
    var waistText by remember { mutableStateOf(fmtLen(existing?.waistCm)) }
    var hipsText by remember { mutableStateOf(fmtLen(existing?.hipsCm)) }
    var armsText by remember { mutableStateOf(fmtLen(existing?.armsCm)) }
    var thighsText by remember { mutableStateOf(fmtLen(existing?.thighsCm)) }
    var notesText by remember { mutableStateOf(existing?.notes.orEmpty()) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("body_measurement_dialog"),
        title = { Text(if (existing == null) "Log Body Check-In" else "Edit Body Check-In") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = weightText,
                        onValueChange = { weightText = it },
                        label = { Text("Weight ($wtLabel)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("input_body_weight")
                    )
                    OutlinedTextField(
                        value = bodyFatText,
                        onValueChange = { bodyFatText = it },
                        label = { Text("Body Fat %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("input_body_fat")
                    )
                }
                OutlinedTextField(
                    value = heightText,
                    onValueChange = { heightText = it },
                    label = { Text("Height / Length (cm)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("input_body_height")
                )
                Text("Circumferences ($lenLabel, optional)", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = chestText,
                        onValueChange = { chestText = it },
                        label = { Text("Chest") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("input_body_chest")
                    )
                    OutlinedTextField(
                        value = waistText,
                        onValueChange = { waistText = it },
                        label = { Text("Waist") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("input_body_waist")
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = hipsText,
                        onValueChange = { hipsText = it },
                        label = { Text("Hips") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("input_body_hips")
                    )
                    OutlinedTextField(
                        value = armsText,
                        onValueChange = { armsText = it },
                        label = { Text("Arms") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("input_body_arms")
                    )
                }
                OutlinedTextField(
                    value = thighsText,
                    onValueChange = { thighsText = it },
                    label = { Text("Thighs ($lenLabel)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("input_body_thighs")
                )
                OutlinedTextField(
                    value = notesText,
                    onValueChange = { notesText = it },
                    label = { Text("Notes (optional)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("input_body_notes")
                )
                errorText?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val enteredWt = weightText.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()
                    if (weightText.isNotBlank() && enteredWt == null) {
                        errorText = "Enter a valid body weight."
                        return@Button
                    }
                    val wtKg = enteredWt?.let { GymCalculators.toCanonicalKg(it, unit) }
                    val htCm = heightText.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()
                    val bf = bodyFatText.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()

                    val measurement = BodyMeasurement(
                        id = existing?.id ?: UUID.randomUUID().toString(),
                        recordedAt = existing?.recordedAt ?: System.currentTimeMillis(),
                        weightKg = wtKg,
                        enteredWeight = enteredWt,
                        enteredUnit = unit,
                        heightCm = htCm,
                        bodyFatPct = bf,
                        chestCm = parseLenToCm(chestText),
                        waistCm = parseLenToCm(waistText),
                        hipsCm = parseLenToCm(hipsText),
                        armsCm = parseLenToCm(armsText),
                        thighsCm = parseLenToCm(thighsText),
                        notes = notesText.trim().takeIf { it.isNotEmpty() }
                    )
                    val err = GymCalculators.validateBodyMeasurement(measurement)
                    if (err != null) {
                        errorText = err.message
                        return@Button
                    }
                    errorText = null
                    onSave(measurement)
                },
                modifier = Modifier.testTag("save_body_measurement_btn")
            ) { Text("Save Check-In") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
