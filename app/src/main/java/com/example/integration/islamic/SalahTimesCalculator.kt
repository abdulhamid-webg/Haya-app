package com.example.integration.islamic

import com.batoulapps.adhan.CalculationMethod
import com.batoulapps.adhan.CalculationParameters
import com.batoulapps.adhan.Coordinates
import com.batoulapps.adhan.Madhab
import com.batoulapps.adhan.PrayerTimes
import com.batoulapps.adhan.data.DateComponents
import com.example.data.local.SalahFocusScheduleEntity
import com.example.data.preferences.AsrMadhabPref
import com.example.data.preferences.HayaUserPreferences
import com.example.data.preferences.PrayerCalcMethodPref
import com.example.domain.model.DailySalahSchedule
import com.example.domain.model.SalahFocusAnchor
import com.example.domain.model.SalahName
import com.example.domain.model.SalahTimeEntry
import com.example.integration.enforcement.ScheduleEvaluator
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.chrono.HijrahDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoField
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Offline astronomical prayer-time calculator powered by com.batoulapps.adhan:adhan.
 * Never invents or hardcodes prayer times; computes directly from coordinates, date,
 * calculation method, and Asr madhab.
 */
object SalahTimesCalculator {

    private val hijriMonths = listOf(
        "Muharram", "Safar", "Rabi' al-Awwal", "Rabi' al-Thani",
        "Jumada al-Ula", "Jumada al-Akhirah", "Rajab", "Sha'ban",
        "Ramadan", "Shawwal", "Dhu al-Qi'dah", "Dhu al-Hijjah"
    )

