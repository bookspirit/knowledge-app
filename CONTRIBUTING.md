# Contributing to KnowledgeApp

Thanks for helping improve KnowledgeApp. This project is an unofficial Qiita client for Android, focused on reading, search, offline use and authoring.

## Before you start

- Open an issue for large UI, architecture or dependency changes so the approach can be agreed first.
- Small fixes, tests and documentation corrections can go straight to a pull request.
- Never include Qiita access tokens, keystore files or private article content in issues, logs or commits.

## Prerequisites

- JDK 21
- Android SDK platform `android-37.0`
- Android SDK Build-Tools `37.0.0`
- Android SDK Platform-Tools
- A local `local.properties` pointing to the SDK, or `ANDROID_HOME` set in the environment

```properties
sdk.dir=/path/to/Android/Sdk
```

## Build and test

Linux/macOS:

```bash
./scripts/verify.sh
```

Windows PowerShell:

```powershell
.\scripts\verify.ps1
```

The verification script runs:

```bash
./gradlew assembleDebug testDebugUnitTest assembleDebugAndroidTest -Pknowledge.applicationIdSuffix=.uitest
```

Device interaction tests use a separate application id so an installed build is not replaced:

```bash
./gradlew connectedDebugAndroidTest -Pknowledge.applicationIdSuffix=.uitest
```

If permission grants are blocked by an OEM device, install the test APKs manually:

```bash
./gradlew assembleDebug assembleDebugAndroidTest -Pknowledge.applicationIdSuffix=.uitest
adb install -r -t app/build/outputs/apk/debug/app-debug.apk
adb install -r -t app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell am instrument -w -r io.github.bookspirit.knowledge.uitest.test/androidx.test.runner.AndroidJUnitRunner
```

A passing instrumentation run ends with `OK (N tests)`. Keep the device unlocked and the screen on. `DeviceComposeRule` wakes the device, dismisses the keyguard and keeps the test window awake without changing system settings.

Do not run real Qiita write operations (publish, edit, delete, comment, follow) against a shared account in automated tests. Use fakes, MockWebServer or a dedicated test account.

## Code guidelines

- Follow the existing Kotlin/Compose structure and naming. Keep screens split into a stateless `*Content` layer with `@Preview` where practical.
- Do not introduce experimental Compose APIs or `@OptIn(ExperimentalMaterial3Api::class)` in production code.
- Keep Qiita API access in `QiitaRepository`/`QiitaApiService`, persistence in `data/`, and navigation in the Compose navigation graph.
- Prefer small pure functions for query building, validation, anchor resolution and paging behavior so they can be unit tested on the JVM.
- Preserve offline, private-article and token-safety rules. New caches must have explicit size limits and cleanup paths.
- Add or update tests for behavior changes. Visual changes should include a screenshot or a short screen recording in the pull request.
- UI copy currently uses Japanese resources in `app/src/main/res/values/strings.xml`. Keep all resource names stable when changing copy.
- Update the relevant README (`README.md`, `README.ja.md`, `README.zh.md`) and `SPEC.md` when behavior, setup or limitations change.
- Do not add a dependency without a clear need; explain its size, license and maintenance status in the pull request.

## Commits and pull requests

- Use short imperative commit subjects, optionally with a scope such as `ui(search):`, `fix(reader):` or `feat(create):`.
- Keep each pull request focused. Separate unrelated refactors from behavior changes.
- Fill in the pull request template, including the exact commands you ran and their results.
- Link related issues with `Closes #...` when applicable.
- Apply one release-note label to user-visible pull requests: `feature`, `fix`, `documentation`, `build`, `ci` or `dependencies`. The release workflow groups notes from these labels.

## Releases

Maintainers publish releases from version tags. See [docs/RELEASING.md](docs/RELEASING.md) for version bumps, signing secrets, tag creation and release verification.

## Security

Please report vulnerabilities privately through GitHub Security Advisories. See [SECURITY.md](SECURITY.md).

## Community

Participation is covered by [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md).

## License

The repository does not currently declare a license file. Do not assume redistribution rights; contact the maintainer before redistributing builds or source outside this repository.
