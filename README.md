# Mốc — Anniversary Reminder & World Tear-Off Calendar

**Mốc** (`com.moc.calendar`) is an offline-first Android application built with Kotlin and Jetpack Compose, paired with an optional Firebase Cloud Functions email reminder backend. Its visual identity pairs a **retro two-color linocut tear-off calendar sheet** with a **Neo-Brutalist** UI in a warm vintage paper palette.

> **Version:** `2.0.0` (`versionCode = 3`) · **Min SDK:** Android 8.0 (`API 26`) · **Target SDK:** Android 15 (`API 35`)

---

## Download Signed APK (Android)

Ready-to-install signed release build (minified and resource-shrunk with R8):

| Artifact | Size | Download Path | SHA-256 |
| --- | --- | --- | --- |
| **Mốc v2.0.0 Release APK** | `4.39 MB` (`4,603,941` bytes) | [`releases/Moc-v2.0.0-release.apk`](releases/Moc-v2.0.0-release.apk) | `B1C201AE5C991A5FA87958B1496105D612E8FF5F849F24CE1E67E2723203341E` |
| **Checksums & Signing Info** | — | [`releases/CHECKSUMS.txt`](releases/CHECKSUMS.txt) | — |

- Signing scheme: `APK Signature Scheme v2` (`RSA 2048-bit`)
- Certificate SHA-256: `a85ae1b48359ab5da0e2477fa33c2c8428cece3d77bc11f3036810474c5477ca`
- Certificate DN: `CN=Moc Calendar, OU=Mobile, O=Moc Studio, L=Hanoi, C=VN`

---

## Key Features

### 1. Tear-Off Today Sheet & Gestures
- Daily desk calendar sheet with hanging bar, perforated tear strip, corner curl, paper grain, stencil date typography, sunrise/sunset/day-length calculation (`SolarAstronomy`), Vietnamese lunar day/month, Can Chi (`day`/`month`/`year`), and 24 Solar Terms (`Tiết khí`).
- Interactive drag/tap peel animation (`TearOffCalendarSheet`) to tear forward or flip back, plus shareable image sheet export via `TearSheetShareRenderer` + `FileProvider`.

### 2. Dual Calendar (1900–2100, Offline UTC+7)
- **Day**, **Month**, and **Year** views showing Gregorian and Vietnamese Lunar dates simultaneously, highlighting lunar 1st, 15th, leap months, weekends, holidays, and personal events.
- Fast year/month jump picker (`1900–2100`) and optional secondary calendar overlay (`SecondaryCalendars`).