    fun calculateFor(
        prefs: HayaUserPreferences,
        nowMillis: Long = System.currentTimeMillis()
    ): DailySalahSchedule {
        val zone = ZoneId.systemDefault()
        val localDate = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
        val coordinates = Coordinates(prefs.latitude, prefs.longitude)
        val params = buildParameters(prefs.prayerCalcMethod, prefs.asrMethod)
        val timeFmt = SimpleDateFormat("hh:mm a", Locale.getDefault())

        val todayComponents = DateComponents(localDate.year, localDate.monthValue, localDate.dayOfMonth)
        val todayTimes = PrayerTimes(coordinates, todayComponents, params)

        val entries = listOf(
            SalahName.FAJR to todayTimes.fajr.time,
            SalahName.SUNRISE to todayTimes.sunrise.time,
            SalahName.DHUHR to todayTimes.dhuhr.time,
            SalahName.ASR to todayTimes.asr.time,
            SalahName.MAGHRIB to todayTimes.maghrib.time,
            SalahName.ISHA to todayTimes.isha.time
        )

        val nextEntryIndex = entries.indexOfFirst { (name, time) ->
            name != SalahName.SUNRISE && time > nowMillis
        }

        val mapped = entries.mapIndexed { idx, (name, time) ->
            SalahTimeEntry(
                name = name,
                timeMillis = time,
                formattedTime = timeFmt.format(Date(time)),
                isNext = idx == nextEntryIndex,
                isPast = time <= nowMillis
            )
        }

        val nextPrayer = if (nextEntryIndex >= 0) {
            mapped[nextEntryIndex]
        } else {
            // After Isha — compute tomorrow's Fajr
            val tomorrow = localDate.plusDays(1)
            val tomorrowComp = DateComponents(tomorrow.year, tomorrow.monthValue, tomorrow.dayOfMonth)
            val tomorrowTimes = PrayerTimes(coordinates, tomorrowComp, params)
            SalahTimeEntry(
                name = SalahName.FAJR,
                timeMillis = tomorrowTimes.fajr.time,
                formattedTime = timeFmt.format(Date(tomorrowTimes.fajr.time)) + " (Tomorrow)",
                isNext = true,
                isPast = false
            )
        }

        val countdown = (nextPrayer.timeMillis - nowMillis).coerceAtLeast(0L)

        return DailySalahSchedule(
            prayers = mapped,
            nextPrayer = nextPrayer,
            countdownMillis = countdown,
            hijriDateLabel = formatHijriDate(localDate, prefs.hijriAdjustmentDays),
            gregorianDateLabel = localDate.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.getDefault())),
            locationLabel = prefs.locationLabel,
            calculationMethodLabel = prefs.prayerCalcMethod.label,
            asrMethodLabel = prefs.asrMethod.label
        )
    }

    fun formatHijriDate(localDate: LocalDate, adjustmentDays: Int = 0): String {
        return runCatching {
            val adjusted = localDate.plusDays(adjustmentDays.toLong())
            val hijrah = HijrahDate.from(adjusted)
            val day = hijrah.get(ChronoField.DAY_OF_MONTH)
            val monthIndex = (hijrah.get(ChronoField.MONTH_OF_YEAR) - 1).coerceIn(0, 11)
            val year = hijrah.get(ChronoField.YEAR)
            "$day ${hijriMonths[monthIndex]} $year AH"
        }.getOrElse { "" }
    }

    /**
     * Evaluates whether a Salah-based focus automation schedule is currently active.
     */
    fun isSalahScheduleActiveAt(
        schedule: SalahFocusScheduleEntity,
        salahSchedule: DailySalahSchedule,
        nowMillis: Long
    ): Boolean {
        if (!schedule.isEnabled) return false
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
        val enabledDays = ScheduleEvaluator.parseDaysCsv(schedule.daysOfWeekCsv)
        if (enabledDays.isNotEmpty() && dayOfWeek !in enabledDays) return false

        val byName = salahSchedule.prayers.associateBy { it.name }
        val anchor = SalahFocusAnchor.entries.firstOrNull { it.name == schedule.anchorType }
            ?: SalahFocusAnchor.AFTER_FAJR

        val (startMillis, endMillis) = when (anchor) {
            SalahFocusAnchor.AFTER_FAJR -> {
                val base = byName[SalahName.FAJR]?.timeMillis ?: return false
                val start = base + schedule.startOffsetMinutes * 60_000L
                start to (start + schedule.durationMinutes.coerceAtLeast(1) * 60_000L)
            }
            SalahFocusAnchor.FAJR_TO_DHUHR -> {
                val start = (byName[SalahName.FAJR]?.timeMillis ?: return false) + schedule.startOffsetMinutes * 60_000L
                val end = byName[SalahName.DHUHR]?.timeMillis ?: return false
                start to end
            }
            SalahFocusAnchor.BEFORE_DHUHR -> {
                val dhuhr = byName[SalahName.DHUHR]?.timeMillis ?: return false
                val start = dhuhr + schedule.startOffsetMinutes * 60_000L
                start to (start + schedule.durationMinutes.coerceAtLeast(1) * 60_000L)
            }
            SalahFocusAnchor.DHUHR_TO_ASR -> {
                val start = (byName[SalahName.DHUHR]?.timeMillis ?: return false) + schedule.startOffsetMinutes * 60_000L
                val end = byName[SalahName.ASR]?.timeMillis ?: return false
                start to end
            }
            SalahFocusAnchor.AFTER_ASR -> {
                val base = byName[SalahName.ASR]?.timeMillis ?: return false
                val start = base + schedule.startOffsetMinutes * 60_000L
                start to (start + schedule.durationMinutes.coerceAtLeast(1) * 60_000L)
            }
            SalahFocusAnchor.ASR_TO_MAGHRIB -> {
                val start = (byName[SalahName.ASR]?.timeMillis ?: return false) + schedule.startOffsetMinutes * 60_000L
                val end = byName[SalahName.MAGHRIB]?.timeMillis ?: return false
                start to end
            }
            SalahFocusAnchor.AFTER_ISHA -> {
                val base = byName[SalahName.ISHA]?.timeMillis ?: return false
                val start = base + schedule.startOffsetMinutes * 60_000L
                start to (start + schedule.durationMinutes.coerceAtLeast(1) * 60_000L)
            }
        }
        return nowMillis in startMillis until endMillis
    }

    private fun buildParameters(
        method: PrayerCalcMethodPref,
        asr: AsrMadhabPref
    ): CalculationParameters {
        val calc = when (method) {
            PrayerCalcMethodPref.MUSLIM_WORLD_LEAGUE -> CalculationMethod.MUSLIM_WORLD_LEAGUE
            PrayerCalcMethodPref.EGYPTIAN -> CalculationMethod.EGYPTIAN
            PrayerCalcMethodPref.KARACHI -> CalculationMethod.KARACHI
            PrayerCalcMethodPref.UMM_AL_QURA -> CalculationMethod.UMM_AL_QURA
            PrayerCalcMethodPref.DUBAI -> CalculationMethod.DUBAI
            PrayerCalcMethodPref.NORTH_AMERICA -> CalculationMethod.NORTH_AMERICA
            PrayerCalcMethodPref.KUWAIT -> CalculationMethod.KUWAIT
            PrayerCalcMethodPref.QATAR -> CalculationMethod.QATAR
            PrayerCalcMethodPref.SINGAPORE -> CalculationMethod.SINGAPORE
            PrayerCalcMethodPref.MOON_SIGHTING_COMMITTEE -> CalculationMethod.MOON_SIGHTING_COMMITTEE
        }
        return calc.parameters.apply {
            madhab = if (asr == AsrMadhabPref.HANAFI) Madhab.HANAFI else Madhab.SHAFI
        }
    }
}
