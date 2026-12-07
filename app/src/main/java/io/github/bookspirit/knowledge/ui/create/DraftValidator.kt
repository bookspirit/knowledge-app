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

data class DraftInput(
    val title: String = "",
    val body: String = "",
    val tagsText: String = "",
)

enum class DraftField { Title, Body, Tags }

enum class DraftIssue {
    EmptyTitle, TitleTooLong,
    EmptyBody, BodyTooLong,
    NoTags, TooManyTags, InvalidTag,
}

data class DraftValidation(
    val title: String,
    val body: String,
    val tags: List<String>,
    val issues: Map<DraftField, DraftIssue> = emptyMap(),
) {
    val valid: Boolean get() = issues.isEmpty()
}

/** Framework-free draft rules so they can be unit tested without Android or network. */

object DraftValidator {
    const val MAX_TITLE = 255
    const val MAX_BODY = 100_000
    const val MAX_TAGS = 5
    const val MAX_TAG_LENGTH = 50

    private val tagPattern = Regex("[\\p{L}\\p{M}\\p{N}_+.#/\\-]+")
    private val separators = Regex("[,，、\\u3000\\s]+")

    fun parseTags(tagsText: String): List<String> {
        return tagsText.split(separators)
            .map(String::trim)
            .filter(String::isNotEmpty)
            .distinctBy { it.lowercase() }
    }

    fun validate(input: DraftInput): DraftValidation {
        val title = input.title.trim()
        val body = input.body.trim()
        val tags = parseTags(input.tagsText)
        val issues = mutableMapOf<DraftField, DraftIssue>()
        when {
            title.isEmpty() -> issues[DraftField.Title] = DraftIssue.EmptyTitle
            title.length > MAX_TITLE -> issues[DraftField.Title] = DraftIssue.TitleTooLong
        }
        when {
            body.isEmpty() -> issues[DraftField.Body] = DraftIssue.EmptyBody
            body.length > MAX_BODY -> issues[DraftField.Body] = DraftIssue.BodyTooLong
        }
        when {
            tags.isEmpty() -> issues[DraftField.Tags] = DraftIssue.NoTags
            tags.size > MAX_TAGS -> issues[DraftField.Tags] = DraftIssue.TooManyTags
            tags.any { it.length > MAX_TAG_LENGTH || !tagPattern.matches(it) } ->
                issues[DraftField.Tags] = DraftIssue.InvalidTag
        }
        return DraftValidation(title = title, body = input.body, tags = tags, issues = issues)
    }
}
