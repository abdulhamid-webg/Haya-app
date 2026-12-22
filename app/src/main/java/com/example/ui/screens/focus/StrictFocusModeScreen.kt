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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.FocusSessionMode
import com.example.ui.components.BadgeTone
import com.example.ui.components.HayaCard
import com.example.ui.components.HayaStatusBadge
import com.example.ui.components.HayaTopBar
import com.example.ui.screens.onboarding.ErrorBanner
import com.example.ui.screens.onboarding.InfoHintBanner
import com.example.ui.theme.HayaThemeTokens
import com.example.ui.viewmodel.Phase2UiState

@Composable
fun StrictFocusModeScreen(
    uiState: Phase2UiState,
    onStartStrictSession: (String, FocusSessionMode, Int, List<Pair<String, String>>) -> Unit,
    onBack: () -> Unit
) {
    val ext = HayaThemeTokens.extended
    var sessionName by remember { mutableStateOf("Strict Commitment") }
    var durationMinutes by remember { mutableStateOf(45) }
    var selectedPackages by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showConfirmDialog by remember { mutableStateOf(false) }

    val active = uiState.activeFocusSession

    if (showConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmDialog = false },
            title = { Text("Start Strict Focus Mode?") },
            text = {
                Text(
                    "Once started:\n" +
                        "• The ordinary cancel button is disabled until the timer ends.\n" +
                        "• Selected app restrictions stay enforced through process death and reboot.\n" +
                        "• Emergency calling, Settings, launcher, and factory reset are never blocked."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmDialog = false
                        val targets = uiState.installedApps
                            .filter { it.packageName in selectedPackages }
                            .map { it.packageName to it.label }
                        onStartStrictSession(sessionName, FocusSessionMode.STRICT, durationMinutes, targets)
                    },
                    modifier = Modifier.testTag("strict_confirm_start_button")
                ) {
                    Text("Commit (${durationMinutes}m)")
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDialog = false }) { Text("Cancel") }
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
                    title = stringResource(id = R.string.strict_screen_title),
                    subtitle = stringResource(id = R.string.strict_screen_subtitle),
                    onBack = onBack
                )

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (active != null && active.strictLockActive) {
                        item {
                            val totalMs = (active.endTimeMillis - active.startTimeMillis).coerceAtLeast(1L)
                            val elapsedMs = (uiState.nowMillis - active.startTimeMillis).coerceIn(0L, totalMs)
                            val progress = (elapsedMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)

                            HayaCard(borderColor = MaterialTheme.colorScheme.error) {
                                HayaStatusBadge(
                                    label = "STRICT LOCK ACTIVE",
                                    tone = BadgeTone.ERROR,
                                    icon = Icons.Rounded.Lock
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(active.name, style = MaterialTheme.typography.headlineSmall)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = formatCountdown(uiState.activeRemainingMillis),
                                    style = MaterialTheme.typography.displayMedium
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                LinearProgressIndicator(
                                    progress = { progress },
                                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)),
                                    color = MaterialTheme.colorScheme.error,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "Casual cancellation is locked by the EnforcementEngine until the configured timer completes.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Button(
                                    onClick = {},
                                    enabled = false,
                                    modifier = Modifier.fillMaxWidth().height(48.dp)
                                ) {
                                    Text("Cancellation Locked Until Completion")
                                }
                            }
                        }
                    } else {
                        item {
                            ErrorBanner("Strict Mode enforces commitment inside the EnforcementEngine, not only by hiding buttons. Review emergency recovery below before starting.")
                            Spacer(modifier = Modifier.height(8.dp))
                            HayaCard {
                                OutlinedTextField(
                                    value = sessionName,
                                    onValueChange = { sessionName = it },
                                    label = { Text("Strict Session Name") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text("Commitment Duration", style = MaterialTheme.typography.titleSmall)
                                Spacer(modifier = Modifier.height(6.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(listOf(25, 45, 60, 90, 120)) { preset ->
                                        FilterChip(
                                            selected = durationMinutes == preset,
                                            onClick = { durationMinutes = preset },
                                            label = { Text(if (preset == 120) "2h" else "${preset}m") }
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(14.dp))
                                Button(
                                    onClick = { showConfirmDialog = true },
                                    enabled = selectedPackages.isNotEmpty() && active == null && !uiState.isWorking,
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .testTag("strict_start_button"),
                                    shape = MaterialTheme.shapes.medium
                                ) {
                                    Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Start Strict Focus (${durationMinutes}m · ${selectedPackages.size})")
                                }
                            }
                        }

                        item {
                            Text(
                                text = "SELECT APPS FOR STRICT LOCK (${selectedPackages.size})",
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
                                borderColor = if (isSelected) MaterialTheme.colorScheme.error.copy(alpha = 0.7f) else ext.cardBorder,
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
                                            contentDescription = "Select ${app.label}"
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        InfoHintBanner(stringResource(id = R.string.strict_recovery_note))
                    }
                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }
        }
    }
}
