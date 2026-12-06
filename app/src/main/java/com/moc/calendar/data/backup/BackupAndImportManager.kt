package com.moc.calendar.data.backup

import android.content.ContentValues
import android.content.Context
import android.provider.CalendarContract
import android.provider.ContactsContract
import com.moc.calendar.data.local.ComparePresetEntity
import com.moc.calendar.data.local.CounterEntity
import com.moc.calendar.data.local.DailyNoteEntity
import com.moc.calendar.data.local.EventEntity
import com.moc.calendar.data.local.FutureLetterEntity
import com.moc.calendar.data.local.HabitCheckinEntity
import com.moc.calendar.data.local.HabitEntity
import com.moc.calendar.data.local.MocDatabase
import com.moc.calendar.domain.event.EventCalendarType
import com.moc.calendar.domain.event.EventRepeatRule
import com.moc.calendar.domain.event.EventTag
import com.moc.calendar.domain.event.EventType
import com.moc.calendar.domain.event.MocEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.security.SecureRandom
import java.time.LocalDate
import java.time.ZoneId
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

@Serializable
data class MocBackupBundle(
    val formatVersion: Int = 2,
    val exportedAtMillis: Long = System.currentTimeMillis(),
    val events: List<BackupEventDto> = emptyList(),
    val counters: List<BackupCounterDto> = emptyList(),
    val habits: List<BackupHabitDto> = emptyList(),
    val habitCheckins: List<BackupHabitCheckinDto> = emptyList(),
    val notes: List<BackupNoteDto> = emptyList(),
    val letters: List<BackupLetterDto> = emptyList(),
    val comparePresets: List<BackupPresetDto> = emptyList()
)

@Serializable
data class BackupEventDto(
    val title: String,
    val note: String = "",
    val calendarType: String = "SOLAR",
    val day: Int,
    val month: Int,
    val year: Int,
    val isLeapMonth: Boolean = false,
    val repeatRule: String = "YEARLY",
    val customRepeatDays: Int? = null,
    val tag: String = "ANNIVERSARY",
    val eventType: String = "CUSTOM",
    val remindOnDay: Boolean = true,
    val remind1DayBefore: Boolean = true,
    val remind1WeekBefore: Boolean = false,
    val remind1MonthBefore: Boolean = false,
    val customTimeMinutes: Int? = null,
    val giftLogJson: String = "[]",
    val recipientEmailsJson: String = "[]",
    val customMotifName: String? = null,
    val isCanceled: Boolean = false
)

@Serializable
data class BackupCounterDto(
    val title: String,
    val anchorDateIso: String,
    val calendarType: String,
    val isCountUp: Boolean,
    val displayMode: String,
    val isPinnedWidget: Boolean,
    val customMilestonesCsv: String
)

@Serializable
data class BackupHabitDto(val id: Long, val title: String, val createdAtMillis: Long)

@Serializable
data class BackupHabitCheckinDto(val habitId: Long, val dateIso: String, val completedAtMillis: Long)

@Serializable
data class BackupNoteDto(val dateIso: String, val content: String, val linkUrl: String? = null, val updatedAtMillis: Long)

@Serializable
data class BackupLetterDto(val title: String, val body: String, val recipientName: String, val createdDateIso: String, val openOnDateIso: String, val openedAtMillis: Long? = null)

@Serializable
data class BackupPresetDto(val name: String, val countryCodesCsv: String)

