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

package io.github.bookspirit.knowledge.ui.create

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class DraftValidatorTest {
    @Test
    fun `tags split on western and Japanese separators and are deduplicated case-insensitively`() {
        assertEquals(
            listOf("Android", "Compose", "Kotlin"),
            DraftValidator.parseTags(" Android,Compose、android　Kotlin , "),
        )
    }

    @Test
    fun `valid draft trims title and keeps body line breaks`() {
        val result = DraftValidator.validate(
            DraftInput("  Title  ", "# Body\n\n```kotlin\nval x = 1\n```", "Android, Compose"),
        )
        assertTrue(result.valid)
        assertEquals("Title", result.title)
        assertEquals("# Body\n\n```kotlin\nval x = 1\n```", result.body)
        assertEquals(listOf("Android", "Compose"), result.tags)
    }

    @Test
    fun `title and body are required`() {
        val empty = DraftValidator.validate(DraftInput())
        assertEquals(DraftIssue.EmptyTitle, empty.issues[DraftField.Title])
        assertEquals(DraftIssue.EmptyBody, empty.issues[DraftField.Body])
        assertEquals(DraftIssue.NoTags, empty.issues[DraftField.Tags])
    }

    @Test
    fun `length limits are inclusive and reject overflow`() {
        assertTrue(DraftValidator.validate(DraftInput("a".repeat(255), "b", "t")).valid)
        assertEquals(
            DraftIssue.TitleTooLong,
            DraftValidator.validate(DraftInput("a".repeat(256), "b", "t")).issues[DraftField.Title],
        )
        assertTrue(DraftValidator.validate(DraftInput("t", "b".repeat(100_000), "tag")).valid)
        assertEquals(
            DraftIssue.BodyTooLong,
            DraftValidator.validate(DraftInput("t", "b".repeat(100_001), "tag")).issues[DraftField.Body],
        )
    }

    @Test
    fun `tag count and characters are validated`() {
        assertEquals(
            DraftIssue.TooManyTags,
            DraftValidator.validate(DraftInput("t", "b", "a,b,c,d,e,f")).issues[DraftField.Tags],
        )
        listOf("quote\"", "<html>", "semi;colon", "a".repeat(51)).forEach { tag ->
            assertEquals(
                DraftIssue.InvalidTag,
                DraftValidator.validate(DraftInput("t", "b", tag)).issues[DraftField.Tags],
                tag,
            )
        }
        listOf("C++", "C#", "日本語", "Ruby_on_Rails", "node.js", "a/b").forEach { tag ->
            assertTrue(DraftValidator.validate(DraftInput("t", "b", tag)).valid, tag)
        }
    }

    @Test
    fun `duplicate tags do not count against the limit`() {
        assertTrue(DraftValidator.validate(DraftInput("t", "b", "Android, android, ANDROID, Kotlin, Compose")).valid)
    }
}
