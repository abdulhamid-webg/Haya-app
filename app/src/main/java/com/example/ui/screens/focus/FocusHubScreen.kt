package com.example.ui.screens.focus

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.components.BadgeTone
import com.example.ui.components.HayaCard
import com.example.ui.components.HayaStatusBadge
import com.example.ui.components.HayaTopBar
import com.example.ui.viewmodel.Phase2UiState

@Composable
fun FocusHubScreen(
    phase2State: Phase2UiState,
    salahScheduleCount: Int,
    onOpenFocusMode: () -> Unit,
    onOpenStrictFocus: () -> Unit,
    onOpenDigitalDetox: () -> Unit,
    onOpenSalahAutomation: () -> Unit,
    onOpenSchedules: () -> Unit,
    onOpenAppLimits: () -> Unit,
    onOpenAppManager: () -> Unit,
    onOpenAppsDiscovery: () -> Unit,
    contentPadding: PaddingValues = PaddingValues()
) {
    Box(
        modifier = Modifier.fillMaxSize().padding(contentPadding),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(modifier = Modifier.fillMaxSize().widthIn(max = 720.dp)) {
            HayaTopBar(
                title = "Focus & Control",
                subtitle = "Distraction protection, limits & Salah-based automation"
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                phase2State.activeFocusSession?.let { active ->
                    item {
                        HayaCard(
                            borderColor = MaterialTheme.colorScheme.primary,
                            onClick = onOpenFocusMode
                        ) {
                            HayaStatusBadge(
                                label = if (active.strictLockActive) "STRICT FOCUS ACTIVE" else "FOCUS ACTIVE",
                                tone = BadgeTone.SUCCESS
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(active.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "${formatCountdown(phase2State.activeRemainingMillis)} remaining",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                item {
                    HubTile(
                        icon = Icons.Rounded.SelfImprovement,
                        title = "Focus Mode",
                        subtitle = "Timed distraction control with real suspension",
                        badge = if (phase2State.activeFocusSession != null) "Active" else "Ready",
                        tag = "hub_focus_mode",
                        onClick = onOpenFocusMode
                    )
                }
                item {
                    HubTile(
                        icon = Icons.Rounded.Lock,
                        title = "Strict Focus Mode",
                        subtitle = "Committed session with casual cancellation locked",
                        badge = "Strict",
                        tag = "hub_strict_focus",
                        onClick = onOpenStrictFocus
                    )
                }
                item {
                    HubTile(
                        icon = Icons.Rounded.Bedtime,
                        title = "Digital Detox",
                        subtitle = "1h, 2h, 4h, custom & overnight offline blocks",
                        badge = "Detox",
                        tag = "hub_detox",
                        onClick = onOpenDigitalDetox
                    )
                }
                item {
                    HubTile(
                        icon = Icons.Rounded.Schedule,
                        title = "Salah-Based Automation",
                        subtitle = "Focus rules anchored around Fajr, Dhuhr, Asr & Isha",
                        badge = "$salahScheduleCount rule(s)",
                        tag = "hub_salah_automation",
                        onClick = onOpenSalahAutomation
                    )
                }
                item {
                    HubTile(
                        icon = Icons.Rounded.Timer,
                        title = "Scheduled Restrictions",
                        subtitle = "Weekday & overnight time-window blocking",
                        badge = "${phase2State.schedules.count { it.isEnabled }} active",
                        tag = "hub_schedules",
                        onClick = onOpenSchedules
                    )
                }
                item {
                    HubTile(
                        icon = Icons.Rounded.HourglassBottom,
                        title = "Daily App Time Limits",
                        subtitle = "UsageStatsManager budgets with midnight reset",
                        badge = "${phase2State.timeLimits.size} limit(s)",
                        tag = "hub_limits",
                        onClick = onOpenAppLimits
                    )
                }
                item {
                    HubTile(
                        icon = Icons.Rounded.Block,
                        title = "Application Manager",
                        subtitle = "Suspend or restore selected installed apps",
                        badge = "${phase2State.activeSuspendedCount} blocked",
                        tag = "hub_app_manager",
                        onClick = onOpenAppManager
                    )
                }
                item {
                    HubTile(
                        icon = Icons.Rounded.Apps,
                        title = "Installed Apps Discovery",
                        subtitle = "Search and curate your launchable apps list",
                        badge = "${phase2State.installedApps.size} apps",
                        tag = "hub_apps_discovery",
                        onClick = onOpenAppsDiscovery
                    )
                }
                item { Spacer(modifier = Modifier.height(14.dp)) }
            }
        }
    }
}

@Composable
private fun HubTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    badge: String,
    tag: String,
    onClick: () -> Unit
) {
    HayaCard(onClick = onClick, modifier = Modifier.testTag(tag)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            HayaStatusBadge(label = badge, tone = BadgeTone.GOLD)
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
