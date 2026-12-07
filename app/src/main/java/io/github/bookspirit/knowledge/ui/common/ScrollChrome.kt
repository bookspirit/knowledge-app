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

package io.github.bookspirit.knowledge.ui.common

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp

/** Positive deltas reveal chrome; negative deltas hide it after a deliberate drag. */

class ScrollChromeController(private val threshold: Float) {
    init { require(threshold > 0f) }

    var visible: Boolean = true
        private set
    private var distance = 0f

    fun show() {
        visible = true
        distance = 0f
    }

    fun onScroll(deltaY: Float): Boolean {
        if (!deltaY.isFinite() || deltaY == 0f) return visible
        if ((deltaY > 0f && distance < 0f) || (deltaY < 0f && distance > 0f)) distance = 0f
        distance = (distance + deltaY).coerceIn(-threshold, threshold)
        if (distance <= -threshold) visible = false
        if (distance >= threshold) visible = true
        return visible
    }
}

data class ScrollChromeBehavior(
    val visible: Boolean,
    val connection: NestedScrollConnection,
    val show: () -> Unit,
)

/** Observe real vertical drags without consuming them or interfering with pull-to-refresh. */
@Composable
fun rememberScrollChrome(pinned: Boolean = false): ScrollChromeBehavior {
    val threshold = with(LocalDensity.current) { 24.dp.toPx() }
    val controller = remember(threshold) { ScrollChromeController(threshold) }
    var visible by remember(controller) { mutableStateOf(true) }
    val latestPinned by rememberUpdatedState(pinned)

    LaunchedEffect(pinned, controller) {
        if (pinned) {
            controller.show()
            visible = true
        }
    }
    val connection = remember(controller) {
        object : NestedScrollConnection {
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (latestPinned) {
                    controller.show()
                    visible = true
                } else if (source == NestedScrollSource.UserInput) {
                    // At the top edge a downward drag is unconsumed, but must still reveal the bar.
                    val delta = if (consumed.y != 0f) consumed.y else available.y.coerceAtLeast(0f)
                    visible = controller.onScroll(delta)
                }
                return Offset.Zero
            }
        }
    }
    return ScrollChromeBehavior(
        visible = visible || pinned,
        connection = connection,
        show = {
            controller.show()
            visible = true
        },
    )
}

@Composable
fun ScrollAwareHeader(
    visible: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = expandVertically(tween(180), expandFrom = Alignment.Top) + fadeIn(tween(180)),
        exit = shrinkVertically(tween(180), shrinkTowards = Alignment.Top) + fadeOut(tween(180)),
    ) { content() }
}