### 3. World Calendar Mode & Country Comparison
- Built-in ISO-3166 country catalog (`CountryCatalog`) with country-specific week starts, weekend rules, capitals, and time zones.
- Live public holiday fetching via [Nager.Date API v3](https://date.api.nager.at) cached in Room with a **14-day TTL** (`HolidayRepository`), merged with `MovingHolidaysEngine` and `BuiltInHolidayFallback` for offline use.
- **Compare Countries** screen for comparing public holidays and local working hours across saved country presets.

### 4. Anniversary Events & Multi-Channel Reminders
- Create events anchored to **Gregorian** or **Vietnamese Lunar** dates (with leap month handling) and repeat rules (`NONE`, `YEARLY`, `MONTHLY`, `CUSTOM`).
- Multi-offset reminders: **on the day**, **1 day before**, **1 week before**, **1 month before**, and custom notification time.
- Exact local alarms (`AlarmManager`) backed by `WorkManager` periodic/boot rescheduling (`BootCompletedReceiver`, `ReminderRescheduleWorker`), actionable push notifications (`Done`, `Snooze 1h`, `Snooze Evening 19:00`, `Snooze Morning 08:30`, `Open note`), and automatic **unacknowledged fallback email** (`FallbackEmailCheckWorker`).
- Optional multi-recipient retro tear-off email delivery via Firebase Cloud Functions (`SendGrid` or `Gmail SMTP`).

### 5. Personal Productivity Hub (`More` Tab)
- **Countdowns**, **Habit Tracker**, **Focus Timer**, **Daily Notes** (with optional photo/voice/link), **Date Tools** (Solar ⇄ Lunar converter, Can Chi, date math, time zones), **Letters to the Future**, **Soundscape**, **JSON/DB Backup & Export**, **PIN / Biometric App Lock**, **Reminder Health Check**, and **Settings**.

### 6. 8-Language Localization (Offline Subset Fonts)
- Instant runtime language switching via `AppCompatDelegate` across **8 locales**:
  `VI` (`vi`), `EN` (`en`), `FR` (`fr`), `ZH` (`zh-CN`), `繁中` (`zh-TW`), `JA` (`ja`), `NL` (`nl-BE`), `DE` (`de`).
- Verified at compile/build time by the Gradle `checkTranslationCompleteness` task (`327` strings + `2` plurals per locale).

---

## Repository Structure

```text
calendar/
├── app/
│   ├── build.gradle.kts              # Android app build config, R8, signing & l10n gate
│   ├── proguard-rules.pro            # Keep rules for Serialization, Room, Workers, Widgets
│   ├── schemas/                      # Exported Room schema JSON (v1, v2)
│   └── src/
│       ├── main/java/com/moc/calendar/
│       │   ├── MocApplication.kt     # Lazy AppContainer & background initialization
│       │   ├── MainActivity.kt       # Compose root, 5-tab bar, deep links, app lock
│       │   ├── core/                 # i18n, bundled localization helpers, security, media
│       │   ├── data/                 # Room DB/DAOs/Entities, DataStore, Repositories, Sync
│       │   ├── domain/               # Lunar math, NOAA solar math, holidays, events, world
│       │   ├── notifications/        # AlarmManager scheduler, receivers, WorkManager workers
│       │   ├── ui/                   # ViewModel, Neo-Brutalist theme, components & screens
│       │   └── widgets/              # Small tear-off, medium tear-off & countdown widgets
│       ├── main/res/                 # Offline subset fonts, raw WAV audio, 8 locales, XML
│       └── test/                     # JUnit unit tests (Lunar, Domain, I18n, Engines/DB)
├── backend/
│   ├── firebase.json                 # Functions & local emulator configuration
│   └── functions/                    # TypeScript Cloud Functions + local JSON fallback store
├── docs/
│   ├── ARCHITECTURE.md               # System design, Room v2 schema, engines & UI graph
│   ├── REMINDER_AND_EMAIL_FLOW.md    # Alarms, WorkManager, fallback & Cloud email pipelines
│   └── CONFIGURATION_AND_BUILD.md    # SDK, keystore signing, .env & local emulator setup
├── releases/
│   ├── Moc-v2.0.0-release.apk        # Signed Release APK (R8 enabled)
│   └── CHECKSUMS.txt                 # SHA-256 verification hashes
├── build.gradle.kts
├── gradle.properties
├── settings.gradle.kts
└── .gitignore
```

---

## Documentation

- [Architecture & Domain Engines](docs/ARCHITECTURE.md)
- [Reminder & Cloud Email Flow](docs/REMINDER_AND_EMAIL_FLOW.md)
- [Configuration, Signing & Build Guide](docs/CONFIGURATION_AND_BUILD.md)

---

## Quick Start (Developers)

```bash
# 1. Configure Android SDK path in local.properties (gitignored)
#    sdk.dir=/path/to/Android/Sdk

# 2. Run localization completeness check + unit tests + build debug APK (Gradle 8.9)
gradle checkTranslationCompleteness testDebugUnitTest assembleDebug

# 3. Build signed & R8-shrunk Release APK (requires keystore.properties or MOC_KEYSTORE_* env vars)
gradle testReleaseUnitTest assembleRelease bundleRelease
```
