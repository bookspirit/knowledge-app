package io.github.bookspirit.knowledge.ui.search

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.bookspirit.knowledge.KnowledgeApplication

class SearchViewModel(application: Application) : AndroidViewModel(application) {

    private val container = (application as KnowledgeApplication).container
    private val controller = SearchController(
        scope = viewModelScope,
        loader = { page, query -> container.repository.getItems(page, query) },
        addHistory = container.preferences::addSearch,
    )
    val state = controller.state
    val query = controller.query
    val issues = controller.issues

    fun start(query: String, filters: SearchFilters = SearchFilters()): Boolean = controller.start(query, filters)
    fun clearIssues() = controller.clearIssues()
    fun refresh() = controller.refresh()
    fun loadMore() = controller.loadMore()
    fun retry() = controller.retry()
}
