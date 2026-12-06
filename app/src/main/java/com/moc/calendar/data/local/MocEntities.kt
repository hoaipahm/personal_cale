package com.moc.calendar.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.moc.calendar.domain.counter.CounterDisplayMode
import com.moc.calendar.domain.counter.MocCounter
import com.moc.calendar.domain.event.EmailRecipient
import com.moc.calendar.domain.event.EventAttachment
import com.moc.calendar.domain.event.EventCalendarType
import com.moc.calendar.domain.event.EventRepeatRule
import com.moc.calendar.domain.event.EventTag
import com.moc.calendar.domain.event.EventType
import com.moc.calendar.domain.event.GiftRecord
import com.moc.calendar.domain.event.MocEvent
import kotlinx.serialization.encodeToString
import java.time.LocalDate

@Entity(
    tableName = "events",
    indices = [
        Index(value = ["month", "day"]),
        Index(value = ["calendarType"])
    ]
)
data class EventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val note: String,
    val calendarType: String,
    val day: Int,
    val month: Int,
    val year: Int,
    val isLeapMonth: Boolean,
    val repeatRule: String,
    val tag: String,
    val remindOnDay: Boolean,
    val remind1DayBefore: Boolean,
    val remind1WeekBefore: Boolean,
    val isCanceled: Boolean = false,
    val remoteId: String? = null,
    val syncPending: Boolean = true,
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
    // Schema v2 additive columns (safe migration)
    val eventType: String = EventType.CUSTOM.name,
    val customRepeatDays: Int? = null,
    val remind1MonthBefore: Boolean = false,
    val customTimeMinutes: Int? = null,
    val attachmentUrisJson: String = "[]",
    val giftLogJson: String = "[]",
    val recipientEmailsJson: String = "[]",
    val customMotifName: String? = null,
    val acknowledgedAtMillis: Long? = null,
    val isDeleted: Boolean = false
) {
    fun toDomain(): MocEvent = MocEvent(
        id = id,
        title = title,
        note = note,
        calendarType = runCatching { EventCalendarType.valueOf(calendarType) }.getOrDefault(EventCalendarType.SOLAR),
        day = day,
        month = month,
        year = year,
        isLeapMonth = isLeapMonth,
        repeatRule = runCatching { EventRepeatRule.valueOf(repeatRule) }.getOrDefault(EventRepeatRule.YEARLY),
        customRepeatDays = customRepeatDays,
        tag = runCatching { EventTag.valueOf(tag) }.getOrDefault(EventTag.ANNIVERSARY),
        eventType = runCatching { EventType.valueOf(eventType) }.getOrDefault(EventType.CUSTOM),
        remind1MonthBefore = remind1MonthBefore,
        remind1WeekBefore = remind1WeekBefore,
        remind1DayBefore = remind1DayBefore,
        remindOnDay = remindOnDay,
        customTimeMinutes = customTimeMinutes,
        attachments = runCatching { MocEvent.jsonCodec.decodeFromString<List<EventAttachment>>(attachmentUrisJson) }.getOrDefault(emptyList()),
        giftLog = runCatching { MocEvent.jsonCodec.decodeFromString<List<GiftRecord>>(giftLogJson) }.getOrDefault(emptyList()),
        recipientEmails = runCatching { MocEvent.jsonCodec.decodeFromString<List<EmailRecipient>>(recipientEmailsJson) }.getOrDefault(emptyList()),
        customMotifName = customMotifName,
        acknowledgedAtMillis = acknowledgedAtMillis,
        isCanceled = isCanceled,
        isDeleted = isDeleted,
        remoteId = remoteId,
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis
    )

    companion object {
        fun fromDomain(event: MocEvent, syncPending: Boolean = true): EventEntity = EventEntity(
            id = event.id,
            title = event.title,
            note = event.note,
            calendarType = event.calendarType.name,
            day = event.day,
            month = event.month,
            year = event.year,
            isLeapMonth = event.isLeapMonth,
            repeatRule = event.repeatRule.name,
            tag = event.tag.name,
            remindOnDay = event.remindOnDay,
            remind1DayBefore = event.remind1DayBefore,
            remind1WeekBefore = event.remind1WeekBefore,
            isCanceled = event.isCanceled,
            remoteId = event.remoteId,
            syncPending = syncPending,
            createdAtMillis = event.createdAtMillis,
            updatedAtMillis = event.updatedAtMillis,
            eventType = event.eventType.name,
            customRepeatDays = event.customRepeatDays,
            remind1MonthBefore = event.remind1MonthBefore,
            customTimeMinutes = event.customTimeMinutes,
            attachmentUrisJson = MocEvent.jsonCodec.encodeToString(event.attachments),
            giftLogJson = MocEvent.jsonCodec.encodeToString(event.giftLog),
            recipientEmailsJson = MocEvent.jsonCodec.encodeToString(event.recipientEmails),
            customMotifName = event.customMotifName,
            acknowledgedAtMillis = event.acknowledgedAtMillis,
            isDeleted = event.isDeleted
        )
    }
}

