package com.moc.calendar.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.moc.calendar.MainActivity
import com.moc.calendar.MocApplication
import com.moc.calendar.R
import com.moc.calendar.core.i18n.LocaleManagerHelper
import com.moc.calendar.core.i18n.LunarLocalization
import com.moc.calendar.domain.astronomy.SolarAstronomy
import com.moc.calendar.domain.lunar.VietnameseLunarCalendar
import com.moc.calendar.domain.world.CountryCatalog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.math.abs

class TearOffSmallWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        MocWidgetUpdater.updateAllWidgetsAsync(context)
    }
}

class TearOffMediumWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        MocWidgetUpdater.updateAllWidgetsAsync(context)
    }
}

class CountdownWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        MocWidgetUpdater.updateAllWidgetsAsync(context)
    }
}

object MocWidgetUpdater {

    fun updateAllWidgetsAsync(context: Context) {
        CoroutineScope(Dispatchers.IO).launch {
            updateAllWidgetsSync(context)
        }
    }

    suspend fun updateAllWidgetsSync(context: Context) {
        val app = context.applicationContext as? MocApplication ?: return
        val mgr = AppWidgetManager.getInstance(context)
        val settings = app.container.settingsRepository.getSettingsOnce()
        val locCtx = LocaleManagerHelper.createLocalizedContext(context, settings.language)
        val today = LocalDate.now()
        val lunar = VietnameseLunarCalendar.solarToLunar(today)
        val country = CountryCatalog.findByCode(settings.activeWorldCountryCode)
        val solarTimes = SolarAstronomy.calculate(today, country.capitalLat, country.capitalLon, country.zoneId)
        val events = app.container.eventRepository.getAllOnce()
        val nextPair = events.mapNotNull { e ->
            e.daysUntilNext(today)?.let { d -> e to d }
        }.minByOrNull { it.second }

        val openPending = PendingIntent.getActivity(
            context,
            9001,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val (_, monthLabel) = LunarLocalization.formatWeekdayAndMonth(today, settings.language)
        val lunarShort = LunarLocalization.lunarShort(lunar, settings.language)
        val canChi = LunarLocalization.dayCanChi(lunar.julianDay, settings.language)
        val dayStr = LunarLocalization.formatDayNumberForSheet(today.dayOfMonth, settings.language, settings.useCjkNumerals)
        val nextEventText = if (nextPair != null) {
            if (nextPair.second == 0L) nextPair.first.title else "${nextPair.first.title} (${nextPair.second}d)"
        } else {
            locCtx.getString(R.string.sheet_stamp_today)
        }

        // Small Tear-Off Widget
        val smallIds = mgr.getAppWidgetIds(ComponentName(context, TearOffSmallWidgetProvider::class.java))
        if (smallIds.isNotEmpty()) {
            val rv = RemoteViews(context.packageName, R.layout.widget_tear_small).apply {
                setOnClickPendingIntent(R.id.widget_root_small, openPending)
                setTextViewText(R.id.w_small_month, monthLabel)
                setTextViewText(R.id.w_small_lunar, lunarShort)
                setTextViewText(R.id.w_small_day, dayStr)
                setTextViewText(R.id.w_small_event, nextEventText)
            }
            smallIds.forEach { mgr.updateAppWidget(it, rv) }
        }

        // Medium Tear-Off Widget
        val medIds = mgr.getAppWidgetIds(ComponentName(context, TearOffMediumWidgetProvider::class.java))
        if (medIds.isNotEmpty()) {
            val rv = RemoteViews(context.packageName, R.layout.widget_tear_medium).apply {
                setOnClickPendingIntent(R.id.widget_root_medium, openPending)
                setTextViewText(R.id.w_med_header, "MỐC · $monthLabel")
                setTextViewText(R.id.w_med_sun, "${solarTimes.sunriseFormatted} / ${solarTimes.sunsetFormatted}")
                setTextViewText(R.id.w_med_day, dayStr)
                setTextViewText(R.id.w_med_lunar, "${locCtx.getString(R.string.sheet_label_lunar)} $lunarShort")
                setTextViewText(R.id.w_med_canchi, canChi)
                setTextViewText(R.id.w_med_next_event, nextEventText)
            }
            medIds.forEach { mgr.updateAppWidget(it, rv) }
        }

        // Pinned Countdown Widget
        val cntIds = mgr.getAppWidgetIds(ComponentName(context, CountdownWidgetProvider::class.java))
        if (cntIds.isNotEmpty()) {
            val pinned = app.container.database.counterDao().getPinnedCounter()?.toDomain()
                ?: app.container.database.counterDao().getAllOnce().firstOrNull()?.toDomain()
            val rv = RemoteViews(context.packageName, R.layout.widget_countdown).apply {
                setOnClickPendingIntent(R.id.widget_root_countdown, openPending)
                if (pinned != null) {
                    val delta = pinned.signedDayDelta(today)
                    setTextViewText(R.id.w_cnt_badge, if (pinned.isCountUp) "COUNT UP" else "COUNTDOWN")
                    setTextViewText(R.id.w_cnt_title, pinned.title)
                    setTextViewText(R.id.w_cnt_days, "${abs(delta)}D")
                } else {
                    setTextViewText(R.id.w_cnt_badge, locCtx.getString(R.string.mod_countdowns).uppercase())
                    setTextViewText(R.id.w_cnt_title, nextEventText)
                    setTextViewText(R.id.w_cnt_days, if (nextPair != null) "${nextPair.second}D" else "--")
                }
            }
            cntIds.forEach { mgr.updateAppWidget(it, rv) }
        }
    }
}
