package com.moc.calendar.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.CoroutineWorker
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.moc.calendar.MocApplication
import com.moc.calendar.core.i18n.LocaleManagerHelper
import com.moc.calendar.widgets.MocWidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

class ReminderAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val eventId = intent.getLongExtra(ReminderScheduler.EXTRA_EVENT_ID, -1L)
        val title = intent.getStringExtra(ReminderScheduler.EXTRA_TITLE) ?: return
        val body = intent.getStringExtra(ReminderScheduler.EXTRA_BODY) ?: ""
        val badge = intent.getStringExtra(ReminderScheduler.EXTRA_BADGE) ?: "MỐC"
        val notifId = intent.getIntExtra(ReminderScheduler.EXTRA_NOTIF_ID, 1001)

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as? MocApplication
                val settings = app?.container?.settingsRepository?.getSettingsOnce()
                val localizedCtx = if (settings != null) {
                    LocaleManagerHelper.createLocalizedContext(context, settings.language)
                } else {
                    context
                }

                NotificationHelper.showReminderNotification(
                    context = localizedCtx,
                    notificationId = notifId,
                    eventId = eventId,
                    title = title,
                    body = body,
                    badgeLabel = badge
                )

                // Schedule fallback email check if push goes unacknowledged
                if (eventId > 0L && settings != null && settings.emailSyncEnabled) {
                    val delayHours = settings.fallbackEmailDelayHours.toLong().coerceIn(1L, 24L)
                    val fallbackReq = OneTimeWorkRequestBuilder<FallbackEmailCheckWorker>()
                        .setInitialDelay(delayHours, TimeUnit.HOURS)
                        .setInputData(
                            workDataOf(
                                ReminderScheduler.EXTRA_EVENT_ID to eventId,
                                "triggered_at_millis" to System.currentTimeMillis()
                            )
                        )
                        .build()
                    WorkManager.getInstance(context).enqueue(fallbackReq)
                }

                WorkManager.getInstance(context).enqueue(
                    OneTimeWorkRequestBuilder<ReminderRescheduleWorker>().build()
                )
            } finally {
                pendingResult.finish()
            }
        }
    }
}

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED ||
            action == Intent.ACTION_DATE_CHANGED
        ) {
            WorkManager.getInstance(context).enqueue(
                OneTimeWorkRequestBuilder<ReminderRescheduleWorker>().build()
            )
            MocWidgetUpdater.updateAllWidgetsAsync(context)
        }
    }
}

class ReminderRescheduleWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val app = applicationContext as? MocApplication ?: return@withContext Result.success()
        val settings = app.container.settingsRepository.getSettingsOnce()
        val events = app.container.eventRepository.getAllOnce()
        app.container.reminderScheduler.scheduleForAll(events, settings)
        app.container.eventRepository.syncPendingEvents()
        MocWidgetUpdater.updateAllWidgetsSync(applicationContext)
        Result.success()
    }
}
