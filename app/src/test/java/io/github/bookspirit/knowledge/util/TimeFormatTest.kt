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

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.time.Instant
import java.time.ZoneOffset

class TimeFormatTest {

    private val now = Instant.parse("2026-11-14T12:00:00Z")

    @Test
    fun `parses offset timestamps`() {
        assertEquals(
            Instant.parse("2026-11-14T11:50:00Z"),
            TimeFormat.parse("2026-11-14T11:50:00+00:00"),
        )
    }

    @Test
    fun `formats minutes hours and days`() {
        assertEquals(
            RelativeTime.Minutes(10),
            TimeFormat.relative("2026-11-14T11:50:00+00:00", now, ZoneOffset.UTC),
        )
        assertEquals(
            RelativeTime.Hours(3),
            TimeFormat.relative("2026-11-14T09:00:00+00:00", now, ZoneOffset.UTC),
        )
        assertEquals(
            RelativeTime.Days(2),
            TimeFormat.relative("2026-11-12T12:00:00+00:00", now, ZoneOffset.UTC),
        )
    }

    @Test
    fun `older timestamps become dates`() {
        assertEquals(
            RelativeTime.Date("2026/11/01"),
            TimeFormat.relative("2026-11-01T00:00:00+00:00", now, ZoneOffset.UTC),
        )
    }

    @Test
    fun `invalid and blank timestamps are ignored`() {
        assertNull(TimeFormat.parse(null))
        assertNull(TimeFormat.parse(""))
        assertNull(TimeFormat.parse("not-a-date"))
    }
}
