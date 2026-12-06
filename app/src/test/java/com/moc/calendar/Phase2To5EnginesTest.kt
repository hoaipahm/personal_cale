package com.moc.calendar

import androidx.sqlite.db.SupportSQLiteDatabase
import com.moc.calendar.core.i18n.LunarLocalization
import com.moc.calendar.data.backup.BackupAndImportManager
import com.moc.calendar.data.local.MocDatabase
import com.moc.calendar.data.sync.BackendSyncClient
import com.moc.calendar.data.settings.AppLanguage
import com.moc.calendar.domain.calendar.SecondaryCalendarSystem
import com.moc.calendar.domain.calendar.SecondaryCalendars
import com.moc.calendar.domain.counter.CounterDisplayMode
import com.moc.calendar.domain.counter.MocCounter
import com.moc.calendar.domain.event.EmailRecipient
import com.moc.calendar.domain.event.EventCalendarType
import com.moc.calendar.domain.event.EventRepeatRule
import com.moc.calendar.domain.event.EventTag
import com.moc.calendar.domain.event.EventTemplateCalculators
import com.moc.calendar.domain.event.EventType
import com.moc.calendar.domain.event.MocEvent
import com.moc.calendar.domain.holiday.BuiltInHolidayFallback
import com.moc.calendar.domain.holiday.HolidayCategory
import com.moc.calendar.domain.holiday.HolidayItem
import com.moc.calendar.domain.holiday.MovingHolidaysEngine
import com.moc.calendar.domain.sharing.EventShareCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.lang.reflect.Proxy
import java.time.DayOfWeek
import java.time.LocalDate
import javax.crypto.AEADBadTagException

class Phase2To5EnginesTest {

