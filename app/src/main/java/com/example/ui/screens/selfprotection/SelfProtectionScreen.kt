package com.example.ui.screens.selfprotection

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.SelfProtectionEntity
import com.example.domain.model.DeviceOwnerState
import com.example.domain.model.SelfProtectionStatus
import com.example.ui.components.BadgeTone
import com.example.ui.components.HayaCard
import com.example.ui.components.HayaStatusBadge
import com.example.ui.components.HayaTopBar
import com.example.ui.components.VerificationRow
import com.example.ui.screens.onboarding.ErrorBanner
import com.example.ui.screens.onboarding.InfoHintBanner
import com.example.ui.theme.HayaThemeTokens

@Composable
fun SelfProtectionScreen(
    deviceOwnerState: DeviceOwnerState,
    protectionStatus: SelfProtectionStatus,
    persisted: SelfProtectionEntity?,
    onToggleProtection: (Boolean) -> Unit,
    onOpenDeviceOwner: () -> Unit,
    onBack: () -> Unit
) {
    val ext = HayaThemeTokens.extended
    var showConfirmEnable by remember { mutableStateOf(false) }

    if (showConfirmEnable) {
        AlertDialog(
            onDismissRequest = { showConfirmEnable = false },
            title = { Text("Enable Uninstall Protection?") },
            text = { Text(stringResource(id = R.string.sp_warning_body)) },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmEnable = false
                        onToggleProtection(true)
                    },
                    modifier = Modifier.testTag("sp_confirm_enable_button")
                ) {
                    Text("Enable Protection")
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmEnable = false }) { Text("Cancel") }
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
                    title = stringResource(id = R.string.sp_screen_title),
                    subtitle = stringResource(id = R.string.sp_screen_subtitle),
                    onBack = onBack
                )

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    HayaCard(
                        borderColor = when (protectionStatus) {
                            SelfProtectionStatus.PROTECTED -> ext.success
                            SelfProtectionStatus.NOT_PROTECTED -> ext.goldAccent
                            SelfProtectionStatus.DEVICE_OWNER_REQUIRED -> MaterialTheme.colorScheme.outline
                        }
                    ) {
                        val (labelRes, tone) = when (protectionStatus) {
                            SelfProtectionStatus.PROTECTED -> R.string.sp_status_protected to BadgeTone.SUCCESS
                            SelfProtectionStatus.NOT_PROTECTED -> R.string.sp_status_not_protected to BadgeTone.WARNING
                            SelfProtectionStatus.DEVICE_OWNER_REQUIRED -> R.string.sp_status_do_required to BadgeTone.NEUTRAL
                        }
                        HayaStatusBadge(
                            label = stringResource(id = labelRes).uppercase(),
                            tone = tone,
                            icon = Icons.Rounded.Security
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = stringResource(id = labelRes),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = when (protectionStatus) {
                                SelfProtectionStatus.PROTECTED ->
                                    "Verified active via DevicePolicyManager.setUninstallBlocked(). Ordinary uninstall attempts in Android Settings are blocked."
                                SelfProtectionStatus.NOT_PROTECTED ->
                                    "Device Owner is active, but uninstall protection is currently turned off."
                                SelfProtectionStatus.DEVICE_OWNER_REQUIRED ->
                                    "Complete uninstall protection requires legitimate Android Device Owner privileges. Without Device Owner, Haya cannot prevent uninstallation."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    HayaCard {
                        VerificationRow(
                            title = "Device Owner",
                            statusLabel = if (deviceOwnerState.isDeviceOwnerActive) "Active" else "Required",
                            isSuccess = deviceOwnerState.isDeviceOwnerActive
                        )
                        VerificationRow(
                            title = "Verified Policy State",
                            detail = "Checked live via isUninstallBlocked()",
                            statusLabel = if (deviceOwnerState.isUninstallBlocked) "Blocked" else "Allowed",
                            isSuccess = if (deviceOwnerState.isDeviceOwnerActive) deviceOwnerState.isUninstallBlocked else null
                        )
                        VerificationRow(
                            title = "Saved Preference",
                            detail = "Re-verified after device reboot",
                            statusLabel = if (persisted?.desiredUninstallBlocked == true) "Enabled" else "Disabled",
                            isSuccess = if (persisted?.desiredUninstallBlocked == true) true else null
                        )
                    }

                    if (!persisted?.lastError.isNullOrBlank()) {
                        ErrorBanner(persisted!!.lastError!!)
                    }

                    when (protectionStatus) {
                        SelfProtectionStatus.DEVICE_OWNER_REQUIRED -> {
                            Button(
                                onClick = onOpenDeviceOwner,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("sp_open_device_owner_button"),
                                shape = MaterialTheme.shapes.medium
                            ) {
                                Text("Open Device Owner Guide")
                            }
                        }
                        SelfProtectionStatus.NOT_PROTECTED -> {
                            Button(
                                onClick = { showConfirmEnable = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("sp_enable_button"),
                                shape = MaterialTheme.shapes.medium
                            ) {
                                Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Enable Uninstall Protection")
                            }
                        }
                        SelfProtectionStatus.PROTECTED -> {
                            OutlinedButton(
                                onClick = { onToggleProtection(false) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("sp_disable_button"),
                                shape = MaterialTheme.shapes.medium
                            ) {
                                Icon(Icons.Rounded.LockOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Disable Uninstall Protection")
                            }
                        }
                    }

                    InfoHintBanner(stringResource(id = R.string.sp_warning_body))

                    HayaCard {
                        Text("Owner Release & Recovery", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "1. Disable uninstall protection on this screen.\n" +
                                "2. Open Device Owner Management and run Owner-Authorized Release.\n" +
                                "3. Factory reset and Android recovery remain accessible at all times.\n" +
                                "4. Haya never hides itself or claims to be impossible to uninstall.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
