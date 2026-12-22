package com.example.integration.enforcement

import com.example.data.local.ScheduledRestrictionEntity
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Pure Kotlin evaluator for daily, weekday-filtered, and overnight restriction schedules.
 */
object ScheduleEvaluator {

    /**
     * ISO day values: 1=Mon, 2=Tue, 3=Wed, 4=Thu, 5=Fri, 6=Sat, 7=Sun.
     */
    fun parseDaysCsv(csv: String): Set<Int> {
        return csv.split(",")
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it in 1..7 }
            .toSet()
    }

    fun parsePackagesCsv(csv: String): List<String> {
        return csv.split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
    }

    fun isScheduleActiveAt(
        schedule: ScheduledRestrictionEntity,
        nowMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Boolean {
        if (!schedule.isEnabled) return false
        val allowedDays = parseDaysCsv(schedule.daysOfWeekCsv)
        if (allowedDays.isEmpty()) return false

        val localDateTime = LocalDateTime.ofInstant(Instant.ofEpochMilli(nowMillis), zoneId)
        val minuteOfDay = localDateTime.hour * 60 + localDateTime.minute
        val todayIso = localDateTime.dayOfWeek.value
        val yesterdayIso = localDateTime.minusDays(1).dayOfWeek.value

        val start = schedule.startMinuteOfDay.coerceIn(0, 1439)
        val end = schedule.endMinuteOfDay.coerceIn(0, 1439)

        return if (start == end) {
            // 24-hour window on allowed days
            todayIso in allowedDays
        } else if (start < end) {
            // Same-day window (e.g., 08:00 -> 12:00)
            todayIso in allowedDays && minuteOfDay >= start && minuteOfDay < end
        } else {
            // Overnight window (e.g., 22:00 -> 06:00)
            (todayIso in allowedDays && minuteOfDay >= start) ||
                (yesterdayIso in allowedDays && minuteOfDay < end)
        }
    }

    fun formatMinuteOfDay(minuteOfDay: Int): String {
        val clamped = minuteOfDay.coerceIn(0, 1439)
        val hour24 = clamped / 60
        val minute = clamped % 60
        val amPm = if (hour24 < 12) "AM" else "PM"
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        return String.format("%d:%02d %s", hour12, minute, amPm)
    }

    fun formatDaysSummary(daysCsv: String): String {
        val days = parseDaysCsv(daysCsv).sorted()
        if (days.size == 7) return "Every day"
        if (days == listOf(1, 2, 3, 4, 5)) return "Weekdays"
        if (days == listOf(6, 7)) return "Weekends"
        val labels = mapOf(
            DayOfWeek.MONDAY.value to "Mon",
            DayOfWeek.TUESDAY.value to "Tue",
            DayOfWeek.WEDNESDAY.value to "Wed",
            DayOfWeek.THURSDAY.value to "Thu",
            DayOfWeek.FRIDAY.value to "Fri",
            DayOfWeek.SATURDAY.value to "Sat",
            DayOfWeek.SUNDAY.value to "Sun"
        )
        return days.mapNotNull { labels[it] }.joinToString(", ").ifBlank { "No days" }
    }
}
