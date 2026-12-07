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

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.PATCH
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface QiitaApiService {

    @GET("api/v2/items")
    suspend fun getItems(
        @Query("page") page: Int,
        @Query("per_page") perPage: Int,
        @Query("query") query: String? = null,
    ): Response<List<QiitaItem>>

    @GET("api/v2/items/{item_id}")
    suspend fun getItem(
        @Path("item_id") itemId: String,
    ): Response<QiitaItem>

    @POST("api/v2/items")
    suspend fun postItem(@Body body: ItemRequest): Response<QiitaItem>

    @PATCH("api/v2/items/{item_id}")
    suspend fun updateItem(
        @Path("item_id") itemId: String,
        @Body body: ItemRequest,
    ): Response<QiitaItem>

    @DELETE("api/v2/items/{item_id}")
    suspend fun deleteItem(@Path("item_id") itemId: String): Response<Unit>

    @GET("api/v2/items/{item_id}/comments")
    suspend fun getComments(
        @Path("item_id") itemId: String,
    ): Response<List<QiitaComment>>

    @PATCH("api/v2/comments/{comment_id}")
    suspend fun updateComment(
        @Path("comment_id") commentId: String,
        @Body body: CommentRequest,
    ): Response<QiitaComment>

    @DELETE("api/v2/comments/{comment_id}")
    suspend fun deleteComment(@Path("comment_id") commentId: String): Response<Unit>

    @POST("api/v2/items/{item_id}/comments")
    suspend fun postComment(
        @Path("item_id") itemId: String,
        @Body body: CommentRequest,
    ): Response<QiitaComment>

    @GET("api/v2/items/{item_id}/like")
    suspend fun checkLike(
        @Path("item_id") itemId: String,
    ): Response<Unit>

    @PUT("api/v2/items/{item_id}/like")
    suspend fun like(
        @Path("item_id") itemId: String,
    ): Response<Unit>

    @DELETE("api/v2/items/{item_id}/like")
    suspend fun unlike(
        @Path("item_id") itemId: String,
    ): Response<Unit>

    @GET("api/v2/items/{item_id}/stock")
    suspend fun checkStock(
        @Path("item_id") itemId: String,
    ): Response<Unit>

    @PUT("api/v2/items/{item_id}/stock")
    suspend fun stock(
        @Path("item_id") itemId: String,
    ): Response<Unit>

    @DELETE("api/v2/items/{item_id}/stock")
    suspend fun unstock(
        @Path("item_id") itemId: String,
    ): Response<Unit>

    @GET("api/v2/users/{user_id}")
    suspend fun getUser(
        @Path("user_id") userId: String,
    ): Response<QiitaUser>

    @GET("api/v2/users/{user_id}/followers")
    suspend fun getFollowers(
        @Path("user_id") userId: String,
        @Query("page") page: Int,
        @Query("per_page") perPage: Int,
    ): Response<List<QiitaUser>>

    @GET("api/v2/users/{user_id}/followees")
    suspend fun getFollowees(
        @Path("user_id") userId: String,
        @Query("page") page: Int,
        @Query("per_page") perPage: Int,
    ): Response<List<QiitaUser>>

    @GET("api/v2/users/{user_id}/items")
    suspend fun getUserItems(
        @Path("user_id") userId: String,
        @Query("page") page: Int,
        @Query("per_page") perPage: Int,
    ): Response<List<QiitaItem>>

    @GET("api/v2/users/{user_id}/stocks")
    suspend fun getUserStocks(
        @Path("user_id") userId: String,
        @Query("page") page: Int,
        @Query("per_page") perPage: Int,
    ): Response<List<QiitaItem>>

    @GET("api/v2/authenticated_user")
    suspend fun getAuthenticatedUser(
        @Header("Authorization") authorization: String? = null,
    ): Response<QiitaUser>

    @GET("api/v2/authenticated_user/items")
    suspend fun getMyItems(
        @Query("page") page: Int,
        @Query("per_page") perPage: Int,
    ): Response<List<QiitaItem>>

    @GET("api/v2/tags")
    suspend fun getTags(
        @Query("page") page: Int = 1,
        @Query("per_page") perPage: Int = 30,
        @Query("sort") sort: String = "count",
    ): Response<List<QiitaTagSummary>>

    @GET("api/v2/tags/{tag_id}")
    suspend fun getTag(@Path("tag_id") tagId: String): Response<QiitaTagSummary>

    @GET("api/v2/tags/{tag_id}/items")
    suspend fun getTagItems(
        @Path("tag_id") tagId: String,
        @Query("page") page: Int,
        @Query("per_page") perPage: Int,
    ): Response<List<QiitaItem>>

    @GET("api/v2/users/{user_id}/following_tags")
    suspend fun getFollowingTags(
        @Path("user_id") userId: String,
        @Query("page") page: Int,
        @Query("per_page") perPage: Int,
    ): Response<List<QiitaTagSummary>>

    // Unlike user following checks, the official success response here is 200.
    @GET("api/v2/tags/{tag_id}/following")
    suspend fun checkFollowingTag(@Path("tag_id") tagId: String): Response<Unit>

    @PUT("api/v2/tags/{tag_id}/following")
    suspend fun followTag(@Path("tag_id") tagId: String): Response<Unit>

    @DELETE("api/v2/tags/{tag_id}/following")
    suspend fun unfollowTag(@Path("tag_id") tagId: String): Response<Unit>

    @GET("api/v2/users/{user_id}/following")
    suspend fun checkFollowing(
        @Path("user_id") userId: String,
    ): Response<Unit>

    @PUT("api/v2/users/{user_id}/following")
    suspend fun follow(
        @Path("user_id") userId: String,
    ): Response<Unit>

    @DELETE("api/v2/users/{user_id}/following")
    suspend fun unfollow(
        @Path("user_id") userId: String,
    ): Response<Unit>
}
