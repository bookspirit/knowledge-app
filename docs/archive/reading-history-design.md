# Device-Local Reading History

## Product and privacy boundaries

- History belongs to the device, not to a Qiita account; guests and signed-in users share the same public-article history.
- Only articles returned by a successful detail API call with `private == false` are recorded. List browsing, failed loads, and private articles are not recorded.
- Maximum 100 entries, newest first. Reopening an article updates its title/author/time and moves it to the front without duplication.
- Persist only: article ID, title, validated HTTPS `qiita.com/.../items/...` URL, author display name/public ID, publish time, and local view time.
- Never store the Markdown body, access token, account ID, comments, or filter queries. Android Auto Backup and device transfer exclude the history preference to avoid backing up browsing trails.
- Reading history is available to guests and signed-in users from the drawer. Reopening enters detail and refreshes via the detail API. Single removal is supported; clearing requires confirmation and affects only the device.
- Corrupt storage degrades to an empty history without crashing. Removing/clearing never deletes or modifies Qiita content.

## Implementation constraints

- `ReadingHistoryStore` exposes a StateFlow backed by a dedicated SharedPreferences file and local Moshi JSON, cap 100.
- Record only in the detail body-success branch; cached first paint, retry errors, unknown IDs, and private articles are not recorded.
- Article ID is the unique key. Even if the clock moves backwards, write order determines the top position; the list does not rebuild by wall-clock sorting.
- Persist the detail list's first visible index and pixel offset. Throttle writes while scrolling stops and flush the final position on leave. Restore after the article and initial comments settle; if comments changed and the index is too large, clamp to the end of the current list.
- Removal and clearing are idempotent. Device-level data is unaffected by logout or account switch.
- The feature reuses article-detail navigation and does not cache article bodies.

## Verification

- Unit: deduplication, order, cap, invalid IDs, boundary sizes, exact position restore, changed list, corrupt position.
- Instrumentation storage: real SharedPreferences JSON round-trip, absence of body/token, private/illegal-time rejection, idempotent remove/clear, corrupt JSON recovery, non-Qiita URL discard.
- Compose: empty history, reopen, single removal, clear confirm/cancel, entry return; device retest of restoring position after scrolling.
- Debug build, unit tests, and AndroidTest APK; device results on Android 15 `OK (61 tests)`, 54.12s.
- 93 JVM unit tests passed; debug and AndroidTest APKs built. Tests use the instrumentation package's own app data and clean it before/after; production data is untouched.
- Device tests do not call the real Qiita API or perform likes, stocks, follows, comments, or deletions.
