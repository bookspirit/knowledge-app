package io.github.bookspirit.knowledge.qiita

import com.squareup.moshi.Json

/**
 * A user as returned by the Qiita API. All fields default so a partial or
 * evolving response never fails the whole request.
 */
data class QiitaUser(
    val id: String = "",
    val name: String? = null,
    @Json(name = "profile_image_url") val profileImageUrl: String? = null,
    val description: String? = null,
    val location: String? = null,
    val organization: String? = null,
    @Json(name = "website_url") val websiteUrl: String? = null,
    @Json(name = "twitter_screen_name") val twitterScreenName: String? = null,
    @Json(name = "github_login_name") val githubLoginName: String? = null,
    @Json(name = "followers_count") val followersCount: Int = 0,
    @Json(name = "followees_count") val followeesCount: Int = 0,
    @Json(name = "items_count") val itemsCount: Int = 0,
)

data class QiitaTag(
    val name: String = "",
    val versions: List<String> = emptyList(),
)

data class QiitaTagSummary(
    val id: String = "",
    @Json(name = "icon_url") val iconUrl: String? = null,
    @Json(name = "followers_count") val followersCount: Int = 0,
    @Json(name = "items_count") val itemsCount: Int = 0,
)

/**
 * An article. The list endpoint already returns the Markdown body, so it is kept
 * here and used as an instant preview while the detail request refreshes counts.
 */
data class QiitaItem(
    val id: String = "",
    val title: String = "",
    val body: String? = null,
    @Json(name = "rendered_body") val renderedBody: String? = null,
    val url: String? = null,
    @Json(name = "created_at") val createdAt: String? = null,
    @Json(name = "updated_at") val updatedAt: String? = null,
    val tags: List<QiitaTag> = emptyList(),
    val user: QiitaUser? = null,
    @Json(name = "likes_count") val likesCount: Int = 0,
    @Json(name = "comments_count") val commentsCount: Int = 0,
    @Json(name = "stocks_count") val stocksCount: Int = 0,
    @Json(name = "page_views_count") val pageViewsCount: Int? = null,
    val private: Boolean = false,
    /** Present when the request was authenticated. */
    val liked: Boolean? = null,
)

data class QiitaComment(
    val id: String = "",
    val body: String = "",
    @Json(name = "rendered_body") val renderedBody: String? = null,
    @Json(name = "created_at") val createdAt: String? = null,
    @Json(name = "updated_at") val updatedAt: String? = null,
    val user: QiitaUser? = null,
)

data class QiitaError(
    val message: String? = null,
    val type: String? = null,
)

data class CommentRequest(val body: String)

data class TagRequest(
    val name: String,
    val versions: List<String> = emptyList(),
)

/** Payload for `POST /api/v2/items`. Only public, non-Team fields are exposed. */
data class ItemRequest(
    val title: String,
    val body: String,
    val tags: List<TagRequest>,
    val private: Boolean = false,
    val tweet: Boolean = false,
)
