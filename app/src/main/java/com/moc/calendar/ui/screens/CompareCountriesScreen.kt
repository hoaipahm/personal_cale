package com.moc.calendar.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.moc.calendar.R
import com.moc.calendar.data.local.ComparePresetEntity
import com.moc.calendar.domain.holiday.HolidayCategory
import com.moc.calendar.domain.holiday.HolidayItem
import com.moc.calendar.domain.world.CountryCatalog
import com.moc.calendar.domain.world.CountryInfo
import com.moc.calendar.ui.MocUiState
import com.moc.calendar.ui.components.BrutalistButton
import com.moc.calendar.ui.components.BrutalistCard
import com.moc.calendar.ui.components.CountryFlagStamp
import com.moc.calendar.ui.components.DoubleLineSectionDivider
import com.moc.calendar.ui.components.RubberStampBadge
import com.moc.calendar.ui.theme.LocalMocColors
import com.moc.calendar.ui.theme.LocalMocLanguage
import java.time.YearMonth
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle

@Composable
fun CompareCountriesScreen(
    state: MocUiState,
    presets: List<ComparePresetEntity>,
    reduceMotion: Boolean,
    onFetchCountryYear: suspend (String, Int) -> List<HolidayItem>,
    onSavePreset: (String, List<String>) -> Unit,
    onDeletePreset: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalMocColors.current
    val lang = LocalMocLanguage.current
    val vi = state.vi

    var selectedCodes by remember { mutableStateOf(listOf(state.settings.defaultCountryCode, "US", "JP").distinct().take(3)) }
    var includeHome by remember { mutableStateOf(true) }
    var ym by remember { mutableStateOf(YearMonth.now()) }
    var holidaysByCode by remember { mutableStateOf<Map<String, List<HolidayItem>>>(emptyMap()) }
    var pickingSlotIndex by remember { mutableIntStateOf(-1) }
    var onlyInterestingDays by remember { mutableStateOf(true) }

    val activeList = remember(selectedCodes, includeHome, state.settings.defaultCountryCode) {
        val base = if (includeHome) {
            listOf(state.settings.defaultCountryCode) + selectedCodes.filter { it != state.settings.defaultCountryCode }
        } else {
            selectedCodes
        }
        base.distinct().take(3).map { CountryCatalog.findByCode(it) }
    }

    LaunchedEffect(activeList, ym.year) {
        val map = mutableMapOf<String, List<HolidayItem>>()
        activeList.forEach { c ->
            map[c.code] = onFetchCountryYear(c.code, ym.year)
        }
        holidaysByCode = map
    }

    val now = remember { ZonedDateTime.now() }
    val timeFmt = remember { DateTimeFormatter.ofPattern("HH:mm") }
    val allDaysInMonth = remember(ym) { (1..ym.lengthOfMonth()).map { ym.atDay(it) } }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(stringResource(R.string.mod_compare), style = MaterialTheme.typography.headlineMedium, color = colors.ink)
            Text(stringResource(R.string.mod_compare_desc), style = MaterialTheme.typography.bodyMedium, color = colors.inkMuted)
        }

        // Country Column Selector (2-3 slots)
        item {
            BrutalistCard(containerColor = colors.sheetPaper, shadowColor = colors.ink) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.compare_include_home), style = MaterialTheme.typography.bodyMedium, color = colors.ink)
                        Switch(checked = includeHome, onCheckedChange = { includeHome = it })
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        for (slot in 0..2) {
                            val country = activeList.getOrNull(slot)
                            val slotBg = when (slot) {
                                0 -> colors.mustard
                                1 -> colors.dustBlue
                                else -> colors.blushPink
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(slotBg)
                                    .border(2.dp, colors.ink, RoundedCornerShape(4.dp))
                                    .clickable { pickingSlotIndex = slot }
                                    .padding(8.dp)
                            ) {
                                if (country != null) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                                        CountryFlagStamp(country.primaryColorsHex, country.code)
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = country.displayName(vi),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                            color = colors.ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = now.withZoneSameInstant(country.zoneId).format(timeFmt),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.redOrangeInk
                                        )
                                    }
                                } else {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                                        Icon(Icons.Filled.Add, contentDescription = null, tint = colors.ink)
                                        Text(stringResource(R.string.today_btn_add), style = MaterialTheme.typography.labelSmall, color = colors.ink)
                                    }
                                }
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BrutalistButton(
                            text = stringResource(R.string.compare_save_preset),
                            onClick = {
                                val title = activeList.joinToString(" · ") { it.code }
                                onSavePreset(title, activeList.map { it.code })
                            },
                            containerColor = colors.mossTeal,
                            reduceMotion = reduceMotion,
                            modifier = Modifier.weight(1f),
                            leadingIcon = { Icon(Icons.Filled.Bookmark, contentDescription = null, tint = colors.ink) }
                        )
                    }
                }
            }
        }

        // Saved Presets
        if (presets.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    presets.forEach { preset ->
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(colors.cardPaper)
                                .border(2.dp, colors.ink, RoundedCornerShape(4.dp))
                                .clickable {
                                    selectedCodes = preset.countryCodesCsv.split(",").filter { it.isNotBlank() }.take(3)
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(preset.name, style = MaterialTheme.typography.labelSmall, color = colors.ink)
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                Icons.Filled.Delete,
                                contentDescription = "Delete",
                                tint = colors.redOrangeInk,
                                modifier = Modifier.clickable { onDeletePreset(preset.id) }
                            )
                        }
                    }
                }
            }
        }

        // Month Stepper + Filter Toggle
        item {
            BrutalistCard(containerColor = colors.mustard, shadowColor = colors.brickRed, contentPadding = PaddingValues(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { ym = ym.minusMonths(1) }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Prev", tint = colors.ink)
                    }
                    Text("${ym.monthValue}/${ym.year}", style = MaterialTheme.typography.titleLarge, color = colors.ink)
                    IconButton(onClick = { ym = ym.plusMonths(1) }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next", tint = colors.ink)
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.compare_only_notable), style = MaterialTheme.typography.bodyMedium, color = colors.ink)
                Switch(checked = onlyInterestingDays, onCheckedChange = { onlyInterestingDays = it })
            }
        }

        // Side-by-Side Month Day Rows
        val visibleDays = allDaysInMonth.filter { date ->
            if (!onlyInterestingDays) return@filter true
            activeList.any { c ->
                val hasHoliday = holidaysByCode[c.code].orEmpty().any { it.date == date }
                val isWeekend = date.dayOfWeek in c.weekendDays
                hasHoliday || isWeekend
            }
        }

        items(visibleDays, key = { it.toString() }) { date ->
            val statuses = activeList.map { c ->
                val hols = holidaysByCode[c.code].orEmpty().filter { it.date == date }
                val isOff = date.dayOfWeek in c.weekendDays || hols.any { it.category == HolidayCategory.PUBLIC || it.category == HolidayCategory.BANK }
                Triple(c, isOff, hols)
            }
            val allOff = statuses.isNotEmpty() && statuses.all { it.second }
            val differ = statuses.map { it.second }.distinct().size > 1

            val rowBg = when {
                allOff -> colors.mossTeal
                differ -> colors.blushPink.copy(alpha = 0.65f)
                else -> colors.cardPaper
            }

            BrutalistCard(containerColor = rowBg, shadowColor = colors.ink, contentPadding = PaddingValues(10.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val dayShort = date.dayOfWeek.getDisplayName(TextStyle.SHORT, lang.toLocale())
                        Text(
                            text = "${date.dayOfMonth} ($dayShort)",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.ink
                        )
                        if (allOff) {
                            RubberStampBadge(stringResource(R.string.compare_all_off), stampColor = colors.ink, rotationDegrees = -2f)
                        } else if (differ) {
                            RubberStampBadge(stringResource(R.string.compare_differ), stampColor = colors.redOrangeInk, rotationDegrees = 2f)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        statuses.forEach { (country, isOff, hols) ->
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .background(colors.sheetPaper.copy(alpha = 0.75f), RoundedCornerShape(3.dp))
                                    .border(1.dp, colors.ink, RoundedCornerShape(3.dp))
                                    .padding(6.dp)
                            ) {
                                val statusLabel = if (isOff) stringResource(R.string.compare_status_off) else stringResource(R.string.compare_status_work)
                                Text(
                                    text = "${country.code}: $statusLabel",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                    color = if (isOff) colors.redOrangeInk else colors.ink
                                )
                                hols.forEach { h ->
                                    Text(
                                        text = h.localName,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                        color = colors.ink,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (pickingSlotIndex >= 0) {
        var search by remember { mutableStateOf("") }
        val filtered = remember(search) { CountryCatalog.search(search).take(50) }
        Dialog(onDismissRequest = { pickingSlotIndex = -1 }) {
            BrutalistCard(containerColor = colors.sheetPaper, shadowColor = colors.ink, shadowOffset = 6.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        label = { Text(stringResource(R.string.nav_world)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyColumn(modifier = Modifier.height(300.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(filtered, key = { it.code }) { c ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(colors.cardPaper, RoundedCornerShape(3.dp))
                                    .border(1.5.dp, colors.ink, RoundedCornerShape(3.dp))
                                    .clickable {
                                        val mutable = selectedCodes.toMutableList()
                                        if (pickingSlotIndex < mutable.size) mutable[pickingSlotIndex] = c.code
                                        else mutable.add(c.code)
                                        selectedCodes = mutable.distinct().take(3)
                                        pickingSlotIndex = -1
                                    }
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CountryFlagStamp(c.primaryColorsHex, c.code)
                                Spacer(Modifier.width(8.dp))
                                Text("${c.displayName(lang)} (${c.code})", style = MaterialTheme.typography.bodyMedium, color = colors.ink)
                            }
                        }
                    }
                    BrutalistButton(stringResource(R.string.btn_back), { pickingSlotIndex = -1 }, containerColor = colors.mustard, reduceMotion = reduceMotion, modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}
