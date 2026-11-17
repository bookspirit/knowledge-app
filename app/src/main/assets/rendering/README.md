# Bundled Markdown renderers

These files are bundled so math and diagrams render without a network connection.

- KaTeX `0.19.1` (`katex/`), MIT License.
- Mermaid Tiny `12.3.0` (`mermaid/`), MIT License.

The app renders only recognized code fences (`math`, `latex`, `tex`, `mermaid`,
`chart`, and `diagram`) inside a local WebView. Mermaid Tiny intentionally has a
smaller diagram-type set than the full Mermaid distribution; unsupported syntax
falls back to the original code text.

Sources: the `katex@0.19.1` and `@mermaid-js/tiny@12.3.0` npm release archives
from https://registry.npmjs.org/. JavaScript bundles are kept byte-for-byte;
the scoped Git whitespace attribute preserves upstream template-literal spacing.
