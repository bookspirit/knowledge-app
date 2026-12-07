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

package io.github.bookspirit.knowledge.ui.user

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class ConnectionKindTest {
    @Test
    fun `route kinds use an explicit allow list`() {
        assertEquals(ConnectionKind.Followers, ConnectionKind.fromRoute("followers"))
        assertEquals(ConnectionKind.Followees, ConnectionKind.fromRoute("followees"))
        assertNull(ConnectionKind.fromRoute(""))
        assertNull(ConnectionKind.fromRoute("unexpected"))
    }
}
