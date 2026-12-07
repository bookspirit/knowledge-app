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

import io.github.bookspirit.knowledge.data.ArticleDraft
import io.github.bookspirit.knowledge.data.DraftRepository
import io.github.bookspirit.knowledge.qiita.ApiResult
import io.github.bookspirit.knowledge.qiita.QiitaItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class DraftEditorState(
    val localId: String = "",
    /** Non-blank while editing an already published article instead of a local draft. */

    val itemId: String = "",
    val title: String = "",
    val body: String = "",
    val tagsText: String = "",
    val private: Boolean = false,
    val originalPrivate: Boolean = false,
    val saving: Boolean = false,
    val lastSavedAt: Long? = null,
    val draftLimitReached: Boolean = false,
    val loading: Boolean = false,
    val loadError: String = "",
    val publishing: Boolean = false,
    val publishError: String = "",
) {
    val validation: DraftValidation
        get() = DraftValidator.validate(DraftInput(title, body, tagsText))

    val hasContent: Boolean
        get() = title.isNotBlank() || body.isNotBlank() || tagsText.isNotBlank()

    val editingPublished: Boolean
        get() = itemId.isNotBlank()
}

/**
 * Autosaves a local draft while editing and publishes explicitly. Published articles are
 * loaded into the same editor, but their edits are saved explicitly through `PATCH` and
 * never touch the local draft list.
 */
