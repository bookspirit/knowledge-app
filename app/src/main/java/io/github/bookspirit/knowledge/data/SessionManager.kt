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

import io.github.bookspirit.knowledge.qiita.QiitaUser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface SessionState {
    data object LoggedOut : SessionState
    data class LoggedIn(val user: QiitaUser) : SessionState
}

/**
 * App-wide authentication state. The token is read by the OkHttp interceptor;
 * the user profile is exposed as a StateFlow for Compose.
 */

class SessionManager(private val store: AuthStore) {

    private val _state = MutableStateFlow<SessionState>(SessionState.LoggedOut)
    val state: StateFlow<SessionState> = _state.asStateFlow()

    @Volatile
    private var token: String? = null

    val isLoggedIn: Boolean
        get() = token != null

    fun currentToken(): String? = token

    fun currentUser(): QiitaUser? = (_state.value as? SessionState.LoggedIn)?.user

    fun restore() {
        val savedToken = store.loadToken()
        val savedUser = store.loadUser()
        if (savedToken != null && savedUser != null) {
            token = savedToken
            _state.value = SessionState.LoggedIn(savedUser)
        } else {
            if (savedToken != null) store.clear()
            token = null
            _state.value = SessionState.LoggedOut
        }
    }

    fun signIn(token: String, user: QiitaUser) {
        this.token = token
        store.save(token, user)
        _state.value = SessionState.LoggedIn(user)
    }

    fun updateUser(user: QiitaUser) {
        val current = token ?: return
        store.save(current, user)
        _state.value = SessionState.LoggedIn(user)
    }

    fun signOut() {
        token = null
        store.clear()
        _state.value = SessionState.LoggedOut
    }

    /** Called by the repository when the API rejects the current token. */
    fun invalidate() {
        if (token != null) signOut()
    }
}
