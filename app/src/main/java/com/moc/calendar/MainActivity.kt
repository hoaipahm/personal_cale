package com.moc.calendar

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moc.calendar.data.settings.AppLanguage
import com.moc.calendar.domain.lunar.VietnameseLunarCalendar
import com.moc.calendar.ui.MocNavTab
import com.moc.calendar.ui.MocViewModel
import com.moc.calendar.ui.MoreModule
import com.moc.calendar.ui.components.AppLockOverlay
import com.moc.calendar.ui.components.DayDetailBottomSheet
import com.moc.calendar.ui.components.FourPointStar
import com.moc.calendar.ui.components.PaperGrainBackground
import com.moc.calendar.ui.components.PrintedPaperEventDialog
import com.moc.calendar.ui.components.RubberStampBadge
import com.moc.calendar.ui.components.rememberReduceMotion
import com.moc.calendar.ui.screens.BackupExportScreen
import com.moc.calendar.ui.screens.CalendarScreen
import com.moc.calendar.ui.screens.CompareCountriesScreen
import com.moc.calendar.ui.screens.CountdownsScreen
import com.moc.calendar.ui.screens.DateToolsScreen
import com.moc.calendar.ui.screens.EventsScreen
import com.moc.calendar.ui.screens.FocusScreen
import com.moc.calendar.ui.screens.HabitsScreen
import com.moc.calendar.ui.screens.HealthCheckScreen
import com.moc.calendar.ui.screens.LettersScreen
import com.moc.calendar.ui.screens.MoreHubScreen
import com.moc.calendar.ui.screens.NotesScreen
import com.moc.calendar.ui.screens.SettingsScreen
import com.moc.calendar.ui.screens.SoundscapeScreen
import com.moc.calendar.ui.screens.TodayScreen
import com.moc.calendar.ui.screens.WorldScreen
import com.moc.calendar.ui.theme.LocalMocColors
import com.moc.calendar.ui.theme.MocTheme
import com.moc.calendar.widgets.MocWidgetUpdater
import kotlinx.coroutines.delay

class MainActivity : AppCompatActivity() {

