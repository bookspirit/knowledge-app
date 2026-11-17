package io.github.bookspirit.knowledge.ui.detail

/** Approximate visible-body progress. Comments never increase the article's denominator. */
internal fun articleReadingProgress(
    atStart: Boolean,
    inComments: Boolean,
    bodyOffset: Int?,
    bodyHeight: Int?,
    viewportEnd: Int,
): Float = when {
    atStart -> 0f
    inComments -> 1f
    bodyOffset == null || bodyHeight == null || bodyHeight <= 0 -> 0f
    else -> ((viewportEnd.toDouble() - bodyOffset) / bodyHeight).toFloat().coerceIn(0f, 1f)
}
