package io.github.bookspirit.knowledge.ui.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.bookspirit.knowledge.KnowledgeApplication
import io.github.bookspirit.knowledge.qiita.ApiResult
import io.github.bookspirit.knowledge.qiita.PagingList
import io.github.bookspirit.knowledge.qiita.PagingUiState
import io.github.bookspirit.knowledge.qiita.QiitaItem
import io.github.bookspirit.knowledge.qiita.QiitaTagSummary
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class FeedMode(val query: String?) {
    Latest(null),
    Popular("stocks:>20");

    fun toggled(): FeedMode = if (this == Latest) Popular else Latest
}

class HomeViewModel(application: Application) : AndroidViewModel(application) {

    private val container = (application as KnowledgeApplication).container
    private val paging = PagingList<QiitaItem>(viewModelScope, itemKey = { it.id.takeIf(String::isNotBlank) })

    val feed: StateFlow<PagingUiState<QiitaItem>> = paging.state

    private val _mode = MutableStateFlow(FeedMode.Latest)
    val mode: StateFlow<FeedMode> = _mode.asStateFlow()

    private val _tags = MutableStateFlow<List<QiitaTagSummary>>(emptyList())
    val tags: StateFlow<List<QiitaTagSummary>> = _tags.asStateFlow()

    private val _tagsError = MutableStateFlow("")
    val tagsError: StateFlow<String> = _tagsError.asStateFlow()

    private var tagsJob: Job? = null

    init {
        loadFeed()
        loadTags()
    }

    fun setMode(next: FeedMode) {
        if (_mode.value == next) return
        _mode.value = next
        loadFeed()
    }

    fun loadFeed() {
        paging.start { page ->
            container.repository.getItems(page, _mode.value.query)
        }
    }

    fun refresh() {
        paging.refresh()
        loadTags()
    }

    fun loadMore() = paging.loadMore()

    fun retry() = paging.retry()

    fun loadTags() {
        tagsJob?.cancel()
        _tagsError.value = ""
        tagsJob = viewModelScope.launch {
            when (val result = container.repository.getPopularTags()) {
                is ApiResult.Success -> _tags.value = result.data
                is ApiResult.Failure -> _tagsError.value = result.message
            }
        }
    }
}
