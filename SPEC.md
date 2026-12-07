# KnowledgeApp SPEC — Qiita Mobile Client

## 1. Goal

Build KnowledgeApp into a Qiita mobile client focused on reading. The client covers public article discovery, search and filters, tags, article detail and comments, user profiles, and the signed-in write flows: likes, stocks, comments, follows, drafts, publishing, and article maintenance.

Non-goals: being an official Qiita client, supporting Qiita Team, or providing a full replacement for the Qiita web editor.

## 2. Constraints

- Single Android app module: `:app`
- Package: `io.github.bookspirit.knowledge`
- Language: Kotlin 2.4.21
- UI: Jetpack Compose + Material 3
- Architecture: ViewModel + StateFlow + Repository + a manual `AppContainer`
- Networking: Retrofit 3 + Moshi + OkHttp; HTTPS only
- Images: Coil 3
- Markdown: Compose-native rendering through mikepenz `multiplatform-markdown-renderer` 0.46.0
- Local storage: SharedPreferences, private files, and Android Keystore (no Room)
- Experimental Compose API rule: production code must not use `@OptIn(ExperimentalMaterial3Api::class)` or experimental `TopAppBar` components
- Preview rule: every stateless Content layer used by a page must have a `@Preview`
- UI language: `values/strings.xml` is Japanese (the single UI language)
- No bottom navigation anywhere in the app
- The account UI is a global drawer, not a separate route

## 3. Navigation

| Route | Screen | Bottom navigation | Header |
| --- | --- | --- | --- |
| (global drawer) | Account drawer: header, inline stats, account entries, common entries | No | No title; settings icon at bottom-left, app name/version at bottom-right |
| `home` | Home: latest/popular, compact search, focused search panel, pull-to-refresh | No | Auto-hiding search header |
| `myArticles?kind={kind}` | My posts / My stocks (separate lists) | No | Back + title + refresh |
| `settings` | Settings: theme, article text size | No | Back + Settings |
| `tag?tagId={tagId}` | Tag detail and article list | No | Back + tag name + refresh |
| `followedTags` | Followed tags | No | Back + title + refresh |
| `drafts` | Local drafts | No | Back + title + new draft |
| `editor?draftId={draftId}&itemId={itemId}` | Article editor (new/draft/published) | No | Back + publish/save |
| `search?query={query}` | Search results | No | Back + search field |
| `detail?itemId={itemId}` | Article detail | No | Auto-hiding: back + text size/share/browser/owner menu |
| `user?userId={userId}` | User profile | No | Back + refresh |
| `connections?userId={userId}&kind={kind}` | Followers / followees | No | Back + title + refresh |

- `startDestination = home`.
- The account drawer is a global `ModalNavigationDrawer` (330dp). It opens from the home avatar, other pages' login entry points, or a left-edge swipe. Back, left swipe, or the scrim closes it.
- The drawer is not part of the back stack. Selecting an entry closes the drawer and navigates to that screen.
- Each screen handles system navigation bar insets itself; there is no app-level bottom bar.

## 4. Page Requirements

### 4.1 Home

- Header: a single row with a circular avatar entry, a 42dp compact search field, and one feed-mode button showing the current mode. No Qiita title bar and no refresh button.
- Focusing search shows a floating panel above the list:
  - Recent searches (up to 8, deduplicated, newest first).
  - Popular tags (`GET /api/v2/tags?sort=count&per_page=30`, first 12) in a compact wrapping layout with small type and 6dp spacing.
  - A borderless **Clear search history** action on the recent-search title row; disabled when history is empty.
- Tapping a popular tag closes search focus and opens the tag page. Tapping a recent search opens search results; typed `tag:` queries still work.
- The feed-mode control is a single component showing the current state. Latest (no query) is the default; tapping switches to Popular (`stocks:>20`), and tapping again returns to Latest. While search is focused, the same position shows Cancel.
- Scrolling up hides the whole search header; scrolling down restores it. The mode changes after 24dp of accumulated same-direction drag to avoid jitter. The header stays visible while search is focused and during initial loading, empty, or refresh states.
- Hiding the header does not consume list gestures and does not block pull-to-refresh or horizontal code scrolling. The status bar inset remains outside the animated area.
- Article list is an immersive divider list: no cards, shadows, or rounded containers. Each row lays out author, title, tags, and interaction counts directly; rows are separated by `HorizontalDivider`.
- Paging: 20 per page; load the next page near the bottom; only one request at a time.
- States: initial loading, initial error + retry, empty, paging loading, paging error + retry, no more.
- Refresh: pull-to-refresh implemented with stable nested-scroll APIs, not the experimental PullToRefresh API. The old list remains visible while refreshing and a top indicator is shown.

