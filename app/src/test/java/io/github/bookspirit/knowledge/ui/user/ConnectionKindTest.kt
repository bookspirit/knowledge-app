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
