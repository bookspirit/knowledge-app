package io.github.bookspirit.knowledge.ui.my

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.bookspirit.knowledge.KnowledgeApplication
import io.github.bookspirit.knowledge.R
import io.github.bookspirit.knowledge.data.SessionState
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

data class LoginUiState(
    val visible: Boolean = false,
    val loading: Boolean = false,
    val error: String = "",
)

class MyViewModel(application: Application) : AndroidViewModel(application) {

    private val container = (application as KnowledgeApplication).container
    private val repository = container.repository

    val sessionState: StateFlow<SessionState> = container.session.state

    private val myPosts = PagingList<QiitaItem>(viewModelScope, itemKey = { it.id.takeIf(String::isNotBlank) })
    val myPostsState: StateFlow<PagingUiState<QiitaItem>> = myPosts.state

    private val myStocks = PagingList<QiitaItem>(viewModelScope, itemKey = { it.id.takeIf(String::isNotBlank) })
    val myStocksState: StateFlow<PagingUiState<QiitaItem>> = myStocks.state

    private val _selectedTab = MutableStateFlow(0)
    val selectedTab: StateFlow<Int> = _selectedTab.asStateFlow()

    private val _login = MutableStateFlow(LoginUiState())
    val login: StateFlow<LoginUiState> = _login.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 2)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private var startedFor: String? = null
    private var stocksStarted = false

    init {
        viewModelScope.launch {
            container.session.state.collect { session ->
                when (session) {
                    is SessionState.LoggedIn -> onLoggedIn(session.user)
                    is SessionState.LoggedOut -> onLoggedOut()
                }
            }
        }
    }

    fun selectTab(index: Int) {
        _selectedTab.value = index
        if (index == 1) loadStocks()
    }

    fun showLogin() {
        _login.update { it.copy(visible = true, error = "") }
    }

    fun dismissLogin() {
        if (_login.value.loading) return
        _login.value = LoginUiState()
    }

    fun login(token: String) {
        val trimmed = token.trim()
        if (trimmed.isEmpty()) {
            _login.update {
                it.copy(error = getApplication<Application>().getString(R.string.error_empty_token))
            }
            return
        }
        if (_login.value.loading) return
        _login.update { it.copy(loading = true, error = "") }
        viewModelScope.launch {
            when (val result = repository.validateToken(trimmed)) {
                is ApiResult.Success -> {
                    container.session.signIn(trimmed, result.data)
                    _login.value = LoginUiState()
                    _messages.emit(getApplication<Application>().getString(R.string.login_success))
                }
                is ApiResult.Failure -> {
                    val message = if (result.code == 401) {
                        getApplication<Application>().getString(R.string.login_invalid)
                    } else {
                        getApplication<Application>().getString(R.string.login_failed, result.message)
                    }
                    _login.update { it.copy(loading = false, error = message) }
                }
            }
        }
    }

    fun logout() {
        container.session.signOut()
        _login.value = LoginUiState()
    }

    fun refresh() {
        if (!container.session.isLoggedIn) return
        viewModelScope.launch {
            when (val result = repository.getAuthenticatedUser()) {
                is ApiResult.Success -> container.session.updateUser(result.data)
                is ApiResult.Failure -> _messages.emit(result.message)
            }
        }
        myPosts.refresh()
        if (stocksStarted) myStocks.refresh()
    }

    fun loadMorePosts() = myPosts.loadMore()

    fun retryPosts() = myPosts.retry()

    fun loadMoreStocks() = myStocks.loadMore()

    fun retryStocks() = myStocks.retry()

    private fun onLoggedIn(user: QiitaUser) {
        if (startedFor == user.id) return
        startedFor = user.id
        stocksStarted = false
        _selectedTab.value = 0
        myPosts.start { page -> repository.getMyItems(page) }
        myStocks.clear()
    }

    private fun onLoggedOut() {
        startedFor = null
        stocksStarted = false
        _selectedTab.value = 0
        myPosts.clear()
        myStocks.clear()
    }

    private fun loadStocks() {
        val user = container.session.currentUser() ?: return
        if (stocksStarted) return
        stocksStarted = true
        myStocks.start { page -> repository.getUserStocks(user.id, page) }
    }
}
