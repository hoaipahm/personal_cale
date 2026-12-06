package com.moc.calendar.domain.holiday

import com.moc.calendar.domain.lunar.VietnameseLunarCalendar
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

enum class HolidayCategory {
    PUBLIC,
    BANK,
    OBSERVANCE,
    LUNAR_TRADITIONAL
}

data class HolidayItem(
    val date: LocalDate,
    val countryCode: String,
    val localName: String,
    val englishName: String,
    val category: HolidayCategory,
    val isGlobal: Boolean = true
)

/**
 * Offline holiday generator for Vietnam (including accurate UTC+7 Lunar holidays)
 * and fallback international holidays for countries not covered by Nager.Date.
 */
object BuiltInHolidayFallback {

    fun holidaysForCountryAndYear(countryCode: String, year: Int): List<HolidayItem> {
        return when (countryCode.uppercase()) {
            "VN" -> vietnamHolidays(year)
            "IN" -> indiaFallback(year)
            "TH" -> thailandFallback(year)
            "AE" -> uaeFallback(year)
            "SA" -> saudiFallback(year)
            "IL" -> israelFallback(year)
            "TW" -> taiwanFallback(year)
            else -> emptyList()
        }
    }

    fun vietnamHolidays(year: Int): List<HolidayItem> {
        val items = mutableListOf<HolidayItem>()

        // Solar public & notable Vietnamese days
        items += HolidayItem(LocalDate.of(year, 1, 1), "VN", "Tết Dương Lịch", "New Year's Day", HolidayCategory.PUBLIC)
        items += HolidayItem(LocalDate.of(year, 2, 3), "VN", "Ngày thành lập Đảng", "CPV Founding Anniversary", HolidayCategory.OBSERVANCE)
        items += HolidayItem(LocalDate.of(year, 2, 27), "VN", "Ngày Thầy thuốc Việt Nam", "Vietnamese Doctors' Day", HolidayCategory.OBSERVANCE)
        items += HolidayItem(LocalDate.of(year, 3, 8), "VN", "Ngày Quốc tế Phụ nữ", "International Women's Day", HolidayCategory.OBSERVANCE)
        items += HolidayItem(LocalDate.of(year, 4, 30), "VN", "Ngày Giải phóng miền Nam", "Reunification Day", HolidayCategory.PUBLIC)
        items += HolidayItem(LocalDate.of(year, 5, 1), "VN", "Ngày Quốc tế Lao động", "International Workers' Day", HolidayCategory.PUBLIC)
        items += HolidayItem(LocalDate.of(year, 5, 19), "VN", "Ngày sinh Chủ tịch Hồ Chí Minh", "Ho Chi Minh's Birthday", HolidayCategory.OBSERVANCE)
        items += HolidayItem(LocalDate.of(year, 6, 1), "VN", "Ngày Quốc tế Thiếu nhi", "International Children's Day", HolidayCategory.OBSERVANCE)
        items += HolidayItem(LocalDate.of(year, 7, 27), "VN", "Ngày Thương binh - Liệt sĩ", "War Invalids and Martyrs Day", HolidayCategory.OBSERVANCE)
        items += HolidayItem(LocalDate.of(year, 9, 2), "VN", "Ngày Quốc khánh", "National Day", HolidayCategory.PUBLIC)
        items += HolidayItem(LocalDate.of(year, 10, 10), "VN", "Ngày Giải phóng Thủ đô", "Hanoi Liberation Day", HolidayCategory.OBSERVANCE)
        items += HolidayItem(LocalDate.of(year, 10, 20), "VN", "Ngày Phụ nữ Việt Nam", "Vietnamese Women's Day", HolidayCategory.OBSERVANCE)
        items += HolidayItem(LocalDate.of(year, 11, 20), "VN", "Ngày Nhà giáo Việt Nam", "Vietnamese Teachers' Day", HolidayCategory.OBSERVANCE)
        items += HolidayItem(LocalDate.of(year, 12, 22), "VN", "Ngày thành lập QĐND Việt Nam", "People's Army Founding Day", HolidayCategory.OBSERVANCE)

        // Lunar public & traditional holidays mapped to solar dates inside `year`
        val tet1 = VietnameseLunarCalendar.lunarToSolar(1, 1, year, false)
        if (tet1 != null && tet1.year == year) {
            items += HolidayItem(tet1.minusDays(1), "VN", "Giao Thừa (Tất Niên)", "Lunar New Year's Eve", HolidayCategory.PUBLIC)
            items += HolidayItem(tet1, "VN", "Mùng 1 Tết Nguyên Đán", "Vietnamese Lunar New Year (Day 1)", HolidayCategory.PUBLIC)
            items += HolidayItem(tet1.plusDays(1), "VN", "Mùng 2 Tết Nguyên Đán", "Vietnamese Lunar New Year (Day 2)", HolidayCategory.PUBLIC)
            items += HolidayItem(tet1.plusDays(2), "VN", "Mùng 3 Tết Nguyên Đán", "Vietnamese Lunar New Year (Day 3)", HolidayCategory.PUBLIC)
            items += HolidayItem(tet1.plusDays(3), "VN", "Mùng 4 Tết Nguyên Đán", "Vietnamese Lunar New Year (Day 4)", HolidayCategory.PUBLIC)
            items += HolidayItem(tet1.plusDays(4), "VN", "Mùng 5 Tết Nguyên Đán", "Vietnamese Lunar New Year (Day 5)", HolidayCategory.PUBLIC)
        }

        // Check lunar holidays from lunarYear = year - 1 and year (in case Gregorian year crosses)
        for (lYear in (year - 1)..year) {
            mapOf(
                (1 to 15) to Triple("Rằm Tháng Giêng", "First Full Moon Festival", HolidayCategory.LUNAR_TRADITIONAL),
                (3 to 10) to Triple("Giỗ Tổ Hùng Vương", "Hung Kings' Commemoration Day", HolidayCategory.PUBLIC),
                (4 to 15) to Triple("Lễ Phật Đản", "Vesak (Buddha's Birthday)", HolidayCategory.LUNAR_TRADITIONAL),
                (5 to 5) to Triple("Tết Đoan Ngọ", "Mid-Year Festival", HolidayCategory.LUNAR_TRADITIONAL),
                (7 to 15) to Triple("Lễ Vu Lan", "Vu Lan Festival", HolidayCategory.LUNAR_TRADITIONAL),
                (8 to 15) to Triple("Tết Trung Thu", "Mid-Autumn Festival", HolidayCategory.LUNAR_TRADITIONAL),
                (12 to 23) to Triple("Ông Công Ông Táo", "Kitchen Gods' Day", HolidayCategory.LUNAR_TRADITIONAL)
            ).forEach { (md, info) ->
                val solar = VietnameseLunarCalendar.lunarToSolar(md.second, md.first, lYear, false)
                if (solar != null && solar.year == year) {
                    items += HolidayItem(solar, "VN", info.first, info.second, info.third)
                }
            }
        }
        return items.distinctBy { it.date to it.localName }.sortedBy { it.date }
    }

