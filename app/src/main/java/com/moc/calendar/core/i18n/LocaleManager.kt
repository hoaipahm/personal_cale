package com.moc.calendar.core.i18n

import android.content.Context
import android.content.res.Configuration
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.moc.calendar.data.settings.AppLanguage
import java.util.Locale

/**
 * Wraps Android per-app locale switching (AppCompatDelegate + LocaleListCompat)
 * so switching any of the 7+ languages updates Compose UI, resources, plurals,
 * and system per-app language settings immediately without restarting or losing state.
 */
object LocaleManagerHelper {

    fun applyLanguage(language: AppLanguage) {
        val localeList = LocaleListCompat.forLanguageTags(language.bcp47Tag)
        AppCompatDelegate.setApplicationLocales(localeList)
    }

    fun resolveInitialLanguage(): AppLanguage {
        val appLocales = AppCompatDelegate.getApplicationLocales()
        if (!appLocales.isEmpty) {
            val tag = appLocales.toLanguageTags()
            return AppLanguage.fromTag(tag)
        }
        val sys = Locale.getDefault()
        return AppLanguage.fromSystemLocale(sys)
    }

    fun createLocalizedContext(base: Context, language: AppLanguage): Context {
        val locale = language.toLocale()
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        return base.createConfigurationContext(config)
    }
}
