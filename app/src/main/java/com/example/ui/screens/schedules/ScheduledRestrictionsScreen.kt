package com.example.ui.screens.schedules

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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ScheduledRestrictionEntity
import com.example.integration.enforcement.ScheduleEvaluator
import com.example.ui.components.BadgeTone
import com.example.ui.components.HayaCard
import com.example.ui.components.HayaStatusBadge
import com.example.ui.components.HayaTopBar
import com.example.ui.screens.onboarding.InfoHintBanner
import com.example.ui.viewmodel.Phase2UiState

@Composable
fun ScheduledRestrictionsScreen(
    uiState: Phase2UiState,
    onSaveSchedule: (ScheduledRestrictionEntity) -> Unit,
    onToggleSchedule: (Long, Boolean) -> Unit,
    onDeleteSchedule: (Long) -> Unit,
    onBack: () -> Unit
) {
    var showCreateDialog by remember { mutableStateOf(false) }

    if (showCreateDialog) {
        CreateScheduleDialog(
            uiState = uiState,
            onDismiss = { showCreateDialog = false },
            onSave = { schedule ->
                onSaveSchedule(schedule)
                showCreateDialog = false
            }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                modifier = Modifier.testTag("schedules_add_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add schedule")
            }
        }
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
                    title = stringResource(id = R.string.schedules_screen_title),
                    subtitle = stringResource(id = R.string.schedules_screen_subtitle),
                    onBack = onBack
                )

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        InfoHintBanner(
                            "Schedules survive device restarts and time-zone changes. Overnight windows (e.g., 10:00 PM – 6:00 AM) are supported."
                        )
                    }

                    if (uiState.schedules.isEmpty()) {
                        item {
                            HayaCard {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        Icons.Rounded.Schedule,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text("No schedules configured yet", style = MaterialTheme.typography.titleMedium)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        "Tap + to add Study Hours, Night Rest, or custom app blocking windows.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        items(uiState.schedules, key = { it.id }) { schedule ->
                            val packages = ScheduleEvaluator.parsePackagesCsv(schedule.targetPackagesCsv)
                            HayaCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(schedule.title, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            text = "${ScheduleEvaluator.formatMinuteOfDay(schedule.startMinuteOfDay)} – " +
                                                ScheduleEvaluator.formatMinuteOfDay(schedule.endMinuteOfDay),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "${ScheduleEvaluator.formatDaysSummary(schedule.daysOfWeekCsv)} · ${packages.size} app(s)",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = schedule.isEnabled,
                                        onCheckedChange = { onToggleSchedule(schedule.id, it) }
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    HayaStatusBadge(
                                        label = when {
                                            schedule.isCurrentlyActive -> "Active Now"
                                            !schedule.isEnabled -> "Disabled"
                                            else -> "Scheduled"
                                        },
                                        tone = when {
                                            schedule.isCurrentlyActive -> BadgeTone.ERROR
                                            !schedule.isEnabled -> BadgeTone.NEUTRAL
                                            else -> BadgeTone.GOLD
                                        }
                                    )
                                    IconButton(onClick = { onDeleteSchedule(schedule.id) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete schedule")
                                    }
                                }
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(72.dp)) }
                }
            }
        }
    }
}

@Composable
private fun CreateScheduleDialog(
    uiState: Phase2UiState,
    onDismiss: () -> Unit,
    onSave: (ScheduledRestrictionEntity) -> Unit
) {
    var title by remember { mutableStateOf("Study Hours") }
    var startHour by remember { mutableStateOf(8) }
    var endHour by remember { mutableStateOf(12) }
    var selectedDays by remember { mutableStateOf(setOf(1, 2, 3, 4, 5)) }
    var selectedApps by remember { mutableStateOf<Set<String>>(emptySet()) }

    val dayLabels = listOf(1 to "M", 2 to "T", 3 to "W", 4 to "T", 5 to "F", 6 to "S", 7 to "S")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Schedule") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Schedule Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Window Presets", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(
                        listOf(
                            Triple("Morning 8–12", 8, 12),
                            Triple("Night 22–06", 22, 6),
                            Triple("Afternoon 14–18", 14, 18)
                        )
                    ) { (label, s, e) ->
                        FilterChip(
                            selected = startHour == s && endHour == e,
                            onClick = { startHour = s; endHour = e },
                            label = { Text(label) }
                        )
                    }
                }
                Text("Days", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    dayLabels.forEach { (iso, lbl) ->
                        FilterChip(
                            selected = iso in selectedDays,
                            onClick = {
                                selectedDays = if (iso in selectedDays) selectedDays - iso else selectedDays + iso
                            },
                            label = { Text(lbl) }
                        )
                    }
                }
                Text("Apps (${selectedApps.size} selected)", style = MaterialTheme.typography.labelMedium)
                Column(modifier = Modifier.height(140.dp)) {
                    LazyColumn {
                        items(uiState.installedApps, key = { it.packageName }) { app ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = app.packageName in selectedApps,
                                    onCheckedChange = { checked ->
                                        selectedApps = if (checked) selectedApps + app.packageName
                                        else selectedApps - app.packageName
                                    }
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    app.label,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        ScheduledRestrictionEntity(
                            title = title.ifBlank { "Scheduled Block" },
                            startMinuteOfDay = startHour * 60,
                            endMinuteOfDay = endHour * 60,
                            daysOfWeekCsv = selectedDays.sorted().joinToString(","),
                            targetPackagesCsv = selectedApps.joinToString(","),
                            isEnabled = true
                        )
                    )
                },
                enabled = selectedDays.isNotEmpty() && selectedApps.isNotEmpty(),
                modifier = Modifier.testTag("schedules_save_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
