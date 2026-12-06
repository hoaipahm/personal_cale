# Architecture & Technical Design

This document describes the module boundaries, persistence layer, domain calculation engines, and UI architecture of **Mốc (`com.moc.calendar`)**.

---

## High-Level System Overview

```mermaid
flowchart TB
    UI["Jetpack Compose UI (5 Tabs + 12 More Modules)"] --> VM["MocViewModel (StateFlow / Coroutines)"]
    VM --> REPO["Repositories (EventRepository, HolidayRepository, SettingsRepository)"]
    VM --> ENG["Offline Domain Engines (Lunar, SolarAstronomy, MovingHolidays, CountryCatalog)"]

    REPO --> ROOM["Room Database v2 (moc_calendar.db)"]
    REPO --> DS["Preferences DataStore (moc_settings)"]
    REPO --> SCHED["ReminderScheduler (AlarmManager + WorkManager)"]
    REPO --> SYNC["BackendSyncClient (OkHttp + HTTPS / Debug Loopback)"]
    REPO --> NAGER["Nager.Date API v3 (date.api.nager.at)"]

    SCHED --> RECV["Receivers & Workers (Alarm / Boot / NotificationAction / FallbackEmail)"]
    SYNC --> CF["Firebase Cloud Functions (TypeScript)"]
    CF --> STORE["Firestore (Production) / local_db.json (Local Emulator)"]
    CF --> MAIL["SendGrid / Gmail SMTP + Local HTML Outbox"]
```

---

## Startup & Dependency Injection

Dependencies are wired manually in `MocApplication.kt` through `AppContainer`:

- `AppContainer` lazily constructs `MocDatabase`, `SettingsRepository`, `HolidayRepository`, `ReminderScheduler`, `BackendSyncClient`, `EventRepository`, and `VoiceAndSoundscapeManager` via `by lazy` so `Application.onCreate()` avoids blocking the main thread on disk I/O.
- `MocApplication.appScope` (`SupervisorJob() + Dispatchers.IO`) ensures the notification channel (`NotificationHelper.ensureChannel`) and periodic 12-hour WorkManager heartbeat (`ReminderScheduler.ensureDailyPeriodicWork`) are registered off the main thread.
- `MocViewModel.uiState` combines 7 reactive flows (`settingsFlow`, `allEventsFlow`, `cachedKeysFlow`, `countersFlow`, `habitsFlow`, `notesFlow`, `lettersFlow` / `comparePresetsFlow`) on `Dispatchers.Default` with `.onStart` default emissions to prevent startup UI stalls.

---

## Persistence Layer (`Room v2` & `DataStore`)

### Room Database (`MocDatabase`, Version `2`)
Exported JSON schemas live under `app/schemas/com.moc.calendar.data.local.MocDatabase/` (`1.json`, `2.json`).

| Table / Entity | Responsibility |
| --- | --- |
| `events` (`EventEntity`) | Gregorian & lunar anniversaries, repeat rules, offsets, JSON attachments/gifts/recipients, ack/delete flags, `remoteId` sync marker |
| `cached_holidays` (`CachedHolidayEntity`) | Country holidays keyed by `countryCode` and `year` |
| `cached_holiday_years` (`CachedHolidayYearEntity`) | 14-day TTL metadata and source tags (`nager+moving+builtin`, `local+moving`) |
| `counters` (`CounterEntity`) | Count-up / countdown trackers optionally linked to events or pinned widgets |
| `habit_definitions` (`HabitEntity`) | Habit catalog entries |
| `habit_checkins` (`HabitCheckinEntity`) | Composite-key (`habitId`, `dateIso`) daily check-ins |
| `daily_notes` (`DailyNoteEntity`) | Date-keyed notes with optional photo URI, voice recording path, and URL |
| `letters_to_future` (`FutureLetterEntity`) | Time-locked letters with `openOnDateIso` and `openedAtMillis` |
| `country_compare_presets` (`ComparePresetEntity`) | Saved multi-country comparison presets |

