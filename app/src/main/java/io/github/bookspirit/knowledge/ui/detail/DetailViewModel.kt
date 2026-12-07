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

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.bookspirit.knowledge.KnowledgeApplication
import io.github.bookspirit.knowledge.R
import io.github.bookspirit.knowledge.data.SessionState
import io.github.bookspirit.knowledge.data.OfflineSaveResult
import io.github.bookspirit.knowledge.qiita.ApiResult
import io.github.bookspirit.knowledge.qiita.PagingList
import io.github.bookspirit.knowledge.qiita.PagingUiState
import io.github.bookspirit.knowledge.qiita.QiitaComment
import io.github.bookspirit.knowledge.qiita.QiitaItem
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

data class DetailUiState(
    val article: QiitaItem? = null,
    val loading: Boolean = false,
    val refreshing: Boolean = false,
    val error: String = "",
    val liked: Boolean = false,
    val stocked: Boolean = false,
    val likePending: Boolean = false,
    val stockPending: Boolean = false,
    val commentSending: Boolean = false,
    val offlineCopy: Boolean = false,
    val offlineSaved: Boolean = false,
    val offlinePending: Boolean = false,
    val offlineError: String = "",
    val deleting: Boolean = false,
    val deleteError: String = "",
)

class DetailViewModel(application: Application) : AndroidViewModel(application) {

    private val container = (application as KnowledgeApplication).container
    private val repository = container.repository

    private val _state = MutableStateFlow(DetailUiState())
    val state: StateFlow<DetailUiState> = _state.asStateFlow()

    // The official comments endpoint does not declare pagination parameters.
    private val comments = PagingList<QiitaComment>(
        viewModelScope,
        perPage = Int.MAX_VALUE,
        maxPages = 1,
        itemKey = { it.id.takeIf(String::isNotBlank) },
    )
    val commentsState: StateFlow<PagingUiState<QiitaComment>> = comments.state

    val commentManager = CommentManager(
        scope = viewModelScope,
        currentUserId = { container.session.currentUser()?.id },
        update = repository::updateComment,
        delete = repository::deleteComment,
        onUpdated = { comment -> comments.updateItems({ it.id == comment.id }) { comment } },
        onDeleted = { comment ->
            comments.removeItems { it.id == comment.id }
            _state.update { current ->
                current.copy(article = current.article?.let {
                    it.copy(commentsCount = (it.commentsCount - 1).coerceAtLeast(0))
                })
            }
            _state.value.article?.let(repository::cacheItem)
        },
    )

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private val _commentPosted = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val commentPosted: SharedFlow<Unit> = _commentPosted.asSharedFlow()

    private val _articleDeleted = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val articleDeleted: SharedFlow<Unit> = _articleDeleted.asSharedFlow()

    private var itemId: String = ""
    private var started = false
    private var statusJob: Job? = null

    init {
        viewModelScope.launch { container.offlineArticles.refreshIndex() }
        viewModelScope.launch {
            container.offlineArticles.entries.collect { entries ->
                _state.update { current -> current.copy(offlineSaved = entries.any { it.id == itemId }) }
            }
        }
        viewModelScope.launch {
            container.session.state.map { (it as? SessionState.LoggedIn)?.user?.id }
                .distinctUntilChanged().collect { commentManager.reset() }
        }
        viewModelScope.launch {
            container.session.state.collect { session ->
                when (session) {
                    is SessionState.LoggedOut -> _state.update {
                        it.copy(liked = false, stocked = false)
                    }
                    is SessionState.LoggedIn -> if (itemId.isNotBlank()) checkStatus()
                }
            }
        }
    }

    fun load(id: String) {
        if (id.isBlank()) {
            _state.update {
                it.copy(
                    loading = false,
                    refreshing = false,
                    error = getApplication<Application>().getString(R.string.error_not_found),
                )
            }
            return
        }
        if (started && id == itemId) return
        itemId = id
        started = true

        val cached = repository.cachedItem(id)
        _state.value = DetailUiState(
            article = cached,
            loading = cached == null,
            refreshing = cached != null,
            offlineSaved = container.offlineArticles.entries.value.any { it.id == id },
        )
        comments.clear()
        commentManager.reset()
        comments.start { repository.getComments(id) }
        if (container.session.isLoggedIn) checkStatus()
        loadArticle()
    }

