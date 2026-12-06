package com.moc.calendar.domain.lunar

import java.time.LocalDate
import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.sin

/**
 * Vietnamese Lunar Calendar engine based on Ho Ngoc Duc's astronomical algorithm
 * anchored at UTC+7 (Hanoi standard time) for years 1900-2100+.
 */
object VietnameseLunarCalendar {

    const val VIETNAM_TIMEZONE_HOURS = 7.0
    private const val SYNODIC_MONTH = 29.530588853
    private const val JD_EPOCH_1900 = 2415021.076998695

    private val SOLAR_TERMS_VI = listOf(
        "Xuân Phân", "Thanh Minh", "Cốc Vũ", "Lập Hạ", "Tiểu Mãn", "Mang Chủng",
        "Hạ Chí", "Tiểu Thử", "Đại Thử", "Lập Thu", "Xử Thử", "Bạch Lộ",
        "Thu Phân", "Hàn Lộ", "Sương Giáng", "Lập Đông", "Tiểu Tuyết", "Đại Tuyết",
        "Đông Chí", "Tiểu Hàn", "Đại Hàn", "Lập Xuân", "Vũ Thủy", "Kinh Trập"
    )

    private val SOLAR_TERMS_EN = listOf(
        "Vernal Equinox", "Clear & Bright", "Grain Rain", "Start of Summer",
        "Grain Buds", "Grain in Ear", "Summer Solstice", "Minor Heat",
        "Major Heat", "Start of Autumn", "End of Heat", "White Dew",
        "Autumn Equinox", "Cold Dew", "Frost's Descent", "Start of Winter",
        "Minor Snow", "Major Snow", "Winter Solstice", "Minor Cold",
        "Major Cold", "Start of Spring", "Rain Water", "Awakening of Insects"
    )

    fun jdFromDate(dd: Int, mm: Int, yy: Int): Int {
        val a = (14 - mm) / 12
        val y = yy + 4800 - a
        val m = mm + 12 * a - 3
        var jd = dd + (153 * m + 2) / 5 + 365 * y + y / 4 - y / 100 + y / 400 - 32045
        if (jd < 2299161) {
            jd = dd + (153 * m + 2) / 5 + 365 * y + y / 4 - 32083
        }
        return jd
    }

    fun jdToDate(jd: Int): LocalDate {
        val a: Int
        val b: Int
        val c: Int
        if (jd > 2299160) {
            a = jd + 32044
            b = (4 * a + 3) / 146097
            c = a - (b * 146097) / 4
        } else {
            b = 0
            c = jd + 32082
        }
        val d = (4 * c + 3) / 1461
        val e = c - (1461 * d) / 4
        val m = (5 * e + 2) / 153
        val day = e - (153 * m + 2) / 5 + 1
        val month = m + 3 - 12 * (m / 10)
        val year = b * 100 + d - 4800 + (m / 10)
        return LocalDate.of(year, month, day)
    }

    private fun newMoon(k: Int): Double {
        val t = k / 1236.85
        val t2 = t * t
        val t3 = t2 * t
        val dr = PI / 180.0
        var jd1 = 2415020.75933 + SYNODIC_MONTH * k + 0.0001178 * t2 - 0.000000155 * t3
        jd1 += 0.00033 * sin((166.56 + 132.87 * t - 0.009173 * t2) * dr)
        val m = 359.2242 + 29.10535608 * k - 0.0000333 * t2 - 0.00000347 * t3
        val mpr = 306.0253 + 385.81691806 * k + 0.0107306 * t2 + 0.00001236 * t3
        val f = 21.2964 + 390.67050646 * k - 0.0016528 * t2 - 0.00000239 * t3
        var c1 = (0.1734 - 0.000393 * t) * sin(m * dr) + 0.0021 * sin(2 * dr * m)
        c1 = c1 - 0.4068 * sin(mpr * dr) + 0.0161 * sin(dr * 2 * mpr)
        c1 -= 0.0004 * sin(dr * 3 * mpr)
        c1 = c1 + 0.0104 * sin(dr * 2 * f) - 0.0051 * sin(dr * (m + mpr))
        c1 = c1 - 0.0074 * sin(dr * (m - mpr)) + 0.0004 * sin(dr * (2 * f + m))
        c1 = c1 - 0.0004 * sin(dr * (2 * f - m)) - 0.0006 * sin(dr * (2 * f + mpr))
        c1 = c1 + 0.0010 * sin(dr * (2 * f - mpr)) + 0.0005 * sin(dr * (2 * mpr + m))
        val deltaT = when {
            t < -11 -> 0.001 + 0.000839 * t + 0.0002261 * t2 - 0.00000845 * t3 - 0.000000081 * t * t3
            else -> -0.000278 + 0.000265 * t + 0.000262 * t2
        }
        return jd1 + c1 - deltaT
    }

