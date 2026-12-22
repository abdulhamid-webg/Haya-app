package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.AppContainer
import com.example.data.local.DetoxSessionEntity
import com.example.data.local.DhikrPresetEntity
import com.example.data.local.DhikrSessionEntity
import com.example.data.local.HadithEntryEntity
import com.example.data.local.IslamicReminderEntity
import com.example.data.local.QuranAyahCacheEntity
import com.example.data.local.QuranBookmarkEntity
import com.example.data.local.QuranReadingLogEntity
import com.example.data.local.QuranSurahCacheEntity
import com.example.data.local.SalahFocusScheduleEntity
import com.example.data.preferences.AsrMadhabPref
import com.example.data.preferences.HayaUserPreferences
import com.example.data.preferences.PrayerCalcMethodPref
import com.example.data.repository.Phase3Repository
import com.example.domain.model.DailySalahSchedule
import com.example.integration.islamic.SalahTimesCalculator
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

data class Phase3UiState(
    val preferences: HayaUserPreferences = HayaUserPreferences(),
    val salahSchedule: DailySalahSchedule = DailySalahSchedule(),
    val surahs: List<QuranSurahCacheEntity> = emptyList(),
    val bookmarks: List<QuranBookmarkEntity> = emptyList(),
    val readingLogs: List<QuranReadingLogEntity> = emptyList(),
    val hadiths: List<HadithEntryEntity> = emptyList(),
    val dhikrPresets: List<DhikrPresetEntity> = emptyList(),
    val dhikrSessions: List<DhikrSessionEntity> = emptyList(),
    val reminders: List<IslamicReminderEntity> = emptyList(),
    val salahFocusSchedules: List<SalahFocusScheduleEntity> = emptyList(),
    val detoxSessions: List<DetoxSessionEntity> = emptyList(),
    val isLoadingQuran: Boolean = false,
    val bannerMessage: String? = null,
    val nowMillis: Long = System.currentTimeMillis()
) {
    val todayIso: String get() = LocalDate.now().toString()

    val todayQuranPages: Int
        get() = readingLogs.firstOrNull { it.dateIso == todayIso }?.pagesRead ?: 0

    val quranRemainingPages: Int
        get() = (preferences.dailyQuranGoalPages - todayQuranPages).coerceAtLeast(0)

    val quranStreakDays: Int
        get() {
            if (readingLogs.isEmpty()) return 0
            val doneDates = readingLogs.filter { it.pagesRead >= it.goalPages.coerceAtLeast(1) }
                .map { it.dateIso }
                .toSet()
            var streak = 0
            var cursor = LocalDate.now()
            // Allow counting backwards from today or yesterday if today isn't finished yet
            if (cursor.toString() !in doneDates) {
                cursor = cursor.minusDays(1)
            }
            while (cursor.toString() in doneDates) {
                streak++
                cursor = cursor.minusDays(1)
            }
            return streak
        }

    val todayDhikrCount: Int
        get() = dhikrSessions.filter { it.dateIso == todayIso }.sumOf { it.count }

    val weeklyDhikrCount: Int
        get() {
            val cutoff = LocalDate.now().minusDays(6).toString()
            return dhikrSessions.filter { it.dateIso >= cutoff }.sumOf { it.count }
        }

    val dailyHadith: HadithEntryEntity?
        get() {
            if (hadiths.isEmpty()) return null
            val dayOfYear = LocalDate.now().dayOfYear
            return hadiths[dayOfYear % hadiths.size]
        }

    val dailyReminder: IslamicReminderEntity?
        get() {
            val active = reminders.filter { it.isEnabled }.ifEmpty { reminders }
            if (active.isEmpty()) return null
            val dayOfYear = LocalDate.now().dayOfYear
            return active[dayOfYear % active.size]
        }
}

