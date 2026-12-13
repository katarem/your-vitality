# Your Vitality

Android app to plan and track workouts, get training reminders and log daily calories —
including on-device food recognition from a photo. Everything runs offline and data stays on the phone; the network
is only used to check for and download app updates.

## Features

- **Workout plans** (Plans tab): create, edit and delete weekly plans. A plan has a name, the training weekdays
  and, for each weekday, exercises in the order they were added, each with sets (1–20), reps (1–100) and either a
  weight (0.5–500 kg, "Uses weight" on) or bodyweight. You can keep several plans; exactly one is active. The first
  plan becomes active, "Set as active" switches it, the only plan cannot be deleted, and deleting the active plan
  activates the most recently saved remaining one. Plans open read-only; tap Edit to change them, Save returns to
  the plan, and Cancel or back discards the changes (a new plan opens straight in the form).
- **Today's workout** (Home): the active plan's exercises for today in your current time zone
  (e.g. "Squat 4 x 8 · 60 kg", "Push-up 3 x 15"); on other days "Rest day" and the next training weekday; before
  the first plan exists, a button that opens the new-plan form in the Plans tab.
- **Meal log** (Meals tab): log what you eat each day with a name (up to 80 characters), its calories (a whole
  number from 0 to 5000 kcal) and the meal (Breakfast, Lunch, Dinner or Snack). The day view always shows the four
  meals in that order, each with its entries in logging order and its kcal subtotal; tap an entry to edit it or
  delete it (after confirmation). A summary shows the kcal consumed, your daily target and how many kcal are left
  (or how many over); without a profile it shows the consumed kcal and a button to set up the profile. "Today" is
  the date in your current time zone; you can go back to previous days and log into them (each day uses the
  current profile's target), but not into future days.
- **Today's calories** (Home): today's consumed, target and remaining kcal (or the profile prompt) and a
  "Log meal" button that opens the entry form for today in the Meals tab.
- **Calorie target** (Profile tab): from date of birth, sex, weight, height, activity level and goal, the app
  computes the daily target as Mifflin-St Jeor BMR × activity factor (1.2 / 1.375 / 1.55 / 1.725 / 1.9)
  + goal adjustment (−500 lose / 0 maintain / +300 gain kcal). The target never goes below
  max(BMR, 1200 kcal for women / 1500 kcal for men); the screen says so when that floor applies.
- **App updates** (Profile tab): at start-up the app looks for a newer build and offers it; "Check for updates" looks
  again. Release builds follow the GitHub Releases; debug builds follow the debug prereleases CI publishes
  (one per open PR plus `master`) and list every newer one. Install downloads the APK into a system install session
  and Android asks to confirm; the first time it also asks to allow installing apps from Your Vitality.
- **Private**: the only permissions are `INTERNET` and `REQUEST_INSTALL_PACKAGES`, used by the updater alone, which
  sends nothing but anonymous requests to `api.github.com` and downloads only this repository's release assets. The
  profile is stored in a Preferences DataStore in the app private storage and workout plans and the meal log in an on-device
  Room database (`databases/your_vitality.db`), all excluded from cloud backup (device-to-device transfer is allowed).

## Tech stack

- Kotlin Multiplatform + Compose Multiplatform (Android target for now, see [ADR 0001](docs/adr/0001-android-only-target.md))
- Material 3, Navigation Compose (type-safe routes), lifecycle `ViewModel`, Koin
- Room 2.8 (Kotlin Multiplatform) with the bundled SQLite driver and KSP; DataStore Preferences
- `kotlinx-datetime` with an injected `kotlin.time.Clock` and time zone
- Tests: `kotlin-test`, `kotlinx-coroutines-test`, Turbine, Robolectric + Compose UI test
- Quality: ktlint (via Spotless), detekt, Android Lint

## Project layout

| Module | Content |
|--------|---------|
| `shared/` | KMP library with all platform-independent code, UI included (`commonMain`: `domain/`, `data/`, `ui/`, `di/`), and Android implementations of platform dependencies (`androidMain`: `androidPlatformModule`) |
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

Debug builds are signed with the committed `androidApp/debug.keystore` (standard, non-secret debug credentials), so a
debug APK from any machine or CI run updates a previous one in place and keeps its data. They install as
`com.katarem.yourvitality.debug` ("Your Vitality (debug)"), next to the released app.

Robolectric tests run against the real app with `TestYourVitalityApplication` (`androidApp/src/test`, registered in
`robolectric.properties`): it overrides the platform module with a fixed clock (2027-01-04T09:00Z), the
`Europe/Madrid` time zone, a fresh DataStore file and a fresh in-memory Room database per test. Tests build the
database with the Android framework SQLite driver, because the bundled driver's native library cannot load on the
Robolectric host JVM.

The Room schema of every database version is exported to `shared/schemas/` and committed; a schema change needs a
new version with a migration (destructive migrations are not allowed, user data must never be wiped). Version 1
holds the workout plans; version 2 adds the meal log through an automatic migration.
`YourVitalityDatabaseMigrationTest` builds a version 1 database file from the committed `1.json` and checks that
opening it with the current database keeps every plan.

## CI/CD

- **CI** (`.github/workflows/ci.yml`, every PR to `master`): validates the PR title (Conventional Commits),
  runs `./gradlew check` and uploads the debug APK as a workflow artifact. For PRs from this repository it also
  publishes that APK as the prerelease `debug-pr-<n>` (replaced on every push, deleted when the PR closes by
  `debug-builds-cleanup.yml`), which debug builds of the app install from. Debug APKs get
  `versionCode` = minutes since the epoch (`-PciVersionCode`), so each one installs over the previous one.
- **Release** (`.github/workflows/release.yml`, every merge to `master`): semantic-release computes the
  next SemVer version from Conventional Commits, updates `CHANGELOG.md`, tags `vX.Y.Z` and creates the
  GitHub Release. A separate Gradle step (the only one that sees the signing secrets) then builds the
  signed APK (`-PreleaseVersion=X.Y.Z` → `versionName`, `versionCode = major*1000000 + minor*1000 + patch`)
  and attaches `your-vitality-X.Y.Z.apk` to the release. Merges with only non-releasable commits
  (`chore`, `docs`, `ci`…) build but publish nothing. Every merge also publishes the `master` debug build as the
  prerelease `debug-master`.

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