class DraftEditorController(
    private val scope: CoroutineScope,
    private val store: DraftRepository,
    private val publish: suspend (
        title: String,
        body: String,
        tags: List<String>,
        private: Boolean,
    ) -> ApiResult<QiitaItem>,
    private val update: suspend (
        itemId: String,
        title: String,
        body: String,
        tags: List<String>,
        private: Boolean,
    ) -> ApiResult<QiitaItem>,
    private val load: suspend (itemId: String) -> ApiResult<QiitaItem>,
    private val now: () -> Long = System::currentTimeMillis,
    private val debounceMillis: Long = 700,
) {
    private val _state = MutableStateFlow(DraftEditorState())
    val state: StateFlow<DraftEditorState> = _state.asStateFlow()

    private val _published = MutableSharedFlow<QiitaItem>(extraBufferCapacity = 1)
    val published: SharedFlow<QiitaItem> = _published.asSharedFlow()

    private var saveJob: Job? = null
    private var loadJob: Job? = null
    private var opened = false

    fun open(localId: String?) {
        if (opened && !_state.value.editingPublished && _state.value.localId == localId.orEmpty()) return
        flushCurrent()
        opened = true
        saveJob?.cancel()
        loadJob?.cancel()
        val existing = localId?.let(store::get)
        _state.value = if (existing != null) {
            DraftEditorState(
                localId = existing.localId,
                title = existing.title,
                body = existing.body,
                tagsText = existing.tags.joinToString(", "),
                private = existing.private,
                lastSavedAt = existing.updatedAt,
            )
        } else {
            DraftEditorState(localId = localId.orEmpty().ifBlank { UUID.randomUUID().toString() })
        }
    }

    /** Loads a published article for editing; edits stay in memory until saved. */
    fun openPublished(itemId: String) {
        if (itemId.isBlank()) return
        if (opened && _state.value.itemId == itemId && _state.value.loadError.isBlank()) return
        flushCurrent()
        opened = true
        saveJob?.cancel()
        loadJob?.cancel()
        _state.value = DraftEditorState(itemId = itemId, loading = true)
        loadArticle(itemId)
    }

    fun retryLoad() {
        val itemId = _state.value.itemId
        if (itemId.isBlank() || _state.value.loading) return
        _state.update { it.copy(loading = true, loadError = "") }
        loadArticle(itemId)
    }

    fun updateTitle(value: String) = edit { it.copy(title = value) }
    fun updateBody(value: String) = edit { it.copy(body = value) }
    fun updateTags(value: String) = edit { it.copy(tagsText = value) }
    fun updatePrivate(value: Boolean) = edit { it.copy(private = value) }

    private fun edit(transform: (DraftEditorState) -> DraftEditorState) {
        _state.update { current -> transform(current).copy(publishError = "", draftLimitReached = false) }
        if (_state.value.hasContent && !_state.value.editingPublished) scheduleAutosave()
    }

    /** Persist immediately; safe to call from onDispose. Published edits never autosave. */
    fun saveNow() {
        saveJob?.cancel()
        val current = _state.value
        if (current.editingPublished || current.localId.isBlank() || !current.hasContent) return
        val stored = store.upsert(
            ArticleDraft(
                localId = current.localId,
                title = current.title,
                body = current.body,
                tags = DraftValidator.parseTags(current.tagsText),
                updatedAt = now(),
                private = current.private,
            ),
        )
        _state.update {
            it.copy(
                saving = false,
                lastSavedAt = stored?.updatedAt ?: it.lastSavedAt,
                draftLimitReached = stored == null,
            )
        }
    }

    fun discard() {
        saveJob?.cancel()
        val current = _state.value
        if (current.editingPublished) {
            _state.value = DraftEditorState()
            return
        }
        if (current.localId.isNotBlank()) store.delete(current.localId)
        _state.value = DraftEditorState(localId = UUID.randomUUID().toString())
    }

    fun publishNow(): Boolean {
        val current = _state.value
        if (current.publishing || current.loading || current.loadError.isNotBlank()) return false
        val validation = current.validation
        if (!validation.valid) {
            _state.update { it.copy(publishError = "") }
            return false
        }
        if (current.editingPublished) return submitUpdate(current, validation)
        saveJob?.cancel()
        _state.update { it.copy(publishing = true, publishError = "", draftLimitReached = false) }
        scope.launch {
            val result = publish(validation.title, validation.body, validation.tags, current.private)
            ensureActive()
            when (result) {
                is ApiResult.Success -> {
                    store.delete(current.localId)
                    _state.update { it.copy(publishing = false, publishError = "") }
                    _published.emit(result.data)
                }
                is ApiResult.Failure -> _state.update {
                    it.copy(publishing = false, publishError = result.message)
                }
            }
        }
        return true
    }

    private fun submitUpdate(current: DraftEditorState, validation: DraftValidation): Boolean {
        _state.update { it.copy(publishing = true, publishError = "") }
        scope.launch {
            val result = update(
                current.itemId,
                validation.title,
                validation.body,
                validation.tags,
                current.private,
            )
            ensureActive()
            when (result) {
                is ApiResult.Success -> {
                    _state.update {
                        it.copy(
                            title = result.data.title.ifBlank { validation.title },
                            body = result.data.body ?: validation.body,
                            tagsText = result.data.tags
                                .joinToString(", ") { tag -> tag.name }
                                .ifBlank { validation.tags.joinToString(", ") },
                            private = result.data.private,
                            originalPrivate = result.data.private,
                            publishing = false,
                            publishError = "",
                        )
                    }
                    _published.emit(result.data)
                }
                is ApiResult.Failure -> _state.update {
                    it.copy(publishing = false, publishError = result.message)
                }
            }
        }
        return true
    }

    private fun loadArticle(itemId: String) {
        loadJob = scope.launch {
            when (val result = load(itemId)) {
                is ApiResult.Success -> _state.update { current ->
                    if (current.itemId != itemId) {
                        current
                    } else {
                        current.copy(
                            title = result.data.title,
                            body = result.data.body.orEmpty(),
                            tagsText = result.data.tags.joinToString(", ") { it.name },
                            private = result.data.private,
                            originalPrivate = result.data.private,
                            loading = false,
                            loadError = "",
                        )
                    }
                }
                is ApiResult.Failure -> _state.update { current ->
                    if (current.itemId != itemId) {
                        current
                    } else {
                        current.copy(loading = false, loadError = result.message)
                    }
                }
            }
        }
    }

    /** Saves a local draft before switching editors; published edits simply stay untouched. */
    private fun flushCurrent() {
        val current = _state.value
        if (!current.editingPublished && current.hasContent) saveNow()
    }

    private fun scheduleAutosave() {
        saveJob?.cancel()
        saveJob = scope.launch {
            delay(debounceMillis)
            saveNow()
        }
    }
}
