## Summary

<!-- What user-visible problem does this change solve? -->

## Changes

<!-- Keep the list focused. Mention migrations, API changes or follow-up work. -->

-

## Verification

<!-- Paste exact commands and observed results. Do not claim device tests you did not run. -->

- [ ] `./gradlew testDebugUnitTest`
- [ ] `./gradlew assembleDebug`
- [ ] `./gradlew assembleDebugAndroidTest "-Pknowledge.applicationIdSuffix=.uitest"`
- [ ] Device/emulator interaction tests, if UI changed
- [ ] Screenshots or screen recordings attached for visual changes

## Checklist

- [ ] I kept secrets, tokens and keystore files out of the diff.
- [ ] I added or updated unit/UI tests for behavior changes.
- [ ] I updated README/SPEC or archived design notes when behavior changed.
- [ ] I checked existing issues and avoided duplicate work.
- [ ] I applied a release-note label (`feature`, `fix`, `documentation`, `build`, `dependencies`) when appropriate.

## Related issues

<!-- Closes #... -->
