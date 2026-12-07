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

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Small pull-to-refresh container built only from stable nested-scroll APIs.
 *
 * It intentionally avoids the experimental Material 3 pull-to-refresh API so
 * the project's "no experimental OptIn" rule stays intact.
 */

@Composable
fun PullRefreshBox(
    refreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    val threshold = with(density) { 64.dp.toPx() }
    val maxPull = with(density) { 120.dp.toPx() }
    val scope = rememberCoroutineScope()
    var pullOffset by remember { mutableFloatStateOf(0f) }
    val latestOnRefresh by rememberUpdatedState(onRefresh)

    LaunchedEffect(refreshing) {
        if (refreshing) pullOffset = 0f
    }

    val connection = remember(refreshing) {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (refreshing || source != NestedScrollSource.UserInput) return Offset.Zero

                if (available.y < 0f && pullOffset > 0f) {
                    val next = (pullOffset + available.y).coerceAtLeast(0f)
                    val consumedByRefresh = next - pullOffset
                    pullOffset = next
                    return Offset(0f, consumedByRefresh)
                }
                if (available.y <= 0f) return Offset.Zero

                val delta = available.y * 0.5f
                val next = (pullOffset + delta).coerceAtMost(maxPull)
                val consumedByRefresh = next - pullOffset
                pullOffset = next
                return Offset(0f, consumedByRefresh)
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (refreshing || pullOffset <= 0f) return Velocity.Zero
                if (pullOffset >= threshold) {
                    pullOffset = 0f
                    latestOnRefresh()
                } else {
                    val start = pullOffset
                    scope.launch {
                        animate(
                            initialValue = start,
                            targetValue = 0f,
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        ) { value, _ ->
                            pullOffset = value
                        }
                    }
                }
                return Velocity.Zero
            }
        }
    }

    Box(modifier = modifier.nestedScroll(connection)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .offset { IntOffset(0, pullOffset.roundToInt()) },
        ) {
            content()
        }
        if (refreshing) {
            CircularProgressIndicator(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 10.dp)
                    .size(22.dp),
                strokeWidth = 2.dp,
            )
        } else if (pullOffset > 0f) {
            val fraction = (pullOffset / threshold).coerceIn(0f, 1f)
            CircularProgressIndicator(
                progress = { fraction },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 10.dp)
                    .size(22.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}
