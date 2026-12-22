package com.example.ui.screens.appmanager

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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.integration.enforcement.ProtectedPackagesPolicy
import com.example.ui.components.BadgeTone
import com.example.ui.components.HayaCard
import com.example.ui.components.HayaStatusBadge
import com.example.ui.components.HayaTopBar
import com.example.ui.screens.onboarding.InfoHintBanner
import com.example.ui.theme.HayaThemeTokens
import com.example.ui.viewmodel.Phase2UiState

@Composable
fun AppManagerScreen(
    uiState: Phase2UiState,
    onSuspendApps: (List<Pair<String, String>>, Boolean) -> Unit,
    onRestoreAll: () -> Unit,
    onOpenDeviceOwner: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val ext = HayaThemeTokens.extended
    var query by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf<Set<String>>(emptySet()) }

    val launcherPkg = remember { ProtectedPackagesPolicy.resolveDefaultLauncherPackage(context) }
    val managedMap = uiState.managedAppsMap
    val filtered = remember(uiState.installedApps, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) uiState.installedApps
        else uiState.installedApps.filter {
            it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q)
        }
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
                    title = stringResource(id = R.string.am_screen_title),
                    subtitle = stringResource(id = R.string.am_screen_subtitle),
                    onBack = onBack
                )

                Column(
                    modifier = Modifier.padding(horizontal = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (!uiState.deviceOwnerState.isDeviceOwnerActive) {
                        InfoHintBanner(
                            "Device Owner is not active. Selecting apps saves your targets, and suspension requires Device Owner privileges."
                        )
                        OutlinedButton(
                            onClick = onOpenDeviceOwner,
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("Configure Device Owner")
                        }
                    }

                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("Search apps to suspend or restore…") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("am_search_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                val targets = uiState.installedApps
                                    .filter { it.packageName in selected }
                                    .map { it.packageName to it.label }
                                onSuspendApps(targets, true)
                            },
                            enabled = selected.isNotEmpty() && !uiState.isWorking,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("am_block_selected_button"),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Icon(Icons.Rounded.Block, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Block (${selected.size})", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                val targets = uiState.installedApps
                                    .filter { it.packageName in selected }
                                    .map { it.packageName to it.label }
                                onSuspendApps(targets, false)
                            },
                            enabled = selected.isNotEmpty() && !uiState.isWorking,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("am_unblock_selected_button"),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Text("Unblock", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onRestoreAll,
                            enabled = uiState.activeSuspendedCount > 0 && !uiState.isWorking,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("am_restore_all_button"),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Icon(Icons.Rounded.Restore, contentDescription = "Restore all", modifier = Modifier.size(18.dp))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.packageName }) { app ->
                        val managed = managedMap[app.packageName]
                        val isProtected = ProtectedPackagesPolicy.isProtected(
                            app.packageName,
                            context.packageName,
                            launcherPkg
                        )
                        val isSelected = app.packageName in selected
                        val isSuspended = managed?.isSuspendedByHaya == true

                        HayaCard(
                            onClick = {
                                if (!isProtected) {
                                    selected = if (isSelected) selected - app.packageName
                                    else selected + app.packageName
                                }
                            },
                            borderColor = when {
                                isSuspended -> MaterialTheme.colorScheme.error.copy(alpha = 0.65f)
                                isSelected -> ext.goldAccent
                                else -> ext.cardBorder
                            },
                            contentPadding = PaddingValues(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = app.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = app.packageName,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(5.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        when {
                                            isProtected -> HayaStatusBadge("Protected System", BadgeTone.NEUTRAL)
                                            isSuspended -> HayaStatusBadge(
                                                managed?.suspensionReason ?: "Suspended",
                                                BadgeTone.ERROR
                                            )
                                            managed?.lastAttemptSucceeded == false -> HayaStatusBadge(
                                                "Ineligible / Failed",
                                                BadgeTone.WARNING
                                            )
                                            else -> HayaStatusBadge("Allowed", BadgeTone.SUCCESS)
                                        }
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        if (!isProtected) {
                                            selected = if (isSelected) selected - app.packageName
                                            else selected + app.packageName
                                        }
                                    },
                                    enabled = !isProtected
                                ) {
                                    Icon(
                                        imageVector = if (isSelected) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                                        contentDescription = "Select ${app.label}",
                                        tint = if (isSelected) ext.goldAccent else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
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
