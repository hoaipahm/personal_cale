package com.moc.calendar.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.moc.calendar.R
import com.moc.calendar.core.i18n.LunarLocalization
import com.moc.calendar.domain.calendar.SecondaryCalendarSystem
import com.moc.calendar.domain.calendar.SecondaryCalendars
import com.moc.calendar.domain.event.EventTemplateCalculators
import com.moc.calendar.domain.lunar.VietnameseLunarCalendar
import com.moc.calendar.domain.world.CountryCatalog
import com.moc.calendar.ui.components.BrutalistButton
import com.moc.calendar.ui.components.BrutalistCard
import com.moc.calendar.ui.components.DoubleLineSectionDivider
import com.moc.calendar.ui.theme.LocalMocColors
import com.moc.calendar.ui.theme.LocalMocLanguage
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

@Composable
fun DateToolsScreen(
    reduceMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = LocalMocColors.current
    val lang = LocalMocLanguage.current
    val today = LocalDate.now()

    // Tool 1: Solar <-> Lunar converter
    var convYear by remember { mutableStateOf(today.year.toString()) }
    var convMonth by remember { mutableStateOf(today.monthValue.toString()) }
    var convDay by remember { mutableStateOf(today.dayOfMonth.toString()) }
    var fromLunar by remember { mutableStateOf(false) }
    var leapInput by remember { mutableStateOf(false) }

    // Tool 2: Date Diff & Add/Subtract
    var baseDateStr by remember { mutableStateOf(today.toString()) }
    var targetDateStr by remember { mutableStateOf(today.plusDays(100).toString()) }
    var offsetDaysStr by remember { mutableStateOf("100") }

    // Tool 3: Birthdate analyzer
    var birthDateStr by remember { mutableStateOf("1995-05-15") }

    // Tool 4: Time Zone converter
    var srcCountryCode by remember { mutableStateOf("VN") }
    var dstCountryCode by remember { mutableStateOf("FR") }
    var srcHourStr by remember { mutableStateOf("14") }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(stringResource(R.string.mod_tools), style = MaterialTheme.typography.headlineMedium, color = colors.ink)
            Text(stringResource(R.string.mod_tools_desc), style = MaterialTheme.typography.bodyMedium, color = colors.inkMuted)
        }

        // 1. Solar <-> Lunar Converter
        item {
            DoubleLineSectionDivider(stringResource(R.string.tools_converter_title))
            Spacer(Modifier.height(6.dp))
            BrutalistCard(containerColor = colors.sheetPaper, shadowColor = colors.ink) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (fromLunar) stringResource(R.string.tools_lunar_to_solar) else stringResource(R.string.tools_solar_to_lunar),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.ink
                        )
                        Switch(checked = fromLunar, onCheckedChange = { fromLunar = it })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(value = convDay, onValueChange = { convDay = it.filter(Char::isDigit).take(2) }, label = { Text(stringResource(R.string.event_day_label)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                        OutlinedTextField(value = convMonth, onValueChange = { convMonth = it.filter(Char::isDigit).take(2) }, label = { Text(stringResource(R.string.event_month_label)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                        OutlinedTextField(value = convYear, onValueChange = { convYear = it.filter(Char::isDigit).take(4) }, label = { Text(stringResource(R.string.event_year_label)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1.3f))
                    }
                    if (fromLunar) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(stringResource(R.string.tools_leap_month), style = MaterialTheme.typography.bodyMedium, color = colors.ink)
                            Switch(checked = leapInput, onCheckedChange = { leapInput = it })
                        }
                    }

                    val invalidDateStr = stringResource(R.string.tools_invalid_date)
                    val d = convDay.toIntOrNull()?.coerceIn(1, 31) ?: 1
                    val m = convMonth.toIntOrNull()?.coerceIn(1, 12) ?: 1
                    val y = convYear.toIntOrNull()?.coerceIn(1900, 2100) ?: today.year
                    val resultText = remember(d, m, y, fromLunar, leapInput, lang, invalidDateStr) {
                        if (!fromLunar) {
                            runCatching {
                                val sol = LocalDate.of(y, m, d)
                                val lun = VietnameseLunarCalendar.solarToLunar(sol)
                                val term = VietnameseLunarCalendar.getSolarTerm(sol)
                                "${LunarLocalization.lunarFullAnnouncement(lun, lang)} · ${LunarLocalization.solarTermName(term, lang)}\n" +
                                    "Hijri: ${SecondaryCalendars.formatHijri(sol)} | Hebrew: ${SecondaryCalendars.formatHebrew(sol)}"
                            }.getOrElse { invalidDateStr }
                        } else {
                            val sol = VietnameseLunarCalendar.lunarToSolar(d, m, y, leapInput)
                            if (sol != null) {
                                val dow = sol.dayOfWeek.getDisplayName(java.time.format.TextStyle.SHORT, lang.toLocale())
                                "${LunarLocalization.formatDateByLanguage(sol, lang)} ($dow)"
                            } else {
                                invalidDateStr
                            }
                        }
                    }
                    Text(
                        text = resultText,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.redOrangeInk
                    )
                }
            }
        }

        // 2. Date Diff & Add/Subtract Days
        item {
            DoubleLineSectionDivider(stringResource(R.string.tools_math_title))
            Spacer(Modifier.height(6.dp))
            BrutalistCard(containerColor = colors.mustard, shadowColor = colors.brickRed) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = baseDateStr, onValueChange = { baseDateStr = it }, label = { Text(stringResource(R.string.tools_date_a)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = targetDateStr, onValueChange = { targetDateStr = it }, label = { Text(stringResource(R.string.tools_date_b)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    val diffDays = remember(baseDateStr, targetDateStr) {
                        runCatching {
                            val a = LocalDate.parse(baseDateStr.trim())
                            val b = LocalDate.parse(targetDateStr.trim())
                            ChronoUnit.DAYS.between(a, b)
                        }.getOrNull()
                    }
                    val diffRes = if (diffDays != null) {
                        stringResource(R.string.tools_diff_value, diffDays, diffDays / 7, diffDays % 7)
                    } else {
                        "YYYY-MM-DD"
                    }
                    Text("${stringResource(R.string.tools_diff_result)}: $diffRes", style = MaterialTheme.typography.titleMedium, color = colors.ink)

                    OutlinedTextField(value = offsetDaysStr, onValueChange = { offsetDaysStr = it }, label = { Text(stringResource(R.string.tools_offset_days)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                    val addRes = remember(baseDateStr, offsetDaysStr, lang) {
                        runCatching {
                            val a = LocalDate.parse(baseDateStr.trim())
                            val n = offsetDaysStr.trim().toLong()
                            val res = a.plusDays(n)
                            LunarLocalization.formatDateByLanguage(res, lang)
                        }.getOrDefault("--")
                    }
                    Text("${stringResource(R.string.tools_add_result)}: $addRes", style = MaterialTheme.typography.titleMedium, color = colors.redOrangeInk)
                }
            }
        }

        // 3. Birthdate Profile Analyzer (Age, Zodiac, Animal, Element Mệnh)
        item {
            DoubleLineSectionDivider(stringResource(R.string.tools_birth_title))
            Spacer(Modifier.height(6.dp))
            BrutalistCard(containerColor = colors.blushPink, shadowColor = colors.ink) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = birthDateStr, onValueChange = { birthDateStr = it }, label = { Text("YYYY-MM-DD") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    val birthProfile = remember(birthDateStr, today) {
                        runCatching {
                            val bd = LocalDate.parse(birthDateStr.trim())
                            bd to EventTemplateCalculators.calculateBirthProfile(bd, today)
                        }.getOrNull()
                    }
                    val profileText = if (birthProfile != null) {
                        val (bd, prof) = birthProfile
                        val west = EventTemplateCalculators.westernZodiacName(prof.westernZodiacIndex, lang)
                        val lunar = VietnameseLunarCalendar.solarToLunar(bd)
                        val animal = LunarLocalization.zodiacAnimal(lunar.year, lang)
                        val elem = EventTemplateCalculators.elementName(prof.elementIndex, lang)
                        stringResource(R.string.tools_birth_summary, prof.ageYears, west, animal, elem)
                    } else {
                        "YYYY-MM-DD"
                    }
                    Text(profileText, style = MaterialTheme.typography.titleMedium, color = colors.ink)
                }
            }
        }

        // 4. Time Zone Converter
        item {
            DoubleLineSectionDivider(stringResource(R.string.tools_tz_title))
            Spacer(Modifier.height(6.dp))
            BrutalistCard(containerColor = colors.dustBlue, shadowColor = colors.indigo) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("VN", "US", "GB", "FR", "JP", "DE").forEach { code ->
                            BrutalistButton(
                                text = code,
                                onClick = { srcCountryCode = code },
                                containerColor = if (srcCountryCode == code) colors.mustard else colors.cardPaper,
                                reduceMotion = reduceMotion,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("FR", "US", "GB", "JP", "AU", "VN").forEach { code ->
                            BrutalistButton(
                                text = code,
                                onClick = { dstCountryCode = code },
                                containerColor = if (dstCountryCode == code) colors.mossTeal else colors.cardPaper,
                                reduceMotion = reduceMotion,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    OutlinedTextField(value = srcHourStr, onValueChange = { srcHourStr = it.filter(Char::isDigit).take(2) }, label = { Text(stringResource(R.string.tools_hour_hint)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())

                    val srcC = CountryCatalog.findByCode(srcCountryCode)
                    val dstC = CountryCatalog.findByCode(dstCountryCode)
                    val hr = (srcHourStr.toIntOrNull() ?: 12).coerceIn(0, 23)
                    val srcZdt = ZonedDateTime.of(today, LocalTime.of(hr, 0), srcC.zoneId)
                    val dstZdt = srcZdt.withZoneSameInstant(dstC.zoneId)
                    val fmt = DateTimeFormatter.ofPattern("HH:mm (EEE d/MM)", lang.toLocale())
                    Text(
                        text = "${srcC.code} ${srcZdt.format(fmt)}  →  ${dstC.code} ${dstZdt.format(fmt)}",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.ink
                    )
                }
            }
        }
    }
}
