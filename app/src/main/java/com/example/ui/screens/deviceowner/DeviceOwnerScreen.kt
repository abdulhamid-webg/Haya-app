package com.example.ui.screens.deviceowner

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RemoveModerator
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.DeviceOwnerState
import com.example.domain.model.DeviceOwnerStatus
import com.example.domain.model.RemovalCooldownState
import com.example.ui.components.BadgeTone
import com.example.ui.components.HayaCard
import com.example.ui.components.HayaStatusBadge
import com.example.ui.components.HayaTopBar
import com.example.ui.components.VerificationRow
import com.example.ui.screens.onboarding.ErrorBanner
import com.example.ui.screens.onboarding.InfoHintBanner
import com.example.ui.theme.HayaThemeTokens

@Composable
fun DeviceOwnerScreen(
    state: DeviceOwnerState,
    removalCooldown: RemovalCooldownState,
    adbCommand: String,
    qrGuideJson: String,
    onRefresh: () -> Unit,
    onRequestRemovalCooldown: () -> Unit,
    onCancelRemovalCooldown: () -> Unit,
    onReleaseDeviceOwner: () -> Unit,
    onOpenSelfProtection: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val ext = HayaThemeTokens.extended
    var showStartCooldownDialog by remember { mutableStateOf(false) }
    var showFinalReleaseDialog by remember { mutableStateOf(false) }
    var copiedNotice by remember { mutableStateOf<String?>(null) }

    if (showStartCooldownDialog) {
        AlertDialog(
            onDismissRequest = { showStartCooldownDialog = false },
            title = { Text("Start 6-Hour Waiting Period?") },
            text = {
                Text(
                    "To prevent impulsive removal of your digital discipline boundaries, removing Device Owner privileges requires a 6-hour cooling-off period. You can cancel anytime during the wait. After 6 hours, you may confirm removal safely."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showStartCooldownDialog = false
                        onRequestRemovalCooldown()
                    },
                    modifier = Modifier.testTag("do_start_cooldown_confirm_button")
                ) {
                    Text("Start 6-Hour Wait")
                }
            },
            dismissButton = {
                TextButton(onClick = { showStartCooldownDialog = false }) { Text("Keep Active") }
            }
        )
    }

    if (showFinalReleaseDialog) {
        AlertDialog(
            onDismissRequest = { showFinalReleaseDialog = false },
            title = { Text("Confirm Release of Device Owner?") },
            text = { Text(stringResource(id = R.string.do_release_warning)) },
            confirmButton = {
                Button(
                    onClick = {
                        showFinalReleaseDialog = false
                        onReleaseDeviceOwner()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("do_confirm_release_button")
                ) {
                    Text("Release Device Owner")
                }
            },
            dismissButton = {
                TextButton(onClick = { showFinalReleaseDialog = false }) { Text("Cancel") }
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
                    title = stringResource(id = R.string.do_screen_title),
                    subtitle = stringResource(id = R.string.do_screen_subtitle),
                    onBack = onBack
                )

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Status Card (3 distinct real states)
                    HayaCard(
                        borderColor = when (state.status) {
                            DeviceOwnerStatus.ACTIVE -> ext.success
                            DeviceOwnerStatus.NOT_CONFIGURED -> ext.goldAccent
                            DeviceOwnerStatus.UNAVAILABLE -> MaterialTheme.colorScheme.error
                        }
                    ) {
                        val (labelRes, tone) = when (state.status) {
                            DeviceOwnerStatus.ACTIVE -> R.string.do_status_active to BadgeTone.SUCCESS
                            DeviceOwnerStatus.NOT_CONFIGURED -> R.string.do_status_not_configured to BadgeTone.WARNING
                            DeviceOwnerStatus.UNAVAILABLE -> R.string.do_status_unavailable to BadgeTone.ERROR
                        }
                        HayaStatusBadge(
                            label = stringResource(id = labelRes).uppercase(),
                            tone = tone,
                            icon = Icons.Rounded.AdminPanelSettings
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = stringResource(id = labelRes),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (state.isDeviceOwnerActive) {
                                "${state.statusDetail} Shizuku is NOT required while Device Owner is active."
                            } else {
                                state.statusDetail
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Live Capabilities Checklist
                    HayaCard {
                        Text(
                            text = "Verified Capabilities",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        VerificationRow(
                            title = "Device Owner Status",
                            statusLabel = if (state.isDeviceOwnerActive) "Active" else "Inactive",
                            isSuccess = state.isDeviceOwnerActive
                        )
                        VerificationRow(
                            title = "Shizuku Requirement",
                            statusLabel = if (state.isDeviceOwnerActive) "Bypassed (Optional)" else "Required",
                            isSuccess = if (state.isDeviceOwnerActive) true else null
                        )
                        VerificationRow(
                            title = "Haya Administrator",
                            detail = state.componentNameFlat.ifBlank { null },
                            statusLabel = if (state.isAdminActive) "Active" else "Not Active",
                            isSuccess = state.isAdminActive
                        )
                        VerificationRow(
                            title = "App Suspension (setPackagesSuspended)",
                            statusLabel = if (state.canSuspendPackages) "Available" else "Requires DO",
                            isSuccess = if (state.canSuspendPackages) true else null
                        )
                        VerificationRow(
                            title = "Uninstall Protection (setUninstallBlocked)",
                            statusLabel = when {
                                !state.isDeviceOwnerActive -> "Requires DO"
                                state.isUninstallBlocked -> "Protected"
                                else -> "Not Enabled"
                            },
                            isSuccess = when {
                                !state.isDeviceOwnerActive -> null
                                state.isUninstallBlocked -> true
                                else -> false
                            }
                        )
                    }

                    if (!copiedNotice.isNullOrBlank()) {
                        InfoHintBanner(copiedNotice!!)
                    }

                    if (state.isDeviceOwnerActive) {
                        Button(
                            onClick = onOpenSelfProtection,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("do_open_self_protection_button"),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Text("Manage Haya Self-Protection")
                        }

                        // 6-Hour Cooling-Off Privilege Removal Card
                        HayaCard(
                            borderColor = if (removalCooldown.isRequested) ext.goldAccent else MaterialTheme.colorScheme.outlineVariant
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.HourglassTop,
                                    contentDescription = null,
                                    tint = if (removalCooldown.isRequested) ext.goldAccent else MaterialTheme.colorScheme.error
                                )
                                Text(
                                    text = "Privilege Removal (6-Hour Wait)",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))

                            if (!removalCooldown.isRequested) {
                                Text(
                                    text = "To protect your focus commitment, removing Device Owner privileges requires initiating a persisted 6-hour waiting period before final confirmation becomes available.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                OutlinedButton(
                                    onClick = { showStartCooldownDialog = true },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("do_request_removal_button"),
                                    shape = MaterialTheme.shapes.medium,
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = MaterialTheme.colorScheme.error
                                    )
                                ) {
                                    Icon(Icons.Rounded.RemoveModerator, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Request Privilege Removal (6h Wait)")
                                }
                            } else if (!removalCooldown.isUnlocked) {
                                val formatted = formatHoursMinutesSeconds(removalCooldown.remainingMillis)
                                HayaStatusBadge(
                                    label = "WAITING PERIOD ACTIVE",
                                    tone = BadgeTone.WARNING,
                                    icon = Icons.Rounded.HourglassTop
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = formatted,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.testTag("do_cooldown_countdown")
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Remaining before Device Owner removal unlocks. This timer survives app restarts and reboots.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Button(
                                    onClick = onCancelRemovalCooldown,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("do_cancel_removal_button"),
                                    shape = MaterialTheme.shapes.medium
                                ) {
                                    Text("Cancel Removal Request")
                                }
                            } else {
                                HayaStatusBadge(
                                    label = "COOLDOWN COMPLETE",
                                    tone = BadgeTone.ERROR,
                                    icon = Icons.Rounded.RemoveModerator
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "The 6-hour waiting period has elapsed. You may safely remove Device Owner privileges (uninstall block will be cleared first) or cancel to stay protected.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Button(
                                    onClick = { showFinalReleaseDialog = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("do_release_button"),
                                    shape = MaterialTheme.shapes.medium
                                ) {
                                    Icon(Icons.Rounded.RemoveModerator, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Confirm Remove Device Owner")
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = onCancelRemovalCooldown,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("do_cancel_removal_after_unlock_button"),
                                    shape = MaterialTheme.shapes.medium
                                ) {
                                    Text("Keep Device Owner Active")
                                }
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = onRefresh,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("do_refresh_button"),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(id = R.string.action_refresh))
                    }

                    InfoHintBanner(stringResource(id = R.string.do_shizuku_disclaimer))

                    // ADB Provisioning Guide
                    HayaCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Terminal, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("ADB Provisioning (Dev / Testing)", style = MaterialTheme.typography.titleMedium)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "On an eligible device with no existing accounts (or fresh factory reset), connect via USB and run:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = adbCommand,
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = {
                                copyText(context, "Haya ADB Command", adbCommand)
                                copiedNotice = "ADB provisioning command copied to clipboard."
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Copy ADB Command")
                        }
                    }

                    // Android Enterprise QR Provisioning Guide
                    HayaCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.QrCode2, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Android Enterprise QR Provisioning", style = MaterialTheme.typography.titleMedium)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "For newly factory-reset devices: tap the Welcome screen 6 times to launch the QR scanner and supply your signed APK URL plus these extras:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = qrGuideJson,
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = {
                                copyText(context, "Haya QR Extras", qrGuideJson)
                                copiedNotice = "Enterprise QR provisioning JSON copied."
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Copy QR Provisioning JSON")
                        }
                    }

                    if (state.status == DeviceOwnerStatus.UNAVAILABLE) {
                        ErrorBanner("This device does not expose DevicePolicyManager Device Admin support.")
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}

private fun formatHoursMinutesSeconds(millis: Long): String {
    val totalSeconds = (millis / 1000L).coerceAtLeast(0L)
    val h = totalSeconds / 3600L
    val m = (totalSeconds % 3600L) / 60L
    val s = totalSeconds % 60L
    return String.format("%02d:%02d:%02d", h, m, s)
}

private fun copyText(context: Context, label: String, value: String) {
    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cb.setPrimaryClip(ClipData.newPlainText(label, value))
}
