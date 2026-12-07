/*
 * Copyright 2026 bookspirit
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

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