    fun getNewMoonDay(k: Int, timeZone: Double = VIETNAM_TIMEZONE_HOURS): Int {
        return floor(newMoon(k) + 0.5 + timeZone / 24.0).toInt()
    }

    private fun sunLongitudeRadians(jdn: Double): Double {
        val t = (jdn - 2451545.0) / 36525.0
        val t2 = t * t
        val dr = PI / 180.0
        val m = 357.52910 + 35999.05030 * t - 0.0001559 * t2 - 0.00000048 * t * t2
        val l0 = 280.46645 + 36000.76983 * t + 0.0003032 * t2
        var dl = (1.914600 - 0.004817 * t - 0.000014 * t2) * sin(dr * m)
        dl += (0.019993 - 0.000101 * t) * sin(dr * 2 * m) + 0.000290 * sin(dr * 3 * m)
        var l = (l0 + dl) * dr
        l -= PI * 2 * floor(l / (PI * 2))
        return l
    }

    fun getSunLongitude(dayNumber: Int, timeZone: Double = VIETNAM_TIMEZONE_HOURS): Int {
        return floor(sunLongitudeRadians(dayNumber - 0.5 - timeZone / 24.0) / PI * 6).toInt()
    }

    fun getSolarTerm(date: LocalDate, timeZone: Double = VIETNAM_TIMEZONE_HOURS): SolarTermInfo {
        val jd = jdFromDate(date.dayOfMonth, date.monthValue, date.year)
        val idx = floor(sunLongitudeRadians(jd - 0.5 - timeZone / 24.0) / PI * 12).toInt().mod(24)
        return SolarTermInfo(idx, SOLAR_TERMS_VI[idx], SOLAR_TERMS_EN[idx])
    }

    fun getLunarMonth11(yy: Int, timeZone: Double = VIETNAM_TIMEZONE_HOURS): Int {
        val off = jdFromDate(31, 12, yy) - 2415021
        val k = floor(off / SYNODIC_MONTH).toInt()
        var nm = getNewMoonDay(k, timeZone)
        val sunLong = getSunLongitude(nm, timeZone)
        if (sunLong >= 9) {
            nm = getNewMoonDay(k - 1, timeZone)
        }
        return nm
    }

    fun getLeapMonthOffset(a11: Int, timeZone: Double = VIETNAM_TIMEZONE_HOURS): Int {
        val k = floor((a11 - JD_EPOCH_1900) / SYNODIC_MONTH + 0.5).toInt()
        var last: Int
        var i = 1
        var arc = getSunLongitude(getNewMoonDay(k + i, timeZone), timeZone)
        do {
            last = arc
            i++
            arc = getSunLongitude(getNewMoonDay(k + i, timeZone), timeZone)
        } while (arc != last && i < 14)
        return i - 1
    }

    fun solarToLunar(
        date: LocalDate,
        timeZone: Double = VIETNAM_TIMEZONE_HOURS
    ): LunarDate {
        val dd = date.dayOfMonth
        val mm = date.monthValue
        val yy = date.year
        val dayNumber = jdFromDate(dd, mm, yy)
        val k = floor((dayNumber - JD_EPOCH_1900) / SYNODIC_MONTH).toInt()
        var monthStart = getNewMoonDay(k + 1, timeZone)
        if (monthStart > dayNumber) {
            monthStart = getNewMoonDay(k, timeZone)
        }
        var a11 = getLunarMonth11(yy, timeZone)
        var b11 = a11
        var lunarYear: Int
        if (a11 >= monthStart) {
            lunarYear = yy
            a11 = getLunarMonth11(yy - 1, timeZone)
        } else {
            lunarYear = yy + 1
            b11 = getLunarMonth11(yy + 1, timeZone)
        }
        val lunarDay = dayNumber - monthStart + 1
        val diff = floor((monthStart - a11) / 29.0).toInt()
        var lunarLeap = false
        var lunarMonth = diff + 11
        if (b11 - a11 > 365) {
            val leapMonthDiff = getLeapMonthOffset(a11, timeZone)
            if (diff >= leapMonthDiff) {
                lunarMonth = diff + 10
                if (diff == leapMonthDiff) {
                    lunarLeap = true
                }
            }
        }
        if (lunarMonth > 12) {
            lunarMonth -= 12
        }
        if (lunarMonth >= 11 && diff < 4) {
            lunarYear -= 1
        }
        return LunarDate(
            day = lunarDay,
            month = lunarMonth,
            year = lunarYear,
            isLeapMonth = lunarLeap,
            julianDay = dayNumber
        )
    }

