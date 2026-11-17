package io.github.bookspirit.knowledge.ui.user

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class PostsSourceTest {
    @Test
    fun `own profile uses the authenticated posts endpoint`() {
        assertTrue(usesAuthenticatedPosts("me", "me"))
    }

    @Test
    fun `other profiles and guests use the public posts endpoint`() {
        assertFalse(usesAuthenticatedPosts("me", "someone"))
        assertFalse(usesAuthenticatedPosts(null, "someone"))
        assertFalse(usesAuthenticatedPosts("", "someone"))
    }
}
