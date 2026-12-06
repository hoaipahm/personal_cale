package com.moc.calendar.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.moc.calendar.AppContainer
import com.moc.calendar.core.i18n.LocaleManagerHelper
import com.moc.calendar.data.local.ComparePresetEntity
import com.moc.calendar.data.local.CounterEntity
import com.moc.calendar.data.local.DailyNoteEntity
import com.moc.calendar.data.local.FutureLetterEntity
import com.moc.calendar.data.local.HabitCheckinEntity
import com.moc.calendar.data.local.HabitEntity
import com.moc.calendar.data.settings.AppLanguage
import com.moc.calendar.data.settings.DarkModePreference
import com.moc.calendar.data.settings.SoundscapeTrack
import com.moc.calendar.data.settings.UserSettings
import com.moc.calendar.data.settings.WeekStartPreference
import com.moc.calendar.domain.astronomy.SolarAstronomy
import com.moc.calendar.domain.calendar.SecondaryCalendarSystem
import com.moc.calendar.domain.counter.MocCounter
import com.moc.calendar.domain.event.MocEvent
import com.moc.calendar.domain.holiday.HolidayItem
import com.moc.calendar.domain.lunar.VietnameseLunarCalendar
import com.moc.calendar.domain.sharing.EventShareCodec
import com.moc.calendar.domain.world.CountryCatalog
import com.moc.calendar.domain.world.CountryInfo
import com.moc.calendar.ui.components.TearSheetData
import com.moc.calendar.widgets.MocWidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

enum class CalendarViewMode { DAY, MONTH, YEAR }

enum class MocNavTab { TODAY, CALENDAR, EVENTS, WORLD, MORE }

enum class MoreModule {
    COUNTDOWNS,
    HABITS,
    FOCUS,
    NOTES,
    TOOLS,
    LETTERS,
    COMPARE,
    SOUNDSCAPE,
    BACKUP,
    HEALTH_CHECK,
    SETTINGS
}

sealed interface SyncFeedback {
    data object MissingConfig : SyncFeedback
    data class Result(val syncedCount: Int, val testSent: Boolean) : SyncFeedback
}

data class MocUiState(
    val activeTab: MocNavTab = MocNavTab.TODAY,
    val activeMoreModule: MoreModule? = null,
    val selectedDate: LocalDate = LocalDate.now(),
    val calendarMonth: YearMonth = YearMonth.now(),
    val calendarViewMode: CalendarViewMode = CalendarViewMode.MONTH,
    val settings: UserSettings = UserSettings(),
    val activeCountry: CountryInfo = CountryCatalog.findByCode("VN"),
    val isWorldMode: Boolean = false,
    val effectiveWeekStart: DayOfWeek = DayOfWeek.MONDAY,
    val events: List<MocEvent> = emptyList(),
    val counters: List<MocCounter> = emptyList(),
    val habits: List<HabitEntity> = emptyList(),
    val habitCheckins: List<HabitCheckinEntity> = emptyList(),
    val notes: List<DailyNoteEntity> = emptyList(),
    val letters: List<FutureLetterEntity> = emptyList(),
    val comparePresets: List<ComparePresetEntity> = emptyList(),
    val holidays: List<HolidayItem> = emptyList(),
    val worldPreviewYear: Int = LocalDate.now().year,
    val worldPreviewHolidays: List<HolidayItem> = emptyList(),
    val cachedCountryYearKeys: Set<String> = emptySet(),
    val isLoadingHolidays: Boolean = false,
    val isOfflineHolidayFallback: Boolean = false,
    val dayDetailDate: LocalDate? = null,
    val editorEvent: MocEvent? = null,
    val isEditorOpen: Boolean = false,
    val editorInitialDate: LocalDate = LocalDate.now(),
    val lastDeletedEvent: MocEvent? = null,
    val stampToastMessage: String? = null,
    val syncFeedback: SyncFeedback? = null,
    val isAppUnlocked: Boolean = false,
    val isSettingsLoaded: Boolean = false
) {
    val vi: Boolean get() = settings.language == AppLanguage.VI

    fun buildTearSheet(date: LocalDate): TearSheetData {
        val lunar = VietnameseLunarCalendar.solarToLunar(date)
        val term = VietnameseLunarCalendar.getSolarTerm(date)
        val solarTimes = SolarAstronomy.calculate(
            date = date,
            latitude = activeCountry.capitalLat,
            longitude = activeCountry.capitalLon,
            zoneId = activeCountry.zoneId
        )
        val dayEvents = events.filter { it.occursOn(date, lunar) }
        val dayHolidays = holidays.filter { it.date == date }
        return TearSheetData(
            date = date,
            lunarDate = lunar,
            solarTerm = term,
            solarTimes = solarTimes,
            events = dayEvents,
            holidays = dayHolidays,
            country = activeCountry,
            isToday = date == LocalDate.now()
        )
    }
}

