package com.moc.calendar.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.moc.calendar.domain.calendar.SecondaryCalendarSystem
import com.moc.calendar.domain.world.CountryCatalog
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.security.MessageDigest
import java.time.DayOfWeek
import java.util.Locale
import java.util.UUID

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "moc_settings")

enum class AppLanguage(
    val code: String,
    val bcp47Tag: String,
    val shortChip: String,
    val nativeName: String
) {
    VI("vi", "vi", "VI", "Tiếng Việt"),
    EN("en", "en", "EN", "English"),
    FR("fr", "fr", "FR", "Français"),
    ZH_HANS("zh-Hans", "zh-CN", "ZH", "简体中文"),
    ZH_HANT("zh-Hant", "zh-TW", "繁中", "繁體中文"),
    JA("ja", "ja", "JA", "日本語"),
    NL_BE("nl-BE", "nl-BE", "NL", "Nederlands (België)"),
    DE("de", "de", "DE", "Deutsch");

    fun toLocale(): Locale = when (this) {
        VI -> Locale.forLanguageTag("vi")
        EN -> Locale.ENGLISH
        FR -> Locale.FRENCH
        ZH_HANS -> Locale.SIMPLIFIED_CHINESE
        ZH_HANT -> Locale.TRADITIONAL_CHINESE
        JA -> Locale.JAPANESE
        NL_BE -> Locale.forLanguageTag("nl-BE")
        DE -> Locale.GERMAN
    }

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: EN

        fun fromTag(tag: String?): AppLanguage {
            val clean = tag?.trim()?.lowercase(Locale.ROOT).orEmpty()
            return when {
                clean.startsWith("vi") -> VI
                clean.startsWith("fr") -> FR
                clean.contains("hant") || clean == "zh-tw" || clean == "zh-hk" -> ZH_HANT
                clean.startsWith("zh") -> ZH_HANS
                clean.startsWith("ja") -> JA
                clean.startsWith("nl") -> NL_BE
                clean.startsWith("de") -> DE
                else -> EN
            }
        }

        fun fromSystemLocale(locale: Locale = Locale.getDefault()): AppLanguage {
            val lang = locale.language.lowercase(Locale.ROOT)
            val script = locale.script.lowercase(Locale.ROOT)
            val country = locale.country.uppercase(Locale.ROOT)
            return when {
                lang == "vi" -> VI
                lang == "fr" -> FR
                lang == "ja" -> JA
                lang == "nl" -> NL_BE
                lang == "de" -> DE
                lang == "zh" && (script == "hant" || country in setOf("TW", "HK", "MO")) -> ZH_HANT
                lang == "zh" -> ZH_HANS
                lang == "en" -> EN
                country == "VN" -> VI
                else -> EN
            }
        }
    }
}

enum class WeekStartPreference {
    AUTO, MONDAY, SUNDAY, SATURDAY;

    fun resolve(countryDefault: DayOfWeek): DayOfWeek = when (this) {
        AUTO -> countryDefault
        MONDAY -> DayOfWeek.MONDAY
        SUNDAY -> DayOfWeek.SUNDAY
        SATURDAY -> DayOfWeek.SATURDAY
    }
}

enum class DarkModePreference { SYSTEM, LIGHT, DARK }

enum class SoundscapeTrack { NONE, PAPER_RAIN, TYPEWRITER_ROOM, WARM_VINYL, NIGHT_CRICKETS }

