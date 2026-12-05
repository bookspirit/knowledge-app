# Visual Search Filters

## Sources and scope

- <https://help.qiita.com/ja/articles/qiita-search-options>
- <https://qiita.com/api/v2/docs#get-apiv2items>
- Support only documented `tag:`, `user:`, `created:>=` / `created:<`, and `stocks:>` conditions. Do not add undeclared sort parameters or silently reorder only the current page.
- Delivered in two steps: 2B.1 query construction/validation and request state machine; 2B.2 filter dialog, preview, apply/clear, and regression.

## Composition rules

- The search box keeps the typed Qiita query; only leading/trailing whitespace is trimmed on submit. Internal content is never reordered or rewritten.
- Visual filters are extra AND conditions: one tag, one author, a created-date range (inclusive end), and a minimum stock count (at least 1).
- Tags allow letters/digits/Unicode and `_ + . # / -`; authors allow ASCII letters/digits and `_ -`. Fields reject spaces, commas, quotes, and operators to prevent query injection; complex expressions remain possible in the search box.
- Start date produces `created:>=YYYY-MM-DD`; an inclusive end date uses the next day's `created:<YYYY-MM-DD`. Invalid dates, reversed ranges, and unrepresentable next-day bounds are rejected.
- Minimum stocks N produces `stocks:>{N-1}` (strictly greater than N-1, equivalent to at least N).
- With no visual filters, the typed query passes through unchanged.
- With filters, a lightweight quote-aware tokenizer detects conflicts: an existing same-field condition (including negative forms) rejects duplication; original fields are never merged or removed.
- With filters and a standalone `OR`, submission is rejected because Qiita does not promise parenthesis precedence and appending would change meaning. `OR` inside quotes is not treated as a logical operator; unbalanced quotes prompt a fix.

## Screens and state

- The results screen shows a Filters action with the applied-condition count; there is no bottom navigation.
- Dialog edits are drafts with a live final-query preview and field errors. Cancel does not change applied filters or results; Reset clears only the draft.
- Apply and search is enabled only when validation passes. Filters can be used without a keyword.
- Clear filters immediately re-searches with the current search text but does not remove typed `tag:` conditions. If everything is empty, show an input hint and do not fetch the entire site.
- Submitting the search box still combines applied filters. Conflicts show an error, send no request, and never overwrite the last valid query/results.
- Always display the submitted query that produced the current results; do not present unsubmitted input/drafts as active.
- Filter and search text use `rememberSaveable`; rotation/return preserves them. History stores the valid final query and reapplying history does not duplicate filters.
- Error, empty, paging, and retry reuse the article list; system navigation bar insets are applied after removing bottom navigation.

## Verification

- Pure Kotlin: date boundaries/leap years, lower-bound conversion, special characters, OR and quotes, same-field conflicts, empty conditions, unchanged original text.
- Request state machine: invalid input sends zero requests, does not pollute history/old results, replaces queries, pins paging queries, cancels old requests, clears filters, and avoids all-site queries for empty input.
- Compose: open/cancel/reset, preview, error-disabled apply, apply/clear, applied count, empty-result recovery, input/condition restoration.
- No real Qiita write operations. After build/unit/UI tests pass, commit only with user authorization.
