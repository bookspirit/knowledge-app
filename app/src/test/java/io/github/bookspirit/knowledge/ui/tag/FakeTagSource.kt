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

package io.github.bookspirit.knowledge.ui.tag

import io.github.bookspirit.knowledge.qiita.ApiResult
import io.github.bookspirit.knowledge.qiita.QiitaItem
import io.github.bookspirit.knowledge.qiita.QiitaTagSummary
import io.github.bookspirit.knowledge.qiita.TagSource

internal class FakeTagSource : TagSource {
    val metadataCalls = mutableListOf<String>()
    val articleCalls = mutableListOf<Pair<String, Int>>()
    val statusCalls = mutableListOf<String>()
    val writes = mutableListOf<Pair<String, Boolean>>()
    val listCalls = mutableListOf<Pair<String, Int>>()
    var metadata: suspend (String) -> ApiResult<QiitaTagSummary> = { ApiResult.Success(QiitaTagSummary(id = it, followersCount = 5)) }
    var status: suspend (String) -> ApiResult<Boolean> = { ApiResult.Success(false) }
    var write: suspend (String, Boolean) -> ApiResult<Unit> = { _, _ -> ApiResult.Success(Unit) }
    var list: suspend (String, Int) -> ApiResult<List<QiitaTagSummary>> = { user, _ -> ApiResult.Success(listOf(QiitaTagSummary(id = user))) }

    override suspend fun getTag(tagId: String): ApiResult<QiitaTagSummary> {
        metadataCalls += tagId
        return metadata(tagId)
    }
    override suspend fun getTagItems(tagId: String, page: Int): ApiResult<List<QiitaItem>> {
        articleCalls += tagId to page
        return ApiResult.Success(listOf(QiitaItem(id = "$tagId-$page")))
    }
    override suspend fun getFollowingTags(userId: String, page: Int): ApiResult<List<QiitaTagSummary>> {
        listCalls += userId to page
        return list(userId, page)
    }
    override suspend fun isFollowingTag(tagId: String): ApiResult<Boolean> {
        statusCalls += tagId
        return status(tagId)
    }
    override suspend fun followTag(tagId: String): ApiResult<Unit> {
        writes += tagId to true
        return write(tagId, true)
    }
    override suspend fun unfollowTag(tagId: String): ApiResult<Unit> {
        writes += tagId to false
        return write(tagId, false)
    }
}
