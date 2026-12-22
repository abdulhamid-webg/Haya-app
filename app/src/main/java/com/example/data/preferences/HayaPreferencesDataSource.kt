package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.hayaDataStore: DataStore<Preferences> by preferencesDataStore(name = "haya_preferences")

enum class PrayerCalcMethodPref(val label: String) {
    MUSLIM_WORLD_LEAGUE("Muslim World League"),
    EGYPTIAN("Egyptian General Authority"),
    KARACHI("University of Islamic Sciences, Karachi"),
    UMM_AL_QURA("Umm al-Qura University, Makkah"),
    DUBAI("Dubai"),
    NORTH_AMERICA("ISNA (North America)"),
    KUWAIT("Kuwait"),
    QATAR("Qatar"),
    SINGAPORE("Singapore"),
    MOON_SIGHTING_COMMITTEE("Moonsighting Committee")
}

enum class AsrMadhabPref(val label: String) {
    SHAFI("Standard (Shafi'i / Maliki / Hanbali)"),
    HANAFI("Hanafi")
}

data class HayaUserPreferences(
    val onboardingCompleted: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val lastShizukuVerifiedAtMillis: Long = 0L,
    val usageAccessPrompted: Boolean = false,
    // General & Focus Preferences
    val languageCode: String = "en",
    val arabicFontScaleSp: Int = 24,
    val notificationsEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val defaultFocusMinutes: Int = 45,
    val strictModeDefault: Boolean = false,
    // Islamic & Salah Settings
    val prayerCalcMethod: PrayerCalcMethodPref = PrayerCalcMethodPref.MUSLIM_WORLD_LEAGUE,
    val asrMethod: AsrMadhabPref = AsrMadhabPref.SHAFI,
    val hijriAdjustmentDays: Int = 0,
    val latitude: Double = 21.4225,
    val longitude: Double = 39.8262,
    val locationLabel: String = "Makkah (Manual Default)",
    val locationConfigured: Boolean = false,
    val autoSalahSchedulingEnabled: Boolean = true,
    // Qur'an & Dhikr Goals
    val dailyQuranGoalPages: Int = 2,
    val dailyDhikrGoal: Int = 100,
    val lastQuranSurah: Int = 1,
    val lastQuranAyah: Int = 1,
    val lastQuranPage: Int = 1,
    // Haya Discipline Score (optional, transparent productivity metric)
    val disciplineScoreEnabled: Boolean = true,
    val weightFocus: Int = 35,
    val weightLimits: Int = 25,
    val weightQuran: Int = 25,
    val weightDhikr: Int = 15,
    // Persisted 6-hour cooling-off timestamp for Device Owner removal (0L = no active request)
    val deviceOwnerRemovalRequestedAtMillis: Long = 0L
)

class HayaPreferencesDataSource(private val context: Context) {

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LAST_SHIZUKU_VERIFIED = longPreferencesKey("last_shizuku_verified_millis")
        val USAGE_ACCESS_PROMPTED = booleanPreferencesKey("usage_access_prompted")

        val LANGUAGE_CODE = stringPreferencesKey("language_code")
        val ARABIC_FONT_SCALE_SP = intPreferencesKey("arabic_font_scale_sp")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
        val DEFAULT_FOCUS_MINUTES = intPreferencesKey("default_focus_minutes")
        val STRICT_MODE_DEFAULT = booleanPreferencesKey("strict_mode_default")

        val PRAYER_CALC_METHOD = stringPreferencesKey("prayer_calc_method")
        val ASR_METHOD = stringPreferencesKey("asr_method")
        val HIJRI_ADJUSTMENT_DAYS = intPreferencesKey("hijri_adjustment_days")
        val LATITUDE = doublePreferencesKey("salah_latitude")
        val LONGITUDE = doublePreferencesKey("salah_longitude")
        val LOCATION_LABEL = stringPreferencesKey("salah_location_label")
        val LOCATION_CONFIGURED = booleanPreferencesKey("salah_location_configured")
        val AUTO_SALAH_SCHEDULING = booleanPreferencesKey("auto_salah_scheduling")

        val DAILY_QURAN_GOAL = intPreferencesKey("daily_quran_goal_pages")
        val DAILY_DHIKR_GOAL = intPreferencesKey("daily_dhikr_goal")
        val LAST_QURAN_SURAH = intPreferencesKey("last_quran_surah")
        val LAST_QURAN_AYAH = intPreferencesKey("last_quran_ayah")
        val LAST_QURAN_PAGE = intPreferencesKey("last_quran_page")

