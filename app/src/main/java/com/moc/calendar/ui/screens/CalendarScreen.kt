package com.moc.calendar.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.moc.calendar.R
import com.moc.calendar.core.i18n.LunarLocalization
import com.moc.calendar.domain.calendar.SecondaryCalendarSystem
import com.moc.calendar.domain.calendar.SecondaryCalendars
import com.moc.calendar.domain.holiday.HolidayCategory
import com.moc.calendar.domain.holiday.MovingHolidaysEngine
import com.moc.calendar.domain.lunar.VietnameseLunarCalendar
import com.moc.calendar.ui.CalendarViewMode
import com.moc.calendar.ui.MocUiState
import com.moc.calendar.ui.components.BrutalistButton
import com.moc.calendar.ui.components.BrutalistCard
import com.moc.calendar.ui.components.CountryFlagStamp
import com.moc.calendar.ui.components.RubberStampBadge
import com.moc.calendar.ui.components.TearOffCalendarHero
import com.moc.calendar.ui.components.WorldCountryBanner
import com.moc.calendar.ui.theme.LocalMocColors
import com.moc.calendar.ui.theme.LocalMocLanguage
import com.moc.calendar.ui.theme.MocTypography
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun CalendarScreen(
    state: MocUiState,
    reduceMotion: Boolean,
    onViewModeChange: (CalendarViewMode) -> Unit,
    onSetCalendarMonth: (YearMonth) -> Unit,
    onShiftMonth: (Long) -> Unit,
    onOpenDayDetail: (LocalDate) -> Unit,
    onTearToNextDay: () -> Unit,
    onFlipToPrevDay: () -> Unit,
    onJumpToToday: () -> Unit,
    onPlayTearSound: () -> Unit,
    onQuickAddEvent: (LocalDate) -> Unit,
    onExitWorldMode: () -> Unit,
    onOpenWorldScreen: () -> Unit,
    onOpenCompareShortcut: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = LocalMocColors.current
    val lang = LocalMocLanguage.current
    val vi = state.vi
    var showJumpPicker by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Persistent World Banner (or compact Country Chip when in home mode)
        if (state.isWorldMode) {
            WorldCountryBanner(
                country = state.activeCountry,
                isWorldMode = true,
                vi = vi,
                reduceMotion = reduceMotion,
                onExitWorldMode = onExitWorldMode,
                onSwitchCountryClick = onOpenWorldScreen
            )
        } else {
            BrutalistCard(
                containerColor = colors.cardPaper,
                shadowColor = colors.ink,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                onClick = onOpenWorldScreen,
                reduceMotion = reduceMotion
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CountryFlagStamp(
                            colorsHex = state.activeCountry.primaryColorsHex,
                            countryCode = state.activeCountry.code
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = state.activeCountry.displayName(lang),
                                style = MocTypography.materialTypography.titleMedium,
                                color = colors.ink
                            )
                            Text(
                                text = stringResource(R.string.cal_tap_switch_world),
                                style = MocTypography.materialTypography.labelSmall,
                                color = colors.inkMuted
                            )
                        }
                    }
                    Icon(Icons.Filled.Public, contentDescription = null, tint = colors.tealHangingBar)
                }
            }
        }

        // View Mode Switcher: DAY | MONTH | YEAR
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CalendarViewMode.entries.forEach { mode ->
                val selected = state.calendarViewMode == mode
                val label = when (mode) {
                    CalendarViewMode.DAY -> stringResource(R.string.cal_mode_day)
                    CalendarViewMode.MONTH -> stringResource(R.string.cal_mode_month)
                    CalendarViewMode.YEAR -> stringResource(R.string.cal_mode_year)
                }
                BrutalistButton(
                    text = label,
                    onClick = { onViewModeChange(mode) },
                    containerColor = if (selected) colors.mustard else colors.cardPaper,
                    shadowColor = if (selected) colors.brickRed else colors.ink,
                    reduceMotion = reduceMotion,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Active View Content
        AnimatedContent(
            targetState = state.calendarViewMode,
            transitionSpec = {
                if (reduceMotion) fadeIn() togetherWith fadeOut()
                else fadeIn() togetherWith fadeOut()
            },
            label = "calendarViewMode",
            modifier = Modifier.weight(1f)
        ) { viewMode ->
            when (viewMode) {
                CalendarViewMode.DAY -> {
                    val currentSheet = remember(state.selectedDate, state.events, state.holidays, state.activeCountry) {
                        state.buildTearSheet(state.selectedDate)
                    }
                    val nextSheet = remember(state.selectedDate, state.events, state.holidays, state.activeCountry) {
                        state.buildTearSheet(state.selectedDate.plusDays(1))
                    }
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            TearOffCalendarHero(
                                currentSheet = currentSheet,
                                nextSheet = nextSheet,
                                vi = vi,
                                reduceMotion = reduceMotion,
                                onTearToNextDay = onTearToNextDay,
                                onFlipToPrevDay = onFlipToPrevDay,
                                onJumpToToday = onJumpToToday,
                                onPlayTearSound = onPlayTearSound,
                                onSheetTapped = { onOpenDayDetail(state.selectedDate) }
                            )
                        }
                    }
                }

                CalendarViewMode.MONTH -> {
                    MonthCalendarView(
                        state = state,
                        vi = vi,
                        reduceMotion = reduceMotion,
                        onOpenJumpPicker = { showJumpPicker = true },
                        onShiftMonth = onShiftMonth,
                        onJumpToToday = onJumpToToday,
                        onOpenDayDetail = onOpenDayDetail,
                        onQuickAddEvent = onQuickAddEvent
                    )
                }

                CalendarViewMode.YEAR -> {
                    YearCalendarView(
                        state = state,
                        vi = vi,
                        reduceMotion = reduceMotion,
                        onShiftYear = { delta ->
                            val targetYear = (state.calendarMonth.year + delta).coerceIn(1900, 2100)
                            onSetCalendarMonth(YearMonth.of(targetYear, state.calendarMonth.month))
                        },
                        onSelectMonth = { monthNum ->
                            onSetCalendarMonth(YearMonth.of(state.calendarMonth.year, monthNum))
                            onViewModeChange(CalendarViewMode.MONTH)
                        }
                    )
                }
            }
        }
    }

    if (showJumpPicker) {
        YearMonthJumpDialog(
            current = state.calendarMonth,
            vi = vi,
            reduceMotion = reduceMotion,
            onDismiss = { showJumpPicker = false },
            onSelect = { ym ->
                onSetCalendarMonth(ym)
                showJumpPicker = false
            }
        )
    }
}

