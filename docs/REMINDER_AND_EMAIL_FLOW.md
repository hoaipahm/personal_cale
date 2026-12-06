# Reminder, Notification & Cloud Email Pipeline

Mốc delivers multi-channel event reminders designed to survive app kills, Doze mode, timezone changes, and device reboots, with optional cloud email delivery and unacknowledged fallback notifications.

---

## End-to-End Reminder Flow

```mermaid
sequenceDiagram
    participant User
    participant Repo as EventRepository
    participant Room as MocDatabase
    participant Sched as ReminderScheduler
    participant Alarm as AlarmManager
    participant Recv as ReminderAlarmReceiver
    participant Notif as NotificationHelper
    participant Act as NotificationActionReceiver
    participant FbWork as FallbackEmailCheckWorker
    participant Sync as BackendSyncClient
    participant CF as Cloud Functions

    User->>Repo: Save Event (Solar or Lunar)
    Repo->>Room: Insert / Update EventEntity
    Repo->>Sched: scheduleForEvent(event, settings)
    Sched->>Alarm: setExactAndAllowWhileIdle(...) for 0d / 1d / 7d / 30d

    opt emailSyncEnabled & valid URL & recipient
        Repo->>Sync: POST /syncEvent
        Sync->>CF: Upsert synced event document
    end

    Alarm-->>Recv: Trigger on exact date/time
    Recv->>Notif: Show localized push notification
    Recv->>Sched: Enqueue ReminderRescheduleWorker

    opt emailSyncEnabled
        Recv->>FbWork: Enqueue with delay = fallbackEmailDelayHours (1–24h)
    end

    alt User taps "Done"
        User->>Act: ACTION_REMINDER_DONE
        Act->>Room: markAcknowledged(eventId, now)
        Note over FbWork: Later checks acknowledgedAtMillis >= triggeredAtMillis -> skips email
    else User taps "Snooze"
        User->>Act: SNOOZE_1H / EVENING (19:00) / MORNING (08:30)
        Act->>Alarm: Schedule snoozed ReminderAlarmReceiver
    else Unacknowledged after fallback window
        FbWork->>Sync: POST /triggerFallbackEmail
        Sync->>CF: Deliver "[Mốc · FALLBACK]" retro email
    end
```

---

## Local Push Scheduling Details

### Multi-Offset Resolution (`ReminderScheduler`)
1. Cancels existing PendingIntents for the event (`requestCodeFor(eventId, 0..3)`), skipping canceled or soft-deleted events.
2. Resolves `event.nextOccurrence(today)` in the active calendar (`SOLAR` or UTC+7 `LUNAR` with leap-month awareness).
3. Computes trigger time from `event.customTimeMinutes` or global `settings.notificationHour:notificationMinute`.
4. Schedules alarms for each enabled offset (`remindOnDay` = 0d, `remind1DayBefore` = 1d, `remind1WeekBefore` = 7d, `remind1MonthBefore` = 30d) using `AlarmManager.setExactAndAllowWhileIdle()` when permitted (`canScheduleExactAlarms()` on Android 12+), or `setAndAllowWhileIdle()` otherwise.

### Persistence Across Reboots & OEM Killers
- **`BootCompletedReceiver`** listens for:
  - `android.intent.action.BOOT_COMPLETED`
  - `android.intent.action.MY_PACKAGE_REPLACED`
  - `android.intent.action.TIME_CHANGED`
  - `android.intent.action.TIMEZONE_CHANGED`
  - `android.intent.action.DATE_CHANGED`
  and enqueues `ReminderRescheduleWorker` alongside updating all home screen widgets (`MocWidgetUpdater.updateAllWidgetsAsync`).
- **`ReminderScheduler.ensureDailyPeriodicWork()`** keeps a 12-hour `PeriodicWorkRequest` (`ReminderRescheduleWorker`) scheduled via `WorkManager` to recalculate recurring events and flush `syncPendingEvents()`.
- **`BatteryOptimizationHelper` & `HealthCheckScreen`** check `areNotificationsEnabled()`, `canScheduleExactAlarms()`, `isIgnoringBatteryOptimizations()`, and surface manufacturer-specific autostart shortcuts (`Xiaomi/Redmi/Poco`, `Oppo/Realme`, `Vivo`, `Huawei/Honor`, `Samsung`).

---

## Cloud Email Backend (`backend/functions/src/`)

### Endpoints & Scheduled Jobs (`index.ts`)

| Export | Trigger | Purpose |
| --- | --- | --- |
| `syncEvent` | `POST` HTTPS | Validates payload, recipients & rate limit (`120 / 10m` per user), stores event in `store` |
| `deleteEvent` | `POST` HTTPS | Removes synced event by `(userId, remoteId)` |
| `sendTestEmail` | `POST` HTTPS | Sends localized retro tear-off test email (`10 / 10m` rate limit), honors unsubscribe list |
| `triggerFallbackEmail` | `POST` HTTPS | Sends immediate fallback email when local push goes unacknowledged (`20 / 10m` limit) |
| `unsubscribe` | `GET` / `POST` | Consumes random token and records SHA-256 email hash in opt-out registry |
| `dispatchScheduledReminders` | Every `15 minutes` (or `60s` tick in emulator) | Evaluates solar and UTC+7 `solarToLunar` matches in target timezone `[targetMinutes, targetMinutes + 15)` |
| `cleanupOldSentLogs` | Every `24 hours` | Prunes idempotency send logs older than 30 days |

### Idempotency & Data Storage (`store.ts`)
- **Production (`FirestoreDataStore`):** Uses Firestore collections (`moc_events`, `moc_sent_logs`, `moc_rate_limits`, `moc_unsubscribe_tokens`, `moc_unsubscribed_emails`) and `db.runTransaction()` on deterministic `logId = "${userId}_${remoteId}_${targetIso}_${offset}_${recHash}"` so a single reminder offset never emails the same recipient twice.
- **Local Emulator Mode (`LocalJsonDataStore`):** Automatically activates when `FUNCTIONS_EMULATOR === "true"` and Firestore Emulator is unavailable (for example, on hosts with JDK 17 instead of JDK 21+), persisting state cleanly in `backend/functions/local_db.json`.

### Email Delivery & URL Hygiene
- **Providers (`sendRetroEmail`):** Uses SendGrid (`SENDGRID_API_KEY`) if present, otherwise Gmail SMTP via `nodemailer` (`GMAIL_SENDER_USER` + `GMAIL_APP_PASSWORD`). In Functions Emulator mode without credentials, writes a rendered HTML preview into `backend/functions/local_outbox/` and returns HTTP `503`.
- **Transport Security (`BackendSyncClient.sanitizeBaseUrl` + `network_security_config.xml`):**
  - Release builds (`!BuildConfig.DEBUG`) strictly allow `https://` URLs only and block global cleartext traffic.
  - Debug builds additionally allow `http://10.0.2.2`, `http://127.0.0.1`, and `http://localhost` for testing against the local Firebase Functions emulator.
