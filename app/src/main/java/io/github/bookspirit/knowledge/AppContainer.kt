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

package io.github.bookspirit.knowledge

import android.content.Context
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.crossfade
import io.github.bookspirit.knowledge.data.AppPreferences
import io.github.bookspirit.knowledge.data.AuthStore
import io.github.bookspirit.knowledge.data.SessionManager
import io.github.bookspirit.knowledge.data.ReadingHistoryStore
import io.github.bookspirit.knowledge.data.OfflineArticleStore
import io.github.bookspirit.knowledge.data.DraftStore
import io.github.bookspirit.knowledge.qiita.ApiResult
import io.github.bookspirit.knowledge.qiita.QiitaApiClient
import io.github.bookspirit.knowledge.qiita.QiitaRepository
import io.github.bookspirit.knowledge.qiita.ResourceFailureMapper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Manual dependency graph. Small enough that a DI framework would add more
 * noise than value, but central enough that ViewModels never construct clients.
 */

class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    val preferences = AppPreferences(appContext)
    val session = SessionManager(AuthStore(appContext))

    private val moshi = QiitaApiClient.createMoshi()
    val readingHistory = ReadingHistoryStore(appContext, moshi)
    val offlineArticles = OfflineArticleStore(appContext, moshi)
    val drafts = DraftStore(appContext, moshi)
    private val okHttp = QiitaApiClient.createClient { session.currentToken() }
    private val service = QiitaApiClient.createService(okHttp, moshi)
    val repository = QiitaRepository(
        service = service,
        session = session,
        moshi = moshi,
        failureMapper = ResourceFailureMapper(appContext),
    )

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun start() {
        session.restore()
        appScope.launch { offlineArticles.refreshIndex() }
        if (!session.isLoggedIn) return
        appScope.launch {
            when (val result = repository.getAuthenticatedUser()) {
                is ApiResult.Success -> session.updateUser(result.data)
                is ApiResult.Failure -> if (result.unauthorized) session.signOut()
            }
        }
    }

    fun configureImageLoader() {
        SingletonImageLoader.setSafe { context ->
            ImageLoader.Builder(context)
                .components { add(OkHttpNetworkFetcherFactory()) }
                .crossfade(true)
                .build()
        }
    }
}
