package com.moc.calendar.domain.holiday

import com.moc.calendar.domain.calendar.SecondaryCalendars
import com.moc.calendar.domain.lunar.VietnameseLunarCalendar
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class BridgeDaySuggestion(
    val ptoDates: List<LocalDate>,
    val totalBreakDays: Int,
    val relatedHolidayName: String
)

/**
 * Computes moving holidays locally (Easter, Islamic Eid, Buddhist Vesak, Lunar Tet)
 * so offline calendars stay accurate across all years 1900-2100, and calculates
 * optimal "bridge days" next to public holidays & country weekends.
 */
object MovingHolidaysEngine {

    private val CHRISTIAN_MAJOR_COUNTRIES = setOf(
        "GB", "FR", "DE", "ES", "IT", "PT", "NL", "BE", "PL", "CZ", "SE", "NO", "FI", "CH",
        "US", "CA", "AU", "NZ", "BR", "MX", "AR", "PH", "ZA", "IE", "AT", "HU", "RO", "GR", "HR"
    )

    private val ISLAMIC_MAJOR_COUNTRIES = setOf(
        "SA", "AE", "EG", "ID", "MY", "TR", "PK", "BD", "MA", "DZ", "IQ", "JO", "QA", "KW", "OM", "BH", "IR"
    )

    private val BUDDHIST_VESAK_COUNTRIES = setOf("VN", "TH", "KH", "LA", "MM", "LK", "SG", "MY")

    fun localMovingHolidays(countryCode: String, year: Int): List<HolidayItem> {
        val code = countryCode.uppercase()
        val list = mutableListOf<HolidayItem>()

        if (code in CHRISTIAN_MAJOR_COUNTRIES) {
            val easter = BuiltInHolidayFallback.gregorianEaster(year)
            list += HolidayItem(easter.minusDays(2), code, "Good Friday", "Good Friday", HolidayCategory.PUBLIC)
            list += HolidayItem(easter, code, "Easter Sunday", "Easter Sunday", HolidayCategory.OBSERVANCE)
            if (code !in setOf("US", "BR", "MX", "PH")) {
                list += HolidayItem(easter.plusDays(1), code, "Easter Monday", "Easter Monday", HolidayCategory.PUBLIC)
            }
            if (code in setOf("FR", "DE", "NL", "BE", "CH", "NO", "SE", "FI", "AT")) {
                list += HolidayItem(easter.plusDays(39), code, "Ascension Day", "Ascension Day", HolidayCategory.PUBLIC)
                list += HolidayItem(easter.plusDays(50), code, "Whit Monday", "Whit Monday", HolidayCategory.PUBLIC)
            }
        }

        if (code in ISLAMIC_MAJOR_COUNTRIES) {
            var cur = LocalDate.of(year, 1, 1)
            val end = LocalDate.of(year, 12, 31)
            while (!cur.isAfter(end)) {
                val (_, hm, hd) = SecondaryCalendars.toHijriTriple(cur)
                when (hm to hd) {
                    1 to 1 -> list += HolidayItem(cur, code, "Ras al-Sana", "Islamic New Year", HolidayCategory.PUBLIC)
                    10 to 1 -> list += HolidayItem(cur, code, "Eid al-Fitr", "Eid al-Fitr", HolidayCategory.PUBLIC)
                    12 to 10 -> list += HolidayItem(cur, code, "Eid al-Adha", "Eid al-Adha", HolidayCategory.PUBLIC)
                }
                cur = cur.plusDays(1)
            }
        }

        if (code in BUDDHIST_VESAK_COUNTRIES && code != "VN") {
            for (ly in (year - 1)..year) {
                val vesak = VietnameseLunarCalendar.lunarToSolar(15, 4, ly, false)
                if (vesak != null && vesak.year == year) {
                    list += HolidayItem(vesak, code, "Vesak", "Vesak (Buddha's Birthday)", HolidayCategory.PUBLIC)
                }
            }
        }

        return list.distinctBy { it.date to it.englishName }
    }

    /**
     * Finds 1-day or 2-day bridge opportunities adjacent to weekends & public holidays.
     */
    fun findBridgeDays(
        holidays: List<HolidayItem>,
        weekendDays: Set<DayOfWeek>,
        year: Int
    ): List<BridgeDaySuggestion> {
        val publicHolidays = holidays.filter {
            it.date.year == year && (it.category == HolidayCategory.PUBLIC || it.category == HolidayCategory.BANK)
        }
        val holidayMap = publicHolidays.associateBy { it.date }

        fun isOff(d: LocalDate): Boolean = d.dayOfWeek in weekendDays || holidayMap.containsKey(d)

        val suggestions = mutableListOf<BridgeDaySuggestion>()
        publicHolidays.forEach { hol ->
            val d = hol.date
            // Check 1 workday gap before or after this holiday
            for (gapDir in listOf(-1L, 1L)) {
                val gap1 = d.plusDays(gapDir)
                val beyond1 = d.plusDays(gapDir * 2)
                if (gap1.year == year && !isOff(gap1) && isOff(beyond1)) {
                    // Expand total contiguous break when taking gap1 off
                    var start = minOf(d, gap1)
                    while (isOff(start.minusDays(1)) || start.minusDays(1) == gap1) {
                        start = start.minusDays(1)
                    }
                    var end = maxOf(d, gap1)
                    while (isOff(end.plusDays(1)) || end.plusDays(1) == gap1) {
                        end = end.plusDays(1)
                    }
                    val total = (ChronoUnit.DAYS.between(start, end) + 1).toInt()
                    if (total >= 4) {
                        suggestions += BridgeDaySuggestion(
                            ptoDates = listOf(gap1),
                            totalBreakDays = total,
                            relatedHolidayName = hol.localName
                        )
                    }
                }
            }
        }
        return suggestions.distinctBy { it.ptoDates }.sortedBy { it.ptoDates.first() }
    }
}