    fun retry() {
        if (itemId.isBlank()) return
        val hasArticle = _state.value.article != null
        _state.update {
            it.copy(
                loading = !hasArticle,
                refreshing = hasArticle,
                error = "",
            )
        }
        loadArticle()
        if (commentsState.value.items.isEmpty()) comments.retry()
    }

    fun toggleOffline() {
        val article = _state.value.article ?: return
        if (article.private || article.id.isBlank() || _state.value.offlinePending) return
        _state.update { it.copy(offlinePending = true, offlineError = "") }
        viewModelScope.launch {
            if (_state.value.offlineSaved) {
                container.offlineArticles.remove(article.id)
                _state.update { it.copy(offlinePending = false, offlineSaved = false, offlineError = "") }
                _messages.emit(getApplication<Application>().getString(R.string.offline_removed))
                return@launch
            }
            when (container.offlineArticles.save(article)) {
                OfflineSaveResult.Saved, OfflineSaveResult.AlreadySaved -> {
                    _state.update { it.copy(offlinePending = false, offlineSaved = true, offlineError = "") }
                    _messages.emit(getApplication<Application>().getString(R.string.offline_saved))
                }
                OfflineSaveResult.SavedWithMissingImages -> {
                    _state.update { it.copy(offlinePending = false, offlineSaved = true, offlineError = "") }
                    _messages.emit(getApplication<Application>().getString(R.string.offline_saved_images_partial))
                }
                OfflineSaveResult.PrivateArticle -> offlineSaveFailure(R.string.offline_private)
                OfflineSaveResult.UnsupportedArticle -> offlineSaveFailure(R.string.offline_unsupported)
                OfflineSaveResult.MissingBody -> offlineSaveFailure(R.string.offline_missing_body)
                OfflineSaveResult.ItemTooLarge -> offlineSaveFailure(R.string.offline_item_too_large)
                OfflineSaveResult.LimitReached -> offlineSaveFailure(R.string.offline_limit_reached)
                OfflineSaveResult.Failed -> offlineSaveFailure(R.string.offline_save_failed)
            }
        }
    }

    private fun offlineSaveFailure(messageRes: Int) {
        val message = getApplication<Application>().getString(messageRes)
        _state.update { it.copy(offlinePending = false, offlineError = message) }
        viewModelScope.launch { _messages.emit(message) }
    }

    fun toggleLike() {
        val current = _state.value
        val article = current.article ?: return
        if (current.likePending || !container.session.isLoggedIn) return
        val target = !current.liked
        val delta = if (target) 1 else -1
        _state.update {
            it.copy(
                liked = target,
                likePending = true,
                article = article.copy(likesCount = (article.likesCount + delta).coerceAtLeast(0)),
            )
        }
        viewModelScope.launch {
            val result = if (target) repository.like(itemId) else repository.unlike(itemId)
            when (result) {
                is ApiResult.Success -> _state.update { it.copy(likePending = false) }
                is ApiResult.Failure -> {
                    _state.update {
                        it.copy(
                            liked = !target,
                            likePending = false,
                            article = it.article?.copy(
                                likesCount = (it.article.likesCount - delta).coerceAtLeast(0),
                            ),
                        )
                    }
                    _messages.emit(result.message)
                }
            }
        }
    }

    fun toggleStock() {
        val current = _state.value
        val article = current.article ?: return
        if (current.stockPending || !container.session.isLoggedIn) return
        val target = !current.stocked
        val delta = if (target) 1 else -1
        _state.update {
            it.copy(
                stocked = target,
                stockPending = true,
                article = article.copy(stocksCount = (article.stocksCount + delta).coerceAtLeast(0)),
            )
        }
        viewModelScope.launch {
            val result = if (target) repository.stock(itemId) else repository.unstock(itemId)
            when (result) {
                is ApiResult.Success -> _state.update { it.copy(stockPending = false) }
                is ApiResult.Failure -> {
                    _state.update {
                        it.copy(
                            stocked = !target,
                            stockPending = false,
                            article = it.article?.copy(
                                stocksCount = (it.article.stocksCount - delta).coerceAtLeast(0),
                            ),
                        )
                    }
                    _messages.emit(result.message)
                }
            }
        }
    }