#### Non-Destructive Schema Migration (`MIGRATION_1_2`)
Before building Room in `MocDatabase.buildDatabase()`, `DatabaseBackupManager.backupBeforeMigrateIfNeeded()` snapshots the SQLite database file if upgrading from v1. `MIGRATION_1_2` adds v2 columns on `events` via `ALTER TABLE` with explicit defaults and creates the 6 new feature tables using `CREATE TABLE IF NOT EXISTS`.

### Preferences (`SettingsRepository` / `moc_settings` DataStore)
Stores language preference (`AppLanguage`), active/default World Country code, week start override (`AUTO` / `MONDAY` / `SUNDAY` / `SATURDAY`), dark mode, reduce-motion accessibility, CJK numeral display, secondary calendar overlay, PIN hash (`SHA-256`) & biometric toggle, soundscape selection, notification time (`hour`/`minute`), fallback email delay (`1–24` hours), Gmail recipient string, `emailSyncEnabled`, Cloud Functions base URL, and generated anonymous `userId`.

---

## Offline Calendar & Astronomical Engines

1. **Vietnamese Lunar Calendar (`VietnameseLunarCalendar` / `LunarDate`):**
   - Pure Kotlin offline implementation based on Hồ Ngọc Đức's UTC+7 (`Asia/Ho_Chi_Minh`) astronomical rules for years `1900–2100`.
   - Computes New Moon (`Sóc`) and Solar Longitude (`Trung khí`) Julian days in UTC+7, accurately resolving leap months (`isLeapMonth`), Can Chi (`Stem-Branch`) for day/month/year, and the 24 Solar Terms (`Tiết khí`).
2. **Solar Astronomy (`SolarAstronomy`):**
   - Computes approximate sunrise, sunset, and day length for the active country's capital coordinates (`capitalLat`, `capitalLon`, `zoneId`).
3. **World Calendars & Holidays (`CountryCatalog`, `MovingHolidaysEngine`, `BuiltInHolidayFallback`, `HolidayRepository`):**
   - Provides ISO-3166 countries with week start day and weekend day pairs.
   - Reads cached holidays first when fresh (`< 14 days`). When online and stale, queries `https://date.api.nager.at/api/v3/PublicHolidays/{year}/{countryCode}`, merges results with computed moving holidays and built-in rules, and persists them in Room. Always falls back gracefully offline.
4. **Secondary Calendars (`SecondaryCalendars`):**
   - Supports side-by-side secondary date metadata on the tear-off sheet and Date Tools.

---

## Navigation, Localization & Packaging

- **Navigation (`MainActivity.kt`):**
  - Adaptive navigation (`MocBottomNavBar` on compact screens, `MocNavigationRail` when `maxWidth >= 700.dp`) across **5 root tabs**:
    `Today` · `Calendar` · `Events` · `World` · `More`
  - **12 More Hub Modules:** `Countdowns`, `Habits`, `Focus`, `Notes`, `DateTools`, `Letters`, `Compare`, `Soundscape`, `Backup`, `HealthCheck`, `Settings`.
  - Deep link intent filter `moc://event` opens straight into the matching event detail/editor.
- **Fonts & Localization:**
  - Bundled offline subsetted TrueType fonts (`Stardos Stencil`, `Oswald`, `IBM Plex Mono`, `Be Vietnam Pro`, `Noto Serif SC`, `Noto Serif JP`) keep CJK + Vietnamese diacritic support 100% offline.
  - Gradle task `checkTranslationCompleteness` validates all string and plural keys on every `preBuild`.
- **R8 & Resource Shrinking:**
  - Release builds enable `isMinifyEnabled = true` and `isShrinkResources = true` with explicit ProGuard rules in `app/proguard-rules.pro` for `@Serializable` DTOs, Room entities/DAOs, `BroadcastReceiver`s, `ListenableWorker`s, and `AppWidgetProvider`s, trimming the APK from `~22.2 MB` (Debug) to `~4.39 MB` (Release).
