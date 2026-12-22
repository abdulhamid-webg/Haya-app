package com.example.ui.screens.usage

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
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.UsageAccessSummary
import com.example.ui.components.BadgeTone
import com.example.ui.components.HayaCard
import com.example.ui.components.HayaStatusBadge
import com.example.ui.components.HayaTopBar
import com.example.ui.components.VerificationRow
import com.example.ui.screens.onboarding.InfoHintBanner

@Composable
fun UsageAccessScreen(
    usageSummary: UsageAccessSummary,
    onOpenSettings: () -> Unit,
    onRefresh: () -> Unit,
    onBack: () -> Unit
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
                HayaTopBar(
                    title = stringResource(id = R.string.usage_title),
                    subtitle = stringResource(id = R.string.usage_subtitle),
                    onBack = onBack
                )

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    HayaCard {
                        HayaStatusBadge(
                            label = if (usageSummary.isGranted) "PERMISSION GRANTED" else "ACTION OPTIONAL",
                            tone = if (usageSummary.isGranted) BadgeTone.SUCCESS else BadgeTone.GOLD,
                            icon = Icons.Rounded.Analytics
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = stringResource(id = R.string.usage_explanation_title),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(id = R.string.usage_explanation_body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    HayaCard {
                        VerificationRow(
                            title = stringResource(id = R.string.usage_permission_status),
                            detail = if (usageSummary.isGranted) {
                                stringResource(id = R.string.usage_stats_ready)
                            } else {
                                stringResource(id = R.string.usage_stats_waiting)
                            },
                            statusLabel = if (usageSummary.isGranted) {
                                stringResource(id = R.string.status_granted)
                            } else {
                                stringResource(id = R.string.status_missing)
                            },
                            isSuccess = usageSummary.isGranted
                        )
                        if (usageSummary.isGranted) {
                            VerificationRow(
                                title = "Active Apps Today",
                                detail = "Reported by Android UsageStatsManager",
                                statusLabel = "${usageSummary.trackedAppCount} apps",
                                isSuccess = true
                            )
                        }
                    }

                    Button(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("usage_open_settings_button"),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(id = R.string.action_open_usage_settings))
                    }

                    OutlinedButton(
                        onClick = onRefresh,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("usage_refresh_button"),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(id = R.string.action_refresh))
                    }

                    InfoHintBanner(
                        text = "Tip: After enabling Haya on Android\'s Usage Access screen, press Back to return here and verify live grant status."
                    )
                }
            }
        }
    }
}
