package com.example.ui.screens.reminders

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
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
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
import com.example.data.local.IslamicReminderEntity
import com.example.domain.model.ReminderCategory
import com.example.integration.enforcement.ScheduleEvaluator
import com.example.ui.components.BadgeTone
import com.example.ui.components.HayaCard
import com.example.ui.components.HayaStatusBadge
import com.example.ui.components.HayaTopBar
import com.example.ui.theme.HayaThemeTokens
import com.example.ui.theme.NotoNaskhArabicFontFamily
import com.example.ui.viewmodel.Phase3UiState

@Composable
fun RemindersScreen(
    uiState: Phase3UiState,
    onToggleEnabled: (IslamicReminderEntity) -> Unit,
    onToggleFavorite: (IslamicReminderEntity) -> Unit,
    onBack: () -> Unit
) {
    val ext = HayaThemeTokens.extended
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    var onlyFavorites by remember { mutableStateOf(false) }

    val filtered = remember(uiState.reminders, selectedCategory, onlyFavorites) {
        uiState.reminders.filter { r ->
            (selectedCategory == null || r.category == selectedCategory) &&
                (!onlyFavorites || r.isFavorite)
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
                    title = "Islamic Reminders",
                    subtitle = "Daily gentle reflections grounded in reliable sources",
                    onBack = onBack
                )

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            item {
                                FilterChip(
                                    selected = selectedCategory == null && !onlyFavorites,
                                    onClick = { selectedCategory = null; onlyFavorites = false },
                                    label = { Text("All") }
                                )
                            }
                            item {
                                FilterChip(
                                    selected = onlyFavorites,
                                    onClick = { onlyFavorites = !onlyFavorites },
                                    label = { Text("Favourites") }
                                )
                            }
                            items(ReminderCategory.entries) { cat ->
                                FilterChip(
                                    selected = selectedCategory == cat.name,
                                    onClick = { selectedCategory = if (selectedCategory == cat.name) null else cat.name },
                                    label = { Text(cat.label) }
                                )
                            }
                        }
                    }

                    items(filtered, key = { it.id }) { rem ->
                        val catLabel = ReminderCategory.entries.firstOrNull { it.name == rem.category }?.label
                            ?: rem.category
                        HayaCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                HayaStatusBadge(label = catLabel, tone = BadgeTone.GOLD)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = ScheduleEvaluator.formatMinuteOfDay(rem.reminderMinuteOfDay),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    IconButton(onClick = { onToggleFavorite(rem) }) {
                                        Icon(
                                            if (rem.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                            contentDescription = "Favourite reminder",
                                            tint = if (rem.isFavorite) ext.goldAccent else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = rem.isEnabled,
                                        onCheckedChange = { onToggleEnabled(rem) }
                                    )
                                }
                            }
                            Text(rem.title, style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(6.dp))
                            if (rem.arabicQuote.isNotBlank()) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                    Text(
                                        text = rem.arabicQuote,
                                        fontFamily = NotoNaskhArabicFontFamily,
                                        fontSize = 20.sp,
                                        color = ext.goldAccent,
                                        textAlign = TextAlign.Right,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                            }
                            Text(rem.body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (rem.sourceCitation.isNotBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Source: ${rem.sourceCitation}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }
        }
    }
}