    @Test
    fun movingHolidaysComputesEasterEidVesakAndBridgeDays() {
        val easter2026 = BuiltInHolidayFallback.gregorianEaster(2026)
        assertEquals(LocalDate.of(2026, 4, 5), easter2026)

        val fr2026 = MovingHolidaysEngine.localMovingHolidays("FR", 2026)
        assertTrue(fr2026.any { it.date == LocalDate.of(2026, 4, 6) && it.englishName == "Easter Monday" })
        assertTrue(fr2026.any { it.date == easter2026.plusDays(39) && it.englishName == "Ascension Day" })

        val sa2026 = MovingHolidaysEngine.localMovingHolidays("SA", 2026)
        assertTrue(sa2026.any { it.englishName == "Eid al-Fitr" })

        val th2026 = MovingHolidaysEngine.localMovingHolidays("TH", 2026)
        assertTrue(th2026.any { it.englishName.contains("Vesak") })

        // Bridge day check: Thu 2026-01-01 New Year's Day -> Fri 2026-01-02 bridges into Sat/Sun for 4-day break
        val sampleHolidays = listOf(
            HolidayItem(LocalDate.of(2026, 1, 1), "VN", "Tết Dương lịch", "New Year's Day", HolidayCategory.PUBLIC)
        )
        val bridges = MovingHolidaysEngine.findBridgeDays(
            holidays = sampleHolidays,
            weekendDays = setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY),
            year = 2026
        )
        assertTrue(bridges.any { LocalDate.of(2026, 1, 2) in it.ptoDates && it.totalBreakDays == 4 })
    }

    @Test
    fun secondaryCalendarsFormatAllSystemsOfflineAndDeterministic() {
        val date = LocalDate.of(2026, 5, 1)
        for (sys in SecondaryCalendarSystem.entries) {
            val formatted = SecondaryCalendars.formatSecondaryDate(date, sys, AppLanguage.EN)
            if (sys == SecondaryCalendarSystem.NONE) {
                assertNull(formatted)
            } else {
                assertFalse("Empty output for $sys", formatted.isNullOrBlank())
            }
        }
        val jaEra = SecondaryCalendars.formatJapaneseEra(date, AppLanguage.JA)
        assertTrue(jaEra.contains("令和") && jaEra.contains("年"))
        val thai = SecondaryCalendars.formatThaiBuddhist(date)
        assertTrue(thai.contains("2569")) // 2026 + 543 BE

        // Check Hoang Dao deterministic hours list (always 6 two-hour blocks)
        assertEquals(6, SecondaryCalendars.getHoangDaoHours(0).size)
        assertTrue(SecondaryCalendars.isHoangDaoDay(1, 0))
    }

    @Test
    fun customRepeatDaysWorksAcrossMonthsAndMilestonesWorkInAllLocales() {
        val every100 = MocEvent(
            id = 9,
            title = "Checkup",
            calendarType = EventCalendarType.SOLAR,
            day = 1,
            month = 1,
            year = 2026,
            repeatRule = EventRepeatRule.CUSTOM,
            customRepeatDays = 100
        )
        assertEquals(LocalDate.of(2026, 4, 11), every100.nextOccurrence(LocalDate.of(2026, 1, 2)))

        for (lang in AppLanguage.entries) {
            val profile = EventTemplateCalculators.calculateBirthProfile(
                LocalDate.of(1995, 5, 15),
                LocalDate.of(2026, 5, 15)
            )
            assertEquals(31, profile.ageYears)
            assertTrue(EventTemplateCalculators.westernZodiacName(profile.westernZodiacIndex, lang).isNotBlank())
            assertTrue(EventTemplateCalculators.elementName(profile.elementIndex, lang).isNotBlank())
            assertNotNull(EventTemplateCalculators.weddingMilestoneName(10, lang))
            assertNotNull(EventTemplateCalculators.weddingMilestoneName(25, lang))
        }
    }

    @Test
    fun countersCalculateUpDownFormatsAndRoundMilestones() {
        val ref = LocalDate.of(2026, 4, 11)
        val countUp = MocCounter(
            title = "Together",
            anchorDate = LocalDate.of(2026, 1, 1),
            isCountUp = true,
            displayMode = CounterDisplayMode.WEEKS_DAYS,
            customMilestones = listOf(100, 365)
        )
        assertEquals(100L, countUp.signedDayDelta(ref))
        assertEquals(100, countUp.matchedRoundMilestone(ref))
        val next = countUp.nextRoundMilestone(ref)
        assertEquals(365 to 265L, next)
        assertEquals(Triple(14L, 2L, 0L), countUp.formatValue(ref))

        val ymd = countUp.copy(
            anchorDate = LocalDate.of(2024, 2, 10),
            displayMode = CounterDisplayMode.YEARS_MONTHS_DAYS
        )
        assertEquals(Triple(2L, 2L, 1L), ymd.formatValue(ref))
    }

    @Test
    fun eventShareDeepLinkRoundTripsCleanlyAndRejectsGarbage() {
        val evt = MocEvent(
            title = "Giỗ Ông",
            note = "Ghi chú & lời chúc",
            calendarType = EventCalendarType.LUNAR,
            day = 15,
            month = 7,
            year = 2018,
            isLeapMonth = false,
            repeatRule = EventRepeatRule.YEARLY,
            eventType = EventType.LUNAR_MEMORIAL
        )
        val link = EventShareCodec.encodeDeepLink(evt)
        assertTrue(link.startsWith("moc://event?p="))
        val decoded = EventShareCodec.decodeDeepLink(link)
        assertNotNull(decoded)
        assertEquals(evt.title, decoded!!.title)
        assertEquals(evt.note, decoded.note)
        assertEquals(EventCalendarType.LUNAR, decoded.calendarType)
        assertEquals(15, decoded.day)
        assertEquals(7, decoded.month)
        assertEquals(EventType.LUNAR_MEMORIAL, decoded.eventType)

        assertNull(EventShareCodec.decodeDeepLink("https://example.com/nope"))
        assertNull(EventShareCodec.decodeDeepLink("moc://event?p=!!!invalid"))
    }

    @Test
    fun backupEncryptionCsvIcsAndPlainTextParserWorkEndToEnd() {
        val secret = "Mốc tài sản tinh thần 2026!"
        val encrypted = BackupAndImportManager.encryptPayload(secret, "strong-passphrase-123")
        assertTrue(encrypted.startsWith("MOC_ENC_V1:"))
        assertEquals(secret, BackupAndImportManager.decryptPayload(encrypted, "strong-passphrase-123"))

        try {
            BackupAndImportManager.decryptPayload(encrypted, "wrong-passphrase")
            fail("Expected AEADBadTagException on wrong passphrase")
        } catch (_: AEADBadTagException) {
            // Expected GCM auth tag failure
        }

        val sample = listOf(
            MocEvent(
                id = 7,
                title = "Anna \"Birthday\", Family",
                note = "Line 1\nLine 2",
                day = 14,
                month = 8,
                year = 2000,
                repeatRule = EventRepeatRule.YEARLY,
                eventType = EventType.BIRTHDAY,
                tag = EventTag.BIRTHDAY,
                recipientEmails = listOf(EmailRecipient("a@gmail.com", "en"))
            )
        )
        val csv = BackupAndImportManager.exportCsv(sample)
        assertTrue(csv.contains("\"Anna \"\"Birthday\"\", Family\""))

        val ics = BackupAndImportManager.exportIcs(sample)
        val parsedIcs = BackupAndImportManager.parseIcsEvents(ics)
        assertEquals(1, parsedIcs.size)
        assertEquals(14, parsedIcs.first().day)
        assertEquals(8, parsedIcs.first().month)
        assertEquals(EventRepeatRule.YEARLY, parsedIcs.first().repeatRule)

        val pasted = BackupAndImportManager.parseEventsFromPlainText(
            """
            12/05/1968 Mom Birthday
            2020-10-20 Wedding Anniversary
            15/08 Trung Thu
            not a date line
            """.trimIndent()
        )
        assertEquals(3, pasted.size)
        assertEquals(EventType.BIRTHDAY, pasted[0].eventType)
        assertEquals(20, pasted[1].day)
        assertEquals(10, pasted[1].month)
    }

    @Test
    fun roomMigration1To2IsNonDestructiveAndCreatesAllPhaseTables() {
        assertEquals(1, MocDatabase.MIGRATION_1_2.startVersion)
        assertEquals(2, MocDatabase.MIGRATION_1_2.endVersion)

        val executedSql = mutableListOf<String>()
        val dbProxy = Proxy.newProxyInstance(
            SupportSQLiteDatabase::class.java.classLoader,
            arrayOf(SupportSQLiteDatabase::class.java)
        ) { _, method, args ->
            if (method.name == "execSQL" && args != null && args.isNotEmpty()) {
                executedSql += args[0].toString()
            }
            when (method.returnType) {
                Boolean::class.javaPrimitiveType -> false
                Int::class.javaPrimitiveType -> 0
                Long::class.javaPrimitiveType -> 0L
                else -> null
            }
        } as SupportSQLiteDatabase

        MocDatabase.MIGRATION_1_2.migrate(dbProxy)

        // Ensure zero destructive drops/truncates
        assertTrue(executedSql.none { it.contains("DROP ", ignoreCase = true) || it.contains("DELETE ", ignoreCase = true) })

        val alterCols = executedSql.filter { it.startsWith("ALTER TABLE events ADD COLUMN") }
        assertEquals(10, alterCols.size)

        val createdTables = executedSql.filter { it.contains("CREATE TABLE IF NOT EXISTS") }
        assertEquals(6, createdTables.size)
        listOf(
            "counters",
            "habit_definitions",
            "habit_checkins",
            "daily_notes",
            "letters_to_future",
            "country_compare_presets"
        ).forEach { table ->
            assertTrue("Missing table $table in MIGRATION_1_2", createdTables.any { it.contains(table) })
        }

        // Verify Locale announcement format stability
        val lunar = com.moc.calendar.domain.lunar.VietnameseLunarCalendar.solarToLunar(LocalDate.of(2026, 2, 17))
        assertTrue(LunarLocalization.lunarFullAnnouncement(lunar, AppLanguage.DE).isNotBlank())
    }

    @Test
    fun backendSyncSanitizeBaseUrlAllowsHttpsEverywhereAndLoopbackOnlyInDebug() {
        val client = BackendSyncClient()
        assertEquals(
            "https://us-central1-moc.cloudfunctions.net",
            client.sanitizeBaseUrl("https://us-central1-moc.cloudfunctions.net/", isDebugBuild = false)
        )
        assertNull(client.sanitizeBaseUrl("http://10.0.2.2:5001/moc-calendar-hoai-2026/us-central1", isDebugBuild = false))
        assertNull(client.sanitizeBaseUrl("http://evil.example.com", isDebugBuild = true))
        assertEquals(
            "http://10.0.2.2:5001/moc-calendar-hoai-2026/us-central1",
            client.sanitizeBaseUrl("http://10.0.2.2:5001/moc-calendar-hoai-2026/us-central1/", isDebugBuild = true)
        )
    }
}