@Composable
private fun MonthCalendarView(
    state: MocUiState,
    vi: Boolean,
    reduceMotion: Boolean,
    onOpenJumpPicker: () -> Unit,
    onShiftMonth: (Long) -> Unit,
    onJumpToToday: () -> Unit,
    onOpenDayDetail: (LocalDate) -> Unit,
    onQuickAddEvent: (LocalDate) -> Unit
) {
    val colors = LocalMocColors.current
    val lang = LocalMocLanguage.current
    val ym = state.calendarMonth
    val locale = lang.toLocale()
    val monthHeader = stringResource(
        R.string.cal_month_header,
        ym.month.getDisplayName(TextStyle.FULL, locale).uppercase(locale),
        ym.year
    )
    val effectiveSecondary = if (state.settings.secondaryCalendarSystem == SecondaryCalendarSystem.NONE) {
        SecondaryCalendarSystem.suggestedForCountry(state.activeCountry.code)
    } else {
        state.settings.secondaryCalendarSystem
    }
    val secondaryPreview = remember(ym, effectiveSecondary, state.settings.language) {
        SecondaryCalendars.formatSecondaryDate(ym.atDay(1), effectiveSecondary, state.settings.language)
    }
    val bridgeDates = remember(state.holidays, state.activeCountry, ym.year) {
        MovingHolidaysEngine.findBridgeDays(state.holidays, state.activeCountry.weekendDays, ym.year)
            .flatMap { it.ptoDates }
            .toSet()
    }

    var dragAccum by remember { mutableFloatStateOf(0f) }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Month navigation header
        BrutalistCard(
            containerColor = colors.mustard,
            shadowColor = colors.brickRed,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = { onShiftMonth(-1) },
                    enabled = !(ym.year == 1900 && ym.monthValue == 1)
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Previous month",
                        tint = colors.ink
                    )
                }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onOpenJumpPicker)
                        .padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Filled.CalendarMonth,
                        contentDescription = null,
                        tint = colors.ink,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = monthHeader,
                        style = MocTypography.materialTypography.titleMedium.copy(
                            fontFamily = MocTypography.MonoFont,
                            fontWeight = FontWeight.Black
                        ),
                        color = colors.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = { onShiftMonth(1) },
                    enabled = !(ym.year == 2100 && ym.monthValue == 12)
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Next month",
                        tint = colors.ink
                    )
                }
            }
        }

        // Weekday strip honoring active country's weekStart & weekendDays
        val orderedWeekDays = remember(state.effectiveWeekStart) {
            List(7) { offset -> state.effectiveWeekStart.plus(offset.toLong()) }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            orderedWeekDays.forEach { dow ->
                val isWeekend = dow in state.activeCountry.weekendDays
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .background(
                            if (isWeekend) colors.blushPink.copy(alpha = 0.55f) else colors.cardPaper,
                            RoundedCornerShape(3.dp)
                        )
                        .border(1.5.dp, colors.ink, RoundedCornerShape(3.dp))
                        .padding(vertical = 5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = LunarLocalization.shortWeekdayHeader(dow, lang),
                        style = MocTypography.materialTypography.labelSmall.copy(
                            fontWeight = FontWeight.Black
                        ),
                        color = if (isWeekend) colors.redOrangeInk else colors.ink
                    )
                }
            }
        }

        // Animated Month Grid with swipe left/right
        AnimatedContent(
            targetState = ym,
            transitionSpec = {
                if (reduceMotion) {
                    fadeIn() togetherWith fadeOut()
                } else {
                    val forward = targetState > initialState
                    (slideInHorizontally { if (forward) it / 3 else -it / 3 } + fadeIn()) togetherWith
                        (slideOutHorizontally { if (forward) -it / 3 else it / 3 } + fadeOut())
                }
            },
            label = "monthGridSlide",
            modifier = Modifier
                .weight(1f)
                .pointerInput(ym) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            if (dragAccum < -90f) onShiftMonth(1)
                            else if (dragAccum > 90f) onShiftMonth(-1)
                            dragAccum = 0f
                        },
                        onDragCancel = { dragAccum = 0f },
                        onHorizontalDrag = { _, dragAmount -> dragAccum += dragAmount }
                    )
                }
        ) { targetYm ->
            val cells = remember(targetYm, state.effectiveWeekStart) {
                buildMonthCells(targetYm, state.effectiveWeekStart)
            }
            val monthHolidays = remember(state.holidays, targetYm) {
                state.holidays.filter { it.date.year == targetYm.year && it.date.month == targetYm.month }
            }
            val today = LocalDate.now()

            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                cells.chunked(7).forEach { weekRow ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        weekRow.forEach { cellDate ->
                            if (cellDate == null) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxSize()
                                        .background(colors.appBackground.copy(alpha = 0.4f), RoundedCornerShape(3.dp))
                                )
                            } else {
                                val lunar = remember(cellDate) { VietnameseLunarCalendar.solarToLunar(cellDate) }
                                val dayHolidays = monthHolidays.filter { it.date == cellDate }
                                val dayEvents = state.events.filter { it.occursOn(cellDate, lunar) }
                                val isToday = cellDate == today
                                val isSelected = cellDate == state.selectedDate
                                val isWeekend = cellDate.dayOfWeek in state.activeCountry.weekendDays
                                val isPublicHoliday = dayHolidays.any {
                                    it.category == HolidayCategory.PUBLIC || it.category == HolidayCategory.BANK
                                }
                                val isBridgeDay = cellDate in bridgeDates
                                val isLunarSpecial = lunar.day == 1 || lunar.day == 15

                                val cellBg = when {
                                    isToday -> colors.mustard
                                    isPublicHoliday -> colors.blushPink
                                    isBridgeDay -> colors.olive.copy(alpha = 0.35f)
                                    dayHolidays.isNotEmpty() -> colors.dustBlue.copy(alpha = 0.55f)
                                    isSelected -> colors.sheetPaper
                                    else -> colors.cardPaper
                                }

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(cellBg)
                                        .border(
                                            width = if (isToday || isSelected) 2.5.dp else 1.5.dp,
                                            color = if (isToday) colors.redOrangeInk else colors.ink,
                                            shape = RoundedCornerShape(3.dp)
                                        )
                                        .clickable { onOpenDayDetail(cellDate) }
                                        .padding(horizontal = 3.dp, vertical = 3.dp)
                                ) {
                                    // Solar day number (top-left)
                                    Text(
                                        text = cellDate.dayOfMonth.toString(),
                                        style = MocTypography.materialTypography.titleMedium.copy(
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Black
                                        ),
                                        color = if (isPublicHoliday || isWeekend) colors.redOrangeInk else colors.ink,
                                        modifier = Modifier.align(Alignment.TopStart)
                                    )

                                    // Stamp indicators (top-right): Event square & Holiday dot
                                    Row(
                                        modifier = Modifier.align(Alignment.TopEnd),
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        if (dayEvents.isNotEmpty()) {
                                            Box(
                                                modifier = Modifier
                                                    .size(7.dp)
                                                    .background(colors.tealHangingBar)
                                                    .border(1.dp, colors.ink)
                                            )
                                        }
                                        if (dayHolidays.isNotEmpty()) {
                                            Box(
                                                modifier = Modifier
                                                    .size(7.dp)
                                                    .clip(CircleShape)
                                                    .background(colors.redOrangeInk)
                                                    .border(1.dp, colors.ink, CircleShape)
                                            )
                                        }
                                    }

                                    // Lunar date (bottom-right), highlighting 1st & 15th
                                    val lunarText = if (lunar.day == 1) {
                                        "1/${lunar.month}${if (lunar.isLeapMonth) "N" else ""}"
                                    } else {
                                        lunar.day.toString()
                                    }
                                    Text(
                                        text = lunarText,
                                        style = MocTypography.materialTypography.labelSmall.copy(
                                            fontSize = if (lunar.day == 1) 8.sp else 9.sp,
                                            fontWeight = if (isLunarSpecial) FontWeight.Black else FontWeight.Medium
                                        ),
                                        color = if (isLunarSpecial) colors.redOrangeInk else colors.inkMuted,
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .then(
                                                if (isLunarSpecial) {
                                                    Modifier
                                                        .border(1.dp, colors.redOrangeInk, RoundedCornerShape(2.dp))
                                                        .padding(horizontal = 2.dp)
                                                } else {
                                                    Modifier
                                                }
                                            )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (secondaryPreview != null) {
            Text(
                text = secondaryPreview,
                style = MocTypography.materialTypography.labelSmall,
                color = colors.tealHangingBar,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        // Bottom Legend + Quick Actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BrutalistButton(
                text = stringResource(R.string.sheet_btn_today),
                onClick = onJumpToToday,
                containerColor = colors.dustBlue,
                reduceMotion = reduceMotion
            )
            BrutalistButton(
                text = stringResource(R.string.cal_btn_add_event),
                onClick = { onQuickAddEvent(state.selectedDate) },
                containerColor = colors.mossTeal,
                reduceMotion = reduceMotion,
                modifier = Modifier.weight(1f),
                leadingIcon = { Icon(Icons.Filled.Add, contentDescription = null, tint = colors.ink, modifier = Modifier.size(16.dp)) }
            )
        }
    }
}

@Composable
private fun YearCalendarView(
    state: MocUiState,
    vi: Boolean,
    reduceMotion: Boolean,
    onShiftYear: (Int) -> Unit,
    onSelectMonth: (Int) -> Unit
) {
    val colors = LocalMocColors.current
    val year = state.calendarMonth.year
    val today = LocalDate.now()

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        BrutalistCard(
            containerColor = colors.mustard,
            shadowColor = colors.brickRed,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { onShiftYear(-1) }, enabled = year > 1900) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Prev year", tint = colors.ink)
                }
                Text(
                    text = stringResource(R.string.cal_year_header, year),
                    style = MocTypography.materialTypography.headlineMedium,
                    color = colors.ink
                )
                IconButton(onClick = { onShiftYear(1) }, enabled = year < 2100) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next year", tint = colors.ink)
                }
            }
        }

        val months = remember { (1..12).toList() }
        val cardColors = listOf(
            colors.cardPaper, colors.blushPink, colors.dustBlue,
            colors.mossTeal, colors.sheetPaper, colors.mustard
        )
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(months, key = { it }) { m ->
                val ym = YearMonth.of(year, m)
                val holidaysInMonth = state.holidays.count { it.date.year == year && it.date.monthValue == m }
                val bg = cardColors[(m - 1) % cardColors.size]
                val isCurrentMonth = today.year == year && today.monthValue == m

                BrutalistCard(
                    containerColor = bg,
                    shadowColor = if (isCurrentMonth) colors.redOrangeInk else colors.ink,
                    onClick = { onSelectMonth(m) },
                    reduceMotion = reduceMotion,
                    contentPadding = PaddingValues(8.dp)
                ) {
                    val locale = LocalMocLanguage.current.toLocale()
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = ym.month.getDisplayName(TextStyle.SHORT, locale).uppercase(locale),
                            style = MocTypography.materialTypography.labelMedium.copy(fontWeight = FontWeight.Black),
                            color = colors.ink
                        )
                        Text(
                            text = stringResource(R.string.cal_month_days, ym.lengthOfMonth()),
                            style = MocTypography.materialTypography.labelSmall,
                            color = colors.ink.copy(alpha = 0.8f)
                        )
                        if (holidaysInMonth > 0) {
                            RubberStampBadge(
                                text = stringResource(R.string.cal_month_holidays, holidaysInMonth),
                                stampColor = colors.redOrangeInk,
                                rotationDegrees = -2f
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun YearMonthJumpDialog(
    current: YearMonth,
    vi: Boolean,
    reduceMotion: Boolean,
    onDismiss: () -> Unit,
    onSelect: (YearMonth) -> Unit
) {
    val colors = LocalMocColors.current
    var pickedYear by remember { mutableIntStateOf(current.year) }
    var pickedMonth by remember { mutableIntStateOf(current.monthValue) }

    Dialog(onDismissRequest = onDismiss) {
        BrutalistCard(
            containerColor = colors.sheetPaper,
            shadowColor = colors.ink,
            shadowOffset = 6.dp
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.cal_jump_title),
                    style = MocTypography.materialTypography.titleMedium,
                    color = colors.ink
                )

                // Fast Year Steppers (-10, -1, Year, +1, +10)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BrutalistButton("-10", { pickedYear = (pickedYear - 10).coerceAtLeast(1900) }, containerColor = colors.cardPaper, reduceMotion = reduceMotion)
                    BrutalistButton("-1", { pickedYear = (pickedYear - 1).coerceAtLeast(1900) }, containerColor = colors.cardPaper, reduceMotion = reduceMotion)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .background(colors.mustard, RoundedCornerShape(3.dp))
                            .border(2.dp, colors.ink, RoundedCornerShape(3.dp))
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = pickedYear.toString(),
                            style = MocTypography.materialTypography.titleLarge,
                            color = colors.ink
                        )
                    }
                    BrutalistButton("+1", { pickedYear = (pickedYear + 1).coerceAtMost(2100) }, containerColor = colors.cardPaper, reduceMotion = reduceMotion)
                    BrutalistButton("+10", { pickedYear = (pickedYear + 10).coerceAtMost(2100) }, containerColor = colors.cardPaper, reduceMotion = reduceMotion)
                }

                // 12 Month Grid
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    (1..12).chunked(4).forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            row.forEach { m ->
                                val selected = pickedMonth == m
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(if (selected) colors.redOrangeInk else colors.cardPaper)
                                        .border(2.dp, colors.ink, RoundedCornerShape(3.dp))
                                        .clickable { pickedMonth = m }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = stringResource(R.string.cal_jump_month_chip, m),
                                        style = MocTypography.materialTypography.labelMedium,
                                        color = if (selected) Color(0xFFF7EEDA) else colors.ink,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BrutalistButton(
                        text = stringResource(R.string.cal_cancel),
                        onClick = onDismiss,
                        containerColor = colors.cardPaper,
                        reduceMotion = reduceMotion,
                        modifier = Modifier.weight(1f)
                    )
                    BrutalistButton(
                        text = stringResource(R.string.cal_go),
                        onClick = { onSelect(YearMonth.of(pickedYear, pickedMonth)) },
                        containerColor = colors.mustard,
                        shadowColor = colors.brickRed,
                        reduceMotion = reduceMotion,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

private fun buildMonthCells(ym: YearMonth, weekStart: DayOfWeek): List<LocalDate?> {
    val firstDay = ym.atDay(1)
    val leadingBlanks = (firstDay.dayOfWeek.value - weekStart.value).mod(7)
    val totalDays = ym.lengthOfMonth()
    val list = ArrayList<LocalDate?>(42)
    repeat(leadingBlanks) { list.add(null) }
    for (d in 1..totalDays) {
        list.add(ym.atDay(d))
    }
    while (list.size % 7 != 0) {
        list.add(null)
    }
    return list
}
