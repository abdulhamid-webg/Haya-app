package com.example.ui.screens.quran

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.integration.islamic.QuranApiClient
import com.example.ui.components.BadgeTone
import com.example.ui.components.HayaCard
import com.example.ui.components.HayaStatusBadge
import com.example.ui.components.HayaTopBar
import com.example.ui.theme.HayaThemeTokens
import com.example.ui.theme.NotoNaskhArabicFontFamily
import com.example.ui.viewmodel.Phase3UiState

@Composable
fun QuranScreen(
    uiState: Phase3UiState,
    onRefreshSurahs: () -> Unit,
    onDownloadSurah: (Int, String) -> Unit,
    onOpenSurah: (Int) -> Unit,
    onSetDailyGoal: (Int) -> Unit,
    onLogPagesToday: (Int) -> Unit,
    onDeleteBookmark: (Long) -> Unit,
    contentPadding: PaddingValues = PaddingValues()
) {
    val ext = HayaThemeTokens.extended
    var searchQuery by remember { mutableStateOf("") }
    var selectedJuz by remember { mutableStateOf<Int?>(null) }
    var showBookmarks by remember { mutableStateOf(false) }
    var showCustomGoalDialog by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.surahs.isEmpty()) {
        if (uiState.surahs.isEmpty() && !uiState.isLoadingQuran) {
            onRefreshSurahs()
        }
    }

    if (showCustomGoalDialog) {
        var customPages by remember { mutableStateOf(uiState.preferences.dailyQuranGoalPages.toString()) }
        AlertDialog(
            onDismissRequest = { showCustomGoalDialog = false },
            title = { Text("Custom Daily Qur'an Goal") },
            text = {
                OutlinedTextField(
                    value = customPages,
                    onValueChange = { customPages = it.filter(Char::isDigit) },
                    label = { Text("Pages per day") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    val p = (customPages.toIntOrNull() ?: 2).coerceIn(1, 50)
                    onSetDailyGoal(p)
                    showCustomGoalDialog = false
                }) { Text("Save Goal") }
            },
            dismissButton = { TextButton(onClick = { showCustomGoalDialog = false }) { Text("Cancel") } }
        )
    }

    val filteredSurahs = remember(uiState.surahs, searchQuery, selectedJuz) {
        uiState.surahs.filter { s ->
            val matchesQuery = searchQuery.isBlank() ||
                s.englishName.contains(searchQuery, ignoreCase = true) ||
                s.arabicName.contains(searchQuery) ||
                s.number.toString() == searchQuery.trim()
            val matchesJuz = selectedJuz == null || s.juzStart == selectedJuz
            matchesQuery && matchesJuz
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
        ) {
            HayaTopBar(
                title = "Noble Qur'an",
                subtitle = QuranApiClient.SOURCE_ATTRIBUTION
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Daily Qur'an Goal Card
                item {
                    val goal = uiState.preferences.dailyQuranGoalPages.coerceAtLeast(1)
                    val todayPages = uiState.todayQuranPages
                    val progress = (todayPages.toFloat() / goal).coerceIn(0f, 1f)
                    HayaCard(borderColor = ext.goldAccent) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Daily Qur'an Goal", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "$todayPages / $goal pages · ${uiState.quranRemainingPages} left · ${uiState.quranStreakDays}-day streak",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            HayaStatusBadge(
                                label = if (todayPages >= goal) "GOAL MET" else "${(progress * 100).toInt()}%",
                                tone = if (todayPages >= goal) BadgeTone.SUCCESS else BadgeTone.GOLD
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth().height(8.dp),
                            color = ext.goldAccent
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(listOf(1, 2, 5, 10)) { pages ->
                                FilterChip(
                                    selected = uiState.preferences.dailyQuranGoalPages == pages,
                                    onClick = { onSetDailyGoal(pages) },
                                    label = { Text("${pages}p") }
                                )
                            }
                            item {
                                FilterChip(
                                    selected = uiState.preferences.dailyQuranGoalPages !in listOf(1, 2, 5, 10),
                                    onClick = { showCustomGoalDialog = true },
                                    label = { Text("Custom") }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onLogPagesToday(1) },
                                modifier = Modifier.weight(1f).height(48.dp).testTag("quran_log_1_page_btn")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Log +1 Page")
                            }
                            OutlinedButton(
                                onClick = { onOpenSurah(uiState.preferences.lastQuranSurah) },
                                modifier = Modifier.weight(1f).height(48.dp).testTag("quran_continue_last_btn")
                            ) {
                                Icon(Icons.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Resume S${uiState.preferences.lastQuranSurah}")
                            }
                        }
                    }
                }

                // Weekly Reading Summary
                item {
                    val last7 = uiState.readingLogs.take(7)
                    val totalWeekPages = last7.sumOf { it.pagesRead }
                    HayaCard {
                        Text(
                            text = "Weekly Reading Summary (manual logs): $totalWeekPages page(s)",
                            style = MaterialTheme.typography.titleSmall
                        )
                        if (last7.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = last7.joinToString(" · ") { "${it.dateIso.takeLast(5)}: ${it.pagesRead}p" },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Search, Juz Filter & Bookmarks toggle
                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search Surah name or number…") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("quran_search_input")
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item {
                            FilterChip(
                                selected = !showBookmarks && selectedJuz == null,
                                onClick = { showBookmarks = false; selectedJuz = null },
                                label = { Text("All Surahs") }
                            )
                        }
                        item {
                            FilterChip(
                                selected = showBookmarks,
                                onClick = { showBookmarks = !showBookmarks },
                                leadingIcon = { Icon(Icons.Rounded.Bookmark, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                label = { Text("Bookmarks (${uiState.bookmarks.size})") }
                            )
                        }
                        items((1..30).toList()) { juz ->
                            FilterChip(
                                selected = !showBookmarks && selectedJuz == juz,
                                onClick = {
                                    showBookmarks = false
                                    selectedJuz = if (selectedJuz == juz) null else juz
                                },
                                label = { Text("Juz $juz") }
                            )
                        }
                    }
                }

                if (showBookmarks) {
                    if (uiState.bookmarks.isEmpty()) {
                        item {
                            HayaCard {
                                Text("No bookmarks yet. Open any Surah to bookmark an ayah.", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    } else {
                        items(uiState.bookmarks, key = { it.id }) { bm ->
                            HayaCard(onClick = { onOpenSurah(bm.surahNumber) }) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${bm.surahEnglishName} (${bm.surahNumber}:${bm.ayahNumber})", style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = "Page ${bm.pageNumber}" + if (bm.note.isNotBlank()) " · ${bm.note}" else "",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = bm.surahArabicName,
                                        fontFamily = NotoNaskhArabicFontFamily,
                                        fontSize = 20.sp,
                                        color = ext.goldAccent
                                    )
                                    IconButton(onClick = { onDeleteBookmark(bm.id) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Remove bookmark")
                                    }
                                }
                            }
                        }
                    }
                } else {
                    if (uiState.surahs.isEmpty()) {
                        item {
                            HayaCard {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    if (uiState.isLoadingQuran) {
                                        CircularProgressIndicator()
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text("Fetching verified Surah index from AlQuran Cloud…")
                                    } else {
                                        Text(
                                            text = "Connect to the internet once to sync the verified Uthmani Surah index and download Surahs for offline reading.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Button(
                                            onClick = onRefreshSurahs,
                                            modifier = Modifier.height(48.dp)
                                        ) {
                                            Icon(Icons.Rounded.Refresh, contentDescription = null)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("Sync Surah Index")
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        items(filteredSurahs, key = { it.number }) { surah ->
                            HayaCard(onClick = { onOpenSurah(surah.number) }) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${surah.number}. ${surah.englishName}",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "${surah.revelationType} · ${surah.numberOfAyahs} ayahs · Juz ${surah.juzStart}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = surah.arabicName,
                                        fontFamily = NotoNaskhArabicFontFamily,
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = ext.goldAccent
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    if (surah.isDownloaded) {
                                        Icon(
                                            Icons.Rounded.OfflinePin,
                                            contentDescription = "Saved offline",
                                            tint = ext.success,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    } else {
                                        IconButton(onClick = { onDownloadSurah(surah.number, surah.englishName) }) {
                                            Icon(
                                                Icons.Rounded.CloudDownload,
                                                contentDescription = "Download ${surah.englishName} for offline reading",
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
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
