package io.github.bookspirit.knowledge.ui.home

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class FeedModeTest {
    @Test
    fun `single state toggle cycles latest popular latest`() {
        assertEquals(FeedMode.Popular, FeedMode.Latest.toggled())
        assertEquals(FeedMode.Latest, FeedMode.Latest.toggled().toggled())
    }
}