    private fun indiaFallback(year: Int): List<HolidayItem> = listOf(
        HolidayItem(LocalDate.of(year, 1, 26), "IN", "गणतंत्र दिवस", "Republic Day", HolidayCategory.PUBLIC),
        HolidayItem(LocalDate.of(year, 8, 15), "IN", "स्वतंत्रता दिवस", "Independence Day", HolidayCategory.PUBLIC),
        HolidayItem(LocalDate.of(year, 10, 2), "IN", "गांधी जयंती", "Gandhi Jayanti", HolidayCategory.PUBLIC),
        HolidayItem(LocalDate.of(year, 12, 25), "IN", "क्रिसमस", "Christmas Day", HolidayCategory.PUBLIC)
    )

    private fun thailandFallback(year: Int): List<HolidayItem> = listOf(
        HolidayItem(LocalDate.of(year, 1, 1), "TH", "วันขึ้นปีใหม่", "New Year's Day", HolidayCategory.PUBLIC),
        HolidayItem(LocalDate.of(year, 4, 6), "TH", "วันจักรี", "Chakri Memorial Day", HolidayCategory.PUBLIC),
        HolidayItem(LocalDate.of(year, 4, 13), "TH", "วันสงกรานต์", "Songkran Festival", HolidayCategory.PUBLIC),
        HolidayItem(LocalDate.of(year, 4, 14), "TH", "วันสงกรานต์", "Songkran Festival", HolidayCategory.PUBLIC),
        HolidayItem(LocalDate.of(year, 4, 15), "TH", "วันสงกรานต์", "Songkran Festival", HolidayCategory.PUBLIC),
        HolidayItem(LocalDate.of(year, 5, 4), "TH", "วันฉัตรมงคล", "Coronation Day", HolidayCategory.PUBLIC),
        HolidayItem(LocalDate.of(year, 7, 28), "TH", "วันเฉลิมพระชนมพรรษา", "King's Birthday", HolidayCategory.PUBLIC),
        HolidayItem(LocalDate.of(year, 8, 12), "TH", "วันแม่แห่งชาติ", "Mother's Day", HolidayCategory.PUBLIC),
        HolidayItem(LocalDate.of(year, 10, 23), "TH", "วันปิยมหาราช", "Chulalongkorn Day", HolidayCategory.PUBLIC),
        HolidayItem(LocalDate.of(year, 12, 5), "TH", "วันพ่อแห่งชาติ", "Father's Day", HolidayCategory.PUBLIC),
        HolidayItem(LocalDate.of(year, 12, 10), "TH", "วันรัฐธรรมนูญ", "Constitution Day", HolidayCategory.PUBLIC)
    )