private data class NavDraftState(
    val activeTab: MocNavTab = MocNavTab.TODAY,
    val activeMoreModule: MoreModule? = null,
    val selectedDate: LocalDate = LocalDate.now(),
    val calendarMonth: YearMonth = YearMonth.now(),
    val calendarViewMode: CalendarViewMode = CalendarViewMode.MONTH,
    val worldPreviewYear: Int = LocalDate.now().year,
    val isLoadingHolidays: Boolean = false,
    val isOfflineHolidayFallback: Boolean = false,
    val dayDetailDate: LocalDate? = null,
    val editorEvent: MocEvent? = null,
    val isEditorOpen: Boolean = false,
    val editorInitialDate: LocalDate = LocalDate.now(),
    val lastDeletedEvent: MocEvent? = null,
    val stampToastMessage: String? = null,
    val syncFeedback: SyncFeedback? = null,
    val isAppUnlocked: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class MocViewModel(private val container: AppContainer) : ViewModel() {

    private val draftState = MutableStateFlow(NavDraftState())

    private val holidaysFlow = combine(
        container.settingsRepository.settingsFlow,
        draftState
    ) { settings, draft ->
        settings.activeWorldCountryCode to draft.calendarMonth.year
    }.flatMapLatest { (code, year) ->
        container.holidayRepository.observeHolidays(code, year)
    }

    private val worldPreviewHolidaysFlow = combine(
        container.settingsRepository.settingsFlow,
        draftState
    ) { settings, draft ->
        settings.activeWorldCountryCode to draft.worldPreviewYear
    }.flatMapLatest { (code, year) ->
        container.holidayRepository.observeHolidays(code, year)
    }

    private val currentMonthPrefix = YearMonth.now().toString()

    private val extraModulesFlow = combine(
        container.database.counterDao().observeAll(),
        container.database.habitDao().observeHabits(),
        container.database.habitDao().observeCheckinsForMonth(currentMonthPrefix),
        container.database.noteDao().observeAll(),
        container.database.futureLetterDao().observeAll(),
        container.database.comparePresetDao().observeAll()
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        ExtraBundle(
            counters = (values[0] as List<CounterEntity>).map { it.toDomain() },
            habits = values[1] as List<HabitEntity>,
            habitCheckins = values[2] as List<HabitCheckinEntity>,
            notes = values[3] as List<DailyNoteEntity>,
            letters = values[4] as List<FutureLetterEntity>,
            presets = values[5] as List<ComparePresetEntity>
        )
    }

    private data class ExtraBundle(
        val counters: List<MocCounter> = emptyList(),
        val habits: List<HabitEntity> = emptyList(),
        val habitCheckins: List<HabitCheckinEntity> = emptyList(),
        val notes: List<DailyNoteEntity> = emptyList(),
        val letters: List<FutureLetterEntity> = emptyList(),
        val presets: List<ComparePresetEntity> = emptyList()
    )

    val uiState: StateFlow<MocUiState> = combine(
        draftState,
        container.settingsRepository.settingsFlow,
        container.eventRepository.allEventsFlow.onStart { emit(emptyList()) },
        holidaysFlow.onStart { emit(emptyList()) },
        worldPreviewHolidaysFlow.onStart { emit(emptyList()) },
        container.holidayRepository.observeCachedKeys().onStart { emit(emptySet()) },
        extraModulesFlow.onStart { emit(ExtraBundle()) }
    ) { values ->
        val draft = values[0] as NavDraftState
        val settings = values[1] as UserSettings
        @Suppress("UNCHECKED_CAST")
        val events = values[2] as List<MocEvent>
        @Suppress("UNCHECKED_CAST")
        val holidays = values[3] as List<HolidayItem>
        @Suppress("UNCHECKED_CAST")
        val worldHolidays = values[4] as List<HolidayItem>
        @Suppress("UNCHECKED_CAST")
        val cachedKeys = values[5] as Set<String>
        val extra = values[6] as ExtraBundle

        val country = CountryCatalog.findByCode(settings.activeWorldCountryCode)
        val isWorld = !country.code.equals(settings.defaultCountryCode, ignoreCase = true)
        val weekStart = settings.weekStartPreference.resolve(country.weekStart)

        MocUiState(
            activeTab = draft.activeTab,
            activeMoreModule = draft.activeMoreModule,
            selectedDate = draft.selectedDate,
            calendarMonth = draft.calendarMonth,
            calendarViewMode = draft.calendarViewMode,
            settings = settings,
            activeCountry = country,
            isWorldMode = isWorld,
            effectiveWeekStart = weekStart,
            events = events,
            counters = extra.counters,
            habits = extra.habits,
            habitCheckins = extra.habitCheckins,
            notes = extra.notes,
            letters = extra.letters,
            comparePresets = extra.presets,
            holidays = holidays,
            worldPreviewYear = draft.worldPreviewYear,
            worldPreviewHolidays = worldHolidays,
            cachedCountryYearKeys = cachedKeys,
            isLoadingHolidays = draft.isLoadingHolidays,
            isOfflineHolidayFallback = draft.isOfflineHolidayFallback,
            dayDetailDate = draft.dayDetailDate,
            editorEvent = draft.editorEvent,
            isEditorOpen = draft.isEditorOpen,
            editorInitialDate = draft.editorInitialDate,
            lastDeletedEvent = draft.lastDeletedEvent,
            stampToastMessage = draft.stampToastMessage,
            syncFeedback = draft.syncFeedback,
            isAppUnlocked = draft.isAppUnlocked || !settings.appLockEnabled,
            isSettingsLoaded = true
        )
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MocUiState()
    )

    init {
        viewModelScope.launch(Dispatchers.IO) {
            val settings = container.settingsRepository.getSettingsOnce()
            withContext(Dispatchers.Main) {
                LocaleManagerHelper.applyLanguage(settings.language)
            }
            container.eventRepository.seedDefaultMilestonesIfEmpty(settings.language == AppLanguage.VI)
            loadHolidays(settings.activeWorldCountryCode, LocalDate.now().year)
            container.reminderScheduler.scheduleForAll(container.eventRepository.getAllOnce(), settings)
            MocWidgetUpdater.updateAllWidgetsAsync(container.appContext)
        }
    }

    fun unlockApp() {
        draftState.update { it.copy(isAppUnlocked = true) }
    }

    fun selectTab(tab: MocNavTab) {
        draftState.update {
            it.copy(
                activeTab = tab,
                activeMoreModule = if (tab == MocNavTab.MORE) it.activeMoreModule else null
            )
        }
    }

    fun openMoreModule(module: MoreModule) {
        draftState.update { it.copy(activeTab = MocNavTab.MORE, activeMoreModule = module) }
    }

    fun closeMoreModule() {
        draftState.update { it.copy(activeMoreModule = null) }
    }

    fun openSettings() = openMoreModule(MoreModule.SETTINGS)
    fun openCompareShortcut() = openMoreModule(MoreModule.COMPARE)
    fun openHealthCheck() = openMoreModule(MoreModule.HEALTH_CHECK)

    fun handleIncomingDeepLink(uriString: String?) {
        if (uriString.isNullOrBlank()) return
        val decoded = EventShareCodec.decodeDeepLink(uriString) ?: return
        draftState.update {
            it.copy(
                activeTab = MocNavTab.EVENTS,
                editorEvent = decoded,
                isEditorOpen = true
            )
        }
    }

    fun tearToNextDay() {
        val next = draftState.value.selectedDate.plusDays(1)
        val clamped = if (next.year > 2100) LocalDate.of(2100, 12, 31) else next
        draftState.update { it.copy(selectedDate = clamped, calendarMonth = YearMonth.from(clamped)) }
        ensureActiveYearLoaded(clamped.year)
    }

    fun flipToPreviousDay() {
        val prev = draftState.value.selectedDate.minusDays(1)
        val clamped = if (prev.year < 1900) LocalDate.of(1900, 1, 1) else prev
        draftState.update { it.copy(selectedDate = clamped, calendarMonth = YearMonth.from(clamped)) }
        ensureActiveYearLoaded(clamped.year)
    }

    fun jumpToToday() {
        val today = LocalDate.now()
        draftState.update { it.copy(selectedDate = today, calendarMonth = YearMonth.from(today)) }
        ensureActiveYearLoaded(today.year)
    }

    fun setCalendarViewMode(mode: CalendarViewMode) = draftState.update { it.copy(calendarViewMode = mode) }

    fun setCalendarMonth(yearMonth: YearMonth) {
        val clamped = YearMonth.of(yearMonth.year.coerceIn(1900, 2100), yearMonth.month)
        draftState.update { it.copy(calendarMonth = clamped) }
        ensureActiveYearLoaded(clamped.year)
    }

    fun shiftCalendarMonth(deltaMonths: Long) {
        val next = draftState.value.calendarMonth.plusMonths(deltaMonths)
        if (next.year in 1900..2100) setCalendarMonth(next)
    }

    fun openDayDetail(date: LocalDate) {
        draftState.update { it.copy(dayDetailDate = date, selectedDate = date) }
        ensureActiveYearLoaded(date.year)
    }

    fun closeDayDetail() = draftState.update { it.copy(dayDetailDate = null) }

    fun openCreateEvent(initialDate: LocalDate = draftState.value.selectedDate) {
        draftState.update {
            it.copy(editorEvent = null, isEditorOpen = true, editorInitialDate = initialDate, dayDetailDate = null)
        }
    }

    fun openEditEvent(event: MocEvent) {
        draftState.update { it.copy(editorEvent = event, isEditorOpen = true, dayDetailDate = null) }
    }

    fun closeEditor() = draftState.update { it.copy(isEditorOpen = false, editorEvent = null) }

    fun saveEvent(event: MocEvent) {
        viewModelScope.launch {
            container.eventRepository.saveEvent(event)
            MocWidgetUpdater.updateAllWidgetsAsync(container.appContext)
            draftState.update { it.copy(isEditorOpen = false, editorEvent = null, stampToastMessage = "STAMPED") }
        }
    }

    suspend fun importEventsBulk(events: List<MocEvent>): Int {
        var added = 0
        events.forEach { e ->
            container.eventRepository.saveEvent(e)
            added++
        }
        return added
    }

    fun deleteEvent(event: MocEvent) {
        viewModelScope.launch {
            container.eventRepository.softDeleteEvent(event)
            MocWidgetUpdater.updateAllWidgetsAsync(container.appContext)
            draftState.update { it.copy(lastDeletedEvent = event) }
        }
    }

    fun undoLastDelete() {
        val deleted = draftState.value.lastDeletedEvent ?: return
        viewModelScope.launch {
            container.eventRepository.restoreEvent(deleted.id)
            MocWidgetUpdater.updateAllWidgetsAsync(container.appContext)
            draftState.update { it.copy(lastDeletedEvent = null, stampToastMessage = "RESTORED") }
        }
    }

    fun toggleEventCanceled(event: MocEvent) = viewModelScope.launch { container.eventRepository.toggleCanceled(event) }
    fun clearStampToast() = draftState.update { it.copy(stampToastMessage = null) }

    fun saveCounter(counter: MocCounter) = viewModelScope.launch {
        container.database.counterDao().insert(CounterEntity.fromDomain(counter))
        MocWidgetUpdater.updateAllWidgetsAsync(container.appContext)
    }

    fun deleteCounter(id: Long) = viewModelScope.launch {
        container.database.counterDao().deleteById(id)
        MocWidgetUpdater.updateAllWidgetsAsync(container.appContext)
    }
    fun pinCounterWidget(id: Long) = viewModelScope.launch {
        container.database.counterDao().setPinned(id)
        MocWidgetUpdater.updateAllWidgetsAsync(container.appContext)
    }

    fun createHabit(title: String) = viewModelScope.launch {
        container.database.habitDao().insertHabit(HabitEntity(title = title, createdAtMillis = System.currentTimeMillis()))
    }

    fun deleteHabit(id: Long) = viewModelScope.launch { container.database.habitDao().deleteHabit(id) }

    fun toggleHabitCheckin(habitId: Long, dateIso: String) = viewModelScope.launch {
        val already = uiState.value.habitCheckins.any { it.habitId == habitId && it.dateIso == dateIso }
        if (already) container.database.habitDao().deleteCheckin(habitId, dateIso)
        else container.database.habitDao().insertCheckin(HabitCheckinEntity(habitId, dateIso, System.currentTimeMillis()))
    }

    fun saveNote(note: DailyNoteEntity) = viewModelScope.launch {
        container.database.noteDao().upsert(note)
        draftState.update { it.copy(stampToastMessage = "SAVED") }
    }

    fun deleteNote(dateIso: String) = viewModelScope.launch { container.database.noteDao().deleteByDate(dateIso) }

    fun createFutureLetter(title: String, body: String, recipient: String, openOnDate: LocalDate) = viewModelScope.launch {
        container.database.futureLetterDao().insert(
            FutureLetterEntity(
                title = title,
                body = body,
                recipientName = recipient,
                createdDateIso = LocalDate.now().toString(),
                openOnDateIso = openOnDate.toString()
            )
        )
        draftState.update { it.copy(stampToastMessage = "SEALED") }
    }

    fun markLetterOpened(id: Long) = viewModelScope.launch {
        container.database.futureLetterDao().markOpened(id, System.currentTimeMillis())
    }

    fun deleteLetter(id: Long) = viewModelScope.launch { container.database.futureLetterDao().deleteById(id) }

    fun saveComparePreset(name: String, codes: List<String>) = viewModelScope.launch {
        container.database.comparePresetDao().insert(ComparePresetEntity(name = name, countryCodesCsv = codes.joinToString(",")))
    }

    fun deleteComparePreset(id: Long) = viewModelScope.launch { container.database.comparePresetDao().deleteById(id) }

    suspend fun fetchCountryHolidaysOnce(countryCode: String, year: Int): List<HolidayItem> {
        container.holidayRepository.ensureHolidaysLoaded(countryCode, year)
        return container.holidayRepository.getHolidaysOnce(countryCode, year)
    }

    fun selectWorldCountry(countryCode: String, navigateToCalendar: Boolean = false) {
        viewModelScope.launch {
            container.settingsRepository.setActiveWorldCountry(countryCode)
            val year = draftState.value.calendarMonth.year
            loadHolidays(countryCode, year)
            if (draftState.value.worldPreviewYear != year) {
                loadHolidays(countryCode, draftState.value.worldPreviewYear)
            }
            val country = CountryCatalog.findByCode(countryCode)
            draftState.update {
                it.copy(
                    activeTab = if (navigateToCalendar) MocNavTab.CALENDAR else it.activeTab,
                    stampToastMessage = country.code
                )
            }
        }
    }

    fun exitWorldMode() = viewModelScope.launch {
        container.settingsRepository.exitWorldModeToHome()
        val settings = container.settingsRepository.getSettingsOnce()
        loadHolidays(settings.defaultCountryCode, draftState.value.calendarMonth.year)
    }

    fun setWorldPreviewYear(year: Int) {
        val clamped = year.coerceIn(1900, 2100)
        draftState.update { it.copy(worldPreviewYear = clamped) }
        loadHolidays(uiState.value.activeCountry.code, clamped)
    }

    fun playTearSound() = container.soundEffectPlayer.playPaperTear(uiState.value.settings.soundEnabled)

    fun selectSoundscape(track: SoundscapeTrack) = viewModelScope.launch {
        val vol = uiState.value.settings.soundscapeVolume
        container.settingsRepository.updateSoundscape(track, vol)
        container.soundscapeEngine.start(track, vol)
    }

    fun updateSoundscapeVolume(volume: Float) = viewModelScope.launch {
        val track = uiState.value.settings.selectedSoundscape
        container.settingsRepository.updateSoundscape(track, volume)
        container.soundscapeEngine.updateVolume(volume)
    }

    fun updateGmailAddress(email: String) = viewModelScope.launch { container.settingsRepository.updateGmailAddress(email) }
    fun updateNotificationTime(hour: Int, minute: Int) = viewModelScope.launch {
        container.settingsRepository.updateNotificationTime(hour, minute)
        val settings = container.settingsRepository.getSettingsOnce()
        container.reminderScheduler.scheduleForAll(container.eventRepository.getAllOnce(), settings)
    }
    fun updateFallbackHours(hours: Int) = viewModelScope.launch { container.settingsRepository.updateFallbackDelayHours(hours) }
    fun updateDefaultCountry(code: String) = viewModelScope.launch {
        val wasInHome = !uiState.value.isWorldMode
        container.settingsRepository.updateDefaultCountry(code)
        if (wasInHome) {
            container.settingsRepository.setActiveWorldCountry(code)
            loadHolidays(code, draftState.value.calendarMonth.year)
        }
    }
    fun updateLanguage(language: AppLanguage) = viewModelScope.launch {
        container.settingsRepository.updateLanguage(language)
        LocaleManagerHelper.applyLanguage(language)
        val settings = container.settingsRepository.getSettingsOnce()
        container.reminderScheduler.scheduleForAll(container.eventRepository.getAllOnce(), settings)
    }
    fun updateWeekStart(pref: WeekStartPreference) = viewModelScope.launch { container.settingsRepository.updateWeekStart(pref) }
    fun updateSoundEnabled(enabled: Boolean) = viewModelScope.launch {
        container.settingsRepository.updateSoundEnabled(enabled)
        if (enabled) container.soundEffectPlayer.playPaperTear(true)
    }
    fun updateDarkMode(mode: DarkModePreference) = viewModelScope.launch { container.settingsRepository.updateDarkMode(mode) }
    fun updateReduceMotion(enabled: Boolean) = viewModelScope.launch { container.settingsRepository.updateReduceMotion(enabled) }
    fun updateUseCjkNumerals(enabled: Boolean) = viewModelScope.launch { container.settingsRepository.updateUseCjkNumerals(enabled) }
    fun updateShowDailyContent(enabled: Boolean) = viewModelScope.launch { container.settingsRepository.updateShowDailyContent(enabled) }
    fun updateShowLunarTraditionTooltip(enabled: Boolean) = viewModelScope.launch { container.settingsRepository.updateShowLunarTraditionTooltip(enabled) }
    fun updateAuspiciousHours(enabled: Boolean) = viewModelScope.launch { container.settingsRepository.updateAuspiciousHours(enabled) }
    fun updateSecondaryCalendar(sys: SecondaryCalendarSystem) = viewModelScope.launch { container.settingsRepository.updateSecondaryCalendar(sys) }
    fun updateAppLock(enabled: Boolean, rawPin: String?, useBiometric: Boolean) = viewModelScope.launch {
        container.settingsRepository.updateAppLock(enabled, rawPin, useBiometric)
        if (!enabled) draftState.update { it.copy(isAppUnlocked = true) }
    }
    fun updateEmailSync(enabled: Boolean, backendUrl: String) = viewModelScope.launch { container.settingsRepository.updateEmailSync(enabled, backendUrl) }

    fun syncNowAndReport() = viewModelScope.launch {
        val settings = container.settingsRepository.getSettingsOnce()
        if (settings.gmailAddress.isBlank() || settings.backendBaseUrl.isBlank()) {
            draftState.update { it.copy(syncFeedback = SyncFeedback.MissingConfig) }
            return@launch
        }
        val uid = container.settingsRepository.ensureAnonymousUserId()
        val count = container.eventRepository.syncPendingEvents()
        val testSent = container.syncClient.sendTestEmail(
            baseUrl = settings.backendBaseUrl,
            userId = uid,
            email = settings.gmailAddress,
            languageCode = settings.language.code
        )
        draftState.update { it.copy(syncFeedback = SyncFeedback.Result(syncedCount = count, testSent = testSent)) }
    }

    fun canScheduleExactAlarms(): Boolean = container.reminderScheduler.canScheduleExactAlarms()

    private fun ensureActiveYearLoaded(year: Int) = loadHolidays(uiState.value.activeCountry.code, year)

    private fun loadHolidays(countryCode: String, year: Int) {
        viewModelScope.launch {
            draftState.update { it.copy(isLoadingHolidays = true) }
            val result = container.holidayRepository.ensureHolidaysLoaded(countryCode, year)
            draftState.update { it.copy(isLoadingHolidays = false, isOfflineHolidayFallback = result.offlineFallback) }
        }
    }

    override fun onCleared() {
        container.soundEffectPlayer.release()
        container.soundscapeEngine.stop()
        container.voiceNoteHelper.stopPlayback()
        container.voiceNoteHelper.stopRecording()
        super.onCleared()
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = MocViewModel(container) as T
    }
}
