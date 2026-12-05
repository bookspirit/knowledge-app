# Reading Enhancements: Math, Diagrams, and Long-Article Aids

## Local math and Mermaid rendering

- Integrate through the existing Markdown code-block extension; never convert the whole article to HTML.
- `math`, `latex`, and `tex` fences use KaTeX 0.19.1. `mermaid` (aliases `chart`, `diagram`) uses Mermaid Tiny 12.3.0. KaTeX JS/CSS/woff2 fonts, Mermaid JS, and licenses are bundled in the APK (about 3.4 MB uncompressed).
- Render blocks up to 20,000 characters; larger blocks stay as code. Formula/diagram syntax errors fall back to the original text. KaTeX limits and Mermaid Tiny's reduced layout support apply.
- Light/dark theme and in-app text-size changes trigger re-rendering. Heights adapt to content; very tall blocks cap at 800dp with internal scrolling.
- Code is passed to JS as an escaped string (`<`, `>`, `&`, quotes, newlines, Unicode separators). KaTeX uses `trust=false`; Mermaid uses `securityLevel=strict` and binds no diagram interaction callbacks.
- The WebView blocks files, ContentProviders, cross-file domains, and network access. Only a synthetic HTTPS origin is intercepted and served from a local allowlist. CSP forbids network connections, external images, and iframes; article content is never sent to an external renderer.
- The JS bridge reports only block ID, render status, and bounded height. Late results are ignored by block ID; leaving the component destroys the WebView.
- **Not included**: inline math and PlantUML. PlantUML uses a different engine and cannot be rendered as Mermaid; no public server is used, avoiding article/draft leakage.

## Reading progress and back-to-top

- A 2dp progress bar at the top of the body starts at 0 and estimates from the visible body position; entering comments counts as 100%. Images/math loading or text-size changes re-estimate from the new layout. It is not a reading-time measurement.
- After scrolling down, a back-to-top button appears at the lower right and smoothly returns to index 0; it coexists with reading-position persistence and the auto-hiding toolbar.
- No table of contents, in-article search, or reading-time estimate is added in this phase.

## In-article anchor links

- `#fragment` links are handled inside the Markdown renderer. Headings get GitHub/Qiita slugs (Unicode letters/digits preserved, spaces → `-`, duplicates suffixed `-1`, `-2`), and `BringIntoViewRequester` scrolls to the heading.
- Relative anchors are not opened as external URLs and do not trigger a generic load error; unknown anchors quietly keep the current position.
- List items and link paragraphs use the available width; long TOC entries wrap within the body width instead of overflowing horizontally.
- Qiita soft line breaks (`breaks: true`) are preserved, so consecutive TOC link lines are not merged as in plain GFM.
- The behavior applies to article body, comments, and editor preview. Missing targets make no network request.

## In-app article links

- Normalize root-relative Qiita paths and validate with `QiitaArticleLinkParser`; only canonical article URLs open the in-app detail.
- Other Qiita pages (tags, users, search) and external sites use the system browser. Comment links behave the same as body links.
- In-app article links use `launchSingleTop` to avoid stacking the same detail page; `#fragment` anchors still use the anchor logic.

## Verification

- JVM: fence recognition, HTML/JS string escaping, theme/text-size configuration, progress boundaries, comment-section completion.
- Android: real local KaTeX/Mermaid loading and rendering, error fallback and re-render after edit, dark-theme Mermaid, progress, back-to-top, and existing scroll-toolbar regression.
- Overall: 154 JVM tests passed; Android 15 `OK (124 tests)` in about 95 seconds.
