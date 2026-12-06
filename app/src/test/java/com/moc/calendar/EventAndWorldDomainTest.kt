package com.moc.calendar

import com.moc.calendar.domain.astronomy.SolarAstronomy
import com.moc.calendar.domain.event.EventCalendarType
import com.moc.calendar.domain.event.EventRepeatRule
import com.moc.calendar.domain.event.MocEvent
import com.moc.calendar.domain.lunar.VietnameseLunarCalendar
import com.moc.calendar.domain.world.CountryCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class EventAndWorldDomainTest {

    @Test
    fun lunarYearlyEventRecursAcrossYears() {
        // Memorial on Lunar 10/3 (Hung Kings day) starting 2020
        val event = MocEvent(
            id = 1,
            title = "Giỗ Tổ",
            calendarType = EventCalendarType.LUNAR,
            day = 10,
            month = 3,
            year = 2020,
            repeatRule = EventRepeatRule.YEARLY
        )
        // In 2026, Lunar 10/3 falls on April 26, 2026
        val solar2026 = VietnameseLunarCalendar.lunarToSolar(10, 3, 2026, false)!!
        val lunar2026 = VietnameseLunarCalendar.solarToLunar(solar2026)
        assertTrue(event.occursOn(solar2026, lunar2026))
        assertEquals(6, event.yearsElapsedAt(solar2026))
    }

    @Test
    fun leapDaySolarEventClampsToFeb28InNonLeapYear() {
        val leapBirthday = MocEvent(
            id = 2,
            title = "Leap Birthday",
            calendarType = EventCalendarType.SOLAR,
            day = 29,
            month = 2,
            year = 2020,
            repeatRule = EventRepeatRule.YEARLY
        )
        val feb28_2025 = LocalDate.of(2025, 2, 28)
        assertTrue(leapBirthday.occursOn(feb28_2025, VietnameseLunarCalendar.solarToLunar(feb28_2025)))
    }

    @Test
    fun canceledEventHasNoUpcomingOccurrence() {
        val canceled = MocEvent(
            id = 3,
            title = "Old Dinner",
            calendarType = EventCalendarType.SOLAR,
            day = 20,
            month = 12,
            year = 2025,
            repeatRule = EventRepeatRule.YEARLY,
            isCanceled = true
        )
        assertNull(canceled.nextOccurrence(LocalDate.of(2026, 12, 6)))
    }

    @Test
    fun countryCatalogSupportsWeekConventionsAndSearch() {
        val vn = CountryCatalog.findByCode("VN")
        assertEquals(DayOfWeek.MONDAY, vn.weekStart)
        assertEquals(setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY), vn.weekendDays)

        val us = CountryCatalog.findByCode("US")
        assertEquals(DayOfWeek.SUNDAY, us.weekStart)

        val sa = CountryCatalog.findByCode("SA")
        assertEquals(setOf(DayOfWeek.FRIDAY, DayOfWeek.SATURDAY), sa.weekendDays)

        assertTrue(CountryCatalog.search("Japan").any { it.code == "JP" })
        assertTrue(CountryCatalog.search("Pháp").any { it.code == "FR" })
        assertFalse(CountryCatalog.allCountries.size < 190)
    }

    @Test
    fun solarAstronomyProducesValidTimes() {
        val vn = CountryCatalog.findByCode("VN")
        val times = SolarAstronomy.calculate(
            date = LocalDate.of(2026, 6, 21),
            latitude = vn.capitalLat,
            longitude = vn.capitalLon,
            zoneId = vn.zoneId
        )
        assertTrue(times.sunriseFormatted.matches(Regex("\\d{2}:\\d{2}")))
        assertTrue(times.sunsetFormatted.matches(Regex("\\d{2}:\\d{2}")))
        assertTrue(times.dayLengthFormatted.startsWith("13:"))
    }

    @Test
    fun builtInVietnamHolidaysIncludeLunarTetAndHungKings() {
        val holidays2026 = com.moc.calendar.domain.holiday.BuiltInHolidayFallback.vietnamHolidays(2026)
        assertTrue(holidays2026.any { it.date == LocalDate.of(2026, 2, 17) && it.localName.contains("Tết") })
        assertTrue(holidays2026.any { it.localName.contains("Hùng Vương") })
        assertTrue(holidays2026.any { it.date == LocalDate.of(2026, 9, 2) })
    }

    @Test
    fun lunarDay30ClampsCleanlyInHollowMonth() {
        // Lunar month 12 of 2025 (At Ty) had 29 days -> 30 Tet clamps to Feb 16, 2026 (29 Tet)
        val evt = MocEvent(
            id = 4,
            title = "Tất Niên",
            calendarType = EventCalendarType.LUNAR,
            day = 30,
            month = 12,
            year = 2024,
            repeatRule = EventRepeatRule.YEARLY
        )
        val eve2026 = LocalDate.of(2026, 2, 16)
        assertTrue(VietnameseLunarCalendar.isLunarNewYearsEve(eve2026))
        val occ = evt.nextOccurrence(LocalDate.of(2026, 2, 1))
        assertEquals(eve2026, occ)
    }
}
