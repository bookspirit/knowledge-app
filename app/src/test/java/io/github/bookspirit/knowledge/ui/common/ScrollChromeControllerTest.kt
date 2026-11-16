package io.github.bookspirit.knowledge.ui.common

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ScrollChromeControllerTest {
    @Test
    fun `chrome starts visible and hides after an upward drag`() {
        val chrome = ScrollChromeController(24f)
        assertTrue(chrome.visible)
        assertTrue(chrome.onScroll(-10f))
        assertFalse(chrome.onScroll(-14f))
    }

    @Test
    fun `a downward drag reveals hidden chrome`() {
        val chrome = ScrollChromeController(24f)
        chrome.onScroll(-40f)
        assertFalse(chrome.onScroll(12f))
        assertTrue(chrome.onScroll(12f))
    }

    @Test
    fun `direction changes reset accumulated movement`() {
        val chrome = ScrollChromeController(24f)
        chrome.onScroll(-20f)
        chrome.onScroll(1f)
        assertTrue(chrome.onScroll(-5f))
        assertFalse(chrome.onScroll(-19f))
    }

    @Test
    fun `show resets prior scroll distance for pinned chrome`() {
        val chrome = ScrollChromeController(24f)
        chrome.onScroll(-40f)
        chrome.show()
        assertTrue(chrome.visible)
        assertTrue(chrome.onScroll(-5f))
    }

    @Test
    fun `zero and non-finite deltas do not change visibility`() {
        val chrome = ScrollChromeController(24f)
        assertTrue(chrome.onScroll(0f))
        assertTrue(chrome.onScroll(Float.NaN))
        assertTrue(chrome.onScroll(Float.NEGATIVE_INFINITY))
    }

    @Test
    fun `long drags do not delay reverse-direction recovery`() {
        val chrome = ScrollChromeController(24f)
        assertFalse(chrome.onScroll(-10000f))
        assertTrue(chrome.onScroll(24f))
    }

    @Test
    fun `threshold must be positive`() {
        assertThrows(IllegalArgumentException::class.java) { ScrollChromeController(0f) }
    }
}
