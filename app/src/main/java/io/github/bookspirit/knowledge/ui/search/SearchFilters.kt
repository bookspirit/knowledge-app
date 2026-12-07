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

import java.time.LocalDate

data class SearchFilters(
    val tag: String = "",
    val author: String = "",
    val createdFrom: String = "",
    val createdThrough: String = "",
    val minStocks: String = "",
) {
    val count: Int get() = listOf(tag, author, createdFrom, createdThrough, minStocks).count { it.isNotBlank() }
}

enum class SearchFilterField { Query, Tag, Author, CreatedFrom, CreatedThrough, MinStocks }
enum class SearchFilterError { InvalidTag, InvalidAuthor, InvalidDate, ReversedDates, InvalidStocks, ConflictingField, LogicalOr, UnclosedQuote }
data class SearchFilterIssue(val field: SearchFilterField, val error: SearchFilterError)
data class SearchQueryPreview(val query: String, val issues: List<SearchFilterIssue> = emptyList()) {
    val valid: Boolean get() = issues.isEmpty()
}

object SearchQueryBuilder {
    private val tagPattern = Regex("[\\p{L}\\p{M}\\p{N}_+.#/\\-]+")
    private val authorPattern = Regex("[A-Za-z0-9_\\-]+")
    private val datePattern = Regex("[0-9]{4}-[0-9]{2}-[0-9]{2}")
    private val numberPattern = Regex("[0-9]+")

    fun build(rawQuery: String, filters: SearchFilters): SearchQueryPreview {
        val raw = rawQuery.trim()
        // Full manual mode is deliberately not rewritten or partially parsed.
        if (filters.count == 0) return SearchQueryPreview(raw)
        val issues = mutableListOf<SearchFilterIssue>()
        val tokens = mutableListOf<String>()
        val ownedFields = mutableSetOf<String>()
        fun issue(field: SearchFilterField, error: SearchFilterError) { issues += SearchFilterIssue(field, error) }
        val tag = filters.tag.trim()
        if (tag.isNotEmpty()) {
            if (!tagPattern.matches(tag)) issue(SearchFilterField.Tag, SearchFilterError.InvalidTag)
            tokens += "tag:$tag"
            ownedFields += "tag"
        }
        val author = filters.author.trim()
        if (author.isNotEmpty()) {
            if (!authorPattern.matches(author)) issue(SearchFilterField.Author, SearchFilterError.InvalidAuthor)
            tokens += "user:$author"
            ownedFields += "user"
        }
        fun date(value: String, field: SearchFilterField): LocalDate? {
            if (value.isBlank()) return null
            val parsed = if (datePattern.matches(value.trim())) runCatching { LocalDate.parse(value.trim()) }.getOrNull() else null
            if (parsed == null || parsed.year < 1) {
                issue(field, SearchFilterError.InvalidDate)
                return null
            }
            return parsed
        }
        val from = date(filters.createdFrom, SearchFilterField.CreatedFrom)
        val through = date(filters.createdThrough, SearchFilterField.CreatedThrough)
        if (from != null) tokens += "created:>=$from"
        if (through != null) {
            val exclusive = through.plusDays(1)
            if (exclusive.year > 9999) issue(SearchFilterField.CreatedThrough, SearchFilterError.InvalidDate)
            else tokens += "created:<$exclusive"
        }
        if (from != null && through != null && from > through) issue(SearchFilterField.CreatedThrough, SearchFilterError.ReversedDates)
        if (filters.createdFrom.isNotBlank() || filters.createdThrough.isNotBlank()) ownedFields += "created"
        val stocks = filters.minStocks.trim()
        if (stocks.isNotEmpty()) {
            val minimum = if (numberPattern.matches(stocks)) stocks.toIntOrNull() else null
            if (minimum == null || minimum < 1) issue(SearchFilterField.MinStocks, SearchFilterError.InvalidStocks)
            else tokens += "stocks:>${minimum - 1}"
            ownedFields += "stocks"
        }
        val scan = scan(raw)
        if (scan.unclosedQuote) issue(SearchFilterField.Query, SearchFilterError.UnclosedQuote)
        if (scan.tokens.any { it.equals("OR", ignoreCase = true) }) issue(SearchFilterField.Query, SearchFilterError.LogicalOr)
        scan.tokens.forEach { token ->
            val prefix = token.removePrefix("-").substringBefore(':', "").lowercase()
            if (prefix in ownedFields) issue(SearchFilterField.Query, SearchFilterError.ConflictingField)
        }
        return SearchQueryPreview(
            query = if (issues.isEmpty()) (listOf(raw).filter(String::isNotEmpty) + tokens).joinToString(" ") else "",
            issues = issues.distinct(),
        )
    }

    private data class Scan(val tokens: List<String>, val unclosedQuote: Boolean)

    /** Keep quoted spans and escapes intact; use tokens only to reject unsafe merging. */

    private fun scan(raw: String): Scan {
        val tokens = mutableListOf<String>()
        val token = StringBuilder()
        var quoted = false
        var escaped = false
        raw.forEach { char ->
            when {
                escaped -> { token.append(char); escaped = false }
                char == '\\' -> { token.append(char); escaped = true }
                char == '"' -> { token.append(char); quoted = !quoted }
                char.isWhitespace() && !quoted -> {
                    if (token.isNotEmpty()) { tokens += token.toString(); token.clear() }
                }
                else -> token.append(char)
            }
        }
        if (token.isNotEmpty()) tokens += token.toString()
        return Scan(tokens, quoted)
    }
}
