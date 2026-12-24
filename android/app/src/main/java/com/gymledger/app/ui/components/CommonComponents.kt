package com.gymledger.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.gymledger.app.data.billing.BillingPlanOption
import com.gymledger.app.domain.model.Exercise
import com.gymledger.app.ui.theme.LocalGymColors

@Composable
fun OfflineReadyBadge(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.CloudOff,
                contentDescription = "Offline ready",
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "Offline",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
    }
}

@Composable
fun PrBadge(label: String, modifier: Modifier = Modifier) {
    val gold = LocalGymColors.current.prGold
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = gold.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, gold.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.EmojiEvents,
                contentDescription = null,
                tint = gold,
                modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = gold,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun ExerciseDetailDialog(
    exercise: Exercise,
    muscleName: String,
    equipmentName: String,
    onDismiss: () -> Unit,
    isCustom: Boolean = false,
    onToggleArchive: (() -> Unit)? = null
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(exercise.name) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "$muscleName • $equipmentName • ${exercise.exerciseType.displayName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                if (exercise.suggestedRepMin != null && exercise.suggestedRepMax != null) {
                    Text(
                        "Suggested Reps: ${exercise.suggestedRepMin}–${exercise.suggestedRepMax}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                if (!exercise.startingPosition.isNullOrBlank()) {
                    Text("Starting Position", style = MaterialTheme.typography.labelLarge)
                    Text(exercise.startingPosition, style = MaterialTheme.typography.bodyMedium)
                }
                if (exercise.executionSteps.isNotEmpty()) {
                    Text("Execution Steps", style = MaterialTheme.typography.labelLarge)
                    exercise.executionSteps.forEachIndexed { idx, step ->
                        Text("${idx + 1}. $step", style = MaterialTheme.typography.bodyMedium)
                    }
                }
                if (exercise.commonMistakes.isNotEmpty()) {
                    Text("Common Mistakes", style = MaterialTheme.typography.labelLarge, color = LocalGymColors.current.warmupAmber)
                    exercise.commonMistakes.forEach { m ->
                        Text("• $m", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
        dismissButton = {
            if (isCustom && onToggleArchive != null) {
                TextButton(
                    onClick = onToggleArchive,
                    modifier = Modifier.testTag("exercise_detail_archive_btn")
                ) {
                    Text(if (exercise.isArchived) "Restore" else "Archive")
                }
            }
        }
    )
}

@Composable
fun PaywallDialog(
    message: String?,
    plans: List<BillingPlanOption>,
    isOnline: Boolean,
    onPurchase: (String) -> Unit,
    onRestore: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Star, contentDescription = null, tint = LocalGymColors.current.prGold)
                Spacer(modifier = Modifier.width(8.dp))
                Text("GymLedger Pro")
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    message ?: "Unlock unlimited custom routines, advanced e1RM/volume analytics, and full plate inventory customization — zero ads, forever local-first.",
                    style = MaterialTheme.typography.bodyMedium
                )
                if (!isOnline) {
                    Surface(
                        color = LocalGymColors.current.warmupAmber.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "Offline: Connect to the internet to complete purchase.",
                            modifier = Modifier.padding(10.dp).testTag("paywall_offline_notice"),
                            style = MaterialTheme.typography.labelSmall,
                            color = LocalGymColors.current.warmupAmber
                        )
                    }
                }
                plans.forEach { plan ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPurchase(plan.sku) }
                            .testTag("paywall_plan_${plan.sku}"),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        border = if (plan.badge != null) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(plan.title, style = MaterialTheme.typography.titleMedium)
                                if (plan.badge != null) {
                                    Text(plan.badge, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                            Text(plan.priceDisplay, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Text(
                    "Pricing shown is an illustrative India-first hypothesis. Core logging and JSON backup export stay permanently free.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            OutlinedButton(onClick = onRestore, modifier = Modifier.testTag("paywall_restore_btn")) {
                Text("Restore")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("paywall_close_btn")) {
                Text("Not Now")
            }
        }
    )
}

fun formatDurationMmSs(seconds: Int): String {
    val safe = seconds.coerceAtLeast(0)
    val h = safe / 3600
    val m = (safe % 3600) / 60
    val s = safe % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
}

fun formatDurationHuman(seconds: Int): String {
    val safe = seconds.coerceAtLeast(0)
    val m = safe / 60
    val s = safe % 60
    return when {
        m >= 60 -> "${m / 60}h ${m % 60}m"
        m > 0 -> "${m}m ${s}s"
        else -> "${s}s"
    }
}
