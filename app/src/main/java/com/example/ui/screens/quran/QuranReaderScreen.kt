package com.example.ui.screens.quran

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.QuranAyahCacheEntity
import com.example.data.local.QuranSurahCacheEntity
import com.example.integration.islamic.QuranApiClient
import com.example.ui.components.HayaCard
import com.example.ui.components.HayaTopBar
import com.example.ui.theme.HayaThemeTokens
import com.example.ui.theme.NotoNaskhArabicFontFamily
import kotlinx.coroutines.flow.Flow

@Composable
fun QuranReaderScreen(
    surah: QuranSurahCacheEntity?,
    surahNumber: Int,
    ayahsFlow: Flow<List<QuranAyahCacheEntity>>,
    arabicFontScaleSp: Int,
    isLoading: Boolean,
    onDownload: (Int, String) -> Unit,
    onBookmark: (QuranSurahCacheEntity, QuranAyahCacheEntity) -> Unit,
    onSaveLastPosition: (Int, Int, Int) -> Unit,
    onBack: () -> Unit
) {
    val ext = HayaThemeTokens.extended
    val ayahs by ayahsFlow.collectAsStateWithLifecycle(initialValue = emptyList())

    LaunchedEffect(surahNumber, ayahs.isEmpty()) {
        if (ayahs.isEmpty() && !isLoading) {
            onDownload(surahNumber, surah?.englishName ?: "Surah $surahNumber")
        }
    }

    LaunchedEffect(ayahs.firstOrNull()) {
        val first = ayahs.firstOrNull()
        if (first != null) {
            onSaveLastPosition(surahNumber, first.numberInSurah, first.page)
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
                    .widthIn(max = 720.dp)
            ) {
                HayaTopBar(
                    title = surah?.let { "${it.number}. ${it.englishName}" } ?: "Surah $surahNumber",
                    subtitle = surah?.let { "${it.englishTranslation} · ${QuranApiClient.SOURCE_ATTRIBUTION}" }
                        ?: QuranApiClient.SOURCE_ATTRIBUTION,
                    onBack = onBack
                )

                if (ayahs.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            if (isLoading) {
                                CircularProgressIndicator()
                                Spacer(modifier = Modifier.height(10.dp))
                                Text("Downloading verified Uthmani Arabic text…")
                            } else {
                                Text(
                                    text = "This Surah is not cached offline yet. Connect to download verified Uthmani Arabic text from AlQuran Cloud.",
                                    textAlign = TextAlign.Center,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Button(onClick = { onDownload(surahNumber, surah?.englishName ?: "Surah $surahNumber") }) {
                                    Icon(Icons.Rounded.CloudDownload, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Download Surah")
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (surah != null) {
                            item {
                                HayaCard(borderColor = ext.goldAccent) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = surah.arabicName,
                                            fontFamily = NotoNaskhArabicFontFamily,
                                            fontSize = 32.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = ext.goldAccent
                                        )
                                        Text(
                                            text = "${surah.revelationType} · ${surah.numberOfAyahs} Ayahs · Source: Tanzil Uthmani",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        items(ayahs, key = { it.numberInSurah }) { ayah ->
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Ayah ${ayah.numberInSurah} · Juz ${ayah.juz} · Page ${ayah.page}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (surah != null) {
                                        IconButton(onClick = {
                                            onBookmark(surah, ayah)
                                            onSaveLastPosition(surah.number, ayah.numberInSurah, ayah.page)
                                        }) {
                                            Icon(
                                                Icons.Rounded.BookmarkAdd,
                                                contentDescription = "Bookmark Ayah ${ayah.numberInSurah}",
                                                tint = ext.goldAccent
                                            )
                                        }
                                    }
                                }
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                    Text(
                                        text = "${ayah.arabicText} ﴿${ayah.numberInSurah}﴾",
                                        fontFamily = NotoNaskhArabicFontFamily,
                                        fontSize = arabicFontScaleSp.sp,
                                        lineHeight = (arabicFontScaleSp * 1.85).sp,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        textAlign = TextAlign.Right,
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                                    )
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                            }
                        }
                        item { Spacer(modifier = Modifier.height(20.dp)) }
                    }
                }
            }
        }
    }
}
