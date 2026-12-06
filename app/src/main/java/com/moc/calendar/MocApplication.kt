package com.moc.calendar

import android.app.Application
import android.content.Context
import com.moc.calendar.core.media.SoundscapeEngine
import com.moc.calendar.core.media.VoiceNoteHelper
import com.moc.calendar.data.event.EventRepository
import com.moc.calendar.data.holiday.HolidayRepository
import com.moc.calendar.data.local.MocDatabase
import com.moc.calendar.data.settings.SettingsRepository
import com.moc.calendar.data.sync.BackendSyncClient
import com.moc.calendar.notifications.NotificationHelper
import com.moc.calendar.notifications.ReminderScheduler
import com.moc.calendar.notifications.SoundEffectPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(application: Application) {
    val appContext: Context = application.applicationContext
    val database: MocDatabase by lazy { MocDatabase.getInstance(application) }
    val settingsRepository: SettingsRepository by lazy { SettingsRepository(application) }
    val holidayRepository: HolidayRepository by lazy { HolidayRepository(database.holidayDao()) }
    val reminderScheduler: ReminderScheduler by lazy { ReminderScheduler(application) }
    val syncClient: BackendSyncClient by lazy { BackendSyncClient() }
    val eventRepository: EventRepository by lazy {
        EventRepository(
            eventDao = database.eventDao(),
            settingsRepository = settingsRepository,
            reminderScheduler = reminderScheduler,
            syncClient = syncClient
        )
    }
    val soundEffectPlayer: SoundEffectPlayer by lazy { SoundEffectPlayer(application) }
    val soundscapeEngine: SoundscapeEngine by lazy { SoundscapeEngine() }
    val voiceNoteHelper: VoiceNoteHelper by lazy { VoiceNoteHelper(application) }
}

class MocApplication : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        appScope.launch {
            NotificationHelper.ensureChannel(this@MocApplication)
            container.reminderScheduler.ensureDailyPeriodicWork()
        }
    }
}
