package com.example.ui.screens.detox

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.DetoxSessionEntity
import com.example.domain.model.FocusSessionMode
import com.example.ui.components.BadgeTone
import com.example.ui.components.HayaCard
import com.example.ui.components.HayaStatusBadge
import com.example.ui.components.HayaTopBar
import com.example.ui.screens.focus.formatCountdown
import com.example.ui.viewmodel.Phase2UiState
import java.text.DateFormat
import java.util.Date

@Composable
fun DigitalDetoxScreen(
    phase2State: Phase2UiState,
    detoxSessions: List<DetoxSessionEntity>,
    onStartDetox: (title: String, presetType: String, durationMinutes: Int, apps: List<Pair<String, String>>) -> Unit,
    onBack: () -> Unit
) {
    val presets = listOf(
        Triple("1 Hour", "ONE_HOUR", 60),
        Triple("2 Hours", "TWO_HOUR", 120),
        Triple("4 Hours", "FOUR_HOUR", 240),
        Triple("Overnight (8h)", "OVERNIGHT", 480),
        Triple("Custom", "CUSTOM", 90)
    )
    var selectedPreset by remember { mutableStateOf(presets.first()) }
    var customMinutes by remember { mutableStateOf("90") }
    var selectedPackages by remember { mutableStateOf(setOf<String>()) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Box(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(modifier = Modifier.fillMaxSize().widthIn(max = 720.dp)) {
                HayaTopBar(
                    title = "Digital Detox",
                    subtitle = "Step away with calm intention",
                    onBack = onBack
                )

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    phase2State.activeFocusSession?.let { active ->
                        item {
                            HayaCard(borderColor = MaterialTheme.colorScheme.primary) {
                                HayaStatusBadge(label = "SESSION ACTIVE", tone = BadgeTone.SUCCESS, icon = Icons.Rounded.Bedtime)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(active.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "Remaining: ${formatCountdown(phase2State.activeRemainingMillis)}",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    item {
                        HayaCard {
                            Text("Choose Detox Window", style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(8.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(presets) { p ->
                                    FilterChip(
                                        selected = selectedPreset.second == p.second,
                                        onClick = { selectedPreset = p },
                                        label = { Text(p.first) }
                                    )
                                }
                            }
                            if (selectedPreset.second == "CUSTOM") {
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = customMinutes,
                                    onValueChange = { customMinutes = it.filter(Char::isDigit) },
                                    label = { Text("Custom duration (minutes)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Button(
                                onClick = {
                                    val mins = if (selectedPreset.second == "CUSTOM") {
                                        (customMinutes.toIntOrNull() ?: 90).coerceIn(5, 1440)
                                    } else {
                                        selectedPreset.third
                                    }
                                    val pairs = phase2State.installedApps
                                        .filter { it.packageName in selectedPackages }
                                        .map { it.packageName to it.label }
                                    onStartDetox(
                                        "Digital Detox (${selectedPreset.first})",
                                        selectedPreset.second,
                                        mins,
                                        pairs
                                    )
                                },
                                enabled = selectedPackages.isNotEmpty() && phase2State.activeFocusSession == null,
                                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("detox_start_btn")
                            ) {
                                Icon(Icons.Rounded.Bedtime, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Begin Digital Detox (${selectedPackages.size} apps)")
                            }
                            Text(
                                text = "Uses Haya's Focus Mode engine. ${if (phase2State.deviceOwnerState.isDeviceOwnerActive) "Device Owner active: apps will be suspended." else "Note: Device Owner is needed for OS-level app suspension."}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                        }
                    }

                    item { Text("Select Distracting Apps (${selectedPackages.size})", style = MaterialTheme.typography.titleSmall) }
                    items(phase2State.installedApps.filter { !it.isSystemApp }.take(50), key = { it.packageName }) { app ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedPackages = if (app.packageName in selectedPackages) {
                                        selectedPackages - app.packageName
                                    } else {
                                        selectedPackages + app.packageName
                                    }
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = app.packageName in selectedPackages,
                                onCheckedChange = { checked ->
                                    selectedPackages = if (checked) selectedPackages + app.packageName else selectedPackages - app.packageName
                                }
                            )
                            Column {
                                Text(app.label, style = MaterialTheme.typography.bodyMedium)
                                Text(app.packageName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }

                    item {
                        HayaCard {
                            Text("Completion Summaries", style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(6.dp))
                            if (detoxSessions.isEmpty()) {
                                Text("No Digital Detox sessions recorded yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            } else {
                                detoxSessions.take(8).forEach { s ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column {
                                            Text(s.title, style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(s.startTimeMillis)),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        HayaStatusBadge(
                                            label = "${s.durationMinutes}m · ${s.status}",
                                            tone = if (s.status == "COMPLETED") BadgeTone.SUCCESS else BadgeTone.GOLD
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }
        }
    }
}
