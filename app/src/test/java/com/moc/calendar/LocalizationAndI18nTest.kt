package com.moc.calendar

import com.moc.calendar.core.i18n.LunarLocalization
import com.moc.calendar.data.settings.AppLanguage
import com.moc.calendar.domain.lunar.VietnameseLunarCalendar
import com.moc.calendar.domain.world.CountryCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.util.Locale

class LocalizationAndI18nTest {

    @Test
    fun allSevenLanguagesMapFromTagsAndSystemLocales() {
        assertEquals(AppLanguage.VI, AppLanguage.fromSystemLocale(Locale.forLanguageTag("vi-VN")))
        assertEquals(AppLanguage.EN, AppLanguage.fromSystemLocale(Locale.US))
        assertEquals(AppLanguage.FR, AppLanguage.fromSystemLocale(Locale.FRANCE))
        assertEquals(AppLanguage.ZH_HANS, AppLanguage.fromSystemLocale(Locale.SIMPLIFIED_CHINESE))
        assertEquals(AppLanguage.ZH_HANT, AppLanguage.fromSystemLocale(Locale.TRADITIONAL_CHINESE))
        assertEquals(AppLanguage.JA, AppLanguage.fromSystemLocale(Locale.JAPAN))
        assertEquals(AppLanguage.NL_BE, AppLanguage.fromSystemLocale(Locale.forLanguageTag("nl-BE")))
        assertEquals(AppLanguage.DE, AppLanguage.fromSystemLocale(Locale.GERMANY))
        // Unsupported language falls back to English
        assertEquals(AppLanguage.EN, AppLanguage.fromSystemLocale(Locale.forLanguageTag("es-ES")))
    }

    @Test
    fun dateFormattingFollowsEachLocaleConvention() {
        val date = LocalDate.of(2026, 11, 5)
        assertEquals("05/11/2026", LunarLocalization.formatDateByLanguage(date, AppLanguage.VI))
        assertEquals("05/11/2026", LunarLocalization.formatDateByLanguage(date, AppLanguage.FR))
        assertEquals("05.11.2026", LunarLocalization.formatDateByLanguage(date, AppLanguage.DE))
        assertEquals("5/11/2026", LunarLocalization.formatDateByLanguage(date, AppLanguage.NL_BE))
        assertEquals("2026年11月5日", LunarLocalization.formatDateByLanguage(date, AppLanguage.JA))
        assertEquals("2026年11月5日", LunarLocalization.formatDateByLanguage(date, AppLanguage.ZH_HANS))
    }

    @Test
    fun lunarLabelsAreDistinctAndCompleteInAllLanguages() {
        val date = LocalDate.of(2026, 2, 17) // Tet 2026: Lunar 1/1/2026 Binh Ngo
        val lunar = VietnameseLunarCalendar.solarToLunar(date)
        val term = VietnameseLunarCalendar.getSolarTerm(date)

        for (lang in AppLanguage.entries) {
            val short = LunarLocalization.lunarShort(lunar, lang)
            val full = LunarLocalization.lunarFullAnnouncement(lunar, lang)
            val termName = LunarLocalization.solarTermName(term, lang)
            val zodiac = LunarLocalization.zodiacAnimal(lunar.year, lang)
            assertTrue("Empty short lunar for $lang", short.isNotBlank())
            assertTrue("Empty full lunar for $lang", full.isNotBlank())
            assertTrue("Empty solar term for $lang", termName.isNotBlank())
            assertTrue("Empty zodiac for $lang", zodiac.isNotBlank())
        }

        // Verify Vietnamese vs Chinese terminology stay separate
        assertEquals("1/1", LunarLocalization.lunarShort(lunar, AppLanguage.VI))
        assertEquals("正月初一", LunarLocalization.lunarShort(lunar, AppLanguage.ZH_HANS))
        assertEquals("1月1日", LunarLocalization.lunarShort(lunar, AppLanguage.JA))
        assertFalse(LunarLocalization.lunarFullAnnouncement(lunar, AppLanguage.NL_BE).startsWith("Maandag"))
    }

    @Test
    fun cjkDayNumeralsFormatCorrectlyWhenEnabled() {
        assertEquals("一", LunarLocalization.formatDayNumberForSheet(1, AppLanguage.JA, true))
        assertEquals("十", LunarLocalization.formatDayNumberForSheet(10, AppLanguage.ZH_HANS, true))
        assertEquals("十五", LunarLocalization.formatDayNumberForSheet(15, AppLanguage.ZH_HANS, true))
        assertEquals("二十四", LunarLocalization.formatDayNumberForSheet(24, AppLanguage.JA, true))
        assertEquals("三十一", LunarLocalization.formatDayNumberForSheet(31, AppLanguage.ZH_HANT, true))
        // Latin languages always stay Arabic digits
        assertEquals("24", LunarLocalization.formatDayNumberForSheet(24, AppLanguage.VI, true))
        assertEquals("24", LunarLocalization.formatDayNumberForSheet(24, AppLanguage.JA, false))
    }

    @Test
    fun countryDisplayNamesRenderAcrossAllLanguages() {
        val jp = CountryCatalog.findByCode("JP")
        val vn = CountryCatalog.findByCode("VN")
        for (lang in AppLanguage.entries) {
            assertTrue(jp.displayName(lang).isNotBlank())
            assertTrue(vn.displayName(lang).isNotBlank())
        }
        assertEquals("Nhật Bản", jp.displayName(AppLanguage.VI))
        assertEquals("Japan", jp.displayName(AppLanguage.EN))
    }

    @Test
    fun shortWeekdayHeadersAvoidAmbiguousTruncation() {
        val viHeaders = java.time.DayOfWeek.entries.map {
            LunarLocalization.shortWeekdayHeader(it, AppLanguage.VI)
        }
        assertEquals(listOf("T2", "T3", "T4", "T5", "T6", "T7", "CN"), viHeaders)
        assertEquals(7, viHeaders.distinct().size)
    }
}
