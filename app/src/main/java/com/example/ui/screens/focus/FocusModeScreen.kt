package com.example.ui.screens.focus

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.FocusSessionMode
import com.example.ui.components.BadgeTone
import com.example.ui.components.HayaCard
import com.example.ui.components.HayaStatusBadge
import com.example.ui.components.HayaTopBar
import com.example.ui.screens.onboarding.InfoHintBanner
import com.example.ui.theme.HayaThemeTokens
import com.example.ui.viewmodel.Phase2UiState
import java.text.DateFormat
import java.util.Date

@Composable
fun FocusModeScreen(
    uiState: Phase2UiState,
    onStartSession: (String, FocusSessionMode, Int, List<Pair<String, String>>) -> Unit,
    onCancelSession: () -> Unit,
    onOpenStrictMode: () -> Unit,
    onOpenIntervention: () -> Unit,
    onBack: () -> Unit
) {
    val ext = HayaThemeTokens.extended
    var sessionName by remember { mutableStateOf("Deep Focus") }
    var durationMinutes by remember { mutableStateOf(25) }
    var customMinutes by remember { mutableStateOf("") }
    var selectedPackages by remember { mutableStateOf<Set<String>>(emptySet()) }

    val activeSession = uiState.activeFocusSession
    val presets = listOf(25, 45, 60, 90, 120)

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
                    title = stringResource(id = R.string.focus_screen_title),
                    subtitle = stringResource(id = R.string.focus_screen_subtitle),
                    onBack = onBack
                )

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (activeSession != null) {
                        item {
                            val totalMs = (activeSession.endTimeMillis - activeSession.startTimeMillis).coerceAtLeast(1L)
                            val elapsedMs = (uiState.nowMillis - activeSession.startTimeMillis).coerceIn(0L, totalMs)
                            val progress = (elapsedMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)
                            val timeFmt = remember { DateFormat.getTimeInstance(DateFormat.SHORT) }
                            val isStrict = activeSession.strictLockActive

                            HayaCard(borderColor = ext.goldAccent) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(activeSession.name, style = MaterialTheme.typography.titleLarge)
                                    HayaStatusBadge(
                                        label = if (isStrict) "STRICT ACTIVE" else "ACTIVE",
                                        tone = if (isStrict) BadgeTone.ERROR else BadgeTone.SUCCESS
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = formatCountdown(uiState.activeRemainingMillis),
                                    style = MaterialTheme.typography.displayMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                LinearProgressIndicator(
                                    progress = { progress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(50)),
                                    color = ext.goldAccent,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "Start: ${timeFmt.format(Date(activeSession.startTimeMillis))} · " +
                                        "End: ${timeFmt.format(Date(activeSession.endTimeMillis))} · " +
                                        "${uiState.activeSessionPackages.size} blocked app(s)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = onOpenIntervention,
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) {
                                        Text("Reminder View")
                                    }
                                    Button(
                                        onClick = onCancelSession,
                                        enabled = !isStrict,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("focus_cancel_button"),
                                        shape = MaterialTheme.shapes.medium
                                    ) {
                                        Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(if (isStrict) "Strict Locked" else "End Session")
                                    }
                                }
                            }
                        }
                    } else {
                        item {
                            if (!uiState.deviceOwnerState.isDeviceOwnerActive) {
                                InfoHintBanner(
                                    "Focus session timers persist across reboot. Full app suspension requires Device Owner privileges."
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                            }
                            HayaCard {
                                OutlinedTextField(
                                    value = sessionName,
                                    onValueChange = { sessionName = it },
                                    label = { Text("Session Name") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("focus_name_input")
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text("Duration", style = MaterialTheme.typography.titleSmall)
                                Spacer(modifier = Modifier.height(6.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(presets) { preset ->
                                        FilterChip(
                                            selected = customMinutes.isBlank() && durationMinutes == preset,
                                            onClick = {
                                                durationMinutes = preset
                                                customMinutes = ""
                                            },
                                            label = {
                                                Text(if (preset == 120) "2h" else "${preset}m")
                                            }
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = customMinutes,
                                    onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) customMinutes = it },
                                    label = { Text("Custom minutes (optional)") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                val effectiveDuration = customMinutes.toIntOrNull()?.coerceIn(1, 1440) ?: durationMinutes
                                Button(
                                    onClick = {
                                        val apps = uiState.installedApps
                                            .filter { it.packageName in selectedPackages }
                                            .map { it.packageName to it.label }
                                        onStartSession(sessionName, FocusSessionMode.NORMAL, effectiveDuration, apps)
                                    },
                                    enabled = selectedPackages.isNotEmpty() && !uiState.isWorking,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .testTag("focus_start_button"),
                                    shape = MaterialTheme.shapes.medium
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Start Focus (${effectiveDuration}m · ${selectedPackages.size} apps)")
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = onOpenStrictMode,
                                    modifier = Modifier.fillMaxWidth().height(48.dp)
                                ) {
                                    Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Open Strict Focus Mode")
                                }
                            }
                        }

                        item {
                            Text(
                                text = "SELECT APPS TO PAUSE (${selectedPackages.size})",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        items(uiState.installedApps, key = { it.packageName }) { app ->
                            val isSelected = app.packageName in selectedPackages
                            HayaCard(
                                onClick = {
                                    selectedPackages = if (isSelected) selectedPackages - app.packageName
                                    else selectedPackages + app.packageName
                                },
                                borderColor = if (isSelected) ext.goldAccent else ext.cardBorder,
                                contentPadding = PaddingValues(14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(app.label, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(app.packageName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    IconButton(onClick = {
                                        selectedPackages = if (isSelected) selectedPackages - app.packageName
                                        else selectedPackages + app.packageName
                                    }) {
                                        Icon(
                                            imageVector = if (isSelected) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                                            contentDescription = "Select ${app.label}",
                                            tint = if (isSelected) ext.goldAccent else MaterialTheme.colorScheme.onSurfaceVariant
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

fun formatCountdown(remainingMillis: Long): String {
    val totalSeconds = (remainingMillis / 1000L).coerceAtLeast(0L)
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        String.format("%02d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format("%02d:%02d", minutes, seconds)
    }
}
