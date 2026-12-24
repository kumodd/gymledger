package com.gymledger.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.gymledger.app.domain.calc.GymCalculators
import com.gymledger.app.domain.model.DomainError
import com.gymledger.app.domain.model.DomainResult
import com.gymledger.app.domain.model.WeightUnit
import com.gymledger.app.ui.theme.LocalGymColors
import com.gymledger.app.ui.viewmodel.MainUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalculatorsScreen(
    uiState: MainUiState,
    onBack: () -> Unit
) {
    val defaultUnit = uiState.settings.weightUnit
    var calcUnit by remember(defaultUnit) { mutableStateOf(defaultUnit) }
    val unitLabel = if (calcUnit == WeightUnit.KG) "kg" else "lb"

    // Plate Calculator state
    var targetWeightText by remember { mutableStateOf("100") }
    var barWeightText by remember(defaultUnit) {
        mutableStateOf(if (defaultUnit == WeightUnit.KG) "20" else "45")
    }
    val plates = if (calcUnit == WeightUnit.KG) uiState.settings.plateInventoryKg else uiState.settings.plateInventoryLb

    // e1RM Calculator state
    var e1rmWeightText by remember { mutableStateOf("100") }
    var e1rmRepsText by remember { mutableStateOf("5") }

    // Weight Converter state
    var convInputText by remember { mutableStateOf("135") }
    var convFromUnit by remember { mutableStateOf(WeightUnit.LB) }

    // Volume Calculator state
    var volSetsText by remember { mutableStateOf("3") }
    var volRepsText by remember { mutableStateOf("10") }
    var volWeightText by remember { mutableStateOf("60") }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                },
                title = { Text("Gym Calculators", fontWeight = FontWeight.Bold) }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = calcUnit == WeightUnit.KG,
                    onClick = { calcUnit = WeightUnit.KG; barWeightText = "20" },
                    shape = SegmentedButtonDefaults.itemShape(0, 2)
                ) { Text("Metric (kg)") }
                SegmentedButton(
                    selected = calcUnit == WeightUnit.LB,
                    onClick = { calcUnit = WeightUnit.LB; barWeightText = "45" },
                    shape = SegmentedButtonDefaults.itemShape(1, 2)
                ) { Text("Imperial (lb)") }
            }

            // 1. Barbell Plate Calculator
            Card(
                modifier = Modifier.fillMaxWidth().testTag("calc_plate_card"),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Barbell Plate Calculator", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = targetWeightText,
                            onValueChange = { targetWeightText = it.filter { c -> c.isDigit() || c == '.' } },
                            label = { Text("Target ($unitLabel)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f).testTag("plate_target_input")
                        )
                        OutlinedTextField(
                            value = barWeightText,
                            onValueChange = { barWeightText = it.filter { c -> c.isDigit() || c == '.' } },
                            label = { Text("Bar ($unitLabel)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f).testTag("plate_bar_input")
                        )
                    }
                    val tW = targetWeightText.toDoubleOrNull() ?: 0.0
                    val bW = barWeightText.toDoubleOrNull() ?: 0.0
                    when (val res = GymCalculators.calculateBarbellPlates(tW, bW, plates)) {
                        is DomainResult.Success -> {
                            val r = res.data
                            val perSideStr = if (r.platesPerSide.isEmpty()) "Empty bar"
                            else r.platesPerSide.joinToString(", ") { GymCalculators.formatWeight(it) }
                            Text(
                                "Per side ($unitLabel): [$perSideStr]",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.testTag("plate_result_text")
                            )
                            Text(
                                "Achieved: ${GymCalculators.formatWeight(r.achievedWeight)} $unitLabel" +
                                    if (!r.isExact) " • Remainder: ${GymCalculators.formatWeight(r.remainderTotal)} $unitLabel" else " • Exact match",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (r.isExact) MaterialTheme.colorScheme.secondary else LocalGymColors.current.warmupAmber
                            )
                        }
                        is DomainResult.Failure -> {
                            val msg = (res.error as? DomainError.ValidationError)?.message ?: "Invalid input"
                            Text(msg, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall, modifier = Modifier.testTag("plate_error_text"))
                        }
                    }
                }
            }

            // 2. Estimated 1RM Calculator (Epley)
            Card(
                modifier = Modifier.fillMaxWidth().testTag("calc_e1rm_card"),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Estimated 1RM (Epley)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = e1rmWeightText,
                            onValueChange = { e1rmWeightText = it.filter { c -> c.isDigit() || c == '.' } },
                            label = { Text("Weight ($unitLabel)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f).testTag("e1rm_weight_input")
                        )
                        OutlinedTextField(
                            value = e1rmRepsText,
                            onValueChange = { e1rmRepsText = it.filter { c -> c.isDigit() } },
                            label = { Text("Reps (1–30)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f).testTag("e1rm_reps_input")
                        )
                    }
                    val ew = e1rmWeightText.toDoubleOrNull() ?: 0.0
                    val er = e1rmRepsText.toIntOrNull() ?: 0
                    when (val res = GymCalculators.calculateEpley1RM(ew, er)) {
                        is DomainResult.Success -> {
                            val r = res.data
                            Text(
                                "e1RM: ${"%.2f".format(java.util.Locale.US, r.e1rm)} $unitLabel",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.testTag("e1rm_result_text")
                            )
                            if (r.isHighRepWarning) {
                                Surface(
                                    color = LocalGymColors.current.warmupAmber.copy(alpha = 0.15f),
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        "Low reliability warning: linear e1RM formulas lose accuracy above 10 reps (ineligible for PR above 12 reps).",
                                        modifier = Modifier.padding(8.dp).testTag("e1rm_high_rep_warning"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = LocalGymColors.current.warmupAmber
                                    )
                                }
                            }
                        }
                        is DomainResult.Failure -> {
                            Text(
                                (res.error as? DomainError.ValidationError)?.message ?: "Invalid input",
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            }

            // 3. Weight Converter
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Weight Converter (kg ↔ lb)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = convInputText,
                            onValueChange = { convInputText = it.filter { c -> c.isDigit() || c == '.' } },
                            label = { Text("Value") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f).testTag("conv_input")
                        )
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.weight(1f)) {
                            SegmentedButton(
                                selected = convFromUnit == WeightUnit.KG,
                                onClick = { convFromUnit = WeightUnit.KG },
                                shape = SegmentedButtonDefaults.itemShape(0, 2)
                            ) { Text("kg") }
                            SegmentedButton(
                                selected = convFromUnit == WeightUnit.LB,
                                onClick = { convFromUnit = WeightUnit.LB },
                                shape = SegmentedButtonDefaults.itemShape(1, 2)
                            ) { Text("lb") }
                        }
                    }
                    val toUnit = if (convFromUnit == WeightUnit.KG) WeightUnit.LB else WeightUnit.KG
                    val res = GymCalculators.convertWeight(convInputText.toDoubleOrNull() ?: -1.0, convFromUnit, toUnit)
                    if (res is DomainResult.Success) {
                        Text(
                            "${"%.2f".format(java.util.Locale.US, res.data)} ${if (toUnit == WeightUnit.KG) "kg" else "lb"}",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.testTag("conv_result_text")
                        )
                    } else {
                        Text("Enter a non-negative number", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            // 4. Volume Calculator
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Training Volume Calculator", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = volSetsText,
                            onValueChange = { volSetsText = it.filter { c -> c.isDigit() } },
                            label = { Text("Sets") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = volRepsText,
                            onValueChange = { volRepsText = it.filter { c -> c.isDigit() } },
                            label = { Text("Reps") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = volWeightText,
                            onValueChange = { volWeightText = it.filter { c -> c.isDigit() || c == '.' } },
                            label = { Text(unitLabel) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    val res = GymCalculators.calculateAdHocVolume(
                        volSetsText.toIntOrNull() ?: 0,
                        volRepsText.toIntOrNull() ?: 0,
                        volWeightText.toDoubleOrNull() ?: 0.0
                    )
                    if (res is DomainResult.Success) {
                        Text(
                            "Volume: ${GymCalculators.formatWeight(res.data)} $unitLabel",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    } else {
                        Text("All values must be > 0", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
            Spacer(modifier = Modifier.height(60.dp))
        }
    }
}
