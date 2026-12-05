# Qiita Client Roadmap

## Goal and boundaries

Provide a complete, reliable mobile experience for the **public Qiita site**: discover content, read, save/follow, discuss, and write. Prefer completing existing flows over adding unavailable entry points. Qiita Team-only APIs are out of scope. Authentication remains a Qiita personal access token encrypted with Android Keystore; no OAuth service is added.

Reference: [Qiita API v2](https://qiita.com/api/v2/docs), last reviewed 2026-11-16.

## Delivery phases

| Phase | Scope | Status |
| --- | --- | --- |
| 1. Interaction loop | Follower/followee lists, editing/deleting own comments, comment loading fix | Implemented and device-verified |
| 2A. Tag discovery | Tag detail, follow/unfollow, followed tags | Implemented; see [tag-discovery-design.md](tag-discovery-design.md) |
| 2B. Search filters | Tag/author/date/stock filters with query preview | Implemented; see [search-filters-design.md](search-filters-design.md) |
| 3A. Reading history | Device-local recent reads, remove/clear, privacy boundaries | Implemented; see [reading-history-design.md](reading-history-design.md) |
| 3B. Reading continuity | Reading-position restore, offline copies, Qiita link import | Implemented; see [offline-reading-design.md](offline-reading-design.md) and [qiita-link-import-design.md](qiita-link-import-design.md) |
| 4A. Writing foundation | Local drafts, Markdown edit/preview, publishing | Implemented; see [creation-design.md](creation-design.md) |
| 4B. Article maintenance | Edit/delete published articles and refresh own lists | Implemented; see [creation-design.md](creation-design.md) |
| 5. Release quality | Accessibility, large fonts/landscape, Japanese UI, error/rate-limit messaging, E2E tests | Ongoing |

Notifications, a followed-user activity stream, and OAuth are not in scope. The public API has no official notification center; article queries must not be presented as an official activity feed.

## Cross-cutting decisions

- One request at a time per list; retry page 1 after a failed refresh, never the next page.
- Lists deduplicate by non-empty ID while continuation uses the raw response length, preventing duplicate LazyColumn keys.
- Paginated endpoints use 20 items per page; page numbers are capped at 100.
- Guest users can read all public content; write operations require login.
- The account UI is a global drawer rather than a route.
- The UI language is Japanese; documentation is English, Japanese, and Chinese.

## Next candidates

A table of contents with in-article search, editor undo/redo, and richer Markdown authoring support. Image upload is paused until Qiita provides an official API. PlantUML and inline math are not supported.
