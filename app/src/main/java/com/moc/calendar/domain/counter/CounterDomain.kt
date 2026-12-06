package com.moc.calendar.domain.counter

import com.moc.calendar.domain.event.EventCalendarType
import com.moc.calendar.domain.lunar.VietnameseLunarCalendar
import com.moc.calendar.domain.lunar.lunarToSolarYearBoundarySafe
import java.time.LocalDate
import java.time.Period
import java.time.temporal.ChronoUnit

enum class CounterDisplayMode {
    DAYS,
    WEEKS_DAYS,
    YEARS_MONTHS_DAYS
}

data class MocCounter(
    val id: Long = 0L,
    val title: String,
    val anchorDate: LocalDate,
    val calendarType: EventCalendarType = EventCalendarType.SOLAR,
    val isCountUp: Boolean = true,
    val displayMode: CounterDisplayMode = CounterDisplayMode.DAYS,
    val isPinnedWidget: Boolean = false,
    val customMilestones: List<Int> = listOf(100, 365, 1000, 10000),
    val linkedEventId: Long? = null
) {
    fun effectiveAnchorSolar(referenceDate: LocalDate): LocalDate {
        if (calendarType == EventCalendarType.SOLAR) return anchorDate
        return if (isCountUp) {
            anchorDate
        } else {
            val l = VietnameseLunarCalendar.solarToLunar(anchorDate)
            val targetYear = if (anchorDate.isBefore(referenceDate)) referenceDate.year else l.year
            lunarToSolarYearBoundarySafe(l.day, l.month, targetYear, l.isLeapMonth)
        }
    }

    fun signedDayDelta(fromDate: LocalDate = LocalDate.now()): Long {
        val anchor = effectiveAnchorSolar(fromDate)
        return if (isCountUp) {
            ChronoUnit.DAYS.between(anchor, fromDate)
        } else {
            ChronoUnit.DAYS.between(fromDate, anchor)
        }
    }

    fun formatValue(fromDate: LocalDate = LocalDate.now()): Triple<Long, Long, Long> {
        val anchor = effectiveAnchorSolar(fromDate)
        val totalDays = kotlin.math.abs(ChronoUnit.DAYS.between(anchor, fromDate))
        return when (displayMode) {
            CounterDisplayMode.DAYS -> Triple(totalDays, 0L, 0L)
            CounterDisplayMode.WEEKS_DAYS -> Triple(totalDays / 7L, totalDays % 7L, 0L)
            CounterDisplayMode.YEARS_MONTHS_DAYS -> {
                val start = minOf(anchor, fromDate)
                val end = maxOf(anchor, fromDate)
                val p = Period.between(start, end)
                Triple(p.years.toLong(), p.months.toLong(), p.days.toLong())
            }
        }
    }

    fun matchedRoundMilestone(fromDate: LocalDate = LocalDate.now()): Int? {
        val days = signedDayDelta(fromDate).toInt()
        return customMilestones.firstOrNull { it == days }
    }

    fun nextRoundMilestone(fromDate: LocalDate = LocalDate.now()): Pair<Int, Long>? {
        val current = signedDayDelta(fromDate)
        val next = customMilestones.sorted().firstOrNull { it > current } ?: return null
        return next to (next - current)
    }
}
