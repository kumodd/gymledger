package com.gymledger.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.gymledger.app.BuildConfig
import com.gymledger.app.domain.engine.BackupPreview
import com.gymledger.app.domain.model.AppTheme
import com.gymledger.app.domain.model.DomainError
import com.gymledger.app.domain.model.DomainResult
import com.gymledger.app.domain.model.EntitlementTier
import com.gymledger.app.domain.model.ImportMode
import com.gymledger.app.domain.model.UserSettings
import com.gymledger.app.domain.model.WeightUnit
import com.gymledger.app.ui.theme.AllThemeBundles
import com.gymledger.app.ui.theme.DisplayFontFamily
import com.gymledger.app.ui.theme.LocalGymColors
import com.gymledger.app.ui.theme.MonoLabelStyle
import com.gymledger.app.ui.viewmodel.MainUiState
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    uiState: MainUiState,
    onUpdateSettings: (UserSettings) -> Unit,
    onOpenPaywall: () -> Unit,
    onExportJson: suspend () -> String,
    onExportCsv: suspend () -> String,
    onExportBodyCsv: suspend () -> String,
    onOpenBodyAndReports: () -> Unit,
    onValidateImport: (String) -> DomainResult<BackupPreview>,
    onPerformImport: (BackupPreview, ImportMode) -> Unit,
    onResetAllData: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val s = uiState.settings

    var showResetDialog by remember { mutableStateOf(false) }
    var resetConfirmText by remember { mutableStateOf("") }
    var importPreview by remember { mutableStateOf<BackupPreview?>(null) }
    var importError by remember { mutableStateOf<String?>(null) }

    val dateTag = remember { SimpleDateFormat("yyyyMMdd", Locale.US).format(Date()) }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val payload = onExportJson()
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
                }.onSuccess { onShowMessage("JSON backup exported") }
                    .onFailure { onShowMessage("Failed to write backup file") }
            }
        }
    }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val payload = onExportCsv()
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
                }.onSuccess { onShowMessage("CSV logs exported") }
                    .onFailure { onShowMessage("Failed to write CSV file") }
            }
        }
    }

    val exportBodyCsvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val payload = onExportBodyCsv()
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
                }.onSuccess { onShowMessage("Body measurements CSV exported") }
                    .onFailure { onShowMessage("Failed to write body CSV file") }
            }
        }
    }

    val importJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
            }.onSuccess { raw ->
                when (val res = onValidateImport(raw)) {
                    is DomainResult.Success -> {
                        importPreview = res.data
                        importError = null
                    }
                    is DomainResult.Failure -> {
                        importError = (res.error as? DomainError.CorruptImport)?.reason ?: "Invalid backup file."
                    }
                }
            }.onFailure {
                importError = "Could not read selected file."
            }
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false; resetConfirmText = "" },
            title = { Text("Reset All Local Data?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("This permanently deletes all routines, custom exercises, workouts, notes, and PRs on this device. Type DELETE to confirm.")
                    OutlinedTextField(
                        value = resetConfirmText,
                        onValueChange = { resetConfirmText = it },
                        placeholder = { Text("Type DELETE") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("reset_confirm_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = resetConfirmText == "DELETE",
                    onClick = {
                        showResetDialog = false
                        resetConfirmText = ""
                        onResetAllData()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = LocalGymColors.current.dangerRed),
                    modifier = Modifier.testTag("reset_confirm_btn")
                ) { Text("Delete Everything") }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false; resetConfirmText = "" }) { Text("Cancel") }
            }
        )
    }

    importPreview?.let { preview ->
        AlertDialog(
            onDismissRequest = { importPreview = null },
            title = { Text("Import Backup Preview") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Schema v${preview.backup.schemaVersion} verified.")
                    Text("• ${preview.routinesCount} routines")
                    Text("• ${preview.workoutsCount} completed workouts")
                    Text("• ${preview.customExercisesCount} custom exercises")
                    Text("• ${preview.notesCount} exercise notes")
                    Text("• ${preview.bodyMeasurementsCount} body check-ins")
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onPerformImport(preview, ImportMode.MERGE)
                        importPreview = null
                    },
                    modifier = Modifier.testTag("import_merge_btn")
                ) { Text("Merge") }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = {
                        onPerformImport(preview, ImportMode.REPLACE)
                        importPreview = null
                    },
                    modifier = Modifier.testTag("import_replace_btn")
                ) { Text("Replace All") }
            }
        )
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Settings & Data", fontWeight = FontWeight.Bold) }) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Pro Status Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            if (uiState.entitlementTier == EntitlementTier.PREMIUM) "GymLedger Pro Active" else "Free Tier",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.testTag("settings_tier_label")
                        )
                        Text(
                            if (uiState.entitlementTier == EntitlementTier.PREMIUM) "Cached locally • Works offline"
                            else "${uiState.plans.size} / ${uiState.freePlanLimit} active routines used",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                    if (uiState.entitlementTier == EntitlementTier.FREE) {
                        Button(onClick = onOpenPaywall, modifier = Modifier.testTag("settings_upgrade_btn")) {
                            Text("Upgrade")
                        }
                    }
                }
            }

            // Personal Body Profile Card
            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                val p = uiState.profile
                val unit = s.weightUnit
                val unitLabel = if (unit == WeightUnit.KG) "kg" else "lb"
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Personal Body Profile", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        listOfNotNull(
                            p?.age?.let { "Age $it yrs" },
                            p?.heightCm?.let { "Height ${com.gymledger.app.domain.calc.GymCalculators.formatHeight(it, unit)}" },
                            p?.targetWeightKg?.let { "Goal ${com.gymledger.app.domain.calc.GymCalculators.formatWeight(com.gymledger.app.domain.calc.GymCalculators.kgToUnit(it, unit))} $unitLabel" }
                        ).ifEmpty { listOf("No body specs set yet") }.joinToString(" • "),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = onOpenBodyAndReports,
                        modifier = Modifier.fillMaxWidth().testTag("settings_open_body_btn")
                    ) { Text("Open Body Log & Reports") }
                }
            }

            // Units & Theme
            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Preferences", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Weight Unit", style = MaterialTheme.typography.labelLarge)
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = s.weightUnit == WeightUnit.KG,
                            onClick = { onUpdateSettings(s.weightUnit.let { s.copy(weightUnit = WeightUnit.KG) }) },
                            shape = SegmentedButtonDefaults.itemShape(0, 2),
                            modifier = Modifier.testTag("settings_unit_KG")
                        ) { Text("kg") }
                        SegmentedButton(
                            selected = s.weightUnit == WeightUnit.LB,
                            onClick = { onUpdateSettings(s.copy(weightUnit = WeightUnit.LB)) },
                            shape = SegmentedButtonDefaults.itemShape(1, 2),
                            modifier = Modifier.testTag("settings_unit_LB")
                        ) { Text("lb") }
                    }

                    Text("Default Rest Timer", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(60, 90, 120, 180).forEach { sec ->
                            FilterChip(
                                selected = s.defaultRestSec == sec,
                                onClick = { onUpdateSettings(s.copy(defaultRestSec = sec)) },
                                label = { Text("${sec}s") }
                            )
                        }
                    }

                    Text("Theme Studio", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Choose a crafted dark or light gym palette — applies immediately offline.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.testTag("theme_palette_row")
                    ) {
                        items(AllThemeBundles, key = { it.palette.name }) { bundle ->
                            val selected = s.themePalette == bundle.palette
                            Card(
                                modifier = Modifier
                                    .width(138.dp)
                                    .clickable {
                                        onUpdateSettings(
                                            s.copy(
                                                themePalette = bundle.palette,
                                                theme = if (bundle.palette.isDark) AppTheme.DARK else AppTheme.LIGHT
                                            )
                                        )
                                    }
                                    .testTag("theme_palette_${bundle.palette.name}"),
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = bundle.colorScheme.background),
                                border = BorderStroke(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) bundle.colorScheme.primary else bundle.gymColors.cardBorder
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Box(modifier = Modifier.size(14.dp).background(bundle.colorScheme.primary, CircleShape))
                                            Box(modifier = Modifier.size(14.dp).background(bundle.colorScheme.secondary, CircleShape))
                                            Box(modifier = Modifier.size(14.dp).background(bundle.colorScheme.tertiary, CircleShape))
                                        }
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = "Selected",
                                                tint = bundle.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                    // Mini surface preview bar
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(16.dp)
                                            .background(bundle.colorScheme.surface, RoundedCornerShape(6.dp))
                                    )
                                    Text(
                                        text = bundle.palette.displayName,
                                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = DisplayFontFamily),
                                        color = bundle.colorScheme.onBackground,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = if (bundle.palette.isDark) "Dark" else "Light",
                                        style = MonoLabelStyle,
                                        color = bundle.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    // Typography Specimen
                    androidx.compose.material3.Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("TYPOGRAPHY", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            Text("Outfit • Plus Jakarta Sans • JetBrains Mono", style = MaterialTheme.typography.bodySmall)
                            Text("100.0 kg × 5  •  01:30  •  e1RM 116.67", style = MonoLabelStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    Text("Mode", style = MaterialTheme.typography.labelLarge)
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        AppTheme.entries.forEachIndexed { idx, th ->
                            SegmentedButton(
                                selected = s.theme == th,
                                onClick = { onUpdateSettings(s.copy(theme = th)) },
                                shape = SegmentedButtonDefaults.itemShape(idx, 3)
                            ) { Text(th.name.lowercase().replaceFirstChar { it.uppercase() }) }
                        }
                    }

                    ToggleRow("Auto-Start Rest Timer", s.autoStartTimer) { onUpdateSettings(s.copy(autoStartTimer = it)) }
                    ToggleRow("Completion Sound", s.soundEnabled) { onUpdateSettings(s.copy(soundEnabled = it)) }
                    ToggleRow("Completion Vibration", s.vibrateEnabled) { onUpdateSettings(s.copy(vibrateEnabled = it)) }
                    ToggleRow("Show RPE Column", s.showRpeRir) { onUpdateSettings(s.copy(showRpeRir = it)) }
                    ToggleRow(
                        label = "Progressive Overload Suggestions",
                        checked = s.overloadHintsEnabled,
                        tag = "settings_overload_toggle"
                    ) { onUpdateSettings(s.copy(overloadHintsEnabled = it)) }
                }
            }

            // Data Management & Portability
            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Data Management (100% Local)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    if (importError != null) {
                        Text(importError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall, modifier = Modifier.testTag("settings_import_error"))
                    }
                    OutlinedButton(
                        onClick = { exportJsonLauncher.launch("gymledger_backup_$dateTag.json") },
                        modifier = Modifier.fillMaxWidth().testTag("settings_export_json_btn")
                    ) { Text("Export Full Backup (JSON)") }
                    OutlinedButton(
                        onClick = { exportCsvLauncher.launch("gymledger_logs_$dateTag.csv") },
                        modifier = Modifier.fillMaxWidth().testTag("settings_export_csv_btn")
                    ) { Text("Export Workout Logs (CSV)") }
                    OutlinedButton(
                        onClick = { exportBodyCsvLauncher.launch("gymledger_body_$dateTag.csv") },
                        modifier = Modifier.fillMaxWidth().testTag("settings_export_body_csv_btn")
                    ) { Text("Export Body Measurements (CSV)") }
                    OutlinedButton(
                        onClick = { importJsonLauncher.launch(arrayOf("application/json", "*/*")) },
                        modifier = Modifier.fillMaxWidth().testTag("settings_import_json_btn")
                    ) { Text("Import Backup (JSON)") }
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val data = onExportJson()
                                val file = File(context.filesDir, "gymledger_backup_latest.json")
                                file.writeText(data)
                                onShowMessage("Saved local backup to app storage")
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Quick Save Local Snapshot") }
                    TextButton(
                        onClick = { showResetDialog = true },
                        modifier = Modifier.fillMaxWidth().testTag("settings_reset_btn")
                    ) { Text("Reset App Data", color = LocalGymColors.current.dangerRed) }
                }
            }

            // Privacy & Disclosures
            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Privacy & Local Storage Notice", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "GymLedger stores all workouts, routines, and notes strictly on your device. Zero workout data leaves your phone. Uninstalling the app permanently deletes local history unless you exported a JSON backup beforehand.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "Exported backup files are plain text — store them securely. GymLedger v${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.height(80.dp))
        }
    }
}

@Composable
private fun ToggleRow(
    label: String,
    checked: Boolean,
    tag: String = "",
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = if (tag.isNotEmpty()) Modifier.testTag(tag) else Modifier
        )
    }
}
