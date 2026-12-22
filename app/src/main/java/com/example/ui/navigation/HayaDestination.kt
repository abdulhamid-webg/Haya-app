package com.example.ui.navigation

/**
 * Clean, centralized route registry for Navigation Compose (Phases 1, 2 & 3).
 */
object HayaDestination {
    // Phase 1 routes
    const val ONBOARDING = "onboarding"
    const val RECONNECT = "reconnect"
    const val DASHBOARD = "dashboard"
    const val APPS = "apps"
    const val USAGE_ACCESS = "usage_access"
    const val SETTINGS = "settings"
    const val SETTINGS_SHIZUKU = "settings_shizuku"
    const val SETTINGS_PERMISSIONS = "settings_permissions"
    const val SETTINGS_APP_INFO = "settings_app_info"
    const val SETTINGS_THEME = "settings_theme"
    const val SETTINGS_PRIVACY = "settings_privacy"
    const val SETTINGS_ABOUT = "settings_about"

    // Phase 2 routes
    const val DEVICE_OWNER = "settings_device_owner"
    const val SELF_PROTECTION = "settings_self_protection"
    const val APP_MANAGER = "app_manager"
    const val APP_TIME_LIMITS = "app_time_limits"
    const val FOCUS_MODE = "focus_mode"
    const val STRICT_FOCUS_MODE = "strict_focus_mode"
    const val SCHEDULES = "schedules"
    const val RESTRICTION_HISTORY = "settings_restriction_history"
    const val INTERVENTION = "intervention"

    // Phase 3 top-level & secondary routes
    const val QURAN = "quran"
    const val QURAN_READER = "quran_reader/{surahNumber}"
    const val FOCUS_HUB = "focus_hub"
    const val STATS = "stats"
    const val SALAH_TIMES = "salah_times"
    const val HADITH = "hadith"
    const val DHIKR = "dhikr"
    const val REMINDERS = "reminders"
    const val DIGITAL_DETOX = "digital_detox"
    const val BACKUP_RESTORE = "settings_backup_restore"
    const val ISLAMIC_SETTINGS = "settings_islamic"

    fun quranReaderRoute(surahNumber: Int): String = "quran_reader/$surahNumber"
}
