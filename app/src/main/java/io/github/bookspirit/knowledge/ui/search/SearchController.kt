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

package io.github.bookspirit.knowledge.ui.search

import io.github.bookspirit.knowledge.qiita.ApiResult
import io.github.bookspirit.knowledge.qiita.PagingList
import io.github.bookspirit.knowledge.qiita.QiitaItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class SearchController(
    scope: CoroutineScope,
    private val loader: suspend (Int, String) -> ApiResult<List<QiitaItem>>,
    private val addHistory: (String) -> Unit,
) {
    private val paging = PagingList<QiitaItem>(scope, itemKey = { it.id.takeIf(String::isNotBlank) })
    val state = paging.state
    private val _query = MutableStateFlow("")
    val query = _query.asStateFlow()
    private val _issues = MutableStateFlow<List<SearchFilterIssue>>(emptyList())
    val issues = _issues.asStateFlow()
    private var loadedFor: String? = null

    /** Invalid submissions leave the last valid result set and history untouched. */

    fun start(rawQuery: String, filters: SearchFilters = SearchFilters()): Boolean {
        val preview = SearchQueryBuilder.build(rawQuery, filters)
        _issues.value = preview.issues
        if (!preview.valid) return false
        val query = preview.query
        _query.value = query
        if (query.isBlank()) {
            loadedFor = null
            paging.clear()
            return true
        }
        addHistory(query)
        val current = paging.state.value
        if (loadedFor == query && (current.items.isNotEmpty() || current.initialLoading || current.loadingMore)) return true
        loadedFor = query
        paging.start { page ->
            val result = loader(page, query)
            kotlin.coroutines.coroutineContext.ensureActive()
            result
        }
        return true
    }

    fun clearIssues() { _issues.value = emptyList() }
    fun refresh() = paging.refresh()
    fun loadMore() = paging.loadMore()
    fun retry() = paging.retry()
}
