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

package io.github.bookspirit.knowledge.ui.search

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class SearchFiltersTest {
    @Test
    fun `manual mode preserves all inner query syntax including OR and quotes`() {
        val raw = "  title:\"Compose  state\" OR -tag:Java user:me  "
        assertEquals(raw.trim(), SearchQueryBuilder.build(raw, SearchFilters()).query)
        assertTrue(SearchQueryBuilder.build("\"unfinished", SearchFilters()).valid)
    }

    @Test
    fun `all fields combine in a predictable order without altering raw text`() {
        val result = SearchQueryBuilder.build("  title:\"Compose  state\"  ", SearchFilters("Kotlin", "me", "2026-01-01", "2026-01-31", "10"))
        assertTrue(result.valid)
        assertEquals("title:\"Compose  state\" tag:Kotlin user:me created:>=2026-01-01 created:<2026-02-01 stocks:>9", result.query)
    }

    @Test
    fun `filters alone form a valid query`() {
        assertEquals("tag:C++", SearchQueryBuilder.build("", SearchFilters(tag = "C++")).query)
        assertEquals("user:qiita", SearchQueryBuilder.build(" ", SearchFilters(author = "qiita")).query)
    }

    @Test
    fun `Unicode hashes plus and slashes in tags remain literal query values`() {
        listOf("C#", "C++", "日本語", "Ruby_on_Rails", "node.js", "a/b").forEach { tag ->
            val result = SearchQueryBuilder.build("", SearchFilters(tag = tag))
            assertTrue(result.valid, tag)
            assertEquals("tag:$tag", result.query)
        }
    }

    @Test
    fun `tag fields cannot inject extra options or grouping`() {
        listOf("Kotlin user:other", "Ruby,Java", "\"quoted\"", "Kotlin\nOR\nJava", "tag:Kotlin", "(Kotlin)").forEach {
            assertTrue(SearchQueryBuilder.build("", SearchFilters(tag = it)).issues.contains(SearchFilterIssue(SearchFilterField.Tag, SearchFilterError.InvalidTag)), it)
        }
    }

    @Test
    fun `author is a single identifier rather than an expression`() {
        assertEquals("user:my_user-1", SearchQueryBuilder.build("", SearchFilters(author = "my_user-1")).query)
        listOf("@me", "a,b", "me OR user:other", "me:other").forEach {
            assertFalse(SearchQueryBuilder.build("", SearchFilters(author = it)).valid)
        }
    }

    @Test
    fun `minimum stocks uses an inclusive threshold with official greater-than syntax`() {
        assertEquals("stocks:>0", SearchQueryBuilder.build("", SearchFilters(minStocks = "1")).query)
        assertEquals("stocks:>9", SearchQueryBuilder.build("", SearchFilters(minStocks = "0010")).query)
        assertEquals("stocks:>2147483646", SearchQueryBuilder.build("", SearchFilters(minStocks = Int.MAX_VALUE.toString())).query)
    }

    @Test
    fun `stock threshold rejects zero negatives fractions operators and overflow`() {
        listOf("0", "-1", "1.5", ">3", "999999999999999", "1 OR user:other").forEach {
            assertFalse(SearchQueryBuilder.build("", SearchFilters(minStocks = it)).valid, it)
        }
    }

    @Test
    fun `dates are strict calendar dates and validate leap years`() {
        assertEquals("created:>=2024-02-29", SearchQueryBuilder.build("", SearchFilters(createdFrom = "2024-02-29")).query)
        listOf("2026-02-29", "2026-02-30", "2026-13-01", "2026-2-1", "0000-01-01", "tomorrow").forEach {
            assertFalse(SearchQueryBuilder.build("", SearchFilters(createdFrom = it)).valid, it)
        }
    }

    @Test
    fun `inclusive end dates advance correctly across month leap day and year`() {
        listOf("2024-02-28" to "2024-02-29", "2024-02-29" to "2024-03-01", "2026-12-31" to "2027-01-01").forEach { (input, next) ->
            assertEquals("created:<$next", SearchQueryBuilder.build("", SearchFilters(createdThrough = input)).query)
        }
        assertFalse(SearchQueryBuilder.build("", SearchFilters(createdThrough = "9999-12-31")).valid)
    }

    @Test
    fun `reversed dates are rejected and same-day ranges include the whole day`() {
        assertFalse(SearchQueryBuilder.build("", SearchFilters(createdFrom = "2026-02-02", createdThrough = "2026-02-01")).valid)
        assertEquals("created:>=2026-02-01 created:<2026-02-02", SearchQueryBuilder.build("", SearchFilters(createdFrom = "2026-02-01", createdThrough = "2026-02-01")).query)
    }

    @Test
    fun `conflicting manually typed fields are rejected including negatives and case variants`() {
        listOf(
            "tag:Java" to SearchFilters(tag = "Kotlin"),
            "-TAG:Java" to SearchFilters(tag = "Kotlin"),
            "user:a,b" to SearchFilters(author = "me"),
            "created:>=2020-01" to SearchFilters(createdFrom = "2026-01-01"),
            "stocks:>3" to SearchFilters(minStocks = "10"),
        ).forEach { (raw, filters) ->
            assertTrue(SearchQueryBuilder.build(raw, filters).issues.contains(SearchFilterIssue(SearchFilterField.Query, SearchFilterError.ConflictingField)))
        }
    }

    @Test
    fun `non-overlapping manual fields are preserved`() {
        assertEquals("tag:Java user:me", SearchQueryBuilder.build("tag:Java", SearchFilters(author = "me")).query)
        assertEquals("\"tag:Java\" tag:Kotlin", SearchQueryBuilder.build("\"tag:Java\"", SearchFilters(tag = "Kotlin")).query)
    }

    @Test
    fun `logical OR cannot be silently changed by appended AND conditions`() {
        val result = SearchQueryBuilder.build("Ruby OR Rails", SearchFilters(tag = "Kotlin"))
        assertTrue(result.issues.contains(SearchFilterIssue(SearchFilterField.Query, SearchFilterError.LogicalOr)))
        assertEquals("", result.query)
    }

    @Test
    fun `OR in a phrase identifier or escaped quote is not a logical operator`() {
        listOf("\"Ruby OR Rails\"", "title:\"OR code\"", "tag:OR", "CORoutines", "\"say \\\"OR\\\" now\"").forEach {
            assertTrue(SearchQueryBuilder.build(it, SearchFilters(author = "me")).valid, it)
        }
    }

    @Test
    fun `unclosed quotes require correction only when combining filters`() {
        assertFalse(SearchQueryBuilder.build("title:\"hello", SearchFilters(tag = "Kotlin")).valid)
        assertTrue(SearchQueryBuilder.build("title:\"hello", SearchFilters()).valid)
    }

    @Test
    fun `blank fields do not produce tokens or count as applied conditions`() {
        val filters = SearchFilters(" ", "\t", "", " ", "")
        assertEquals(0, filters.count)
        assertEquals("Compose", SearchQueryBuilder.build(" Compose ", filters).query)
    }
}
