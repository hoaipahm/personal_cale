package com.moc.calendar.core.i18n

import com.moc.calendar.data.settings.AppLanguage
import com.moc.calendar.domain.lunar.LunarDate
import com.moc.calendar.domain.lunar.SolarTermInfo
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

/**
 * Provides localized lunar terminology (Can Chi / GanZhi / Eto, 24 solar terms,
 * zodiac animals, moon phases, CJK numerals) and locale-appropriate date formatting
 * across all 7+ supported languages without mixing Vietnamese and Chinese naming.
 */
object LunarLocalization {

    private val STEMS_CJK = listOf("甲", "乙", "丙", "丁", "戊", "己", "庚", "辛", "壬", "癸")
    private val BRANCHES_CJK = listOf("子", "丑", "寅", "卯", "辰", "巳", "午", "未", "申", "酉", "戌", "亥")

    private val STEMS_LATIN = listOf("Jia", "Yi", "Bing", "Ding", "Wu", "Ji", "Geng", "Xin", "Ren", "Gui")
    private val BRANCHES_LATIN = listOf("Zi", "Chou", "Yin", "Mao", "Chen", "Si", "Wu", "Wei", "Shen", "You", "Xu", "Hai")

    private val ZODIAC_VI = listOf("Tý (Chuột)", "Sửu (Trâu)", "Dần (Hổ)", "Mão (Mèo)", "Thìn (Rồng)", "Tỵ (Rắn)", "Ngọ (Ngựa)", "Mùi (Dê)", "Thân (Khỉ)", "Dậu (Gà)", "Tuất (Chó)", "Hợi (Lợn)")
    private val ZODIAC_EN = listOf("Rat", "Ox", "Tiger", "Cat / Rabbit", "Dragon", "Snake", "Horse", "Goat", "Monkey", "Rooster", "Dog", "Pig")
    private val ZODIAC_FR = listOf("Rat", "Buffle", "Tigre", "Chat / Lapin", "Dragon", "Serpent", "Cheval", "Chèvre", "Singe", "Coq", "Chien", "Cochon")
    private val ZODIAC_ZH_HANS = listOf("鼠", "牛", "虎", "兔", "龙", "蛇", "马", "羊", "猴", "鸡", "狗", "猪")
    private val ZODIAC_ZH_HANT = listOf("鼠", "牛", "虎", "兔", "龍", "蛇", "馬", "羊", "猴", "雞", "狗", "豬")
    private val ZODIAC_JA = listOf("子（ねずみ）", "丑（うし）", "寅（とら）", "卯（うさぎ）", "辰（たつ）", "巳（へび）", "午（うま）", "未（ひつじ）", "申（さる）", "酉（とり）", "戌（いぬ）", "亥（いのしし）")
    private val ZODIAC_NL = listOf("Rat", "Os", "Tijger", "Kat / Konijn", "Draak", "Slang", "Paard", "Geit", "Aap", "Haan", "Hond", "Varken")
    private val ZODIAC_DE = listOf("Ratte", "Büffel", "Tiger", "Katze / Hase", "Drache", "Schlange", "Pferd", "Ziege", "Affe", "Hahn", "Hund", "Schwein")

