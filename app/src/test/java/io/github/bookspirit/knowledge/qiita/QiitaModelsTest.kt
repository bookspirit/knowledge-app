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
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Test

class QiitaModelsTest {

    private val moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()

    @Test
    fun `parses an article with tags counts and author`() {
        val json = """
            {
              "id": "c686397e4a0f4f11683d",
              "title": "Compose の副作用",
              "body": "# Hello",
              "created_at": "2026-11-14T08:30:00+00:00",
              "updated_at": "2026-11-14T09:00:00+00:00",
              "url": "https://qiita.com/kodama/items/c686397e4a0f4f11683d",
              "likes_count": 12,
              "comments_count": 3,
              "stocks_count": 7,
              "tags": [{"name": "Android", "versions": ["14"]}],
              "user": {"id": "kodama", "name": "Kodama", "profile_image_url": null}
            }
        """.trimIndent()

        val item = moshi.adapter(QiitaItem::class.java).fromJson(json)

        assertNotNull(item)
        assertEquals("c686397e4a0f4f11683d", item!!.id)
        assertEquals("Compose の副作用", item.title)
        assertEquals(12, item.likesCount)
        assertEquals(3, item.commentsCount)
        assertEquals(7, item.stocksCount)
        assertEquals("Android", item.tags.single().name)
        assertEquals("kodama", item.user?.id)
        assertEquals("Kodama", item.user?.name)
    }

    @Test
    fun `parses a comment and a user`() {
        val comment = moshi.adapter(QiitaComment::class.java).fromJson(
            """
            {
              "id": "3391f50c35f953abfc4f",
              "body": "ありがとう",
              "created_at": "2026-11-14T09:10:00+00:00",
              "user": {"id": "mika", "name": "Mika"}
            }
            """.trimIndent(),
        )
        assertEquals("mika", comment?.user?.id)
        assertEquals("ありがとう", comment?.body)

        val user = moshi.adapter(QiitaUser::class.java).fromJson(
            """{"id":"me","followers_count":10,"followees_count":2,"items_count":3}""",
        )
        assertEquals(10, user?.followersCount)
        assertEquals(2, user?.followeesCount)
        assertEquals(3, user?.itemsCount)
    }
}
