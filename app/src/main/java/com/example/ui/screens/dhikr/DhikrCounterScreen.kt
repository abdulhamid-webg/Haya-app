package com.example.ui.screens.dhikr

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.DhikrPresetEntity
import com.example.ui.components.HayaCard
import com.example.ui.components.HayaTopBar
import com.example.ui.theme.HayaThemeTokens
import com.example.ui.theme.NotoNaskhArabicFontFamily
import com.example.ui.viewmodel.Phase3UiState

@Composable
fun DhikrCounterScreen(
    uiState: Phase3UiState,
    onToggleVibration: (Boolean) -> Unit,
    onSaveSession: (DhikrPresetEntity, Int, Int) -> Unit,
    onAddCustomDhikr: (String, String, String, Int) -> Unit,
    onSetDailyGoal: (Int) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val ext = HayaThemeTokens.extended
    val presets = uiState.dhikrPresets
    var selectedPresetId by remember(presets.isNotEmpty()) {
        mutableStateOf(presets.firstOrNull()?.id ?: "")
    }
    val selectedPreset = presets.firstOrNull { it.id == selectedPresetId } ?: presets.firstOrNull()

    var count by remember(selectedPresetId) { mutableIntStateOf(0) }
    var target by remember(selectedPresetId) {
        mutableIntStateOf(selectedPreset?.defaultTarget ?: 33)
    }
    var showCustomDialog by remember { mutableStateOf(false) }

    if (showCustomDialog) {
        var arabic by remember { mutableStateOf("") }
        var label by remember { mutableStateOf("") }
        var meaning by remember { mutableStateOf("") }
        var customTarget by remember { mutableStateOf("33") }
        AlertDialog(
            onDismissRequest = { showCustomDialog = false },
            title = { Text("Add Custom Dhikr") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("Label (e.g. Istighfar)") }, singleLine = true)
                    OutlinedTextField(value = arabic, onValueChange = { arabic = it }, label = { Text("Arabic Text (optional)") }, singleLine = true)
                    OutlinedTextField(value = meaning, onValueChange = { meaning = it }, label = { Text("Meaning (optional)") }, singleLine = true)
                    OutlinedTextField(value = customTarget, onValueChange = { customTarget = it.filter(Char::isDigit) }, label = { Text("Target Count") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    onAddCustomDhikr(arabic, label, meaning, (customTarget.toIntOrNull() ?: 33).coerceAtLeast(1))
                    showCustomDialog = false
                }) { Text("Add") }
            },
            dismissButton = { TextButton(onClick = { showCustomDialog = false }) { Text("Cancel") } }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Box(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(modifier = Modifier.fillMaxSize().widthIn(max = 680.dp)) {
                HayaTopBar(
                    title = "Dhikr Counter",
                    subtitle = "Today: ${uiState.todayDhikrCount} / ${uiState.preferences.dailyDhikrGoal} · Week: ${uiState.weeklyDhikrCount}",
                    onBack = onBack
                )

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Presets Row
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(presets, key = { it.id }) { p ->
                                FilterChip(
                                    selected = p.id == selectedPreset?.id,
                                    onClick = {
                                        selectedPresetId = p.id
                                        count = 0
                                        target = p.defaultTarget
                                    },
                                    label = { Text(p.transliteration) }
                                )
                            }
                            item {
                                FilterChip(
                                    selected = false,
                                    onClick = { showCustomDialog = true },
                                    leadingIcon = { Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                    label = { Text("Custom") }
                                )
                            }
                        }
                    }

                    // Active Dhikr Display + Big Tactile Counter
                    item {
                        selectedPreset?.let { preset ->
                            HayaCard(borderColor = ext.goldAccent) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    if (preset.arabicText.isNotBlank()) {
                                        Text(
                                            text = preset.arabicText,
                                            fontFamily = NotoNaskhArabicFontFamily,
                                            fontSize = 32.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = ext.goldAccent,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(preset.transliteration, style = MaterialTheme.typography.titleLarge)
                                    if (preset.meaning.isNotBlank()) {
                                        Text(
                                            text = preset.meaning,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(14.dp))
                                    LinearProgressIndicator(
                                        progress = { (count.toFloat() / target.coerceAtLeast(1)).coerceIn(0f, 1f) },
                                        modifier = Modifier.fillMaxWidth().height(8.dp),
                                        color = ext.goldAccent
                                    )
                                    Spacer(modifier = Modifier.height(20.dp))

                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primary,
                                        shadowElevation = 6.dp,
                                        modifier = Modifier
                                            .size(176.dp)
                                            .clickable {
                                                count++
                                                if (uiState.preferences.vibrationEnabled) {
                                                    vibrateTick(context, hitTarget = count == target)
                                                }
                                            }
                                            .testTag("dhikr_tap_button")
                                    ) {
                                        Column(
                                            modifier = Modifier.fillMaxSize(),
                                            verticalArrangement = Arrangement.Center,
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(
                                                text = count.toString(),
                                                style = MaterialTheme.typography.displayMedium,
                                                color = MaterialTheme.colorScheme.onPrimary,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "of $target",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(18.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = { count = 0 },
                                            modifier = Modifier.weight(1f).height(48.dp).testTag("dhikr_reset_btn")
                                        ) {
                                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Reset")
                                        }
                                        Button(
                                            onClick = {
                                                onSaveSession(preset, count, target)
                                                count = 0
                                            },
                                            enabled = count > 0,
                                            modifier = Modifier.weight(1f).height(48.dp).testTag("dhikr_save_btn")
                                        ) {
                                            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Save")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Haptic & Daily Goal Options
                    item {
                        HayaCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Rounded.Vibration, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Text("Gentle Vibration Feedback", style = MaterialTheme.typography.titleSmall)
                                }
                                Switch(
                                    checked = uiState.preferences.vibrationEnabled,
                                    onCheckedChange = onToggleVibration
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text("Daily Dhikr Target", style = MaterialTheme.typography.labelMedium)
                            Spacer(modifier = Modifier.height(6.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(listOf(33, 99, 100, 300, 500)) { g ->
                                    FilterChip(
                                        selected = uiState.preferences.dailyDhikrGoal == g,
                                        onClick = { onSetDailyGoal(g) },
                                        label = { Text(g.toString()) }
                                    )
                                }
                            }
                        }
                    }

                    // Recent Saved Sessions
                    item {
                        HayaCard {
                            Text("Recent Saved Sessions", style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(6.dp))
                            if (uiState.dhikrSessions.isEmpty()) {
                                Text("No saved sessions yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            } else {
                                uiState.dhikrSessions.take(8).forEach { s ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("${s.label} (${s.dateIso})", style = MaterialTheme.typography.bodySmall)
                                        Text("${s.count} / ${s.target}", style = MaterialTheme.typography.titleSmall, color = ext.goldAccent)
                                    }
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

private fun vibrateTick(context: Context, hitTarget: Boolean) {
    runCatching {
        val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
        val duration = if (hitTarget) 90L else 22L
        vibrator?.vibrate(VibrationEffect.createOneShot(duration, VibrationEffect.DEFAULT_AMPLITUDE))
    }
}