class Phase3ViewModel(
    private val repository: Phase3Repository
) : ViewModel() {

    private val _isLoadingQuran = MutableStateFlow(false)
    private val _bannerMessage = MutableStateFlow<String?>(null)

    private val ticker = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(1_000L)
        }
    }

    val uiState: StateFlow<Phase3UiState> = combine(
        repository.preferences,
        repository.surahs,
        repository.bookmarks,
        repository.readingLogs,
        repository.hadiths,
        repository.dhikrPresets,
        repository.dhikrSessions,
        repository.reminders,
        repository.salahSchedules,
        repository.detoxSessions,
        _isLoadingQuran,
        _bannerMessage,
        ticker
    ) { v ->
        @Suppress("UNCHECKED_CAST")
        val prefs = v[0] as HayaUserPreferences
        val now = v[12] as Long
        val salah = runCatching { SalahTimesCalculator.calculateFor(prefs, now) }
            .getOrDefault(DailySalahSchedule())
        Phase3UiState(
            preferences = prefs,
            salahSchedule = salah,
            surahs = v[1] as List<QuranSurahCacheEntity>,
            bookmarks = v[2] as List<QuranBookmarkEntity>,
            readingLogs = v[3] as List<QuranReadingLogEntity>,
            hadiths = v[4] as List<HadithEntryEntity>,
            dhikrPresets = v[5] as List<DhikrPresetEntity>,
            dhikrSessions = v[6] as List<DhikrSessionEntity>,
            reminders = v[7] as List<IslamicReminderEntity>,
            salahFocusSchedules = v[8] as List<SalahFocusScheduleEntity>,
            detoxSessions = v[9] as List<DetoxSessionEntity>,
            isLoadingQuran = v[10] as Boolean,
            bannerMessage = v[11] as String?,
            nowMillis = now
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = Phase3UiState()
    )

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
    }

    fun observeAyahsForSurah(surahNumber: Int) = repository.observeAyahsForSurah(surahNumber)

    fun refreshSurahList() {
        viewModelScope.launch {
            _isLoadingQuran.value = true
            val res = repository.refreshSurahListFromApi()
            _bannerMessage.value = res.fold(
                onSuccess = { count -> "Synced $count Surahs from AlQuran Cloud (Tanzil Uthmani)." },
                onFailure = { err -> "Unable to load Surahs online: ${err.message ?: "Check internet connection."}" }
            )
            _isLoadingQuran.value = false
        }
    }

    fun downloadSurah(surahNumber: Int, englishName: String) {
        viewModelScope.launch {
            _isLoadingQuran.value = true
            val res = repository.downloadSurahForOffline(surahNumber)
            _bannerMessage.value = res.fold(
                onSuccess = { ayahs -> "Downloaded $englishName ($ayahs ayahs) for offline reading." },
                onFailure = { err -> "Download failed: ${err.message ?: "Check internet connection."}" }
            )
            _isLoadingQuran.value = false
        }
    }

    fun addBookmark(surah: QuranSurahCacheEntity, ayah: QuranAyahCacheEntity, note: String = "") {
        viewModelScope.launch {
            repository.addBookmark(
                surahNumber = surah.number,
                englishName = surah.englishName,
                arabicName = surah.arabicName,
                ayahNumber = ayah.numberInSurah,
                pageNumber = ayah.page,
                note = note
            )
            _bannerMessage.value = "Bookmarked ${surah.englishName} ${surah.number}:${ayah.numberInSurah}"
        }
    }

    fun deleteBookmark(id: Long) {
        viewModelScope.launch { repository.removeBookmark(id) }
    }

    fun saveLastReadingPosition(surah: Int, ayah: Int, page: Int) {
        viewModelScope.launch { repository.saveLastReadingPosition(surah, ayah, page) }
    }

    fun setDailyQuranGoal(pages: Int) {
        viewModelScope.launch {
            repository.setDailyQuranGoal(pages)
            _bannerMessage.value = "Daily Qur'an goal updated to $pages page(s)."
        }
    }

    fun logQuranPages(pages: Int, addMode: Boolean = true) {
        viewModelScope.launch {
            repository.logQuranPagesToday(pages, uiState.value.preferences.dailyQuranGoalPages, addMode)
            _bannerMessage.value = if (addMode) "Logged +$pages page(s) today." else "Set today's reading to $pages page(s)."
        }
    }

    fun toggleHadithFavorite(entry: HadithEntryEntity) {
        viewModelScope.launch { repository.setHadithFavorite(entry.id, !entry.isFavorite) }
    }

    fun toggleHadithOffline(entry: HadithEntryEntity) {
        viewModelScope.launch { repository.setHadithSavedOffline(entry.id, !entry.isSavedOffline) }
    }

    fun setDailyDhikrGoal(goal: Int) {
        viewModelScope.launch {
            repository.setDailyDhikrGoal(goal)
            _bannerMessage.value = "Daily Dhikr goal set to $goal."
        }
    }

    fun addCustomDhikr(arabic: String, transliteration: String, meaning: String, target: Int) {
        if (transliteration.isBlank()) {
            _bannerMessage.value = "Enter a label for the custom Dhikr."
            return
        }
        viewModelScope.launch {
            repository.addCustomDhikrPreset(arabic, transliteration, meaning, target)
            _bannerMessage.value = "Added custom Dhikr \"$transliteration\"."
        }
    }

    fun deleteCustomDhikr(id: String) {
        viewModelScope.launch { repository.deleteCustomDhikrPreset(id) }
    }

    fun saveDhikrSession(preset: DhikrPresetEntity, count: Int, target: Int) {
        viewModelScope.launch {
            repository.saveDhikrSession(preset, count, target)
            _bannerMessage.value = "Saved $count × ${preset.transliteration}."
        }
    }

    fun toggleReminderFavorite(rem: IslamicReminderEntity) {
        viewModelScope.launch { repository.setReminderFavorite(rem.id, !rem.isFavorite) }
    }

    fun toggleReminderEnabled(rem: IslamicReminderEntity) {
        viewModelScope.launch { repository.setReminderEnabled(rem.id, !rem.isEnabled) }
    }

    fun updateReminderTime(rem: IslamicReminderEntity, minuteOfDay: Int) {
        viewModelScope.launch { repository.setReminderTime(rem.id, minuteOfDay) }
    }

    fun setLocation(lat: Double, lon: Double, label: String) {
        viewModelScope.launch {
            repository.setLocation(lat, lon, label)
            _bannerMessage.value = "Prayer location updated to $label."
        }
    }

    fun setPrayerCalculation(method: PrayerCalcMethodPref, asr: AsrMadhabPref, hijriAdj: Int) {
        viewModelScope.launch {
            repository.setPrayerCalculation(method, asr, hijriAdj)
            _bannerMessage.value = "Calculation updated: ${method.label} (${asr.name})."
        }
    }

    fun setAutoSalahScheduling(enabled: Boolean) {
        viewModelScope.launch { repository.setAutoSalahScheduling(enabled) }
    }

    fun saveSalahSchedule(schedule: SalahFocusScheduleEntity) {
        viewModelScope.launch {
            repository.saveSalahSchedule(schedule)
            _bannerMessage.value = "Salah schedule \"${schedule.title}\" saved."
        }
    }

    fun toggleSalahSchedule(id: Long, enabled: Boolean) {
        viewModelScope.launch { repository.toggleSalahSchedule(id, enabled) }
    }

    fun deleteSalahSchedule(id: Long) {
        viewModelScope.launch {
            repository.deleteSalahSchedule(id)
            _bannerMessage.value = "Salah schedule deleted."
        }
    }

    fun recordDetoxSession(title: String, presetType: String, durationMinutes: Int, packagesCsv: String) {
        viewModelScope.launch {
            repository.recordDetoxSession(
                title = title,
                presetType = presetType,
                startMillis = System.currentTimeMillis(),
                durationMinutes = durationMinutes,
                packagesCsv = packagesCsv
            )
        }
    }

    fun markDetoxCompleted(id: Long) {
        viewModelScope.launch { repository.markDetoxStatus(id, "COMPLETED") }
    }

    fun updateGeneralSettings(
        languageCode: String? = null,
        arabicFontScaleSp: Int? = null,
        notificationsEnabled: Boolean? = null,
        vibrationEnabled: Boolean? = null,
        defaultFocusMinutes: Int? = null,
        strictModeDefault: Boolean? = null
    ) {
        viewModelScope.launch {
            repository.updateGeneralSettings(
                languageCode, arabicFontScaleSp, notificationsEnabled, vibrationEnabled, defaultFocusMinutes, strictModeDefault
            )
        }
    }

    fun updateDisciplineScoreSettings(
        enabled: Boolean,
        weightFocus: Int,
        weightLimits: Int,
        weightQuran: Int,
        weightDhikr: Int
    ) {
        viewModelScope.launch {
            repository.updateDisciplineScoreSettings(
                enabled, weightFocus, weightLimits, weightQuran, weightDhikr
            )
            _bannerMessage.value = "Discipline Score preferences saved."
        }
    }

    suspend fun exportBackupJson(): String = repository.exportBackupJson()

    fun importBackupJson(rawJson: String) {
        viewModelScope.launch {
            val res = repository.importBackupJson(rawJson)
            _bannerMessage.value = res.fold(
                onSuccess = { s ->
                    "Restored ${s.limitsRestored} limits, ${s.schedulesRestored + s.salahSchedulesRestored} schedules, ${s.bookmarksRestored} bookmarks, ${s.dhikrSessionsRestored} dhikr sessions. Device Owner must be re-provisioned manually if needed."
                },
                onFailure = { err -> "Restore failed: ${err.message ?: "Invalid backup JSON."}" }
            )
        }
    }

    fun showBanner(message: String) {
        _bannerMessage.value = message
    }

    fun clearBanner() {
        _bannerMessage.update { null }
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return Phase3ViewModel(container.phase3Repository) as T
                }
            }
    }
}
