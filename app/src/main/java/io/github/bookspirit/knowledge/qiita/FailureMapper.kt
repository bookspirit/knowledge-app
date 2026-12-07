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

import android.content.Context
import io.github.bookspirit.knowledge.R
import java.io.IOException
import java.net.SocketTimeoutException

/** Converts transport/HTTP failures into text the UI can show. */

fun interface FailureMapper {
    fun message(code: Int?, type: String?, throwable: Throwable?): String
}

class ResourceFailureMapper(private val context: Context) : FailureMapper {
    override fun message(code: Int?, type: String?, throwable: Throwable?): String {
        return when {
            throwable is SocketTimeoutException -> context.getString(R.string.error_timeout)
            throwable is IOException -> context.getString(R.string.error_network)
            code == 401 -> context.getString(R.string.error_unauthorized)
            code == 403 -> context.getString(R.string.error_forbidden)
            code == 404 -> context.getString(R.string.error_not_found)
            code == 429 -> context.getString(R.string.error_rate_limit)
            code != null && code >= 500 -> context.getString(R.string.error_server)
            else -> context.getString(R.string.error_generic)
        }
    }
}
