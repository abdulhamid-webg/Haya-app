package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        SelectedAppEntity::class,
        ManagedAppEntity::class,
        AppTimeLimitEntity::class,
        FocusSessionEntity::class,
        FocusSessionPackageEntity::class,
        ScheduledRestrictionEntity::class,
        RestrictionHistoryEntity::class,
        SelfProtectionEntity::class,
        QuranSurahCacheEntity::class,
        QuranAyahCacheEntity::class,
        QuranBookmarkEntity::class,
        QuranReadingLogEntity::class,
        HadithEntryEntity::class,
        DhikrPresetEntity::class,
        DhikrSessionEntity::class,
        IslamicReminderEntity::class,
        SalahFocusScheduleEntity::class,
        DetoxSessionEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class HayaDatabase : RoomDatabase() {
    abstract fun selectedAppDao(): SelectedAppDao
    abstract fun managedAppDao(): ManagedAppDao
    abstract fun appTimeLimitDao(): AppTimeLimitDao
    abstract fun focusSessionDao(): FocusSessionDao
    abstract fun scheduledRestrictionDao(): ScheduledRestrictionDao
    abstract fun restrictionHistoryDao(): RestrictionHistoryDao
    abstract fun selfProtectionDao(): SelfProtectionDao
    abstract fun quranDao(): QuranDao
    abstract fun hadithDao(): HadithDao
    abstract fun dhikrDao(): DhikrDao
    abstract fun islamicReminderDao(): IslamicReminderDao
    abstract fun salahFocusScheduleDao(): SalahFocusScheduleDao
    abstract fun detoxSessionDao(): DetoxSessionDao

    companion object {
        @Volatile
        private var INSTANCE: HayaDatabase? = null

        /**
         * Non-destructive migration from Phase 1 (v1) to Phase 2 (v2).
         * Preserves all existing selected_apps records.
         */
        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `managed_apps` (
                        `packageName` TEXT NOT NULL,
                        `appLabel` TEXT NOT NULL,
                        `isSystemApp` INTEGER NOT NULL,
                        `isProtected` INTEGER NOT NULL,
                        `isSuspendedByHaya` INTEGER NOT NULL,
                        `suspensionReason` TEXT,
                        `lastAttemptSucceeded` INTEGER NOT NULL,
                        `lastError` TEXT,
                        `updatedAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`packageName`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `app_time_limits` (
                        `packageName` TEXT NOT NULL,
                        `appLabel` TEXT NOT NULL,
                        `dailyLimitMinutes` INTEGER NOT NULL,
                        `isEnabled` INTEGER NOT NULL,
                        `todayUsageMillis` INTEGER NOT NULL,
                        `lastResetDateIso` TEXT NOT NULL,
                        `isLimitSuspended` INTEGER NOT NULL,
                        `updatedAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`packageName`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `focus_sessions` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `mode` TEXT NOT NULL,
                        `startTimeMillis` INTEGER NOT NULL,
                        `endTimeMillis` INTEGER NOT NULL,
                        `durationMinutes` INTEGER NOT NULL,
                        `status` TEXT NOT NULL,
                        `strictLockActive` INTEGER NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `focus_session_packages` (
                        `sessionId` INTEGER NOT NULL,
                        `packageName` TEXT NOT NULL,
                        `appLabel` TEXT NOT NULL,
                        PRIMARY KEY(`sessionId`, `packageName`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `scheduled_restrictions` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `title` TEXT NOT NULL,
                        `startMinuteOfDay` INTEGER NOT NULL,
                        `endMinuteOfDay` INTEGER NOT NULL,
                        `daysOfWeekCsv` TEXT NOT NULL,
                        `targetPackagesCsv` TEXT NOT NULL,
                        `isEnabled` INTEGER NOT NULL,
                        `triggerFocusMode` INTEGER NOT NULL,
                        `isCurrentlyActive` INTEGER NOT NULL,
                        `updatedAtMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `restriction_history` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `timestampMillis` INTEGER NOT NULL,
                        `category` TEXT NOT NULL,
                        `packageName` TEXT,
                        `appLabel` TEXT,
                        `action` TEXT NOT NULL,
                        `succeeded` INTEGER NOT NULL,
                        `details` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `self_protection_state` (
                        `id` INTEGER NOT NULL,
                        `desiredUninstallBlocked` INTEGER NOT NULL,
                        `verifiedUninstallBlocked` INTEGER NOT NULL,
                        `lastVerifiedAtMillis` INTEGER NOT NULL,
                        `lastError` TEXT,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        /**
         * Non-destructive migration from Phase 2 (v2) to Phase 3 (v3).
         * Preserves all Phase 1 and Phase 2 user records intact.
         */
        val MIGRATION_2_3: Migration = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `quran_surahs_cache` (
                        `number` INTEGER NOT NULL,
                        `arabicName` TEXT NOT NULL,
                        `englishName` TEXT NOT NULL,
                        `englishTranslation` TEXT NOT NULL,
                        `revelationType` TEXT NOT NULL,
                        `numberOfAyahs` INTEGER NOT NULL,
                        `juzStart` INTEGER NOT NULL,
                        `isDownloaded` INTEGER NOT NULL,
                        `sourceAttribution` TEXT NOT NULL,
                        `downloadedAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`number`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `quran_ayahs_cache` (
                        `surahNumber` INTEGER NOT NULL,
                        `numberInSurah` INTEGER NOT NULL,
                        `numberGlobal` INTEGER NOT NULL,
                        `juz` INTEGER NOT NULL,
                        `page` INTEGER NOT NULL,
                        `arabicText` TEXT NOT NULL,
                        PRIMARY KEY(`surahNumber`, `numberInSurah`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `quran_bookmarks` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `surahNumber` INTEGER NOT NULL,
                        `surahEnglishName` TEXT NOT NULL,
                        `surahArabicName` TEXT NOT NULL,
                        `ayahNumber` INTEGER NOT NULL,
                        `pageNumber` INTEGER NOT NULL,
                        `note` TEXT NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `quran_reading_logs` (
                        `dateIso` TEXT NOT NULL,
                        `pagesRead` INTEGER NOT NULL,
                        `goalPages` INTEGER NOT NULL,
                        `isManualEntry` INTEGER NOT NULL,
                        `updatedAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`dateIso`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `hadith_entries` (
                        `id` TEXT NOT NULL,
                        `arabicText` TEXT NOT NULL,
                        `englishTranslation` TEXT NOT NULL,
                        `collection` TEXT NOT NULL,
                        `reference` TEXT NOT NULL,
                        `grading` TEXT NOT NULL,
                        `topic` TEXT NOT NULL,
                        `isFavorite` INTEGER NOT NULL,
                        `isSavedOffline` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `dhikr_presets` (
                        `id` TEXT NOT NULL,
                        `arabicText` TEXT NOT NULL,
                        `transliteration` TEXT NOT NULL,
                        `meaning` TEXT NOT NULL,
                        `defaultTarget` INTEGER NOT NULL,
                        `isCustom` INTEGER NOT NULL,
                        `sortOrder` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `dhikr_sessions` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `presetId` TEXT NOT NULL,
                        `label` TEXT NOT NULL,
                        `arabicText` TEXT NOT NULL,
                        `count` INTEGER NOT NULL,
                        `target` INTEGER NOT NULL,
                        `dateIso` TEXT NOT NULL,
                        `completedAtMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `islamic_reminders` (
                        `id` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `body` TEXT NOT NULL,
                        `arabicQuote` TEXT NOT NULL,
                        `sourceCitation` TEXT NOT NULL,
                        `isFavorite` INTEGER NOT NULL,
                        `isEnabled` INTEGER NOT NULL,
                        `reminderMinuteOfDay` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `salah_focus_schedules` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `title` TEXT NOT NULL,
                        `anchorType` TEXT NOT NULL,
                        `startOffsetMinutes` INTEGER NOT NULL,
                        `durationMinutes` INTEGER NOT NULL,
                        `daysOfWeekCsv` TEXT NOT NULL,
                        `targetPackagesCsv` TEXT NOT NULL,
                        `isEnabled` INTEGER NOT NULL,
                        `isCurrentlyActive` INTEGER NOT NULL,
                        `updatedAtMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `detox_sessions` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `title` TEXT NOT NULL,
                        `presetType` TEXT NOT NULL,
                        `startTimeMillis` INTEGER NOT NULL,
                        `endTimeMillis` INTEGER NOT NULL,
                        `durationMinutes` INTEGER NOT NULL,
                        `targetPackagesCsv` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `completedAtMillis` INTEGER
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): HayaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    HayaDatabase::class.java,
                    "haya_local.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