object BackupAndImportManager {

    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true }

    suspend fun exportJson(db: MocDatabase, passphrase: String? = null): String = withContext(Dispatchers.IO) {
        val bundle = MocBackupBundle(
            events = db.eventDao().getAllEventsOnce().map {
                BackupEventDto(
                    title = it.title, note = it.note, calendarType = it.calendarType,
                    day = it.day, month = it.month, year = it.year, isLeapMonth = it.isLeapMonth,
                    repeatRule = it.repeatRule, customRepeatDays = it.customRepeatDays, tag = it.tag,
                    eventType = it.eventType, remindOnDay = it.remindOnDay,
                    remind1DayBefore = it.remind1DayBefore, remind1WeekBefore = it.remind1WeekBefore,
                    remind1MonthBefore = it.remind1MonthBefore, customTimeMinutes = it.customTimeMinutes,
                    giftLogJson = it.giftLogJson, recipientEmailsJson = it.recipientEmailsJson,
                    customMotifName = it.customMotifName, isCanceled = it.isCanceled
                )
            },
            counters = db.counterDao().getAllOnce().map {
                BackupCounterDto(it.title, it.anchorDateIso, it.calendarType, it.isCountUp, it.displayMode, it.isPinnedWidget, it.customMilestonesCsv)
            },
            habits = db.habitDao().getHabitsOnce().map { BackupHabitDto(it.id, it.title, it.createdAtMillis) },
            habitCheckins = db.habitDao().getAllCheckinsOnce().map { BackupHabitCheckinDto(it.habitId, it.dateIso, it.completedAtMillis) },
            notes = db.noteDao().getAllOnce().map { BackupNoteDto(it.dateIso, it.content, it.linkUrl, it.updatedAtMillis) },
            letters = db.futureLetterDao().getAllOnce().map { BackupLetterDto(it.title, it.body, it.recipientName, it.createdDateIso, it.openOnDateIso, it.openedAtMillis) },
            comparePresets = db.comparePresetDao().getAllOnce().map { BackupPresetDto(it.name, it.countryCodesCsv) }
        )
        val raw = json.encodeToString(bundle)
        if (passphrase.isNullOrBlank()) raw else encryptPayload(raw, passphrase)
    }

    suspend fun importJson(db: MocDatabase, rawText: String, passphrase: String? = null): Int = withContext(Dispatchers.IO) {
        val plain = if (rawText.trimStart().startsWith("MOC_ENC_V1:")) {
            require(!passphrase.isNullOrBlank()) { "Passphrase required for encrypted backup" }
            decryptPayload(rawText.trim(), passphrase)
        } else {
            rawText
        }
        val bundle = json.decodeFromString<MocBackupBundle>(plain)
        val now = System.currentTimeMillis()
        var imported = 0
        bundle.events.forEach { dto ->
            db.eventDao().insert(
                EventEntity(
                    title = dto.title, note = dto.note, calendarType = dto.calendarType,
                    day = dto.day, month = dto.month, year = dto.year, isLeapMonth = dto.isLeapMonth,
                    repeatRule = dto.repeatRule, customRepeatDays = dto.customRepeatDays, tag = dto.tag,
                    eventType = dto.eventType, remindOnDay = dto.remindOnDay,
                    remind1DayBefore = dto.remind1DayBefore, remind1WeekBefore = dto.remind1WeekBefore,
                    remind1MonthBefore = dto.remind1MonthBefore, customTimeMinutes = dto.customTimeMinutes,
                    giftLogJson = dto.giftLogJson, recipientEmailsJson = dto.recipientEmailsJson,
                    customMotifName = dto.customMotifName, isCanceled = dto.isCanceled,
                    createdAtMillis = now, updatedAtMillis = now
                )
            )
            imported++
        }
        bundle.counters.forEach { c ->
            db.counterDao().insert(CounterEntity(title = c.title, anchorDateIso = c.anchorDateIso, calendarType = c.calendarType, isCountUp = c.isCountUp, displayMode = c.displayMode, isPinnedWidget = c.isPinnedWidget, customMilestonesCsv = c.customMilestonesCsv))
            imported++
        }
        val habitIdMap = mutableMapOf<Long, Long>()
        bundle.habits.forEach { h ->
            val newId = db.habitDao().insertHabit(HabitEntity(title = h.title, createdAtMillis = h.createdAtMillis))
            habitIdMap[h.id] = newId
        }
        bundle.habitCheckins.forEach { hc ->
            val mappedId = habitIdMap[hc.habitId] ?: hc.habitId
            db.habitDao().insertCheckin(HabitCheckinEntity(habitId = mappedId, dateIso = hc.dateIso, completedAtMillis = hc.completedAtMillis))
        }
        bundle.notes.forEach { n ->
            db.noteDao().upsert(DailyNoteEntity(dateIso = n.dateIso, content = n.content, linkUrl = n.linkUrl, updatedAtMillis = n.updatedAtMillis))
        }
        bundle.letters.forEach { l ->
            db.futureLetterDao().insert(FutureLetterEntity(title = l.title, body = l.body, recipientName = l.recipientName, createdDateIso = l.createdDateIso, openOnDateIso = l.openOnDateIso, openedAtMillis = l.openedAtMillis))
        }
        bundle.comparePresets.forEach { p ->
            db.comparePresetDao().insert(ComparePresetEntity(name = p.name, countryCodesCsv = p.countryCodesCsv))
        }
        imported
    }

    fun exportCsv(events: List<MocEvent>): String {
        val sb = StringBuilder("title,calendarType,day,month,year,isLeapMonth,repeatRule,eventType,note\n")
        fun esc(s: String) = "\"" + s.replace("\"", "\"\"") + "\""
        events.forEach { e ->
            sb.append(esc(e.title)).append(',')
                .append(e.calendarType.name).append(',')
                .append(e.day).append(',')
                .append(e.month).append(',')
                .append(e.year).append(',')
                .append(e.isLeapMonth).append(',')
                .append(e.repeatRule.name).append(',')
                .append(e.eventType.name).append(',')
                .append(esc(e.note)).append('\n')
        }
        return sb.toString()
    }

    fun exportIcs(events: List<MocEvent>): String {
        val sb = StringBuilder()
        sb.append("BEGIN:VCALENDAR\r\nVERSION:2.0\r\nPRODID:-//Moc Calendar//EN\r\n")
        events.forEach { e ->
            val target = e.nextOccurrence(LocalDate.now()) ?: e.safeSolarOrigin()
            val dtStart = "%04d%02d%02d".format(target.year, target.monthValue, target.dayOfMonth)
            sb.append("BEGIN:VEVENT\r\n")
            sb.append("UID:moc-${e.id}-${dtStart}@moc.calendar\r\n")
            sb.append("DTSTART;VALUE=DATE:$dtStart\r\n")
            sb.append("SUMMARY:${e.title.replace("\n", " ")}\r\n")
            if (e.note.isNotBlank()) {
                sb.append("DESCRIPTION:${e.note.replace("\n", "\\n")}\r\n")
            }
            if (e.repeatRule == EventRepeatRule.YEARLY && e.calendarType == EventCalendarType.SOLAR) {
                sb.append("RRULE:FREQ=YEARLY\r\n")
            }
            sb.append("END:VEVENT\r\n")
        }
        sb.append("END:VCALENDAR\r\n")
        return sb.toString()
    }

    fun parseIcsEvents(icsText: String): List<MocEvent> {
        val results = mutableListOf<MocEvent>()
        var inEvent = false
        var summary = ""
        var desc = ""
        var dtStart = ""
        var yearly = false

        icsText.lineSequence().forEach { rawLine ->
            val line = rawLine.trim()
            when {
                line == "BEGIN:VEVENT" -> {
                    inEvent = true; summary = ""; desc = ""; dtStart = ""; yearly = false
                }
                line == "END:VEVENT" && inEvent -> {
                    inEvent = false
                    val digits = dtStart.filter(Char::isDigit)
                    if (summary.isNotBlank() && digits.length >= 8) {
                        val y = digits.substring(0, 4).toIntOrNull() ?: LocalDate.now().year
                        val m = digits.substring(4, 6).toIntOrNull() ?: 1
                        val d = digits.substring(6, 8).toIntOrNull() ?: 1
                        val isBirthday = summary.contains("birthday", true) || summary.contains("sinh nhật", true)
                        results += MocEvent(
                            title = summary,
                            note = desc,
                            calendarType = EventCalendarType.SOLAR,
                            day = d.coerceIn(1, 31),
                            month = m.coerceIn(1, 12),
                            year = y.coerceIn(1900, 2100),
                            repeatRule = if (yearly || isBirthday) EventRepeatRule.YEARLY else EventRepeatRule.NONE,
                            eventType = if (isBirthday) EventType.BIRTHDAY else EventType.CUSTOM,
                            tag = if (isBirthday) EventTag.BIRTHDAY else EventTag.ANNIVERSARY
                        )
                    }
                }
                inEvent && line.startsWith("SUMMARY:") -> summary = line.substringAfter("SUMMARY:").trim()
                inEvent && line.startsWith("DESCRIPTION:") -> desc = line.substringAfter("DESCRIPTION:").replace("\\n", "\n").trim()
                inEvent && line.startsWith("DTSTART") -> dtStart = line.substringAfter(":").trim()
                inEvent && line.startsWith("RRULE:") && line.contains("YEARLY", true) -> yearly = true
            }
        }
        return results
    }

    /**
     * Auto-detects dates from pasted plain text lines like:
     * "Mom Birthday 12/05/1968", "2020-10-20 Wedding", "15/08 Trung Thu"
     */
    fun parseEventsFromPlainText(rawText: String): List<MocEvent> {
        val isoRegex = Regex("""(\d{4})[-/](\d{1,2})[-/](\d{1,2})""")
        val dmyFullRegex = Regex("""(\d{1,2})[./-](\d{1,2})[./-](\d{4})""")
        val dmyShortRegex = Regex("""(\d{1,2})[./-](\d{1,2})""")
        val defaultYear = LocalDate.now().year

        return rawText.lineSequence()
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .mapNotNull { line ->
                val iso = isoRegex.find(line)
                val full = dmyFullRegex.find(line)
                val short = dmyShortRegex.find(line)
                val (d, m, y, matched) = when {
                    iso != null -> Quad(iso.groupValues[3].toInt(), iso.groupValues[2].toInt(), iso.groupValues[1].toInt(), iso.value)
                    full != null -> Quad(full.groupValues[1].toInt(), full.groupValues[2].toInt(), full.groupValues[3].toInt(), full.value)
                    short != null -> Quad(short.groupValues[1].toInt(), short.groupValues[2].toInt(), defaultYear, short.value)
                    else -> return@mapNotNull null
                }
                if (m !in 1..12 || d !in 1..31 || y !in 1900..2100) return@mapNotNull null
                val cleanTitle = line.replace(matched, "").trim(' ', '-', ':', '|', '·')
                    .ifBlank { "Milestone $d/$m" }
                val isBirthday = cleanTitle.contains("birthday", true) || cleanTitle.contains("sinh nhật", true)
                MocEvent(
                    title = cleanTitle,
                    calendarType = EventCalendarType.SOLAR,
                    day = d,
                    month = m,
                    year = y,
                    repeatRule = EventRepeatRule.YEARLY,
                    eventType = if (isBirthday) EventType.BIRTHDAY else EventType.CUSTOM,
                    tag = if (isBirthday) EventTag.BIRTHDAY else EventTag.ANNIVERSARY
                )
            }
            .toList()
    }

    fun scanContactBirthdays(context: Context): List<MocEvent> {
        val list = mutableListOf<MocEvent>()
        val projection = arrayOf(
            ContactsContract.Contacts.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Event.START_DATE,
            ContactsContract.CommonDataKinds.Event.TYPE
        )
        val selection = "${ContactsContract.Data.MIMETYPE} = ? AND ${ContactsContract.CommonDataKinds.Event.TYPE} = ?"
        val args = arrayOf(
            ContactsContract.CommonDataKinds.Event.CONTENT_ITEM_TYPE,
            ContactsContract.CommonDataKinds.Event.TYPE_BIRTHDAY.toString()
        )
        runCatching {
            context.contentResolver.query(
                ContactsContract.Data.CONTENT_URI,
                projection,
                selection,
                args,
                null
            )?.use { cursor ->
                while (cursor.moveToNext()) {
                    val name = cursor.getString(0) ?: continue
                    val rawDate = cursor.getString(1) ?: continue
                    val parsed = parseEventsFromPlainText("$name $rawDate").firstOrNull()
                    if (parsed != null) {
                        list += parsed.copy(
                            title = name,
                            eventType = EventType.BIRTHDAY,
                            tag = EventTag.BIRTHDAY
                        )
                    }
                }
            }
        }
        return list
    }

    fun readDeviceCalendarEvents(context: Context): List<MocEvent> {
        val list = mutableListOf<MocEvent>()
        val projection = arrayOf(
            CalendarContract.Events.TITLE,
            CalendarContract.Events.DESCRIPTION,
            CalendarContract.Events.DTSTART
        )
        runCatching {
            context.contentResolver.query(
                CalendarContract.Events.CONTENT_URI,
                projection,
                null,
                null,
                "${CalendarContract.Events.DTSTART} DESC"
            )?.use { cursor ->
                var count = 0
                while (cursor.moveToNext() && count < 100) {
                    val title = cursor.getString(0) ?: continue
                    val desc = cursor.getString(1).orEmpty()
                    val startMillis = cursor.getLong(2)
                    val date = java.time.Instant.ofEpochMilli(startMillis)
                        .atZone(ZoneId.systemDefault())
                        .toLocalDate()
                    list += MocEvent(
                        title = title,
                        note = desc,
                        day = date.dayOfMonth,
                        month = date.monthValue,
                        year = date.year.coerceIn(1900, 2100),
                        repeatRule = EventRepeatRule.YEARLY
                    )
                    count++
                }
            }
        }
        return list
    }

    fun exportEventToDeviceCalendar(context: Context, event: MocEvent): Boolean {
        return runCatching {
            var calendarId = 1L
            context.contentResolver.query(
                CalendarContract.Calendars.CONTENT_URI,
                arrayOf(CalendarContract.Calendars._ID),
                null,
                null,
                null
            )?.use { c ->
                if (c.moveToFirst()) calendarId = c.getLong(0)
            }
            val nextDate = event.nextOccurrence(LocalDate.now()) ?: event.safeSolarOrigin()
            val startMillis = nextDate.atTime(9, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            val values = ContentValues().apply {
                put(CalendarContract.Events.DTSTART, startMillis)
                put(CalendarContract.Events.DTEND, startMillis + 3600_000L)
                put(CalendarContract.Events.TITLE, event.title)
                put(CalendarContract.Events.DESCRIPTION, event.note)
                put(CalendarContract.Events.CALENDAR_ID, calendarId)
                put(CalendarContract.Events.EVENT_TIMEZONE, ZoneId.systemDefault().id)
            }
            context.contentResolver.insert(CalendarContract.Events.CONTENT_URI, values) != null
        }.getOrDefault(false)
    }

    internal fun encryptPayload(plainText: String, passphrase: String): String {
        val rng = SecureRandom()
        val salt = ByteArray(16).also { rng.nextBytes(it) }
        val iv = ByteArray(12).also { rng.nextBytes(it) }
        val key = deriveAesKey(passphrase, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
        val ciphertext = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
        val b64 = Base64.getEncoder()
        return "MOC_ENC_V1:${b64.encodeToString(salt)}:${b64.encodeToString(iv)}:${b64.encodeToString(ciphertext)}"
    }

    internal fun decryptPayload(payload: String, passphrase: String): String {
        val parts = payload.removePrefix("MOC_ENC_V1:").split(":")
        require(parts.size == 3) { "Corrupted encrypted backup header" }
        val b64 = Base64.getDecoder()
        val salt = b64.decode(parts[0])
        val iv = b64.decode(parts[1])
        val ciphertext = b64.decode(parts[2])
        val key = deriveAesKey(passphrase, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
        return String(cipher.doFinal(ciphertext), Charsets.UTF_8)
    }

    private fun deriveAesKey(passphrase: String, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, 65536, 256)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        return SecretKeySpec(factory.generateSecret(spec).encoded, "AES")
    }

    private data class Quad(val d: Int, val m: Int, val y: Int, val raw: String)
}
