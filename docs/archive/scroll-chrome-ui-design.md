# Scroll-Aware Chrome and Account Drawer

## Navigation

- Remove the app bottom navigation entirely; Home is the only root page.
- Home header, left to right: a 48dp clickable circular avatar (32dp image), a 42dp search field, and a single feed-mode button.
- The avatar opens the account drawer and clears search focus first.
- The feed button shows only the current mode: Latest by default, tap for Popular, tap again for Latest. Popular still uses the `stocks:>20` query and is not an official ranking.
- The account UI is a global 330dp `ModalNavigationDrawer`, opened from the home avatar, login entry points, or a left-edge swipe. Back, left swipe, or the scrim closes it.
- The drawer has no title or close button. The settings icon sits at the bottom-left next to the app name/version.

## Auto-hiding header

- `ScrollChromeController` accumulates 24dp of effective same-direction drag: upward hides, downward restores, and a direction change resets the accumulation.
- `rememberScrollChrome` observes consumed vertical drag through a stable `NestedScrollConnection.onPostScroll`, returns `Offset.Zero`, and never steals list, pull-to-refresh, or horizontal code scrolling.
- Unconsumed downward pull at the top can restore the header. Programmatic/inertial scrolling does not repeatedly toggle direction; horizontal scrolling never hides it.
- `ScrollAwareHeader` animates height and alpha over 180ms and releases layout space when collapsed.
- Home keeps the header visible while search is focused and during initial loading, refresh, or empty states. Detail keeps its toolbar visible while the article is absent and during text-size, comment-management, or delete dialogs.
- The status bar inset remains outside the animated area. Detail does not add it twice.
- Detail hides only the top toolbar; the system back gesture remains usable. The signed-in comment composer is an inline list row, not a fixed bottom bar. Signed-out users see the login prompt at the end of the body, below the comment heading.

## Verification

- Unit tests cover direction accumulation, reverse reset, tiny gestures, pinned-state reset, invalid input, and single-state mode cycling.
- Compose tests cover avatar entry, mode toggling, pinned states, header hide/restore on Home and Detail, and returning from the drawer.
- Device tests use the separate `.uitest` application ID and never overwrite the installed production app.
