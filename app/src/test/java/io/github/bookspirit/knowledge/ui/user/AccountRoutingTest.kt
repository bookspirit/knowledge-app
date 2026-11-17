package io.github.bookspirit.knowledge.ui.user

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class AccountRoutingTest {
    @Test
    fun `signed in viewer opening their own profile lands on the account page`() {
        assertTrue(shouldOpenAccountPage("me", "me"))
    }

    @Test
    fun `other users and guests keep the normal profile screen`() {
        assertFalse(shouldOpenAccountPage("me", "someone"))
        assertFalse(shouldOpenAccountPage(null, "someone"))
        assertFalse(shouldOpenAccountPage("", "someone"))
        assertFalse(shouldOpenAccountPage("me", ""))
    }
}
