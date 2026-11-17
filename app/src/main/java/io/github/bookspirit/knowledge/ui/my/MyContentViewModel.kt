package io.github.bookspirit.knowledge.ui.my

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.bookspirit.knowledge.KnowledgeApplication
import io.github.bookspirit.knowledge.data.SessionState
import io.github.bookspirit.knowledge.qiita.ApiResult
import io.github.bookspirit.knowledge.qiita.PagingList
import io.github.bookspirit.knowledge.qiita.PagingUiState
import io.github.bookspirit.knowledge.qiita.QiitaItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Own articles and stocks. Articles come from the authenticated endpoint so private posts
 * remain reachable after the lists were merged into the account page.
 */
class MyContentViewModel(application: Application) : AndroidViewModel(application) {

    private val container = (application as KnowledgeApplication).container
    private val repository = container.repository

    private val posts = PagingList<QiitaItem>(viewModelScope, itemKey = { it.id.takeIf(String::isNotBlank) })
    val postsState: StateFlow<PagingUiState<QiitaItem>> = posts.state

    private val stocks = PagingList<QiitaItem>(viewModelScope, itemKey = { it.id.takeIf(String::isNotBlank) })
    val stocksState: StateFlow<PagingUiState<QiitaItem>> = stocks.state

    private val _selectedTab = MutableStateFlow(0)
    val selectedTab: StateFlow<Int> = _selectedTab.asStateFlow()

    val session: StateFlow<SessionState> = container.session.state

    private var startedFor: String? = null
    private var stocksStarted = false

    init {
        viewModelScope.launch {
            container.session.state.collect { session ->
                when (session) {
                    is SessionState.LoggedIn -> {
                        if (startedFor != session.user.id) {
                            startedFor = session.user.id
                            stocksStarted = false
                            stocks.clear()
                            posts.start { page -> repository.getMyItems(page) }
                        }
                    }
                    is SessionState.LoggedOut -> {
                        startedFor = null
                        stocksStarted = false
                        posts.clear()
                        stocks.clear()
                    }
                }
            }
        }
    }

    fun selectTab(index: Int) {
        _selectedTab.value = if (index == 1) 1 else 0
        if (_selectedTab.value == 1) loadStocks()
    }

    fun refresh() {
        if (startedFor == null) return
        if (_selectedTab.value == 0) posts.refresh() else stocks.refresh()
    }

    fun loadMore() {
        if (_selectedTab.value == 0) posts.loadMore() else stocks.loadMore()
    }

    fun retry() {
        if (_selectedTab.value == 0) posts.retry() else stocks.retry()
    }

    private fun loadStocks() {
        val userId = container.session.currentUser()?.id ?: return
        if (stocksStarted) return
        stocksStarted = true
        stocks.start { page -> repository.getUserStocks(userId, page) }
    }
}
