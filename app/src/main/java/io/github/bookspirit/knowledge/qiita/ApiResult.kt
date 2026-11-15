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
