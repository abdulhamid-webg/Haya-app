package com.example.ui.screens.settings

import android.os.Build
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeveloperMode
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.R
import com.example.data.preferences.ThemeMode
import com.example.domain.model.ShizukuState
import com.example.domain.model.UsageAccessSummary
import com.example.ui.components.BadgeTone
import com.example.ui.components.HayaCard
import com.example.ui.components.HayaEmblem
import com.example.ui.components.HayaStatusBadge
import com.example.ui.components.HayaTopBar
import com.example.ui.components.IslamicGoldDivider
import com.example.ui.components.VerificationRow
import com.example.ui.screens.onboarding.ErrorBanner
import com.example.ui.screens.onboarding.InfoHintBanner
import com.example.ui.theme.HayaThemeTokens
import com.example.ui.theme.NotoNaskhArabicFontFamily
import java.text.DateFormat
import java.util.Date

@Composable
private fun SettingsDetailScaffold(
    title: String,
    subtitle: String? = null,
    onBack: () -> Unit,
    content: @Composable () -> Unit
) {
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
                HayaTopBar(title = title, subtitle = subtitle, onBack = onBack)
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    content()
                }
            }
        }
    }
}

@Composable
fun ShizukuStatusDetailScreen(
    state: ShizukuState,
    onRefresh: () -> Unit,
    onRequestPermission: () -> Unit,
    onOpenShizuku: () -> Unit,
    onOpenWebsite: () -> Unit,
    onOpenDeveloperOptions: () -> Unit,
    onBack: () -> Unit
) {
    SettingsDetailScaffold(
        title = stringResource(id = R.string.settings_shizuku_title),
        subtitle = "Live official Shizuku API status",
        onBack = onBack
    ) {
        HayaCard {
            VerificationRow(
                title = "Shizuku Manager",
                detail = state.installedVersionName?.let { "v$it (moe.shizuku.privileged.api)" }
                    ?: "Not found on device",
                statusLabel = if (state.isInstalled) "Installed" else "Missing",
                isSuccess = state.isInstalled
            )
            VerificationRow(
                title = "Binder Service",
                detail = state.serverVersion?.let { "Server API v$it" } ?: "pingBinder() = false",
                statusLabel = if (state.isBinderAlive) "Running" else "Stopped",
                isSuccess = state.isBinderAlive
            )
            VerificationRow(
                title = "Authorization",
                detail = state.privilegeLabel ?: "Not granted",
                statusLabel = if (state.isPermissionGranted) "Authorized" else "Missing",
                isSuccess = state.isPermissionGranted
            )
            if (state.lastCheckedAtMillis > 0L) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Last checked: ${DateFormat.getTimeInstance(DateFormat.MEDIUM).format(Date(state.lastCheckedAtMillis))}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (!state.lastError.isNullOrBlank()) {
            ErrorBanner(message = state.lastError)
        }

        if (!state.isInstalled) {
            Button(
                onClick = onOpenWebsite,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = MaterialTheme.shapes.medium
            ) {
                Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(id = R.string.action_download_shizuku))
            }
        } else if (!state.isBinderAlive) {
            Button(
                onClick = onOpenShizuku,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = MaterialTheme.shapes.medium
            ) {
                Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(id = R.string.action_open_shizuku))
            }
            OutlinedButton(
                onClick = onOpenDeveloperOptions,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = MaterialTheme.shapes.medium
            ) {
                Icon(Icons.Rounded.DeveloperMode, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(id = R.string.action_open_dev_options))
            }
        } else if (!state.isPermissionGranted) {
            Button(
                onClick = onRequestPermission,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = MaterialTheme.shapes.medium
            ) {
                Icon(Icons.Rounded.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(id = R.string.action_request_permission))
            }
        }

        OutlinedButton(
            onClick = onRefresh,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("shizuku_detail_refresh_button"),
            shape = MaterialTheme.shapes.medium
        ) {
            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(id = R.string.action_refresh))
        }

        InfoHintBanner(
            text = "Shizuku grants scoped local shell privileges only. It is not Android Device Owner management and can be revoked anytime."
        )
    }
}

