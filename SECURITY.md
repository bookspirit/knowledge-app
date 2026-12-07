# Security policy

## Reporting a vulnerability

Please do not open a public issue for security vulnerabilities. Use GitHub's private security advisory flow:

https://github.com/bookspirit/knowledge-app/security/advisories/new

Include:

- the affected app version or commit;
- Android version and device model;
- a description of the impact and reproduction steps;
- whether Qiita tokens, private articles, offline files or WebView content are involved;
- any suggested mitigation.

Never include a live Qiita access token, keystore or private article body in a report. Revoke a leaked token in Qiita settings immediately.

## Scope

Security-sensitive areas include:

- Android Keystore token storage and session invalidation;
- authenticated Qiita API requests and redirects;
- Markdown HTML/script handling and the bundled math/diagram WebViews;
- offline article/image files and their retention limits;
- Android backup and device-transfer exclusion;
- external links and deep links.

## Disclosure

Reports are handled on a best-effort basis. Please allow time for a fix and a release before public disclosure. This project does not operate a paid bug bounty.