    fun lunarToSolar(
        lunarDay: Int,
        lunarMonth: Int,
        lunarYear: Int,
        isLeapMonth: Boolean,
        timeZone: Double = VIETNAM_TIMEZONE_HOURS
    ): LocalDate? {
        if (lunarDay !in 1..30 || lunarMonth !in 1..12) return null
        val a11: Int
        val b11: Int
        if (lunarMonth < 11) {
            a11 = getLunarMonth11(lunarYear - 1, timeZone)
            b11 = getLunarMonth11(lunarYear, timeZone)
        } else {
            a11 = getLunarMonth11(lunarYear, timeZone)
            b11 = getLunarMonth11(lunarYear + 1, timeZone)
        }
        val k = floor(0.5 + (a11 - JD_EPOCH_1900) / SYNODIC_MONTH).toInt()
        var off = lunarMonth - 11
        if (off < 0) off += 12
        if (b11 - a11 > 365) {
            val leapOff = getLeapMonthOffset(a11, timeZone)
            var leapMonth = leapOff - 2
            if (leapMonth < 0) leapMonth += 12
            if (isLeapMonth && lunarMonth != leapMonth) {
                return null
            } else if (isLeapMonth || off >= leapOff) {
                off += 1
            }
        } else if (isLeapMonth) {
            return null
        }
        val monthStart = getNewMoonDay(k + off, timeZone)
        return jdToDate(monthStart + lunarDay - 1)
    }

    fun getLunarFestival(lunar: LunarDate): LunarFestival? {
        if (lunar.isLeapMonth) return null
        return when (lunar.month to lunar.day) {
            1 to 1 -> LunarFestival("Mùng 1 Tết Nguyên Đán", "Vietnamese Lunar New Year (Day 1)", true)
            1 to 2 -> LunarFestival("Mùng 2 Tết Nguyên Đán", "Vietnamese Lunar New Year (Day 2)", true)
            1 to 3 -> LunarFestival("Mùng 3 Tết Nguyên Đán", "Vietnamese Lunar New Year (Day 3)", true)
            1 to 15 -> LunarFestival("Rằm Tháng Giêng (Tết Nguyên Tiêu)", "First Full Moon Festival", true)
            3 to 3 -> LunarFestival("Tết Hàn Thực", "Cold Food Festival", false)
            3 to 10 -> LunarFestival("Giỗ Tổ Hùng Vương", "Hung Kings' Commemoration Day", true)
            4 to 15 -> LunarFestival("Lễ Phật Đản", "Vesak (Buddha's Birthday)", true)
            5 to 5 -> LunarFestival("Tết Đoan Ngọ", "Duanwu / Mid-Year Festival", false)
            7 to 15 -> LunarFestival("Lễ Vu Lan (Rằm Tháng 7)", "Vu Lan / Ghost Festival", true)
            8 to 15 -> LunarFestival("Tết Trung Thu", "Mid-Autumn Festival", true)
            10 to 10 -> LunarFestival("Tết Thường Tân", "Double Tenth Rice Festival", false)
            12 to 23 -> LunarFestival("Ông Công Ông Táo", "Kitchen Gods' Day", false)
            12 to 30 -> LunarFestival("Tất Niên", "Lunar New Year's Eve", true)
            else -> null
        }
    }

    /**
     * Computes Vietnamese Lunar New Year's Eve accurately even when month 12 has 29 days.
     */
    fun isLunarNewYearsEve(date: LocalDate): Boolean {
        val todayLunar = solarToLunar(date)
        val tomorrowLunar = solarToLunar(date.plusDays(1))
        return tomorrowLunar.month == 1 && tomorrowLunar.day == 1 && !tomorrowLunar.isLeapMonth &&
            todayLunar.month == 12
    }
}