    private val viewModel: MocViewModel by viewModels {
        MocViewModel.Factory((application as MocApplication).container)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        viewModel.handleIncomingDeepLink(intent?.dataString)

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            MocTheme(
                darkModePreference = state.settings.darkMode,
                language = state.settings.language
            ) {
                MocAppShell(
                    appContainer = (application as MocApplication).container,
                    viewModel = viewModel
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        viewModel.handleIncomingDeepLink(intent.dataString)
    }
}

@Composable
private fun MocAppShell(
    appContainer: AppContainer,
    viewModel: MocViewModel
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = LocalMocColors.current
    val context = LocalContext.current
    val vi = state.vi
    val reduceMotion = rememberReduceMotion(state.settings.reduceMotionOverride)

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(state.events, state.counters, state.settings.language) {
        MocWidgetUpdater.updateAllWidgetsSync(context)
    }

    LaunchedEffect(state.stampToastMessage) {
        if (state.stampToastMessage != null) {
            delay(1700L)
            viewModel.clearStampToast()
        }
    }

    if (!state.isSettingsLoaded) {
        PaperGrainBackground(
            modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
        ) { }
        return
    }

    if (state.settings.appLockEnabled && !state.isAppUnlocked) {
        AppLockOverlay(
            expectedPinHash = state.settings.appLockPinHash,
            useBiometric = state.settings.useBiometricLock,
            reduceMotion = reduceMotion,
            onUnlocked = viewModel::unlockApp
        )
        return
    }

    PaperGrainBackground(
        modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isExpandedWidth = maxWidth >= 700.dp

            Scaffold(
                containerColor = Color.Transparent,
                topBar = {
                    MocTopAppBar(
                        activeTab = state.activeTab,
                        activeLanguage = state.settings.language,
                        countryCode = state.activeCountry.code,
                        isWorldMode = state.isWorldMode,
                        onSelectLanguage = viewModel::updateLanguage,
                        onOpenSettings = viewModel::openSettings
                    )
                },
                bottomBar = {
                    if (!isExpandedWidth) {
                        MocBottomNavBar(
                            activeTab = state.activeTab,
                            reduceMotion = reduceMotion,
                            onSelectTab = viewModel::selectTab
                        )
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (isExpandedWidth) {
                        MocNavigationRail(
                            activeTab = state.activeTab,
                            activeLanguage = state.settings.language,
                            reduceMotion = reduceMotion,
                            onSelectTab = viewModel::selectTab
                        )
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        AnimatedContent(
                            targetState = state.activeTab,
                            transitionSpec = {
                                fadeIn() togetherWith fadeOut()
                            },
                            label = "tabContent"
                        ) { tab ->
                            when (tab) {
                                MocNavTab.TODAY -> TodayScreen(
                                    state = state,
                                    reduceMotion = reduceMotion,
                                    onTearToNextDay = viewModel::tearToNextDay,
                                    onFlipToPrevDay = viewModel::flipToPreviousDay,
                                    onJumpToToday = viewModel::jumpToToday,
                                    onPlayTearSound = viewModel::playTearSound,
                                    onOpenDayDetail = viewModel::openDayDetail,
                                    onQuickAddEvent = viewModel::openCreateEvent,
                                    onEditEvent = viewModel::openEditEvent,
                                    onExitWorldMode = viewModel::exitWorldMode,
                                    onOpenWorldScreen = { viewModel.selectTab(MocNavTab.WORLD) },
                                    onOpenEventsScreen = { viewModel.selectTab(MocNavTab.EVENTS) }
                                )

                                MocNavTab.CALENDAR -> CalendarScreen(
                                    state = state,
                                    reduceMotion = reduceMotion,
                                    onViewModeChange = viewModel::setCalendarViewMode,
                                    onSetCalendarMonth = viewModel::setCalendarMonth,
                                    onShiftMonth = viewModel::shiftCalendarMonth,
                                    onOpenDayDetail = viewModel::openDayDetail,
                                    onTearToNextDay = viewModel::tearToNextDay,
                                    onFlipToPrevDay = viewModel::flipToPreviousDay,
                                    onJumpToToday = viewModel::jumpToToday,
                                    onPlayTearSound = viewModel::playTearSound,
                                    onQuickAddEvent = viewModel::openCreateEvent,
                                    onExitWorldMode = viewModel::exitWorldMode,
                                    onOpenWorldScreen = { viewModel.selectTab(MocNavTab.WORLD) },
                                    onOpenCompareShortcut = viewModel::openCompareShortcut
                                )

                                MocNavTab.EVENTS -> EventsScreen(
                                    state = state,
                                    reduceMotion = reduceMotion,
                                    lastDeletedEvent = state.lastDeletedEvent,
                                    onCreateEvent = { viewModel.openCreateEvent(state.selectedDate) },
                                    onEditEvent = viewModel::openEditEvent,
                                    onToggleCanceled = viewModel::toggleEventCanceled,
                                    onDeleteEvent = viewModel::deleteEvent,
                                    onUndoDelete = viewModel::undoLastDelete
                                )

                                MocNavTab.WORLD -> WorldScreen(
                                    state = state,
                                    reduceMotion = reduceMotion,
                                    onSelectCountry = viewModel::selectWorldCountry,
                                    onExitWorldMode = viewModel::exitWorldMode,
                                    onSetPreviewYear = viewModel::setWorldPreviewYear,
                                    onOpenCompareShortcut = viewModel::openCompareShortcut
                                )

                                MocNavTab.MORE -> MoreHubScreen(
                                    state = state,
                                    reduceMotion = reduceMotion,
                                    onOpenModule = viewModel::openMoreModule,
                                    onCloseModule = viewModel::closeMoreModule,
                                    moduleContent = { mod ->
                                        when (mod) {
                                            MoreModule.COUNTDOWNS -> CountdownsScreen(
                                                counters = state.counters,
                                                reduceMotion = reduceMotion,
                                                onSaveCounter = viewModel::saveCounter,
                                                onDeleteCounter = viewModel::deleteCounter,
                                                onPinWidget = viewModel::pinCounterWidget
                                            )
                                            MoreModule.COMPARE -> CompareCountriesScreen(
                                                state = state,
                                                presets = state.comparePresets,
                                                reduceMotion = reduceMotion,
                                                onFetchCountryYear = viewModel::fetchCountryHolidaysOnce,
                                                onSavePreset = viewModel::saveComparePreset,
                                                onDeletePreset = viewModel::deleteComparePreset
                                            )
                                            MoreModule.TOOLS -> DateToolsScreen(reduceMotion = reduceMotion)
                                            MoreModule.LETTERS -> LettersScreen(
                                                letters = state.letters,
                                                reduceMotion = reduceMotion,
                                                onCreateLetter = viewModel::createFutureLetter,
                                                onMarkOpened = viewModel::markLetterOpened,
                                                onDeleteLetter = viewModel::deleteLetter
                                            )
                                            MoreModule.HABITS -> HabitsScreen(
                                                habits = state.habits,
                                                monthCheckins = state.habitCheckins,
                                                reduceMotion = reduceMotion,
                                                onCreateHabit = viewModel::createHabit,
                                                onToggleCheckin = viewModel::toggleHabitCheckin,
                                                onDeleteHabit = viewModel::deleteHabit
                                            )
                                            MoreModule.FOCUS -> FocusScreen(
                                                reduceMotion = reduceMotion,
                                                onCompletedChime = viewModel::playTearSound
                                            )
                                            MoreModule.NOTES -> NotesScreen(
                                                selectedDate = state.selectedDate,
                                                allNotes = state.notes,
                                                voiceNoteHelper = appContainer.voiceNoteHelper,
                                                reduceMotion = reduceMotion,
                                                onSaveNote = viewModel::saveNote,
                                                onDeleteNote = viewModel::deleteNote
                                            )
                                            MoreModule.SOUNDSCAPE -> SoundscapeScreen(
                                                activeTrack = state.settings.selectedSoundscape,
                                                volume = state.settings.soundscapeVolume,
                                                reduceMotion = reduceMotion,
                                                onSelectTrack = viewModel::selectSoundscape,
                                                onVolumeChange = viewModel::updateSoundscapeVolume
                                            )
                                            MoreModule.BACKUP -> BackupExportScreen(
                                                state = state,
                                                database = appContainer.database,
                                                reduceMotion = reduceMotion,
                                                onImportEvents = viewModel::importEventsBulk,
                                                onUpdateAppLock = viewModel::updateAppLock
                                            )
                                            MoreModule.HEALTH_CHECK -> HealthCheckScreen(
                                                state = state,
                                                reduceMotion = reduceMotion,
                                                onRequestNotificationPermission = {
                                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                                    }
                                                },
                                                onUpdateFallbackHours = viewModel::updateFallbackHours,
                                                onSendTestEmail = viewModel::syncNowAndReport
                                            )
                                            MoreModule.SETTINGS -> SettingsScreen(
                                                state = state,
                                                reduceMotion = reduceMotion,
                                                canScheduleExactAlarms = viewModel.canScheduleExactAlarms(),
                                                onUpdateGmail = viewModel::updateGmailAddress,
                                                onUpdateNotifyTime = viewModel::updateNotificationTime,
                                                onUpdateDefaultCountry = viewModel::updateDefaultCountry,
                                                onUpdateLanguage = viewModel::updateLanguage,
                                                onUpdateWeekStart = viewModel::updateWeekStart,
                                                onUpdateSoundEnabled = viewModel::updateSoundEnabled,
                                                onTestTearSound = viewModel::playTearSound,
                                                onUpdateDarkMode = viewModel::updateDarkMode,
                                                onUpdateReduceMotion = viewModel::updateReduceMotion,
                                                onUpdateUseCjkNumerals = viewModel::updateUseCjkNumerals,
                                                onUpdateShowDailyContent = viewModel::updateShowDailyContent,
                                                onUpdateShowLunarTooltip = viewModel::updateShowLunarTraditionTooltip,
                                                onUpdateAuspiciousHours = viewModel::updateAuspiciousHours,
                                                onUpdateSecondaryCalendar = viewModel::updateSecondaryCalendar,
                                                onOpenHealthCheck = viewModel::openHealthCheck,
                                                onUpdateEmailSync = viewModel::updateEmailSync,
                                                onSyncNowAndTestEmail = viewModel::syncNowAndReport,
                                                onRequestNotificationPermission = {
                                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                                    }
                                                }
                                            )
                                        }
                                    }
                                )
                            }
                        }

                        androidx.compose.animation.AnimatedVisibility(
                            visible = state.stampToastMessage != null,
                            enter = if (reduceMotion) fadeIn() else scaleIn(
                                initialScale = 1.6f,
                                animationSpec = spring(dampingRatio = 0.55f, stiffness = 550f)
                            ) + fadeIn(),
                            exit = fadeOut() + scaleOut(targetScale = 0.9f),
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 18.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .background(colors.sheetPaper, RoundedCornerShape(4.dp))
                                    .border(2.5.dp, colors.redOrangeInk, RoundedCornerShape(4.dp))
                                    .padding(horizontal = 16.dp, vertical = 10.dp)
                            ) {
                                RubberStampBadge(
                                    text = state.stampToastMessage.orEmpty(),
                                    stampColor = colors.redOrangeInk,
                                    rotationDegrees = -4f
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val detailDate = state.dayDetailDate
    if (detailDate != null) {
        val lunar = remember(detailDate) { VietnameseLunarCalendar.solarToLunar(detailDate) }
        val dayHolidays = state.holidays.filter { it.date == detailDate }
        val dayEvents = state.events.filter { it.occursOn(detailDate, lunar) }
        DayDetailBottomSheet(
            date = detailDate,
            country = state.activeCountry,
            holidays = dayHolidays,
            events = dayEvents,
            vi = vi,
            reduceMotion = reduceMotion,
            secondaryCalendarSystem = state.settings.secondaryCalendarSystem,
            showAuspiciousHours = state.settings.auspiciousHoursEnabled,
            onDismiss = viewModel::closeDayDetail,
            onAddEventOnDate = { viewModel.openCreateEvent(it) },
            onEditEvent = viewModel::openEditEvent,
            onToggleCanceled = viewModel::toggleEventCanceled,
            onDeleteEvent = viewModel::deleteEvent
        )
    }

    if (state.isEditorOpen) {
        PrintedPaperEventDialog(
            initialEvent = state.editorEvent,
            initialDate = state.editorInitialDate,
            vi = vi,
            reduceMotion = reduceMotion,
            onDismiss = viewModel::closeEditor,
            onSave = viewModel::saveEvent
        )
    }
}

@Composable
private fun MocTopAppBar(
    activeTab: MocNavTab,
    activeLanguage: AppLanguage,
    countryCode: String,
    isWorldMode: Boolean,
    onSelectLanguage: (AppLanguage) -> Unit,
    onOpenSettings: () -> Unit
) {
    val colors = LocalMocColors.current
    val tabLabel = when (activeTab) {
        MocNavTab.TODAY -> stringResource(R.string.nav_today)
        MocNavTab.CALENDAR -> stringResource(R.string.nav_calendar)
        MocNavTab.EVENTS -> stringResource(R.string.nav_events)
        MocNavTab.WORLD -> stringResource(R.string.nav_world)
        MocNavTab.MORE -> stringResource(R.string.nav_more)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.cardPaper)
            .border(2.dp, colors.ink)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .background(colors.mustard, RoundedCornerShape(4.dp))
                        .border(2.dp, colors.ink, RoundedCornerShape(4.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "M",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                        color = colors.inkOnAccent
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge, color = colors.ink)
                Spacer(Modifier.width(6.dp))
                FourPointStar(color = colors.redOrangeInk, size = 12.dp)
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "/ $tabLabel",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                RubberStampBadge(
                    text = if (isWorldMode) "${stringResource(R.string.today_world_mode_badge)}: $countryCode" else countryCode,
                    stampColor = if (isWorldMode) colors.redOrangeInk else colors.stampTeal,
                    rotationDegrees = -2f
                )
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Filled.Settings, contentDescription = stringResource(R.string.nav_settings), tint = colors.ink)
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(start = 12.dp, end = 12.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppLanguage.entries.forEach { lang ->
                val selected = activeLanguage == lang
                val chipBg = if (selected) colors.mustard else colors.sheetPaper
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(3.dp))
                        .background(chipBg)
                        .border(1.5.dp, colors.ink, RoundedCornerShape(3.dp))
                        .clickable { onSelectLanguage(lang) }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = lang.shortChip,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (selected) FontWeight.Black else FontWeight.SemiBold
                        ),
                        color = colors.inkForContainer(chipBg)
                    )
                }
            }
        }
    }
}

private data class NavDest(val tab: MocNavTab, val labelRes: Int, val icon: ImageVector)

private val NAV_DESTINATIONS = listOf(
    NavDest(MocNavTab.TODAY, R.string.nav_today, Icons.Filled.Today),
    NavDest(MocNavTab.CALENDAR, R.string.nav_calendar, Icons.Filled.CalendarMonth),
    NavDest(MocNavTab.EVENTS, R.string.nav_events, Icons.Filled.Bookmark),
    NavDest(MocNavTab.WORLD, R.string.nav_world, Icons.Filled.Public),
    NavDest(MocNavTab.MORE, R.string.nav_more, Icons.Filled.Apps)
)

@Composable
private fun MocBottomNavBar(
    activeTab: MocNavTab,
    reduceMotion: Boolean,
    onSelectTab: (MocNavTab) -> Unit
) {
    val colors = LocalMocColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.cardPaper)
            .border(2.dp, colors.ink)
            .padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        NAV_DESTINATIONS.forEach { dest ->
            val selected = activeTab == dest.tab
            val label = stringResource(dest.labelRes)
            val popScale by animateFloatAsState(
                targetValue = if (selected && !reduceMotion) 1.03f else 1f,
                animationSpec = spring(dampingRatio = 0.65f, stiffness = 600f),
                label = "navPop"
            )
            val shape = RoundedCornerShape(4.dp)
            val tabBg = if (selected) colors.mustard else colors.cardPaper
            val tabFg = colors.inkForContainer(tabBg)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = if (selected) 3.dp else 0.dp, bottom = if (selected) 3.dp else 0.dp)
                    .then(
                        if (selected) {
                            Modifier.drawBehind {
                                drawRoundRect(
                                    color = colors.ink,
                                    topLeft = Offset(3.dp.toPx(), 3.dp.toPx()),
                                    size = size,
                                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                                )
                            }
                        } else {
                            Modifier
                        }
                    )
                    .clip(shape)
                    .background(tabBg)
                    .border(2.dp, if (selected) colors.ink else colors.ink.copy(alpha = 0.35f), shape)
                    .clickable { onSelectTab(dest.tab) }
                    .padding(vertical = 7.dp, horizontal = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(dest.icon, contentDescription = label, tint = tabFg, modifier = Modifier.size((20 * popScale).dp))
                Spacer(Modifier.height(2.dp))
                Text(
                    text = label.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 8.5.sp,
                        fontWeight = if (selected) FontWeight.Black else FontWeight.SemiBold
                    ),
                    color = tabFg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun MocNavigationRail(
    activeTab: MocNavTab,
    activeLanguage: AppLanguage,
    reduceMotion: Boolean,
    onSelectTab: (MocNavTab) -> Unit
) {
    val colors = LocalMocColors.current
    Column(
        modifier = Modifier
            .width(148.dp)
            .fillMaxHeight()
            .background(colors.cardPaper)
            .border(2.dp, colors.ink)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        NAV_DESTINATIONS.forEach { dest ->
            val selected = activeTab == dest.tab
            val label = stringResource(dest.labelRes)
            val shape = RoundedCornerShape(4.dp)
            val railBg = if (selected) colors.mustard else colors.sheetPaper
            val railFg = colors.inkForContainer(railBg)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (selected) {
                            Modifier.drawBehind {
                                drawRoundRect(
                                    color = colors.ink,
                                    topLeft = Offset(3.dp.toPx(), 3.dp.toPx()),
                                    size = size,
                                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                                )
                            }
                        } else {
                            Modifier
                        }
                    )
                    .clip(shape)
                    .background(railBg)
                    .border(2.dp, colors.ink, shape)
                    .clickable { onSelectTab(dest.tab) }
                    .padding(horizontal = 10.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(dest.icon, contentDescription = null, tint = railFg, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = if (selected) FontWeight.Black else FontWeight.Bold),
                    color = railFg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(Modifier.weight(1f))
        Text(activeLanguage.nativeName, style = MaterialTheme.typography.labelSmall, color = colors.inkMuted)
    }
}