    private fun uaeFallback(year: Int): List<HolidayItem> = listOf(
        HolidayItem(LocalDate.of(year, 1, 1), "AE", "رأس السنة الميلادية", "New Year's Day", HolidayCategory.PUBLIC),
        HolidayItem(LocalDate.of(year, 12, 2), "AE", "اليوم الوطني", "UAE National Day", HolidayCategory.PUBLIC),
        HolidayItem(LocalDate.of(year, 12, 3), "AE", "اليوم الوطني", "UAE National Day Holiday", HolidayCategory.PUBLIC)
    )

    private fun saudiFallback(year: Int): List<HolidayItem> = listOf(
        HolidayItem(LocalDate.of(year, 2, 22), "SA", "يوم التأسيس", "Founding Day", HolidayCategory.PUBLIC),
        HolidayItem(LocalDate.of(year, 9, 23), "SA", "اليوم الوطني السعودي", "Saudi National Day", HolidayCategory.PUBLIC)
    )

    private fun israelFallback(year: Int): List<HolidayItem> = listOf(
        HolidayItem(LocalDate.of(year, 5, 14), "IL", "יום העצמאות", "Independence Declaration Day", HolidayCategory.OBSERVANCE)
    )

    private fun taiwanFallback(year: Int): List<HolidayItem> = listOf(
        HolidayItem(LocalDate.of(year, 1, 1), "TW", "中華民國開國紀念日", "Founding Day", HolidayCategory.PUBLIC),
        HolidayItem(LocalDate.of(year, 2, 28), "TW", "和平紀念日", "Peace Memorial Day", HolidayCategory.PUBLIC),
        HolidayItem(LocalDate.of(year, 4, 4), "TW", "兒童節", "Children's Day", HolidayCategory.PUBLIC),
        HolidayItem(LocalDate.of(year, 10, 10), "TW", "國慶日", "National Day", HolidayCategory.PUBLIC)
    )

    /**
     * Computes Gregorian Easter Sunday for offline fallback if needed.
     */
    fun gregorianEaster(year: Int): LocalDate {
        val a = year % 19
        val b = year / 100
        val c = year % 100
        val d = b / 4
        val e = b % 4
        val f = (b + 8) / 25
        val g = (b - f + 1) / 3
        val h = (19 * a + b - d - g + 15) % 30
        val i = c / 4
        val k = c % 4
        val l = (32 + 2 * e + 2 * i - h - k) % 7
        val m = (a + 11 * h + 22 * l) / 451
        val month = (h + l - 7 * m + 114) / 31
        val day = ((h + l - 7 * m + 114) % 31) + 1
        return LocalDate.of(year, month, day)
    }
}
