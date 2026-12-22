package com.example.data.repository

import com.example.data.local.DetoxSessionDao
import com.example.data.local.DetoxSessionEntity
import com.example.data.local.DhikrDao
import com.example.data.local.DhikrPresetEntity
import com.example.data.local.DhikrSessionEntity
import com.example.data.local.HadithDao
import com.example.data.local.HadithEntryEntity
import com.example.data.local.IslamicReminderDao
import com.example.data.local.IslamicReminderEntity
import com.example.data.local.QuranAyahCacheEntity
import com.example.data.local.QuranBookmarkEntity
import com.example.data.local.QuranDao
import com.example.data.local.QuranReadingLogEntity
import com.example.data.local.QuranSurahCacheEntity
import com.example.data.local.SalahFocusScheduleDao
import com.example.data.local.SalahFocusScheduleEntity
import com.example.data.preferences.AsrMadhabPref
import com.example.data.preferences.HayaPreferencesDataSource
import com.example.data.preferences.HayaUserPreferences
import com.example.data.preferences.PrayerCalcMethodPref
import com.example.integration.backup.BackupImportSummary
import com.example.integration.backup.BackupRestoreManager
import com.example.integration.enforcement.EnforcementEngine
import com.example.integration.islamic.IslamicContentSeed
import com.example.integration.islamic.QuranApiClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.time.LocalDate

