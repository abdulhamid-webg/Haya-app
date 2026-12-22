package com.example.domain

import com.example.data.preferences.HayaUserPreferences
import com.example.domain.model.DisciplineScoreBreakdown

/**
 * Computes the optional, user-configurable Haya Discipline Score.
 *
 * IMPORTANT: This is strictly a transparent personal productivity indicator based on
 * the user's own selected goals (Focus, App Limits, Qur'an pages, Dhikr count).
 * It is NOT a measure of faith, piety, sincerity, or standing before Allah.
 */
object DisciplineScoreCalculator {

    fun calculate(
        prefs: HayaUserPreferences,
        focusMinutesCompletedToday: Int,
        limitsWithinBudgetRatio: Float, // 0f..1f (1f if no limits exceeded)
        quranPagesToday: Int,
        dhikrCountToday: Int
    ): DisciplineScoreBreakdown {
        val totalWeight = (prefs.weightFocus + prefs.weightLimits + prefs.weightQuran + prefs.weightDhikr)
            .coerceAtLeast(1)

        val focusNorm = (focusMinutesCompletedToday.toFloat() / prefs.defaultFocusMinutes.coerceAtLeast(1))
            .coerceIn(0f, 1f)
        val limitsNorm = limitsWithinBudgetRatio.coerceIn(0f, 1f)
        val quranNorm = (quranPagesToday.toFloat() / prefs.dailyQuranGoalPages.coerceAtLeast(1))
            .coerceIn(0f, 1f)
        val dhikrNorm = (dhikrCountToday.toFloat() / prefs.dailyDhikrGoal.coerceAtLeast(1))
            .coerceIn(0f, 1f)

        val weighted = (
            focusNorm * prefs.weightFocus +
                limitsNorm * prefs.weightLimits +
                quranNorm * prefs.weightQuran +
                dhikrNorm * prefs.weightDhikr
            ) / totalWeight * 100f

        return DisciplineScoreBreakdown(
            totalScore = weighted.toInt().coerceIn(0, 100),
            focusComponent = (focusNorm * 100f).toInt(),
            limitsComponent = (limitsNorm * 100f).toInt(),
            quranComponent = (quranNorm * 100f).toInt(),
            dhikrComponent = (dhikrNorm * 100f).toInt()
        )
    }
}
