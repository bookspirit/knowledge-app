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

package io.github.bookspirit.knowledge.data

import android.content.Context
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import io.github.bookspirit.knowledge.qiita.QiitaItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Device-local, metadata-only history for successfully opened public Qiita articles.
 * Never persists the Markdown body, auth token, or account id.
 */

class ReadingHistoryStore(
    context: Context,
    moshi: Moshi,
    private val maxEntries: Int = DEFAULT_MAX_ENTRIES,
) {
    init { require(maxEntries > 0) }

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val adapter = moshi.adapter<List<ReadingHistoryEntry>>(
        Types.newParameterizedType(List::class.java, ReadingHistoryEntry::class.java),
    )
    private val _entries = MutableStateFlow(readEntries())
    val entries: StateFlow<List<ReadingHistoryEntry>> = _entries.asStateFlow()

    @Synchronized
    fun record(item: QiitaItem, viewedAt: Long) {
        if (item.private || item.id.isBlank() || viewedAt < 0) return
        val entry = ReadingHistoryEntry(
            id = item.id,
            title = item.title,
            url = item.url?.takeIf(::isPublicQiitaUrl),
            authorId = item.user?.id.orEmpty(),
            authorName = item.user?.name.orEmpty(),
            createdAt = item.createdAt.orEmpty(),
            viewedAt = viewedAt,
            positionIndex = _entries.value.firstOrNull { it.id == item.id }?.positionIndex ?: 0,
            positionOffset = _entries.value.firstOrNull { it.id == item.id }?.positionOffset ?: 0,
        )
        val next = entriesWithRecentFirst(_entries.value, entry, maxEntries)
        persist(next)
    }

    @Synchronized
    fun remove(id: String) {
        if (id.isBlank()) return
        val next = _entries.value.filterNot { it.id == id }
        if (next.size != _entries.value.size) persist(next)
    }

    /** Persist the viewport anchor without changing last-opened ordering. */
    @Synchronized
    fun updatePosition(id: String, index: Int, offset: Int) {
        if (id.isBlank() || index < 0 || offset < 0) return
        val current = _entries.value
        val position = current.indexOfFirst { it.id == id }
        if (position < 0) return
        val entry = current[position]
        if (entry.positionIndex == index && entry.positionOffset == offset) return
        val next = current.toMutableList().apply {
            this[position] = entry.copy(positionIndex = index, positionOffset = offset)
        }
        persist(next)
    }

    @Synchronized
    fun clear() {
        prefs.edit().remove(KEY_ENTRIES).apply()
        _entries.value = emptyList()
    }

    private fun persist(entries: List<ReadingHistoryEntry>) {
        prefs.edit().putString(KEY_ENTRIES, adapter.toJson(entries)).apply()
        _entries.value = entries
    }

    private fun readEntries(): List<ReadingHistoryEntry> {
        val raw = prefs.getString(KEY_ENTRIES, null) ?: return emptyList()
        return runCatching { adapter.fromJson(raw).orEmpty() }
            .getOrDefault(emptyList())
            .asSequence()
            .filter { it.id.isNotBlank() && it.viewedAt >= 0 && it.positionIndex >= 0 && it.positionOffset >= 0 }
            .distinctBy { it.id }
            .take(maxEntries)
            .toList()
    }

    private fun isPublicQiitaUrl(value: String): Boolean =
        runCatching {
            val uri = android.net.Uri.parse(value)
            uri.scheme == "https" && uri.host == "qiita.com" && uri.pathSegments.size >= 3 && uri.pathSegments[1] == "items"
        }.getOrDefault(false)

    internal companion object {
        const val PREFS_NAME = "knowledge_reading_history"
        const val KEY_ENTRIES = "public_article_metadata"
        const val DEFAULT_MAX_ENTRIES = 100

        fun entriesWithRecentFirst(
            current: List<ReadingHistoryEntry>,
            entry: ReadingHistoryEntry,
            limit: Int = DEFAULT_MAX_ENTRIES,
        ): List<ReadingHistoryEntry> {
            require(limit > 0)
            if (entry.id.isBlank()) return current.filter { it.id.isNotBlank() }.distinctBy { it.id }.take(limit)
            return (listOf(entry) + current.filterNot { it.id == entry.id })
                .filter { it.id.isNotBlank() }
                .distinctBy { it.id }
                .take(limit)
        }
    }
}

data class ReadingHistoryEntry(
    val id: String = "",
    val title: String = "",
    val url: String? = null,
    val authorId: String = "",
    val authorName: String = "",
    val createdAt: String = "",
    val viewedAt: Long = 0,
    val positionIndex: Int = 0,
    val positionOffset: Int = 0,
)
