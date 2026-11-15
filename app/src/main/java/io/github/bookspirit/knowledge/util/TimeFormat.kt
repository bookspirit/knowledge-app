package io.github.bookspirit.knowledge.util

import java.time.Duration
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

sealed interface RelativeTime {
    data object JustNow : RelativeTime
    data class Minutes(val value: Long) : RelativeTime
    data class Hours(val value: Long) : RelativeTime
    data class Days(val value: Long) : RelativeTime
    data class Date(val text: String) : RelativeTime
}

/** Parsing and relative-time helpers for Qiita's ISO-8601 timestamps. */
object TimeFormat {

    private val ISO_OFFSET = DateTimeFormatter.ISO_OFFSET_DATE_TIME
    private val DATE = DateTimeFormatter.ofPattern("yyyy/MM/dd", Locale.US)

    fun parse(iso: String?): Instant? {
        if (iso.isNullOrBlank()) return null
        return runCatching { OffsetDateTime.parse(iso, ISO_OFFSET).toInstant() }.getOrNull()
    }

    fun relative(
        iso: String?,
        now: Instant = Instant.now(),
        zone: ZoneId = ZoneId.systemDefault(),
    ): RelativeTime? {
        val instant = parse(iso) ?: return null
        val duration = Duration.between(instant, now)
        if (duration.isNegative || duration.toMinutes() < 1) return RelativeTime.JustNow
        val minutes = duration.toMinutes()
        if (minutes < 60) return RelativeTime.Minutes(minutes)
        val hours = duration.toHours()
        if (hours < 24) return RelativeTime.Hours(hours)
        val days = duration.toDays()
        if (days < 7) return RelativeTime.Days(days)
        return RelativeTime.Date(DATE.format(instant.atZone(zone)))
    }
}
