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

package io.github.bookspirit.knowledge.ui.user

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.bookspirit.knowledge.KnowledgeApplication
import io.github.bookspirit.knowledge.R
import io.github.bookspirit.knowledge.qiita.ApiResult
import io.github.bookspirit.knowledge.qiita.PagingList
import io.github.bookspirit.knowledge.qiita.PagingUiState
import io.github.bookspirit.knowledge.qiita.QiitaItem
import io.github.bookspirit.knowledge.qiita.QiitaUser
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class UserProfileState(
    val user: QiitaUser? = null,
    val loading: Boolean = false,
    val error: String = "",
    val following: Boolean = false,
    val followPending: Boolean = false,
    val isSelf: Boolean = false,
)

class UserViewModel(application: Application) : AndroidViewModel(application) {

    private val container = (application as KnowledgeApplication).container
    private val repository = container.repository

    private val _profile = MutableStateFlow(UserProfileState())
    val profile: StateFlow<UserProfileState> = _profile.asStateFlow()

    private val posts = PagingList<QiitaItem>(viewModelScope, itemKey = { it.id.takeIf(String::isNotBlank) })
    val postsState: StateFlow<PagingUiState<QiitaItem>> = posts.state

    private val stocks = PagingList<QiitaItem>(viewModelScope, itemKey = { it.id.takeIf(String::isNotBlank) })
    val stocksState: StateFlow<PagingUiState<QiitaItem>> = stocks.state

    private val _selectedTab = MutableStateFlow(0)
    val selectedTab: StateFlow<Int> = _selectedTab.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 2)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private var userId: String = ""
    private var started = false
    private var stocksStarted = false

    init {
        viewModelScope.launch {
            container.session.state.collect {
                if (userId.isNotBlank()) {
                    val self = container.session.currentUser()?.id == userId
                    _profile.update { it.copy(isSelf = self) }
                    checkFollowing()
                }
            }
        }
    }

    fun load(id: String) {
        if (id.isBlank()) {
            _profile.value = UserProfileState(
                loading = false,
                error = getApplication<Application>().getString(R.string.error_not_found),
            )
            return
        }
        if (started && id == userId) return
        userId = id
        started = true
        stocksStarted = false
        _selectedTab.value = 0
        _profile.value = UserProfileState(loading = true)
        stocks.clear()
        posts.start { page -> repository.getUserItems(id, page) }
        loadProfile()
    }

    fun selectTab(index: Int) {
        _selectedTab.value = index
        if (index == 1) loadStocks()
    }

    fun refresh() {
        if (userId.isBlank()) return
        loadProfile()
        posts.refresh()
        if (stocksStarted) stocks.refresh()
    }

    fun loadMorePosts() = posts.loadMore()

    fun retryPosts() = posts.retry()

    fun loadMoreStocks() = stocks.loadMore()

    fun retryStocks() = stocks.retry()

    fun toggleFollow() {
        val current = _profile.value
        val user = current.user ?: return
        if (current.followPending || current.isSelf || !container.session.isLoggedIn) return
        val target = !current.following
        val delta = if (target) 1 else -1
        _profile.update {
            it.copy(
                following = target,
                followPending = true,
                user = user.copy(followersCount = (user.followersCount + delta).coerceAtLeast(0)),
            )
        }
        viewModelScope.launch {
            val result = if (target) repository.follow(userId) else repository.unfollow(userId)
            when (result) {
                is ApiResult.Success -> _profile.update { it.copy(followPending = false) }
                is ApiResult.Failure -> {
                    _profile.update {
                        it.copy(
                            following = !target,
                            followPending = false,
                            user = it.user?.copy(
                                followersCount = (it.user.followersCount - delta).coerceAtLeast(0),
                            ),
                        )
                    }
                    _messages.emit(result.message)
                }
            }
        }
    }

    private fun loadProfile() {
        viewModelScope.launch {
            when (val result = repository.getUser(userId)) {
                is ApiResult.Success -> {
                    _profile.update {
                        it.copy(
                            user = result.data,
                            loading = false,
                            error = "",
                            isSelf = container.session.currentUser()?.id == userId,
                        )
                    }
                    checkFollowing()
                }
                is ApiResult.Failure -> {
                    _profile.update {
                        it.copy(loading = false, error = result.message)
                    }
                }
            }
        }
    }

    private fun checkFollowing() {
        val me = container.session.currentUser()?.id
        if (me == null || me == userId) {
            _profile.update { it.copy(following = false) }
            return
        }
        viewModelScope.launch {
            when (val result = repository.isFollowing(userId)) {
                is ApiResult.Success -> _profile.update { it.copy(following = result.data) }
                is ApiResult.Failure -> Unit
            }
        }
    }

    private fun loadStocks() {
        if (stocksStarted || userId.isBlank()) return
        stocksStarted = true
        stocks.start { page -> repository.getUserStocks(userId, page) }
    }
}
