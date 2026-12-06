package com.moc.calendar.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import com.moc.calendar.R
import com.moc.calendar.data.settings.AppLanguage
import com.moc.calendar.data.settings.DarkModePreference
import com.moc.calendar.data.settings.WeekStartPreference
import com.moc.calendar.domain.calendar.SecondaryCalendarSystem
import com.moc.calendar.domain.world.CountryCatalog
import com.moc.calendar.ui.MocUiState
import com.moc.calendar.ui.SyncFeedback
import com.moc.calendar.ui.components.BrutalistButton
import com.moc.calendar.ui.components.BrutalistCard
import com.moc.calendar.ui.components.DoubleLineSectionDivider
import com.moc.calendar.ui.components.RubberStampBadge
import com.moc.calendar.ui.theme.LocalMocColors
import com.moc.calendar.ui.theme.LocalMocLanguage
import com.moc.calendar.ui.theme.MocTypography

@Composable
fun SettingsScreen(
    state: MocUiState,
    reduceMotion: Boolean,
    canScheduleExactAlarms: Boolean,
    onUpdateGmail: (String) -> Unit,
    onUpdateNotifyTime: (Int, Int) -> Unit,
    onUpdateDefaultCountry: (String) -> Unit,
    onUpdateLanguage: (AppLanguage) -> Unit,
    onUpdateWeekStart: (WeekStartPreference) -> Unit,
    onUpdateSoundEnabled: (Boolean) -> Unit,
    onTestTearSound: () -> Unit,
    onUpdateDarkMode: (DarkModePreference) -> Unit,
    onUpdateReduceMotion: (Boolean) -> Unit,
    onUpdateUseCjkNumerals: (Boolean) -> Unit,
    onUpdateShowDailyContent: (Boolean) -> Unit,
    onUpdateShowLunarTooltip: (Boolean) -> Unit,
    onUpdateAuspiciousHours: (Boolean) -> Unit,
    onUpdateSecondaryCalendar: (SecondaryCalendarSystem) -> Unit,
    onOpenHealthCheck: () -> Unit,
    onUpdateEmailSync: (Boolean, String) -> Unit,
    onSyncNowAndTestEmail: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalMocColors.current
    val context = LocalContext.current
    val lang = LocalMocLanguage.current
    val settings = state.settings

    var gmailDraft by remember(settings.gmailAddress) { mutableStateOf(settings.gmailAddress) }
    var backendUrlDraft by remember(settings.backendBaseUrl) { mutableStateOf(settings.backendBaseUrl) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = colors.sheetPaper,
        unfocusedContainerColor = colors.sheetPaper,
        focusedBorderColor = colors.ink,
        unfocusedBorderColor = colors.ink,
        focusedTextColor = colors.ink,
        unfocusedTextColor = colors.ink
    )

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineMedium,
                color = colors.ink
            )
        }

        // 1. Language (native scripts, NO flags, rubber-stamp active marker) & Theme
        item {
            DoubleLineSectionDivider(stringResource(R.string.settings_sec_lang_theme))
            Spacer(Modifier.height(6.dp))
            BrutalistCard(containerColor = colors.cardPaper, shadowColor = colors.ink) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(R.string.settings_language_label),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.ink
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        AppLanguage.entries.forEach { lang ->
                            val isActive = settings.language == lang
                            val rowBg = if (isActive) colors.mustard else colors.sheetPaper
                            val rowFg = colors.inkForContainer(rowBg)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(rowBg)
                                    .border(2.dp, colors.ink, RoundedCornerShape(4.dp))
                                    .clickable { onUpdateLanguage(lang) }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = lang.nativeName,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = if (isActive) FontWeight.Black else FontWeight.SemiBold
                                    ),
                                    color = rowFg
                                )
                                if (isActive) {
                                    RubberStampBadge(
                                        text = stringResource(R.string.settings_language_active),
                                        stampColor = if (colors.isDark) colors.inkOnAccent else colors.redOrangeInk,
                                        rotationDegrees = -3f
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = stringResource(R.string.settings_theme_label),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.ink
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        DarkModePreference.entries.forEach { mode ->
                            val label = when (mode) {
                                DarkModePreference.SYSTEM -> stringResource(R.string.settings_theme_system)
                                DarkModePreference.LIGHT -> stringResource(R.string.settings_theme_light)
                                DarkModePreference.DARK -> stringResource(R.string.settings_theme_dark)
                            }
                            BrutalistButton(
                                text = label,
                                onClick = { onUpdateDarkMode(mode) },
                                containerColor = if (settings.darkMode == mode) colors.mossTeal else colors.sheetPaper,
                                reduceMotion = reduceMotion,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // 2. Sound, Typography & Motion
        item {
            DoubleLineSectionDivider(stringResource(R.string.settings_sec_sound_motion))
            Spacer(Modifier.height(6.dp))
            BrutalistCard(containerColor = colors.blushPink, shadowColor = colors.brickRed) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SettingsSwitchRow(
                        title = stringResource(R.string.settings_sound_title),
                        desc = stringResource(R.string.settings_sound_desc),
                        checked = settings.soundEnabled,
                        onCheckedChange = onUpdateSoundEnabled
                    )
                    BrutalistButton(
                        text = stringResource(R.string.settings_sound_preview),
                        onClick = onTestTearSound,
                        containerColor = colors.sheetPaper,
                        reduceMotion = reduceMotion,
                        modifier = Modifier.fillMaxWidth()
                    )
                    SettingsSwitchRow(
                        title = stringResource(R.string.settings_reduce_motion_title),
                        desc = stringResource(R.string.settings_reduce_motion_desc),
                        checked = settings.reduceMotionOverride,
                        onCheckedChange = onUpdateReduceMotion
                    )
                    SettingsSwitchRow(
                        title = stringResource(R.string.settings_cjk_numerals_title),
                        desc = stringResource(R.string.settings_cjk_numerals_desc),
                        checked = settings.useCjkNumerals,
                        onCheckedChange = onUpdateUseCjkNumerals
                    )
                    SettingsSwitchRow(
                        title = stringResource(R.string.settings_daily_content_title),
                        desc = stringResource(R.string.settings_daily_content_desc),
                        checked = settings.showDailyContent,
                        onCheckedChange = onUpdateShowDailyContent
                    )
                    SettingsSwitchRow(
                        title = stringResource(R.string.settings_lunar_tooltip_title),
                        desc = stringResource(R.string.settings_lunar_tooltip_desc),
                        checked = settings.showLunarTraditionTooltip,
                        onCheckedChange = onUpdateShowLunarTooltip
                    )
                    SettingsSwitchRow(
                        title = stringResource(R.string.settings_auspicious_title),
                        desc = stringResource(R.string.settings_auspicious_desc),
                        checked = settings.auspiciousHoursEnabled,
                        onCheckedChange = onUpdateAuspiciousHours
                    )
                }
            }
        }

        // 3. Notifications & Exact Alarms
        item {
            DoubleLineSectionDivider(stringResource(R.string.settings_sec_notifications))
            Spacer(Modifier.height(6.dp))
            BrutalistCard(containerColor = colors.dustBlue, shadowColor = colors.indigo) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.settings_notif_time),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.ink
                        )
                        Text(
                            text = "%02d:%02d".format(settings.notificationHour, settings.notificationMinute),
                            style = MaterialTheme.typography.headlineMedium.copy(fontFamily = MocTypography.MonoLatinFont),
                            color = colors.ink
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BrutalistButton(
                            text = stringResource(R.string.settings_hour_minus),
                            onClick = { onUpdateNotifyTime((settings.notificationHour - 1).mod(24), settings.notificationMinute) },
                            containerColor = colors.cardPaper,
                            reduceMotion = reduceMotion,
                            modifier = Modifier.weight(1f)
                        )
                        BrutalistButton(
                            text = stringResource(R.string.settings_hour_plus),
                            onClick = { onUpdateNotifyTime((settings.notificationHour + 1).mod(24), settings.notificationMinute) },
                            containerColor = colors.cardPaper,
                            reduceMotion = reduceMotion,
                            modifier = Modifier.weight(1f)
                        )
                        BrutalistButton(
                            text = stringResource(R.string.settings_min_plus),
                            onClick = { onUpdateNotifyTime(settings.notificationHour, (settings.notificationMinute + 15).mod(60)) },
                            containerColor = colors.cardPaper,
                            reduceMotion = reduceMotion,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.settings_exact_alarm_status),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.ink
                        )
                        RubberStampBadge(
                            text = if (canScheduleExactAlarms) stringResource(R.string.settings_status_ready) else stringResource(R.string.settings_status_needs_perm),
                            stampColor = if (canScheduleExactAlarms) colors.tealHangingBar else colors.redOrangeInk
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BrutalistButton(
                            text = stringResource(R.string.settings_btn_notif_perm),
                            onClick = onRequestNotificationPermission,
                            containerColor = colors.mustard,
                            reduceMotion = reduceMotion,
                            modifier = Modifier.weight(1f)
                        )
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !canScheduleExactAlarms) {
                            BrutalistButton(
                                text = stringResource(R.string.settings_btn_exact_alarm),
                                onClick = {
                                    val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                        data = Uri.parse("package:${context.packageName}")
                                    }
                                    runCatching { context.startActivity(intent) }
                                },
                                containerColor = colors.redOrangeInk,
                                contentColor = Color(0xFFF7EEDA),
                                reduceMotion = reduceMotion,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    BrutalistButton(
                        text = stringResource(R.string.health_title),
                        onClick = onOpenHealthCheck,
                        containerColor = colors.sheetPaper,
                        reduceMotion = reduceMotion,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // 4. Gmail Backend Email Reminders
        item {
            DoubleLineSectionDivider(stringResource(R.string.settings_sec_email))
            Spacer(Modifier.height(6.dp))
            BrutalistCard(containerColor = colors.mustard, shadowColor = colors.brickRed) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.settings_email_sync_enable),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.ink,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = settings.emailSyncEnabled,
                            onCheckedChange = { enabled -> onUpdateEmailSync(enabled, backendUrlDraft) },
                            colors = SwitchDefaults.colors(checkedThumbColor = colors.ink, checkedTrackColor = colors.mossTeal)
                        )
                    }
                    OutlinedTextField(
                        value = gmailDraft,
                        onValueChange = {
                            gmailDraft = it
                            onUpdateGmail(it)
                        },
                        label = { Text(stringResource(R.string.settings_email_label)) },
                        placeholder = { Text("name@gmail.com") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = backendUrlDraft,
                        onValueChange = {
                            backendUrlDraft = it
                            onUpdateEmailSync(settings.emailSyncEnabled, it)
                        },
                        label = { Text(stringResource(R.string.settings_backend_url_label)) },
                        placeholder = { Text("https://REGION-PROJECT.cloudfunctions.net") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    BrutalistButton(
                        text = stringResource(R.string.settings_btn_sync_test),
                        onClick = onSyncNowAndTestEmail,
                        containerColor = colors.redOrangeInk,
                        contentColor = Color(0xFFF7EEDA),
                        reduceMotion = reduceMotion,
                        modifier = Modifier.fillMaxWidth()
                    )
                    when (val fb = state.syncFeedback) {
                        SyncFeedback.MissingConfig -> {
                            Text(
                                text = stringResource(R.string.settings_sync_missing),
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.ink
                            )
                        }
                        is SyncFeedback.Result -> {
                            val status = if (fb.testSent) stringResource(R.string.settings_sync_sent) else stringResource(R.string.settings_sync_check_url)
                            Text(
                                text = stringResource(R.string.settings_sync_result, fb.syncedCount, status),
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.ink
                            )
                        }
                        null -> Unit
                    }
                }
            }
        }

        // 5. Default Country & Week Start
        item {
            DoubleLineSectionDivider(stringResource(R.string.settings_sec_country_week))
            Spacer(Modifier.height(6.dp))
            BrutalistCard(containerColor = colors.mossTeal, shadowColor = colors.ink) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val homeName = CountryCatalog.findByCode(settings.defaultCountryCode).displayName(lang)
                    Text(
                        text = stringResource(R.string.settings_home_country, homeName),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.ink
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("VN", "US", "GB", "FR", "JP").forEach { code ->
                            BrutalistButton(
                                text = code,
                                onClick = { onUpdateDefaultCountry(code) },
                                containerColor = if (settings.defaultCountryCode == code) colors.mustard else colors.sheetPaper,
                                reduceMotion = reduceMotion,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Text(
                        text = stringResource(R.string.settings_week_start),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.ink
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        WeekStartPreference.entries.forEach { pref ->
                            val label = when (pref) {
                                WeekStartPreference.AUTO -> stringResource(R.string.settings_week_auto)
                                WeekStartPreference.MONDAY -> stringResource(R.string.settings_week_mon)
                                WeekStartPreference.SUNDAY -> stringResource(R.string.settings_week_sun)
                                WeekStartPreference.SATURDAY -> stringResource(R.string.settings_week_sat)
                            }
                            BrutalistButton(
                                text = label,
                                onClick = { onUpdateWeekStart(pref) },
                                containerColor = if (settings.weekStartPreference == pref) colors.mustard else colors.sheetPaper,
                                reduceMotion = reduceMotion,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Text(
                        text = stringResource(R.string.settings_secondary_cal_label),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.ink
                    )
                    SecondaryCalendarSystem.entries.chunked(3).forEach { rowSystems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            rowSystems.forEach { sys ->
                                val label = when (sys) {
                                    SecondaryCalendarSystem.NONE -> stringResource(R.string.sec_cal_none)
                                    SecondaryCalendarSystem.HIJRI -> stringResource(R.string.sec_cal_hijri)
                                    SecondaryCalendarSystem.HEBREW -> stringResource(R.string.sec_cal_hebrew)
                                    SecondaryCalendarSystem.CHINESE_UTC8 -> stringResource(R.string.sec_cal_chinese)
                                    SecondaryCalendarSystem.JAPANESE_ERA -> stringResource(R.string.sec_cal_japanese)
                                    SecondaryCalendarSystem.THAI_BUDDHIST -> stringResource(R.string.sec_cal_thai)
                                }
                                BrutalistButton(
                                    text = label,
                                    onClick = { onUpdateSecondaryCalendar(sys) },
                                    containerColor = if (settings.secondaryCalendarSystem == sys) colors.mustard else colors.sheetPaper,
                                    reduceMotion = reduceMotion,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(20.dp)) }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    desc: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = LocalMocColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.ink
            )
            Text(
                text = desc,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.ink.copy(alpha = 0.85f)
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = colors.ink, checkedTrackColor = colors.mustard)
        )
    }
}
