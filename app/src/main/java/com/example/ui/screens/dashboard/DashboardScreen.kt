package com.example.ui.screens.dashboard

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.DisciplineScoreCalculator
import com.example.ui.components.BadgeTone
import com.example.ui.components.HayaCard
import com.example.ui.components.HayaEmblem
import com.example.ui.components.HayaStatusBadge
import com.example.ui.components.IslamicGoldDivider
import com.example.ui.screens.focus.formatCountdown
import com.example.ui.theme.HayaThemeTokens
import com.example.ui.theme.NotoNaskhArabicFontFamily
import com.example.ui.viewmodel.MainUiState
import com.example.ui.viewmodel.Phase3UiState

@Composable
fun DashboardScreen(
    uiState: MainUiState,
    phase3State: Phase3UiState,
    activeFocusLabel: String?,
    deviceOwnerActive: Boolean,
    suspendedCount: Int,
    scheduleCount: Int,
    completedFocusMinutesToday: Int,
    limitsOkRatio: Float,
    onOpenUsageAccess: () -> Unit,
    onOpenApps: () -> Unit,
    onOpenShizukuStatus: () -> Unit,
    onOpenFocusMode: () -> Unit,
    onOpenAppLimits: () -> Unit,
    onOpenAppManager: () -> Unit,
    onOpenSchedules: () -> Unit,
    onOpenDeviceOwner: () -> Unit,
    onOpenSalahTimes: () -> Unit,
    onOpenQuran: () -> Unit,
    onOpenDhikr: () -> Unit,
    onOpenHadith: () -> Unit,
    onOpenDetox: () -> Unit,
    onOpenReminders: () -> Unit,
    contentPadding: PaddingValues = PaddingValues()
) {
    val ext = HayaThemeTokens.extended
    val salah = phase3State.salahSchedule
    val score = DisciplineScoreCalculator.calculate(
        prefs = phase3State.preferences,
        focusMinutesCompletedToday = completedFocusMinutesToday,
        limitsWithinBudgetRatio = limitsOkRatio,
        quranPagesToday = phase3State.todayQuranPages,
        dhikrCountToday = phase3State.todayDhikrCount
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Islamic Hero Banner
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.primary,
                    shadowElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Image(
                            painter = painterResource(id = R.drawable.img_haya_hero_bg),
                            contentDescription = stringResource(id = R.string.cd_hero_background),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.matchParentSize()
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color(0xCC062A1F),
                                            Color(0xE6084935)
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    HayaEmblem(size = 38.dp, primaryColor = ext.goldAccent)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = "Haya · حياء",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = Color.White,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = salah.hijriDateLabel.ifBlank { salah.gregorianDateLabel },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ext.goldAccent
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color(0x33FFFFFF),
                                    modifier = Modifier.clickable {
                                        if (deviceOwnerActive) onOpenDeviceOwner() else onOpenShizukuStatus()
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Rounded.Shield,
                                            contentDescription = null,
                                            tint = ext.goldAccent,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = if (deviceOwnerActive) "Device Owner" else "Shizuku",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                Text(
                                    text = stringResource(id = R.string.greeting_salam),
                                    fontFamily = NotoNaskhArabicFontFamily,
                                    fontSize = 30.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ext.goldAccent,
                                    modifier = Modifier.fillMaxWidth(),
                                    textAlign = TextAlign.Right
                                )
                            }
                            Text(
                                text = salah.gregorianDateLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }

            // Next Salah Card
            item {
                HayaCard(
                    borderColor = ext.goldAccent,
                    onClick = onOpenSalahTimes,
                    modifier = Modifier.testTag("dashboard_salah_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            HayaStatusBadge(label = "NEXT SALAH", tone = BadgeTone.GOLD, icon = Icons.Rounded.Schedule)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "${salah.nextPrayer?.name?.displayName ?: "—"} · ${salah.nextPrayer?.formattedTime ?: ""}",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "In ${formatCountdown(salah.countdownMillis)} · ${salah.locationLabel}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = salah.nextPrayer?.name?.arabicName ?: "",
                            fontFamily = NotoNaskhArabicFontFamily,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold,
                            color = ext.goldAccent
                        )
                    }
                }
            }

            // Quick Islamic & Detox Grid
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickTile(Icons.Rounded.Schedule, "Salah Times", "Prayer rules", Modifier.weight(1f), "quick_salah", onOpenSalahTimes)
                    QuickTile(Icons.Rounded.Fingerprint, "Dhikr", "${phase3State.todayDhikrCount} today", Modifier.weight(1f), "quick_dhikr", onOpenDhikr)
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickTile(Icons.Rounded.Book, "Hadith", "Authentic", Modifier.weight(1f), "quick_hadith", onOpenHadith)
                    QuickTile(Icons.Rounded.Bedtime, "Detox", "Step away", Modifier.weight(1f), "quick_detox", onOpenDetox)
                }
            }

            // Screen Time & Blocked Apps Summary
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HayaCard(
                        onClick = onOpenUsageAccess,
                        modifier = Modifier.weight(1f).testTag("dashboard_screen_time_card")
                    ) {
                        Icon(Icons.Rounded.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("Screen Time", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = if (uiState.usageSummary.isGranted) uiState.usageSummary.formattedTotal else "Grant Access",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    HayaCard(
                        onClick = onOpenAppManager,
                        modifier = Modifier.weight(1f).testTag("dashboard_blocked_card")
                    ) {
                        Icon(Icons.Rounded.Block, contentDescription = null, tint = ext.goldAccent)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("Blocked Apps", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = "$suspendedCount app(s)",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Active Focus Session Card
            item {
                HayaCard(
                    onClick = onOpenFocusMode,
                    borderColor = if (activeFocusLabel != null) ext.success else MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.testTag("dashboard_focus_card")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.SelfImprovement, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Focus Session", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = activeFocusLabel ?: "No active session · $scheduleCount schedule(s) enabled",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        HayaStatusBadge(
                            label = if (activeFocusLabel != null) "ACTIVE" else "START",
                            tone = if (activeFocusLabel != null) BadgeTone.SUCCESS else BadgeTone.GOLD
                        )
                    }
                }
            }

            // Daily Qur'an Goal Card
            item {
                val goal = phase3State.preferences.dailyQuranGoalPages.coerceAtLeast(1)
                val today = phase3State.todayQuranPages
                HayaCard(onClick = onOpenQuran, modifier = Modifier.testTag("dashboard_quran_card")) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.MenuBook, contentDescription = null, tint = ext.goldAccent)
                            Text("Daily Qur'an Goal", style = MaterialTheme.typography.titleMedium)
                        }
                        Text("$today / $goal p", style = MaterialTheme.typography.titleSmall, color = ext.goldAccent)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { (today.toFloat() / goal).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(7.dp),
                        color = ext.goldAccent
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${phase3State.quranRemainingPages} page(s) remaining · ${phase3State.quranStreakDays}-day streak",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Daily Discipline Progress (optional productivity indicator)
            if (phase3State.preferences.disciplineScoreEnabled) {
                item {
                    HayaCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Daily Discipline Progress", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "Productivity indicator only (not a measure of faith)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "${score.totalScore}/100",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { score.totalScore / 100f },
                            modifier = Modifier.fillMaxWidth().height(7.dp),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Islamic Reminder of the Day
            phase3State.dailyReminder?.let { rem ->
                item {
                    HayaCard(
                        borderColor = ext.goldAccent.copy(alpha = 0.7f),
                        onClick = onOpenReminders,
                        modifier = Modifier.testTag("dashboard_reminder_card")
                    ) {
                        HayaStatusBadge(label = "REMINDER OF THE DAY", tone = BadgeTone.GOLD, icon = Icons.Rounded.AutoAwesome)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(rem.title, style = MaterialTheme.typography.titleMedium)
                        if (rem.arabicQuote.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                Text(
                                    text = rem.arabicQuote,
                                    fontFamily = NotoNaskhArabicFontFamily,
                                    fontSize = 20.sp,
                                    textAlign = TextAlign.Right,
                                    color = ext.goldAccent,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(rem.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (rem.sourceCitation.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            IslamicGoldDivider()
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(rem.sourceCitation, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }

            // Subtle Creator Attribution Footer
            item {
                Text(
                    text = stringResource(id = R.string.creator_attribution),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun QuickTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier,
    tag: String,
    onClick: () -> Unit
) {
    HayaCard(onClick = onClick, modifier = modifier.testTag(tag)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
