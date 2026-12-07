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

/** Small testable contract for tag discovery and authenticated tag subscriptions. */

interface TagSource {
    suspend fun getTag(tagId: String): ApiResult<QiitaTagSummary>
    suspend fun getTagItems(tagId: String, page: Int): ApiResult<List<QiitaItem>>
    suspend fun getFollowingTags(userId: String, page: Int): ApiResult<List<QiitaTagSummary>>
    suspend fun isFollowingTag(tagId: String): ApiResult<Boolean>
    suspend fun followTag(tagId: String): ApiResult<Unit>
    suspend fun unfollowTag(tagId: String): ApiResult<Unit>
}

/** null means a real failure, not "not following". Tags use 200; user/item checks use 204. */
internal fun membershipStatus(code: Int, successCode: Int = 204): Boolean? = when (code) {
    successCode, 204 -> true
    404 -> false
    else -> null
}
