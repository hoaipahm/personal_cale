package com.moc.calendar.ui.screens

import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.moc.calendar.R
import com.moc.calendar.notifications.BatteryOptimizationHelper
import com.moc.calendar.notifications.NotificationHelper
import com.moc.calendar.ui.MocUiState
import com.moc.calendar.ui.components.BrutalistButton
import com.moc.calendar.ui.components.BrutalistCard
import com.moc.calendar.ui.components.DoubleLineSectionDivider
import com.moc.calendar.ui.components.RubberStampBadge
import com.moc.calendar.ui.theme.LocalMocColors

@Composable
fun HealthCheckScreen(
    state: MocUiState,
    reduceMotion: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onUpdateFallbackHours: (Int) -> Unit,
    onSendTestEmail: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalMocColors.current
    val context = LocalContext.current
    var report by remember { mutableStateOf(BatteryOptimizationHelper.inspectHealth(context)) }
    val testNotifTitle = stringResource(R.string.health_test_notif_title)
    val testNotifBody = stringResource(R.string.health_test_notif_body)
    val testBadge = stringResource(R.string.sheet_stamp_today)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = stringResource(R.string.health_title),
                style = MaterialTheme.typography.headlineMedium,
                color = colors.ink
            )
            Text(
                text = stringResource(R.string.health_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.inkMuted
            )
        }

        item {
            BrutalistCard(containerColor = colors.cardPaper, shadowColor = colors.ink) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    HealthStatusRow(
                        label = stringResource(R.string.settings_btn_notif_perm),
                        ok = report.notificationsEnabled
                    )
                    HealthStatusRow(
                        label = stringResource(R.string.settings_exact_alarm_status),
                        ok = report.exactAlarmsAllowed
                    )
                    HealthStatusRow(
                        label = stringResource(R.string.health_battery_unrestricted),
                        ok = report.ignoringBatteryOptimizations
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BrutalistButton(
                            text = stringResource(R.string.health_recheck),
                            onClick = { report = BatteryOptimizationHelper.inspectHealth(context) },
                            containerColor = colors.dustBlue,
                            reduceMotion = reduceMotion,
                            modifier = Modifier.weight(1f)
                        )
                        if (!report.notificationsEnabled) {
                            BrutalistButton(
                                text = stringResource(R.string.settings_btn_notif_perm),
                                onClick = onRequestNotificationPermission,
                                containerColor = colors.mustard,
                                reduceMotion = reduceMotion,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // OEM Battery Optimization Guide
        item {
            DoubleLineSectionDivider(stringResource(R.string.health_oem_guide_title, report.oemManufacturer))
            Spacer(Modifier.height(6.dp))
            BrutalistCard(
                containerColor = if (report.oemHasAggressiveKill) colors.blushPink else colors.mossTeal,
                shadowColor = colors.brickRed
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.health_oem_guide_body, report.oemManufacturer),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.ink
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BrutalistButton(
                            text = stringResource(R.string.health_btn_whitelist_battery),
                            onClick = {
                                val primary = BatteryOptimizationHelper.requestIgnoreBatteryOptimizationIntent(context)
                                val fallback = BatteryOptimizationHelper.openBatterySettingsFallbackIntent()
                                runCatching { context.startActivity(primary) }
                                    .onFailure { runCatching { context.startActivity(fallback) } }
                            },
                            containerColor = colors.mustard,
                            reduceMotion = reduceMotion,
                            modifier = Modifier.weight(1f)
                        )
                        val autoStart = BatteryOptimizationHelper.oemAutoStartIntentOrNull(report.oemManufacturer)
                        if (autoStart != null) {
                            BrutalistButton(
                                text = stringResource(R.string.health_btn_oem_autostart),
                                onClick = {
                                    runCatching { context.startActivity(autoStart) }.onFailure {
                                        runCatching { context.startActivity(Intent(Settings.ACTION_SETTINGS)) }
                                    }
                                },
                                containerColor = colors.sheetPaper,
                                reduceMotion = reduceMotion,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // Fallback Email Delay + Live Tests
        item {
            DoubleLineSectionDivider(stringResource(R.string.health_fallback_title))
            Spacer(Modifier.height(6.dp))
            BrutalistCard(containerColor = colors.mustard, shadowColor = colors.ink) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.health_fallback_hours, state.settings.fallbackEmailDelayHours),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.ink,
                            modifier = Modifier.weight(1f)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            BrutalistButton(
                                text = "-1h",
                                onClick = { onUpdateFallbackHours(state.settings.fallbackEmailDelayHours - 1) },
                                containerColor = colors.cardPaper,
                                reduceMotion = reduceMotion
                            )
                            BrutalistButton(
                                text = "+1h",
                                onClick = { onUpdateFallbackHours(state.settings.fallbackEmailDelayHours + 1) },
                                containerColor = colors.cardPaper,
                                reduceMotion = reduceMotion
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BrutalistButton(
                            text = stringResource(R.string.health_btn_test_push),
                            onClick = {
                                NotificationHelper.showReminderNotification(
                                    context = context,
                                    notificationId = 8801,
                                    eventId = -1L,
                                    title = testNotifTitle,
                                    body = testNotifBody,
                                    badgeLabel = testBadge
                                )
                            },
                            containerColor = colors.mossTeal,
                            reduceMotion = reduceMotion,
                            modifier = Modifier.weight(1f)
                        )
                        BrutalistButton(
                            text = stringResource(R.string.health_btn_test_email),
                            onClick = onSendTestEmail,
                            containerColor = colors.redOrangeInk,
                            contentColor = Color(0xFFF7EEDA),
                            reduceMotion = reduceMotion,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HealthStatusRow(label: String, ok: Boolean) {
    val colors = LocalMocColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            color = colors.ink,
            modifier = Modifier.weight(1f)
        )
        RubberStampBadge(
            text = if (ok) stringResource(R.string.settings_status_ready) else stringResource(R.string.settings_status_needs_perm),
            stampColor = if (ok) colors.tealHangingBar else colors.redOrangeInk
        )
    }
}
