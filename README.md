# Your Vitality

Android app to plan and track workouts, get training reminders and log daily calories —
including on-device food recognition from a photo. Everything runs offline; data stays on the phone.

## Tech stack

- Kotlin Multiplatform + Compose Multiplatform (Android target for now, see [ADR 0001](docs/adr/0001-android-only-target.md))
- Material 3, Navigation Compose (type-safe routes), lifecycle `ViewModel`, Koin
- Tests: `kotlin-test`, `kotlinx-coroutines-test`, Turbine, Robolectric + Compose UI test
- Quality: ktlint (via Spotless), detekt, Android Lint

## Project layout

| Module | Content |
|--------|---------|
| `shared/` | KMP library with all platform-independent code, UI included (`commonMain`) |
| `androidApp/` | Android application entry point (`Application`, `MainActivity`) |

## Requirements

- JDK 21
- Android SDK with platform `android-37.2` (set `sdk.dir` in `local.properties` or `ANDROID_HOME`)

## Build and test

```bash
./gradlew check                    # formatting, detekt, lint and all tests
./gradlew spotlessApply            # auto-format
./gradlew :androidApp:assembleDebug  # debug APK in androidApp/build/outputs/apk/debug/
./gradlew :androidApp:installDebug   # install on a connected device or emulator
```

## CI/CD

- **CI** (`.github/workflows/ci.yml`, every PR to `master`): validates the PR title (Conventional Commits),
  runs `./gradlew check` and uploads the debug APK as a workflow artifact.
- **Release** (`.github/workflows/release.yml`, every merge to `master`): semantic-release computes the
  next SemVer version from Conventional Commits, updates `CHANGELOG.md`, tags `vX.Y.Z` and creates the
  GitHub Release. A separate Gradle step (the only one that sees the signing secrets) then builds the
  signed APK (`-PreleaseVersion=X.Y.Z` → `versionName`, `versionCode = major*1000000 + minor*1000 + patch`)
  and attaches `your-vitality-X.Y.Z.apk` to the release. Merges with only non-releasable commits
  (`chore`, `docs`, `ci`…) build but publish nothing.

### Required repository secrets

| Secret | Content |
|--------|---------|
| `RELEASE_TOKEN` | Fine-grained PAT (or GitHub App token) with `contents`, `issues` and `pull-requests` write access, allowed to push `CHANGELOG.md` to `master` |
| `ANDROID_KEYSTORE_BASE64` | Release keystore, base64-encoded (`base64 -w0 release.jks`) |
| `ANDROID_KEYSTORE_PASSWORD` | Keystore password |
| `ANDROID_KEY_ALIAS` | Key alias |
| `ANDROID_KEY_PASSWORD` | Key password |

Create the keystore once and keep it safe — every update must be signed with the same key:

```bash
keytool -genkeypair -v -keystore release.jks -alias your-vitality -keyalg RSA -keysize 4096 -validity 10000
```
