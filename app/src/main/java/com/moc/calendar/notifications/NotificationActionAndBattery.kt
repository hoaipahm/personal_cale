package com.moc.calendar.notifications

import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.moc.calendar.MocApplication
import com.moc.calendar.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.ZonedDateTime
import java.util.Locale

class NotificationActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val eventId = intent.getLongExtra(ReminderScheduler.EXTRA_EVENT_ID, -1L)
        val notifId = intent.getIntExtra(ReminderScheduler.EXTRA_NOTIF_ID, -1)
        val title = intent.getStringExtra(ReminderScheduler.EXTRA_TITLE).orEmpty()
        val body = intent.getStringExtra(ReminderScheduler.EXTRA_BODY).orEmpty()
        val badge = intent.getStringExtra(ReminderScheduler.EXTRA_BADGE) ?: "MỐC"

        if (notifId > 0) {
            NotificationManagerCompat.from(context).cancel(notifId)
        }

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as? MocApplication
                when (action) {
                    ACTION_DONE -> {
                        if (app != null && eventId > 0) {
                            app.container.eventRepository.markAcknowledged(eventId)
                        }
                    }
                    ACTION_SNOOZE_1H, ACTION_SNOOZE_EVENING, ACTION_SNOOZE_MORNING -> {
                        val triggerMillis = when (action) {
                            ACTION_SNOOZE_1H -> System.currentTimeMillis() + 3_600_000L
                            ACTION_SNOOZE_EVENING -> {
                                val now = ZonedDateTime.now()
                                val evening = now.withHour(19).withMinute(0).withSecond(0)
                                (if (evening.isAfter(now)) evening else evening.plusDays(1)).toInstant().toEpochMilli()
                            }
                            else -> {
                                ZonedDateTime.now().plusDays(1).withHour(8).withMinute(30).withSecond(0).toInstant().toEpochMilli()
                            }
                        }
                        scheduleSnoozeAlarm(context, eventId, notifId, title, body, badge, triggerMillis)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun scheduleSnoozeAlarm(
        context: Context,
        eventId: Long,
        notifId: Int,
        title: String,
        body: String,
        badge: String,
        triggerMillis: Long
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val i = Intent(context, ReminderAlarmReceiver::class.java).apply {
            putExtra(ReminderScheduler.EXTRA_EVENT_ID, eventId)
            putExtra(ReminderScheduler.EXTRA_TITLE, title)
            putExtra(ReminderScheduler.EXTRA_BODY, body)
            putExtra(ReminderScheduler.EXTRA_BADGE, badge)
            putExtra(ReminderScheduler.EXTRA_NOTIF_ID, notifId)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            notifId + 50_000,
            i,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pi)
        } else {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pi)
        }
    }

    companion object {
        const val ACTION_DONE = "com.moc.calendar.ACTION_REMINDER_DONE"
        const val ACTION_SNOOZE_1H = "com.moc.calendar.ACTION_REMINDER_SNOOZE_1H"
        const val ACTION_SNOOZE_EVENING = "com.moc.calendar.ACTION_REMINDER_SNOOZE_EVENING"
        const val ACTION_SNOOZE_MORNING = "com.moc.calendar.ACTION_REMINDER_SNOOZE_MORNING"
    }
}

class FallbackEmailCheckWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val app = applicationContext as? MocApplication ?: return@withContext Result.success()
        val eventId = inputData.getLong(ReminderScheduler.EXTRA_EVENT_ID, -1L)
        val triggeredAtMillis = inputData.getLong("triggered_at_millis", 0L)
        if (eventId <= 0L) return@withContext Result.success()

        val event = app.container.eventRepository.getById(eventId) ?: return@withContext Result.success()
        if (event.isCanceled || event.isDeleted) return@withContext Result.success()

        // If user tapped "Done" after the push notification fired, skip fallback email
        if (event.acknowledgedAtMillis != null && event.acknowledgedAtMillis >= triggeredAtMillis) {
            return@withContext Result.success()
        }

        val settings = app.container.settingsRepository.getSettingsOnce()
        if (settings.emailSyncEnabled && settings.backendBaseUrl.isNotBlank()) {
            val uid = app.container.settingsRepository.ensureAnonymousUserId()
            app.container.syncClient.triggerFallbackEmail(
                baseUrl = settings.backendBaseUrl,
                userId = uid,
                defaultEmail = settings.gmailAddress,
                languageCode = settings.language.code,
                event = event
            )
        }
        Result.success()
    }
}

data class HealthCheckReport(
    val notificationsEnabled: Boolean,
    val exactAlarmsAllowed: Boolean,
    val ignoringBatteryOptimizations: Boolean,
    val oemManufacturer: String,
    val oemHasAggressiveKill: Boolean
)

object BatteryOptimizationHelper {

    private val AGGRESSIVE_OEMS = setOf("xiaomi", "redmi", "poco", "oppo", "realme", "vivo", "oneplus", "huawei", "honor", "samsung")

    fun inspectHealth(context: Context): HealthCheckReport {
        val notifOk = NotificationManagerCompat.from(context).areNotificationsEnabled()
        val alarmMgr = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val exactOk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) alarmMgr.canScheduleExactAlarms() else true
        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val batteryOk = pm.isIgnoringBatteryOptimizations(context.packageName)
        val maker = Build.MANUFACTURER.orEmpty().trim()
        val aggressive = maker.lowercase(Locale.ROOT) in AGGRESSIVE_OEMS
        return HealthCheckReport(
            notificationsEnabled = notifOk,
            exactAlarmsAllowed = exactOk,
            ignoringBatteryOptimizations = batteryOk,
            oemManufacturer = maker.ifBlank { "Android" },
            oemHasAggressiveKill = aggressive
        )
    }

    fun requestIgnoreBatteryOptimizationIntent(context: Context): Intent {
        return Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
            data = Uri.parse("package:${context.packageName}")
        }
    }

    fun openBatterySettingsFallbackIntent(): Intent =
        Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)

    fun oemAutoStartIntentOrNull(manufacturer: String): Intent? {
        val m = manufacturer.lowercase(Locale.ROOT)
        val candidates = when {
            m in setOf("xiaomi", "redmi", "poco") -> listOf(
                ComponentName("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity")
            )
            m in setOf("oppo", "realme") -> listOf(
                ComponentName("com.coloros.safecenter", "com.coloros.safecenter.permission.startup.StartupAppListActivity"),
                ComponentName("com.oppo.safe", "com.oppo.safe.permission.startup.StartupAppListActivity")
            )
            m == "vivo" -> listOf(
                ComponentName("com.vivo.permissionmanager", "com.vivo.permissionmanager.activity.BgStartUpManagerActivity")
            )
            m in setOf("huawei", "honor") -> listOf(
                ComponentName("com.huawei.systemmanager", "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity")
            )
            else -> emptyList()
        }
        return candidates.firstOrNull()?.let { Intent().setComponent(it) }
    }
}
