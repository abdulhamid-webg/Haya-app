package com.example.ui.screens.onboarding

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeveloperMode
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.model.ShizukuState
import com.example.ui.components.BadgeTone
import com.example.ui.components.HayaCard
import com.example.ui.components.HayaEmblem
import com.example.ui.components.HayaStatusBadge
import com.example.ui.components.IslamicGoldDivider
import com.example.ui.components.VerificationRow
import com.example.ui.theme.HayaThemeTokens
import com.example.ui.theme.NotoNaskhArabicFontFamily

@Composable
fun WelcomeStepPage() {
    val ext = HayaThemeTokens.extended
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(232.dp)
                .clip(MaterialTheme.shapes.extraLarge)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_haya_onboarding_art),
                contentDescription = stringResource(id = R.string.cd_onboarding_art),
                modifier = Modifier.matchParentSize(),
                contentScale = ContentScale.Crop
            )
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 14.dp),
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                border = BorderStroke(0.75.dp, ext.goldAccent.copy(alpha = 0.55f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HayaEmblem(size = 20.dp)
                    Text(
                        text = stringResource(id = R.string.app_tagline),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = stringResource(id = R.string.app_name_arabic),
            fontFamily = NotoNaskhArabicFontFamily,
            fontSize = 44.sp,
            fontWeight = FontWeight.Bold,
            color = ext.goldAccent
        )
        Text(
            text = stringResource(id = R.string.onboarding_1_title),
            style = MaterialTheme.typography.displayMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(10.dp))
        IslamicGoldDivider(modifier = Modifier.padding(horizontal = 48.dp))
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = stringResource(id = R.string.onboarding_1_subtitle),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(20.dp))
        HayaCard(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Phase 1 Foundation",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Complete the guided Shizuku setup to unlock your Haya dashboard, app discovery, and Usage Access settings.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun ShizukuIntroStepPage() {
    Column(modifier = Modifier.fillMaxWidth()) {
        Image(
            painter = painterResource(id = R.drawable.img_haya_shizuku_bridge),
            contentDescription = stringResource(id = R.string.cd_shizuku_bridge),
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
                .clip(MaterialTheme.shapes.extraLarge),
            contentScale = ContentScale.Crop
        )
        Spacer(modifier = Modifier.height(20.dp))
        HayaStatusBadge(
            label = "LOCAL SYSTEM BRIDGE",
            tone = BadgeTone.GOLD,
            icon = Icons.Rounded.Security
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = stringResource(id = R.string.onboarding_2_title),
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(id = R.string.onboarding_2_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(18.dp))
        HayaCard {
            BulletRow(Icons.Rounded.VerifiedUser, stringResource(id = R.string.onboarding_2_point_1))
            Spacer(modifier = Modifier.height(12.dp))
            BulletRow(Icons.Rounded.Shield, stringResource(id = R.string.onboarding_2_point_2))
            Spacer(modifier = Modifier.height(12.dp))
            BulletRow(Icons.Rounded.Refresh, stringResource(id = R.string.onboarding_2_point_3))
        }
    }
}

@Composable
fun CheckInstalledStepPage(
    state: ShizukuState,
    onRefresh: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        StepHeader(
            badge = "STEP 3 · PACKAGE CHECK",
            title = stringResource(id = R.string.onboarding_3_title),
            subtitle = stringResource(id = R.string.onboarding_3_subtitle)
        )
        Spacer(modifier = Modifier.height(20.dp))
        HayaCard {
            VerificationRow(
                title = "Shizuku Manager",
                detail = if (state.isInstalled) {
                    "Package detected: moe.shizuku.privileged.api (v${state.installedVersionName ?: "installed"})"
                } else {
                    "Package moe.shizuku.privileged.api was not found."
                },
                statusLabel = if (state.isInstalled) {
                    stringResource(id = R.string.status_installed)
                } else {
                    stringResource(id = R.string.status_not_installed)
                },
                isSuccess = state.isInstalled
            )
            if (state.isChecking) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Text(
                        text = "Inspecting installed packages…",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        OutlinedButton(
            onClick = onRefresh,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("onboarding_check_installed_button"),
            shape = MaterialTheme.shapes.medium
        ) {
            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(id = R.string.action_retry))
        }
        Spacer(modifier = Modifier.height(14.dp))
        InfoHintBanner(
            text = if (state.isInstalled) {
                "Shizuku is installed. Tapping Continue will proceed directly to the service startup guide."
            } else {
                "Shizuku is missing. Tapping Continue will take you to the official installation guide."
            }
        )
    }
}

@Composable
fun InstallShizukuStepPage(
    state: ShizukuState,
    onOpenWebsite: () -> Unit,
    onRefresh: () -> Unit
) {
    val ext = HayaThemeTokens.extended
    Column(modifier = Modifier.fillMaxWidth()) {
        StepHeader(
            badge = "STEP 4 · INSTALLATION",
            title = stringResource(id = R.string.onboarding_4_title),
            subtitle = stringResource(id = R.string.onboarding_4_subtitle)
        )
        Spacer(modifier = Modifier.height(20.dp))
        HayaCard(
            borderColor = if (state.isInstalled) ext.success else ext.goldAccent.copy(alpha = 0.7f)
        ) {
            VerificationRow(
                title = "Installation Status",
                detail = if (state.isInstalled) {
                    "Shizuku v${state.installedVersionName ?: ""} detected. You can continue now."
                } else {
                    stringResource(id = R.string.onboarding_4_note)
                },
                statusLabel = if (state.isInstalled) {
                    stringResource(id = R.string.status_installed)
                } else {
                    stringResource(id = R.string.status_not_installed)
                },
                isSuccess = state.isInstalled
            )
            Spacer(modifier = Modifier.height(14.dp))
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Official Website",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(id = R.string.onboarding_4_url),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Button(
            onClick = onOpenWebsite,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("onboarding_download_shizuku_button"),
            shape = MaterialTheme.shapes.medium,
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
        ) {
            Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, modifier = Modifier.size(19.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(id = R.string.action_download_shizuku))
        }
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedButton(
            onClick = onRefresh,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("onboarding_recheck_install_button"),
            shape = MaterialTheme.shapes.medium
        ) {
            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(id = R.string.action_retry))
        }
    }
}

@Composable
fun StartGuideStepPage(
    onOpenShizuku: () -> Unit,
    onOpenDeveloperOptions: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        StepHeader(
            badge = "STEP 5 · SERVICE STARTUP",
            title = stringResource(id = R.string.onboarding_5_title),
            subtitle = stringResource(id = R.string.onboarding_5_subtitle)
        )
        Spacer(modifier = Modifier.height(18.dp))
        HayaCard {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Rounded.Wifi, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = stringResource(id = R.string.onboarding_5_wireless_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(id = R.string.onboarding_5_wireless_steps),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        HayaCard(containerColor = MaterialTheme.colorScheme.surfaceVariant) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Rounded.Usb, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = stringResource(id = R.string.onboarding_5_usb_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(id = R.string.onboarding_5_usb_steps),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FilledTonalButton(
                onClick = onOpenDeveloperOptions,
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("onboarding_open_dev_options_button"),
                shape = MaterialTheme.shapes.medium
            ) {
                Icon(Icons.Rounded.DeveloperMode, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Dev Options", maxLines = 1)
            }
            Button(
                onClick = onOpenShizuku,
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("onboarding_open_shizuku_button"),
                shape = MaterialTheme.shapes.medium
            ) {
                Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Open Shizuku", maxLines = 1)
            }
        }
    }
}

@Composable
fun ServiceCheckStepPage(
    state: ShizukuState,
    onRefresh: () -> Unit,
    onOpenShizuku: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        StepHeader(
            badge = "STEP 6 · BINDER CHECK",
            title = stringResource(id = R.string.onboarding_6_title),
            subtitle = stringResource(id = R.string.onboarding_6_subtitle)
        )
        Spacer(modifier = Modifier.height(20.dp))
        HayaCard {
            VerificationRow(
                title = "Shizuku App",
                statusLabel = if (state.isInstalled) "Installed" else "Missing",
                isSuccess = state.isInstalled
            )
            VerificationRow(
                title = "Shizuku Binder Service",
                detail = if (state.isBinderAlive) {
                    "Live binder active · Server API v${state.serverVersion ?: "unknown"}"
                } else {
                    "pingBinder() returned false. Start the service inside Shizuku."
                },
                statusLabel = if (state.isBinderAlive) "Running" else "Stopped",
                isSuccess = state.isBinderAlive
            )
        }
        if (!state.lastError.isNullOrBlank() && !state.isBinderAlive) {
            Spacer(modifier = Modifier.height(12.dp))
            ErrorBanner(message = state.lastError)
        }
        Spacer(modifier = Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onOpenShizuku,
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("onboarding_service_open_shizuku_button"),
                shape = MaterialTheme.shapes.medium
            ) {
                Text("Open Shizuku", maxLines = 1)
            }
            Button(
                onClick = onRefresh,
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("onboarding_service_refresh_button"),
                shape = MaterialTheme.shapes.medium
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Check Again", maxLines = 1)
            }
        }
    }
}

@Composable
fun RequestAuthStepPage(
    state: ShizukuState,
    onRequestPermission: () -> Unit,
    onRefresh: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        StepHeader(
            badge = "STEP 7 · AUTHORIZATION",
            title = stringResource(id = R.string.onboarding_7_title),
            subtitle = stringResource(id = R.string.onboarding_7_subtitle)
        )
        Spacer(modifier = Modifier.height(20.dp))
        HayaCard {
            VerificationRow(
                title = "Shizuku Permission",
                detail = when {
                    state.isPermissionGranted -> "Official Shizuku permission is granted."
                    state.permissionDeniedOnce -> "Authorization was denied. Tap below to request again or allow Haya inside Shizuku."
                    else -> "Waiting for your approval via the Shizuku permission dialog."
                },
                statusLabel = when {
                    state.isPermissionGranted -> stringResource(id = R.string.status_authorized)
                    state.permissionDeniedOnce -> stringResource(id = R.string.status_denied)
                    else -> stringResource(id = R.string.status_not_authorized)
                },
                isSuccess = when {
                    state.isPermissionGranted -> true
                    state.permissionDeniedOnce -> false
                    else -> null
                }
            )
            if (state.isPreV11) {
                Spacer(modifier = Modifier.height(8.dp))
                ErrorBanner("Shizuku pre-v11 detected. Update Shizuku Manager to support runtime permission requests.")
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Button(
            onClick = onRequestPermission,
            enabled = state.isBinderAlive && !state.isPermissionGranted && !state.isPreV11,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("onboarding_request_permission_button"),
            shape = MaterialTheme.shapes.medium
        ) {
            Icon(Icons.Rounded.VerifiedUser, contentDescription = null, modifier = Modifier.size(19.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(id = R.string.action_request_permission))
        }
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedButton(
            onClick = onRefresh,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("onboarding_auth_refresh_button"),
            shape = MaterialTheme.shapes.medium
        ) {
            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(id = R.string.action_refresh))
        }
        Spacer(modifier = Modifier.height(12.dp))
        InfoHintBanner("Note: Shizuku authorization is distinct from Android Device Owner privileges and can be revoked anytime.")
    }
}

@Composable
fun VerifyConnectionStepPage(
    state: ShizukuState,
    onRefresh: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        StepHeader(
            badge = "STEP 8 · LIVE VERIFICATION",
            title = stringResource(id = R.string.onboarding_8_title),
            subtitle = stringResource(id = R.string.onboarding_8_subtitle)
        )
        Spacer(modifier = Modifier.height(20.dp))
        HayaCard {
            VerificationRow(
                title = "Shizuku Installed",
                detail = state.installedVersionName?.let { "Manager version $it" },
                statusLabel = if (state.isInstalled) "OK" else "Missing",
                isSuccess = state.isInstalled
            )
            VerificationRow(
                title = "Binder Connection",
                detail = state.serverVersion?.let { "Active Shizuku server v$it" } ?: "Not connected",
                statusLabel = if (state.isBinderAlive) "Alive" else "Dead",
                isSuccess = state.isBinderAlive
            )
            VerificationRow(
                title = "Authorization Status",
                detail = state.privilegeLabel ?: "Requires permission grant",
                statusLabel = if (state.isPermissionGranted) "Granted" else "Missing",
                isSuccess = state.isPermissionGranted
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        OutlinedButton(
            onClick = onRefresh,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("onboarding_verify_refresh_button"),
            shape = MaterialTheme.shapes.medium
        ) {
            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Re-verify Live Connection")
        }
    }
}

@Composable
fun SetupCompleteStepPage(state: ShizukuState) {
    val ext = HayaThemeTokens.extended
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(16.dp))
        Box(
            modifier = Modifier
                .size(92.dp)
                .clip(CircleShape)
                .background(ext.successBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = ext.success,
                modifier = Modifier.size(54.dp)
            )
        }
        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = "الحمد لله",
            fontFamily = NotoNaskhArabicFontFamily,
            fontSize = 32.sp,
            fontWeight = FontWeight.SemiBold,
            color = ext.goldAccent
        )
        Text(
            text = stringResource(id = R.string.onboarding_9_title),
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = stringResource(id = R.string.onboarding_9_subtitle),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(22.dp))
        HayaCard(borderColor = ext.success.copy(alpha = 0.45f)) {
            VerificationRow(
                title = "Live Connection Verified",
                detail = listOfNotNull(
                    state.serverVersion?.let { "API v$it" },
                    state.privilegeLabel
                ).joinToString(" · ").ifBlank { "Shizuku ready" },
                statusLabel = "Ready",
                isSuccess = state.isReady
            )
        }
    }
}

@Composable
private fun StepHeader(badge: String, title: String, subtitle: String) {
    HayaStatusBadge(label = badge, tone = BadgeTone.GOLD)
    Spacer(modifier = Modifier.height(10.dp))
    Text(
        text = title,
        style = MaterialTheme.typography.headlineLarge,
        color = MaterialTheme.colorScheme.onBackground
    )
    Spacer(modifier = Modifier.height(8.dp))
    Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun BulletRow(icon: ImageVector, text: String) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(17.dp)
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun ErrorBanner(message: String, modifier: Modifier = Modifier) {
    val ext = HayaThemeTokens.extended
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = ext.errorBg,
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun InfoHintBanner(text: String, modifier: Modifier = Modifier) {
    val ext = HayaThemeTokens.extended
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = ext.goldContainer,
        border = BorderStroke(0.75.dp, ext.goldAccent.copy(alpha = 0.35f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = if (ext.isDark) ext.goldAccent else Color(0xFF5D4612),
            modifier = Modifier.padding(14.dp)
        )
    }
}
