package io.github.bookspirit.knowledge.ui.search

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.bookspirit.knowledge.KnowledgeApplication
import io.github.bookspirit.knowledge.qiita.PagingList
import io.github.bookspirit.knowledge.qiita.PagingUiState
import io.github.bookspirit.knowledge.qiita.QiitaItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SearchViewModel(application: Application) : AndroidViewModel(application) {

    private val container = (application as KnowledgeApplication).container
    private val paging = PagingList<QiitaItem>(viewModelScope, itemKey = { it.id.takeIf(String::isNotBlank) })

    val state: StateFlow<PagingUiState<QiitaItem>> = paging.state

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private var loadedFor: String? = null

    fun start(query: String) {
        val normalized = query.trim()
        _query.value = normalized
        if (normalized.isEmpty()) {
            loadedFor = null
            paging.clear()
            return
        }
        container.preferences.addSearch(normalized)
        val current = paging.state.value
        if (loadedFor == normalized &&
            (current.items.isNotEmpty() || current.initialLoading || current.loadingMore)
        ) {
            return
        }
        loadedFor = normalized
        paging.start { page -> container.repository.getItems(page, normalized) }
    }

    fun refresh() = paging.refresh()

    fun loadMore() = paging.loadMore()

    fun retry() = paging.retry()
}
