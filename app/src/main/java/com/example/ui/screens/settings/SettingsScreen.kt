package com.example.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhonelinkSetup
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.preferences.ThemeMode
import com.example.ui.components.BadgeTone
import com.example.ui.components.HayaCard
import com.example.ui.components.HayaStatusBadge
import com.example.ui.components.HayaTopBar
import com.example.ui.viewmodel.MainUiState

@Composable
fun SettingsScreen(
    uiState: MainUiState,
    deviceOwnerActive: Boolean = false,
    uninstallProtected: Boolean = false,
    onBack: (() -> Unit)? = null,
    onOpenShizukuStatus: () -> Unit,
    onOpenDeviceOwner: () -> Unit = {},
    onOpenSelfProtection: () -> Unit = {},
    onOpenRestrictionHistory: () -> Unit = {},
    onOpenUsageAccess: () -> Unit,
    onOpenPermissions: () -> Unit,
    onOpenAppInfo: () -> Unit,
    onOpenTheme: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenSalahSettings: () -> Unit = {},
    onOpenReminders: () -> Unit = {},
    onOpenBackupRestore: () -> Unit = {},
    onResetOnboarding: () -> Unit,
    contentPadding: PaddingValues = PaddingValues()
) {
    Box(
        modifier = Modifier.fillMaxSize().padding(contentPadding),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(modifier = Modifier.fillMaxSize().widthIn(max = 680.dp)) {
            HayaTopBar(
                title = stringResource(id = R.string.settings_title),
                subtitle = "General, Shizuku, Device Management, Islamic & Privacy",
                onBack = onBack
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Islamic Settings
                item {
                    SectionLabel("Islamic Settings")
                    Spacer(modifier = Modifier.height(8.dp))
                    HayaCard(contentPadding = PaddingValues(0.dp)) {
                        SettingsRow(
                            icon = Icons.Rounded.Schedule,
                            title = "Salah Location & Calculation",
                            subtitle = "${uiState.preferences.locationLabel} · ${uiState.preferences.prayerCalcMethod.label}",
                            testTag = "settings_item_salah",
                            onClick = onOpenSalahSettings
                        )
                        RowDivider()
                        SettingsRow(
                            icon = Icons.Rounded.Notifications,
                            title = "Daily Islamic Reminders",
                            subtitle = "Manage categories, favourites & schedule",
                            testTag = "settings_item_reminders",
                            onClick = onOpenReminders
                        )
                    }
                }

                // Device Management & Shizuku
                item {
                    SectionLabel("Device Management & Permissions")
                    Spacer(modifier = Modifier.height(8.dp))
                    HayaCard(contentPadding = PaddingValues(0.dp)) {
                        SettingsRow(
                            icon = Icons.Rounded.Security,
                            title = stringResource(id = R.string.do_screen_title),
                            subtitle = if (deviceOwnerActive) "Active · Shizuku optional · 6h removal wait" else "Not configured · View provisioning guide",
                            badgeLabel = if (deviceOwnerActive) "Active" else "Guide",
                            badgeTone = if (deviceOwnerActive) BadgeTone.SUCCESS else BadgeTone.GOLD,
                            testTag = "settings_item_device_owner",
                            onClick = onOpenDeviceOwner
                        )
                        RowDivider()
                        SettingsRow(
                            icon = Icons.Rounded.Shield,
                            title = stringResource(id = R.string.settings_shizuku_title),
                            subtitle = when {
                                deviceOwnerActive -> "Optional (Device Owner active)"
                                uiState.shizukuState.isReady -> "Connected · v${uiState.shizukuState.serverVersion ?: "?"}"
                                uiState.shizukuState.isBinderAlive -> "Running · Permission needed"
                                uiState.shizukuState.isInstalled -> "Installed · Service stopped"
                                else -> "Not installed"
                            },
                            badgeLabel = when {
                                deviceOwnerActive -> "Optional"
                                uiState.shizukuState.isReady -> "Active"
                                else -> "Action"
                            },
                            badgeTone = if (deviceOwnerActive || uiState.shizukuState.isReady) BadgeTone.SUCCESS else BadgeTone.WARNING,
                            testTag = "settings_item_shizuku",
                            onClick = onOpenShizukuStatus
                        )
                        RowDivider()
                        SettingsRow(
                            icon = Icons.Rounded.Lock,
                            title = stringResource(id = R.string.sp_screen_title),
                            subtitle = when {
                                !deviceOwnerActive -> "Requires Device Owner"
                                uninstallProtected -> "Protected against ordinary uninstall"
                                else -> "Not protected"
                            },
                            badgeLabel = when {
                                !deviceOwnerActive -> "DO Req."
                                uninstallProtected -> "Protected"
                                else -> "Off"
                            },
                            badgeTone = when {
                                !deviceOwnerActive -> BadgeTone.NEUTRAL
                                uninstallProtected -> BadgeTone.SUCCESS
                                else -> BadgeTone.WARNING
                            },
                            testTag = "settings_item_self_protection",
                            onClick = onOpenSelfProtection
                        )
                        RowDivider()
                        SettingsRow(
                            icon = Icons.Rounded.Analytics,
                            title = stringResource(id = R.string.settings_usage_title),
                            subtitle = if (uiState.usageSummary.isGranted) "Granted · Measuring daily usage" else "Not granted",
                            badgeLabel = if (uiState.usageSummary.isGranted) "Granted" else "Setup",
                            badgeTone = if (uiState.usageSummary.isGranted) BadgeTone.SUCCESS else BadgeTone.GOLD,
                            testTag = "settings_item_usage",
                            onClick = onOpenUsageAccess
                        )
                        RowDivider()
                        SettingsRow(
                            icon = Icons.Rounded.Shield,
                            title = stringResource(id = R.string.settings_permissions_title),
                            subtitle = "View live status of Haya permissions",
                            testTag = "settings_item_permissions",
                            onClick = onOpenPermissions
                        )
                        RowDivider()
                        SettingsRow(
                            icon = Icons.Rounded.Info,
                            title = stringResource(id = R.string.history_screen_title),
                            subtitle = "Audit log of restrictions & recovery",
                            testTag = "settings_item_history",
                            onClick = onOpenRestrictionHistory
                        )
                    }
                }

                // General & Data
                item {
                    SectionLabel("General & Data")
                    Spacer(modifier = Modifier.height(8.dp))
                    HayaCard(contentPadding = PaddingValues(0.dp)) {
                        SettingsRow(
                            icon = Icons.Rounded.Palette,
                            title = stringResource(id = R.string.settings_theme_title),
                            subtitle = when (uiState.preferences.themeMode) {
                                ThemeMode.SYSTEM -> stringResource(id = R.string.theme_system)
                                ThemeMode.LIGHT -> stringResource(id = R.string.theme_light)
                                ThemeMode.DARK -> stringResource(id = R.string.theme_dark)
                            },
                            testTag = "settings_item_theme",
                            onClick = onOpenTheme
                        )
                        RowDivider()
                        SettingsRow(
                            icon = Icons.Rounded.Backup,
                            title = "Backup & Restore",
                            subtitle = "Export/import limits, schedules, bookmarks & logs",
                            testTag = "settings_item_backup",
                            onClick = onOpenBackupRestore
                        )
                        RowDivider()
                        SettingsRow(
                            icon = Icons.Rounded.PhonelinkSetup,
                            title = stringResource(id = R.string.settings_app_info_title),
                            subtitle = "Package, build version, and compatibility",
                            testTag = "settings_item_app_info",
                            onClick = onOpenAppInfo
                        )
                        RowDivider()
                        SettingsRow(
                            icon = Icons.Rounded.Refresh,
                            title = stringResource(id = R.string.action_reset_onboarding),
                            subtitle = "Revisit the 9-step Shizuku setup wizard",
                            testTag = "settings_item_reset_onboarding",
                            onClick = onResetOnboarding
                        )
                    }
                }

                // Privacy & Identity
                item {
                    SectionLabel(stringResource(id = R.string.settings_section_info))
                    Spacer(modifier = Modifier.height(8.dp))
                    HayaCard(contentPadding = PaddingValues(0.dp)) {
                        SettingsRow(
                            icon = Icons.Rounded.Lock,
                            title = stringResource(id = R.string.settings_privacy_title),
                            subtitle = "Local-first storage & permissions summary",
                            testTag = "settings_item_privacy",
                            onClick = onOpenPrivacy
                        )
                        RowDivider()
                        SettingsRow(
                            icon = Icons.Rounded.Info,
                            title = stringResource(id = R.string.settings_about_title),
                            subtitle = stringResource(id = R.string.creator_attribution),
                            testTag = "settings_item_about",
                            onClick = onOpenAbout
                        )
                    }
                }

                item {
                    Text(
                        text = stringResource(id = R.string.creator_attribution),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 4.dp)
    )
}

@Composable
private fun RowDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 16.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
    )
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    testTag: String,
    onClick: () -> Unit,
    badgeLabel: String? = null,
    badgeTone: BadgeTone = BadgeTone.NEUTRAL
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (badgeLabel != null) {
            HayaStatusBadge(label = badgeLabel, tone = badgeTone)
            Spacer(modifier = Modifier.width(6.dp))
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = stringResource(id = R.string.cd_open_item, title),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
