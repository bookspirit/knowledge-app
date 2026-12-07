# KnowledgeApp

[![Android CI](https://github.com/bookspirit/knowledge-app/actions/workflows/android-ci.yml/badge.svg)](https://github.com/bookspirit/knowledge-app/actions/workflows/android-ci.yml)

**English** | [Japanese](README.ja.md) | [Chinese](README.zh.md)

KnowledgeApp is an Android client focused on the **Qiita reading experience**. It covers the public Qiita site: discover articles, read long-form Markdown, follow tags and authors, comment, save articles for offline reading, and write or edit your own posts after signing in with a Qiita personal access token.

> Unofficial client. Articles and their copyright belong to their authors.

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

## Tech stack

- Kotlin 2.4.21
- Android Gradle Plugin 9.5.3 / Gradle 9.9.1
- compileSdk 37, minSdk 30, targetSdk 37, Java 11
- Jetpack Compose (BOM 2026.08.00) + Material 3
- Navigation Compose 2.9.8
- AndroidX Lifecycle / ViewModel 2.11.0, StateFlow + `collectAsStateWithLifecycle`
- Retrofit 3.0.0 + Moshi 1.15.2 (`KotlinJsonAdapterFactory`)
- Coil 3.6.3 (`coil-compose` + `coil-network-okhttp`)
- Markdown:
  - `com.mikepenz:multiplatform-markdown-renderer:0.46.0`
  - `multiplatform-markdown-renderer-m3`
  - `multiplatform-markdown-renderer-code` (Highlights syntax highlighting and copy header)
  - `multiplatform-markdown-renderer-coil3` (inline images)
- JUnit 5 + MockWebServer + kotlinx-coroutines-test
- Bundled KaTeX and Mermaid Tiny assets for offline math and diagram rendering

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

## Project layout

```text
app/src/main/java/io/github/bookspirit/knowledge/
  AppContainer.kt              # manual dependency container (network, session, preferences)
  KnowledgeApplication.kt      # Coil ImageLoader + session restore
  MainActivity.kt              # home, drawer, secondary routes
  data/
    AppPreferences.kt          # theme, text size, search history
    AuthStore.kt               # token + profile cache
    SecureTokenStore.kt        # Android Keystore AES-GCM
    SessionManager.kt          # session StateFlow
    DraftStore.kt              # local drafts
    OfflineArticleStore.kt     # user-managed offline copies
    ReadingHistoryStore.kt     # device-local reading history
  navigation/QiitaArticleLink.kt
  qiita/
    QiitaApiService.kt         # public API surface
    QiitaApiClient.kt          # Retrofit/OkHttp/Moshi
    QiitaRepository.kt         # error mapping + memory cache
    QiitaModels.kt             # item/user/comment/tag models
    PagingList.kt              # shared paging state machine
  ui/
    home/ search/ detail/ user/ my/ tag/ create/
    common/                    # rows, search panel, tags, avatars, states, scroll chrome
    theme/
  util/TimeFormat.kt
```

## Qiita API and limits

- Feed: `GET /api/v2/items?page=&per_page=&query=`
- Detail: `GET /api/v2/items/{id}`
- Comments: `GET/POST /api/v2/items/{id}/comments`, `PATCH/DELETE /api/v2/comments/{id}`
- Likes/stocks: `PUT/DELETE /api/v2/items/{id}/like`, `/stock`
- Users: `GET /api/v2/users/{id}`, `/items`, `/stocks`, `/followers`, `/followees`, `PUT/DELETE /following`
- Authenticated user: `GET /api/v2/authenticated_user`, `/authenticated_user/items`
- Tags: `GET /api/v2/tags?sort=count`, `/tags/{id}`, `/tags/{id}/items`, `/users/{id}/following_tags`, `GET/PUT/DELETE /tags/{id}/following`
- Rate limits: about 60 requests/hour/IP unauthenticated and 1,000/hour authenticated. `429` is presented as a friendly error.

## Not included

- Image upload (no official API), PlantUML, and inline `$...$` math
- Notification center or a followed-user activity stream
- Background sync or offline write operations
- Qiita OAuth browser authorization (personal access token only)
- Qiita Team / organization features
- Lists of users who liked or stocked an article

## Roadmap

See the [Qiita client roadmap](docs/archive/qiita-client-roadmap.md) and the other [archived design documents](docs/archive/README.md). Math/diagram blocks, offline images, reading progress, and back-to-top are implemented. Possible next steps are a table of contents with in-article search, editor undo/redo, and more Markdown authoring tools; image upload remains paused until an official API exists.

## Contributing

- Read [CONTRIBUTING.md](CONTRIBUTING.md) for setup, verification commands, code guidelines and pull-request expectations.
- Release automation and signing secrets are documented in [docs/RELEASING.md](docs/RELEASING.md).
- Report security issues privately via [SECURITY.md](SECURITY.md), not a public issue.
- Participation is covered by [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md).

## Migration note

KnowledgeApp is a focused Qiita client. Historical design records are archived in English under [`docs/archive/`](docs/archive/README.md).
