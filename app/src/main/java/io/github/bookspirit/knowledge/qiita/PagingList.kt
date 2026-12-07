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
    private val maxPages: Int = 100,
    private val itemKey: ((T) -> String?)? = null,
) {
    private val _state = MutableStateFlow(PagingUiState<T>())
    val state: StateFlow<PagingUiState<T>> = _state.asStateFlow()

    private var loader: (suspend (Int) -> ApiResult<List<T>>)? = null
    private var nextPage = 1
    private var activeJob: Job? = null
    private var refreshFailed = false

    fun start(loader: suspend (Int) -> ApiResult<List<T>>) {
        this.loader = loader
        nextPage = 1
        refreshFailed = false
        activeJob?.cancel()
        _state.value = PagingUiState(initialLoading = true)
        activeJob = scope.launch { load(1, replace = true) }
    }

    fun loadMore() {
        if (loader == null || refreshFailed) return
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
                    refreshFailed = false
                    _state.value = PagingUiState(
                        items = mergeItems(emptyList(), result.data),
                        hasMore = result.data.size == perPage && maxPages > 1,
                    )
                }
                is ApiResult.Failure -> {
                    refreshFailed = true
                    _state.update { it.copy(refreshing = false, error = result.message) }
                }
            }
        }
    }

    fun retry() {
        val loader = loader ?: return
        if (refreshFailed) {
            refresh()
        } else if (_state.value.items.isEmpty()) {
            start(loader)
        } else {
            loadMore()
        }
    }

    fun clear() {
        activeJob?.cancel()
        loader = null
        nextPage = 1
        refreshFailed = false
        _state.value = PagingUiState()
    }

    fun prepend(item: T) {
        val key = itemKey?.invoke(item)
        _state.update { current ->
            val remaining = if (key == null) current.items else current.items.filterNot { itemKey.invoke(it) == key }
            current.copy(items = listOf(item) + remaining)
        }
    }

    fun updateItems(predicate: (T) -> Boolean, transform: (T) -> T) {
        _state.update { current ->
            current.copy(items = current.items.map { if (predicate(it)) transform(it) else it })
        }
    }

    fun removeItems(predicate: (T) -> Boolean) {
        _state.update { it.copy(items = it.items.filterNot(predicate)) }
    }

    private fun mergeItems(existing: List<T>, incoming: List<T>): List<T> {
        val keyOf = itemKey ?: return existing + incoming
        val result = mutableListOf<T>()
        val positions = mutableMapOf<String, Int>()
        (existing + incoming).forEach { item ->
            val key = keyOf(item)
            val position = key?.let(positions::get)
            if (position != null) {
                result[position] = item
            } else {
                if (key != null) positions[key] = result.size
                result.add(item)
            }
        }
        return result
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
                        items = mergeItems(if (replace) emptyList() else current.items, result.data),
                        initialLoading = false,
                        loadingMore = false,
                        hasMore = result.data.size == perPage && page < maxPages,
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
