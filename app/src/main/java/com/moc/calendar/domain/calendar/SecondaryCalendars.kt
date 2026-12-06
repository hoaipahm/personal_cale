package com.moc.calendar.domain.calendar

import com.moc.calendar.data.settings.AppLanguage
import com.moc.calendar.domain.lunar.VietnameseLunarCalendar
import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.chrono.JapaneseDate
import java.time.chrono.ThaiBuddhistDate
import java.time.temporal.ChronoField
import kotlin.math.floor

enum class SecondaryCalendarSystem {
    NONE,
    HIJRI,
    HEBREW,
    CHINESE_UTC8,
    JAPANESE_ERA,
    THAI_BUDDHIST;

    companion object {
        fun suggestedForCountry(countryCode: String): SecondaryCalendarSystem = when (countryCode.uppercase()) {
            "SA", "AE", "EG", "ID", "MY", "TR", "PK", "BD", "MA", "DZ", "IQ", "JO", "QA", "KW", "OM", "BH" -> HIJRI
            "IL" -> HEBREW
            "CN", "TW", "HK", "MO", "SG" -> CHINESE_UTC8
            "JP" -> JAPANESE_ERA
            "TH", "KH", "LA" -> THAI_BUDDHIST
            else -> NONE
        }
    }
}

/**
 * Pure Kotlin offline converters for Hijri, Hebrew, Chinese UTC+8, Japanese Era,
 * Thai Buddhist Era, and optional Vietnamese auspicious days / zodiac hours (Hoang Dao).
 */
object SecondaryCalendars {

    private val HIJRI_MONTHS = listOf(
        "Muharram", "Safar", "Rabi' I", "Rabi' II", "Jumada I", "Jumada II",
        "Rajab", "Sha'ban", "Ramadan", "Shawwal", "Dhu al-Qi'dah", "Dhu al-Hijjah"
    )

    private val HEBREW_MONTHS_NORMAL = listOf(
        "Nisan", "Iyyar", "Sivan", "Tammuz", "Av", "Elul",
        "Tishrei", "Cheshvan", "Kislev", "Tevet", "Shevat", "Adar"
    )

    fun formatSecondaryDate(date: LocalDate, system: SecondaryCalendarSystem, lang: AppLanguage): String? {
        if (system == SecondaryCalendarSystem.NONE) return null
        return when (system) {
            SecondaryCalendarSystem.HIJRI -> formatHijri(date)
            SecondaryCalendarSystem.HEBREW -> formatHebrew(date)
            SecondaryCalendarSystem.CHINESE_UTC8 -> {
                val cnLunar = VietnameseLunarCalendar.solarToLunar(date, timeZone = 8.0)
                val leap = if (cnLunar.isLeapMonth) "*" else ""
                "CN UTC+8: ${cnLunar.day}/$leap${cnLunar.month}/${cnLunar.year}"
            }
            SecondaryCalendarSystem.JAPANESE_ERA -> formatJapaneseEra(date, lang)
            SecondaryCalendarSystem.THAI_BUDDHIST -> formatThaiBuddhist(date)
            SecondaryCalendarSystem.NONE -> null
        }
    }

    fun toHijriTriple(date: LocalDate): Triple<Int, Int, Int> {
        val h = HijrahDate.from(date)
        return Triple(
            h.get(ChronoField.YEAR_OF_ERA),
            h.get(ChronoField.MONTH_OF_YEAR),
            h.get(ChronoField.DAY_OF_MONTH)
        )
    }

    fun formatHijri(date: LocalDate): String {
        val (y, m, d) = toHijriTriple(date)
        val mName = HIJRI_MONTHS.getOrElse(m - 1) { "M$m" }
        return "$d $mName $y AH"
    }

    fun formatJapaneseEra(date: LocalDate, lang: AppLanguage): String {
        val jp = JapaneseDate.from(date)
        val eraYear = jp.get(ChronoField.YEAR_OF_ERA)
        val era = jp.era.toString()
        val eraDisplay = when {
            era.contains("Reiwa", true) -> if (lang == AppLanguage.JA) "令和" else "Reiwa"
            era.contains("Heisei", true) -> if (lang == AppLanguage.JA) "平成" else "Heisei"
            era.contains("Showa", true) -> if (lang == AppLanguage.JA) "昭和" else "Shōwa"
            era.contains("Taisho", true) -> if (lang == AppLanguage.JA) "大正" else "Taishō"
            else -> era
        }
        return if (lang == AppLanguage.JA) {
            val yText = if (eraYear == 1) "元" else eraYear.toString()
            "$eraDisplay${yText}年${date.monthValue}月${date.dayOfMonth}日"
        } else {
            "$eraDisplay $eraYear · ${date.monthValue}/${date.dayOfMonth}"
        }
    }

    fun formatThaiBuddhist(date: LocalDate): String {
        val tb = ThaiBuddhistDate.from(date)
        val beYear = tb.get(ChronoField.YEAR_OF_ERA)
        return "พ.ศ. $beYear (${date.dayOfMonth}/${date.monthValue})"
    }

