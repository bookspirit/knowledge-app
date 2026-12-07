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