class Phase3Repository(
    private val preferencesDataSource: HayaPreferencesDataSource,
    private val quranDao: QuranDao,
    private val hadithDao: HadithDao,
    private val dhikrDao: DhikrDao,
    private val reminderDao: IslamicReminderDao,
    private val salahScheduleDao: SalahFocusScheduleDao,
    private val detoxSessionDao: DetoxSessionDao,
    private val backupRestoreManager: BackupRestoreManager,
    private val enforcementEngine: EnforcementEngine
) {
    val preferences: Flow<HayaUserPreferences> = preferencesDataSource.preferencesFlow
    val surahs: Flow<List<QuranSurahCacheEntity>> = quranDao.observeSurahs()
    val bookmarks: Flow<List<QuranBookmarkEntity>> = quranDao.observeBookmarks()
    val readingLogs: Flow<List<QuranReadingLogEntity>> = quranDao.observeReadingLogs()
    val hadiths: Flow<List<HadithEntryEntity>> = hadithDao.observeAll()
    val dhikrPresets: Flow<List<DhikrPresetEntity>> = dhikrDao.observePresets()
    val dhikrSessions: Flow<List<DhikrSessionEntity>> = dhikrDao.observeSessions()
    val reminders: Flow<List<IslamicReminderEntity>> = reminderDao.observeAll()
    val salahSchedules: Flow<List<SalahFocusScheduleEntity>> = salahScheduleDao.observeAll()
    val detoxSessions: Flow<List<DetoxSessionEntity>> = detoxSessionDao.observeAll()

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        if (hadithDao.count() == 0) {
            hadithDao.upsertAll(IslamicContentSeed.authenticHadiths)
        }
        if (dhikrDao.presetCount() == 0) {
            dhikrDao.upsertPresets(IslamicContentSeed.defaultDhikrPresets)
        }
        if (reminderDao.count() == 0) {
            reminderDao.upsertAll(IslamicContentSeed.defaultReminders)
        }
    }

    // Qur'an
    fun observeAyahsForSurah(surahNumber: Int): Flow<List<QuranAyahCacheEntity>> =
        quranDao.observeAyahsForSurah(surahNumber)

    suspend fun refreshSurahListFromApi(): Result<Int> {
        val result = QuranApiClient.fetchSurahList()
        return result.map { fetched ->
            val existingByNum = quranDao.getAllSurahs().associateBy { it.number }
            val merged = fetched.map { item ->
                val prev = existingByNum[item.number]
                if (prev != null && prev.isDownloaded) {
                    item.copy(
                        isDownloaded = true,
                        downloadedAtMillis = prev.downloadedAtMillis
                    )
                } else {
                    item
                }
            }
            quranDao.upsertSurahs(merged)
            merged.size
        }
    }

    suspend fun downloadSurahForOffline(surahNumber: Int): Result<Int> {
        val result = QuranApiClient.fetchSurahUthmaniAyahs(surahNumber)
        return result.map { ayahs ->
            quranDao.upsertAyahs(ayahs)
            val existing = quranDao.getSurah(surahNumber)
            if (existing != null) {
                quranDao.upsertSurah(
                    existing.copy(
                        isDownloaded = true,
                        downloadedAtMillis = System.currentTimeMillis(),
                        sourceAttribution = QuranApiClient.SOURCE_ATTRIBUTION
                    )
                )
            }
            ayahs.size
        }
    }

    suspend fun addBookmark(
        surahNumber: Int,
        englishName: String,
        arabicName: String,
        ayahNumber: Int,
        pageNumber: Int,
        note: String = ""
    ) {
        quranDao.insertBookmark(
            QuranBookmarkEntity(
                surahNumber = surahNumber,
                surahEnglishName = englishName,
                surahArabicName = arabicName,
                ayahNumber = ayahNumber,
                pageNumber = pageNumber,
                note = note
            )
        )
    }

    suspend fun removeBookmark(id: Long) = quranDao.deleteBookmark(id)

    suspend fun saveLastReadingPosition(surah: Int, ayah: Int, page: Int) =
        preferencesDataSource.setLastQuranPosition(surah, ayah, page)

    suspend fun setDailyQuranGoal(pages: Int) =
        preferencesDataSource.setDailyQuranGoal(pages)

    suspend fun logQuranPagesToday(pagesToAddOrSet: Int, goalPages: Int, addMode: Boolean = true) {
        val todayIso = LocalDate.now().toString()
        val existing = quranDao.getReadingLog(todayIso)
        val total = if (addMode) {
            ((existing?.pagesRead ?: 0) + pagesToAddOrSet).coerceAtLeast(0)
        } else {
            pagesToAddOrSet.coerceAtLeast(0)
        }
        quranDao.upsertReadingLog(
            QuranReadingLogEntity(
                dateIso = todayIso,
                pagesRead = total,
                goalPages = goalPages,
                isManualEntry = true,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    // Hadith
    suspend fun setHadithFavorite(id: String, favorite: Boolean) =
        hadithDao.setFavorite(id, favorite)

    suspend fun setHadithSavedOffline(id: String, saved: Boolean) =
        hadithDao.setSavedOffline(id, saved)

    // Dhikr
    suspend fun setDailyDhikrGoal(count: Int) = preferencesDataSource.setDailyDhikrGoal(count)

    suspend fun addCustomDhikrPreset(arabic: String, transliteration: String, meaning: String, target: Int) {
        val id = "custom_${System.currentTimeMillis()}"
        dhikrDao.upsertPreset(
            DhikrPresetEntity(
                id = id,
                arabicText = arabic.trim(),
                transliteration = transliteration.trim(),
                meaning = meaning.trim(),
                defaultTarget = target.coerceAtLeast(1),
                isCustom = true,
                sortOrder = 50
            )
        )
    }

    suspend fun deleteCustomDhikrPreset(id: String) = dhikrDao.deleteCustomPreset(id)

    suspend fun saveDhikrSession(preset: DhikrPresetEntity, count: Int, target: Int) {
        if (count <= 0) return
        dhikrDao.insertSession(
            DhikrSessionEntity(
                presetId = preset.id,
                label = preset.transliteration,
                arabicText = preset.arabicText,
                count = count,
                target = target,
                dateIso = LocalDate.now().toString(),
                completedAtMillis = System.currentTimeMillis()
            )
        )
    }

    // Reminders
    suspend fun setReminderFavorite(id: String, favorite: Boolean) =
        reminderDao.setFavorite(id, favorite)

    suspend fun setReminderEnabled(id: String, enabled: Boolean) =
        reminderDao.setEnabled(id, enabled)

    suspend fun setReminderTime(id: String, minuteOfDay: Int) =
        reminderDao.setReminderTime(id, minuteOfDay)

    // Salah & Location
    suspend fun setLocation(lat: Double, lon: Double, label: String) {
        preferencesDataSource.setLocation(lat, lon, label)
        enforcementEngine.reconcile("salah_location_updated")
    }

    suspend fun setPrayerCalculation(method: PrayerCalcMethodPref, asr: AsrMadhabPref, hijriAdj: Int) {
        preferencesDataSource.setPrayerCalculation(method, asr, hijriAdj)
        enforcementEngine.reconcile("salah_method_updated")
    }

    suspend fun setAutoSalahScheduling(enabled: Boolean) {
        preferencesDataSource.setAutoSalahScheduling(enabled)
        enforcementEngine.reconcile("salah_auto_toggled")
    }

    suspend fun saveSalahSchedule(schedule: SalahFocusScheduleEntity) {
        salahScheduleDao.upsert(schedule)
        enforcementEngine.reconcile("salah_schedule_saved")
    }

    suspend fun toggleSalahSchedule(id: Long, enabled: Boolean) {
        salahScheduleDao.setEnabled(id, enabled, System.currentTimeMillis())
        enforcementEngine.reconcile("salah_schedule_toggled")
    }

    suspend fun deleteSalahSchedule(id: Long) {
        salahScheduleDao.deleteById(id)
        enforcementEngine.reconcile("salah_schedule_deleted")
    }

    // Digital Detox
    suspend fun recordDetoxSession(
        title: String,
        presetType: String,
        startMillis: Long,
        durationMinutes: Int,
        packagesCsv: String
    ): Long = detoxSessionDao.insert(
        DetoxSessionEntity(
            title = title,
            presetType = presetType,
            startTimeMillis = startMillis,
            endTimeMillis = startMillis + durationMinutes * 60_000L,
            durationMinutes = durationMinutes,
            targetPackagesCsv = packagesCsv,
            status = "ACTIVE"
        )
    )

    suspend fun markDetoxStatus(id: Long, status: String) {
        detoxSessionDao.updateStatus(
            id = id,
            status = status,
            completedAt = if (status == "COMPLETED") System.currentTimeMillis() else null
        )
    }

    // General & Discipline Score preferences
    suspend fun updateGeneralSettings(
        languageCode: String? = null,
        arabicFontScaleSp: Int? = null,
        notificationsEnabled: Boolean? = null,
        vibrationEnabled: Boolean? = null,
        defaultFocusMinutes: Int? = null,
        strictModeDefault: Boolean? = null
    ) = preferencesDataSource.setGeneralSettings(
        languageCode, arabicFontScaleSp, notificationsEnabled, vibrationEnabled, defaultFocusMinutes, strictModeDefault
    )

    suspend fun updateDisciplineScoreSettings(
        enabled: Boolean,
        weightFocus: Int,
        weightLimits: Int,
        weightQuran: Int,
        weightDhikr: Int
    ) = preferencesDataSource.setDisciplineScoreSettings(
        enabled, weightFocus, weightLimits, weightQuran, weightDhikr
    )

    // Backup & Restore
    suspend fun exportBackupJson(): String = backupRestoreManager.exportToJson()
    suspend fun importBackupJson(rawJson: String): Result<BackupImportSummary> =
        backupRestoreManager.importFromJson(rawJson)
}
