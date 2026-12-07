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

package io.github.bookspirit.knowledge.ui.tag

import io.github.bookspirit.knowledge.data.SessionState
import io.github.bookspirit.knowledge.qiita.ApiResult
import io.github.bookspirit.knowledge.qiita.PagingList
import io.github.bookspirit.knowledge.qiita.QiitaItem
import io.github.bookspirit.knowledge.qiita.QiitaTagSummary
import io.github.bookspirit.knowledge.qiita.TagSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TagUiState(
    val tagId: String = "",
    val tag: QiitaTagSummary? = null,
    val loading: Boolean = false,
    val error: String = "",
    val accountId: String? = null,
    val following: Boolean? = null,
    val checking: Boolean = false,
    val followPending: Boolean = false,
    val followError: String = "",
)

/** Owns independently cancellable public data, membership checks and mutations. */

class TagController(
    private val scope: CoroutineScope,
    private val source: TagSource,
    private val sessions: StateFlow<SessionState>,
    private val notFound: String,
) {
    private val _state = MutableStateFlow(TagUiState(accountId = accountId()))
    val state: StateFlow<TagUiState> = _state.asStateFlow()
    private val articles = PagingList<QiitaItem>(scope, itemKey = { it.id.takeIf(String::isNotBlank) })
    val articlesState = articles.state
    private var metadataJob: Job? = null
    private var statusJob: Job? = null
    private var mutationJob: Job? = null
    private var optimisticDelta = 0
    private var generation = 0L
    private var loaded = false

    init {
        scope.launch {
            sessions.map { (it as? SessionState.LoggedIn)?.user?.id }.distinctUntilChanged().collect {
                synchronizeAccount()
            }
        }
    }

    private fun accountId(): String? = (sessions.value as? SessionState.LoggedIn)?.user?.id

    fun load(tagId: String) {
        if (loaded && _state.value.tagId == tagId) return
        loaded = true
        generation++
        metadataJob?.cancel()
        statusJob?.cancel()
        mutationJob?.cancel()
        optimisticDelta = 0
        articles.clear()
        _state.value = TagUiState(tagId = tagId, accountId = accountId(), loading = tagId.isNotBlank())
        if (tagId.isBlank()) {
            _state.update { it.copy(error = notFound) }
            return
        }
        startArticles()
        loadMetadata()
        checkFollowing()
    }

    private fun synchronizeAccount(): Boolean {
        val account = accountId()
        if (_state.value.accountId == account) return false
        generation++
        metadataJob?.cancel()
        statusJob?.cancel()
        mutationJob?.cancel()
        _state.update {
            it.copy(
                accountId = account,
                tag = it.tag?.let { tag -> tag.copy(followersCount = (tag.followersCount - optimisticDelta).coerceAtLeast(0)) },
                following = null, checking = false, followPending = false, followError = "",
            )
        }
        optimisticDelta = 0
        if (_state.value.tagId.isNotBlank()) {
            startArticles()
            loadMetadata()
            checkFollowing()
        }
        return true
    }

    fun refresh() {
        if (synchronizeAccount()) return
        if (_state.value.tagId.isBlank() || _state.value.followPending) return
        articles.refresh()
        loadMetadata()
        checkFollowing()
    }

    fun loadMore() {
        if (!synchronizeAccount()) articles.loadMore()
    }

    fun retryArticles() {
        if (!synchronizeAccount()) articles.retry()
    }

    private fun startArticles() {
        val id = _state.value.tagId
        articles.start { page ->
            val result = source.getTagItems(id, page)
            // Even a transport that ignores cancellation must not restore old data.
            kotlin.coroutines.coroutineContext.ensureActive()
            result
        }
    }

    private fun loadMetadata() {
        metadataJob?.cancel()
        val id = _state.value.tagId
        val expected = generation
        _state.update { it.copy(loading = true, error = "") }
        metadataJob = scope.launch {
            val result = source.getTag(id)
            ensureActive()
            if (generation != expected) return@launch
            when (result) {
                is ApiResult.Success -> _state.update { it.copy(tag = result.data, loading = false) }
                is ApiResult.Failure -> _state.update { it.copy(loading = false, error = result.message) }
            }
        }
    }

    fun checkFollowing() {
        if (synchronizeAccount()) return
        val account = accountId() ?: return
        val current = _state.value
        if (current.tagId.isBlank() || current.followPending) return
        statusJob?.cancel()
        val expected = generation
        _state.update { it.copy(checking = true, followError = "", following = null) }
        statusJob = scope.launch {
            val result = source.isFollowingTag(current.tagId)
            ensureActive()
            if (generation != expected || accountId() != account) return@launch
            when (result) {
                is ApiResult.Success -> _state.update { it.copy(checking = false, following = result.data) }
                is ApiResult.Failure -> _state.update { it.copy(checking = false, followError = result.message) }
            }
        }
    }

    fun toggleFollow() {
        if (synchronizeAccount()) return
        val account = accountId() ?: return
        val current = _state.value
        val following = current.following ?: return
        if (current.tag == null || current.loading || current.followPending || current.checking) return
        statusJob?.cancel()
        val expected = generation
        val target = !following
        val targetCount = (current.tag.followersCount + if (target) 1 else -1).coerceAtLeast(0)
        optimisticDelta = targetCount - current.tag.followersCount
        _state.update {
            it.copy(
                following = target, followPending = true, followError = "",
                tag = current.tag.copy(followersCount = targetCount),
            )
        }
        mutationJob = scope.launch {
            val result = if (target) source.followTag(current.tagId) else source.unfollowTag(current.tagId)
            ensureActive()
            if (generation != expected || accountId() != account) return@launch
            optimisticDelta = 0
            when (result) {
                is ApiResult.Success -> _state.update { it.copy(followPending = false) }
                is ApiResult.Failure -> _state.update {
                    it.copy(following = following, followPending = false, followError = result.message, tag = current.tag)
                }
            }
        }
    }
}