    // Indexed 0..23 matching VietnameseLunarCalendar.SOLAR_TERMS_VI
    private val TERMS_CJK_HANS = listOf(
        "春分", "清明", "谷雨", "立夏", "小满", "芒种",
        "夏至", "小暑", "大暑", "立秋", "处暑", "白露",
        "秋分", "寒露", "霜降", "立冬", "小雪", "大雪",
        "冬至", "小寒", "大寒", "立春", "雨水", "惊蛰"
    )
    private val TERMS_CJK_HANT = listOf(
        "春分", "清明", "穀雨", "立夏", "小滿", "芒種",
        "夏至", "小暑", "大暑", "立秋", "處暑", "白露",
        "秋分", "寒露", "霜降", "立冬", "小雪", "大雪",
        "冬至", "小寒", "大寒", "立春", "雨水", "驚蟄"
    )
    private val TERMS_JA = listOf(
        "春分", "清明", "穀雨", "立夏", "小満", "芒種",
        "夏至", "小暑", "大暑", "立秋", "処暑", "白露",
        "秋分", "寒露", "霜降", "立冬", "小雪", "大雪",
        "冬至", "小寒", "大寒", "立春", "雨水", "啓蟄"
    )
    private val TERMS_FR = listOf(
        "Équinoxe de printemps", "Pure Clarté", "Pluie des grains", "Début de l'été",
        "Petite plénitude", "Barbe des épis", "Solstice d'été", "Petite chaleur",
        "Grande chaleur", "Début de l'automne", "Fin de la chaleur", "Rosée blanche",
        "Équinoxe d'automne", "Rosée froide", "Descente du givre", "Début de l'hiver",
        "Petite neige", "Grande neige", "Solstice d'hiver", "Petit froid",
        "Grand froid", "Début du printemps", "Eau de pluie", "Éveil des insectes"
    )
    private val TERMS_NL = listOf(
        "Lente-equinox", "Helder & Klaar", "Graanregen", "Begin van de zomer",
        "Volle aren", "Aarzetting", "Zomerzonnewende", "Kleine hitte",
        "Grote hitte", "Begin van de herfst", "Einde van de hitte", "Witte dauw",
        "Herfstequinox", "Koude dauw", "Eerste vorst", "Begin van de winter",
        "Lichte sneeuw", "Zware sneeuw", "Winterzonnewende", "Kleine kou",
        "Grote kou", "Begin van de lente", "Regenwater", "Ontwaken van insecten"
    )
    private val TERMS_DE = listOf(
        "Frühlings-Tagundnachtgleiche", "Klares Licht", "Kornregen", "Sommerbeginn",
        "Kleine Fülle", "Ährenbildung", "Sommersonnenwende", "Kleine Hitze",
        "Große Hitze", "Herbstbeginn", "Ende der Hitze", "Weißer Tau",
        "Herbst-Tagundnachtgleiche", "Kalter Tau", "Reiffall", "Winterbeginn",
        "Kleiner Schnee", "Großer Schnee", "Wintersonnenwende", "Kleine Kälte",
        "Große Kälte", "Frühlingsbeginn", "Regenwasser", "Erwachen der Insekten"
    )

    private val CJK_LUNAR_MONTHS_HANS = listOf("正月", "二月", "三月", "四月", "五月", "六月", "七月", "八月", "九月", "十月", "冬月", "腊月")
    private val CJK_LUNAR_MONTHS_HANT = listOf("正月", "二月", "三月", "四月", "五月", "六月", "七月", "八月", "九月", "十月", "冬月", "臘月")
    private val CJK_LUNAR_DAYS = listOf(
        "初一", "初二", "初三", "初四", "初五", "初六", "初七", "初八", "初九", "初十",
        "十一", "十二", "十三", "十四", "十五", "十六", "十七", "十八", "十九", "二十",
        "廿一", "廿二", "廿三", "廿四", "廿五", "廿六", "廿七", "廿八", "廿九", "三十"
    )
    private val CJK_NUMERALS_DIGITS = listOf("〇", "一", "二", "三", "四", "五", "六", "七", "八", "九", "十")

    fun formatDateByLanguage(date: LocalDate, lang: AppLanguage): String {
        val pattern = when (lang) {
            AppLanguage.VI, AppLanguage.FR -> "dd/MM/yyyy"
            AppLanguage.DE -> "dd.MM.yyyy"
            AppLanguage.NL_BE -> "d/MM/yyyy"
            AppLanguage.JA, AppLanguage.ZH_HANS, AppLanguage.ZH_HANT -> "yyyy年M月d日"
            AppLanguage.EN -> "d MMM yyyy"
        }
        return date.format(DateTimeFormatter.ofPattern(pattern, lang.toLocale()))
    }