@Entity(
    tableName = "cached_holidays",
    primaryKeys = ["countryCode", "year", "dateIso", "localName"],
    indices = [
        Index(value = ["countryCode", "year"])
    ]
)
data class CachedHolidayEntity(
    val countryCode: String,
    val year: Int,
    val dateIso: String,
    val localName: String,
    val englishName: String,
    val category: String,
    val isGlobal: Boolean,
    val fetchedAtMillis: Long
)

@Entity(
    tableName = "cached_holiday_years",
    primaryKeys = ["countryCode", "year"]
)
data class CachedHolidayYearEntity(
    val countryCode: String,
    val year: Int,
    val fetchedAtMillis: Long,
    val source: String
)

@Entity(tableName = "counters")
data class CounterEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val anchorDateIso: String,
    val calendarType: String,
    val isCountUp: Boolean,
    val displayMode: String,
    val isPinnedWidget: Boolean,
    val customMilestonesCsv: String,
    val linkedEventId: Long? = null
) {
    fun toDomain(): MocCounter = MocCounter(
        id = id,
        title = title,
        anchorDate = runCatching { LocalDate.parse(anchorDateIso) }.getOrElse { LocalDate.now() },
        calendarType = runCatching { EventCalendarType.valueOf(calendarType) }.getOrDefault(EventCalendarType.SOLAR),
        isCountUp = isCountUp,
        displayMode = runCatching { CounterDisplayMode.valueOf(displayMode) }.getOrDefault(CounterDisplayMode.DAYS),
        isPinnedWidget = isPinnedWidget,
        customMilestones = customMilestonesCsv.split(",").mapNotNull { it.trim().toIntOrNull() }.ifEmpty { listOf(100, 365, 1000, 10000) },
        linkedEventId = linkedEventId
    )

    companion object {
        fun fromDomain(c: MocCounter): CounterEntity = CounterEntity(
            id = c.id,
            title = c.title,
            anchorDateIso = c.anchorDate.toString(),
            calendarType = c.calendarType.name,
            isCountUp = c.isCountUp,
            displayMode = c.displayMode.name,
            isPinnedWidget = c.isPinnedWidget,
            customMilestonesCsv = c.customMilestones.joinToString(","),
            linkedEventId = c.linkedEventId
        )
    }
}

@Entity(tableName = "habit_definitions")
data class HabitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val createdAtMillis: Long
)

@Entity(
    tableName = "habit_checkins",
    primaryKeys = ["habitId", "dateIso"]
)
data class HabitCheckinEntity(
    val habitId: Long,
    val dateIso: String,
    val completedAtMillis: Long
)

@Entity(tableName = "daily_notes")
data class DailyNoteEntity(
    @PrimaryKey val dateIso: String,
    val content: String,
    val photoUri: String? = null,
    val voiceNotePath: String? = null,
    val linkUrl: String? = null,
    val updatedAtMillis: Long
)

@Entity(tableName = "letters_to_future")
data class FutureLetterEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val body: String,
    val recipientName: String,
    val createdDateIso: String,
    val openOnDateIso: String,
    val openedAtMillis: Long? = null
)

@Entity(tableName = "country_compare_presets")
data class ComparePresetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val countryCodesCsv: String
)
