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

package io.github.bookspirit.knowledge.data

import android.content.Context
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import io.github.bookspirit.knowledge.qiita.QiitaUser

/**
 * Persists the access token (encrypted) and a cached public profile (plain JSON).
 * The cached profile lets the My tab render instantly after a cold start.
 */

class AuthStore(context: Context) {

    private val prefs = context.getSharedPreferences("auth", Context.MODE_PRIVATE)
    private val secure = SecureTokenStore(context)
    private val moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()
    private val userAdapter = moshi.adapter(QiitaUser::class.java)

    fun save(token: String, user: QiitaUser) {
        secure.save(token)
        prefs.edit().putString(KEY_USER, userAdapter.toJson(user)).apply()
    }

    fun loadToken(): String? = secure.load()

    fun loadUser(): QiitaUser? {
        val json = prefs.getString(KEY_USER, null) ?: return null
        return runCatching { userAdapter.fromJson(json) }.getOrNull()
    }

    fun clear() {
        secure.clear()
        prefs.edit().remove(KEY_USER).apply()
    }

    private companion object {
        const val KEY_USER = "user_json"
    }
}
