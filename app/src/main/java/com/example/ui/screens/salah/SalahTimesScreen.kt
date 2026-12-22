package com.example.ui.screens.salah

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.EditLocationAlt
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.local.SalahFocusScheduleEntity
import com.example.data.preferences.AsrMadhabPref
import com.example.data.preferences.PrayerCalcMethodPref
import com.example.domain.model.InstalledAppInfo
import com.example.domain.model.SalahFocusAnchor
import com.example.ui.components.BadgeTone
import com.example.ui.components.HayaCard
import com.example.ui.components.HayaStatusBadge
import com.example.ui.components.HayaTopBar
import com.example.ui.screens.focus.formatCountdown
import com.example.ui.theme.HayaThemeTokens
import com.example.ui.theme.NotoNaskhArabicFontFamily
import com.example.ui.viewmodel.Phase3UiState

@Composable
fun SalahTimesScreen(
    uiState: Phase3UiState,
    installedApps: List<InstalledAppInfo>,
    onUpdateLocation: (Double, Double, String) -> Unit,
    onUpdateCalculation: (PrayerCalcMethodPref, AsrMadhabPref, Int) -> Unit,
    onToggleAutoScheduling: (Boolean) -> Unit,
    onSaveSalahSchedule: (SalahFocusScheduleEntity) -> Unit,
    onToggleSalahSchedule: (Long, Boolean) -> Unit,
    onDeleteSalahSchedule: (Long) -> Unit,
    onShowBanner: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val ext = HayaThemeTokens.extended
    val salah = uiState.salahSchedule

    var showLocationDialog by remember { mutableStateOf(false) }
    var showMethodDialog by remember { mutableStateOf(false) }
    var showAddScheduleDialog by remember { mutableStateOf(false) }

    val locationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            val loc = readLastKnownLocation(context)
            if (loc != null) {
                onUpdateLocation(loc.first, loc.second, "Device GPS (${String.format("%.2f, %.2f", loc.first, loc.second)})")
            } else {
                onShowBanner("Location permission granted, but no cached location fix is available. Enter coordinates manually.")
            }
        } else {
            onShowBanner("Location permission denied. You can configure your city/coordinates manually anytime.")
        }
    }

    if (showLocationDialog) {
        ManualLocationDialog(
            currentLabel = uiState.preferences.locationLabel,
            currentLat = uiState.preferences.latitude,
            currentLon = uiState.preferences.longitude,
            onDismiss = { showLocationDialog = false },
            onSave = { lat, lon, label ->
                showLocationDialog = false
                onUpdateLocation(lat, lon, label)
            }
        )
    }

    if (showMethodDialog) {
        CalcMethodDialog(
            currentMethod = uiState.preferences.prayerCalcMethod,
            currentAsr = uiState.preferences.asrMethod,
            currentHijriAdj = uiState.preferences.hijriAdjustmentDays,
            onDismiss = { showMethodDialog = false },
            onSave = { method, asr, adj ->
                showMethodDialog = false
                onUpdateCalculation(method, asr, adj)
            }
        )
    }

    if (showAddScheduleDialog) {
        AddSalahScheduleDialog(
            installedApps = installedApps,
            onDismiss = { showAddScheduleDialog = false },
            onSave = { entity ->
                showAddScheduleDialog = false
                onSaveSalahSchedule(entity)
            }
        )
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
                    title = "Salah Times",
                    subtitle = salah.hijriDateLabel.ifBlank { "Offline astronomical calculation" },
                    onBack = onBack
                )

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Next Prayer Countdown Hero
                    item {
                        HayaCard(borderColor = ext.goldAccent) {
                            HayaStatusBadge(label = "NEXT SALAH", tone = BadgeTone.GOLD, icon = Icons.Rounded.Schedule)
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = salah.nextPrayer?.name?.displayName ?: "Calculating…",
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = salah.nextPrayer?.formattedTime ?: "",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = ext.goldAccent
                                    )
                                }
                                Text(
                                    text = salah.nextPrayer?.name?.arabicName ?: "",
                                    fontFamily = NotoNaskhArabicFontFamily,
                                    fontSize = 30.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ext.goldAccent
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "In ${formatCountdown(salah.countdownMillis)}",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.testTag("salah_next_countdown")
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${salah.gregorianDateLabel} · ${salah.hijriDateLabel}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Daily Timetable
                    item {
                        HayaCard {
                            Text("Daily Prayer Timetable", style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${salah.locationLabel} · ${salah.calculationMethodLabel} · ${salah.asrMethodLabel}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            salah.prayers.forEachIndexed { idx, entry ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = entry.name.displayName,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (entry.isNext) ext.goldAccent else MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = entry.name.arabicName,
                                            fontFamily = NotoNaskhArabicFontFamily,
                                            fontSize = 18.sp,
                                            color = if (entry.isNext) ext.goldAccent else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (entry.isNext) {
                                            HayaStatusBadge(label = "Next", tone = BadgeTone.GOLD)
                                        }
                                    }
                                    Text(
                                        text = entry.formattedTime,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (entry.isNext) ext.goldAccent else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                if (idx < salah.prayers.lastIndex) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                }
                            }
                        }
                    }

                    // Location & Calculation Method Controls
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val hasFine = ContextCompat.checkSelfPermission(
                                        context, Manifest.permission.ACCESS_FINE_LOCATION
                                    ) == PackageManager.PERMISSION_GRANTED
                                    val hasCoarse = ContextCompat.checkSelfPermission(
                                        context, Manifest.permission.ACCESS_COARSE_LOCATION
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (hasFine || hasCoarse) {
                                        val loc = readLastKnownLocation(context)
                                        if (loc != null) {
                                            onUpdateLocation(loc.first, loc.second, "Device GPS (${String.format("%.2f, %.2f", loc.first, loc.second)})")
                                        } else {
                                            onShowBanner("No cached location fix available. Please enter coordinates manually.")
                                        }
                                    } else {
                                        locationLauncher.launch(
                                            arrayOf(
                                                Manifest.permission.ACCESS_COARSE_LOCATION,
                                                Manifest.permission.ACCESS_FINE_LOCATION
                                            )
                                        )
                                    }
                                },
                                modifier = Modifier.weight(1f).height(48.dp).testTag("salah_detect_location_btn")
                            ) {
                                Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Auto-Detect")
                            }
                            OutlinedButton(
                                onClick = { showLocationDialog = true },
                                modifier = Modifier.weight(1f).height(48.dp).testTag("salah_manual_location_btn")
                            ) {
                                Icon(Icons.Rounded.EditLocationAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Manual City")
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { showMethodDialog = true },
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("salah_method_btn")
                        ) {
                            Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Calculation Method, Asr & Hijri Adjustment")
                        }
                    }

                    // Salah-Based Focus Automation Section
                    item {
                        HayaCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Salah-Based Focus Automation", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = "Automatically restrict selected apps around prayer windows.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = uiState.preferences.autoSalahSchedulingEnabled,
                                    onCheckedChange = onToggleAutoScheduling,
                                    modifier = Modifier.testTag("salah_auto_switch")
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Button(
                                onClick = { showAddScheduleDialog = true },
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("salah_add_schedule_btn")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Create Prayer-Window Focus Rule")
                            }
                        }
                    }

                    items(uiState.salahFocusSchedules, key = { it.id }) { sched ->
                        val anchor = SalahFocusAnchor.entries.firstOrNull { it.name == sched.anchorType }
                        val pkgCount = sched.targetPackagesCsv.split(",").count { it.isNotBlank() }
                        HayaCard(
                            borderColor = if (sched.isCurrentlyActive) ext.success else MaterialTheme.colorScheme.outlineVariant
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(sched.title, style = MaterialTheme.typography.titleSmall)
                                        if (sched.isCurrentlyActive) {
                                            HayaStatusBadge(label = "ACTIVE", tone = BadgeTone.SUCCESS)
                                        }
                                    }
                                    Text(
                                        text = "${anchor?.displayName ?: sched.anchorType} · ${sched.durationMinutes}m · $pkgCount app(s)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = sched.isEnabled,
                                    onCheckedChange = { onToggleSalahSchedule(sched.id, it) }
                                )
                                IconButton(onClick = { onDeleteSalahSchedule(sched.id) }) {
                                    Icon(
                                        Icons.Rounded.Delete,
                                        contentDescription = "Delete schedule ${sched.title}",
                                        tint = MaterialTheme.colorScheme.error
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

@SuppressLint("MissingPermission")
private fun readLastKnownLocation(context: Context): Pair<Double, Double>? {
    return runCatching {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val providers = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        )
        providers.firstNotNullOfOrNull { p -> lm.getLastKnownLocation(p) }
            ?.let { it.latitude to it.longitude }
    }.getOrNull()
}

@Composable
private fun ManualLocationDialog(
    currentLabel: String,
    currentLat: Double,
    currentLon: Double,
    onDismiss: () -> Unit,
    onSave: (Double, Double, String) -> Unit
) {
    val presets = listOf(
        Triple("Makkah", 21.4225, 39.8262),
        Triple("Madinah", 24.4672, 39.6111),
        Triple("London", 51.5074, -0.1278),
        Triple("Istanbul", 41.0082, 28.9784),
        Triple("Kuala Lumpur", 3.1390, 101.6869),
        Triple("New York", 40.7128, -74.0060),
        Triple("Dubai", 25.2048, 55.2708),
        Triple("Cairo", 30.0444, 31.2357)
    )
    var label by remember { mutableStateOf(currentLabel) }
    var latText by remember { mutableStateOf(currentLat.toString()) }
    var lonText by remember { mutableStateOf(currentLon.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Configure Prayer Location") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(presets) { (city, lat, lon) ->
                        FilterChip(
                            selected = label == city,
                            onClick = {
                                label = city
                                latText = lat.toString()
                                lonText = lon.toString()
                            },
                            label = { Text(city) }
                        )
                    }
                }
                OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("Location Name") }, singleLine = true)
                OutlinedTextField(value = latText, onValueChange = { latText = it }, label = { Text("Latitude") }, singleLine = true)
                OutlinedTextField(value = lonText, onValueChange = { lonText = it }, label = { Text("Longitude") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(onClick = {
                val lat = latText.toDoubleOrNull() ?: currentLat
                val lon = lonText.toDoubleOrNull() ?: currentLon
                onSave(lat.coerceIn(-90.0, 90.0), lon.coerceIn(-180.0, 180.0), label.ifBlank { "Manual Location" })
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun CalcMethodDialog(
    currentMethod: PrayerCalcMethodPref,
    currentAsr: AsrMadhabPref,
    currentHijriAdj: Int,
    onDismiss: () -> Unit,
    onSave: (PrayerCalcMethodPref, AsrMadhabPref, Int) -> Unit
) {
    var method by remember { mutableStateOf(currentMethod) }
    var asr by remember { mutableStateOf(currentAsr) }
    var hijriAdj by remember { mutableStateOf(currentHijriAdj) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Prayer Calculation Settings") },
        text = {
            LazyColumn(
                modifier = Modifier.height(340.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                item { Text("Calculation Method", style = MaterialTheme.typography.titleSmall) }
                items(PrayerCalcMethodPref.entries) { item ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { method = item }.padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        androidx.compose.material3.RadioButton(selected = method == item, onClick = { method = item })
                        Text(item.label, style = MaterialTheme.typography.bodySmall)
                    }
                }
                item {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Asr Calculation", style = MaterialTheme.typography.titleSmall)
                }
                items(AsrMadhabPref.entries) { item ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { asr = item }.padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        androidx.compose.material3.RadioButton(selected = asr == item, onClick = { asr = item })
                        Text(item.label, style = MaterialTheme.typography.bodySmall)
                    }
                }
                item {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Hijri Date Adjustment (days)", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(-2, -1, 0, 1, 2).forEach { adj ->
                            FilterChip(
                                selected = hijriAdj == adj,
                                onClick = { hijriAdj = adj },
                                label = { Text(if (adj > 0) "+$adj" else adj.toString()) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = { Button(onClick = { onSave(method, asr, hijriAdj) }) { Text("Apply") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AddSalahScheduleDialog(
    installedApps: List<InstalledAppInfo>,
    onDismiss: () -> Unit,
    onSave: (SalahFocusScheduleEntity) -> Unit
) {
    val presetTemplates = listOf(
        "Study after Fajr" to SalahFocusAnchor.AFTER_FAJR,
        "Qur'an revision after Fajr" to SalahFocusAnchor.AFTER_FAJR,
        "Productivity before Dhuhr" to SalahFocusAnchor.BEFORE_DHUHR,
        "Reading after Asr" to SalahFocusAnchor.AFTER_ASR,
        "Digital detox after Isha" to SalahFocusAnchor.AFTER_ISHA
    )
    var title by remember { mutableStateOf("Study after Fajr") }
    var anchor by remember { mutableStateOf(SalahFocusAnchor.AFTER_FAJR) }
    var durationText by remember { mutableStateOf(anchor.defaultDurationMinutes.toString()) }
    var selectedPkgs by remember { mutableStateOf(setOf<String>()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Salah Focus Schedule") },
        text = {
            LazyColumn(
                modifier = Modifier.height(360.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Schedule Name") }, singleLine = true)
                }
                item {
                    Text("Quick Presets", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(presetTemplates) { (presetTitle, presetAnchor) ->
                            FilterChip(
                                selected = title == presetTitle,
                                onClick = {
                                    title = presetTitle
                                    anchor = presetAnchor
                                    durationText = presetAnchor.defaultDurationMinutes.toString()
                                },
                                label = { Text(presetTitle) }
                            )
                        }
                    }
                }
                item {
                    Text("Prayer Window Anchor", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(SalahFocusAnchor.entries) { a ->
                            FilterChip(
                                selected = anchor == a,
                                onClick = {
                                    anchor = a
                                    durationText = a.defaultDurationMinutes.toString()
                                },
                                label = { Text(a.displayName) }
                            )
                        }
                    }
                }
                item {
                    OutlinedTextField(
                        value = durationText,
                        onValueChange = { durationText = it.filter(Char::isDigit) },
                        label = { Text("Duration (minutes)") },
                        singleLine = true
                    )
                }
                item { Text("Apps to Restrict (${selectedPkgs.size})", style = MaterialTheme.typography.labelMedium) }
                items(installedApps.take(40), key = { it.packageName }) { app ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                selectedPkgs = if (app.packageName in selectedPkgs) selectedPkgs - app.packageName else selectedPkgs + app.packageName
                            }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = app.packageName in selectedPkgs,
                            onCheckedChange = {
                                selectedPkgs = if (it) selectedPkgs + app.packageName else selectedPkgs - app.packageName
                            }
                        )
                        Text(app.label, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val dur = (durationText.toIntOrNull() ?: 60).coerceIn(5, 720)
                    onSave(
                        SalahFocusScheduleEntity(
                            title = title.ifBlank { anchor.displayName },
                            anchorType = anchor.name,
                            startOffsetMinutes = anchor.defaultOffsetMinutes,
                            durationMinutes = dur,
                            daysOfWeekCsv = "1,2,3,4,5,6,7",
                            targetPackagesCsv = selectedPkgs.joinToString(","),
                            isEnabled = true
                        )
                    )
                }
            ) { Text("Save Rule") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
