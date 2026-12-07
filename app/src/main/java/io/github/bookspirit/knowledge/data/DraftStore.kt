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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

data class ArticleDraft(
    val localId: String = "",
    val title: String = "",
    val body: String = "",
    val tags: List<String> = emptyList(),
    val updatedAt: Long = 0,
    val private: Boolean = false,
)

interface DraftRepository {
    fun get(localId: String): ArticleDraft?
    fun upsert(draft: ArticleDraft): ArticleDraft?
    fun delete(localId: String)
}

/**
 * Device-local Markdown drafts. Never leaves the device unless the author publishes.
 * Capped so an abandoned draft cannot grow without bound.
 */

class DraftStore(
    context: Context,
    moshi: Moshi,
    private val maxDrafts: Int = DEFAULT_MAX_DRAFTS,
) : DraftRepository {
    init { require(maxDrafts > 0) }

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val adapter = moshi.adapter<List<ArticleDraft>>(
        Types.newParameterizedType(List::class.java, ArticleDraft::class.java),
    )
    private val _drafts = MutableStateFlow(readDrafts())
    val drafts: StateFlow<List<ArticleDraft>> = _drafts.asStateFlow()

    @Synchronized
    override fun get(localId: String): ArticleDraft? =
        _drafts.value.firstOrNull { it.localId == localId }

    /** Returns the stored draft, or null when the draft cap prevents a new local draft. */
    @Synchronized
    override fun upsert(draft: ArticleDraft): ArticleDraft? {
        val normalized = draft.copy(
            localId = draft.localId.ifBlank { UUID.randomUUID().toString() },
            updatedAt = if (draft.updatedAt > 0) draft.updatedAt else System.currentTimeMillis(),
        )
        val existing = _drafts.value.any { it.localId == normalized.localId }
        if (!existing && _drafts.value.size >= maxDrafts) return null
        val next = listOf(normalized) + _drafts.value.filterNot { it.localId == normalized.localId }
        persist(next.take(maxDrafts))
        return normalized
    }

    @Synchronized
    override fun delete(localId: String) {
        if (localId.isBlank()) return
        val next = _drafts.value.filterNot { it.localId == localId }
        if (next.size != _drafts.value.size) persist(next)
    }

    private fun persist(drafts: List<ArticleDraft>) {
        prefs.edit().putString(KEY_DRAFTS, adapter.toJson(drafts)).apply()
        _drafts.value = drafts
    }

    private fun readDrafts(): List<ArticleDraft> {
        val raw = prefs.getString(KEY_DRAFTS, null) ?: return emptyList()
        return runCatching { adapter.fromJson(raw).orEmpty() }
            .getOrDefault(emptyList())
            .filter { it.localId.isNotBlank() }
            .distinctBy { it.localId }
            .sortedByDescending { it.updatedAt }
            .take(maxDrafts)
    }

    internal companion object {
        const val PREFS_NAME = "knowledge_article_drafts"
        const val KEY_DRAFTS = "public_article_drafts"
        const val DEFAULT_MAX_DRAFTS = 50
    }
}