### 4.2 Search

- The search field supports Qiita query syntax; the IME Search action submits.
- Results reuse the divider article list and paging logic.
- Empty results show an empty state and syntax hint.
- Search terms are written to recent searches.
- The **Filters** action on the results screen opens a draft dialog with tag, author, created-date range (inclusive end), and minimum stocks, plus a live preview of the final query. The dialog uses compact two-column pairs (tag/author, start/end), a single preview/reset bar, placeholder hints, and a single validation-error block.
- The typed query is never rewritten; filters are appended as AND conditions. Same-field conflicts, standalone `OR`, or unbalanced quotes are rejected and the previous valid query/results are kept.
- Minimum stocks N produces `stocks:>{N-1}`. The inclusive end date is expressed with the next day's `created:<`. Calendar dates, range order, and numeric fields are strictly validated. No API-undeclared sort parameters are added.
- Applying filters stores the condition count; clearing filters does not remove typed conditions. An empty keyword with filters is allowed; an entirely empty query clears results without fetching the whole site.
- Input, last submitted query, applied filters, and dialog drafts survive restoration. Unsubmitted input is not searched automatically. History stores only valid final queries.

### 4.3 Article Detail

- Data: `GET /api/v2/items/{id}`. A list-page cached item may be shown immediately while the request refreshes.
- Immersive full screen: system navigation bars are hidden while reading and restored on exit. The top toolbar is 48dp. The comment input is an inline row at the top of the comment section and scrolls with content.
- Toolbar: back, text size, share, open in browser. Owner articles add an edit/delete menu. The toolbar auto-hides on upward scroll and returns on downward scroll. It stays visible during article loading/error, text-size, comment-management, and delete-confirmation dialogs.
- Header: title, author (opens profile), publish time, tags (open tag detail), likes/stocks/comments/page views.
- Body: Compose-native Markdown; syntax-highlighted fences with language header and copy; tables; images; links.
- `math` / `latex` / `tex` fences render with local KaTeX. `mermaid` fences render with local Mermaid Tiny, including diagrams, offline. Unsupported syntax or render failures fall back to the original code.
- PlantUML and inline `$...$` math are not supported. Diagram rendering runs in an isolated WebView with network and cross-file access blocked; article Markdown is never loaded as HTML.
- The offline-save button shows a download icon when unsaved and a saved icon when saved.
- Four states: loading, content, error + retry, empty body.
- Likes/stocks: available when signed in; optimistic update, rollback and message on failure.
- Comments: the official endpoint has no paging parameters; load the list once, render Markdown, and allow signed-in users to post. A successful post increments the comment count.
- Owners can edit (`PATCH`) and delete (`DELETE`) their own comments. Identity is re-checked, blank edits are rejected, and duplicate submission is blocked. Failures preserve the edited body/original comment. Deletion requires confirmation and decrements the count (minimum 0). Logout/account switch clears edit state and ignores late responses.
- Signed-out state: the “Sign in to comment” prompt and login entry are placed after the body at the comment heading and scroll with content; there is no fixed bottom bar. Signed-in state: an inline composer and send button appear under the comment heading. Neither occupies the bottom gesture area.
- Text size: small / standard / large, persisted in SharedPreferences and applied immediately.
- Reading progress: a 2dp bar at the top of the body, estimated from the visible body position; reaching comments counts as complete and comment length is excluded. A back-to-top control appears after scrolling down and smoothly returns to the article start. Neither appears during loading/error.
- In-article `#fragment` anchors scroll to the matching heading instead of opening the browser. Slugs follow GitHub/Qiita rules, including duplicate suffixes. Missing targets keep the current page without a generic loading error. Long table-of-contents entries wrap within the body width. Qiita soft line breaks (`breaks: true`) are preserved.
- Link routing: canonical Qiita article URLs (`https://qiita.com/{user}/items/{id}`, root-relative `/{user}/items/{id}`, and protocol-relative forms) open the article detail in-app with `launchSingleTop`; tags, users, searches, other sites, and non-HTTPS links go to the system browser.