    fun postComment(text: String) {
        val body = text.trim()
        if (body.isEmpty() || _state.value.commentSending || !container.session.isLoggedIn) return
        _state.update { it.copy(commentSending = true) }
        viewModelScope.launch {
            when (val result = repository.postComment(itemId, body)) {
                is ApiResult.Success -> {
                    _state.update { current ->
                        current.copy(
                            commentSending = false,
                            article = current.article?.copy(
                                commentsCount = current.article.commentsCount + 1,
                            ),
                        )
                    }
                    comments.prepend(result.data)
                    _state.value.article?.let(repository::cacheItem)
                    _commentPosted.emit(Unit)
                }
                is ApiResult.Failure -> {
                    _state.update { it.copy(commentSending = false) }
                    _messages.emit(result.message)
                }
            }
        }
    }

    fun loadMoreComments() = comments.loadMore()

    fun retryComments() = comments.retry()

    /** Deletes the open article after the user confirms in the dialog. */

    fun deleteArticle() {
        val article = _state.value.article ?: return
        if (_state.value.deleting) return
        _state.update { it.copy(deleting = true, deleteError = "") }
        viewModelScope.launch {
            when (val result = repository.deleteItem(article.id)) {
                is ApiResult.Success -> {
                    container.offlineArticles.remove(article.id)
                    _state.update { it.copy(deleting = false, deleteError = "") }
                    _articleDeleted.emit(Unit)
                }
                is ApiResult.Failure -> {
                    _state.update { it.copy(deleting = false, deleteError = result.message) }
                    _messages.emit(result.message)
                }
            }
        }
    }

    /** Silently reloads after returning from the editor so an updated article is shown. */
    fun refreshAfterReturn() {
        if (itemId.isBlank() || _state.value.article == null) return
        viewModelScope.launch {
            when (val result = repository.getItem(itemId)) {
                is ApiResult.Success -> {
                    repository.cacheItem(result.data)
                    _state.update {
                        it.copy(
                            article = result.data,
                            loading = false,
                            refreshing = false,
                            error = "",
                            offlineCopy = false,
                        )
                    }
                    checkStatus()
                }
                is ApiResult.Failure -> Unit
            }
        }
    }

    private fun loadArticle() {
        viewModelScope.launch {
            when (val result = repository.getItem(itemId)) {
                is ApiResult.Success -> {
                    repository.cacheItem(result.data)
                    container.readingHistory.record(result.data, System.currentTimeMillis())
                    _state.update {
                        it.copy(
                            article = result.data,
                            loading = false,
                            refreshing = false,
                            error = "",
                            offlineCopy = false,
                        )
                    }
                    checkStatus()
                }
                is ApiResult.Failure -> {
                    val offline = container.offlineArticles.get(itemId)
                    if (offline != null) {
                        repository.cacheItem(offline)
                        _state.update {
                            it.copy(article = offline, loading = false, refreshing = false, error = "", offlineCopy = true)
                        }
                    } else {
                        val currentArticle = _state.value.article
                        _state.update {
                            it.copy(
                                loading = false,
                                refreshing = false,
                                error = if (it.article == null) result.message else "",
                            )
                        }
                        if (currentArticle == null) _messages.emit(getApplication<Application>().getString(R.string.offline_cannot_open))
                    }
                    if (_state.value.article != null && !_state.value.offlineCopy) {
                        _messages.emit(result.message)
                    }
                }
            }
        }
    }

    private fun checkStatus() {
        if (itemId.isBlank() || !container.session.isLoggedIn) return
        statusJob?.cancel()
        statusJob = viewModelScope.launch {
            val liked = repository.isLiked(itemId)
            val stocked = repository.isStocked(itemId)
            _state.update {
                it.copy(
                    liked = (liked as? ApiResult.Success)?.data ?: it.liked,
                    stocked = (stocked as? ApiResult.Success)?.data ?: it.stocked,
                )
            }
        }
    }
}
