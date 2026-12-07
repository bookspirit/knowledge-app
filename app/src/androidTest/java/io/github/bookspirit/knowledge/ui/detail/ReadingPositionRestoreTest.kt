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

package io.github.bookspirit.knowledge.ui.detail

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.bookspirit.knowledge.data.ReadingHistoryEntry
import io.github.bookspirit.knowledge.ui.createDeviceComposeRule
import io.github.bookspirit.knowledge.ui.theme.KnowledgeTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.util.concurrent.atomic.AtomicReference

class ReadingPositionRestoreTest {
    @get:Rule val compose = createDeviceComposeRule()

    @Composable
    private fun TestList(entry: ReadingHistoryEntry, stateHolder: AtomicReference<androidx.compose.foundation.lazy.LazyListState>) {
        val state = rememberLazyListState()
        stateHolder.set(state)
        Column(Modifier.fillMaxSize()) {
            RestoreReadingPosition(entry, contentReady = true, listState = state) {}
            LazyColumn(state = state) {
                items((0 until 20).toList()) { index ->
                    Text("Article section $index", Modifier.height(180.dp))
                }
            }
        }
    }

    @Test
    fun savedReadingPositionIsRestoredWhenArticleContentBecomesReady() {
        val holder = AtomicReference<androidx.compose.foundation.lazy.LazyListState>()
        compose.setContent {
            KnowledgeTheme {
                TestList(ReadingHistoryEntry("article", positionIndex = 7, positionOffset = 123), holder)
            }
        }
        compose.waitUntil(10_000) { holder.get()?.firstVisibleItemIndex == 7 }
        compose.runOnIdle {
            assertEquals(7, holder.get().firstVisibleItemIndex)
            assertEquals(123, holder.get().firstVisibleItemScrollOffset)
        }
    }
}
