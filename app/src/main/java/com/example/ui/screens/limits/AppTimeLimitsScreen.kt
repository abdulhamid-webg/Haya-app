package com.example.ui.screens.limits

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.InstalledAppInfo
import com.example.ui.components.BadgeTone
import com.example.ui.components.HayaCard
import com.example.ui.components.HayaStatusBadge
import com.example.ui.components.HayaTopBar
import com.example.ui.screens.onboarding.InfoHintBanner
import com.example.ui.theme.HayaThemeTokens
import com.example.ui.viewmodel.Phase2UiState

@Composable
fun AppTimeLimitsScreen(
    uiState: Phase2UiState,
    onSaveLimit: (InstalledAppInfo, Int, Boolean) -> Unit,
    onDeleteLimit: (String) -> Unit,
    onOpenUsageAccess: () -> Unit,
    onBack: () -> Unit
) {
    val ext = HayaThemeTokens.extended
    var editingApp by remember { mutableStateOf<InstalledAppInfo?>(null) }
    var minutesInput by remember { mutableStateOf("20") }
    val limitsMap = uiState.timeLimitsMap

    editingApp?.let { app ->
        val existing = limitsMap[app.packageName]
        AlertDialog(
            onDismissRequest = { editingApp = null },
            title = { Text("Daily Limit: ${app.label}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Choose a preset or enter custom daily minutes. Limits reset at local midnight.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf(15, 20, 30, 45, 60, 90)) { preset ->
                            FilterChip(
                                selected = minutesInput == preset.toString(),
                                onClick = { minutesInput = preset.toString() },
                                label = { Text("${preset}m") }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = minutesInput,
                        onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) minutesInput = it },
                        label = { Text("Minutes per day") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth().testTag("limits_minutes_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val minutes = minutesInput.toIntOrNull() ?: 20
                        onSaveLimit(app, minutes.coerceIn(1, 1440), existing?.isEnabled ?: true)
                        editingApp = null
                    },
                    modifier = Modifier.testTag("limits_save_dialog_button")
                ) {
                    Text("Save Limit")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingApp = null }) { Text("Cancel") }
            }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp)
            ) {
                HayaTopBar(
                    title = stringResource(id = R.string.limits_screen_title),
                    subtitle = stringResource(id = R.string.limits_screen_subtitle),
                    onBack = onBack
                )

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (!uiState.usageSummary.isGranted) {
                        item {
                            InfoHintBanner("Grant Usage Access so Haya can measure real daily foreground minutes via UsageStatsManager.")
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = onOpenUsageAccess,
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Text("Configure Usage Access")
                            }
                        }
                    }

                    if (uiState.timeLimits.isNotEmpty()) {
                        item {
                            Text(
                                text = "CONFIGURED LIMITS",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        items(uiState.timeLimits, key = { "limit_${it.packageName}" }) { limit ->
                            val limitMs = (limit.dailyLimitMinutes.coerceAtLeast(1)) * 60_000L
                            val progress = (limit.todayUsageMillis.toFloat() / limitMs.toFloat()).coerceIn(0f, 1f)
                            val remainingMin = ((limitMs - limit.todayUsageMillis).coerceAtLeast(0L) / 60_000L)
                            val usedMin = limit.todayUsageMillis / 60_000L
                            val appInfo = uiState.installedApps.firstOrNull { it.packageName == limit.packageName }

                            HayaCard(
                                borderColor = if (limit.isLimitSuspended) MaterialTheme.colorScheme.error else ext.goldAccent.copy(alpha = 0.65f)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = limit.appLabel,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${usedMin}m used / ${limit.dailyLimitMinutes}m limit · ${remainingMin}m left",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = limit.isEnabled,
                                        onCheckedChange = { enabled ->
                                            if (appInfo != null) onSaveLimit(appInfo, limit.dailyLimitMinutes, enabled)
                                        }
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                LinearProgressIndicator(
                                    progress = { progress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(50)),
                                    color = if (limit.isLimitSuspended) MaterialTheme.colorScheme.error else ext.goldAccent,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    HayaStatusBadge(
                                        label = when {
                                            limit.isLimitSuspended -> "Limit Reached"
                                            !limit.isEnabled -> "Paused"
                                            else -> "Tracking"
                                        },
                                        tone = when {
                                            limit.isLimitSuspended -> BadgeTone.ERROR
                                            !limit.isEnabled -> BadgeTone.NEUTRAL
                                            else -> BadgeTone.SUCCESS
                                        }
                                    )
                                    Row {
                                        if (appInfo != null) {
                                            IconButton(
                                                onClick = {
                                                    minutesInput = limit.dailyLimitMinutes.toString()
                                                    editingApp = appInfo
                                                }
                                            ) {
                                                Icon(Icons.Rounded.Edit, contentDescription = "Edit limit")
                                            }
                                        }
                                        IconButton(onClick = { onDeleteLimit(limit.packageName) }) {
                                            Icon(Icons.Rounded.Delete, contentDescription = "Delete limit")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "ADD OR UPDATE APP LIMIT",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    items(uiState.installedApps, key = { "app_${it.packageName}" }) { app ->
                        val existing = limitsMap[app.packageName]
                        HayaCard(
                            onClick = {
                                minutesInput = (existing?.dailyLimitMinutes ?: 20).toString()
                                editingApp = app
                            },
                            contentPadding = PaddingValues(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = app.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = app.packageName,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                HayaStatusBadge(
                                    label = existing?.let { "${it.dailyLimitMinutes}m/day" } ?: "Set Limit",
                                    tone = if (existing != null) BadgeTone.GOLD else BadgeTone.NEUTRAL
                                )
                            }
                        }
                    }

                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }
        }
    }
}
