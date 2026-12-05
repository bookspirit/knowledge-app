# Explicit Offline Reading

## Scope and interaction

- The detail toolbar provides a download/saved button. Only public articles with a successfully loaded body can be saved. Nothing is cached automatically; visited-but-unsaved articles are not stored.
- Offline articles under the account drawer are available to guests and signed-in users, showing save time, total size including images, and image count. Entries can be opened, removed individually, or cleared with confirmation.
- Saved detail prefers the network. Only a failed online request uses the local copy with an offline banner and retry. A successful retry uses the new body while keeping the cached copy.
- Caches serve local reading only: never shared, exported, or uploaded; private/Team content is never saved. Clearing removes only the device-local copy.

## Storage constraints

- Stored under app-private `filesDir/offline_articles/`; excluded from Android Auto Backup and device transfer.
- Only complete Qiita items with `private == false`, a non-empty ID, and a Markdown body are cached.
- File names use the SHA-256 of the article ID; writes use an atomic temp-file replacement. Metadata is ordered by last access (LRU).
- Quotas: at most 20 articles, body JSON plus images ≤50 MiB total, ≤8 MiB per article. Over-limit saves are reported; old caches are never evicted automatically. Users remove entries manually.
- Corrupt or half-written copies count as cache misses and are removed; public online browsing and retry remain available.
- Offline bodies are isolated from the access token. Likes/stocks/follows still use the online API and never pretend to succeed offline.

## Offline images

- Parse the Markdown AST to find real inline/reference images; do not download example URLs inside code blocks or inline code. HTML images and SVG are not cached.
- At most 20 deduplicated images per article, 2 MiB each. Accept only HTTPS, public DNS addresses, default port or 443. Revalidate URL and DNS on every redirect, at most three redirects.
- A separate OkHttp client carries no Qiita auth or cookies. Connect/read timeout 8s, per-request timeout 12s, and no new image downloads after 45s into a batch.
- Images are written to temp files in the article's hash directory and atomically renamed. The JSON keeps the original Markdown and a remote-URL → local-relative-path index. Reading a copy replaces only verified image links inside the associated directory.
- Image failures, quota exhaustion, or per-article limits still save the body and downloaded images, with a “some images were not cached” notice. A missing single image never blocks opening the body.
- Removing/clearing/aborting/failing a save cleans associated images; a sweep removes orphan directories. Older copies without image metadata remain readable; adding images requires removing and re-saving.

## Verification

- JVM: Markdown URL extraction, reference images, code-example exclusion, partial replacement, URL/DNS policy, hashed file names.
- Android: image persistence and reopening, Coil decoding a local PNG without network, partial failure, size/count limits, missing images, orphan directories, associated deletion.
- Regression: 154 JVM tests and 124 UI tests on Android 15 passed; existing body quota, public-only restriction, and corrupt-copy recovery were retained.
- Offline writes are never simulated; tests use fake data and private test directories.
