# Qiita Public Article Link Import

## Entry points and boundaries

- Accept links from the system browser (`ACTION_VIEW`) and plain-text shares from other apps (`ACTION_SEND text/plain`); the deep-link target is a single public Qiita article.
- Accept only canonical HTTPS `qiita.com/{user}/items/{20-hex ID}`. Query/fragment tracking data is allowed but discarded; only the normalized article ID reaches navigation.
- Do not handle Qiita Team, private routes, user/tag pages, short links, arbitrary redirects, non-standard ports, userinfo, or URL-encoded path separators.
- For shared long text, scan bounded HTTPS URL candidates and use only the first strictly validated Qiita article link; never treat the raw text as a search query.
- Do not use `autoVerify` to pretend Digital Asset Links are complete; the Android resolver/user choice still decides browser handling.
- Show a short message for VIEW/SEND links that look like Qiita articles but are invalid; do not call the API or launch arbitrary external URLs.

## Navigation implementation

- The Activity receives links through `ACTION_VIEW` and `ACTION_SEND text/plain`; `singleTop`/`onNewIntent` supports sharing while the app is foreground.
- Pure Kotlin `QiitaArticleLinkParser` validates scheme/host/userinfo/port/path/ID and trims trailing punctuation when extracting from share text.
- Navigation uses a one-shot event with an increasing sequence number to `detail?itemId=`, constructing the route with a URI encoder; an existing detail is reused with single-top.
- Article accessibility still follows the existing detail API, token, and offline policy. Import never bypasses private permissions or changes the session.

## Verification

- JVM: canonical links, tracking query/fragment, Unicode user segments, case-varied IDs, malicious host/userinfo/port/scheme, encoded separators, overlong input, share-text URL extraction.
- Compose: external article events open detail; Android package-manager intent resolution verifies VIEW path patterns and SEND MIME.
- No real Qiita write calls or arbitrary external requests; commit after unit, resolver, and interaction tests pass.
