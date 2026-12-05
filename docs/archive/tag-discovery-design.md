# Tag Discovery and Following

## Scope

Implement tag detail, tagged articles, follow/unfollow, and followed tags. Keep the current no-bottom-navigation, auto-hiding toolbar, and personal-token login. Search filters are a separate phase.

Reference: <https://qiita.com/api/v2/docs>, reviewed for this phase.

## Entry points and screens

- Home search-panel popular tags and article-detail tags open `tag?tagId={tagId}`; navigation arguments use `Uri.encode`.
- Tag detail: back, refresh; name, icon (`#` when absent/failed), article count, follower count, follow control, and a paginated article list.
- Articles use the tag API's recently-tagged order, not publish-date or official popularity order.
- Signed-in users see Followed tags in the drawer, opening `followedTags`; the list supports loading, empty, error/retry, paging, pull-to-refresh, and detail navigation.
- Guests can browse tag detail; following prompts login. After login, returning to detail re-checks state.
- A guest opening the followed-tags route sees a login prompt; logout/account switch does not show the previous account's list.

## API

| Operation | API | Response |
| --- | --- | --- |
| Tag info | `GET /api/v2/tags/{tag_id}` | 200, reuse `QiitaTagSummary` |
| Tag articles | `GET /api/v2/tags/{tag_id}/items?page=&per_page=` | 200, recently-tagged order |
| Followed tags | `GET /api/v2/users/{user_id}/following_tags?page=&per_page=` | 200, recently-tagged order |
| Check following | `GET /api/v2/tags/{tag_id}/following` | Official example is **200** (unlike user 204); 404 means not following |
| Follow/unfollow | `PUT/DELETE /api/v2/tags/{tag_id}/following` | 204 |

Retrofit encodes tag names in paths; tests cover `C++`, `C#`, Unicode, and slash characters. Tag and article lists use 20 per page, up to 100 pages, and deduplicate by non-empty ID.

## State and safety

- Tag metadata, article paging, and follow state load separately; a follow-state error never blocks public reading.
- Follow state is `Boolean?`, where null means unknown. Signed-in users must successfully query before changing it. Errors are visible with retry; 404 is not an error.
- The follow button updates optimistically, disables duplicate taps/refresh during the request, rolls back state and count on failure, and re-confirms the remote state on retry.
- Queries/writes are bound to both tag and account; switching tag, logout, or account switch cancels old jobs and verifies response ownership. Late responses must not pollute the new screen; account switch reloads tag articles.
- My tags refresh when foregrounded, keeping existing content until the refresh finishes; refresh failure uses the page-1 retry path and never appends the wrong page.
- Lists do not query follow state per row (no N+1); no auth request is sent when no account exists.
- Automation never uses a user token or modifies real Qiita follow relationships; writes use fakes/MockWebServer.

## Verification

- MockWebServer: paths/encoding/paging, 200/204/404, PUT/DELETE.
- Framework-independent controller: guest no-auth requests, state failure/retry, optimistic update/rollback, duplicate taps, 401/account-switch/tag-switch late-response isolation, followed-list cleanup and resume refresh.
- Compose: tag info, login entry, unknown-state disable/retry, article open, tag-list empty/error/click, drawer entry and real navigation.
- Build, unit tests, and AndroidTest APK compiled; device runs use the separate `.uitest` package and never overwrite production data.
