package com.example.domain.model

enum class SalahName(val displayName: String, val arabicName: String) {
    FAJR("Fajr", "الفجر"),
    SUNRISE("Sunrise", "الشروق"),
    DHUHR("Dhuhr", "الظهر"),
    ASR("Asr", "العصر"),
    MAGHRIB("Maghrib", "المغرب"),
    ISHA("Isha", "العشاء")
}

enum class SalahFocusAnchor(val displayName: String, val defaultOffsetMinutes: Int, val defaultDurationMinutes: Int) {
    AFTER_FAJR("After Fajr (Study / Qur'an)", 15, 60),
    FAJR_TO_DHUHR("Fajr to Dhuhr", 0, 360),
    BEFORE_DHUHR("Before Dhuhr (Deep Work)", -60, 50),
    DHUHR_TO_ASR("Dhuhr to Asr", 15, 180),
    AFTER_ASR("After Asr (Reading)", 15, 60),
    ASR_TO_MAGHRIB("Asr to Maghrib", 15, 120),
    AFTER_ISHA("After Isha (Digital Detox)", 30, 120)
}

data class SalahTimeEntry(
    val name: SalahName,
    val timeMillis: Long,
    val formattedTime: String,
    val isNext: Boolean = false,
    val isPast: Boolean = false
)

data class DailySalahSchedule(
    val prayers: List<SalahTimeEntry> = emptyList(),
    val nextPrayer: SalahTimeEntry? = null,
    val countdownMillis: Long = 0L,
    val hijriDateLabel: String = "",
    val gregorianDateLabel: String = "",
    val locationLabel: String = "",
    val calculationMethodLabel: String = "",
    val asrMethodLabel: String = ""
)

enum class ReminderCategory(val label: String) {
    QURAN("Qur'an"),
    HADITH("Hadith"),
    DHIKR("Dhikr"),
    SALAH("Salah"),
    TIME_MANAGEMENT("Time Management"),
    GOOD_CHARACTER("Good Character"),
    PERSONAL_DISCIPLINE("Personal Discipline")
}

enum class StatsRange(val label: String, val days: Int) {
    DAILY("Today", 1),
    WEEKLY("7 Days", 7),
    MONTHLY("30 Days", 30)
}

data class DisciplineScoreBreakdown(
    val totalScore: Int = 0,
    val focusComponent: Int = 0,
    val limitsComponent: Int = 0,
    val quranComponent: Int = 0,
    val dhikrComponent: Int = 0,
    val explanation: String = "Optional productivity indicator only — NOT a measure of faith, piety, or standing before Allah."
)

data class RemovalCooldownState(
    val isRequested: Boolean = false,
    val requestedAtMillis: Long = 0L,
    val unlocksAtMillis: Long = 0L,
    val remainingMillis: Long = 0L,
    val isUnlocked: Boolean = false
) {
    companion object {
        const val COOLDOWN_DURATION_MILLIS: Long = 6L * 60L * 60L * 1000L // 6 hours

        fun fromRequestedAt(requestedAtMillis: Long, nowMillis: Long): RemovalCooldownState {
            if (requestedAtMillis <= 0L) return RemovalCooldownState()
            val unlocksAt = requestedAtMillis + COOLDOWN_DURATION_MILLIS
            val remaining = (unlocksAt - nowMillis).coerceAtLeast(0L)
            return RemovalCooldownState(
                isRequested = true,
                requestedAtMillis = requestedAtMillis,
                unlocksAtMillis = unlocksAt,
                remainingMillis = remaining,
                isUnlocked = remaining == 0L
            )
        }
    }
}
