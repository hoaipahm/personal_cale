package com.moc.calendar.data.event

import com.moc.calendar.data.local.EventDao
import com.moc.calendar.data.local.EventEntity
import com.moc.calendar.data.settings.SettingsRepository
import com.moc.calendar.data.sync.BackendSyncClient
import com.moc.calendar.domain.event.EventCalendarType
import com.moc.calendar.domain.event.EventRepeatRule
import com.moc.calendar.domain.event.EventTag
import com.moc.calendar.domain.event.EventType
import com.moc.calendar.domain.event.MocEvent
import com.moc.calendar.notifications.ReminderScheduler
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate

class EventRepository(
    private val eventDao: EventDao,
    private val settingsRepository: SettingsRepository,
    private val reminderScheduler: ReminderScheduler,
    private val syncClient: BackendSyncClient
) {
    val allEventsFlow: Flow<List<MocEvent>> = eventDao.observeAllEvents().map { list ->
        list.map { it.toDomain() }
    }

    suspend fun getAllOnce(): List<MocEvent> = eventDao.getAllEventsOnce().map { it.toDomain() }

    suspend fun getById(id: Long): MocEvent? = eventDao.getById(id)?.toDomain()

    suspend fun saveEvent(event: MocEvent): Long {
        val now = System.currentTimeMillis()
        val updated = event.copy(
            createdAtMillis = if (event.id == 0L) now else event.createdAtMillis,
            updatedAtMillis = now,
            isDeleted = false
        )
        val savedId = eventDao.insert(EventEntity.fromDomain(updated, syncPending = true))
        val finalEvent = updated.copy(id = savedId)

        val settings = settingsRepository.getSettingsOnce()
        reminderScheduler.scheduleForEvent(finalEvent, settings)

        if (settings.emailSyncEnabled && settings.backendBaseUrl.isNotBlank() &&
            (settings.gmailAddress.isNotBlank() || finalEvent.recipientEmails.isNotEmpty())
        ) {
            val uid = settingsRepository.ensureAnonymousUserId()
            val remoteId = syncClient.upsertEvent(
                baseUrl = settings.backendBaseUrl,
                userId = uid,
                defaultEmail = settings.gmailAddress,
                notifyHour = settings.notificationHour,
                notifyMinute = settings.notificationMinute,
                languageCode = settings.language.code,
                event = finalEvent
            )
            if (remoteId != null) {
                eventDao.markSynced(savedId, remoteId)
            }
        }
        return savedId
    }

    suspend fun softDeleteEvent(event: MocEvent) {
        reminderScheduler.cancelForEvent(event.id)
        eventDao.softDeleteById(event.id, System.currentTimeMillis())
        val settings = settingsRepository.getSettingsOnce()
        if (settings.emailSyncEnabled && settings.backendBaseUrl.isNotBlank() && event.remoteId != null) {
            val uid = settingsRepository.ensureAnonymousUserId()
            syncClient.deleteEvent(settings.backendBaseUrl, uid, event.remoteId)
        }
    }

    suspend fun restoreEvent(eventId: Long) {
        eventDao.restoreById(eventId, System.currentTimeMillis())
        val restored = getById(eventId) ?: return
        val settings = settingsRepository.getSettingsOnce()
        reminderScheduler.scheduleForEvent(restored, settings)
    }

    suspend fun markAcknowledged(eventId: Long) {
        eventDao.markAcknowledged(eventId, System.currentTimeMillis())
    }

    suspend fun toggleCanceled(event: MocEvent) {
        saveEvent(event.copy(isCanceled = !event.isCanceled))
    }

    suspend fun syncPendingEvents(): Int {
        val settings = settingsRepository.getSettingsOnce()
        if (!settings.emailSyncEnabled || settings.backendBaseUrl.isBlank() || settings.gmailAddress.isBlank()) {
            return 0
        }
        val uid = settingsRepository.ensureAnonymousUserId()
        val pending = eventDao.getPendingSyncEvents()
        var syncedCount = 0
        pending.forEach { entity ->
            val remoteId = syncClient.upsertEvent(
                baseUrl = settings.backendBaseUrl,
                userId = uid,
                defaultEmail = settings.gmailAddress,
                notifyHour = settings.notificationHour,
                notifyMinute = settings.notificationMinute,
                languageCode = settings.language.code,
                event = entity.toDomain()
            )
            if (remoteId != null) {
                eventDao.markSynced(entity.id, remoteId)
                syncedCount++
            }
        }
        return syncedCount
    }

    suspend fun seedDefaultMilestonesIfEmpty(vi: Boolean) {
        if (eventDao.count() > 0) return
        val today = LocalDate.now()
        val sample1 = MocEvent(
            title = if (vi) "Kỷ niệm Ngày đầu dùng Mốc" else "First Day with Mốc",
            note = if (vi) "Tờ lịch đầu tiên được xé xuống." else "Your very first tear-off calendar milestone.",
            calendarType = EventCalendarType.SOLAR,
            day = today.dayOfMonth,
            month = today.monthValue,
            year = today.year,
            repeatRule = EventRepeatRule.YEARLY,
            tag = EventTag.MILESTONE,
            eventType = EventType.CUSTOM,
            remindOnDay = true,
            remind1DayBefore = true
        )
        val sample2 = MocEvent(
            title = if (vi) "Giỗ Tổ & Họp Mặt Gia Đình" else "Family Lunar Gathering",
            note = if (vi) "Ví dụ sự kiện lặp lại theo Âm lịch hàng năm." else "Example recurring Vietnamese lunar calendar event.",
            calendarType = EventCalendarType.LUNAR,
            day = 15,
            month = 1,
            year = 2024,
            repeatRule = EventRepeatRule.YEARLY,
            tag = EventTag.MEMORIAL,
            eventType = EventType.LUNAR_MEMORIAL,
            remindOnDay = true,
            remind1DayBefore = true,
            remind1WeekBefore = true
        )
        saveEvent(sample1)
        saveEvent(sample2)
    }
}