### 4.4 User Profile

- `GET /api/v2/users/{id}` shows avatar, name, `@id`, description, organization, location, website, article count, followers, and followees.
- Follow/unfollow for signed-in users; signed-out clicks prompt login.
- Tabs: articles (`/users/{id}/items`) and stocks (`/users/{id}/stocks`), paginated.
- The signed-in user's own profile does not show a follow button and routes to the account drawer.
- Follower/followee counts open public connection lists: 20 per page, up to 100 pages, initial loading/error/empty, paging/retry, pull-to-refresh, and profile navigation.

### 4.5 Account Drawer

- No title and no close button; only a settings icon at the bottom-left. It is not part of the page back stack.
- Header follows the profile style: avatar, name, `@id`, description (≤2 lines), and an inline stat row ordered Followers / Following / Articles. All three are tappable (articles open My posts; relationship stats open connection lists).
- Signed out: default person icon, only a “tap avatar to sign in” hint, no separate login button and no welcome copy; only account-independent entries are shown.
- Signed in: below the header, an equal-width two-column row `My stocks | Followed tags` with only a center divider and no outer border/card. Below it: Write, Drafts, Reading history, Offline articles.
- Drawer footer: app name and version at bottom-right; no About entry. Settings is the bottom-left icon.
- Article count uses `items_count`; Qiita does not provide total stock/followed-tag counts, so those cells do not display invented numbers.
- My posts and My stocks have separate list routes (`myArticles?kind=articles|stocks`) with refresh, paging, retry, and empty states. Posts use `/authenticated_user/items` (including private posts); stocks use `/users/{me}/stocks`.
- The user card itself does not navigate; logout is an icon on the card with confirmation. Visual style is flat rows with faint dividers and no rounded containers.
- The signed-in user's own public profile does not open; it closes back to the drawer. Other users keep the public profile and article/stock tabs.
- Successful login simply closes the dialog; no toast/snackbar. The login dialog contains only the token field and actions.

### 4.6 Login

- Qiita personal access token; no OAuth callback flow.
- Tokens are created in Qiita Settings → Applications with `read_qiita` and `write_qiita`.
- Validation: `GET /api/v2/authenticated_user`. Failure shows “The token is invalid or has expired.”
- The token is stored encrypted with Android Keystore AES-GCM; profile JSON is cached in plain form for cold-start display.
- A 401 clears the session automatically; the token is validated in the background on startup.

### 4.7 Tags

- Tag detail (`GET /tags/{id}`) shows name, icon (fallback `#`), article count, follower count, and follow control. Articles use `GET /tags/{id}/items` in recently-tagged order, paginated.
- Guests can browse tags and articles; following prompts login. Signed-in users query follow state. A successful tag-state response is 200 (204 accepted for compatibility), 404 means not following, and other errors stay unknown with retry rather than being shown as “not following.”
- Follow/unfollow only when state is known, using `PUT/DELETE /tags/{id}/following`; optimistic update with rollback and duplicate-submit protection.
- Tag/account changes cancel old jobs and verify response ownership; account switches reload articles; logout does not keep the previous account's follow state.
- Followed tags uses `GET /users/{me}/following_tags`: 20 per page, up to 100 pages, de-duplicated by ID, full loading/empty/error/retry/refresh states, refresh on return from detail, and no old list after logout/account switch.
- Tag detail and tag lists support back navigation and system navigation bar insets. There is no bottom navigation and no per-row follow-state query.

### 4.8 Reading History

