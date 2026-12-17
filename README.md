<p align="center">
  <img src="app/src/main/ic_launcher-playstore.png" width="112" alt="KnowledgeApp app icon">
</p>

# KnowledgeApp

[![Android CI](https://github.com/bookspirit/knowledge-app/actions/workflows/android-ci.yml/badge.svg)](https://github.com/bookspirit/knowledge-app/actions/workflows/android-ci.yml)

**English** | [Japanese](README.ja.md) | [Chinese](README.zh.md)

Product page: <https://bookspirit.github.io/knowledge-app/>

KnowledgeApp is an Android client focused on the **Qiita reading experience**. It covers the public Qiita site: discover articles, read long-form Markdown, follow tags and authors, comment, save articles for offline reading, and write or edit your own posts after signing in with a Qiita personal access token.

> Unofficial client. Articles and their copyright belong to their authors.

## Signing in

1. In Qiita, open **Settings → Applications** and create a personal access token with `read_qiita` and `write_qiita`.
2. Open the account drawer from the avatar and tap the sign-in hint.
3. Paste the token and confirm. The app validates it with `GET /api/v2/authenticated_user`.
4. The token is encrypted with Android Keystore AES-GCM. Only the public profile JSON is cached locally for cold starts.
5. Sign out from the drawer at any time. There is no OAuth browser flow.

Reading, search, tags, users, and saved offline public articles work without signing in. Likes, stocks, comments, follows, publishing, and editing your own articles require a token.

## Features

### Home

- **Latest / Popular** feed with a single-state toggle. Latest is the Qiita timeline; Popular uses the `stocks:>20` query and is not presented as an official ranking.
- Compact 42dp search field with Qiita search syntax support (`tag:Android`, `user:foo`, and more).
- Focusing the search field opens a floating panel containing recent searches, popular tags, and a borderless **Clear search history** action on the recent-search header row.
- Immersive divider list: no cards, shadows, or rounded row containers; article rows use typography, tags, and interaction counts separated by `HorizontalDivider`.
- Pull-to-refresh, infinite scrolling, initial loading/error/empty states, and paging loading/error/no-more footers.
- The search header auto-hides on upward scroll and returns on downward scroll, without stealing gestures from the list or pull-to-refresh.
- A circular avatar button opens the global account drawer. The drawer can also be opened by swiping from the left edge.

### Article detail

- **Compose-native Markdown rendering** built on `multiplatform-markdown-renderer`, including headings, paragraphs, emphasis, quotes, ordered/unordered lists, task lists, and rules.
- Syntax-highlighted code fences with a language header and **copy** button; code scrolls horizontally.
- GFM tables, images through Coil 3, and links opened in the system browser.
- `math` / `latex` / `tex` fenced blocks render locally with KaTeX; `mermaid` fenced blocks render locally with Mermaid Tiny, including flowcharts and diagrams, fully offline-capable.
- Unsupported Mermaid syntax falls back to the original code. PlantUML and inline `$...$` math are not supported.
- Reader text size (small / standard / large) can be changed in place and is persisted.
- Article metadata: title, author avatar/name, publish time, tags, likes, comments, stocks, and page views.
- Like and stock actions for signed-in users, with optimistic updates and rollback on failure.
- Share, open in browser, and explicit offline saving from the detail toolbar.
- Immersive full-screen detail: system navigation bars are hidden while reading and restored on exit; the 48dp toolbar auto-hides while scrolling.
- Comments use the official non-paginated comment endpoint and Markdown rendering; signed-in users can post, edit, and delete their own comments. Deletion requires confirmation.
- Reading progress bar, back-to-top control, in-article `#fragment` anchors, and in-app opening of canonical Qiita article links.

### Tags

- Tag pages reachable from the home search panel and from article tags, with icon, article count, follower count, follow/unfollow, and a paginated article list.
- Tag articles use Qiita's recently-tagged order; it is not presented as an official popularity ranking.
- The account drawer exposes **Followed tags** with paging, pull-to-refresh, and account isolation.

### Reading history

- Successful public article opens are recorded locally per device, deduplicated by article ID, newest first, capped at 100 entries.
- Only the article ID, title, validated public URL, author display data, publish time, and local view time are stored. Article bodies, tokens, account IDs, and private articles are never stored.
- Reopening an article from history restores the last reading position. The restored position is clamped safely when the comment list changes.

### Offline reading

- Users explicitly save public articles from the detail page. The save includes the Markdown body and HTTPS images referenced by the Markdown (including reference-style images), but not images inside code examples.
- Private articles and non-Qiita URLs cannot be saved.
- **Offline articles** under the drawer are available to guests and signed-in users, showing save time, total size, and cached image count. Entries can be opened, removed individually, or cleared with confirmation.
- Hard limits: 20 articles, 50 MiB total, 8 MiB per article (including images); up to 20 images per article and 2 MiB per image. Failures are reported; old entries are never silently evicted.
- Offline data lives in app-private storage, is excluded from Android cloud backup and device transfer, and is never uploaded.
- When an online detail request fails, the saved copy is used with a clear offline banner; retry always prefers the network.

### Search filters

- The search results screen offers a **Filters** dialog for tag, author, created-date range, and minimum stocks.
- The dialog is intentionally compact: tag/author and start/end date share two-column rows, the live preview and reset action share one small bar, and field hints are placeholders. Validation errors are summarized below the fields instead of adding supporting text to every input.
- Filters are additional AND conditions; the typed Qiita query is never rewritten. Conflicts, standalone `OR`, or unbalanced quotes are rejected instead of silently changing meaning.
- Filters can be applied without a keyword, cleared in one action, and preview the final query before applying. Invalid input never replaces the previous valid result.
- Input, applied filters, and dialog drafts survive configuration changes; unsubmitted text is not searched automatically.

### User profiles

- Avatar, name, `@id`, description, organization, location, website, article count, followers, and followees.
- Follow/unfollow for signed-in users; follower/followee counts open public connection lists with paging, refresh, retry, and profile navigation.
- Public article and stock tabs for other users. The signed-in user's own profile routes to the account drawer instead of duplicating the screen.

### Account drawer

- A global 330dp `ModalNavigationDrawer` replaces a standalone account page. It opens from the home avatar, login entry points, or a left-edge swipe; Back, a left swipe, or the scrim closes it.
- The header shows the avatar, name, `@id`, a two-line description, and inline follower/followee/article stats. The stats are tappable.
- Signed out: a default person icon, a single “tap avatar to sign in” hint, and only account-independent entries.
- Signed in: a two-column `My stocks | Followed tags` row, followed by Writing, Drafts, Reading history, and Offline articles.
- The drawer footer shows the settings icon, app name, and version. Settings contain theme and article text size.
- Login uses a Qiita personal access token with the `read_qiita` and `write_qiita` scopes. The token is encrypted with Android Keystore AES-GCM; profile JSON is cached for cold-start display.
- A 401 clears the session automatically; the token is validated in the background on startup.

### Writing

- The editor supports a title, comma-separated tags, and a Markdown body with edit/preview modes. Preview uses the same renderer as the reader.
- A selection-aware Markdown toolbar inserts or wraps headings, bold, italic, strikethrough, inline code, fenced code, quotes, unordered/ordered lists, and links.
- Visibility can be **Public** or **Limited sharing** (`private`); drafts persist the choice. Public articles cannot be switched back to limited sharing.
- Drafts are stored in app-private SharedPreferences, capped at 50, and auto-saved after roughly 0.7 seconds of inactivity. Discarding a draft requires confirmation.
- Publication validates title (≤255), body (≤100000), and 1–5 tags (≤50 characters each). A confirmation dialog previews the title, tags, and visibility before `POST /api/v2/items`.
- Published articles can be edited with `PATCH /api/v2/items/{id}` and deleted with `DELETE /api/v2/items/{id}` from the article menu. Deletion requires confirmation and also clears the offline copy.
- Image upload is not implemented because Qiita API v2 has no official image-upload endpoint.

## Build and test

```powershell
.\gradlew.bat assembleDebug
.\gradlew.bat testDebugUnitTest
```

`local.properties` must point to the Android SDK (`sdk.dir=...`).

Device interaction tests use a separate application id so an installed build with a different signature is not overwritten:

```powershell
.\gradlew.bat connectedDebugAndroidTest "-Pknowledge.applicationIdSuffix=.uitest"
```

If a device rejects automatic permission grants, install the test APKs manually:

```powershell
.\gradlew.bat assembleDebug assembleDebugAndroidTest "-Pknowledge.applicationIdSuffix=.uitest"
adb install -r -t app/build/outputs/apk/debug/app-debug.apk
adb install -r -t app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell am instrument -w -r io.github.bookspirit.knowledge.uitest.test/androidx.test.runner.AndroidJUnitRunner
```

A passing run must show `OK (N tests)` in the output. Unlock the device and keep the screen on before starting; `DeviceComposeRule` wakes the device, dismisses the keyguard, and hosts a blank test activity without changing system permissions or sleep settings.

GitHub Actions runs unit tests and compiles both APKs on pushes and pull requests. Pushing a `v*` tag builds a signed release and publishes categorized notes; see [docs/RELEASING.md](docs/RELEASING.md).

## Contributing

- Read [CONTRIBUTING.md](CONTRIBUTING.md) for setup, verification commands, code guidelines and pull-request expectations.
- Release automation and signing secrets are documented in [docs/RELEASING.md](docs/RELEASING.md).
- Report security issues privately via [SECURITY.md](SECURITY.md), not a public issue.
- Participation is covered by [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md).

## License

Licensed under the [Apache License, Version 2.0](LICENSE). See [NOTICE](NOTICE) for third-party notices.
