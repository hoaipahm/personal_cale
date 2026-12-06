package com.moc.calendar.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.moc.calendar.R
import com.moc.calendar.core.i18n.LocaleManagerHelper
import com.moc.calendar.core.i18n.LunarLocalization
import com.moc.calendar.data.settings.UserSettings
import com.moc.calendar.domain.event.MocEvent
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

class ReminderScheduler(private val context: Context) {

    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun canScheduleExactAlarms(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun ensureDailyPeriodicWork() {
        val request = PeriodicWorkRequestBuilder<ReminderRescheduleWorker>(12, TimeUnit.HOURS)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    fun scheduleForAll(events: List<MocEvent>, settings: UserSettings) {
        ensureDailyPeriodicWork()
        events.forEach { scheduleForEvent(it, settings) }
    }

    fun scheduleForEvent(event: MocEvent, settings: UserSettings) {
        if (event.id <= 0L) return
        cancelForEvent(event.id)
        if (event.isCanceled || event.isDeleted) return

        val localizedCtx = LocaleManagerHelper.createLocalizedContext(context, settings.language)
        val today = LocalDate.now()
        val nextOccurrence = event.nextOccurrence(today) ?: return
        val notifyHour = event.customTimeMinutes?.div(60) ?: settings.notificationHour
        val notifyMinute = event.customTimeMinutes?.mod(60) ?: settings.notificationMinute
        val notifyTime = LocalTime.of(notifyHour.coerceIn(0, 23), notifyMinute.coerceIn(0, 59))
        val now = ZonedDateTime.now()
        val zone = ZoneId.systemDefault()

        val offsets = buildList {
            if (event.remindOnDay) {
                add(0L to localizedCtx.getString(R.string.today_countdown_today))
            }
            if (event.remind1DayBefore) {
                add(1L to localizedCtx.resources.getQuantityString(R.plurals.days_remaining, 1, 1))
            }
            if (event.remind1WeekBefore) {
                add(7L to localizedCtx.resources.getQuantityString(R.plurals.days_remaining, 7, 7))
            }
            if (event.remind1MonthBefore) {
                add(30L to localizedCtx.resources.getQuantityString(R.plurals.days_remaining, 30, 30))
            }
        }

        offsets.forEachIndexed { idx, (daysBefore, badge) ->
            val triggerDate = nextOccurrence.minusDays(daysBefore)
            val triggerDateTime = ZonedDateTime.of(triggerDate, notifyTime, zone)
            if (triggerDateTime.isAfter(now)) {
                val requestCode = requestCodeFor(event.id, idx)
                val intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
                    putExtra(EXTRA_EVENT_ID, event.id)
                    putExtra(EXTRA_TITLE, event.title)
                    putExtra(EXTRA_BODY, buildBody(localizedCtx, event, daysBefore, nextOccurrence, settings))
                    putExtra(EXTRA_BADGE, badge)
                    putExtra(EXTRA_NOTIF_ID, requestCode)
                }
                val pi = PendingIntent.getBroadcast(
                    context,
                    requestCode,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                val triggerMillis = triggerDateTime.toInstant().toEpochMilli()
                if (canScheduleExactAlarms()) {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pi)
                } else {
                    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pi)
                }
            }
        }
    }

    fun cancelForEvent(eventId: Long) {
        for (idx in 0..3) {
            val requestCode = requestCodeFor(eventId, idx)
            val intent = Intent(context, ReminderAlarmReceiver::class.java)
            val pi = PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pi != null) {
                alarmManager.cancel(pi)
                pi.cancel()
            }
        }
    }

    private fun buildBody(
        localizedCtx: Context,
        event: MocEvent,
        daysBefore: Long,
        occurrenceDate: LocalDate,
        settings: UserSettings
    ): String {
        val dateText = LunarLocalization.formatDateByLanguage(occurrenceDate, settings.language)
        val noteSuffix = if (event.note.isNotBlank()) " — ${event.note}" else ""
        return if (daysBefore == 0L) {
            "${localizedCtx.getString(R.string.today_stamp_on_day)}: $dateText$noteSuffix"
        } else {
            val rem = localizedCtx.resources.getQuantityString(
                R.plurals.days_remaining,
                daysBefore.toInt(),
                daysBefore.toInt()
            )
            "$rem · $dateText$noteSuffix"
        }
    }

    private fun requestCodeFor(eventId: Long, offsetIdx: Int): Int {
        return ((eventId % 100_000L).toInt() * 10) + offsetIdx
    }

    companion object {
        const val PERIODIC_WORK_NAME = "moc_daily_reminder_reschedule"
        const val EXTRA_EVENT_ID = "extra_event_id"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_BODY = "extra_body"
        const val EXTRA_BADGE = "extra_badge"
        const val EXTRA_NOTIF_ID = "extra_notif_id"
    }
}
