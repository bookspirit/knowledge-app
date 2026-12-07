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

package io.github.bookspirit.knowledge.ui.user

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.bookspirit.knowledge.KnowledgeApplication
import io.github.bookspirit.knowledge.R
import io.github.bookspirit.knowledge.qiita.ApiResult
import io.github.bookspirit.knowledge.qiita.PagingList
import io.github.bookspirit.knowledge.qiita.PagingUiState
import io.github.bookspirit.knowledge.qiita.QiitaUser
import kotlinx.coroutines.flow.StateFlow

enum class ConnectionKind(val routeValue: String) {
    Followers("followers"),
    Followees("followees");

    companion object {
        fun fromRoute(value: String): ConnectionKind? = entries.firstOrNull { it.routeValue == value }
    }
}

class ConnectionsViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = (application as KnowledgeApplication).container.repository
    private val users = PagingList<QiitaUser>(viewModelScope, itemKey = { it.id.takeIf(String::isNotBlank) })
    val state: StateFlow<PagingUiState<QiitaUser>> = users.state
    private var loadedKey: Pair<String, ConnectionKind?>? = null

    fun load(userId: String, kind: ConnectionKind?) {
        val key = userId to kind
        if (loadedKey == key) return
        loadedKey = key
        users.start { page ->
            when {
                userId.isBlank() || kind == null -> ApiResult.Failure(
                    getApplication<Application>().getString(R.string.error_not_found),
                )
                kind == ConnectionKind.Followers -> repository.getFollowers(userId, page)
                else -> repository.getFollowees(userId, page)
            }
        }
    }

    fun refresh() = users.refresh()
    fun retry() = users.retry()
    fun loadMore() = users.loadMore()
}
