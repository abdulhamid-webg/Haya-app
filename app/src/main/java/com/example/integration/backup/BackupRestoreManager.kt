package com.example.integration.backup

import com.example.data.local.AppTimeLimitEntity
import com.example.data.local.DhikrPresetEntity
import com.example.data.local.DhikrSessionEntity
import com.example.data.local.HayaDatabase
import com.example.data.local.QuranBookmarkEntity
import com.example.data.local.QuranReadingLogEntity
import com.example.data.local.SalahFocusScheduleEntity
import com.example.data.local.ScheduledRestrictionEntity
import com.example.data.preferences.AsrMadhabPref
import com.example.data.preferences.HayaPreferencesDataSource
import com.example.data.preferences.PrayerCalcMethodPref
import com.example.data.preferences.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class BackupImportSummary(
    val limitsRestored: Int,
    val schedulesRestored: Int,
    val salahSchedulesRestored: Int,
    val bookmarksRestored: Int,
    val quranLogsRestored: Int,
    val dhikrSessionsRestored: Int,
    val note: String = "Restore does NOT grant or restore Android Device Owner privileges or uninstall protection."
)

/**
 * Exports and imports Haya user configuration & personal logs as portable JSON
 * for use with the zero-permission Android Storage Access Framework (SAF).
 */
