package com.moc.calendar.ui.components

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.StrikethroughS
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.moc.calendar.R
import com.moc.calendar.core.i18n.LunarLocalization
import com.moc.calendar.data.settings.AppLanguage
import com.moc.calendar.domain.calendar.SecondaryCalendarSystem
import com.moc.calendar.domain.calendar.SecondaryCalendars
import com.moc.calendar.domain.event.EmailRecipient
import com.moc.calendar.domain.event.EventAttachment
import com.moc.calendar.domain.event.EventCalendarType
import com.moc.calendar.domain.event.EventRepeatRule
import com.moc.calendar.domain.event.EventTag
import com.moc.calendar.domain.event.EventTemplateCalculators
import com.moc.calendar.domain.event.EventType
import com.moc.calendar.domain.event.GiftRecord
import com.moc.calendar.domain.event.MocEvent
import com.moc.calendar.domain.event.labelRes
import com.moc.calendar.domain.holiday.HolidayCategory
import com.moc.calendar.domain.holiday.HolidayItem
import com.moc.calendar.domain.lunar.VietnameseLunarCalendar
import com.moc.calendar.domain.sharing.EventShareCodec
import com.moc.calendar.domain.world.CountryInfo
import com.moc.calendar.ui.theme.LocalMocColors
import com.moc.calendar.ui.theme.LocalMocLanguage
import com.moc.calendar.ui.theme.MocTypography
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun WorldCountryBanner(
    country: CountryInfo,
    isWorldMode: Boolean,
    vi: Boolean,
    reduceMotion: Boolean,
    onExitWorldMode: () -> Unit,
    onSwitchCountryClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalMocColors.current
    if (!isWorldMode) return

    BrutalistCard(
        modifier = modifier.fillMaxWidth(),
        containerColor = colors.dustBlue,
        shadowColor = colors.ink,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onSwitchCountryClick),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CountryFlagStamp(
                    colorsHex = country.primaryColorsHex,
                    countryCode = country.code
                )
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = stringResource(R.string.today_world_mode_badge),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.ink.copy(alpha = 0.8f),
                        maxLines = 1
                    )
                    Text(
                        text = "${country.displayName(vi)} (${country.localName})",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            BrutalistButton(
                text = stringResource(R.string.today_world_exit),
                onClick = onExitWorldMode,
                containerColor = colors.redOrangeInk,
                contentColor = Color(0xFFF7EEDA),
                shadowColor = colors.ink,
                reduceMotion = reduceMotion
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DayDetailBottomSheet(
    date: LocalDate,
    country: CountryInfo,
    holidays: List<HolidayItem>,
    events: List<MocEvent>,
    vi: Boolean,
    reduceMotion: Boolean,
    secondaryCalendarSystem: SecondaryCalendarSystem = SecondaryCalendarSystem.NONE,
    showAuspiciousHours: Boolean = false,
    onDismiss: () -> Unit,
    onAddEventOnDate: (LocalDate) -> Unit,
    onEditEvent: (MocEvent) -> Unit,
    onToggleCanceled: (MocEvent) -> Unit,
    onDeleteEvent: (MocEvent) -> Unit
) {
    val colors = LocalMocColors.current
    val lang = LocalMocLanguage.current
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val lunar = remember(date) { VietnameseLunarCalendar.solarToLunar(date) }
    val solarTerm = remember(date) { VietnameseLunarCalendar.getSolarTerm(date) }
    val weekday = date.dayOfWeek.getDisplayName(TextStyle.FULL, lang.toLocale())
    val effectiveSecondary = if (secondaryCalendarSystem == SecondaryCalendarSystem.NONE) {
        SecondaryCalendarSystem.suggestedForCountry(country.code)
    } else {
        secondaryCalendarSystem
    }
    val secondaryText = remember(date, effectiveSecondary, lang) {
        SecondaryCalendars.formatSecondaryDate(date, effectiveSecondary, lang)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.appBackground,
        contentColor = colors.ink,
        shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "$weekday · ${LunarLocalization.formatDateByLanguage(date, lang)}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.ink
                    )
                    Text(
                        text = "${LunarLocalization.lunarFullAnnouncement(lunar, lang)} · ${LunarLocalization.solarTermName(solarTerm, lang)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.redOrangeInk
                    )
                    if (secondaryText != null) {
                        Text(
                            text = secondaryText,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.tealHangingBar
                        )
                    }
                }
                RubberStampBadge(text = country.code, stampColor = colors.tealHangingBar, rotationDegrees = -4f)
            }

            if (showAuspiciousHours) {
                val chiIdx = (lunar.julianDay + 1).mod(12)
                val isGoodDay = SecondaryCalendars.isHoangDaoDay(lunar.month, chiIdx)
                val hours = SecondaryCalendars.getHoangDaoHours(chiIdx).joinToString(", ")
                BrutalistCard(containerColor = colors.sheetPaper, shadowColor = colors.ink) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = if (isGoodDay) stringResource(R.string.cal_hoang_dao_good) else stringResource(R.string.cal_hoang_dao_normal),
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.redOrangeInk
                        )
                        Text(text = hours, style = MaterialTheme.typography.bodyMedium, color = colors.ink)
                    }
                }
            }

            if (holidays.isNotEmpty()) {
                DoubleLineSectionDivider(country.displayName(vi))
                holidays.forEach { holiday ->
                    val tagText = when (holiday.category) {
                        HolidayCategory.PUBLIC -> stringResource(R.string.world_tag_public)
                        HolidayCategory.BANK -> stringResource(R.string.world_tag_bank)
                        HolidayCategory.LUNAR_TRADITIONAL -> stringResource(R.string.world_tag_lunar)
                        HolidayCategory.OBSERVANCE -> stringResource(R.string.world_tag_observance)
                    }
                    BrutalistCard(containerColor = colors.mustard, shadowColor = colors.brickRed) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(holiday.localName, style = MaterialTheme.typography.titleMedium, color = colors.ink)
                                if (holiday.englishName != holiday.localName) {
                                    Text(holiday.englishName, style = MaterialTheme.typography.bodyMedium, color = colors.ink.copy(alpha = 0.85f))
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                            RubberStampBadge(text = tagText, stampColor = colors.redOrangeInk)
                        }
                    }
                }
            }

            DoubleLineSectionDivider(stringResource(R.string.nav_events))
            if (events.isEmpty()) {
                BrutalistCard(containerColor = colors.cardPaper, shadowColor = colors.ink) {
                    Text(stringResource(R.string.today_no_milestone), style = MaterialTheme.typography.bodyMedium, color = colors.inkMuted)
                }
            } else {
                events.forEachIndexed { idx, event ->
                    val cardBg = if (idx % 2 == 0) colors.blushPink else colors.mossTeal
                    BrutalistCard(containerColor = cardBg, shadowColor = colors.ink) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CanceledEventText(
                                    text = event.title,
                                    isCanceled = event.isCanceled,
                                    color = colors.ink,
                                    modifier = Modifier.weight(1f)
                                )
                                RubberStampBadge(
                                    text = stringResource(event.tag.labelRes()),
                                    stampColor = colors.ink,
                                    rotationDegrees = 2f
                                )
                            }
                            if (event.note.isNotBlank()) {
                                Text(event.note, style = MaterialTheme.typography.bodyMedium, color = colors.ink)
                            }
                            if (event.eventType == EventType.WEDDING) {
                                val yrs = event.yearsElapsedAt(date)
                                val milestone = yrs?.let { EventTemplateCalculators.weddingMilestoneName(it, lang) }
                                if (milestone != null) {
                                    Text("$yrs — $milestone", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = colors.redOrangeInk)
                                }
                            }
                            if (event.eventType == EventType.BIRTHDAY) {
                                val prof = EventTemplateCalculators.calculateBirthProfile(event.safeSolarOrigin(), date)
                                Text(
                                    "${prof.ageYears} · ${EventTemplateCalculators.westernZodiacName(prof.westernZodiacIndex, lang)} · ${EventTemplateCalculators.elementName(prof.elementIndex, lang)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.redOrangeInk
                                )
                            }

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                IconButton(onClick = {
                                    val bmp = TearSheetShareRenderer.renderCustomSheetBitmap(
                                        date = date,
                                        customTitle = event.title,
                                        subtitle = event.note.ifBlank { event.formattedOriginalDate(vi) },
                                        language = lang,
                                        stampLabel = event.eventType.name
                                    )
                                    TearSheetShareRenderer.shareBitmapPng(context, bmp, event.title)
                                }) {
                                    Icon(Icons.Filled.Image, contentDescription = "Share PNG", tint = colors.ink)
                                }
                                IconButton(onClick = {
                                    val link = EventShareCodec.encodeDeepLink(event)
                                    val send = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, "${event.title}\n$link")
                                    }
                                    context.startActivity(Intent.createChooser(send, event.title))
                                }) {
                                    Icon(Icons.Filled.Share, contentDescription = "Share Link", tint = colors.ink)
                                }
                                IconButton(onClick = { onToggleCanceled(event) }) {
                                    Icon(Icons.Filled.StrikethroughS, contentDescription = "Cross out", tint = colors.ink)
                                }
                                IconButton(onClick = { onEditEvent(event) }) {
                                    Icon(Icons.Filled.Edit, contentDescription = "Edit", tint = colors.ink)
                                }
                                IconButton(onClick = { onDeleteEvent(event) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = colors.redOrangeInk)
                                }
                            }
                        }
                    }
                }
            }

            BrutalistButton(
                text = stringResource(R.string.today_btn_add),
                onClick = { onAddEventOnDate(date) },
                containerColor = colors.mustard,
                shadowColor = colors.brickRed,
                reduceMotion = reduceMotion,
                modifier = Modifier.fillMaxWidth(),
                leadingIcon = { Icon(Icons.Filled.Add, contentDescription = null, tint = colors.ink) }
            )
            Spacer(Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PrintedPaperEventDialog(
    initialEvent: MocEvent?,
    initialDate: LocalDate,
    vi: Boolean,
    reduceMotion: Boolean,
    onDismiss: () -> Unit,
    onSave: (MocEvent) -> Unit
) {
    val colors = LocalMocColors.current
    val lang = LocalMocLanguage.current
    val context = LocalContext.current
    val initialLunar = remember(initialDate) { VietnameseLunarCalendar.solarToLunar(initialDate) }

    var title by remember(initialEvent) { mutableStateOf(initialEvent?.title ?: "") }
    var note by remember(initialEvent) { mutableStateOf(initialEvent?.note ?: "") }
    var eventType by remember(initialEvent) { mutableStateOf(initialEvent?.eventType ?: EventType.CUSTOM) }
    var calType by remember(initialEvent) { mutableStateOf(initialEvent?.calendarType ?: EventCalendarType.SOLAR) }
    var dayText by remember(initialEvent, initialDate) { mutableStateOf((initialEvent?.day ?: initialDate.dayOfMonth).toString()) }
    var monthText by remember(initialEvent, initialDate) { mutableStateOf((initialEvent?.month ?: initialDate.monthValue).toString()) }
    var yearText by remember(initialEvent, initialDate) { mutableStateOf((initialEvent?.year ?: initialDate.year).toString()) }
    var isLeapMonth by remember(initialEvent) { mutableStateOf(initialEvent?.isLeapMonth ?: false) }
    var repeatRule by remember(initialEvent) { mutableStateOf(initialEvent?.repeatRule ?: EventRepeatRule.YEARLY) }
    var customRepeatDaysText by remember(initialEvent) { mutableStateOf((initialEvent?.customRepeatDays ?: 30).toString()) }
    var tag by remember(initialEvent) { mutableStateOf(initialEvent?.tag ?: EventTag.ANNIVERSARY) }
    var remind1Month by remember(initialEvent) { mutableStateOf(initialEvent?.remind1MonthBefore ?: false) }
    var remind1Week by remember(initialEvent) { mutableStateOf(initialEvent?.remind1WeekBefore ?: false) }
    var remind1Day by remember(initialEvent) { mutableStateOf(initialEvent?.remind1DayBefore ?: true) }
    var remindOnDay by remember(initialEvent) { mutableStateOf(initialEvent?.remindOnDay ?: true) }
    var customHourText by remember(initialEvent) { mutableStateOf(initialEvent?.customTimeMinutes?.div(60)?.toString() ?: "") }
    var customMinText by remember(initialEvent) { mutableStateOf(initialEvent?.customTimeMinutes?.mod(60)?.toString() ?: "") }
    var customMotifName by remember(initialEvent) { mutableStateOf(initialEvent?.customMotifName) }
    var gifts by remember(initialEvent) { mutableStateOf(initialEvent?.giftLog ?: emptyList()) }
    var newGiftYear by remember { mutableStateOf(LocalDate.now().year.toString()) }
    var newGiftText by remember { mutableStateOf("") }
    var newGiftPlace by remember { mutableStateOf("") }
    var recipients by remember(initialEvent) { mutableStateOf(initialEvent?.recipientEmails ?: emptyList()) }
    var newEmailInput by remember { mutableStateOf("") }
    var attachments by remember(initialEvent) { mutableStateOf(initialEvent?.attachments ?: emptyList()) }
    var linkDraft by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            attachments = attachments + EventAttachment(kind = "photo", uriOrUrl = uri.toString(), label = "Photo")
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
            BrutalistCard(
                containerColor = colors.sheetPaper,
                shadowColor = colors.ink,
                shadowOffset = 6.dp,
                contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(stringResource(R.string.event_form_title), style = MaterialTheme.typography.titleLarge, color = colors.ink)
                            Text("FORM NO. MỐC-02", style = MaterialTheme.typography.labelSmall, color = colors.redOrangeInk)
                        }
                        IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, contentDescription = "Close", tint = colors.ink) }
                    }

                    PerforatedTicketDivider(notchBackground = colors.appBackground)

                    val fieldColors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.ink,
                        unfocusedBorderColor = colors.ink,
                        focusedTextColor = colors.ink,
                        unfocusedTextColor = colors.ink
                    )

                    // 9 Event Types Template Picker
                    Text(stringResource(R.string.event_type_label), style = MaterialTheme.typography.labelMedium, color = colors.ink)
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        EventType.entries.forEach { tp ->
                            val selected = eventType == tp
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(if (selected) colors.mustard else colors.cardPaper)
                                    .border(1.5.dp, colors.ink, RoundedCornerShape(4.dp))
                                    .clickable {
                                        eventType = tp
                                        tag = tp.toDefaultTag()
                                        if (tp == EventType.LUNAR_MEMORIAL) calType = EventCalendarType.LUNAR
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(stringResource(tp.labelRes()), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = colors.ink)
                            }
                        }
                    }

                    OutlinedTextField(value = title, onValueChange = { title = it; errorMessage = null }, label = { Text(stringResource(R.string.counters_title_hint)) }, singleLine = true, colors = fieldColors, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text(stringResource(R.string.notes_editor_hint)) }, minLines = 2, maxLines = 4, colors = fieldColors, modifier = Modifier.fillMaxWidth())

                    // Solar vs Lunar
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        EventCalendarType.entries.forEach { type ->
                            val selected = calType == type
                            BrutalistButton(
                                text = if (type == EventCalendarType.SOLAR) stringResource(R.string.event_cal_solar) else stringResource(R.string.event_cal_lunar),
                                onClick = {
                                    calType = type
                                    if (type == EventCalendarType.LUNAR && initialEvent == null) {
                                        dayText = initialLunar.day.toString()
                                        monthText = initialLunar.month.toString()
                                        yearText = initialLunar.year.toString()
                                        isLeapMonth = initialLunar.isLeapMonth
                                    }
                                },
                                containerColor = if (selected) colors.mustard else colors.cardPaper,
                                reduceMotion = reduceMotion,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = dayText, onValueChange = { dayText = it.filter(Char::isDigit).take(2) }, label = { Text(stringResource(R.string.event_day_label)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, colors = fieldColors, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = monthText, onValueChange = { monthText = it.filter(Char::isDigit).take(2) }, label = { Text(stringResource(R.string.event_month_label)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, colors = fieldColors, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = yearText, onValueChange = { yearText = it.filter(Char::isDigit).take(4) }, label = { Text(stringResource(R.string.event_year_label)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, colors = fieldColors, modifier = Modifier.weight(1.3f))
                    }

                    if (calType == EventCalendarType.LUNAR) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(stringResource(R.string.tools_leap_month), style = MaterialTheme.typography.bodyMedium, color = colors.ink)
                            Switch(checked = isLeapMonth, onCheckedChange = { isLeapMonth = it }, colors = SwitchDefaults.colors(checkedThumbColor = colors.ink, checkedTrackColor = colors.mustard))
                        }
                    }

                    // Repeat Rule (Once / Monthly / Yearly / Custom days)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        EventRepeatRule.entries.forEach { rule ->
                            val selected = repeatRule == rule
                            BrutalistButton(
                                text = stringResource(rule.labelRes()),
                                onClick = { repeatRule = rule },
                                containerColor = if (selected) colors.mossTeal else colors.cardPaper,
                                reduceMotion = reduceMotion,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    if (repeatRule == EventRepeatRule.CUSTOM) {
                        OutlinedTextField(value = customRepeatDaysText, onValueChange = { customRepeatDaysText = it.filter(Char::isDigit).take(4) }, label = { Text(stringResource(R.string.event_custom_days_hint)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, colors = fieldColors, modifier = Modifier.fillMaxWidth())
                    }

                    // Multi-offset Reminders + Custom time
                    Text(stringResource(R.string.event_multi_reminders), style = MaterialTheme.typography.labelMedium, color = colors.ink)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ReminderChip(stringResource(R.string.event_rem_1mo), remind1Month) { remind1Month = it }
                        ReminderChip(stringResource(R.string.event_rem_1wk), remind1Week) { remind1Week = it }
                        ReminderChip(stringResource(R.string.event_rem_1d), remind1Day) { remind1Day = it }
                        ReminderChip(stringResource(R.string.today_countdown_today), remindOnDay) { remindOnDay = it }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = customHourText, onValueChange = { customHourText = it.filter(Char::isDigit).take(2) }, label = { Text(stringResource(R.string.event_custom_hh)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, colors = fieldColors, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = customMinText, onValueChange = { customMinText = it.filter(Char::isDigit).take(2) }, label = { Text(stringResource(R.string.event_custom_mm)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, colors = fieldColors, modifier = Modifier.weight(1f))
                    }

                    // Custom Linocut Icon Picker
                    Text(stringResource(R.string.event_custom_motif), style = MaterialTheme.typography.labelMedium, color = colors.ink)
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        LinocutMotif.entries.forEach { motif ->
                            val selected = customMotifName == motif.name
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(if (selected) colors.blushPink else colors.cardPaper)
                                    .border(1.5.dp, colors.ink, RoundedCornerShape(3.dp))
                                    .clickable { customMotifName = if (selected) null else motif.name }
                                    .padding(horizontal = 8.dp, vertical = 5.dp)
                            ) {
                                Text(motif.name.replace("_", " "), style = MaterialTheme.typography.labelSmall, color = colors.ink)
                            }
                        }
                    }

                    // Gift Tracker Section
                    Text(stringResource(R.string.event_gift_tracker), style = MaterialTheme.typography.labelMedium, color = colors.ink)
                    gifts.forEach { g ->
                        Text("• ${g.year}: ${g.gift}${if (g.place.isNotBlank()) " @ ${g.place}" else ""}", style = MaterialTheme.typography.bodyMedium, color = colors.ink)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(value = newGiftYear, onValueChange = { newGiftYear = it.filter(Char::isDigit).take(4) }, label = { Text(stringResource(R.string.event_year_label)) }, colors = fieldColors, modifier = Modifier.weight(0.7f))
                        OutlinedTextField(value = newGiftText, onValueChange = { newGiftText = it }, label = { Text(stringResource(R.string.event_gift_hint)) }, colors = fieldColors, modifier = Modifier.weight(1.3f))
                        OutlinedTextField(value = newGiftPlace, onValueChange = { newGiftPlace = it }, label = { Text(stringResource(R.string.event_place_hint)) }, colors = fieldColors, modifier = Modifier.weight(1f))
                        IconButton(onClick = {
                            if (newGiftText.isNotBlank()) {
                                gifts = gifts + GiftRecord(newGiftYear.toIntOrNull() ?: LocalDate.now().year, newGiftText.trim(), newGiftPlace.trim())
                                newGiftText = ""; newGiftPlace = ""
                            }
                        }) { Icon(Icons.Filled.Add, contentDescription = "Add gift", tint = colors.ink) }
                    }

                    // Multi-Recipient Emails
                    Text(stringResource(R.string.event_recipients_label), style = MaterialTheme.typography.labelMedium, color = colors.ink)
                    recipients.forEach { rec ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("${rec.email} (${rec.languageCode})", style = MaterialTheme.typography.bodyMedium, color = colors.ink)
                            IconButton(onClick = { recipients = recipients - rec }) { Icon(Icons.Filled.Close, contentDescription = "Remove", tint = colors.redOrangeInk) }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(value = newEmailInput, onValueChange = { newEmailInput = it }, label = { Text("recipient@gmail.com") }, colors = fieldColors, modifier = Modifier.weight(1f))
                        BrutalistButton("+", {
                            if (newEmailInput.contains("@")) {
                                recipients = recipients + EmailRecipient(newEmailInput.trim(), lang.code)
                                newEmailInput = ""
                            }
                        }, containerColor = colors.dustBlue, reduceMotion = reduceMotion)
                    }

                    // Photo / Link attachments
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        BrutalistButton(stringResource(R.string.event_attach_photo), { photoPicker.launch(arrayOf("image/*")) }, containerColor = colors.cardPaper, reduceMotion = reduceMotion)
                        OutlinedTextField(value = linkDraft, onValueChange = { linkDraft = it }, label = { Text("https://...") }, colors = fieldColors, modifier = Modifier.weight(1f))
                        BrutalistButton("+", {
                            if (linkDraft.isNotBlank()) {
                                attachments = attachments + EventAttachment("link", linkDraft.trim(), "Link")
                                linkDraft = ""
                            }
                        }, containerColor = colors.cardPaper, reduceMotion = reduceMotion)
                    }
                    if (attachments.isNotEmpty()) {
                        Text(stringResource(R.string.event_attachments_count, attachments.size), style = MaterialTheme.typography.labelSmall, color = colors.tealHangingBar)
                    }

                    if (errorMessage != null) {
                        Text(errorMessage!!, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = colors.redOrangeInk)
                    }

                    PerforatedTicketDivider(notchBackground = colors.appBackground)

                    val errInvalidInput = stringResource(R.string.event_err_invalid_input)
                    val errInvalidGreg = stringResource(R.string.tools_invalid_date)
                    BrutalistButton(
                        text = stringResource(R.string.event_stamp_save),
                        onClick = {
                            val d = dayText.toIntOrNull()
                            val m = monthText.toIntOrNull()
                            val y = yearText.toIntOrNull()
                            val maxD = if (calType == EventCalendarType.LUNAR) 30 else 31
                            if (title.isBlank() || d == null || m == null || y == null || m !in 1..12 || d !in 1..maxD || y !in 1900..2100) {
                                errorMessage = errInvalidInput
                                return@BrutalistButton
                            }
                            if (calType == EventCalendarType.SOLAR && runCatching { LocalDate.of(y, m, d) }.isFailure) {
                                errorMessage = errInvalidGreg
                                return@BrutalistButton
                            }
                            val h = customHourText.toIntOrNull()
                            val min = customMinText.toIntOrNull() ?: 0
                            val customMinutes = if (h != null && h in 0..23) h * 60 + min.coerceIn(0, 59) else null
                            onSave(
                                (initialEvent ?: MocEvent(title = title.trim(), day = d, month = m, year = y)).copy(
                                    title = title.trim(),
                                    note = note.trim(),
                                    calendarType = calType,
                                    day = d,
                                    month = m,
                                    year = y,
                                    isLeapMonth = calType == EventCalendarType.LUNAR && isLeapMonth,
                                    repeatRule = repeatRule,
                                    customRepeatDays = if (repeatRule == EventRepeatRule.CUSTOM) (customRepeatDaysText.toIntOrNull() ?: 30).coerceAtLeast(1) else null,
                                    tag = tag,
                                    eventType = eventType,
                                    remind1MonthBefore = remind1Month,
                                    remind1WeekBefore = remind1Week,
                                    remind1DayBefore = remind1Day,
                                    remindOnDay = remindOnDay,
                                    customTimeMinutes = customMinutes,
                                    giftLog = gifts,
                                    recipientEmails = recipients,
                                    attachments = attachments,
                                    customMotifName = customMotifName
                                )
                            )
                        },
                        containerColor = colors.redOrangeInk,
                        contentColor = Color(0xFFF7EEDA),
                        shadowColor = colors.ink,
                        reduceMotion = reduceMotion,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun ReminderChip(label: String, checked: Boolean, onToggle: (Boolean) -> Unit) {
    val colors = LocalMocColors.current
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(if (checked) colors.mustard else colors.cardPaper)
            .border(1.5.dp, colors.ink, RoundedCornerShape(4.dp))
            .clickable { onToggle(!checked) }
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onToggle,
            colors = CheckboxDefaults.colors(checkedColor = colors.redOrangeInk, checkmarkColor = Color(0xFFF7EEDA)),
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = colors.ink)
    }
}
