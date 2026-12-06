package com.moc.calendar.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.moc.calendar.R
import com.moc.calendar.core.i18n.LunarLocalization
import com.moc.calendar.domain.event.MocEvent
import com.moc.calendar.ui.MocUiState
import com.moc.calendar.ui.components.BrutalistButton
import com.moc.calendar.ui.components.BrutalistCard
import com.moc.calendar.ui.components.CanceledEventText
import com.moc.calendar.ui.components.CountryFlagStamp
import com.moc.calendar.ui.components.DoubleLineSectionDivider
import com.moc.calendar.ui.components.PerforatedTicketDivider
import com.moc.calendar.ui.components.RubberStampBadge
import com.moc.calendar.ui.components.TearOffCalendarHero
import com.moc.calendar.ui.components.WorldCountryBanner
import com.moc.calendar.ui.theme.LocalMocColors
import com.moc.calendar.ui.theme.LocalMocLanguage
import com.moc.calendar.ui.theme.MocTypography
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

@Composable
fun TodayScreen(
    state: MocUiState,
    reduceMotion: Boolean,
    onTearToNextDay: () -> Unit,
    onFlipToPrevDay: () -> Unit,
    onJumpToToday: () -> Unit,
    onPlayTearSound: () -> Unit,
    onOpenDayDetail: (LocalDate) -> Unit,
    onQuickAddEvent: (LocalDate) -> Unit,
    onEditEvent: (MocEvent) -> Unit,
    onExitWorldMode: () -> Unit,
    onOpenWorldScreen: () -> Unit,
    onOpenEventsScreen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalMocColors.current
    val language = LocalMocLanguage.current
    val vi = state.vi
    val today = LocalDate.now()

    val currentSheet = remember(state.selectedDate, state.events, state.holidays, state.activeCountry) {
        state.buildTearSheet(state.selectedDate)
    }
    val nextSheet = remember(state.selectedDate, state.events, state.holidays, state.activeCountry) {
        state.buildTearSheet(state.selectedDate.plusDays(1))
    }
    val todaySheet = remember(today, state.events, state.holidays, state.activeCountry) {
        state.buildTearSheet(today)
    }

    val upcomingPairs = remember(state.events, today) {
        state.events
            .filter { !it.isCanceled }
            .mapNotNull { evt ->
                val next = evt.nextOccurrence(today) ?: return@mapNotNull null
                val days = evt.daysUntilNext(today) ?: return@mapNotNull null
                Triple(evt, next, days)
            }
            .sortedBy { it.third }
            .take(5)
    }

    val onThisDayEvents = remember(state.events, state.selectedDate) {
        state.events.filter { evt ->
            evt.month == state.selectedDate.monthValue &&
                evt.day == state.selectedDate.dayOfMonth &&
                evt.year < state.selectedDate.year
        }
    }

    val nextCountdown = upcomingPairs.firstOrNull()

    var nowInstant by remember { mutableStateOf(ZonedDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowInstant = ZonedDateTime.now()
            delay(1000L)
        }
    }

    val quoteResIds = remember {
        listOf(
            R.string.daily_quote_1,
            R.string.daily_quote_2,
            R.string.daily_quote_3,
            R.string.daily_quote_4
        )
    }
    val quoteRes = quoteResIds[currentSheet.date.dayOfYear.mod(quoteResIds.size)]

    val moonPhaseResIds = remember {
        listOf(
            R.string.moon_new,
            R.string.moon_waxing_crescent,
            R.string.moon_first_quarter,
            R.string.moon_waxing_gibbous,
            R.string.moon_full,
            R.string.moon_waning_gibbous,
            R.string.moon_last_quarter,
            R.string.moon_waning_crescent
        )
    }
    val moonPhaseRes = moonPhaseResIds[LunarLocalization.moonPhaseIndex(currentSheet.lunarDate.day)]

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (state.isWorldMode) {
            item {
                WorldCountryBanner(
                    country = state.activeCountry,
                    isWorldMode = true,
                    vi = vi,
                    reduceMotion = reduceMotion,
                    onExitWorldMode = onExitWorldMode,
                    onSwitchCountryClick = onOpenWorldScreen
                )
            }
        }

        // 1. Signature Tear-Off Calendar Sheet Hero
        item {
            TearOffCalendarHero(
                currentSheet = currentSheet,
                nextSheet = nextSheet,
                vi = vi,
                reduceMotion = reduceMotion,
                useCjkNumerals = state.settings.useCjkNumerals,
                onTearToNextDay = onTearToNextDay,
                onFlipToPrevDay = onFlipToPrevDay,
                onJumpToToday = onJumpToToday,
                onPlayTearSound = onPlayTearSound,
                onSheetTapped = { onOpenDayDetail(state.selectedDate) }
            )
        }

        // 2. Prominent Today's Page Arrival Card
        if (todaySheet.events.isNotEmpty() || todaySheet.holidays.isNotEmpty()) {
            item {
                BrutalistCard(
                    containerColor = colors.mustard,
                    shadowColor = colors.brickRed,
                    onClick = { onOpenDayDetail(today) },
                    reduceMotion = reduceMotion
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(
                                    imageVector = Icons.Filled.NotificationsActive,
                                    contentDescription = null,
                                    tint = colors.ink
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.today_happening_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.ink
                                )
                            }
                            RubberStampBadge(
                                text = stringResource(R.string.today_stamp_on_day),
                                stampColor = colors.redOrangeInk
                            )
                        }
                        todaySheet.holidays.forEach { holiday ->
                            Text(
                                text = "• ${holiday.localName} (${holiday.englishName})",
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                                color = colors.ink
                            )
                        }
                        todaySheet.events.forEach { event ->
                            CanceledEventText(
                                text = "• ${event.title}",
                                isCanceled = event.isCanceled,
                                color = colors.ink
                            )
                        }
                    }
                }
            }
        }

        // 3. Next Anniversary Countdown Card (Blush Pink + Brick Red shadow)
        item {
            DoubleLineSectionDivider(stringResource(R.string.today_next_anniversary))
            Spacer(Modifier.height(8.dp))
            BrutalistCard(
                containerColor = colors.blushPink,
                shadowColor = colors.brickRed,
                onClick = {
                    if (nextCountdown != null) onEditEvent(nextCountdown.first)
                    else onQuickAddEvent(state.selectedDate)
                },
                reduceMotion = reduceMotion
            ) {
                if (nextCountdown == null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.today_no_milestone),
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.ink
                            )
                            Text(
                                text = stringResource(R.string.today_no_milestone_sub),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.ink.copy(alpha = 0.85f)
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        BrutalistButton(
                            text = stringResource(R.string.today_btn_add),
                            onClick = { onQuickAddEvent(state.selectedDate) },
                            containerColor = colors.mustard,
                            reduceMotion = reduceMotion
                        )
                    }
                } else {
                    val (evt, nextDate, daysLeft) = nextCountdown
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(evt.tag.labelRes()).uppercase(language.toLocale()),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.ink.copy(alpha = 0.8f)
                            )
                            Text(
                                text = evt.title,
                                style = MaterialTheme.typography.titleLarge,
                                color = colors.ink,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${LunarLocalization.formatDateByLanguage(nextDate, language)} · ${evt.formattedOriginalDate(vi)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.ink.copy(alpha = 0.85f)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        AnimatedContent(
                            targetState = daysLeft,
                            transitionSpec = {
                                if (reduceMotion) fadeIn() togetherWith fadeOut()
                                else (slideInVertically { -it } + fadeIn()) togetherWith (slideOutVertically { it } + fadeOut())
                            },
                            label = "countdownDigits"
                        ) { count ->
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "$count",
                                    style = MaterialTheme.typography.displayLarge.copy(
                                        fontFamily = MocTypography.StencilDigitsFont,
                                        fontSize = 42.sp,
                                        lineHeight = 42.sp
                                    ),
                                    color = colors.ink
                                )
                                Text(
                                    text = if (count == 0L) {
                                        stringResource(R.string.today_countdown_today)
                                    } else {
                                        pluralStringResource(R.plurals.days_remaining, count.toInt(), count.toInt()).uppercase(language.toLocale())
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.ink
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. Quick Add (Moss Teal) + World Snapshot (Dust Blue)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BrutalistCard(
                    modifier = Modifier.weight(1f),
                    containerColor = colors.mossTeal,
                    shadowColor = colors.ink,
                    onClick = { onQuickAddEvent(state.selectedDate) },
                    reduceMotion = reduceMotion
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Add, contentDescription = null, tint = colors.ink)
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.today_quick_add),
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = pluralStringResource(
                                R.plurals.saved_events_count,
                                state.events.size,
                                state.events.size
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.ink
                        )
                        Text(
                            text = stringResource(R.string.today_quick_add_sub),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.ink.copy(alpha = 0.85f)
                        )
                    }
                }

                val timeFmt = remember { DateTimeFormatter.ofPattern("HH:mm:ss") }
                val shortFmt = remember { DateTimeFormatter.ofPattern("HH:mm") }
                val activeZoned = nowInstant.withZoneSameInstant(state.activeCountry.zoneId)
                BrutalistCard(
                    modifier = Modifier.weight(1f),
                    containerColor = colors.dustBlue,
                    shadowColor = colors.indigo,
                    onClick = onOpenWorldScreen,
                    reduceMotion = reduceMotion
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Public, contentDescription = null, tint = colors.ink)
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = state.activeCountry.code,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.ink
                                )
                            }
                            CountryFlagStamp(
                                colorsHex = state.activeCountry.primaryColorsHex,
                                countryCode = state.activeCountry.code,
                                modifier = Modifier.height(20.dp)
                            )
                        }
                        Text(
                            text = activeZoned.format(timeFmt),
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = MocTypography.MonoLatinFont
                            ),
                            color = colors.ink,
                            maxLines = 1
                        )
                        Text(
                            text = stringResource(R.string.today_good_time_hint, activeZoned.format(shortFmt)),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.ink.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // 5. Daily Page Digest: Quote, Solar Term, Moon Phase, UTC+7 vs +8 Tooltip (Olive / Card Paper)
        if (state.settings.showDailyContent) {
            item {
                DoubleLineSectionDivider(stringResource(R.string.today_daily_digest))
                Spacer(Modifier.height(8.dp))
                BrutalistCard(
                    containerColor = colors.sheetPaper,
                    shadowColor = colors.olive
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = colors.redOrangeInk)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "“${stringResource(quoteRes)}”",
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.ink
                            )
                        }
                        PerforatedTicketDivider(notchBackground = colors.appBackground)
                        Text(
                            text = "${stringResource(R.string.today_solar_term_prefix)} ${LunarLocalization.solarTermName(currentSheet.solarTerm, language)} · ${stringResource(R.string.today_moon_phase_prefix)} ${stringResource(moonPhaseRes)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = colors.ink
                        )
                        Text(
                            text = "${LunarLocalization.lunarFullAnnouncement(currentSheet.lunarDate, language)} · ${LunarLocalization.zodiacAnimal(currentSheet.lunarDate.year, language)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.inkMuted
                        )
                        if (state.settings.showLunarTraditionTooltip) {
                            Row(verticalAlignment = Alignment.Top) {
                                Icon(Icons.Filled.Info, contentDescription = null, tint = colors.tealHangingBar, modifier = Modifier.padding(top = 2.dp))
                                Spacer(Modifier.width(6.dp))
                                Column {
                                    Text(
                                        text = stringResource(R.string.lunar_tradition_label),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                        color = colors.tealHangingBar
                                    )
                                    Text(
                                        text = stringResource(R.string.lunar_tradition_tooltip),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.inkMuted
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 6. On This Day Card (Card Paper with Plum Shadow)
        item {
            DoubleLineSectionDivider(stringResource(R.string.today_on_this_day))
            Spacer(Modifier.height(8.dp))
            BrutalistCard(
                containerColor = colors.cardPaper,
                shadowColor = colors.plum
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.History, contentDescription = null, tint = colors.ink)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.today_on_this_day),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.ink
                        )
                    }
                    if (onThisDayEvents.isEmpty()) {
                        Text(
                            text = stringResource(R.string.today_on_this_day_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.inkMuted
                        )
                    } else {
                        onThisDayEvents.forEach { past ->
                            Text(
                                text = "• ${past.year}: ${past.title}",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = colors.ink
                            )
                        }
                    }
                }
            }
        }

        // 7. Upcoming Events Ticket Card
        if (upcomingPairs.isNotEmpty()) {
            item {
                DoubleLineSectionDivider(stringResource(R.string.today_upcoming_section))
                Spacer(Modifier.height(8.dp))
                BrutalistCard(
                    containerColor = colors.mustard.copy(alpha = 0.25f),
                    shadowColor = colors.ink
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        upcomingPairs.forEachIndexed { idx, (event, nextDate, days) ->
                            if (idx > 0) {
                                PerforatedTicketDivider(notchBackground = colors.appBackground)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = event.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${LunarLocalization.formatDateByLanguage(nextDate, language)} · ${event.formattedOriginalDate(vi)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.inkMuted
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                RubberStampBadge(
                                    text = if (days == 0L) {
                                        stringResource(R.string.today_countdown_today)
                                    } else {
                                        "${days}D"
                                    },
                                    stampColor = if (days <= 1L) colors.redOrangeInk else colors.tealHangingBar,
                                    rotationDegrees = -2f
                                )
                            }
                        }
                        BrutalistButton(
                            text = stringResource(R.string.today_view_all_events),
                            onClick = onOpenEventsScreen,
                            containerColor = colors.mustard,
                            reduceMotion = reduceMotion,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}
