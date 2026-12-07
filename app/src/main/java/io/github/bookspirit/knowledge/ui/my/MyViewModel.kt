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

package io.github.bookspirit.knowledge.ui.my

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.bookspirit.knowledge.KnowledgeApplication
import io.github.bookspirit.knowledge.R
import io.github.bookspirit.knowledge.data.SessionState
import io.github.bookspirit.knowledge.qiita.ApiResult
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginUiState(
    val visible: Boolean = false,
    val loading: Boolean = false,
    val error: String = "",
)

/**
 * Account hub only. Articles and stocks live on the user profile screen, so this
 * ViewModel no longer duplicates pagination for the same content.
 */

class MyViewModel(application: Application) : AndroidViewModel(application) {

    private val container = (application as KnowledgeApplication).container
    private val repository = container.repository

    val sessionState: StateFlow<SessionState> = container.session.state

    private val _login = MutableStateFlow(LoginUiState())
    val login: StateFlow<LoginUiState> = _login.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 2)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    fun showLogin() {
        _login.update { it.copy(visible = true, error = "") }
    }

    fun dismissLogin() {
        if (_login.value.loading) return
        _login.value = LoginUiState()
    }

    fun login(token: String) {
        val trimmed = token.trim()
        if (trimmed.isEmpty()) {
            _login.update {
                it.copy(error = getApplication<Application>().getString(R.string.error_empty_token))
            }
            return
        }
        if (_login.value.loading) return
        _login.update { it.copy(loading = true, error = "") }
        viewModelScope.launch {
            when (val result = repository.validateToken(trimmed)) {
                is ApiResult.Success -> {
                    container.session.signIn(trimmed, result.data)
                    _login.value = LoginUiState()
                }
                is ApiResult.Failure -> {
                    val message = if (result.code == 401) {
                        getApplication<Application>().getString(R.string.login_invalid)
                    } else {
                        getApplication<Application>().getString(R.string.login_failed, result.message)
                    }
                    _login.update { it.copy(loading = false, error = message) }
                }
            }
        }
    }

    fun logout() {
        container.session.signOut()
        _login.value = LoginUiState()
    }
}
