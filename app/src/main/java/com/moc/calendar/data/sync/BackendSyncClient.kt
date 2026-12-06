package com.moc.calendar.data.sync

import com.moc.calendar.BuildConfig
import com.moc.calendar.domain.event.EmailRecipient
import com.moc.calendar.domain.event.MocEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.TimeZone
import java.util.concurrent.TimeUnit

@Serializable
data class SyncEventPayload(
    val userId: String,
    val recipientEmail: String,
    val recipients: List<EmailRecipient> = emptyList(),
    val localEventId: Long,
    val remoteId: String? = null,
    val title: String,
    val note: String,
    val calendarType: String,
    val day: Int,
    val month: Int,
    val year: Int,
    val isLeapMonth: Boolean,
    val repeatRule: String,
    val customRepeatDays: Int? = null,
    val tag: String,
    val eventType: String = "CUSTOM",
    val remindOnDay: Boolean,
    val remind1DayBefore: Boolean,
    val remind1WeekBefore: Boolean,
    val remind1MonthBefore: Boolean = false,
    val isCanceled: Boolean,
    val notifyHour: Int,
    val notifyMinute: Int,
    val timeZoneId: String,
    val language: String
)

@Serializable
private data class SyncResponse(
    val ok: Boolean = false,
    val remoteId: String? = null
)

class BackendSyncClient(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.SECONDS)
        .build()
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val mediaType = "application/json; charset=utf-8".toMediaType()

    internal fun sanitizeBaseUrl(baseUrl: String, isDebugBuild: Boolean = BuildConfig.DEBUG): String? {
        val clean = baseUrl.trim().trimEnd('/')
        if (clean.startsWith("https://")) return clean
        val isLocalLoopback = clean.startsWith("http://10.0.2.2") ||
            clean.startsWith("http://127.0.0.1") ||
            clean.startsWith("http://localhost")
        return if (isDebugBuild && isLocalLoopback) clean else null
    }

    suspend fun upsertEvent(
        baseUrl: String,
        userId: String,
        defaultEmail: String,
        notifyHour: Int,
        notifyMinute: Int,
        languageCode: String,
        event: MocEvent
    ): String? = withContext(Dispatchers.IO) {
        val cleanBase = sanitizeBaseUrl(baseUrl) ?: return@withContext null

        val allRecipients = buildList {
            if (defaultEmail.isNotBlank()) {
                defaultEmail.split(",").map { it.trim() }.filter { it.contains("@") }.forEach { addr ->
                    add(EmailRecipient(email = addr, languageCode = languageCode))
                }
            }
            addAll(event.recipientEmails.filter { it.email.contains("@") })
        }.distinctBy { it.email.lowercase() }

        val customHour = event.customTimeMinutes?.div(60) ?: notifyHour
        val customMin = event.customTimeMinutes?.mod(60) ?: notifyMinute

        val payload = SyncEventPayload(
            userId = userId,
            recipientEmail = allRecipients.firstOrNull()?.email ?: defaultEmail,
            recipients = allRecipients,
            localEventId = event.id,
            remoteId = event.remoteId ?: "evt_${event.id}",
            title = event.title,
            note = event.note,
            calendarType = event.calendarType.name,
            day = event.day,
            month = event.month,
            year = event.year,
            isLeapMonth = event.isLeapMonth,
            repeatRule = event.repeatRule.name,
            customRepeatDays = event.customRepeatDays,
            tag = event.tag.name,
            eventType = event.eventType.name,
            remindOnDay = event.remindOnDay,
            remind1DayBefore = event.remind1DayBefore,
            remind1WeekBefore = event.remind1WeekBefore,
            remind1MonthBefore = event.remind1MonthBefore,
            isCanceled = event.isCanceled || event.isDeleted,
            notifyHour = customHour,
            notifyMinute = customMin,
            timeZoneId = TimeZone.getDefault().id,
            language = languageCode
        )

        val request = Request.Builder()
            .url("$cleanBase/syncEvent")
            .post(json.encodeToString(payload).toRequestBody(mediaType))
            .build()

        runCatching {
            client.newCall(request).execute().use { res ->
                if (!res.isSuccessful) return@use null
                val body = res.body?.string().orEmpty()
                val parsed = json.decodeFromString<SyncResponse>(body)
                if (parsed.ok) parsed.remoteId ?: payload.remoteId else null
            }
        }.getOrNull()
    }

    suspend fun deleteEvent(
        baseUrl: String,
        userId: String,
        remoteId: String
    ): Boolean = withContext(Dispatchers.IO) {
        val cleanBase = sanitizeBaseUrl(baseUrl) ?: return@withContext false
        val body = """{"userId":"$userId","remoteId":"$remoteId"}"""
        val request = Request.Builder()
            .url("$cleanBase/deleteEvent")
            .post(body.toRequestBody(mediaType))
            .build()
        runCatching {
            client.newCall(request).execute().use { it.isSuccessful }
        }.getOrDefault(false)
    }

    suspend fun sendTestEmail(
        baseUrl: String,
        userId: String,
        email: String,
        languageCode: String
    ): Boolean = withContext(Dispatchers.IO) {
        val cleanBase = sanitizeBaseUrl(baseUrl) ?: return@withContext false
        val primary = email.split(",").firstOrNull()?.trim().orEmpty()
        val body = """{"userId":"$userId","recipientEmail":"$primary","language":"$languageCode"}"""
        val request = Request.Builder()
            .url("$cleanBase/sendTestEmail")
            .post(body.toRequestBody(mediaType))
            .build()
        runCatching {
            client.newCall(request).execute().use { it.isSuccessful }
        }.getOrDefault(false)
    }

    suspend fun triggerFallbackEmail(
        baseUrl: String,
        userId: String,
        defaultEmail: String,
        languageCode: String,
        event: MocEvent
    ): Boolean = withContext(Dispatchers.IO) {
        val cleanBase = sanitizeBaseUrl(baseUrl) ?: return@withContext false
        val primary = event.recipientEmails.firstOrNull()?.email
            ?: defaultEmail.split(",").firstOrNull()?.trim().orEmpty()
        if (!primary.contains("@")) return@withContext false

        val body = """{"userId":"$userId","recipientEmail":"$primary","language":"$languageCode","title":${json.encodeToString(event.title)},"note":${json.encodeToString(event.note)},"day":${event.day},"month":${event.month},"year":${event.year}}"""
        val request = Request.Builder()
            .url("$cleanBase/triggerFallbackEmail")
            .post(body.toRequestBody(mediaType))
            .build()
        runCatching {
            client.newCall(request).execute().use { it.isSuccessful }
        }.getOrDefault(false)
    }
}