- Record only after a public article's `GET /items/{id}` succeeds. List browsing, private articles, and detail errors are not recorded.
- Device-level (not bound to a Qiita account), newest first, deduplicated by article ID, max 100 entries; shared by guests and all signed-in users.
- Store only article ID, title, validated public Qiita URL, author display name/public ID, publish time, and local view time. Do not store Markdown body, token, account ID, comments, or private articles.
- Persist the first visible index and offset of the article detail list. Restore after the article and initial comments settle; clamp to the current list if comment count changes. Throttle scroll saves and flush the final position on leave.
- Offline articles are explicit user saves; only non-private articles with a body and a `https://qiita.com/{user}/items/{id}` URL, max 8 MiB each, 50 MiB total, 20 articles. Capacity errors ask the user to remove entries; existing caches are never silently evicted.
- Offline copies live in app-private files, excluded from cloud backup/device transfer, with open/remove/confirmed-clear actions. Only a failed online detail request falls back to the offline copy with an offline banner; retry prefers the network. Offline mode never pretends likes/stocks/follows succeeded.
- Reading history is always available from the drawer; supports open, remove one, and confirmed clear. Clearing affects only local history.
- Corrupt SharedPreferences JSON restores an empty list; the history file is excluded from backup and device transfer.

### 4.9 Writing

- Write and Drafts are always available in the drawer; guests can write and save local drafts, and login is required only to publish.
- Editor: title, tags (comma-separated), Markdown body; edit/preview toggle reuses the reader renderer; empty preview shows a hint.
- Body toolbar (edit mode only): heading, bold, italic, strikethrough, inline code, code fence, quote, unordered list, ordered list, link. Insert/wrap around the selection; with no selection insert placeholder text and select it; focus returns to the body after applying.
- Visibility: Public or Limited sharing (link-only). Drafts persist the choice; publish and PATCH send `private`. Limited-sharing articles do not appear in public lists. Public articles cannot be switched back to limited sharing; the switch is disabled with an explanation.
- Drafts are stored in app-private SharedPreferences, max 50; at the limit, refuse new drafts and ask the user to delete one. Auto-save after about 0.7 seconds; leaving the page and “Save now” flush immediately; “Discard draft” requires confirmation; the draft list shows the limited-sharing marker.
- Validation: title trimmed non-empty and ≤255; body trimmed non-empty and ≤100000; 1–5 tags split by `,`, `，`, `、`, and whitespace (including full-width space), each ≤50 characters and limited to letters/digits/`_ + . # / -`, case-insensitive deduplication. Field errors appear inline after the first publish/save attempt.
- Publish: after validation and signed-in check, show a confirmation dialog (title, tags, visibility). On confirm call `POST /api/v2/items` with `title`, `body`, `tags[{name, versions:[]}]`, `private`, and `tweet:false`. Success deletes the local draft and opens the new article; failure keeps the draft and shows the server error for retry. Duplicate submission is blocked while publishing.
- Published articles: the owner's detail menu opens `editor?itemId={id}`. Load with `GET /api/v2/items/{id}` including visibility; show error + retry on failure. Edit mode does not write local drafts or auto-save. Confirm before `PATCH /api/v2/items/{id}`; failure keeps the edited content and fields. Public articles cannot be made limited-sharing again.
- Published article deletion: the detail menu offers Delete; confirmation then `DELETE /api/v2/items/{id}`. Success clears the detail cache and offline copy and returns to the previous page; failure keeps the page and shows the error. Detail and My posts refresh on return.
- Image upload is excluded: Qiita API v2 has no official image-upload endpoint and the web editor's internal upload depends on login cookies/CSRF. Do not integrate unstable endpoints.

## 5. Network and Data

- Base URL: `https://qiita.com/`
- Add `Authorization: Bearer <token>` when signed in and the request does not already specify an authorization header.
- Error mapping: 401 session expired; 403 forbidden; 404 not found; 429 rate limited; 5xx server error; network/timeout separately.
- Paginated endpoints use 20 per page; a full page with page < 100 means more may exist. The comments endpoint sends no paging parameters. A failed refresh retries page 1, not the next page.
- Lists deduplicate by non-empty ID; overlapping pages update the existing position to avoid duplicate LazyColumn keys. Continuation is based on the raw response size.
- In-memory cache: the 64 most recently used articles for instant detail display.
- No Room and no background sync. Offline caches are created only by explicit user action; body and images live in app-private storage and share the size limits.
- Offline images: at most 20 per article and 2 MiB each; body plus images at most 8 MiB per article and 50 MiB per device. Download only HTTPS Markdown images (including reference-style), skipping code examples, HTML images, and SVG. Partial failures keep the body and report the failure; old copies are not evicted. Removing/clearing an article also removes its images.
- Image downloads use a separate client without Qiita auth or cookies. Every redirect is revalidated for HTTPS, public DNS resolution, and default/443 port; local, private, non-HTTPS, and non-443 targets are rejected.

