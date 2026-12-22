package com.example.ui.screens.stats

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.DisciplineScoreCalculator
import com.example.domain.model.FocusSessionStatus
import com.example.domain.model.StatsRange
import com.example.ui.components.BadgeTone
import com.example.ui.components.HayaCard
import com.example.ui.components.HayaStatusBadge
import com.example.ui.components.HayaTopBar
import com.example.ui.screens.onboarding.InfoHintBanner
import com.example.ui.theme.HayaThemeTokens
import com.example.ui.viewmodel.MainUiState
import com.example.ui.viewmodel.Phase2UiState
import com.example.ui.viewmodel.Phase3UiState
import java.time.LocalDate

@Composable
fun StatisticsScreen(
    mainState: MainUiState,
    phase2State: Phase2UiState,
    phase3State: Phase3UiState,
    onUpdateDisciplinePrefs: (Boolean, Int, Int, Int, Int) -> Unit,
    onOpenUsageAccess: () -> Unit,
    contentPadding: PaddingValues = PaddingValues()
) {
    val ext = HayaThemeTokens.extended
    var range by remember { mutableStateOf(StatsRange.WEEKLY) }
    var showScoreConfig by remember { mutableStateOf(false) }

    val cutoffMillis = remember(range) {
        System.currentTimeMillis() - range.days * 24L * 60L * 60L * 1000L
    }
    val cutoffDateIso = remember(range) {
        LocalDate.now().minusDays((range.days - 1).toLong()).toString()
    }

    val completedFocusSessions = remember(phase2State.recentFocusSessions, cutoffMillis) {
        phase2State.recentFocusSessions.filter {
            it.status == FocusSessionStatus.COMPLETED.name && it.createdAtMillis >= cutoffMillis
        }
    }
    val protectedMinutes = remember(completedFocusSessions) {
        completedFocusSessions.sumOf { it.durationMinutes }
    }
    val quranPagesInRange = remember(phase3State.readingLogs, cutoffDateIso) {
        phase3State.readingLogs.filter { it.dateIso >= cutoffDateIso }.sumOf { it.pagesRead }
    }
    val dhikrInRange = remember(phase3State.dhikrSessions, cutoffDateIso) {
        phase3State.dhikrSessions.filter { it.dateIso >= cutoffDateIso }.sumOf { it.count }
    }
    val restrictedUsageMinutes = remember(phase2State.timeLimits) {
        (phase2State.timeLimits.sumOf { it.todayUsageMillis } / 60_000L).toInt()
    }

    val todayIso = phase3State.todayIso
    val todayFocusMins = phase2State.recentFocusSessions
        .filter { it.status == FocusSessionStatus.COMPLETED.name && it.endTimeMillis >= System.currentTimeMillis() - 86_400_000L }
        .sumOf { it.durationMinutes }
    val enabledLimits = phase2State.timeLimits.filter { it.isEnabled }
    val limitsOkRatio = if (enabledLimits.isEmpty()) 1f else {
        enabledLimits.count { !it.isLimitSuspended }.toFloat() / enabledLimits.size.toFloat()
    }
    val score = remember(phase3State.preferences, todayFocusMins, limitsOkRatio, phase3State.todayQuranPages, phase3State.todayDhikrCount) {
        DisciplineScoreCalculator.calculate(
            prefs = phase3State.preferences,
            focusMinutesCompletedToday = todayFocusMins,
            limitsWithinBudgetRatio = limitsOkRatio,
            quranPagesToday = phase3State.todayQuranPages,
            dhikrCountToday = phase3State.todayDhikrCount
        )
    }

    if (showScoreConfig) {
        DisciplineConfigDialog(
            enabled = phase3State.preferences.disciplineScoreEnabled,
            wFocus = phase3State.preferences.weightFocus,
            wLimits = phase3State.preferences.weightLimits,
            wQuran = phase3State.preferences.weightQuran,
            wDhikr = phase3State.preferences.weightDhikr,
            onDismiss = { showScoreConfig = false },
            onSave = { e, wf, wl, wq, wd ->
                onUpdateDisciplinePrefs(e, wf, wl, wq, wd)
                showScoreConfig = false
            }
        )
    }

    Box(
        modifier = Modifier.fillMaxSize().padding(contentPadding),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(modifier = Modifier.fillMaxSize().widthIn(max = 720.dp)) {
            HayaTopBar(
                title = "Statistics",
                subtitle = "Measured Android data clearly separated from manual logs"
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Range Selector
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(StatsRange.entries) { r ->
                            FilterChip(
                                selected = range == r,
                                onClick = { range = r },
                                label = { Text(r.label) },
                                modifier = Modifier.testTag("stats_range_${r.name.lowercase()}")
                            )
                        }
                    }
                }

                // Haya Discipline Score Card (Optional, transparent, NOT faith)
                item {
                    HayaCard(borderColor = ext.goldAccent) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                HayaStatusBadge(label = "PRODUCTIVITY INDICATOR", tone = BadgeTone.GOLD)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text("Haya Discipline Score", style = MaterialTheme.typography.titleLarge)
                            }
                            OutlinedButton(onClick = { showScoreConfig = true }) {
                                Icon(Icons.Rounded.Tune, contentDescription = null)
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        if (phase3State.preferences.disciplineScoreEnabled) {
                            Text(
                                text = "${score.totalScore} / 100",
                                style = MaterialTheme.typography.displaySmall,
                                color = ext.goldAccent,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.testTag("stats_discipline_score")
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            ComponentBar("Focus Sessions (${phase3State.preferences.weightFocus}%)", score.focusComponent, MaterialTheme.colorScheme.primary)
                            ComponentBar("App Limits (${phase3State.preferences.weightLimits}%)", score.limitsComponent, ext.success)
                            ComponentBar("Qur'an Goal (${phase3State.preferences.weightQuran}%)", score.quranComponent, ext.goldAccent)
                            ComponentBar("Dhikr Goal (${phase3State.preferences.weightDhikr}%)", score.dhikrComponent, MaterialTheme.colorScheme.secondary)
                        } else {
                            Text(
                                text = "Discipline Score is currently disabled. Tap the tune icon to enable anytime.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        InfoHintBanner(score.explanation)
                    }
                }

                // Measured Device Statistics
                item {
                    HayaCard {
                        HayaStatusBadge(label = "MEASURED BY ANDROID", tone = BadgeTone.SUCCESS, icon = Icons.Rounded.Analytics)
                        Spacer(modifier = Modifier.height(8.dp))
                        if (!mainState.usageSummary.isGranted) {
                            Text(
                                text = "Usage Access is not granted, so device screen time is unavailable (never estimated or fabricated).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(onClick = onOpenUsageAccess, modifier = Modifier.height(48.dp)) {
                                Text("Grant Usage Access")
                            }
                        } else {
                            MetricRow("Today's Screen Time", mainState.usageSummary.formattedTotal)
                            MetricRow("Tracked Limited Apps (Today)", "${restrictedUsageMinutes}m")
                        }
                        MetricRow("Focus Sessions Completed (${range.label})", "${completedFocusSessions.size}")
                        MetricRow("Focus Time Protected (${range.label})", "${protectedMinutes}m")
                        MetricRow("Apps Currently Suspended", "${phase2State.activeSuspendedCount}")
                    }
                }

                // Manual Spiritual & Learning Logs
                item {
                    HayaCard {
                        HayaStatusBadge(label = "USER-LOGGED GOALS", tone = BadgeTone.GOLD)
                        Spacer(modifier = Modifier.height(8.dp))
                        MetricRow("Qur'an Pages Read (${range.label})", "$quranPagesInRange pages")
                        MetricRow("Qur'an Streak", "${phase3State.quranStreakDays} day(s)")
                        MetricRow("Dhikr Recorded (${range.label})", "$dhikrInRange count")
                    }
                }

                // 7-Day Qur'an Bar Chart (Native Compose Canvas)
                item {
                    val last7Dates = (6 downTo 0).map { LocalDate.now().minusDays(it.toLong()).toString() }
                    val logsMap = phase3State.readingLogs.associateBy { it.dateIso }
                    val values = last7Dates.map { logsMap[it]?.pagesRead ?: 0 }
                    HayaCard {
                        Text("Last 7 Days — Qur'an Pages (Manual)", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(10.dp))
                        SimpleBarChart(
                            values = values,
                            labels = last7Dates.map { it.takeLast(2) },
                            barColor = ext.goldAccent
                        )
                    }
                }

                // 7-Day Dhikr Bar Chart
                item {
                    val last7Dates = (6 downTo 0).map { LocalDate.now().minusDays(it.toLong()).toString() }
                    val grouped = phase3State.dhikrSessions.groupBy { it.dateIso }
                    val values = last7Dates.map { d -> grouped[d]?.sumOf { it.count } ?: 0 }
                    HayaCard {
                        Text("Last 7 Days — Dhikr Count (Saved)", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(10.dp))
                        SimpleBarChart(
                            values = values,
                            labels = last7Dates.map { it.takeLast(2) },
                            barColor = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun ComponentBar(label: String, percent: Int, color: Color) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodySmall)
            Text("$percent%", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
        }
        Spacer(modifier = Modifier.height(2.dp))
        LinearProgressIndicator(
            progress = { (percent / 100f).coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(6.dp),
            color = color
        )
    }
}

@Composable
private fun MetricRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun SimpleBarChart(values: List<Int>, labels: List<String>, barColor: Color) {
    val maxVal = (values.maxOrNull() ?: 1).coerceAtLeast(1)
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    Column {
        Canvas(modifier = Modifier.fillMaxWidth().height(120.dp)) {
            val count = values.size.coerceAtLeast(1)
            val gap = size.width * 0.04f
            val barWidth = (size.width - gap * (count + 1)) / count
            values.forEachIndexed { idx, v ->
                val x = gap + idx * (barWidth + gap)
                // Background track
                drawRoundRect(
                    color = trackColor,
                    topLeft = Offset(x, 0f),
                    size = Size(barWidth, size.height),
                    cornerRadius = CornerRadius(10f, 10f)
                )
                val barH = if (v > 0) (v.toFloat() / maxVal * size.height).coerceAtLeast(10f) else 0f
                if (barH > 0f) {
                    drawRoundRect(
                        color = barColor,
                        topLeft = Offset(x, size.height - barH),
                        size = Size(barWidth, barH),
                        cornerRadius = CornerRadius(10f, 10f)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            labels.zip(values).forEach { (lbl, v) ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(v.toString(), style = MaterialTheme.typography.labelSmall)
                    Text(lbl, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun DisciplineConfigDialog(
    enabled: Boolean,
    wFocus: Int,
    wLimits: Int,
    wQuran: Int,
    wDhikr: Int,
    onDismiss: () -> Unit,
    onSave: (Boolean, Int, Int, Int, Int) -> Unit
) {
    var isEnabled by remember { mutableStateOf(enabled) }
    var focus by remember { mutableFloatStateOf(wFocus.toFloat()) }
    var limits by remember { mutableFloatStateOf(wLimits.toFloat()) }
    var quran by remember { mutableFloatStateOf(wQuran.toFloat()) }
    var dhikr by remember { mutableFloatStateOf(wDhikr.toFloat()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Discipline Score Settings") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Show Discipline Score")
                    Switch(checked = isEnabled, onCheckedChange = { isEnabled = it })
                }
                Text("Focus weight: ${focus.toInt()}", style = MaterialTheme.typography.labelSmall)
                Slider(value = focus, onValueChange = { focus = it }, valueRange = 0f..100f)
                Text("Limits weight: ${limits.toInt()}", style = MaterialTheme.typography.labelSmall)
                Slider(value = limits, onValueChange = { limits = it }, valueRange = 0f..100f)
                Text("Qur'an weight: ${quran.toInt()}", style = MaterialTheme.typography.labelSmall)
                Slider(value = quran, onValueChange = { quran = it }, valueRange = 0f..100f)
                Text("Dhikr weight: ${dhikr.toInt()}", style = MaterialTheme.typography.labelSmall)
                Slider(value = dhikr, onValueChange = { dhikr = it }, valueRange = 0f..100f)
            }
        },
        confirmButton = {
            Button(onClick = { onSave(isEnabled, focus.toInt(), limits.toInt(), quran.toInt(), dhikr.toInt()) }) {
                Text("Save")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
