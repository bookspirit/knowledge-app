package io.github.bookspirit.knowledge.ui.my

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.bookspirit.knowledge.KnowledgeApplication
import io.github.bookspirit.knowledge.data.SessionState
import io.github.bookspirit.knowledge.qiita.PagingList
import io.github.bookspirit.knowledge.qiita.PagingUiState
import io.github.bookspirit.knowledge.qiita.QiitaItem
import kotlinx.coroutines.flow.StateFlow

/** One list per account entry: own articles or own stocks. */
class MyArticlesViewModel(application: Application) : AndroidViewModel(application) {

    private val container = (application as KnowledgeApplication).container
    private val repository = container.repository

    private val paging = PagingList<QiitaItem>(viewModelScope, itemKey = { it.id.takeIf(String::isNotBlank) })
    val state: StateFlow<PagingUiState<QiitaItem>> = paging.state

    val session: StateFlow<SessionState> = container.session.state

    private var loadedKind: Int? = null

    fun load(kind: Int) {
        if (loadedKind == kind) return
        val userId = container.session.currentUser()?.id ?: return
        loadedKind = kind
        paging.start { page ->
            if (kind == KIND_STOCKS) repository.getUserStocks(userId, page) else repository.getMyItems(page)
        }
    }

    fun refresh() = paging.refresh()

    fun loadMore() = paging.loadMore()

    fun retry() = paging.retry()

    /** Reloads page 1 when coming back from detail, so edits and deletions are reflected. */
    fun refreshOnReturn(kind: Int) {
        if (loadedKind != kind) {
            load(kind)
            return
        }
        val current = state.value
        if (current.initialLoading || current.loadingMore || current.refreshing) return
        if (current.items.isNotEmpty()) paging.refresh()
    }

    companion object {
        const val KIND_ARTICLES = 0
        const val KIND_STOCKS = 1
    }
}