    fun shortWeekdayHeader(dow: DayOfWeek, lang: AppLanguage): String = when (lang) {
        AppLanguage.VI -> when (dow) {
            DayOfWeek.MONDAY -> "T2"
            DayOfWeek.TUESDAY -> "T3"
            DayOfWeek.WEDNESDAY -> "T4"
            DayOfWeek.THURSDAY -> "T5"
            DayOfWeek.FRIDAY -> "T6"
            DayOfWeek.SATURDAY -> "T7"
            DayOfWeek.SUNDAY -> "CN"
        }
        AppLanguage.ZH_HANS, AppLanguage.ZH_HANT -> dow.getDisplayName(TextStyle.NARROW, lang.toLocale())
        AppLanguage.JA -> dow.getDisplayName(TextStyle.SHORT, lang.toLocale())
        else -> dow.getDisplayName(TextStyle.SHORT, lang.toLocale())
            .trimEnd('.')
            .uppercase(lang.toLocale())
            .take(3)
    }

    fun formatWeekdayAndMonth(date: LocalDate, lang: AppLanguage): Pair<String, String> {
        val locale = lang.toLocale()
        val weekday = date.dayOfWeek.getDisplayName(TextStyle.FULL, locale).uppercase(locale)
        val monthYear = when (lang) {
            AppLanguage.VI -> "THÁNG ${date.monthValue} · ${date.year}"
            AppLanguage.JA, AppLanguage.ZH_HANS, AppLanguage.ZH_HANT -> "${date.year}年${date.monthValue}月"
            else -> "${date.month.getDisplayName(TextStyle.SHORT, locale).uppercase(locale)} ${date.year}"
        }
        return weekday to monthYear
    }

    fun formatDayNumberForSheet(day: Int, lang: AppLanguage, useCjkNumerals: Boolean): String {
        if (!useCjkNumerals || (lang != AppLanguage.JA && lang != AppLanguage.ZH_HANS && lang != AppLanguage.ZH_HANT)) {
            return day.toString()
        }
        if (day in 1..10) return CJK_NUMERALS_DIGITS[day]
        val tens = day / 10
        val ones = day % 10
        val tensStr = if (tens == 1) "十" else "${CJK_NUMERALS_DIGITS[tens]}十"
        return if (ones == 0) tensStr else "$tensStr${CJK_NUMERALS_DIGITS[ones]}"
    }

    fun lunarShort(lunar: LunarDate, lang: AppLanguage): String {
        return when (lang) {
            AppLanguage.VI -> lunar.formatShort(true)
            AppLanguage.ZH_HANS -> {
                val leap = if (lunar.isLeapMonth) "闰" else ""
                val m = CJK_LUNAR_MONTHS_HANS.getOrElse(lunar.month - 1) { "${lunar.month}月" }
                val d = CJK_LUNAR_DAYS.getOrElse(lunar.day - 1) { "${lunar.day}" }
                "$leap$m$d"
            }
            AppLanguage.ZH_HANT -> {
                val leap = if (lunar.isLeapMonth) "閏" else ""
                val m = CJK_LUNAR_MONTHS_HANT.getOrElse(lunar.month - 1) { "${lunar.month}月" }
                val d = CJK_LUNAR_DAYS.getOrElse(lunar.day - 1) { "${lunar.day}" }
                "$leap$m$d"
            }
            AppLanguage.JA -> {
                val leap = if (lunar.isLeapMonth) "閏" else ""
                "$leap${lunar.month}月${lunar.day}日"
            }
            else -> lunar.formatShort(false)
        }
    }

    fun lunarFullAnnouncement(lunar: LunarDate, lang: AppLanguage): String {
        val yearLabel = yearCanChi(lunar.year, lang)
        val dayLabel = dayCanChi(lunar.julianDay, lang)
        return when (lang) {
            AppLanguage.VI -> "${lunar.formatFull(true)} ($dayLabel)"
            AppLanguage.ZH_HANS -> "${lunarShort(lunar, lang)} · ${yearLabel}年 ${dayLabel}日"
            AppLanguage.ZH_HANT -> "${lunarShort(lunar, lang)} · ${yearLabel}年 ${dayLabel}日"
            AppLanguage.JA -> "旧暦 ${lunarShort(lunar, lang)}（${yearLabel}）"
            AppLanguage.FR -> "Jour lunaire ${lunar.day}/${lunar.month}${if (lunar.isLeapMonth) " (bissextile)" else ""} · $yearLabel"
            AppLanguage.NL_BE -> "Maankalenderdag ${lunar.day}/${lunar.month}${if (lunar.isLeapMonth) " (schrikkel)" else ""} · $yearLabel"
            AppLanguage.DE -> "Mondtag ${lunar.day}.${lunar.month}.${if (lunar.isLeapMonth) " (Schaltmonat)" else ""} · $yearLabel"
            AppLanguage.EN -> "Day ${lunar.day} of lunar month ${lunar.month}${if (lunar.isLeapMonth) " (leap)" else ""} · $yearLabel"
        }
    }

