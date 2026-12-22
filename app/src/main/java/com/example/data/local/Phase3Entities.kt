package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "quran_surahs_cache")
data class QuranSurahCacheEntity(
    @PrimaryKey val number: Int,
    val arabicName: String,
    val englishName: String,
    val englishTranslation: String,
    val revelationType: String,
    val numberOfAyahs: Int,
    val juzStart: Int,
    val isDownloaded: Boolean = false,
    val sourceAttribution: String = "AlQuran Cloud (Tanzil Uthmani)",
    val downloadedAtMillis: Long = 0L
)

@Entity(tableName = "quran_ayahs_cache", primaryKeys = ["surahNumber", "numberInSurah"])
data class QuranAyahCacheEntity(
    val surahNumber: Int,
    val numberInSurah: Int,
    val numberGlobal: Int,
    val juz: Int,
    val page: Int,
    val arabicText: String
)

@Entity(tableName = "quran_bookmarks")
data class QuranBookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val surahNumber: Int,
    val surahEnglishName: String,
    val surahArabicName: String,
    val ayahNumber: Int,
    val pageNumber: Int,
    val note: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "quran_reading_logs")
data class QuranReadingLogEntity(
    @PrimaryKey val dateIso: String,
    val pagesRead: Int,
    val goalPages: Int,
    val isManualEntry: Boolean = true,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "hadith_entries")
data class HadithEntryEntity(
    @PrimaryKey val id: String,
    val arabicText: String,
    val englishTranslation: String,
    val collection: String,
    val reference: String,
    val grading: String,
    val topic: String,
    val isFavorite: Boolean = false,
    val isSavedOffline: Boolean = true
)

@Entity(tableName = "dhikr_presets")
data class DhikrPresetEntity(
    @PrimaryKey val id: String,
    val arabicText: String,
    val transliteration: String,
    val meaning: String,
    val defaultTarget: Int,
    val isCustom: Boolean = false,
    val sortOrder: Int = 0
)

@Entity(tableName = "dhikr_sessions")
data class DhikrSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val presetId: String,
    val label: String,
    val arabicText: String,
    val count: Int,
    val target: Int,
    val dateIso: String,
    val completedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "islamic_reminders")
data class IslamicReminderEntity(
    @PrimaryKey val id: String,
    val category: String,
    val title: String,
    val body: String,
    val arabicQuote: String = "",
    val sourceCitation: String = "",
    val isFavorite: Boolean = false,
    val isEnabled: Boolean = true,
    val reminderMinuteOfDay: Int = 8 * 60
)

@Entity(tableName = "salah_focus_schedules")
data class SalahFocusScheduleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val anchorType: String,
    val startOffsetMinutes: Int,
    val durationMinutes: Int,
    val daysOfWeekCsv: String,
    val targetPackagesCsv: String,
    val isEnabled: Boolean = true,
    val isCurrentlyActive: Boolean = false,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "detox_sessions")
data class DetoxSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val presetType: String,
    val startTimeMillis: Long,
    val endTimeMillis: Long,
    val durationMinutes: Int,
    val targetPackagesCsv: String,
    val status: String,
    val completedAtMillis: Long? = null
)
