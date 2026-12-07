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

import com.squareup.moshi.Moshi
import io.github.bookspirit.knowledge.data.SessionManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.Response
import java.io.IOException

/**
 * Network facade for Qiita API v2. Keeps a tiny in-memory article cache so a
 * list tap can render the article immediately while the detail request runs.
 */

class QiitaRepository(
    private val service: QiitaApiService,
    private val session: SessionManager,
    private val moshi: Moshi,
    private val failureMapper: FailureMapper,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : TagSource {

    private val errorAdapter = moshi.adapter(QiitaError::class.java)

    private val cache = object : LinkedHashMap<String, QiitaItem>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, QiitaItem>?): Boolean =
            size > CACHE_SIZE
    }

    fun cacheItem(item: QiitaItem) {
        if (item.id.isBlank()) return
        synchronized(cache) { cache[item.id] = item }
    }

    fun cachedItem(id: String): QiitaItem? = synchronized(cache) { cache[id] }

    fun removeCachedItem(id: String) {
        synchronized(cache) { cache.remove(id) }
    }

    fun clearCache() {
        synchronized(cache) { cache.clear() }
    }

    suspend fun getItems(page: Int, query: String? = null): ApiResult<List<QiitaItem>> =
        request {
            service.getItems(page, PER_PAGE, query?.trim()?.takeIf { it.isNotEmpty() })
        }

    suspend fun getItem(itemId: String): ApiResult<QiitaItem> = request { service.getItem(itemId) }

    suspend fun postItem(
        title: String,
        body: String,
        tags: List<String>,
        private: Boolean = false,
    ): ApiResult<QiitaItem> = request {
        service.postItem(
            ItemRequest(
                title = title,
                body = body,
                tags = tags.map { TagRequest(name = it) },
                private = private,
            ),
        )
    }

    /** Updates a published article and keeps the detail cache in sync. */
    suspend fun updateItem(
        itemId: String,
        title: String,
        body: String,
        tags: List<String>,
        private: Boolean = false,
    ): ApiResult<QiitaItem> {
        val result = request {
            service.updateItem(
                itemId,
                ItemRequest(
                    title = title,
                    body = body,
                    tags = tags.map { TagRequest(name = it) },
                    private = private,
                ),
            )
        }
        if (result is ApiResult.Success) cacheItem(result.data)
        return result
    }

    suspend fun deleteItem(itemId: String): ApiResult<Unit> {
        val result = requestUnit { service.deleteItem(itemId) }
        if (result is ApiResult.Success) removeCachedItem(itemId)
        return result
    }

    suspend fun getComments(itemId: String): ApiResult<List<QiitaComment>> =
        request { service.getComments(itemId) }

    suspend fun updateComment(commentId: String, body: String): ApiResult<QiitaComment> =
        request { service.updateComment(commentId, CommentRequest(body)) }

    suspend fun deleteComment(commentId: String): ApiResult<Unit> =
        requestUnit { service.deleteComment(commentId) }

    suspend fun postComment(itemId: String, body: String): ApiResult<QiitaComment> =
        request { service.postComment(itemId, CommentRequest(body)) }

    suspend fun like(itemId: String): ApiResult<Unit> = requestUnit { service.like(itemId) }

    suspend fun unlike(itemId: String): ApiResult<Unit> = requestUnit { service.unlike(itemId) }

    suspend fun stock(itemId: String): ApiResult<Unit> = requestUnit { service.stock(itemId) }

    suspend fun unstock(itemId: String): ApiResult<Unit> = requestUnit { service.unstock(itemId) }

    suspend fun isLiked(itemId: String): ApiResult<Boolean> = checkMembership {
        service.checkLike(itemId)
    }

    suspend fun isStocked(itemId: String): ApiResult<Boolean> = checkMembership {
        service.checkStock(itemId)
    }

    suspend fun isFollowing(userId: String): ApiResult<Boolean> = checkMembership {
        service.checkFollowing(userId)
    }

    suspend fun follow(userId: String): ApiResult<Unit> = requestUnit { service.follow(userId) }

    suspend fun unfollow(userId: String): ApiResult<Unit> = requestUnit { service.unfollow(userId) }

    suspend fun getUser(userId: String): ApiResult<QiitaUser> = request { service.getUser(userId) }

    suspend fun getFollowers(userId: String, page: Int): ApiResult<List<QiitaUser>> =
        request { service.getFollowers(userId, page, PER_PAGE) }

    suspend fun getFollowees(userId: String, page: Int): ApiResult<List<QiitaUser>> =
        request { service.getFollowees(userId, page, PER_PAGE) }

    suspend fun getUserItems(userId: String, page: Int): ApiResult<List<QiitaItem>> =
        request { service.getUserItems(userId, page, PER_PAGE) }

    suspend fun getUserStocks(userId: String, page: Int): ApiResult<List<QiitaItem>> =
        request { service.getUserStocks(userId, page, PER_PAGE) }

    suspend fun getMyItems(page: Int): ApiResult<List<QiitaItem>> =
        request { service.getMyItems(page, PER_PAGE) }

    suspend fun getAuthenticatedUser(): ApiResult<QiitaUser> =
        request { service.getAuthenticatedUser() }

    suspend fun validateToken(token: String): ApiResult<QiitaUser> =
        request { service.getAuthenticatedUser("Bearer ${token.trim()}") }

    suspend fun getPopularTags(): ApiResult<List<QiitaTagSummary>> =
        request { service.getTags(page = 1, perPage = TAG_PER_PAGE, sort = "count") }

    override suspend fun getTag(tagId: String): ApiResult<QiitaTagSummary> = request { service.getTag(tagId) }

    override suspend fun getTagItems(tagId: String, page: Int): ApiResult<List<QiitaItem>> =
        request { service.getTagItems(tagId, page, PER_PAGE) }

    override suspend fun getFollowingTags(userId: String, page: Int): ApiResult<List<QiitaTagSummary>> =
        request { service.getFollowingTags(userId, page, PER_PAGE) }

    override suspend fun isFollowingTag(tagId: String): ApiResult<Boolean> = checkMembership(successCode = 200) {
        service.checkFollowingTag(tagId)
    }

    override suspend fun followTag(tagId: String): ApiResult<Unit> = requestUnit { service.followTag(tagId) }

    override suspend fun unfollowTag(tagId: String): ApiResult<Unit> = requestUnit { service.unfollowTag(tagId) }

    private suspend fun <T> request(block: suspend () -> Response<T>): ApiResult<T> =
        withContext(io) {
            try {
                val response = block()
                if (response.isSuccessful) {
                    val body = response.body()
                    if (body != null) {
                        ApiResult.Success(body)
                    } else {
                        ApiResult.Failure(failureMapper.message(null, null, null))
                    }
                } else {
                    failure(response)
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (throwable: Throwable) {
                ApiResult.Failure(failureMapper.message(null, null, throwable))
            }
        }

    private suspend fun requestUnit(block: suspend () -> Response<Unit>): ApiResult<Unit> =
        withContext(io) {
            try {
                val response = block()
                if (response.isSuccessful) ApiResult.Success(Unit) else failure(response)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (throwable: Throwable) {
                ApiResult.Failure(failureMapper.message(null, null, throwable))
            }
        }

    private suspend fun checkMembership(successCode: Int = 204, block: suspend () -> Response<Unit>): ApiResult<Boolean> =
        withContext(io) {
            try {
                val response = block()
                membershipStatus(response.code(), successCode)?.let { ApiResult.Success(it) } ?: failure(response)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (throwable: Throwable) {
                ApiResult.Failure(failureMapper.message(null, null, throwable))
            }
        }

    private fun failure(response: Response<*>): ApiResult.Failure {
        val code = response.code()
        val error = runCatching {
            response.errorBody()?.string()?.let { errorAdapter.fromJson(it) }
        }.getOrNull()
        if (code == 401) session.invalidate()
        return ApiResult.Failure(
            message = failureMapper.message(code, error?.type, null),
            code = code,
            type = error?.type,
            unauthorized = code == 401,
        )
    }

    private companion object {
        const val PER_PAGE = 20
        const val TAG_PER_PAGE = 30
        const val CACHE_SIZE = 64
    }
}
