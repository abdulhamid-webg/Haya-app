package com.example

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.DhikrPresetEntity
import com.example.data.local.HayaDatabase
import com.example.data.local.QuranReadingLogEntity
import com.example.data.local.SalahFocusScheduleEntity
import com.example.data.preferences.AsrMadhabPref
import com.example.data.preferences.HayaPreferencesDataSource
import com.example.data.preferences.HayaUserPreferences
import com.example.data.preferences.PrayerCalcMethodPref
import com.example.domain.DisciplineScoreCalculator
import com.example.domain.model.DeviceOwnerState
import com.example.domain.model.DeviceOwnerStatus
import com.example.domain.model.RemovalCooldownState
import com.example.domain.model.SalahFocusAnchor
import com.example.domain.model.SalahName
import com.example.domain.model.ShizukuState
import com.example.integration.backup.BackupRestoreManager
import com.example.integration.islamic.IslamicContentSeed
import com.example.integration.islamic.SalahTimesCalculator
import com.example.ui.viewmodel.AppGateState
import com.example.ui.viewmodel.MainUiState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase3IntegrationTest {

    private lateinit var context: Context
    private lateinit var database: HayaDatabase
    private lateinit var prefs: HayaPreferencesDataSource

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext<Application>()
        database = Room.inMemoryDatabaseBuilder(context, HayaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        prefs = HayaPreferencesDataSource(context)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun salahCalculatorProducesChronologicalFivePrayersOffline() {
        val config = HayaUserPreferences(
            latitude = 21.4225,
            longitude = 39.8262,
            locationLabel = "Makkah",
            prayerCalcMethod = PrayerCalcMethodPref.UMM_AL_QURA,
            asrMethod = AsrMadhabPref.SHAFI
        )
        val result = SalahTimesCalculator.calculateFor(config)
        val map = result.prayers.associateBy { it.name }

        assertEquals(6, result.prayers.size) // 5 prayers + Sunrise
        val fajr = map[SalahName.FAJR]!!.timeMillis
        val sunrise = map[SalahName.SUNRISE]!!.timeMillis
        val dhuhr = map[SalahName.DHUHR]!!.timeMillis
        val asr = map[SalahName.ASR]!!.timeMillis
        val maghrib = map[SalahName.MAGHRIB]!!.timeMillis
        val isha = map[SalahName.ISHA]!!.timeMillis

        assertTrue(fajr < sunrise)
        assertTrue(sunrise < dhuhr)
        assertTrue(dhuhr < asr)
        assertTrue(asr < maghrib)
        assertTrue(maghrib < isha)
        assertNotNull(result.nextPrayer)
        assertTrue(result.hijriDateLabel.contains("AH"))
    }

    @Test
    fun salahScheduleEvaluatorActivatesWithinPrayerWindow() {
        val config = HayaUserPreferences(latitude = 51.5074, longitude = -0.1278, locationLabel = "London")
        val daily = SalahTimesCalculator.calculateFor(config)
        val fajr = daily.prayers.first { it.name == SalahName.FAJR }.timeMillis

        val schedule = SalahFocusScheduleEntity(
            title = "Study after Fajr",
            anchorType = SalahFocusAnchor.AFTER_FAJR.name,
            startOffsetMinutes = 15,
            durationMinutes = 60,
            daysOfWeekCsv = "1,2,3,4,5,6,7",
            targetPackagesCsv = "com.example.distraction",
            isEnabled = true
        )

        assertFalse(SalahTimesCalculator.isSalahScheduleActiveAt(schedule, daily, fajr + 5 * 60_000L))
        assertTrue(SalahTimesCalculator.isSalahScheduleActiveAt(schedule, daily, fajr + 30 * 60_000L))
        assertFalse(SalahTimesCalculator.isSalahScheduleActiveAt(schedule, daily, fajr + 90 * 60_000L))
    }

    @Test
    fun deviceOwnerBypassesShizukuGate() {
        val state = MainUiState(
            preferencesLoaded = true,
            preferences = HayaUserPreferences(onboardingCompleted = false),
            shizukuState = ShizukuState(isInstalled = false, isBinderAlive = false, isPermissionGranted = false),
            deviceOwnerState = DeviceOwnerState(status = DeviceOwnerStatus.ACTIVE)
        )
        assertEquals(AppGateState.Ready, state.gateState)

        val withoutDo = state.copy(deviceOwnerState = DeviceOwnerState(status = DeviceOwnerStatus.NOT_CONFIGURED))
        assertEquals(AppGateState.OnboardingRequired, withoutDo.gateState)
    }

    @Test
    fun removalCooldownEnforcesFullSixHours() {
        val requestedAt = 1_700_000_000_000L
        val notRequested = RemovalCooldownState.fromRequestedAt(0L, requestedAt)
        assertFalse(notRequested.isRequested)
        assertFalse(notRequested.isUnlocked)

        val oneHourLater = RemovalCooldownState.fromRequestedAt(requestedAt, requestedAt + 3_600_000L)
        assertTrue(oneHourLater.isRequested)
        assertFalse(oneHourLater.isUnlocked)
        assertEquals(5L * 3_600_000L, oneHourLater.remainingMillis)

        val sixHoursLater = RemovalCooldownState.fromRequestedAt(requestedAt, requestedAt + 6L * 3_600_000L)
        assertTrue(sixHoursLater.isRequested)
        assertTrue(sixHoursLater.isUnlocked)
        assertEquals(0L, sixHoursLater.remainingMillis)
    }

    @Test
    fun disciplineScoreIsTransparentAndBounded() {
        val config = HayaUserPreferences(
            defaultFocusMinutes = 60,
            dailyQuranGoalPages = 2,
            dailyDhikrGoal = 100,
            weightFocus = 25,
            weightLimits = 25,
            weightQuran = 25,
            weightDhikr = 25
        )
        val full = DisciplineScoreCalculator.calculate(
            prefs = config,
            focusMinutesCompletedToday = 60,
            limitsWithinBudgetRatio = 1f,
            quranPagesToday = 2,
            dhikrCountToday = 100
        )
        assertEquals(100, full.totalScore)
        assertTrue(full.explanation.contains("NOT a measure of faith", ignoreCase = true))

        val half = DisciplineScoreCalculator.calculate(
            prefs = config,
            focusMinutesCompletedToday = 30,
            limitsWithinBudgetRatio = 0.5f,
            quranPagesToday = 1,
            dhikrCountToday = 50
        )
        assertEquals(50, half.totalScore)
    }

    @Test
    fun islamicSeedContainsVerifiedReferencesOnly() = runTest {
        database.hadithDao().upsertAll(IslamicContentSeed.authenticHadiths)
        database.dhikrDao().upsertPresets(IslamicContentSeed.defaultDhikrPresets)
        database.islamicReminderDao().upsertAll(IslamicContentSeed.defaultReminders)

        val hadiths = database.hadithDao().observeAll().first()
        assertTrue(hadiths.isNotEmpty())
        assertTrue(hadiths.all { it.collection.isNotBlank() && it.reference.isNotBlank() && it.grading.isNotBlank() })
        assertTrue(hadiths.none { it.id == "muslim_777" }) // ensured renamed to bukhari_6407

        val presets = database.dhikrDao().observePresets().first()
        assertTrue(presets.size >= 6)
    }

    @Test
    fun backupRestoreRoundTripPreservesUserRecords() = runTest {
        val manager = BackupRestoreManager(database, prefs)
        val today = LocalDate.now().toString()
        database.quranDao().upsertReadingLog(
            QuranReadingLogEntity(dateIso = today, pagesRead = 3, goalPages = 2)
        )
        database.dhikrDao().upsertPreset(
            DhikrPresetEntity("custom_test", "سُبْحَانَ اللَّهِ", "Test Dhikr", "Test", 33, isCustom = true)
        )
        prefs.setDailyQuranGoal(5)
        prefs.setDailyDhikrGoal(200)

        val json = manager.exportToJson()
        assertTrue(json.contains("\"app\": \"Haya\""))
        assertTrue(json.contains("omits Android Device Owner"))

        // Clear tables to simulate restore on fresh DB
        val restoreDb = Room.inMemoryDatabaseBuilder(context, HayaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val restoreManager = BackupRestoreManager(restoreDb, prefs)
            val result = restoreManager.importFromJson(json)
            assertTrue(result.isSuccess)
            val summary = result.getOrThrow()
            assertEquals(1, summary.quranLogsRestored)
            assertTrue(summary.note.contains("NOT grant"))
            assertEquals(3, restoreDb.quranDao().getReadingLog(today)?.pagesRead)
        } finally {
            restoreDb.close()
        }
    }
}
