package com.moc.calendar.domain.sharing

import com.moc.calendar.domain.event.EventCalendarType
import com.moc.calendar.domain.event.EventRepeatRule
import com.moc.calendar.domain.event.EventTag
import com.moc.calendar.domain.event.EventType
import com.moc.calendar.domain.event.MocEvent
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.Base64

@Serializable
data class SharedEventDto(
    val t: String,
    val n: String = "",
    val cal: String = "SOLAR",
    val d: Int,
    val m: Int,
    val y: Int,
    val leap: Boolean = false,
    val rep: String = "YEARLY",
    val crd: Int? = null,
    val tp: String = "CUSTOM"
)

/**
 * Encodes/decodes events into shareable `moc://event?p=...` deep links
 * so recipients can import a shared milestone with one tap.
 */
object EventShareCodec {
    private val json = Json { ignoreUnknownKeys = true }

    fun encodeDeepLink(event: MocEvent): String {
        val dto = SharedEventDto(
            t = event.title,
            n = event.note,
            cal = event.calendarType.name,
            d = event.day,
            m = event.month,
            y = event.year,
            leap = event.isLeapMonth,
            rep = event.repeatRule.name,
            crd = event.customRepeatDays,
            tp = event.eventType.name
        )
        val raw = json.encodeToString(dto).toByteArray(Charsets.UTF_8)
        val encoded = Base64.getUrlEncoder().withoutPadding().encodeToString(raw)
        return "moc://event?p=$encoded"
    }

    fun decodeDeepLink(uriString: String): MocEvent? {
        val idx = uriString.indexOf("p=")
        if (idx < 0) return null
        val payload = uriString.substring(idx + 2).substringBefore("&")
        return runCatching {
            val bytes = Base64.getUrlDecoder().decode(payload)
            val dto = json.decodeFromString<SharedEventDto>(String(bytes, Charsets.UTF_8))
            val type = runCatching { EventType.valueOf(dto.tp) }.getOrDefault(EventType.CUSTOM)
            MocEvent(
                title = dto.t,
                note = dto.n,
                calendarType = runCatching { EventCalendarType.valueOf(dto.cal) }.getOrDefault(EventCalendarType.SOLAR),
                day = dto.d.coerceIn(1, 31),
                month = dto.m.coerceIn(1, 12),
                year = dto.y.coerceIn(1900, 2100),
                isLeapMonth = dto.leap,
                repeatRule = runCatching { EventRepeatRule.valueOf(dto.rep) }.getOrDefault(EventRepeatRule.YEARLY),
                customRepeatDays = dto.crd,
                eventType = type,
                tag = type.toDefaultTag()
            )
        }.getOrNull()
    }
}
