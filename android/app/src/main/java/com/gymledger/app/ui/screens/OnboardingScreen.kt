package com.gymledger.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.gymledger.app.domain.engine.StarterSplitBundle
import com.gymledger.app.domain.engine.StarterTemplates
import com.gymledger.app.domain.model.ExperienceLevel
import com.gymledger.app.domain.model.TrainingGoal
import com.gymledger.app.domain.model.WeightUnit

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnboardingScreen(
    onComplete: (
        displayName: String?,
        level: ExperienceLevel,
        goal: TrainingGoal,
        unit: WeightUnit,
        weeklyTarget: Int,
        starterSplit: StarterSplitBundle?
    ) -> Unit,
    onSkip: () -> Unit
) {
    var step by rememberSaveable { mutableIntStateOf(1) }
    var displayName by rememberSaveable { mutableStateOf("") }
    var level by rememberSaveable { mutableStateOf(ExperienceLevel.BEGINNER) }
    var goal by rememberSaveable { mutableStateOf(TrainingGoal.GENERAL) }
    var unit by rememberSaveable { mutableStateOf(WeightUnit.KG) }
    var weeklyTarget by rememberSaveable { mutableIntStateOf(3) }
    var selectedSplitId by rememberSaveable { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Step $step / 4", style = MaterialTheme.typography.labelLarge) },
                navigationIcon = {
                    if (step > 1) {
                        TextButton(onClick = { step-- }, modifier = Modifier.testTag("onb_back_btn")) {
                            Text("Back")
                        }
                    }
                },
                actions = {
                    TextButton(onClick = onSkip, modifier = Modifier.testTag("onb_skip_btn")) {
                        Text("Skip")
                    }
                }
            )
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Button(
                    onClick = {
                        if (step < 4) {
                            step++
                        } else {
                            val split = StarterTemplates.allSplits.firstOrNull { it.id == selectedSplitId }
                            onComplete(displayName.ifBlank { null }, level, goal, unit, weeklyTarget, split)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag(if (step < 4) "onb_continue_btn" else "onb_finish_btn")
                ) {
                    Text(if (step < 4) "Continue" else "Finish Setup", style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Segmented 4-pill step progress bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                (1..4).forEach { s ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(5.dp)
                            .background(
                                color = if (s <= step) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(4.dp)
                            )
                    )
                }
            }

            when (step) {
                1 -> {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(16.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.FitnessCenter,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Text("Your offline strength ledger", style = MaterialTheme.typography.displaySmall)
                    Text(
                        "Zero accounts. Zero cloud sync spinners. All workouts stay securely on your device.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { if (it.length <= 50) displayName = it },
                        label = { Text("Display Name (optional)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onb_name_input")
                    )
                    Text("Experience Level", style = MaterialTheme.typography.titleMedium)
                    listOf(
                        Triple(ExperienceLevel.BEGINNER, "Beginner", "Building a consistent gym habit"),
                        Triple(ExperienceLevel.INTERMEDIATE, "Intermediate", "Tracking progressive overload & PRs"),
                        Triple(ExperienceLevel.ADVANCED, "Advanced", "Structured volume & strength blocks")
                    ).forEach { (lv, title, sub) ->
                        SelectableOptionCard(
                            title = title,
                            subtitle = sub,
                            selected = level == lv,
                            onClick = { level = lv },
                            modifier = Modifier.testTag("onb_level_${lv.name}")
                        )
                    }
                }

                2 -> {
                    Text("Goal & Preferred Unit", style = MaterialTheme.typography.displaySmall)
                    Text("Primary Training Goal", style = MaterialTheme.typography.titleMedium)
                    listOf(
                        TrainingGoal.STRENGTH to "Strength",
                        TrainingGoal.HYPERTROPHY to "Hypertrophy",
                        TrainingGoal.GENERAL to "General Fitness",
                        TrainingGoal.ENDURANCE to "Endurance"
                    ).forEach { (g, label) ->
                        SelectableOptionCard(
                            title = label,
                            subtitle = null,
                            selected = goal == g,
                            onClick = { goal = g },
                            modifier = Modifier.testTag("onb_goal_${g.name}")
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Preferred Weight Unit", style = MaterialTheme.typography.titleMedium)
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = unit == WeightUnit.KG,
                            onClick = { unit = WeightUnit.KG },
                            shape = SegmentedButtonDefaults.itemShape(0, 2),
                            modifier = Modifier.testTag("onb_unit_KG")
                        ) { Text("Kilograms (kg)") }
                        SegmentedButton(
                            selected = unit == WeightUnit.LB,
                            onClick = { unit = WeightUnit.LB },
                            shape = SegmentedButtonDefaults.itemShape(1, 2),
                            modifier = Modifier.testTag("onb_unit_LB")
                        ) { Text("Pounds (lb)") }
                    }
                }

                3 -> {
                    Text("Weekly Training Target", style = MaterialTheme.typography.displaySmall)
                    Text(
                        "How many days per week do you plan to train? This drives your weekly consistency tracker.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        (1..7).forEach { day ->
                            FilterChip(
                                selected = weeklyTarget == day,
                                onClick = { weeklyTarget = day },
                                label = { Text("$day", fontWeight = FontWeight.Bold) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("onb_target_$day")
                            )
                        }
                    }
                    Text(
                        "$weeklyTarget day${if (weeklyTarget == 1) "" else "s"} per week selected",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                4 -> {
                    Text("Pick a Starter Split", style = MaterialTheme.typography.displaySmall)
                    Text(
                        "Optional: clone a ready-made offline split or start with a blank planner.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    StarterTemplates.allSplits.forEach { bundle ->
                        SelectableOptionCard(
                            title = bundle.title,
                            subtitle = bundle.subtitle,
                            selected = selectedSplitId == bundle.id,
                            onClick = { selectedSplitId = bundle.id },
                            modifier = Modifier.testTag("onb_split_${bundle.id}")
                        )
                    }
                    OutlinedButton(
                        onClick = { selectedSplitId = null },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("onb_split_BLANK")
                    ) {
                        Text(if (selectedSplitId == null) "✓ Start Blank" else "Start Blank")
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SelectableOptionCard(
    title: String,
    subtitle: String?,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
            )
            if (subtitle != null) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
