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
    val title: String = "",
    val body: String = "",
    val tagsText: String = "",
    val saving: Boolean = false,
    val lastSavedAt: Long? = null,
    val draftLimitReached: Boolean = false,
    val publishing: Boolean = false,
    val publishError: String = "",
) {
    val validation: DraftValidation
        get() = DraftValidator.validate(DraftInput(title, body, tagsText))

    val hasContent: Boolean
        get() = title.isNotBlank() || body.isNotBlank() || tagsText.isNotBlank()
}

/**
 * Autosaves a local draft while editing and publishes explicitly. Publishing is the only
 * network action and it is refused with invalid content or while another publish is running.
 */
class DraftEditorController(
    private val scope: CoroutineScope,
    private val store: DraftRepository,
    private val publish: suspend (title: String, body: String, tags: List<String>) -> ApiResult<QiitaItem>,
    private val now: () -> Long = System::currentTimeMillis,
    private val debounceMillis: Long = 700,
) {
    private val _state = MutableStateFlow(DraftEditorState())
    val state: StateFlow<DraftEditorState> = _state.asStateFlow()

    private val _published = MutableSharedFlow<QiitaItem>(extraBufferCapacity = 1)
    val published: SharedFlow<QiitaItem> = _published.asSharedFlow()

    private var saveJob: Job? = null
    private var publishJob: Job? = null
    private var opened = false

    fun open(localId: String?) {
        if (opened && _state.value.localId == localId.orEmpty()) return
        if (_state.value.hasContent) saveNow()
        opened = true
        saveJob?.cancel()
        val existing = localId?.let(store::get)
        _state.value = if (existing != null) {
            DraftEditorState(
                localId = existing.localId,
                title = existing.title,
                body = existing.body,
                tagsText = existing.tags.joinToString(", "),
                lastSavedAt = existing.updatedAt,
            )
        } else {
            DraftEditorState(localId = localId.orEmpty().ifBlank { UUID.randomUUID().toString() })
        }
    }

    fun updateTitle(value: String) = edit { it.copy(title = value) }
    fun updateBody(value: String) = edit { it.copy(body = value) }
    fun updateTags(value: String) = edit { it.copy(tagsText = value) }

    private fun edit(transform: (DraftEditorState) -> DraftEditorState) {
        _state.update { current -> transform(current).copy(publishError = "", draftLimitReached = false) }
        if (_state.value.hasContent) scheduleAutosave()
    }

    /** Persist immediately; safe to call from onDispose. */
    fun saveNow() {
        saveJob?.cancel()
        val current = _state.value
        if (current.localId.isBlank() || !current.hasContent) return
        val stored = store.upsert(
            ArticleDraft(
                localId = current.localId,
                title = current.title,
                body = current.body,
                tags = DraftValidator.parseTags(current.tagsText),
                updatedAt = now(),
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
        if (_state.value.localId.isNotBlank()) store.delete(_state.value.localId)
        _state.value = DraftEditorState(localId = UUID.randomUUID().toString())
    }

    fun publishNow(): Boolean {
        val current = _state.value
        if (current.publishing) return false
        val validation = current.validation
        if (!validation.valid) {
            _state.update { it.copy(publishError = "") }
            return false
        }
        saveJob?.cancel()
        _state.update { it.copy(publishing = true, publishError = "", draftLimitReached = false) }
        publishJob = scope.launch {
            val result = publish(validation.title, validation.body, validation.tags)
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

    private fun scheduleAutosave() {
        saveJob?.cancel()
        saveJob = scope.launch {
            delay(debounceMillis)
            saveNow()
        }
    }
}
