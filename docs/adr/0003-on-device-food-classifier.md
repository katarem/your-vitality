# ADR 0003: On-device food classifier with LiteRT and Google's AIY food model

- Status: accepted
- Date: 2026-12-14

## Context

Logging a meal means typing its name and guessing its calories. The app should offer to fill the entry from a photo
of the dish, with no account, no network and no photo leaving the phone (the README's privacy promise: the network is
only used for app updates). The approved stack has no machine-learning runtime, so recognising a photo needs a new
dependency and a model. This is the "Basic" recognition mode; a "Pro" mode with an on-device vision-language model
that the app downloads itself is a later decision.

## Requirements

- Runs fully offline on Android 8 (API 26) and later, on ARM phones and x86_64 emulators.
- Recognises dishes, not just "food": a name the user would log, for many cuisines.
- Adds no permission (no camera, storage, network state, wake lock or foreground service).
- Native code aligned to 16 KB pages (required on Android 15+ devices with 16 KB pages).
- An open licence that allows shipping the model inside the APK.

## Options considered

### Option 1: ML Kit image labeling (bundled base model)

- Pros: Google-maintained, small, no model file to manage.
- Cons: about 400 generic labels, only a few dozen of them food ("Food", "Bread", "Cake"…); it cannot name a dish.

### Option 2: LiteRT 2.x (`com.google.ai.edge.litert:litert:2.4.2`) with the AIY food model

- Pros: current line of Google's runtime, same `Interpreter` API.
- Cons: brings NPU and Play model delivery components that merge `FOREGROUND_SERVICE`,
  `FOREGROUND_SERVICE_DATA_SYNC`, `WAKE_LOCK` and `ACCESS_NETWORK_STATE` into the app manifest, plus Guava.

### Option 3: LiteRT 1.4.2 (`com.google.ai.edge.litert:litert:1.4.2`) with the AIY food model

- Pros: just the interpreter (no transitive dependencies, no manifest entries), 16 KB-aligned natives for all four
  ABIs, Apache-2.0. Google's AIY "vision classifier food V1" (MobileNet V1, Apache-2.0) names 1978 dishes from
  around the world (2024 classes: a background class and 45 classes without a name); its labels ship inside the model.
- Cons: the model is 21 MB and the natives about 20 MB (debug APK 22.2 MB → 70.0 MB); the model only names the dish,
  so calories need a separate table; it knows prepared dishes better than single ingredients (no "pizza", "apple" or
  "steak" class).

## Decision

Option 3. The model (`aiy_food_v1.tflite`, from Kaggle `google/aiy/tfLite/vision-classifier-food-v1/1`, SHA-256
`03dd6d9129501f97be00775d9e17b5d9ad13be730149352adb8f4ca953b7a650`) is committed as a Compose resource file, packaged
uncompressed and memory-mapped from the APK assets. `files/food/dishes.tsv` maps each named class to an approximate
kcal per typical serving and its English and Spanish name; the values are estimates written for this app (not from a
nutrition database), shown to the user as approximate and always editable. The photo comes from the system photo
picker or the camera app (through a FileProvider URI in the app cache), so the app needs no permission; a photo taken
for recognition is deleted once read.

## Consequences

- Positive: recognition works offline and adds no permission, and the
  `FoodImageClassifier`/`FoodRecognizer` interfaces leave room for the Pro mode.
- Negative: the APK grows by about 41 MB; calorie values are rough per-serving estimates; the model cannot run on the
  Robolectric host JVM, so app tests replace only the classifier (decoding, cropping, scaling, the catalog and the UI
  are tested for real) and the model itself is checked with Python LiteRT.
- Follow-up: the Pro mode (on-device VLM downloaded by the app, portion-aware estimates); more languages are a new
  column in `dishes.tsv`; per-ABI splits or an App Bundle would cut the download size if the app moves to Google Play.
