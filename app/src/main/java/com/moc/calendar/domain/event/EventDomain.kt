package com.moc.calendar.domain.event

import androidx.annotation.StringRes
import com.moc.calendar.R
import com.moc.calendar.domain.lunar.LunarDate
import com.moc.calendar.domain.lunar.VietnameseLunarCalendar
import com.moc.calendar.domain.lunar.lunarToSolarYearBoundarySafe
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.time.temporal.ChronoUnit

enum class EventCalendarType {
    SOLAR,
    LUNAR
}

enum class EventRepeatRule {
    NONE,
    MONTHLY,
    YEARLY,
    CUSTOM
}

enum class EventTag {
    ANNIVERSARY,
    BIRTHDAY,
    MEMORIAL,
    WEDDING,
    MILESTONE,
    PERSONAL;

    @StringRes
    fun labelRes(): Int = when (this) {
        ANNIVERSARY -> R.string.tag_anniversary
        BIRTHDAY -> R.string.tag_birthday
        MEMORIAL -> R.string.tag_memorial
        WEDDING -> R.string.tag_wedding
        MILESTONE -> R.string.tag_milestone
        PERSONAL -> R.string.tag_personal
    }

    fun label(vi: Boolean): String = when (this) {
        ANNIVERSARY -> if (vi) "Kỷ niệm" else "Anniversary"
        BIRTHDAY -> if (vi) "Sinh nhật" else "Birthday"
        MEMORIAL -> if (vi) "Ngày giỗ" else "Memorial"
        WEDDING -> if (vi) "Ngày cưới" else "Wedding"
        MILESTONE -> if (vi) "Cột mốc" else "Milestone"
        PERSONAL -> if (vi) "Cá nhân" else "Personal"
    }
}

