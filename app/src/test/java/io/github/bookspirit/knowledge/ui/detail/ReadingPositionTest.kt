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

import io.github.bookspirit.knowledge.data.ReadingHistoryEntry
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class ReadingPositionTest {
    @Test
    fun `restores exact index and offset when list shape is unchanged`() {
        assertEquals(RestoredListPosition(7, 125), restoredListPosition(ReadingHistoryEntry("a", positionIndex = 7, positionOffset = 125), 20))
    }

    @Test
    fun `clamps an old index when article comments have changed`() {
        assertEquals(RestoredListPosition(3, 42), restoredListPosition(ReadingHistoryEntry("a", positionIndex = 19, positionOffset = 42), 4))
    }

    @Test
    fun `empty lists and invalid stored positions do not request a scroll`() {
        assertNull(restoredListPosition(ReadingHistoryEntry("a", positionIndex = 2), 0))
        assertNull(restoredListPosition(ReadingHistoryEntry("a", positionIndex = -1), 5))
        assertNull(restoredListPosition(ReadingHistoryEntry("a", positionOffset = -1), 5))
    }
}
