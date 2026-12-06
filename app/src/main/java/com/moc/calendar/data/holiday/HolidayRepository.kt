package com.moc.calendar.data.holiday

import com.moc.calendar.data.local.CachedHolidayEntity
import com.moc.calendar.data.local.CachedHolidayYearEntity
import com.moc.calendar.data.local.HolidayDao
import com.moc.calendar.domain.holiday.BuiltInHolidayFallback
import com.moc.calendar.domain.holiday.HolidayCategory
import com.moc.calendar.domain.holiday.HolidayItem
import com.moc.calendar.domain.holiday.MovingHolidaysEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.time.LocalDate
import java.util.concurrent.TimeUnit

@Serializable
private data class NagerHolidayDto(
    val date: String,
    val localName: String,
    val name: String,
    val countryCode: String,
    val global: Boolean = true,
    val types: List<String> = emptyList()
)

data class HolidayLoadResult(
    val holidays: List<HolidayItem>,
    val fromCache: Boolean,
    val offlineFallback: Boolean,
    val errorMessage: String? = null
)

class HolidayRepository(
    private val holidayDao: HolidayDao,
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val cacheTtlMillis = 14L * 24 * 60 * 60 * 1000

    fun observeHolidays(countryCode: String, year: Int): Flow<List<HolidayItem>> {
        val code = countryCode.uppercase()
        return holidayDao.observeHolidays(code, year).map { entities ->
            if (entities.isEmpty()) {
                localCombinedHolidays(code, year)
            } else {
                entities.map { it.toDomain() }
            }
        }
    }

    fun observeCachedKeys(): Flow<Set<String>> =
        holidayDao.observeCachedKeys().map { it.toSet() }

    suspend fun getHolidaysOnce(countryCode: String, year: Int): List<HolidayItem> {
        val code = countryCode.uppercase()
        val cached = holidayDao.getHolidaysOnce(code, year)
        return if (cached.isNotEmpty()) cached.map { it.toDomain() } else localCombinedHolidays(code, year)
    }

    suspend fun ensureHolidaysLoaded(
        countryCode: String,
        year: Int,
        forceRefresh: Boolean = false
    ): HolidayLoadResult = withContext(Dispatchers.IO) {
        val code = countryCode.uppercase()
        if (year !in 1900..2100) {
            return@withContext HolidayLoadResult(emptyList(), fromCache = false, offlineFallback = true)
        }

        val existingMeta = holidayDao.getYearCacheMeta(code, year)
        val cached = holidayDao.getHolidaysOnce(code, year)
        val now = System.currentTimeMillis()
        val isFresh = existingMeta != null && (now - existingMeta.fetchedAtMillis) < cacheTtlMillis

        if (!forceRefresh && isFresh && cached.isNotEmpty()) {
            return@withContext HolidayLoadResult(
                holidays = cached.map { it.toDomain() },
                fromCache = true,
                offlineFallback = false
            )
        }

        val localDefaults = localCombinedHolidays(code, year)
        val fetchedRemote = fetchFromNagerApi(code, year)
        if (fetchedRemote != null) {
            val merged = mergeHolidays(code, fetchedRemote, localDefaults)
            val entities = merged.map { it.toEntity(year, now) }
            holidayDao.replaceHolidaysForCountryYear(
                countryCode = code,
                year = year,
                items = entities,
                meta = CachedHolidayYearEntity(
                    countryCode = code,
                    year = year,
                    fetchedAtMillis = now,
                    source = "nager+moving+builtin"
                )
            )
            return@withContext HolidayLoadResult(
                holidays = merged,
                fromCache = false,
                offlineFallback = false
            )
        }

        if (cached.isNotEmpty()) {
            return@withContext HolidayLoadResult(
                holidays = cached.map { it.toDomain() },
                fromCache = true,
                offlineFallback = true
            )
        }

        if (localDefaults.isNotEmpty()) {
            holidayDao.replaceHolidaysForCountryYear(
                countryCode = code,
                year = year,
                items = localDefaults.map { it.toEntity(year, now) },
                meta = CachedHolidayYearEntity(code, year, now, "local+moving")
            )
        }
        return@withContext HolidayLoadResult(
            holidays = localDefaults,
            fromCache = false,
            offlineFallback = true
        )
    }

    private fun localCombinedHolidays(countryCode: String, year: Int): List<HolidayItem> {
        val builtIn = BuiltInHolidayFallback.holidaysForCountryAndYear(countryCode, year)
        val moving = MovingHolidaysEngine.localMovingHolidays(countryCode, year)
        return (builtIn + moving)
            .distinctBy { it.date to it.englishName.lowercase() }
            .sortedBy { it.date }
    }

    private fun fetchFromNagerApi(countryCode: String, year: Int): List<HolidayItem>? {
        val url = "https://date.api.nager.at/api/v3/PublicHolidays/$year/$countryCode"
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .header("User-Agent", "MocCalendarAndroid/1.2")
            .build()

        return runCatching {
            client.newCall(request).execute().use { response ->
                if (response.code == 204 || response.code == 404) {
                    return@use emptyList()
                }
                if (!response.isSuccessful) return@use null
                val body = response.body?.string().orEmpty()
                if (body.isBlank()) return@use emptyList()
                val dtos = json.decodeFromString<List<NagerHolidayDto>>(body)
                dtos.mapNotNull { dto ->
                    val parsedDate = runCatching { LocalDate.parse(dto.date) }.getOrNull() ?: return@mapNotNull null
                    val category = when {
                        dto.types.any { it.equals("Bank", ignoreCase = true) } -> HolidayCategory.BANK
                        dto.types.any { it.equals("Public", ignoreCase = true) } -> HolidayCategory.PUBLIC
                        else -> HolidayCategory.OBSERVANCE
                    }
                    HolidayItem(
                        date = parsedDate,
                        countryCode = countryCode,
                        localName = dto.localName,
                        englishName = dto.name,
                        category = category,
                        isGlobal = dto.global
                    )
                }
            }
        }.getOrNull()
    }

    private fun mergeHolidays(
        countryCode: String,
        remote: List<HolidayItem>,
        local: List<HolidayItem>
    ): List<HolidayItem> {
        if (countryCode == "VN" && local.isNotEmpty()) {
            val map = linkedMapOf<Pair<LocalDate, String>, HolidayItem>()
            local.forEach { map[it.date to it.englishName.lowercase()] = it }
            remote.forEach { item ->
                if (local.none { it.date == item.date }) {
                    map[item.date to item.englishName.lowercase()] = item
                }
            }
            return map.values.sortedBy { it.date }
        }
        return (remote + local)
            .distinctBy { it.date to it.englishName.lowercase() }
            .sortedBy { it.date }
    }

    private fun CachedHolidayEntity.toDomain(): HolidayItem = HolidayItem(
        date = LocalDate.parse(dateIso),
        countryCode = countryCode,
        localName = localName,
        englishName = englishName,
        category = runCatching { HolidayCategory.valueOf(category) }.getOrDefault(HolidayCategory.PUBLIC),
        isGlobal = isGlobal
    )

    private fun HolidayItem.toEntity(year: Int, now: Long): CachedHolidayEntity = CachedHolidayEntity(
        countryCode = countryCode,
        year = year,
        dateIso = date.toString(),
        localName = localName,
        englishName = englishName,
        category = category.name,
        isGlobal = isGlobal,
        fetchedAtMillis = now
    )
}