data class UserSettings(
    val gmailAddress: String = "",
    val notificationHour: Int = 8,
    val notificationMinute: Int = 0,
    val fallbackEmailDelayHours: Int = 3,
    val defaultCountryCode: String = CountryCatalog.defaultHomeCountryCode(),
    val activeWorldCountryCode: String = CountryCatalog.defaultHomeCountryCode(),
    val language: AppLanguage = AppLanguage.fromSystemLocale(),
    val weekStartPreference: WeekStartPreference = WeekStartPreference.AUTO,
    val soundEnabled: Boolean = true,
    val darkMode: DarkModePreference = DarkModePreference.SYSTEM,
    val reduceMotionOverride: Boolean = false,
    val useCjkNumerals: Boolean = false,
    val showDailyContent: Boolean = true,
    val showLunarTraditionTooltip: Boolean = true,
    val auspiciousHoursEnabled: Boolean = false,
    val secondaryCalendarSystem: SecondaryCalendarSystem = SecondaryCalendarSystem.NONE,
    val appLockEnabled: Boolean = false,
    val appLockPinHash: String = "",
    val useBiometricLock: Boolean = true,
    val selectedSoundscape: SoundscapeTrack = SoundscapeTrack.NONE,
    val soundscapeVolume: Float = 0.5f,
    val emailSyncEnabled: Boolean = false,
    val backendBaseUrl: String = "",
    val anonymousUserId: String = ""
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val GMAIL_ADDRESS = stringPreferencesKey("gmail_address")
        val NOTIFICATION_HOUR = intPreferencesKey("notification_hour")
        val NOTIFICATION_MINUTE = intPreferencesKey("notification_minute")
        val FALLBACK_DELAY_HOURS = intPreferencesKey("fallback_delay_hours")
        val DEFAULT_COUNTRY = stringPreferencesKey("default_country_code")
        val ACTIVE_WORLD_COUNTRY = stringPreferencesKey("active_world_country_code")
        val LANGUAGE = stringPreferencesKey("language")
        val WEEK_START = stringPreferencesKey("week_start")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val DARK_MODE = stringPreferencesKey("dark_mode")
        val REDUCE_MOTION = booleanPreferencesKey("reduce_motion_override")
        val USE_CJK_NUMERALS = booleanPreferencesKey("use_cjk_numerals")
        val SHOW_DAILY_CONTENT = booleanPreferencesKey("show_daily_content")
        val SHOW_LUNAR_TOOLTIP = booleanPreferencesKey("show_lunar_tooltip")
        val AUSPICIOUS_HOURS = booleanPreferencesKey("auspicious_hours")
        val SECONDARY_CALENDAR = stringPreferencesKey("secondary_calendar")
        val APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
        val APP_LOCK_PIN_HASH = stringPreferencesKey("app_lock_pin_hash")
        val USE_BIOMETRIC = booleanPreferencesKey("use_biometric")
        val SOUNDSCAPE_TRACK = stringPreferencesKey("soundscape_track")
        val SOUNDSCAPE_VOL = floatPreferencesKey("soundscape_vol")
        val EMAIL_SYNC_ENABLED = booleanPreferencesKey("email_sync_enabled")
        val BACKEND_BASE_URL = stringPreferencesKey("backend_base_url")
        val ANON_USER_ID = stringPreferencesKey("anon_user_id")
    }

    val settingsFlow: Flow<UserSettings> = context.settingsDataStore.data.map { prefs ->
        val defaultCountry = prefs[Keys.DEFAULT_COUNTRY] ?: CountryCatalog.defaultHomeCountryCode()
        UserSettings(
            gmailAddress = prefs[Keys.GMAIL_ADDRESS] ?: "",
            notificationHour = prefs[Keys.NOTIFICATION_HOUR] ?: 8,
            notificationMinute = prefs[Keys.NOTIFICATION_MINUTE] ?: 0,
            fallbackEmailDelayHours = prefs[Keys.FALLBACK_DELAY_HOURS] ?: 3,
            defaultCountryCode = defaultCountry,
            activeWorldCountryCode = prefs[Keys.ACTIVE_WORLD_COUNTRY] ?: defaultCountry,
            language = prefs[Keys.LANGUAGE]?.let { AppLanguage.fromCode(it) } ?: AppLanguage.fromSystemLocale(),
            weekStartPreference = prefs[Keys.WEEK_START]?.let { runCatching { WeekStartPreference.valueOf(it) }.getOrNull() } ?: WeekStartPreference.AUTO,
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            darkMode = prefs[Keys.DARK_MODE]?.let { runCatching { DarkModePreference.valueOf(it) }.getOrNull() } ?: DarkModePreference.SYSTEM,
            reduceMotionOverride = prefs[Keys.REDUCE_MOTION] ?: false,
            useCjkNumerals = prefs[Keys.USE_CJK_NUMERALS] ?: false,
            showDailyContent = prefs[Keys.SHOW_DAILY_CONTENT] ?: true,
            showLunarTraditionTooltip = prefs[Keys.SHOW_LUNAR_TOOLTIP] ?: true,
            auspiciousHoursEnabled = prefs[Keys.AUSPICIOUS_HOURS] ?: false,
            secondaryCalendarSystem = prefs[Keys.SECONDARY_CALENDAR]?.let { runCatching { SecondaryCalendarSystem.valueOf(it) }.getOrNull() } ?: SecondaryCalendarSystem.NONE,
            appLockEnabled = prefs[Keys.APP_LOCK_ENABLED] ?: false,
            appLockPinHash = prefs[Keys.APP_LOCK_PIN_HASH] ?: "",
            useBiometricLock = prefs[Keys.USE_BIOMETRIC] ?: true,
            selectedSoundscape = prefs[Keys.SOUNDSCAPE_TRACK]?.let { runCatching { SoundscapeTrack.valueOf(it) }.getOrNull() } ?: SoundscapeTrack.NONE,
            soundscapeVolume = prefs[Keys.SOUNDSCAPE_VOL] ?: 0.5f,
            emailSyncEnabled = prefs[Keys.EMAIL_SYNC_ENABLED] ?: false,
            backendBaseUrl = prefs[Keys.BACKEND_BASE_URL] ?: "",
            anonymousUserId = prefs[Keys.ANON_USER_ID] ?: ""
        )
    }

    suspend fun getSettingsOnce(): UserSettings = settingsFlow.first()

    suspend fun ensureAnonymousUserId(): String {
        val current = getSettingsOnce().anonymousUserId
        if (current.isNotBlank()) return current
        val generated = "moc_" + UUID.randomUUID().toString().replace("-", "").take(16)
        context.settingsDataStore.edit { it[Keys.ANON_USER_ID] = generated }
        return generated
    }

    suspend fun updateGmailAddress(email: String) = context.settingsDataStore.edit { it[Keys.GMAIL_ADDRESS] = email.trim() }

    suspend fun updateNotificationTime(hour: Int, minute: Int) = context.settingsDataStore.edit {
        it[Keys.NOTIFICATION_HOUR] = hour.coerceIn(0, 23)
        it[Keys.NOTIFICATION_MINUTE] = minute.coerceIn(0, 59)
    }

    suspend fun updateFallbackDelayHours(hours: Int) = context.settingsDataStore.edit {
        it[Keys.FALLBACK_DELAY_HOURS] = hours.coerceIn(1, 24)
    }

    suspend fun updateDefaultCountry(code: String) = context.settingsDataStore.edit { it[Keys.DEFAULT_COUNTRY] = code.uppercase(Locale.ROOT) }

    suspend fun setActiveWorldCountry(code: String) = context.settingsDataStore.edit { it[Keys.ACTIVE_WORLD_COUNTRY] = code.uppercase(Locale.ROOT) }

    suspend fun exitWorldModeToHome() {
        val home = getSettingsOnce().defaultCountryCode
        setActiveWorldCountry(home)
    }

    suspend fun updateLanguage(language: AppLanguage) = context.settingsDataStore.edit { it[Keys.LANGUAGE] = language.code }
    suspend fun updateWeekStart(pref: WeekStartPreference) = context.settingsDataStore.edit { it[Keys.WEEK_START] = pref.name }
    suspend fun updateSoundEnabled(enabled: Boolean) = context.settingsDataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    suspend fun updateDarkMode(mode: DarkModePreference) = context.settingsDataStore.edit { it[Keys.DARK_MODE] = mode.name }
    suspend fun updateReduceMotion(enabled: Boolean) = context.settingsDataStore.edit { it[Keys.REDUCE_MOTION] = enabled }
    suspend fun updateUseCjkNumerals(enabled: Boolean) = context.settingsDataStore.edit { it[Keys.USE_CJK_NUMERALS] = enabled }
    suspend fun updateShowDailyContent(enabled: Boolean) = context.settingsDataStore.edit { it[Keys.SHOW_DAILY_CONTENT] = enabled }
    suspend fun updateShowLunarTraditionTooltip(enabled: Boolean) = context.settingsDataStore.edit { it[Keys.SHOW_LUNAR_TOOLTIP] = enabled }
    suspend fun updateAuspiciousHours(enabled: Boolean) = context.settingsDataStore.edit { it[Keys.AUSPICIOUS_HOURS] = enabled }
    suspend fun updateSecondaryCalendar(sys: SecondaryCalendarSystem) = context.settingsDataStore.edit { it[Keys.SECONDARY_CALENDAR] = sys.name }
    suspend fun updateSoundscape(track: SoundscapeTrack, volume: Float) = context.settingsDataStore.edit {
        it[Keys.SOUNDSCAPE_TRACK] = track.name
        it[Keys.SOUNDSCAPE_VOL] = volume.coerceIn(0f, 1f)
    }

    suspend fun updateAppLock(enabled: Boolean, rawPin: String?, useBiometric: Boolean) {
        context.settingsDataStore.edit {
            it[Keys.APP_LOCK_ENABLED] = enabled
            it[Keys.USE_BIOMETRIC] = useBiometric
            if (!rawPin.isNullOrBlank()) {
                it[Keys.APP_LOCK_PIN_HASH] = hashPin(rawPin)
            }
        }
    }

    suspend fun updateEmailSync(enabled: Boolean, backendUrl: String) = context.settingsDataStore.edit {
        it[Keys.EMAIL_SYNC_ENABLED] = enabled
        it[Keys.BACKEND_BASE_URL] = backendUrl.trim()
    }

    companion object {
        fun hashPin(pin: String): String {
            val digest = MessageDigest.getInstance("SHA-256").digest(("moc_salt_$pin").toByteArray(Charsets.UTF_8))
            return digest.joinToString("") { "%02x".format(it) }
        }
    }
}
