# Creation: Drafts, Publishing, and Article Maintenance

## Scope

- The drawer exposes Write and Drafts. The editor contains a title, comma-separated tags, and a Markdown body with edit/preview modes, auto-save, and a selection-aware toolbar.
- Publishing uses `POST /api/v2/items` with `tweet=false`; visibility can be Public or Limited sharing (`private`).
- Owners can edit or delete published articles from the article menu using `PATCH /api/v2/items/{id}` and `DELETE /api/v2/items/{id}`.
- Image upload, Organization, Slide, and Team fields are out of scope.

## Draft rules

- Drafts live in app-private SharedPreferences as Moshi JSON, excluded from cloud backup and device transfer, and never contain the access token.
- Maximum 50 drafts. Editing the same draft updates its timestamp and moves it to the top. At the limit, new drafts are refused with a request to delete one; existing drafts are never silently overwritten.
- Auto-save 700ms after typing stops; leaving the page or pressing Save now flushes immediately. Discarding a draft requires confirmation.
- Drafts may be incomplete (for example, title only); full validation happens at publish time.
- Visibility is saved with the draft and shown as a Limited sharing marker in the draft list.

## Markdown toolbar

- Edit mode only, horizontally scrollable: heading, bold, italic, strikethrough, inline code, code fence, quote, unordered list, ordered list, link.
- Operations use the current selection: wrap it or prefix each line; with no selection, insert placeholder text and select it. Focus returns to the body after applying. Preview mode hides the toolbar.

## Validation

| Field | Rule |
| --- | --- |
| Title | Trimmed, non-empty, ≤255 characters |
| Body | Trimmed, non-empty, ≤100000 characters |
| Tags | 1–5, split by `,`, full-width comma, ideographic comma, or whitespace (including full-width space); each ≤50 characters; only letters/digits/`_ + . # / -`; case-insensitive deduplication |

Field errors appear inline after the first publish/save attempt. The confirmation dialog opens only when validation passes and the user is signed in.

## Publishing

1. Publish: signed-out users get a login prompt (the content remains in the local draft); validation errors appear inline.
2. A confirmation dialog previews the title, tags, and visibility, including the meaning of Public/Limited sharing and the posting quota.
3. `POST /api/v2/items` with `title`, `body`, `tags[{name, versions:[]}]`, `private`, and `tweet:false`.
4. Success deletes the local draft and opens the new article. Failure keeps the draft and shows the server error for retry.
5. Duplicate submission is blocked while publishing.

## Visibility

- Public articles appear in Qiita public lists; Limited-sharing articles do not and are readable only by link.
- New articles and drafts can choose either mode and persist it; publish sends `private`.
- When editing, Limited sharing can be switched to Public. Public articles cannot switch back, so the control is disabled with an explanation.
- The switch from Limited to Public is irreversible and is called out in the confirmation dialog.

## Published article editing

- The owner's article menu shows Edit article / Delete article. Edit reuses the editor at `editor?itemId={id}`.
- Entering edit mode loads the title, body, tags, and visibility via `GET /api/v2/items/{id}`; failures show an error and retry.
- Edit mode does not write local drafts and does not auto-save. The toolbar action is Save.
- Save confirmation notes that Qiita is updated directly. `PATCH` may carry `title`, `body`, `tags`, and `private`.
- Success returns to the detail page, which silently refreshes when foregrounded. Failure keeps the edited content and displays the error for retry.

## Deleting

1. Delete article from the detail menu; a second confirmation explains that deletion is irreversible and local drafts are unaffected.
2. Confirm calls `DELETE /api/v2/items/{id}`; duplicate submission is blocked.
3. Success clears the detail cache and offline copy and returns; My posts refreshes page 1 when foregrounded.
4. Failure keeps the article/page and shows the server error in the dialog and Snackbar for retry or cancel.

## Entry points and refresh

- Owner articles opened from Home, a tag, or My posts all expose the detail menu.
- My posts uses `LifecycleResumeEffect` to refresh page 1 when returning from detail, so edited titles and deletions appear immediately.
- Detail silently reloads when foregrounded after editing.
- Public profiles and stock lists never show article-management actions.

## Verification

- JVM: tag splitting/deduplication/full-width spaces, length boundaries, illegal characters, auto-save debounce, empty drafts, publish validation, successful draft cleanup, failure retention/retry, duplicate taps, draft limit; published-article loading/retry, PATCH save, save failure retention, edit mode not writing drafts; toolbar selection/placeholder/multiline prefixes/links; visibility persistence and `private` propagation.
- Instrumentation: draft persistence/order/limit/corrupt recovery; editor field errors, preview switching, publish confirmation, signed-out prompt, discard confirmation, draft deletion confirmation; edit title/save/confirmation/load retry; toolbar insertion; public visibility lock.
- MockWebServer: method, path, Bearer header, and body fields for `POST /api/v2/items`, `PATCH /api/v2/items/{id}`, and `DELETE /api/v2/items/{id}`.
- Results: 137 unit tests and 111 UI tests on an Android 15 device passed.

## Follow-up

- Image upload: Qiita API v2 has no official endpoint; the web editor's `/api/upload/policies` + S3 presigned POST depends on login cookies/CSRF and is not stable for personal-token clients. Wait for an official API or use external image URLs.
- Optional: image URL insertion, more Markdown shortcuts, and editor UX improvements.
