package io.github.bookspirit.knowledge.ui.user

/**
 * A signed-in viewer opening their own profile lands on the account page instead of a
 * second, duplicated profile UI. Guests and other users keep the normal profile screen.
 */
internal fun shouldOpenAccountPage(viewerId: String?, requestedUserId: String): Boolean =
    !viewerId.isNullOrBlank() && !requestedUserId.isBlank() && viewerId == requestedUserId
