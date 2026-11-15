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
