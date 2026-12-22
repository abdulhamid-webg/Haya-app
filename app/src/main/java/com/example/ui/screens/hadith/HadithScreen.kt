package com.example.ui.screens.hadith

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.HadithEntryEntity
import com.example.ui.components.BadgeTone
import com.example.ui.components.HayaCard
import com.example.ui.components.HayaStatusBadge
import com.example.ui.components.HayaTopBar
import com.example.ui.theme.HayaThemeTokens
import com.example.ui.theme.NotoNaskhArabicFontFamily
import com.example.ui.viewmodel.Phase3UiState

@Composable
fun HadithScreen(
    uiState: Phase3UiState,
    onToggleFavorite: (HadithEntryEntity) -> Unit,
    onToggleOffline: (HadithEntryEntity) -> Unit,
    onBack: () -> Unit
) {
    val ext = HayaThemeTokens.extended
    var filterFavorites by remember { mutableStateOf(false) }
    var selectedCollection by remember { mutableStateOf<String?>(null) }

    val collections = remember(uiState.hadiths) {
        uiState.hadiths.map { it.collection }.distinct().sorted()
    }
    val filtered = remember(uiState.hadiths, filterFavorites, selectedCollection) {
        uiState.hadiths.filter { h ->
            (!filterFavorites || h.isFavorite) &&
                (selectedCollection == null || h.collection == selectedCollection)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Box(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(modifier = Modifier.fillMaxSize().widthIn(max = 720.dp)) {
                HayaTopBar(
                    title = "Authentic Hadith",
                    subtitle = "Verified narrations with collection, reference & grading",
                    onBack = onBack
                )

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    uiState.dailyHadith?.let { daily ->
                        item {
                            HayaCard(borderColor = ext.goldAccent) {
                                HayaStatusBadge(label = "DAILY HADITH", tone = BadgeTone.GOLD, icon = Icons.Rounded.Bookmark)
                                Spacer(modifier = Modifier.height(8.dp))
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                    Text(
                                        text = daily.arabicText,
                                        fontFamily = NotoNaskhArabicFontFamily,
                                        fontSize = 22.sp,
                                        lineHeight = 38.sp,
                                        textAlign = TextAlign.Right,
                                        color = ext.goldAccent,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(daily.englishTranslation, style = MaterialTheme.typography.bodyMedium)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "${daily.collection} · ${daily.reference} · ${daily.grading}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            item {
                                FilterChip(
                                    selected = !filterFavorites && selectedCollection == null,
                                    onClick = { filterFavorites = false; selectedCollection = null },
                                    label = { Text("All") }
                                )
                            }
                            item {
                                FilterChip(
                                    selected = filterFavorites,
                                    onClick = { filterFavorites = !filterFavorites },
                                    label = { Text("Favourites") }
                                )
                            }
                            items(collections) { col ->
                                FilterChip(
                                    selected = selectedCollection == col,
                                    onClick = { selectedCollection = if (selectedCollection == col) null else col },
                                    label = { Text(col) }
                                )
                            }
                        }
                    }

                    items(filtered, key = { it.id }) { h ->
                        HayaCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                HayaStatusBadge(label = h.topic, tone = BadgeTone.SUCCESS)
                                Row {
                                    IconButton(onClick = { onToggleOffline(h) }) {
                                        Icon(
                                            Icons.Rounded.OfflinePin,
                                            contentDescription = "Save offline",
                                            tint = if (h.isSavedOffline) ext.success else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { onToggleFavorite(h) }) {
                                        Icon(
                                            if (h.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                            contentDescription = "Favourite Hadith",
                                            tint = if (h.isFavorite) ext.goldAccent else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                Text(
                                    text = h.arabicText,
                                    fontFamily = NotoNaskhArabicFontFamily,
                                    fontSize = 21.sp,
                                    lineHeight = 36.sp,
                                    textAlign = TextAlign.Right,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(h.englishTranslation, style = MaterialTheme.typography.bodyMedium)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "${h.collection} · ${h.reference}",
                                style = MaterialTheme.typography.labelMedium,
                                color = ext.goldAccent
                            )
                            Text(
                                text = "Grading: ${h.grading}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }
        }
    }
}
