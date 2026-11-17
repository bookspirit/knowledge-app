package io.github.bookspirit.knowledge.ui.common

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Opens the global account drawer. Screens that need a sign-in prompt use this instead of
 * navigating to a separate "my" route, so the account page exists in exactly one place.
 */
val LocalOpenAccount = staticCompositionLocalOf<() -> Unit> { {} }
