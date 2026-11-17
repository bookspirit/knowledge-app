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
                    val changed = _profile.value.isSelf != self
                    _profile.update { it.copy(isSelf = self) }
                    checkFollowing()
                    if (changed && started) posts.start { page -> loadPosts(userId, page) }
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
        posts.start { page -> loadPosts(id, page) }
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

    /**
     * Own profile uses the authenticated endpoint so private posts stay reachable after the
     * separate "my articles" screen was merged into this page.
     */
    private suspend fun loadPosts(userId: String, page: Int) =
        if (usesAuthenticatedPosts(container.session.currentUser()?.id, userId)) {
            repository.getMyItems(page)
        } else {
            repository.getUserItems(userId, page)
        }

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

/** Own profile reads the authenticated list so private articles remain visible. */
internal fun usesAuthenticatedPosts(viewerId: String?, profileId: String): Boolean =
    !viewerId.isNullOrBlank() && viewerId == profileId
