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

/**
 * Result of a Qiita API call. Kept deliberately small so repositories stay free of
 * UI and Android types, which also makes the paging logic trivial to unit test.
 */

sealed interface ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>

    data class Failure(
        val message: String,
        val code: Int? = null,
        val type: String? = null,
        val unauthorized: Boolean = false,
    ) : ApiResult<Nothing>
}

fun <T> ApiResult<T>.dataOrNull(): T? = (this as? ApiResult.Success)?.data
