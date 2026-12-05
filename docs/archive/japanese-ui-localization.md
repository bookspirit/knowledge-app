# Japanese UI Localization

The app UI uses Japanese as its single language, and the account-drawer stat order was adjusted in the same phase.

## Language policy

- The default `values/strings.xml` is Japanese and is the only UI language. `values-en/` was removed.
- Do not add extra language directories or force a `Locale` at runtime: Japanese is the default resource, so Chinese, English, and other system locales all show Japanese. This avoids multiple copy sets on different devices.
- `app_name` remains the product name `Knowledge`; Qiita-specific terms (Qiita, Markdown, Lint-style terms) are not translated.
- Terminology follows Qiita's official UI: like, stock, follow/follower, tag, limited sharing, and article.
- Dates remain `yyyy/MM/dd`; relative time labels (just now, N minutes ago, N hours ago, N days ago) come from string resources.

## Coverage

- All 271 strings in `values/strings.xml` were translated, with keys and placeholders (`%1$s`, `%1$d`, `%2$d`) matching the original resources one-to-one. Build and resource merging pass.
- Only non-copy literals remain in code (`@id`, `#tag`, the `Aa` size button, preview fixtures). Preview sample titles were changed to Japanese.
- Interaction tests read expected copy through `R.string.*`, so language switching requires no assertion changes.

## Same-phase adjustment

- The account-drawer stat row changed from “Followers / Following … Articles (right-aligned)” to “Followers / Following / Articles” from left to right; all three remain tappable.

## Verification

- Debug build and JVM unit tests pass.
- The separate `.uitest` package ran 122 UI tests on Android 15. The first run had one flaky background-activity failure (`AppNavigationTest.leftEdgeSwipeOpensTheAccountDrawer`); rerunning those 7 tests passed, and the full suite then passed.
- Device screenshots confirmed Japanese Home copy, including the search placeholder, the latest-feed label, and relative-time text.
- The production app and device data were not overwritten or cleared.
