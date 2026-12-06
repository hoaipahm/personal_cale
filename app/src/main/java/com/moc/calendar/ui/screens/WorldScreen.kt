package com.moc.calendar.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.moc.calendar.R
import com.moc.calendar.domain.holiday.HolidayCategory
import com.moc.calendar.domain.holiday.MovingHolidaysEngine
import com.moc.calendar.domain.world.CountryCatalog
import com.moc.calendar.ui.MocUiState
import com.moc.calendar.ui.components.BrutalistButton
import com.moc.calendar.ui.components.BrutalistCard
import com.moc.calendar.ui.components.CountryFlagStamp
import com.moc.calendar.ui.components.DoubleLineSectionDivider
import com.moc.calendar.ui.components.RubberStampBadge
import com.moc.calendar.ui.components.WorldCountryBanner
import com.moc.calendar.ui.theme.LocalMocColors
import com.moc.calendar.ui.theme.LocalMocLanguage
import com.moc.calendar.ui.theme.MocTypography
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun WorldScreen(
    state: MocUiState,
    reduceMotion: Boolean,
    onSelectCountry: (String, Boolean) -> Unit,
    onExitWorldMode: () -> Unit,
    onSetPreviewYear: (Int) -> Unit,
    onOpenCompareShortcut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalMocColors.current
    val lang = LocalMocLanguage.current
    val vi = state.vi
    var searchQuery by remember { mutableStateOf("") }
    var categoryFilter by remember { mutableStateOf<HolidayCategory?>(null) }

    val matchingCountries = remember(searchQuery) {
        CountryCatalog.search(searchQuery)
    }

    val filteredHolidays = remember(state.worldPreviewHolidays, categoryFilter) {
        if (categoryFilter == null) state.worldPreviewHolidays
        else state.worldPreviewHolidays.filter { it.category == categoryFilter }
    }

    val bridgeDays = remember(state.worldPreviewHolidays, state.activeCountry, state.worldPreviewYear) {
        MovingHolidaysEngine.findBridgeDays(
            holidays = state.worldPreviewHolidays,
            weekendDays = state.activeCountry.weekendDays,
            year = state.worldPreviewYear
        )
    }

    val localNow = remember(state.activeCountry) {
        ZonedDateTime.now().withZoneSameInstant(state.activeCountry.zoneId)
    }
    val callHintGood = localNow.hour in 9..20
    val localTimeStr = remember(localNow) { localNow.format(DateTimeFormatter.ofPattern("HH:mm")) }

    val holidayCardPalette = listOf(
        colors.cardPaper,
        colors.mustard,
        colors.blushPink,
        colors.mossTeal,
        colors.dustBlue
    )

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (state.isWorldMode) {
            item {
                WorldCountryBanner(
                    country = state.activeCountry,
                    isWorldMode = true,
                    vi = vi,
                    reduceMotion = reduceMotion,
                    onExitWorldMode = onExitWorldMode,
                    onSwitchCountryClick = {}
                )
            }
        }

        item {
            Text(
                text = stringResource(R.string.world_title),
                style = MocTypography.materialTypography.headlineMedium,
                color = colors.ink
            )
            Text(
                text = stringResource(R.string.world_subtitle),
                style = MocTypography.materialTypography.bodyMedium,
                color = colors.inkMuted
            )
        }

        // Country search bar
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text(stringResource(R.string.world_search_hint))
                },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = colors.ink) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = colors.cardPaper,
                    unfocusedContainerColor = colors.cardPaper,
                    focusedBorderColor = colors.ink,
                    unfocusedBorderColor = colors.ink,
                    focusedTextColor = colors.ink,
                    unfocusedTextColor = colors.ink
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Horizontal Country Flag Picker Strip
        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 4.dp)
            ) {
                items(matchingCountries.take(40), key = { it.code }) { country ->
                    val isSelected = country.code == state.activeCountry.code
                    val isCached = state.cachedCountryYearKeys.contains("${country.code}:${state.worldPreviewYear}")
                    BrutalistCard(
                        containerColor = if (isSelected) colors.mustard else colors.cardPaper,
                        shadowColor = if (isSelected) colors.redOrangeInk else colors.ink,
                        onClick = { onSelectCountry(country.code, false) },
                        reduceMotion = reduceMotion,
                        contentPadding = PaddingValues(10.dp),
                        modifier = Modifier.width(156.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CountryFlagStamp(
                                    colorsHex = country.primaryColorsHex,
                                    countryCode = country.code
                                )
                                if (isCached) {
                                    Icon(
                                        imageVector = Icons.Filled.OfflinePin,
                                        contentDescription = "Offline cached",
                                        tint = colors.tealHangingBar,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Text(
                                text = country.displayName(lang),
                                style = MocTypography.materialTypography.titleMedium,
                                color = colors.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = country.localName,
                                style = MocTypography.materialTypography.labelSmall,
                                color = colors.inkMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Active Country Details + Open in Calendar CTA
        item {
            val active = state.activeCountry
            val locale = lang.toLocale()
            val weekStartText = active.weekStart.getDisplayName(TextStyle.FULL, locale)
            val weekendText = active.weekendDays.joinToString(" & ") {
                it.getDisplayName(TextStyle.SHORT, locale)
            }
            BrutalistCard(
                containerColor = colors.sheetPaper,
                shadowColor = colors.ink
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CountryFlagStamp(
                                colorsHex = active.primaryColorsHex,
                                countryCode = active.code
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "${active.displayName(lang)} (${active.code})",
                                    style = MocTypography.materialTypography.titleLarge,
                                    color = colors.ink
                                )
                                Text(
                                    text = "${active.region} · ${active.timeZoneId}",
                                    style = MocTypography.materialTypography.labelSmall,
                                    color = colors.inkMuted
                                )
                            }
                        }
                    }
                    Text(
                        text = stringResource(R.string.world_week_info, weekStartText, weekendText),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.ink
                    )
                    Text(
                        text = "${stringResource(R.string.today_good_time_hint, localTimeStr)} · ${if (callHintGood) stringResource(R.string.world_good_call_yes) else stringResource(R.string.world_good_call_late)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (callHintGood) colors.tealHangingBar else colors.redOrangeInk
                    )
                    if (bridgeDays.isNotEmpty()) {
                        val firstBridge = bridgeDays.first()
                        RubberStampBadge(
                            text = "${stringResource(R.string.world_bridge_label)}: ${firstBridge.ptoDates.first()} → ${firstBridge.totalBreakDays}D",
                            stampColor = colors.redOrangeInk,
                            rotationDegrees = -1f
                        )
                    }
                    BrutalistButton(
                        text = stringResource(R.string.world_open_country, active.displayName(lang)),
                        onClick = { onSelectCountry(active.code, true) },
                        containerColor = colors.mossTeal,
                        reduceMotion = reduceMotion,
                        modifier = Modifier.fillMaxWidth(),
                        leadingIcon = { Icon(Icons.Filled.CalendarMonth, contentDescription = null, tint = colors.ink) }
                    )
                    BrutalistButton(
                        text = stringResource(R.string.world_compare_shortcut),
                        onClick = onOpenCompareShortcut,
                        containerColor = colors.dustBlue,
                        reduceMotion = reduceMotion,
                        modifier = Modifier.fillMaxWidth(),
                        leadingIcon = { Icon(Icons.AutoMirrored.Filled.CompareArrows, contentDescription = null, tint = colors.inkForContainer(colors.dustBlue)) }
                    )
                }
            }
        }

        // Year Selector + Holiday List for selected country
        item {
            DoubleLineSectionDivider(
                stringResource(R.string.world_holidays_header, state.activeCountry.code, state.worldPreviewYear)
            )
            Spacer(Modifier.height(8.dp))
            BrutalistCard(
                containerColor = colors.mustard,
                shadowColor = colors.brickRed,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { onSetPreviewYear(state.worldPreviewYear - 1) }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Prev year", tint = colors.ink)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = state.worldPreviewYear.toString(),
                            style = MocTypography.materialTypography.titleLarge,
                            color = colors.ink
                        )
                        if (state.isLoadingHolidays) {
                            Text(
                                text = stringResource(R.string.world_loading),
                                style = MocTypography.materialTypography.labelSmall,
                                color = colors.ink
                            )
                        } else if (state.isOfflineHolidayFallback) {
                            Text(
                                text = stringResource(R.string.world_offline),
                                style = MocTypography.materialTypography.labelSmall,
                                color = colors.redOrangeInk
                            )
                        }
                    }
                    IconButton(onClick = { onSetPreviewYear(state.worldPreviewYear + 1) }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next year", tint = colors.ink)
                    }
                }
            }
        }

        if (filteredHolidays.isEmpty()) {
            item {
                BrutalistCard(containerColor = colors.cardPaper, shadowColor = colors.ink) {
                    Text(
                        text = stringResource(R.string.world_empty_holidays, state.activeCountry.displayName(lang), state.worldPreviewYear),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.inkMuted
                    )
                }
            }
        } else {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    BrutalistButton(stringResource(R.string.world_filter_all), { categoryFilter = null }, containerColor = if (categoryFilter == null) colors.mustard else colors.cardPaper, reduceMotion = reduceMotion, modifier = Modifier.weight(1f))
                    BrutalistButton(stringResource(R.string.world_filter_public), { categoryFilter = HolidayCategory.PUBLIC }, containerColor = if (categoryFilter == HolidayCategory.PUBLIC) colors.mustard else colors.cardPaper, reduceMotion = reduceMotion, modifier = Modifier.weight(1f))
                    BrutalistButton(stringResource(R.string.world_filter_observance), { categoryFilter = HolidayCategory.OBSERVANCE }, containerColor = if (categoryFilter == HolidayCategory.OBSERVANCE) colors.mustard else colors.cardPaper, reduceMotion = reduceMotion, modifier = Modifier.weight(1f))
                }
            }
            itemsIndexed(filteredHolidays) { idx, holiday ->
                val bg = holidayCardPalette[idx % holidayCardPalette.size]
                val tagText = when (holiday.category) {
                    HolidayCategory.PUBLIC -> stringResource(R.string.world_tag_public)
                    HolidayCategory.BANK -> stringResource(R.string.world_tag_bank)
                    HolidayCategory.LUNAR_TRADITIONAL -> stringResource(R.string.world_tag_lunar)
                    HolidayCategory.OBSERVANCE -> stringResource(R.string.world_tag_observance)
                }
                BrutalistCard(
                    containerColor = bg,
                    shadowColor = colors.ink
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "%02d/%02d/%04d".format(
                                    holiday.date.dayOfMonth,
                                    holiday.date.monthValue,
                                    holiday.date.year
                                ),
                                style = MocTypography.materialTypography.labelSmall.copy(fontWeight = FontWeight.Black),
                                color = colors.redOrangeInk
                            )
                            Text(
                                text = holiday.localName,
                                style = MocTypography.materialTypography.titleMedium,
                                color = colors.ink
                            )
                            if (holiday.englishName != holiday.localName) {
                                Text(
                                    text = holiday.englishName,
                                    style = MocTypography.materialTypography.bodyMedium,
                                    color = colors.ink.copy(alpha = 0.85f)
                                )
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        RubberStampBadge(text = tagText, stampColor = colors.ink)
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}
