# Your Vitality

Android app to plan and track workouts, get training reminders and log daily calories —
including on-device food recognition from a photo. Everything runs offline and data stays on the phone; the network
is only used to check for and download app updates and, if you accept it, the optional Pro food model.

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
- **Workout progress** (Home): on a training day "Mark as done" records today's workout as completed (in your current
  time zone) and "Undo" takes it back; past days cannot be marked. "Current streak: N days" counts the consecutive
  completed training days of the active plan going back from today: rest days neither count nor break it, today does
  not break it while it is still pending, and a missed training day resets it to 0. "This week" shows the active
  plan's training days from Monday to Sunday, each done, missed or pending, and how many are done. A completion is a
  date only, so switching the active plan judges the streak and the week against the new plan's training days. Both
  are hidden until the first plan exists.
- **Meal log** (Meals tab): log what you eat each day with a name (up to 80 characters), its calories (a whole
  number from 0 to 5000 kcal) and the meal (Breakfast, Lunch, Dinner or Snack). The day view always shows the four
  meals in that order, each with its entries in logging order and its kcal subtotal; tap an entry to edit it or
  delete it (after confirmation). A summary shows the kcal consumed, your daily target and how many kcal are left
  (or how many over); without a profile it shows the consumed kcal and a button to set up the profile. "Today" is
  the date in your current time zone; you can go back to previous days and log into them (each day uses the
  current profile's target), but not into future days.
- **Food recognition from a photo** (new meal entry, "Fill in from a photo"): take a photo with the camera app or
  choose one with the system photo picker, and the app recognises the food on the phone with two models: Google's AIY
  food classifier (1978 dishes from many cuisines, see [ADR 0003](docs/adr/0003-on-device-food-classifier.md)) and
  EfficientNet-Lite2 for coffee, fruit, pizza and other everyday foods the first one lacks (see
  [ADR 0004](docs/adr/0004-second-model-for-everyday-foods.md)). It offers up to three matches from each model, most
  likely first (at least 10% confidence for dishes and 15% for everyday foods), each with its name in the app language
  (English or Spanish), an approximate kcal for a typical serving and the match percentage; tapping one fills the name
  and calories, which stay editable, and keeps the chosen meal. A coffee is offered as coffee with milk, black coffee
  and cortado, because the model cannot tell them apart. If no food is likely enough or the photo cannot be read, a
  message says so and the form is left as it was. The photo is cropped to its centered square and scaled to the input
  of each model; from Android 9 it is also turned upright as its EXIF data says.
- **Food search** (new meal entry, "Search the food list"): find any food the app knows, with or without a photo, by its
  name in the app language, ignoring case and accents; tapping one fills the name and calories. If it is not in the
  list, "Fill it in by hand" goes back to the form with the typed text as the name. The list is the 1978 dishes
  (`shared/src/commonMain/composeResources/files/food/dishes.tsv`) plus 224 everyday foods and drinks
  (`everyday_foods.tsv`); their calories are estimates written for this app, not from a nutrition database. Recognition
  and search are offered for new entries only.
- **Pro food mode** (new meal entry, photo section, "Pro"): a larger vision-language model (Gemma 4 E2B, about 2.5 GB,
  see [ADR 0005](docs/adr/0005-on-device-vision-model-pro-mode.md)) names drinks and foods in the photo and estimates
  the portion, so the calories are for a small, typical or large serving. It is not included in the app: choosing Pro
  asks first and says where the model comes from (huggingface.co); it is downloaded only if you accept, checked against
  its SHA-256, kept in the app's private storage and removed when you uninstall the app or choose "Remove Pro model".
  Until it is downloaded, or if the download fails, the form uses the basic mode.
- **Today's calories** (Home): today's consumed, target and remaining kcal (or the profile prompt) and a
  "Log meal" button that opens the entry form for today in the Meals tab.
- **Calorie target** (Profile tab): from date of birth, sex, weight, height, activity level and goal, the app
  computes the daily target as Mifflin-St Jeor BMR × activity factor (1.2 / 1.375 / 1.55 / 1.725 / 1.9)
  + goal adjustment (−500 lose / 0 maintain / +300 gain kcal). The target never goes below
  max(BMR, 1200 kcal for women / 1500 kcal for men); the screen says so when that floor applies.
- **Step counting and measured activity** (Profile tab, "Activity tracking"): turn on "Count my steps" (off by
  default) and set a daily step goal (a whole number from 1000 to 50000, 8000 by default). Steps come from the phone's
  hardware step counter, which keeps counting with the app closed; turning it on asks for the physical activity
  permission on Android 10 and later, and if it is denied counting stays off and the card links to the system
  settings. Phones without a step counter show a message and the switch is disabled. Home shows "Today's steps" as
  "N / goal steps" with a progress bar, or a link to Profile when the permission was revoked.
  The counter only reports the steps since the phone booted, so the app stores the difference between readings and
  credits it to the day of the later reading. Readings are taken live while the app is open, by an inexact daily
  alarm at 23:50 and after a reboot, a clock or time zone change and an app update. The alarm may arrive after
  midnight (up to an hour late from Android 12, more on older versions), so its reading is credited to the day it was
  due. The first reading after turning counting on, or after it was blocked (permission revoked), is only a baseline,
  so steps taken while it was off or blocked are not counted; steps between the last reading and a reboot are lost.
  Android may hold back step counter values from an app in the background, so a reading after a system event may
  find none; the next reading then carries those steps.
  While counting is active (on, permission given, step counter present) the daily calorie target uses measured
  activity instead of the activity level: **Mifflin-St Jeor BMR × 1.2 (sedentary) + goal adjustment**, with the
  same safety floor, **+ the net kcal burned that day**:
  - walking: steps × stride × weight × 0.5 kcal per kg and km, stride = height × 0.415 (men) / 0.413 (women);
  - strength training, on days the workout is marked as done: (MET 3.5 − 1) × weight × hours, at 2 minutes per set
    of the active plan's training day for that weekday (completions are dates only, as for the streak).

  Home's calorie card and the Meals day summary show the breakdown ("Base 1542 + activity 204 kcal · 10000 steps")
  for every day, with that day's stored steps; the Profile shows the base target and says the activity level is not
  used. With counting off, the target is computed exactly as before.
- **Workout reminders** (Profile tab): turn on "Remind me on training days" and pick the time (one time for every
  training day). Reminders are off until you turn them on, and the time starts at 18:00. On each training weekday of
  the active plan a notification says "Time to train: <plan>" and how many exercises today has; tapping it opens
  Home. Whether to remind is decided at that moment, so switching the active plan or its days needs nothing else.
  The alarm is inexact (Android may deliver it a few minutes late to save battery, see
  [ADR 0002](docs/adr/0002-inexact-workout-reminder-alarms.md)) and is set again after a reboot, a clock or time zone
  change and an app update; a reminder missed while the phone was off is shown once when it starts again later the
  same day. On Android 13 and later turning reminders on asks for the notifications permission; if notifications are
  blocked, reminders stay off and the card links to the system settings.
- **App updates** (Profile tab): at start-up the app looks for a newer build and offers it; "Check for updates" looks
  again. Release builds follow the GitHub Releases; debug builds follow the debug prereleases CI publishes
  (one per open PR plus `master`) and list every newer one. Install downloads the APK into a system install session
  and Android asks to confirm; the first time it also asks to allow installing apps from Your Vitality.
- **Private**: the only permissions are `INTERNET` and `REQUEST_INSTALL_PACKAGES`, used by the updater alone, which
  sends nothing but anonymous requests to `api.github.com` and downloads only this repository's release assets,
  `POST_NOTIFICATIONS` and `RECEIVE_BOOT_COMPLETED`, used by the workout reminders (no exact-alarm permission) and,
  for the boot event, by step counting, and `ACTIVITY_RECOGNITION`, used by step counting alone to read the step
  counter. The profile, the reminder settings and the step tracking settings are stored in Preferences DataStores in
  the app private storage (`user_profile.preferences_pb`, `reminder_settings.preferences_pb`,
  `step_tracking.preferences_pb`) and workout plans, their completions, the meal log and the daily steps in an
  on-device Room database (`databases/your_vitality.db`), all excluded from cloud backup (device-to-device transfer is
  allowed). The Pro food model is downloaded over HTTPS from `huggingface.co` only after you accept, with no account and
  no token, and the request carries no data from the app (as any download, it reveals the phone's IP address to the server). Basic food recognition needs no permission and no network:
  the system photo picker and camera app hand the app
  a single photo, the models run on the phone, and a photo taken for recognition is saved to the app cache
  (`cache/food_photos/`, shared with the camera app through a non-exported FileProvider) and deleted once read;
  photos are never stored.

## Tech stack

- Kotlin Multiplatform + Compose Multiplatform (Android target for now, see [ADR 0001](docs/adr/0001-android-only-target.md))
- Material 3, Navigation Compose (type-safe routes), lifecycle `ViewModel`, Koin
- Room 2.8 (Kotlin Multiplatform) with the bundled SQLite driver and KSP; DataStore Preferences
- LiteRT 1.4 (on-device food classifiers, Android only; see [ADR 0003](docs/adr/0003-on-device-food-classifier.md) and
  [ADR 0004](docs/adr/0004-second-model-for-everyday-foods.md))
- `kotlinx-datetime` with an injected `kotlin.time.Clock` and time zone
- Tests: `kotlin-test`, `kotlinx-coroutines-test`, Turbine, Robolectric + Compose UI test
- Quality: ktlint (via Spotless), detekt, Android Lint

## Project layout

| Module | Content |
|--------|---------|
| `shared/` | KMP library with all platform-independent code, UI included (`commonMain`: `domain/`, `data/`, `ui/`, `di/`), and Android implementations of platform dependencies (`androidMain`: `androidPlatformModule`) |
| `androidApp/` | Android application entry point (`Application`, `MainActivity`) |

## Requirements

- JDK 25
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
`Europe/Madrid` time zone (tests may move both, e.g. to fire a reminder), fresh DataStore files and a fresh in-memory
Room database per test, and replaces the LiteRT food models, whose native library cannot load on the host JVM, with
fakes that return the probabilities a test sets (photos are still decoded, cropped and scaled for real, with native
graphics). Step counting tests add a step counter to Robolectric's sensor manager and send its values.
Tests build the database with the Android framework SQLite driver, because the bundled driver's native library cannot
load on the Robolectric host JVM.

The Room schema of every database version is exported to `shared/schemas/` and committed; a schema change needs a
new version with a migration (destructive migrations are not allowed, user data must never be wiped). Version 1
holds the workout plans; version 2 adds the meal log, version 3 the workout completions and version 4 the daily steps
(`daily_steps` and the last step counter reading, `step_counter_readings`), all through automatic migrations.
`YourVitalityDatabaseMigrationTest` builds version 1, 2 and 3 database files from the committed `1.json`, `2.json`
and `3.json` and checks that opening them with the current database keeps every plan, meal and completion.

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
