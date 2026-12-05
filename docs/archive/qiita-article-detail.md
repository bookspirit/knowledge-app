# Article Detail Feature (Historical)

This document consolidates the original article-detail requirement, design, plan, tests, and execution records. The current implementation is broader (Compose-native Markdown, math/diagrams, comments, offline, reading progress), and [SPEC.md](../../SPEC.md) is authoritative.

## Goal

Add a Qiita article detail page reachable from the list, showing title, author, and Markdown body, with loading/error/retry states, system back returning to the list, and no bottom bar or top app bar.

## Route and data

- Route: `qiita_detail?itemId={itemId}` (originally a required `StringType`, later `detail?itemId=`).
- API: `GET /api/v2/items/{item_id}` returns the full item, including `title`, `body` (Markdown), `rendered_body` (HTML, unused), `user`, and timestamps.
- DTOs tolerate null title/body/user; null IDs make a list row unclickable.
- The list endpoint already returns bodies, so a cached list item can be used for instant first paint while the detail request refreshes.

## UI states

1. Loading: centered indicator.
2. Content: title → author → Markdown body.
3. Error: localized message + Retry.
4. Empty body: centered “no content” note.

The original implementation used Markwon in an `AndroidView`/`TextView`; it was later replaced by the Compose-native `multiplatform-markdown-renderer`. A `QiitaDetailLoader` state machine deduplicated in-flight requests and was unit-tested; a thin ViewModel bridged it to LiveData.

## Pagination and navigation

- The list uses `page`/`per_page=20`; scroll near the bottom loads the next page, one request at a time.
- Initial and paging errors are separate: initial errors show a full error/retry, paging errors keep existing articles and show a retry footer.
- Clicking a row with a non-null ID navigates with `Uri.encode`; the detail route hides the bottom navigation.
- The system back button returns to the list, which keeps its state through the ViewModel/back stack.

## Verification

- API/DTO tests with MockWebServer and Moshi.
- State-machine tests for first load, duplicate load guard, success, error, retry, and empty body.
- Build, unit tests, and previews compiled.
- The original execution report recorded 28 passing tests (13 baseline + 15 new) and 2 device-only E2E items (navigation and back-state) pending a real device.

## Subsequent evolution

The detail page later gained Compose Markdown, syntax-highlighted code with copy, tables, images, local KaTeX/Mermaid, comments, likes/stocks, offline saving, reading progress, in-article anchors, and in-app article links. See [reading-enhancements-design.md](reading-enhancements-design.md), [offline-reading-design.md](offline-reading-design.md), and [creation-design.md](creation-design.md).
