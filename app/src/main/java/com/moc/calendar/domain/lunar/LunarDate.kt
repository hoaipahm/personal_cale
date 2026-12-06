package com.moc.calendar.domain.lunar

import java.time.LocalDate

data class LunarDate(
    val day: Int,
    val month: Int,
    val year: Int,
    val isLeapMonth: Boolean,
    val julianDay: Int
) {
    val yearCanChiVi: String
        get() = "${CAN[(year + 6).mod(10)]} ${CHI[(year + 8).mod(12)]}"

    val monthCanChiVi: String
        get() = "${CAN[(year * 12 + month + 3).mod(10)]} ${CHI[(month + 1).mod(12)]}"

    val dayCanChiVi: String
        get() = "${CAN[(julianDay + 9).mod(10)]} ${CHI[(julianDay + 1).mod(12)]}"

    val yearZodiacEn: String
        get() = ZODIAC_EN[(year + 8).mod(12)]

    val yearZodiacVi: String
        get() = CHI[(year + 8).mod(12)]

    fun formatShort(vi: Boolean): String {
        val leapSuffix = if (isLeapMonth) (if (vi) " (N)" else " (L)") else ""
        return "$day/$month$leapSuffix"
    }

    fun formatFull(vi: Boolean): String {
        val leapLabel = if (isLeapMonth) (if (vi) " nhuận" else " Leap") else ""
        return if (vi) {
            "Mùng $day tháng $month$leapLabel năm $yearCanChiVi"
                .replace("Mùng $day", if (day <= 10) "Mùng $day" else "Ngày $day")
        } else {
            "Lunar $day/$month$leapLabel ($yearCanChiVi)"
        }
    }

    companion object {
        val CAN = listOf(
            "Giáp", "Ất", "Bính", "Đinh", "Mậu",
            "Kỷ", "Canh", "Tân", "Nhâm", "Quý"
        )
        val CHI = listOf(
            "Tý", "Sửu", "Dần", "Mão", "Thìn", "Tỵ",
            "Ngọ", "Mùi", "Thân", "Dậu", "Tuất", "Hợi"
        )
        val ZODIAC_EN = listOf(
            "Rat", "Ox", "Tiger", "Cat", "Dragon", "Snake",
            "Horse", "Goat", "Monkey", "Rooster", "Dog", "Pig"
        )
    }
}

data class SolarTermInfo(
    val index: Int,
    val nameVi: String,
    val nameEn: String
)

data class LunarFestival(
    val nameVi: String,
    val nameEn: String,
    val isMajor: Boolean
)

fun lunarToSolarYearBoundarySafe(
    lunarDay: Int,
    lunarMonth: Int,
    lunarYear: Int,
    preferLeap: Boolean
): LocalDate {
    // Try exact lunar date first; if month has 29 days and event is day 30, clamp to 29.
    val exact = VietnameseLunarCalendar.lunarToSolar(
        lunarDay = lunarDay,
        lunarMonth = lunarMonth,
        lunarYear = lunarYear,
        isLeapMonth = preferLeap
    )
    if (exact != null) {
        val verify = VietnameseLunarCalendar.solarToLunar(exact)
        if (verify.day == lunarDay && verify.month == lunarMonth) {
            return exact
        }
    }
    val fallbackNonLeap = VietnameseLunarCalendar.lunarToSolar(
        lunarDay = lunarDay,
        lunarMonth = lunarMonth,
        lunarYear = lunarYear,
        isLeapMonth = false
    )
    if (fallbackNonLeap != null) {
        val verify = VietnameseLunarCalendar.solarToLunar(fallbackNonLeap)
        if (verify.month == lunarMonth) return fallbackNonLeap
    }
    // Clamp day 30 -> 29 for hollow lunar months
    return VietnameseLunarCalendar.lunarToSolar(
        lunarDay = (lunarDay - 1).coerceAtLeast(1),
        lunarMonth = lunarMonth,
        lunarYear = lunarYear,
        isLeapMonth = false
    ) ?: LocalDate.of(lunarYear, 1, 1)
}