    fun dayCanChi(julianDay: Int, lang: AppLanguage): String {
        val canIdx = (julianDay + 9).mod(10)
        val chiIdx = (julianDay + 1).mod(12)
        return when (lang) {
            AppLanguage.VI -> "${LunarDate.CAN[canIdx]} ${LunarDate.CHI[chiIdx]}"
            AppLanguage.ZH_HANS, AppLanguage.ZH_HANT, AppLanguage.JA -> "${STEMS_CJK[canIdx]}${BRANCHES_CJK[chiIdx]}"
            else -> "${STEMS_LATIN[canIdx]}-${BRANCHES_LATIN[chiIdx]}"
        }
    }

    fun yearCanChi(lunarYear: Int, lang: AppLanguage): String {
        val canIdx = (lunarYear + 6).mod(10)
        val chiIdx = (lunarYear + 8).mod(12)
        return when (lang) {
            AppLanguage.VI -> "${LunarDate.CAN[canIdx]} ${LunarDate.CHI[chiIdx]}"
            AppLanguage.ZH_HANS, AppLanguage.ZH_HANT, AppLanguage.JA -> "${STEMS_CJK[canIdx]}${BRANCHES_CJK[chiIdx]}"
            else -> "${STEMS_LATIN[canIdx]}-${BRANCHES_LATIN[chiIdx]}"
        }
    }

    fun zodiacAnimal(lunarYear: Int, lang: AppLanguage): String {
        val chiIdx = (lunarYear + 8).mod(12)
        return when (lang) {
            AppLanguage.VI -> ZODIAC_VI[chiIdx]
            AppLanguage.EN -> ZODIAC_EN[chiIdx]
            AppLanguage.FR -> ZODIAC_FR[chiIdx]
            AppLanguage.ZH_HANS -> ZODIAC_ZH_HANS[chiIdx]
            AppLanguage.ZH_HANT -> ZODIAC_ZH_HANT[chiIdx]
            AppLanguage.JA -> ZODIAC_JA[chiIdx]
            AppLanguage.NL_BE -> ZODIAC_NL[chiIdx]
            AppLanguage.DE -> ZODIAC_DE[chiIdx]
        }
    }

    fun solarTermName(term: SolarTermInfo, lang: AppLanguage): String {
        val idx = term.index.mod(24)
        return when (lang) {
            AppLanguage.VI -> term.nameVi
            AppLanguage.EN -> term.nameEn
            AppLanguage.FR -> TERMS_FR[idx]
            AppLanguage.ZH_HANS -> TERMS_CJK_HANS[idx]
            AppLanguage.ZH_HANT -> TERMS_CJK_HANT[idx]
            AppLanguage.JA -> TERMS_JA[idx]
            AppLanguage.NL_BE -> TERMS_NL[idx]
            AppLanguage.DE -> TERMS_DE[idx]
        }
    }

    fun moonPhaseIndex(lunarDay: Int): Int = when (lunarDay) {
        1, 29, 30 -> 0 // New Moon
        in 2..6 -> 1   // Waxing Crescent
        7, 8 -> 2      // First Quarter
        in 9..13 -> 3  // Waxing Gibbous
        14, 15, 16 -> 4 // Full Moon
        in 17..21 -> 5 // Waning Gibbous
        22, 23 -> 6    // Last Quarter
        else -> 7      // Waning Crescent
    }
}
