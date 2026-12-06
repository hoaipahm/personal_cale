package com.moc.calendar

import com.moc.calendar.domain.lunar.VietnameseLunarCalendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class VietnameseLunarCalendarTest {

    @Test
    fun knownTetDatesAndCanChiMatchUtcPlus7() {
        // 2024-02-10 -> Lunar 1/1/2024 Giap Thin
        val tet2024 = VietnameseLunarCalendar.solarToLunar(LocalDate.of(2024, 2, 10))
        assertEquals(1, tet2024.day)
        assertEquals(1, tet2024.month)
        assertEquals(2024, tet2024.year)
        assertFalse(tet2024.isLeapMonth)
        assertEquals("Giáp Thìn", tet2024.yearCanChiVi)

        // 2025-01-29 -> Lunar 1/1/2025 At Ty
        val tet2025 = VietnameseLunarCalendar.solarToLunar(LocalDate.of(2025, 1, 29))
        assertEquals(1, tet2025.day)
        assertEquals(1, tet2025.month)
        assertEquals(2025, tet2025.year)
        assertEquals("Ất Tỵ", tet2025.yearCanChiVi)

        // 2026-02-17 -> Lunar 1/1/2026 Binh Ngo
        val tet2026 = VietnameseLunarCalendar.solarToLunar(LocalDate.of(2026, 2, 17))
        assertEquals(1, tet2026.day)
        assertEquals(1, tet2026.month)
        assertEquals(2026, tet2026.year)
        assertEquals("Bính Ngọ", tet2026.yearCanChiVi)

        // Classic UTC+7 Vietnam vs UTC+8 China difference: Tet 1985 in Vietnam was Jan 21, 1985
        val tet1985Vn = VietnameseLunarCalendar.solarToLunar(LocalDate.of(1985, 1, 21))
        assertEquals(1, tet1985Vn.day)
        assertEquals(1, tet1985Vn.month)
        assertEquals(1985, tet1985Vn.year)
    }

    @Test
    fun leapMonthsAreDetectedAccurately() {
        // 2023 had leap month 2 (March 22, 2023 was Lunar 1/2 Nhuan)
        val leap2023 = VietnameseLunarCalendar.solarToLunar(LocalDate.of(2023, 3, 22))
        assertEquals(1, leap2023.day)
        assertEquals(2, leap2023.month)
        assertTrue(leap2023.isLeapMonth)

        // 2025 has leap month 6 (July 25, 2025 is Lunar 1/6 Nhuan)
        val leap2025 = VietnameseLunarCalendar.solarToLunar(LocalDate.of(2025, 7, 25))
        assertEquals(1, leap2025.day)
        assertEquals(6, leap2025.month)
        assertTrue(leap2025.isLeapMonth)
    }

    @Test
    fun roundTripSolarToLunarToSolar1950Through2050() {
        var cur = LocalDate.of(1950, 1, 1)
        val end = LocalDate.of(2050, 12, 31)
        while (!cur.isAfter(end)) {
            val lunar = VietnameseLunarCalendar.solarToLunar(cur)
            val back = VietnameseLunarCalendar.lunarToSolar(
                lunarDay = lunar.day,
                lunarMonth = lunar.month,
                lunarYear = lunar.year,
                isLeapMonth = lunar.isLeapMonth
            )
            assertNotNull("Failed conversion back for $cur -> $lunar", back)
            assertEquals("Mismatch on $cur -> $lunar", cur, back)
            cur = cur.plusDays(7) // Sample every 7 days across a full century
        }
    }
}