        val DISCIPLINE_SCORE_ENABLED = booleanPreferencesKey("discipline_score_enabled")
        val WEIGHT_FOCUS = intPreferencesKey("discipline_weight_focus")
        val WEIGHT_LIMITS = intPreferencesKey("discipline_weight_limits")
        val WEIGHT_QURAN = intPreferencesKey("discipline_weight_quran")
        val WEIGHT_DHIKR = intPreferencesKey("discipline_weight_dhikr")

        val DO_REMOVAL_REQUESTED_AT = longPreferencesKey("device_owner_removal_requested_at_millis")
    }

    val preferencesFlow: Flow<HayaUserPreferences> = context.hayaDataStore.data.map { prefs ->
        val modeName = prefs[Keys.THEME_MODE]
        val themeMode = ThemeMode.entries.firstOrNull { it.name == modeName } ?: ThemeMode.SYSTEM
        val calcName = prefs[Keys.PRAYER_CALC_METHOD]
        val calcMethod = PrayerCalcMethodPref.entries.firstOrNull { it.name == calcName }
            ?: PrayerCalcMethodPref.MUSLIM_WORLD_LEAGUE
        val asrName = prefs[Keys.ASR_METHOD]
        val asrMethod = AsrMadhabPref.entries.firstOrNull { it.name == asrName }
            ?: AsrMadhabPref.SHAFI

        HayaUserPreferences(
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            themeMode = themeMode,
            lastShizukuVerifiedAtMillis = prefs[Keys.LAST_SHIZUKU_VERIFIED] ?: 0L,
            usageAccessPrompted = prefs[Keys.USAGE_ACCESS_PROMPTED] ?: false,
            languageCode = prefs[Keys.LANGUAGE_CODE] ?: "en",
            arabicFontScaleSp = (prefs[Keys.ARABIC_FONT_SCALE_SP] ?: 24).coerceIn(18, 38),
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            vibrationEnabled = prefs[Keys.VIBRATION_ENABLED] ?: true,
            defaultFocusMinutes = (prefs[Keys.DEFAULT_FOCUS_MINUTES] ?: 45).coerceIn(5, 480),
            strictModeDefault = prefs[Keys.STRICT_MODE_DEFAULT] ?: false,
            prayerCalcMethod = calcMethod,
            asrMethod = asrMethod,
            hijriAdjustmentDays = (prefs[Keys.HIJRI_ADJUSTMENT_DAYS] ?: 0).coerceIn(-3, 3),
            latitude = prefs[Keys.LATITUDE] ?: 21.4225,
            longitude = prefs[Keys.LONGITUDE] ?: 39.8262,
            locationLabel = prefs[Keys.LOCATION_LABEL] ?: "Makkah (Manual Default)",
            locationConfigured = prefs[Keys.LOCATION_CONFIGURED] ?: false,
            autoSalahSchedulingEnabled = prefs[Keys.AUTO_SALAH_SCHEDULING] ?: true,
            dailyQuranGoalPages = (prefs[Keys.DAILY_QURAN_GOAL] ?: 2).coerceIn(1, 50),
            dailyDhikrGoal = (prefs[Keys.DAILY_DHIKR_GOAL] ?: 100).coerceIn(10, 5000),
            lastQuranSurah = (prefs[Keys.LAST_QURAN_SURAH] ?: 1).coerceIn(1, 114),
            lastQuranAyah = (prefs[Keys.LAST_QURAN_AYAH] ?: 1).coerceAtLeast(1),
            lastQuranPage = (prefs[Keys.LAST_QURAN_PAGE] ?: 1).coerceIn(1, 604),
            disciplineScoreEnabled = prefs[Keys.DISCIPLINE_SCORE_ENABLED] ?: true,
            weightFocus = (prefs[Keys.WEIGHT_FOCUS] ?: 35).coerceIn(0, 100),
            weightLimits = (prefs[Keys.WEIGHT_LIMITS] ?: 25).coerceIn(0, 100),
            weightQuran = (prefs[Keys.WEIGHT_QURAN] ?: 25).coerceIn(0, 100),
            weightDhikr = (prefs[Keys.WEIGHT_DHIKR] ?: 15).coerceIn(0, 100),
            deviceOwnerRemovalRequestedAtMillis = prefs[Keys.DO_REMOVAL_REQUESTED_AT] ?: 0L
        )
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.hayaDataStore.edit { prefs ->
            prefs[Keys.ONBOARDING_COMPLETED] = completed
            if (completed) {
                prefs[Keys.LAST_SHIZUKU_VERIFIED] = System.currentTimeMillis()
            }
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.hayaDataStore.edit { prefs -> prefs[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setLastShizukuVerified(timestampMillis: Long) {
        context.hayaDataStore.edit { prefs -> prefs[Keys.LAST_SHIZUKU_VERIFIED] = timestampMillis }
    }

    suspend fun setUsageAccessPrompted(prompted: Boolean) {
        context.hayaDataStore.edit { prefs -> prefs[Keys.USAGE_ACCESS_PROMPTED] = prompted }
    }

    suspend fun setLocation(latitude: Double, longitude: Double, label: String) {
        context.hayaDataStore.edit { prefs ->
            prefs[Keys.LATITUDE] = latitude
            prefs[Keys.LONGITUDE] = longitude
            prefs[Keys.LOCATION_LABEL] = label
            prefs[Keys.LOCATION_CONFIGURED] = true
        }
    }

    suspend fun setPrayerCalculation(method: PrayerCalcMethodPref, asr: AsrMadhabPref, hijriAdj: Int) {
        context.hayaDataStore.edit { prefs ->
            prefs[Keys.PRAYER_CALC_METHOD] = method.name
            prefs[Keys.ASR_METHOD] = asr.name
            prefs[Keys.HIJRI_ADJUSTMENT_DAYS] = hijriAdj.coerceIn(-3, 3)
        }
    }

    suspend fun setAutoSalahScheduling(enabled: Boolean) {
        context.hayaDataStore.edit { prefs -> prefs[Keys.AUTO_SALAH_SCHEDULING] = enabled }
    }

    suspend fun setDailyQuranGoal(pages: Int) {
        context.hayaDataStore.edit { prefs -> prefs[Keys.DAILY_QURAN_GOAL] = pages.coerceIn(1, 50) }
    }

    suspend fun setLastQuranPosition(surah: Int, ayah: Int, page: Int) {
        context.hayaDataStore.edit { prefs ->
            prefs[Keys.LAST_QURAN_SURAH] = surah.coerceIn(1, 114)
            prefs[Keys.LAST_QURAN_AYAH] = ayah.coerceAtLeast(1)
            prefs[Keys.LAST_QURAN_PAGE] = page.coerceIn(1, 604)
        }
    }

    suspend fun setDailyDhikrGoal(count: Int) {
        context.hayaDataStore.edit { prefs -> prefs[Keys.DAILY_DHIKR_GOAL] = count.coerceIn(10, 5000) }
    }

    suspend fun setGeneralSettings(
        languageCode: String? = null,
        arabicFontScaleSp: Int? = null,
        notificationsEnabled: Boolean? = null,
        vibrationEnabled: Boolean? = null,
        defaultFocusMinutes: Int? = null,
        strictModeDefault: Boolean? = null
    ) {
        context.hayaDataStore.edit { prefs ->
            languageCode?.let { prefs[Keys.LANGUAGE_CODE] = it }
            arabicFontScaleSp?.let { prefs[Keys.ARABIC_FONT_SCALE_SP] = it.coerceIn(18, 38) }
            notificationsEnabled?.let { prefs[Keys.NOTIFICATIONS_ENABLED] = it }
            vibrationEnabled?.let { prefs[Keys.VIBRATION_ENABLED] = it }
            defaultFocusMinutes?.let { prefs[Keys.DEFAULT_FOCUS_MINUTES] = it.coerceIn(5, 480) }
            strictModeDefault?.let { prefs[Keys.STRICT_MODE_DEFAULT] = it }
        }
    }

    suspend fun setDisciplineScoreSettings(
        enabled: Boolean,
        weightFocus: Int,
        weightLimits: Int,
        weightQuran: Int,
        weightDhikr: Int
    ) {
        context.hayaDataStore.edit { prefs ->
            prefs[Keys.DISCIPLINE_SCORE_ENABLED] = enabled
            prefs[Keys.WEIGHT_FOCUS] = weightFocus.coerceIn(0, 100)
            prefs[Keys.WEIGHT_LIMITS] = weightLimits.coerceIn(0, 100)
            prefs[Keys.WEIGHT_QURAN] = weightQuran.coerceIn(0, 100)
            prefs[Keys.WEIGHT_DHIKR] = weightDhikr.coerceIn(0, 100)
        }
    }

    suspend fun setDeviceOwnerRemovalRequestedAt(timestampMillis: Long) {
        context.hayaDataStore.edit { prefs ->
            prefs[Keys.DO_REMOVAL_REQUESTED_AT] = timestampMillis.coerceAtLeast(0L)
        }
    }
}
