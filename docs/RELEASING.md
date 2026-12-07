# Releasing KnowledgeApp

Releases are built by `.github/workflows/android-release.yml` when a version tag is pushed, or manually from the Actions tab.

## 1. Prepare the version

Update both values in `app/build.gradle.kts`:

```kotlin
versionCode = 3
versionName = "2.1.0"
```

- `versionCode` must increase for every published APK.
- `versionName` must match the tag without the leading `v` (`v2.1.0` → `2.1.0`).
- Keep the account drawer footer version current automatically through `BuildConfig.VERSION_NAME`.

Run the local checks before tagging:

```bash
./scripts/verify.sh
```

## 2. Configure signing secrets

Create a release keystore once and keep it backed up outside the repository:

```bash
keytool -genkeypair -v \
  -keystore release.keystore \
  -alias knowledge \
  -keyalg RSA \
  -keysize 4096 \
  -validity 10000
```

Encode it and add the four repository secrets under **Settings → Secrets and variables → Actions**:

```bash
base64 -w0 release.keystore > release.keystore.b64
gh secret set RELEASE_KEYSTORE_BASE64 < release.keystore.b64
gh secret set RELEASE_KEYSTORE_PASSWORD
gh secret set RELEASE_KEY_ALIAS
gh secret set RELEASE_KEY_PASSWORD
```

On Windows PowerShell:

```powershell
[Convert]::ToBase64String([IO.File]::ReadAllBytes("release.keystore")) | Set-Content release.keystore.b64
Get-Content release.keystore.b64 | gh secret set RELEASE_KEYSTORE_BASE64
gh secret set RELEASE_KEYSTORE_PASSWORD
gh secret set RELEASE_KEY_ALIAS
gh secret set RELEASE_KEY_PASSWORD
```

Required secrets:

| Secret | Meaning |
| --- | --- |
| `RELEASE_KEYSTORE_BASE64` | Base64-encoded release keystore |
| `RELEASE_KEYSTORE_PASSWORD` | Keystore password |
| `RELEASE_KEY_ALIAS` | Key alias, for example `knowledge` |
| `RELEASE_KEY_PASSWORD` | Key password |

The Gradle release signing config reads these values from the environment only on the release runner. Without them, `assembleRelease` produces an unsigned APK and the release workflow fails before publishing.

Do not commit `release.keystore`, encoded keystore files or passwords. Delete local encoded copies after configuring the secrets.

## 3. Tag and publish

```bash
git switch main
git pull --ff-only
git tag -a v2.1.0 -m "Knowledge v2.1.0"
git push origin v2.1.0
```

The release workflow runs unit tests, builds and signs `app-release.apk`, verifies the signature with `apksigner`, uploads:

- `Knowledge-v2.1.0.apk`
- `Knowledge-v2.1.0.apk.sha256`

and creates a GitHub Release with automatically generated notes.

To retry a failed release, use **Actions → Android Release → Run workflow** and enter the existing tag.

## 4. Release notes

`.github/release.yml` groups pull requests by labels:

- `feature` / `enhancement`
- `bug` / `fix`
- `documentation` / `docs`
- `build` / `ci` / `github-actions`
- `dependencies`
- all remaining changes

Apply a label before merging a user-visible pull request. Add `skip-changelog` for changes that should not appear in release notes.

For a manual release note outline:

```markdown
## Highlights

-

## Fixes

-

## Upgrade notes

- Minimum Android version:
- Token/session changes:
- Offline cache changes:

## Verification

- Unit tests:
- Device tests:
- Artifact SHA-256:
```

## 5. Verify the release

- Download the APK from the GitHub Release and verify the checksum:

  ```bash
  sha256sum -c Knowledge-v2.1.0.apk.sha256
  ```

- Install on a clean Android 15+ device or emulator:

  ```bash
  adb install -r Knowledge-v2.1.0.apk
  ```

- Smoke-test login, feed, search, article detail, offline save, drawer and settings.
- Confirm the version shown in the account drawer footer matches the tag.
- Never delete the signing key after publishing; future updates must use the same key or Android will reject them.
