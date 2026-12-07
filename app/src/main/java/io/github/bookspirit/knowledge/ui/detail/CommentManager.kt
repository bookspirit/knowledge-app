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

package io.github.bookspirit.knowledge.ui.detail

import io.github.bookspirit.knowledge.qiita.ApiResult
import io.github.bookspirit.knowledge.qiita.QiitaComment
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

fun canManageComment(comment: QiitaComment, userId: String?): Boolean =
    !userId.isNullOrBlank() && comment.id.isNotBlank() && comment.user?.id == userId

data class CommentManagementState(
    val editing: QiitaComment? = null,
    val deleting: QiitaComment? = null,
    val body: String = "",
    val busy: Boolean = false,
    val error: String = "",
)

/** Framework-free state machine; the server remains the authority for permissions. */

class CommentManager(
    private val scope: CoroutineScope,
    private val currentUserId: () -> String?,
    private val update: suspend (String, String) -> ApiResult<QiitaComment>,
    private val delete: suspend (String) -> ApiResult<Unit>,
    private val onUpdated: (QiitaComment) -> Unit,
    private val onDeleted: (QiitaComment) -> Unit,
) {
    private val _state = MutableStateFlow(CommentManagementState())
    val state: StateFlow<CommentManagementState> = _state.asStateFlow()
    private var activeJob: Job? = null

    fun edit(comment: QiitaComment) {
        if (_state.value.busy || !canManageComment(comment, currentUserId())) return
        _state.value = CommentManagementState(editing = comment, body = comment.body)
    }

    fun requestDelete(comment: QiitaComment) {
        if (_state.value.busy || !canManageComment(comment, currentUserId())) return
        _state.value = CommentManagementState(deleting = comment)
    }

    fun setBody(body: String) {
        if (!_state.value.busy && _state.value.editing != null) {
            _state.update { it.copy(body = body, error = "") }
        }
    }

    fun dismiss() {
        if (!_state.value.busy) reset()
    }

    fun reset() {
        activeJob?.cancel()
        activeJob = null
        _state.value = CommentManagementState()
    }

    fun save() {
        val snapshot = _state.value
        val comment = snapshot.editing ?: return
        if (snapshot.busy || snapshot.body.isBlank()) return
        val userId = currentUserId()
        if (!canManageComment(comment, userId)) {
            reset()
            return
        }
        _state.update { it.copy(busy = true, error = "") }
        activeJob = scope.launch {
            val result = update(comment.id, snapshot.body)
            ensureActive()
            if (currentUserId() != userId) {
                reset()
                return@launch
            }
            when (result) {
                is ApiResult.Success -> {
                    onUpdated(result.data)
                    _state.value = CommentManagementState()
                }
                is ApiResult.Failure -> _state.update { it.copy(busy = false, error = result.message) }
            }
        }
    }

    fun confirmDelete() {
        val snapshot = _state.value
        val comment = snapshot.deleting ?: return
        if (snapshot.busy) return
        val userId = currentUserId()
        if (!canManageComment(comment, userId)) {
            reset()
            return
        }
        _state.update { it.copy(busy = true, error = "") }
        activeJob = scope.launch {
            val result = delete(comment.id)
            ensureActive()
            if (currentUserId() != userId) {
                reset()
                return@launch
            }
            when (result) {
                is ApiResult.Success -> {
                    onDeleted(comment)
                    _state.value = CommentManagementState()
                }
                is ApiResult.Failure -> _state.update { it.copy(busy = false, error = result.message) }
            }
        }
    }
}