class BackupRestoreManager(
    private val database: HayaDatabase,
    private val preferencesDataSource: HayaPreferencesDataSource
) {

    suspend fun exportToJson(): String = withContext(Dispatchers.IO) {
        val prefs = preferencesDataSource.preferencesFlow.first()
        val limits = database.appTimeLimitDao().getAll()
        val schedules = database.scheduledRestrictionDao().getAll()
        val salahSchedules = database.salahFocusScheduleDao().getAll()
        val bookmarks = database.quranDao().getAllBookmarks()
        val quranLogs = database.quranDao().getAllReadingLogs()
        val dhikrSessions = database.dhikrDao().getAllSessions()
        val customDhikr = database.dhikrDao().observePresets().first().filter { it.isCustom }

        JSONObject().apply {
            put("app", "Haya")
            put("schemaVersion", 3)
            put("exportedAtMillis", System.currentTimeMillis())
            put("note", "Backup omits Android Device Owner privileges and Shizuku authorization.")
            put("preferences", JSONObject().apply {
                put("themeMode", prefs.themeMode.name)
                put("languageCode", prefs.languageCode)
                put("arabicFontScaleSp", prefs.arabicFontScaleSp)
                put("notificationsEnabled", prefs.notificationsEnabled)
                put("vibrationEnabled", prefs.vibrationEnabled)
                put("defaultFocusMinutes", prefs.defaultFocusMinutes)
                put("strictModeDefault", prefs.strictModeDefault)
                put("prayerCalcMethod", prefs.prayerCalcMethod.name)
                put("asrMethod", prefs.asrMethod.name)
                put("hijriAdjustmentDays", prefs.hijriAdjustmentDays)
                put("latitude", prefs.latitude)
                put("longitude", prefs.longitude)
                put("locationLabel", prefs.locationLabel)
                put("autoSalahSchedulingEnabled", prefs.autoSalahSchedulingEnabled)
                put("dailyQuranGoalPages", prefs.dailyQuranGoalPages)
                put("dailyDhikrGoal", prefs.dailyDhikrGoal)
                put("disciplineScoreEnabled", prefs.disciplineScoreEnabled)
                put("weightFocus", prefs.weightFocus)
                put("weightLimits", prefs.weightLimits)
                put("weightQuran", prefs.weightQuran)
                put("weightDhikr", prefs.weightDhikr)
            })
            put("appTimeLimits", JSONArray().apply {
                limits.forEach { l ->
                    put(JSONObject().apply {
                        put("packageName", l.packageName)
                        put("appLabel", l.appLabel)
                        put("dailyLimitMinutes", l.dailyLimitMinutes)
                        put("isEnabled", l.isEnabled)
                    })
                }
            })
            put("schedules", JSONArray().apply {
                schedules.forEach { s ->
                    put(JSONObject().apply {
                        put("title", s.title)
                        put("startMinuteOfDay", s.startMinuteOfDay)
                        put("endMinuteOfDay", s.endMinuteOfDay)
                        put("daysOfWeekCsv", s.daysOfWeekCsv)
                        put("targetPackagesCsv", s.targetPackagesCsv)
                        put("isEnabled", s.isEnabled)
                        put("triggerFocusMode", s.triggerFocusMode)
                    })
                }
            })
            put("salahSchedules", JSONArray().apply {
                salahSchedules.forEach { s ->
                    put(JSONObject().apply {
                        put("title", s.title)
                        put("anchorType", s.anchorType)
                        put("startOffsetMinutes", s.startOffsetMinutes)
                        put("durationMinutes", s.durationMinutes)
                        put("daysOfWeekCsv", s.daysOfWeekCsv)
                        put("targetPackagesCsv", s.targetPackagesCsv)
                        put("isEnabled", s.isEnabled)
                    })
                }
            })
            put("quranBookmarks", JSONArray().apply {
                bookmarks.forEach { b ->
                    put(JSONObject().apply {
                        put("surahNumber", b.surahNumber)
                        put("surahEnglishName", b.surahEnglishName)
                        put("surahArabicName", b.surahArabicName)
                        put("ayahNumber", b.ayahNumber)
                        put("pageNumber", b.pageNumber)
                        put("note", b.note)
                        put("createdAtMillis", b.createdAtMillis)
                    })
                }
            })
            put("quranReadingLogs", JSONArray().apply {
                quranLogs.forEach { r ->
                    put(JSONObject().apply {
                        put("dateIso", r.dateIso)
                        put("pagesRead", r.pagesRead)
                        put("goalPages", r.goalPages)
                        put("isManualEntry", r.isManualEntry)
                    })
                }
            })
            put("customDhikrPresets", JSONArray().apply {
                customDhikr.forEach { p ->
                    put(JSONObject().apply {
                        put("id", p.id)
                        put("arabicText", p.arabicText)
                        put("transliteration", p.transliteration)
                        put("meaning", p.meaning)
                        put("defaultTarget", p.defaultTarget)
                    })
                }
            })
            put("dhikrSessions", JSONArray().apply {
                dhikrSessions.forEach { d ->
                    put(JSONObject().apply {
                        put("presetId", d.presetId)
                        put("label", d.label)
                        put("arabicText", d.arabicText)
                        put("count", d.count)
                        put("target", d.target)
                        put("dateIso", d.dateIso)
                        put("completedAtMillis", d.completedAtMillis)
                    })
                }
            })
        }.toString(2)
    }

    suspend fun importFromJson(rawJson: String): Result<BackupImportSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val root = JSONObject(rawJson)
            require(root.optString("app") == "Haya") { "Invalid backup file: not a Haya JSON backup." }

            root.optJSONObject("preferences")?.let { p ->
                ThemeMode.entries.firstOrNull { it.name == p.optString("themeMode") }?.let {
                    preferencesDataSource.setThemeMode(it)
                }
                val calc = PrayerCalcMethodPref.entries.firstOrNull { it.name == p.optString("prayerCalcMethod") }
                    ?: PrayerCalcMethodPref.MUSLIM_WORLD_LEAGUE
                val asr = AsrMadhabPref.entries.firstOrNull { it.name == p.optString("asrMethod") }
                    ?: AsrMadhabPref.SHAFI
                preferencesDataSource.setPrayerCalculation(calc, asr, p.optInt("hijriAdjustmentDays", 0))
                if (p.has("latitude") && p.has("longitude")) {
                    preferencesDataSource.setLocation(
                        p.getDouble("latitude"),
                        p.getDouble("longitude"),
                        p.optString("locationLabel", "Restored Location")
                    )
                }
                preferencesDataSource.setAutoSalahScheduling(p.optBoolean("autoSalahSchedulingEnabled", true))
                preferencesDataSource.setDailyQuranGoal(p.optInt("dailyQuranGoalPages", 2))
                preferencesDataSource.setDailyDhikrGoal(p.optInt("dailyDhikrGoal", 100))
                preferencesDataSource.setGeneralSettings(
                    languageCode = p.optString("languageCode", "en"),
                    arabicFontScaleSp = p.optInt("arabicFontScaleSp", 24),
                    notificationsEnabled = p.optBoolean("notificationsEnabled", true),
                    vibrationEnabled = p.optBoolean("vibrationEnabled", true),
                    defaultFocusMinutes = p.optInt("defaultFocusMinutes", 45),
                    strictModeDefault = p.optBoolean("strictModeDefault", false)
                )
                preferencesDataSource.setDisciplineScoreSettings(
                    enabled = p.optBoolean("disciplineScoreEnabled", true),
                    weightFocus = p.optInt("weightFocus", 35),
                    weightLimits = p.optInt("weightLimits", 25),
                    weightQuran = p.optInt("weightQuran", 25),
                    weightDhikr = p.optInt("weightDhikr", 15)
                )
            }

            var limitsCount = 0
            root.optJSONArray("appTimeLimits")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    database.appTimeLimitDao().upsert(
                        AppTimeLimitEntity(
                            packageName = o.getString("packageName"),
                            appLabel = o.optString("appLabel", o.getString("packageName")),
                            dailyLimitMinutes = o.getInt("dailyLimitMinutes").coerceAtLeast(1),
                            isEnabled = o.optBoolean("isEnabled", true),
                            todayUsageMillis = 0L,
                            lastResetDateIso = "",
                            isLimitSuspended = false,
                            updatedAtMillis = System.currentTimeMillis()
                        )
                    )
                    limitsCount++
                }
            }

            var schedCount = 0
            root.optJSONArray("schedules")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    database.scheduledRestrictionDao().upsert(
                        ScheduledRestrictionEntity(
                            title = o.getString("title"),
                            startMinuteOfDay = o.getInt("startMinuteOfDay"),
                            endMinuteOfDay = o.getInt("endMinuteOfDay"),
                            daysOfWeekCsv = o.optString("daysOfWeekCsv", "1,2,3,4,5,6,7"),
                            targetPackagesCsv = o.optString("targetPackagesCsv", ""),
                            isEnabled = o.optBoolean("isEnabled", true),
                            triggerFocusMode = o.optBoolean("triggerFocusMode", false),
                            isCurrentlyActive = false,
                            updatedAtMillis = System.currentTimeMillis()
                        )
                    )
                    schedCount++
                }
            }

            var salahSchedCount = 0
            root.optJSONArray("salahSchedules")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    database.salahFocusScheduleDao().upsert(
                        SalahFocusScheduleEntity(
                            title = o.getString("title"),
                            anchorType = o.getString("anchorType"),
                            startOffsetMinutes = o.optInt("startOffsetMinutes", 0),
                            durationMinutes = o.optInt("durationMinutes", 60),
                            daysOfWeekCsv = o.optString("daysOfWeekCsv", "1,2,3,4,5,6,7"),
                            targetPackagesCsv = o.optString("targetPackagesCsv", ""),
                            isEnabled = o.optBoolean("isEnabled", true),
                            isCurrentlyActive = false,
                            updatedAtMillis = System.currentTimeMillis()
                        )
                    )
                    salahSchedCount++
                }
            }

            var bookmarksCount = 0
            root.optJSONArray("quranBookmarks")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    database.quranDao().insertBookmark(
                        QuranBookmarkEntity(
                            surahNumber = o.getInt("surahNumber"),
                            surahEnglishName = o.optString("surahEnglishName", ""),
                            surahArabicName = o.optString("surahArabicName", ""),
                            ayahNumber = o.getInt("ayahNumber"),
                            pageNumber = o.optInt("pageNumber", 1),
                            note = o.optString("note", ""),
                            createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis())
                        )
                    )
                    bookmarksCount++
                }
            }

            var quranLogsCount = 0
            root.optJSONArray("quranReadingLogs")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    database.quranDao().upsertReadingLog(
                        QuranReadingLogEntity(
                            dateIso = o.getString("dateIso"),
                            pagesRead = o.getInt("pagesRead"),
                            goalPages = o.optInt("goalPages", 2),
                            isManualEntry = o.optBoolean("isManualEntry", true),
                            updatedAtMillis = System.currentTimeMillis()
                        )
                    )
                    quranLogsCount++
                }
            }

            root.optJSONArray("customDhikrPresets")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    database.dhikrDao().upsertPreset(
                        DhikrPresetEntity(
                            id = o.getString("id"),
                            arabicText = o.optString("arabicText", ""),
                            transliteration = o.getString("transliteration"),
                            meaning = o.optString("meaning", ""),
                            defaultTarget = o.optInt("defaultTarget", 33),
                            isCustom = true,
                            sortOrder = 99
                        )
                    )
                }
            }

            var dhikrSessionsCount = 0
            root.optJSONArray("dhikrSessions")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    database.dhikrDao().insertSession(
                        DhikrSessionEntity(
                            presetId = o.optString("presetId", "custom"),
                            label = o.optString("label", "Dhikr"),
                            arabicText = o.optString("arabicText", ""),
                            count = o.getInt("count"),
                            target = o.optInt("target", 33),
                            dateIso = o.getString("dateIso"),
                            completedAtMillis = o.optLong("completedAtMillis", System.currentTimeMillis())
                        )
                    )
                    dhikrSessionsCount++
                }
            }

            BackupImportSummary(
                limitsRestored = limitsCount,
                schedulesRestored = schedCount,
                salahSchedulesRestored = salahSchedCount,
                bookmarksRestored = bookmarksCount,
                quranLogsRestored = quranLogsCount,
                dhikrSessionsRestored = dhikrSessionsCount
            )
        }
    }
}
