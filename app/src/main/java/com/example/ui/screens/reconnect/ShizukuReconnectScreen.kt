package com.example.ui.screens.reconnect

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeveloperMode
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.ShizukuConnectionPhase
import com.example.domain.model.ShizukuState
import com.example.ui.components.BadgeTone
import com.example.ui.components.HayaCard
import com.example.ui.components.HayaStatusBadge
import com.example.ui.components.VerificationRow
import com.example.ui.screens.onboarding.ErrorBanner
import com.example.ui.screens.onboarding.InfoHintBanner
import com.example.ui.theme.HayaThemeTokens

@Composable
fun ShizukuReconnectScreen(
    state: ShizukuState,
    onRefresh: () -> Unit,
    onOpenShizuku: () -> Unit,
    onOpenWebsite: () -> Unit,
    onOpenDeveloperOptions: () -> Unit,
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val ext = HayaThemeTokens.extended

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
                    .widthIn(max = 600.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .clip(CircleShape)
                        .background(ext.warningBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LinkOff,
                        contentDescription = null,
                        tint = ext.warning,
                        modifier = Modifier.size(42.dp)
                    )
                }
                Spacer(modifier = Modifier.height(18.dp))
                HayaStatusBadge(label = "RECONNECTION REQUIRED", tone = BadgeTone.WARNING)
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stringResource(id = R.string.reconnect_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(id = R.string.reconnect_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(22.dp))
                HayaCard {
                    VerificationRow(
                        title = "Shizuku Installed",
                        detail = state.installedVersionName?.let { "v$it" },
                        statusLabel = if (state.isInstalled) "Installed" else "Missing",
                        isSuccess = state.isInstalled
                    )
                    VerificationRow(
                        title = "Live Binder Service",
                        detail = if (state.isBinderAlive) "Connected" else "Stopped or disconnected",
                        statusLabel = if (state.isBinderAlive) "Running" else "Stopped",
                        isSuccess = state.isBinderAlive
                    )
                    VerificationRow(
                        title = "Authorization",
                        detail = state.privilegeLabel ?: "Requires Shizuku approval",
                        statusLabel = if (state.isPermissionGranted) "Authorized" else "Missing",
                        isSuccess = state.isPermissionGranted
                    )
                }

                if (!state.lastError.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    ErrorBanner(message = state.lastError)
                }

                Spacer(modifier = Modifier.height(16.dp))
                when (state.phase) {
                    ShizukuConnectionPhase.NOT_INSTALLED -> {
                        Button(
                            onClick = onOpenWebsite,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("reconnect_download_button"),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(id = R.string.action_download_shizuku))
                        }
                    }

                    ShizukuConnectionPhase.SERVICE_STOPPED -> {
                        Button(
                            onClick = onOpenShizuku,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("reconnect_open_shizuku_button"),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(id = R.string.action_open_shizuku))
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onOpenDeveloperOptions,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("reconnect_dev_options_button"),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Icon(Icons.Rounded.DeveloperMode, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(id = R.string.action_open_dev_options))
                        }
                    }

                    ShizukuConnectionPhase.PERMISSION_REQUIRED,
                    ShizukuConnectionPhase.PERMISSION_DENIED -> {
                        Button(
                            onClick = onRequestPermission,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("reconnect_request_auth_button"),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Icon(Icons.Rounded.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(id = R.string.action_request_permission))
                        }
                    }

                    ShizukuConnectionPhase.CONNECTED -> Unit
                }

                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onRefresh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("reconnect_refresh_button"),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(id = R.string.action_refresh))
                }

                Spacer(modifier = Modifier.height(14.dp))
                InfoHintBanner(text = stringResource(id = R.string.reconnect_hint))

                Spacer(modifier = Modifier.height(12.dp))
                TextButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("reconnect_open_settings_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(stringResource(id = R.string.reconnect_open_settings))
                    }
                }
            }
        }
    }
}