## 6. Markdown Rendering

- Use `multiplatform-markdown-renderer` + `-m3` + `-code` + `-coil3`.
- Heading sizes scale relative to body text; body is 16sp (adjustable 0.9/1.0/1.15) with 1.65 line height.
- Code fences: monospace, syntax highlighting, language header, copy button, horizontal scrolling.
- Tables: GFM tables, horizontally scrollable when wider than the body.
- Images: Coil 3, constrained to the body width.
- Links: `LocalUriHandler` interception; non-Qiita-article links use the system browser.
- Comments use the same renderer with 14sp typography.
- Qiita `:::note info/warn/alert` blocks are normalized to GitHub alerts before rendering.

## 7. State and Errors

- All lists: loading, empty, error + retry, paging loading/error/no-more.
- Detail: loading, content, error + retry, empty body.
- Action failures: Snackbar; likes/stocks roll back.
- Comment post/edit/delete failures: keep input/comment and show the error.
- Signed-out write actions: login prompt with a path to the account drawer.
- Offline detail fallback is explicitly labeled; retry attempts the network first.

## 8. Previews

- `HomeContent`, `SearchContent`, `ArticleDetailContent`, `UserContent`, `AccountDrawerContent`, `SettingsContent`, `ArticleEditorContent`, `DraftsContent`, `TagContent`, `FollowedTagsContent`, and connection/offline/history content have `@Preview` wrapped in `KnowledgeTheme`.
- Previews use `PreviewData` fakes and never depend on ViewModels or the network.
- New screens must keep the stateless Content layer + preview structure.

## 9. Non-Goals

- Image upload (paused), PlantUML, inline `$...$` math
- Notification center or followed-user activity stream
- Background sync or offline write operations
- Qiita OAuth browser authorization
- Qiita Team / organization features
- Lists of users who liked or stocked an article

## 10. Acceptance Criteria

- `.\gradlew.bat assembleDebug` succeeds.
- `.\gradlew.bat testDebugUnitTest` succeeds.
- Home switches between Latest and Popular; search and tags open result/tag pages.
- The search field is 42dp; focusing shows recent searches and popular tags in a floating panel, with Clear history on the recent-search title row.
- Home has no Qiita title bar or refresh button and supports pull-to-refresh.
- Article rows are divider-based, not cards.
- No page shows an app bottom navigation bar. The account drawer opens from the home avatar, login entry points, or left-edge swipe, and closes with Back/left swipe/scrim.
- Home and detail hide their header/toolbar on upward scroll and restore on downward scroll. Search focus and dialogs keep entry points visible. Status bar and system navigation insets are correct.
- Detail Markdown renders headings, lists, code fences, tables, images, and links. Code can be copied and scrolled horizontally. Math and Mermaid diagrams render offline; failures fall back to the original code without losing content.
- Text size changes apply immediately and persist.
- Guests can browse all public content; write actions prompt login.
- Signed in, likes, stocks, comments, and follows work; 401 logs out with a message.
- Owner article detail shows edit/delete. Edit saves with PATCH and preserves content on failure; delete requires confirmation and returns/refreshes on success.
- The editor toolbar inserts Markdown around the selection or inserts/selects a placeholder when empty. Visibility selection persists in drafts; public articles cannot revert to limited sharing.
- User profiles show articles/stocks and allow follow/unfollow.
- The drawer has no title or close button, only a bottom-left settings icon. Signed-out avatar is a default person icon and the only login hint is on the avatar. Signed-in logout is the avatar-row icon with confirmation. Stats are ordered Followers / Following / Articles. The footer shows app name and version on the right.
- Settings live at the bottom-left of the drawer. Theme and text size use equal-width seamless segments; text-size buttons show their actual size. My posts and My stocks are separate lists (posts include private). The user card does not navigate; the user's own public profile closes to the drawer. No standalone About page/dialog.
- Theme and text size apply immediately and persist after leaving Settings. Article/stock lists open detail, refresh, page, and return.
- Japanese resources are complete and all Content previews compile.
- Production code has no experimental Compose OptIn and no legacy Room database.
