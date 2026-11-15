package io.github.bookspirit.knowledge.qiita

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PagingUiState<T>(
    val items: List<T> = emptyList(),
    val initialLoading: Boolean = false,
    val loadingMore: Boolean = false,
    val hasMore: Boolean = true,
    val error: String = "",
    val refreshing: Boolean = false,
) {
    val isInitialError: Boolean
        get() = items.isEmpty() && error.isNotEmpty() && !initialLoading

    val isInitialEmpty: Boolean
        get() = items.isEmpty() && error.isEmpty() && !initialLoading && !hasMore
}

/**
 * Small, framework-free pagination helper shared by all list screens.
 *
 * [start] replaces the current feed (used for a new query/tab), [loadMore]
 * appends, and [refresh] keeps the current items visible while page 1 reloads.
 */
class PagingList<T>(
    private val scope: CoroutineScope,
    private val perPage: Int = 20,
) {
    private val _state = MutableStateFlow(PagingUiState<T>())
    val state: StateFlow<PagingUiState<T>> = _state.asStateFlow()

    private var loader: (suspend (Int) -> ApiResult<List<T>>)? = null
    private var nextPage = 1
    private var activeJob: Job? = null

    fun start(loader: suspend (Int) -> ApiResult<List<T>>) {
        this.loader = loader
        nextPage = 1
        activeJob?.cancel()
        _state.value = PagingUiState(initialLoading = true)
        activeJob = scope.launch { load(1, replace = true) }
    }

    fun loadMore() {
        val loader = loader ?: return
        val current = _state.value
        if (current.initialLoading || current.loadingMore || current.refreshing || !current.hasMore) return
        if (activeJob?.isActive == true) return
        val page = nextPage
        activeJob = scope.launch { load(page, replace = false) }
    }

    fun refresh() {
        val loader = loader ?: return
        if (activeJob?.isActive == true) return
        _state.update { it.copy(refreshing = true, error = "") }
        activeJob = scope.launch {
            when (val result = loader(1)) {
                is ApiResult.Success -> {
                    nextPage = 2
                    _state.value = PagingUiState(
                        items = result.data,
                        hasMore = result.data.size == perPage,
                    )
                }
                is ApiResult.Failure -> _state.update {
                    it.copy(refreshing = false, error = result.message)
                }
            }
        }
    }

    fun retry() {
        val loader = loader ?: return
        if (_state.value.items.isEmpty()) {
            start(loader)
        } else {
            loadMore()
        }
    }

    fun clear() {
        activeJob?.cancel()
        loader = null
        nextPage = 1
        _state.value = PagingUiState()
    }

    fun prepend(item: T) {
        _state.update { it.copy(items = listOf(item) + it.items) }
    }

    private suspend fun load(page: Int, replace: Boolean) {
        val loader = loader ?: return
        if (!replace) {
            _state.update { it.copy(loadingMore = true, error = "") }
        }
        when (val result = loader(page)) {
            is ApiResult.Success -> {
                _state.update { current ->
                    current.copy(
                        items = if (replace) result.data else current.items + result.data,
                        initialLoading = false,
                        loadingMore = false,
                        hasMore = result.data.size == perPage,
                        error = "",
                    )
                }
                nextPage = page + 1
            }
            is ApiResult.Failure -> {
                _state.update { current ->
                    current.copy(
                        initialLoading = false,
                        loadingMore = false,
                        error = result.message,
                    )
                }
            }
        }
    }
}
