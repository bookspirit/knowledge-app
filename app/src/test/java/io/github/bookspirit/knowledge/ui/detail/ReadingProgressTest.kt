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

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ReadingProgressTest {
    @Test
    fun `starts at zero and completes in comments regardless of comment count`() {
        assertEquals(0f, articleReadingProgress(true, false, 150, 1000, 500))
        assertEquals(1f, articleReadingProgress(false, true, null, null, 500))
    }

    @Test
    fun `progress uses the visible bottom of the body and is clamped`() {
        assertEquals(0.5f, articleReadingProgress(false, false, -100, 1000, 400))
        assertEquals(1f, articleReadingProgress(false, false, -900, 1000, 400))
        assertEquals(0f, articleReadingProgress(false, false, 900, 1000, 400))
        assertEquals(0f, articleReadingProgress(false, false, 0, 0, 400))
        assertEquals(0f, articleReadingProgress(false, false, null, null, 400))
    }
}