data class MocEvent(
    val id: Long = 0L,
    val title: String,
    val note: String = "",
    val calendarType: EventCalendarType = EventCalendarType.SOLAR,
    val day: Int,
    val month: Int,
    val year: Int,
    val isLeapMonth: Boolean = false,
    val repeatRule: EventRepeatRule = EventRepeatRule.YEARLY,
    val customRepeatDays: Int? = null,
    val tag: EventTag = EventTag.ANNIVERSARY,
    val eventType: EventType = EventType.CUSTOM,
    val remind1MonthBefore: Boolean = false,
    val remind1WeekBefore: Boolean = false,
    val remind1DayBefore: Boolean = true,
    val remindOnDay: Boolean = true,
    val customTimeMinutes: Int? = null,
    val attachments: List<EventAttachment> = emptyList(),
    val giftLog: List<GiftRecord> = emptyList(),
    val recipientEmails: List<EmailRecipient> = emptyList(),
    val customMotifName: String? = null,
    val acknowledgedAtMillis: Long? = null,
    val isCanceled: Boolean = false,
    val isDeleted: Boolean = false,
    val remoteId: String? = null,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    fun formattedOriginalDate(vi: Boolean): String {
        val base = "%02d/%02d/%04d".format(day, month, year)
        return when (calendarType) {
            EventCalendarType.SOLAR -> base
            EventCalendarType.LUNAR -> {
                val leap = if (isLeapMonth) (if (vi) " nhuận" else " leap") else ""
                val suffix = if (vi) " Âm lịch" else " Lunar"
                "$base$leap$suffix"
            }
        }
    }

    fun occursOn(solarDate: LocalDate, lunarDate: LunarDate): Boolean {
        if (isDeleted) return false
        return when (calendarType) {
            EventCalendarType.SOLAR -> occursOnSolar(solarDate)
            EventCalendarType.LUNAR -> occursOnLunar(solarDate, lunarDate)
        }
    }

    private fun occursOnSolar(date: LocalDate): Boolean {
        return when (repeatRule) {
            EventRepeatRule.NONE ->
                date.year == year && date.monthValue == month && date.dayOfMonth == day
            EventRepeatRule.MONTHLY -> {
                if (date.isBefore(safeSolarOrigin())) return false
                val targetDay = day.coerceAtMost(date.lengthOfMonth())
                date.dayOfMonth == targetDay
            }
            EventRepeatRule.YEARLY -> {
                if (date.year < year) return false
                val targetMonth = month
                val maxDay = LocalDate.of(date.year, targetMonth, 1).lengthOfMonth()
                val targetDay = day.coerceAtMost(maxDay)
                date.monthValue == targetMonth && date.dayOfMonth == targetDay
            }
            EventRepeatRule.CUSTOM -> {
                val step = (customRepeatDays ?: 0).coerceAtLeast(1).toLong()
                val origin = safeSolarOrigin()
                if (date.isBefore(origin)) return false
                ChronoUnit.DAYS.between(origin, date) % step == 0L
            }
        }
    }

    private fun occursOnLunar(solarDate: LocalDate, lunarDate: LunarDate): Boolean {
        return when (repeatRule) {
            EventRepeatRule.NONE ->
                lunarDate.year == year &&
                    lunarDate.month == month &&
                    lunarDate.day == day &&
                    lunarDate.isLeapMonth == isLeapMonth
            EventRepeatRule.MONTHLY -> {
                val originSolar = lunarToSolarYearBoundarySafe(day, month, year, isLeapMonth)
                if (solarDate.isBefore(originSolar)) return false
                if (day <= 29) {
                    lunarDate.day == day
                } else {
                    val tomorrowLunar = VietnameseLunarCalendar.solarToLunar(solarDate.plusDays(1))
                    val isLastDayOfLunarMonth = tomorrowLunar.day == 1
                    lunarDate.day == 30 || (lunarDate.day == 29 && isLastDayOfLunarMonth)
                }
            }
            EventRepeatRule.YEARLY -> {
                if (lunarDate.year < year) return false
                if (lunarDate.month != month) return false
                val resolvedSolar = lunarToSolarYearBoundarySafe(day, month, lunarDate.year, isLeapMonth)
                resolvedSolar == solarDate
            }
            EventRepeatRule.CUSTOM -> {
                val step = (customRepeatDays ?: 0).coerceAtLeast(1).toLong()
                val origin = lunarToSolarYearBoundarySafe(day, month, year, isLeapMonth)
                if (solarDate.isBefore(origin)) return false
                ChronoUnit.DAYS.between(origin, solarDate) % step == 0L
            }
        }
    }

    fun nextOccurrence(fromDate: LocalDate): LocalDate? {
        if (isCanceled || isDeleted) return null
        if (repeatRule == EventRepeatRule.NONE) {
            val exact = when (calendarType) {
                EventCalendarType.SOLAR -> safeSolarOrigin()
                EventCalendarType.LUNAR -> lunarToSolarYearBoundarySafe(day, month, year, isLeapMonth)
            }
            return if (!exact.isBefore(fromDate)) exact else null
        }

        if (repeatRule == EventRepeatRule.CUSTOM) {
            val step = (customRepeatDays ?: 30).coerceAtLeast(1).toLong()
            val origin = when (calendarType) {
                EventCalendarType.SOLAR -> safeSolarOrigin()
                EventCalendarType.LUNAR -> lunarToSolarYearBoundarySafe(day, month, year, isLeapMonth)
            }
            if (!origin.isBefore(fromDate)) return origin
            val diff = ChronoUnit.DAYS.between(origin, fromDate)
            val rem = diff % step
            return if (rem == 0L) fromDate else fromDate.plusDays(step - rem)
        }

        if (calendarType == EventCalendarType.SOLAR && repeatRule == EventRepeatRule.YEARLY) {
            for (y in maxOf(fromDate.year, year)..(fromDate.year + 2)) {
                val maxDay = LocalDate.of(y, month, 1).lengthOfMonth()
                val candidate = LocalDate.of(y, month, day.coerceAtMost(maxDay))
                if (!candidate.isBefore(fromDate)) return candidate
            }
        }

        for (offset in 0..400L) {
            val d = fromDate.plusDays(offset)
            val l = VietnameseLunarCalendar.solarToLunar(d)
            if (occursOn(d, l)) return d
        }
        return null
    }

    fun daysUntilNext(fromDate: LocalDate): Long? {
        val next = nextOccurrence(fromDate) ?: return null
        return ChronoUnit.DAYS.between(fromDate, next)
    }

    fun yearsElapsedAt(occurrenceDate: LocalDate): Int? {
        if (repeatRule != EventRepeatRule.YEARLY) return null
        return when (calendarType) {
            EventCalendarType.SOLAR -> (occurrenceDate.year - year).takeIf { it > 0 }
            EventCalendarType.LUNAR -> {
                val lunar = VietnameseLunarCalendar.solarToLunar(occurrenceDate)
                (lunar.year - year).takeIf { it > 0 }
            }
        }
    }

    fun safeSolarOrigin(): LocalDate {
        val m = month.coerceIn(1, 12)
        val maxDay = LocalDate.of(year.coerceIn(1900, 2100), m, 1).lengthOfMonth()
        return LocalDate.of(year.coerceIn(1900, 2100), m, day.coerceIn(1, maxDay))
    }

    companion object {
        val jsonCodec = Json { ignoreUnknownKeys = true }
    }
}