@Composable
fun PermissionsOverviewScreen(
    shizukuState: ShizukuState,
    usageSummary: UsageAccessSummary,
    onOpenShizukuStatus: () -> Unit,
    onOpenUsageAccess: () -> Unit,
    onBack: () -> Unit
) {
    SettingsDetailScaffold(
        title = stringResource(id = R.string.settings_permissions_title),
        subtitle = "Least-privilege status overview",
        onBack = onBack
    ) {
        HayaCard(onClick = onOpenShizukuStatus) {
            VerificationRow(
                title = "Shizuku Authorization",
                detail = "Required for Phase 1 gate & future system focus tools",
                statusLabel = if (shizukuState.isPermissionGranted) "Granted" else "Needed",
                isSuccess = shizukuState.isPermissionGranted
            )
        }
        HayaCard(onClick = onOpenUsageAccess) {
            VerificationRow(
                title = "Usage Access (PACKAGE_USAGE_STATS)",
                detail = "Optional in Phase 1 · Enables Phase 2 UsageStatsManager summaries",
                statusLabel = if (usageSummary.isGranted) "Granted" else "Optional",
                isSuccess = if (usageSummary.isGranted) true else null
            )
        }
        HayaCard {
            VerificationRow(
                title = "Targeted Package Visibility (<queries>)",
                detail = "Manifest-scoped to launchable apps & Shizuku (no QUERY_ALL_PACKAGES)",
                statusLabel = "Active",
                isSuccess = true
            )
        }
    }
}

@Composable
fun AppInfoScreen(
    discoveredAppsCount: Int,
    selectedAppsCount: Int,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    SettingsDetailScaffold(
        title = stringResource(id = R.string.settings_app_info_title),
        subtitle = "Build & compatibility details",
        onBack = onBack
    ) {
        HayaCard {
            InfoKeyValueRow("App Name", "Haya (حياء)")
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            InfoKeyValueRow("Package", context.packageName)
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            InfoKeyValueRow("Version", "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            InfoKeyValueRow("Phase", "Phase 3 of 3 — Complete")
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            InfoKeyValueRow("Android Device", "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            InfoKeyValueRow("Minimum SDK", "Android 8.0 (API 26)")
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            InfoKeyValueRow("Discovered Apps", discoveredAppsCount.toString())
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            InfoKeyValueRow("Selected Apps (Room)", selectedAppsCount.toString())
        }
    }
}

@Composable
fun ThemeSettingsScreen(
    selectedTheme: ThemeMode,
    onSelectTheme: (ThemeMode) -> Unit,
    onBack: () -> Unit
) {
    SettingsDetailScaffold(
        title = stringResource(id = R.string.settings_theme_title),
        subtitle = "Persisted locally via DataStore",
        onBack = onBack
    ) {
        HayaCard(contentPadding = PaddingValues(0.dp)) {
            val options = listOf(
                Triple(ThemeMode.SYSTEM, R.string.theme_system, "Automatically matches Android system appearance"),
                Triple(ThemeMode.LIGHT, R.string.theme_light, "Warm alabaster surfaces with emerald & gold accents"),
                Triple(ThemeMode.DARK, R.string.theme_dark, "Deep obsidian emerald palette with luminous gold")
            )
            options.forEachIndexed { index, (mode, labelRes, desc) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectTheme(mode) }
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .testTag("theme_option_${mode.name.lowercase()}"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = selectedTheme == mode,
                        onClick = { onSelectTheme(mode) }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(id = labelRes),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = desc,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (index < options.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )
                }
            }
        }
    }
}

@Composable
fun PrivacyScreen(onBack: () -> Unit) {
    SettingsDetailScaffold(
        title = stringResource(id = R.string.settings_privacy_title),
        subtitle = "Transparent & offline-first",
        onBack = onBack
    ) {
        HayaCard {
            HayaStatusBadge(label = "LOCAL-FIRST", tone = BadgeTone.SUCCESS)
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = stringResource(id = R.string.privacy_headline),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = stringResource(id = R.string.privacy_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun AboutHayaScreen(onBack: () -> Unit) {
    val ext = HayaThemeTokens.extended
    SettingsDetailScaffold(
        title = stringResource(id = R.string.settings_about_title),
        subtitle = "Haya (حياء) Roadmap",
        onBack = onBack
    ) {
        HayaCard {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                HayaEmblem(size = 56.dp, primaryColor = ext.goldAccent)
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(id = R.string.app_name_arabic),
                    fontFamily = NotoNaskhArabicFontFamily,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    color = ext.goldAccent
                )
                Text(
                    text = stringResource(id = R.string.app_tagline),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                HayaStatusBadge(
                    label = stringResource(id = R.string.creator_attribution),
                    tone = BadgeTone.GOLD
                )
                Spacer(modifier = Modifier.height(12.dp))
                IslamicGoldDivider(modifier = Modifier.padding(horizontal = 36.dp))
                Spacer(modifier = Modifier.height(12.dp))
            }
            Text(
                text = stringResource(id = R.string.about_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun InfoKeyValueRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
