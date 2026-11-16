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
