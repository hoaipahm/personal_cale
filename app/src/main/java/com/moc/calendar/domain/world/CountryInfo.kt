package com.moc.calendar.domain.world

import com.moc.calendar.data.settings.AppLanguage
import java.time.DayOfWeek
import java.time.ZoneId
import java.util.Locale

data class CountryInfo(
    val code: String,
    val nameEn: String,
    val nameVi: String,
    val localName: String,
    val region: String,
    val flagEmoji: String,
    val weekStart: DayOfWeek,
    val weekendDays: Set<DayOfWeek>,
    val timeZoneId: String,
    val capitalLat: Double,
    val capitalLon: Double,
    val primaryColorsHex: List<Long>
) {
    val zoneId: ZoneId
        get() = runCatching { ZoneId.of(timeZoneId) }.getOrElse { ZoneId.of("UTC") }

    fun displayName(vi: Boolean): String = if (vi) nameVi else nameEn

    fun displayName(language: AppLanguage): String = when (language) {
        AppLanguage.VI -> nameVi
        AppLanguage.EN -> nameEn
        else -> Locale("", code).getDisplayCountry(language.toLocale()).ifBlank { nameEn }
    }
}
