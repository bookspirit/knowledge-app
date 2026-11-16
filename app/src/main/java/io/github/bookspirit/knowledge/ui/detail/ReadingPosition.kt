package io.github.bookspirit.knowledge.ui.detail

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import io.github.bookspirit.knowledge.data.ReadingHistoryEntry
import kotlinx.coroutines.flow.first

data class RestoredListPosition(val index: Int, val offset: Int)

/** Clamp stale history after the article/comment list has changed since it was read. */
fun restoredListPosition(entry: ReadingHistoryEntry, itemCount: Int): RestoredListPosition? {
    if (itemCount <= 0 || entry.positionIndex < 0 || entry.positionOffset < 0) return null
    return RestoredListPosition(
        index = entry.positionIndex.coerceIn(0, itemCount - 1),
        offset = entry.positionOffset,
    )
}

@Composable
internal fun RestoreReadingPosition(
    entry: ReadingHistoryEntry?,
    contentReady: Boolean,
    listState: LazyListState,
    onRestored: () -> Unit,
) {
    LaunchedEffect(entry?.id, contentReady, listState) {
        if (!contentReady) return@LaunchedEffect
        if (entry != null && (entry.positionIndex > 0 || entry.positionOffset > 0)) {
            val count = snapshotFlow { listState.layoutInfo.totalItemsCount }.first { it > 0 }
            restoredListPosition(entry, count)?.let { listState.scrollToItem(it.index, it.offset) }
        }
        onRestored()
    }
}