    /**
     * Exact astronomical-free arithmetic Hebrew calendar conversion (Dershowitz & Reingold).
     */
    fun formatHebrew(date: LocalDate): String {
        val jd = VietnameseLunarCalendar.jdFromDate(date.dayOfMonth, date.monthValue, date.year)
        val (hy, hm, hd) = jdToHebrew(jd)
        val isLeap = isHebrewLeapYear(hy)
        val monthName = when {
            hm < 7 -> HEBREW_MONTHS_NORMAL[hm - 1]
            hm == 7 -> "Tishrei"
            hm == 8 -> "Cheshvan"
            hm == 9 -> "Kislev"
            hm == 10 -> "Tevet"
            hm == 11 -> "Shevat"
            hm == 12 && isLeap -> "Adar I"
            hm == 12 -> "Adar"
            hm == 13 -> "Adar II"
            else -> "M$hm"
        }
        return "$hd $monthName $hy"
    }

    private fun isHebrewLeapYear(year: Int): Boolean = ((7 * year + 1).mod(19)) < 7

    private fun hebrewYearMonths(year: Int): Int = if (isHebrewLeapYear(year)) 13 else 12

    private fun hebrewCalendarElapsedDays(year: Int): Int {
        val monthsElapsed = floor((235 * year - 234) / 19.0).toInt()
        val partsElapsed = 12084 + 13753 * monthsElapsed
        var day = monthsElapsed * 29 + floor(partsElapsed / 25920.0).toInt()
        if ((3 * (day + 1)).mod(7) < 3) day += 1
        return day
    }

    private fun hebrewNewYearDelay(year: Int): Int {
        val ny0 = hebrewCalendarElapsedDays(year - 1)
        val ny1 = hebrewCalendarElapsedDays(year)
        val ny2 = hebrewCalendarElapsedDays(year + 1)
        return when {
            ny2 - ny1 == 356 -> 2
            ny1 - ny0 == 382 -> 1
            else -> 0
        }
    }

    private fun hebrewYearDays(year: Int): Int =
        (hebrewNewYearJd(year + 1) - hebrewNewYearJd(year))

    private fun hebrewNewYearJd(year: Int): Int =
        347997 + hebrewCalendarElapsedDays(year) + hebrewNewYearDelay(year)

    private fun lastDayOfHebrewMonth(month: Int, year: Int): Int {
        val yearLen = hebrewYearDays(year)
        val longCheshvan = yearLen.mod(10) == 5
        val shortKislev = yearLen.mod(10) == 3
        return when {
            month in listOf(2, 4, 6, 10, 13) -> 29
            month == 12 && !isHebrewLeapYear(year) -> 29
            month == 8 && !longCheshvan -> 29
            month == 9 && shortKislev -> 29
            else -> 30
        }
    }

    private fun jdToHebrew(jd: Int): Triple<Int, Int, Int> {
        val approx = floor((jd - 347997) / 365.2468).toInt() + 1
        var year = approx
        while (hebrewNewYearJd(year + 1) <= jd) year++
        while (hebrewNewYearJd(year) > jd) year--
        var month = if (jd < hebrewMonthStartJd(1, year)) 7 else 1
        while (jd > hebrewMonthStartJd(month, year) + lastDayOfHebrewMonth(month, year) - 1) {
            month++
        }
        val day = jd - hebrewMonthStartJd(month, year) + 1
        return Triple(year, month, day)
    }

    private fun hebrewMonthStartJd(month: Int, year: Int): Int {
        var total = hebrewNewYearJd(year)
        if (month < 7) {
            for (m in 7..hebrewYearMonths(year)) total += lastDayOfHebrewMonth(m, year)
            for (m in 1 until month) total += lastDayOfHebrewMonth(m, year)
        } else {
            for (m in 7 until month) total += lastDayOfHebrewMonth(m, year)
        }
        return total
    }

    /**
     * Traditional Vietnamese Hoang Dao (auspicious day & zodiac hours) calculator.
     */
    fun isHoangDaoDay(lunarMonth: Int, dayChiIndex: Int): Boolean {
        val goodMap = mapOf(
            1 to setOf(0, 1, 4, 5, 7, 10),
            2 to setOf(2, 3, 6, 7, 9, 0),
            3 to setOf(4, 5, 8, 9, 11, 2),
            4 to setOf(6, 7, 10, 11, 1, 4),
            5 to setOf(8, 9, 0, 1, 3, 6),
            6 to setOf(10, 11, 2, 3, 5, 8)
        )
        val key = ((lunarMonth - 1) % 6) + 1
        return dayChiIndex.mod(12) in (goodMap[key] ?: emptySet())
    }

    fun getHoangDaoHours(dayChiIndex: Int): List<String> {
        val chiNames = listOf("Tý (23-1h)", "Sửu (1-3h)", "Dần (3-5h)", "Mão (5-7h)", "Thìn (7-9h)", "Tỵ (9-11h)", "Ngọ (11-13h)", "Mùi (13-15h)", "Thân (15-17h)", "Dậu (17-19h)", "Tuất (19-21h)", "Hợi (21-23h)")
        val offsets = when (dayChiIndex.mod(6)) {
            0 -> listOf(0, 1, 3, 6, 8, 9)   // Ty, Ngo
            1 -> listOf(2, 3, 5, 8, 10, 11) // Suu, Mui
            2 -> listOf(0, 1, 4, 5, 7, 10)  // Dan, Than
            3 -> listOf(0, 2, 3, 6, 7, 9)   // Mao, Dau
            4 -> listOf(2, 4, 5, 8, 9, 11)  // Thin, Tuat
            else -> listOf(1, 4, 6, 7, 10, 11) // Ty, Hoi
        }
        return offsets.map { chiNames[it] }
    }
}
