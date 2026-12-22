package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface QuranDao {
    @Query("SELECT * FROM quran_surahs_cache ORDER BY number ASC")
    fun observeSurahs(): Flow<List<QuranSurahCacheEntity>>

    @Query("SELECT * FROM quran_surahs_cache ORDER BY number ASC")
    suspend fun getAllSurahs(): List<QuranSurahCacheEntity>

    @Query("SELECT * FROM quran_surahs_cache WHERE number = :surahNumber LIMIT 1")
    suspend fun getSurah(surahNumber: Int): QuranSurahCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSurahs(surahs: List<QuranSurahCacheEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSurah(surah: QuranSurahCacheEntity)

    @Query("SELECT * FROM quran_ayahs_cache WHERE surahNumber = :surahNumber ORDER BY numberInSurah ASC")
    fun observeAyahsForSurah(surahNumber: Int): Flow<List<QuranAyahCacheEntity>>

    @Query("SELECT * FROM quran_ayahs_cache WHERE surahNumber = :surahNumber ORDER BY numberInSurah ASC")
    suspend fun getAyahsForSurah(surahNumber: Int): List<QuranAyahCacheEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAyahs(ayahs: List<QuranAyahCacheEntity>)

    @Query("SELECT * FROM quran_bookmarks ORDER BY createdAtMillis DESC")
    fun observeBookmarks(): Flow<List<QuranBookmarkEntity>>

    @Query("SELECT * FROM quran_bookmarks ORDER BY createdAtMillis DESC")
    suspend fun getAllBookmarks(): List<QuranBookmarkEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmark(bookmark: QuranBookmarkEntity): Long

    @Query("DELETE FROM quran_bookmarks WHERE id = :id")
    suspend fun deleteBookmark(id: Long)

    @Query("SELECT * FROM quran_reading_logs ORDER BY dateIso DESC")
    fun observeReadingLogs(): Flow<List<QuranReadingLogEntity>>

    @Query("SELECT * FROM quran_reading_logs ORDER BY dateIso DESC")
    suspend fun getAllReadingLogs(): List<QuranReadingLogEntity>

    @Query("SELECT * FROM quran_reading_logs WHERE dateIso = :dateIso LIMIT 1")
    suspend fun getReadingLog(dateIso: String): QuranReadingLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReadingLog(log: QuranReadingLogEntity)
}

@Dao
interface HadithDao {
    @Query("SELECT * FROM hadith_entries ORDER BY collection ASC, reference ASC")
    fun observeAll(): Flow<List<HadithEntryEntity>>

    @Query("SELECT COUNT(*) FROM hadith_entries")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entries: List<HadithEntryEntity>)

    @Query("UPDATE hadith_entries SET isFavorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: String, favorite: Boolean)

    @Query("UPDATE hadith_entries SET isSavedOffline = :saved WHERE id = :id")
    suspend fun setSavedOffline(id: String, saved: Boolean)
}

@Dao
interface DhikrDao {
    @Query("SELECT * FROM dhikr_presets ORDER BY isCustom ASC, sortOrder ASC, transliteration ASC")
    fun observePresets(): Flow<List<DhikrPresetEntity>>

    @Query("SELECT COUNT(*) FROM dhikr_presets")
    suspend fun presetCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPresets(presets: List<DhikrPresetEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPreset(preset: DhikrPresetEntity)

    @Query("DELETE FROM dhikr_presets WHERE id = :id AND isCustom = 1")
    suspend fun deleteCustomPreset(id: String)

    @Query("SELECT * FROM dhikr_sessions ORDER BY completedAtMillis DESC")
    fun observeSessions(): Flow<List<DhikrSessionEntity>>

    @Query("SELECT * FROM dhikr_sessions ORDER BY completedAtMillis DESC")
    suspend fun getAllSessions(): List<DhikrSessionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: DhikrSessionEntity): Long
}

@Dao
interface IslamicReminderDao {
    @Query("SELECT * FROM islamic_reminders ORDER BY category ASC, id ASC")
    fun observeAll(): Flow<List<IslamicReminderEntity>>

    @Query("SELECT COUNT(*) FROM islamic_reminders")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(reminders: List<IslamicReminderEntity>)

    @Query("UPDATE islamic_reminders SET isFavorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: String, favorite: Boolean)

    @Query("UPDATE islamic_reminders SET isEnabled = :enabled WHERE id = :id")
    suspend fun setEnabled(id: String, enabled: Boolean)

    @Query("UPDATE islamic_reminders SET reminderMinuteOfDay = :minuteOfDay WHERE id = :id")
    suspend fun setReminderTime(id: String, minuteOfDay: Int)
}

@Dao
interface SalahFocusScheduleDao {
    @Query("SELECT * FROM salah_focus_schedules ORDER BY updatedAtMillis DESC")
    fun observeAll(): Flow<List<SalahFocusScheduleEntity>>

    @Query("SELECT * FROM salah_focus_schedules ORDER BY updatedAtMillis DESC")
    suspend fun getAll(): List<SalahFocusScheduleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(schedule: SalahFocusScheduleEntity): Long

    @Query("UPDATE salah_focus_schedules SET isEnabled = :enabled, updatedAtMillis = :updatedAt WHERE id = :id")
    suspend fun setEnabled(id: Long, enabled: Boolean, updatedAt: Long)

    @Query("UPDATE salah_focus_schedules SET isCurrentlyActive = :active, updatedAtMillis = :updatedAt WHERE id = :id")
    suspend fun setCurrentlyActive(id: Long, active: Boolean, updatedAt: Long)

    @Query("DELETE FROM salah_focus_schedules WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface DetoxSessionDao {
    @Query("SELECT * FROM detox_sessions ORDER BY startTimeMillis DESC")
    fun observeAll(): Flow<List<DetoxSessionEntity>>

    @Query("SELECT * FROM detox_sessions ORDER BY startTimeMillis DESC")
    suspend fun getAll(): List<DetoxSessionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(session: DetoxSessionEntity): Long

    @Query("UPDATE detox_sessions SET status = :status, completedAtMillis = :completedAt WHERE id = :id")
    suspend fun updateStatus(id: Long, status: String, completedAt: Long?)
}
