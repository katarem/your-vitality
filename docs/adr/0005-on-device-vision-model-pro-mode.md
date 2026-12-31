# ADR 0005: An on-device vision-language model for the Pro food mode

- Status: accepted
- Date: 2026-12-31

## Context

The Basic mode (ADR 0003, ADR 0004) names dishes and everyday foods from fixed model classes. It cannot tell a
cortado from a black coffee, cannot read a plate with several foods, and cannot estimate how much was eaten. The
Pro mode is the planned follow-up: an on-device vision-language model (VLM) that the app downloads itself, so the
model is not bundled in the APK.

This conflicts with the README's privacy promise, which says the network is only used for app updates. A model
download is a new use of the network, so the decision needs the user's explicit acceptance before any code is written.

## Requirements

- Runs offline once the model is downloaded; the photo never leaves the phone.
- Works on Android 8 (API 26) and later, ARM phones, with 16 KB-aligned native libraries (as in ADR 0003).
- Open or permissive model licence that allows the app to download and run it. The licence must be stated in the app.
- The download is explicit (the user taps to install the Pro mode) and can be removed from the app.
- Adds at most one runtime dependency, justified against the existing LiteRT interpreter (ADR 0003).

## Options considered

### Option 1: LiteRT-LM with Gemma 3n E2B (`.litertlm`, image input)

- Pros: Google's recommended runtime for LLMs on Android (the MediaPipe LLM Inference API is in maintenance-only
  mode); Gemma 3n accepts image input; the model is published in LiteRT-LM format.
- Cons: the Gemma licence is a custom Google licence, not Apache-2.0; the download size is not confirmed; the runtime
  is optimised for high-end phones; it is a new dependency with its own transitive dependencies to check, as ADR 0003
  did for the LiteRT 2.x line.

### Option 2: LiteRT-LM with Gemma 4 E2B

- Pros: newer generation.
- Cons: about 2.58 GB according to the LiteRT-LM overview, which is too large for a typical phone download.

### Option 3: MediaPipe LLM Inference API (`tasks-genai`)

- Pros: already documented with Gemma 3n image input.
- Cons: maintenance-only; Google recommends migrating to LiteRT-LM.

## Decision

The model is `gemma-4-E2B-it.litertlm` from `litert-community/gemma-4-E2B-it-litert-lm` (Apache-2.0, not gated), run
with LiteRT-LM. It is not bundled in the APK. The app shows a dialog that says the Pro model comes from an external
site and must be downloaded; the download starts only if the user accepts. The network is used for that download, and
the README's privacy promise is updated to say so. No token is shipped in the app.

Rejected alternative: Gemma 3n E2B. Findings that led there:

- Gemma 3n E2B `.litertlm` files are 3.0–3.7 GB depending on the variant, and the LiteRT-LM docs list 6 GB of RAM as
  the minimum. That is heavy for a phone download.
- The official repository (`google/gemma-3n-E2B-it-litert-lm`) is gated: it needs a Hugging Face token and accepting
  the Gemma licence. The app cannot download it anonymously, and a token must not be shipped in the app.
- The Gemma licence is custom, not Apache-2.0.

So Gemma 3n is blocked unless the user accepts a token-based download or a mirror with unclear licence terms.

Chosen instead: `litert-community/gemma-4-E2B-it-litert-lm` (`gemma-4-E2B-it.litertlm`, 2,481,831,936 bytes,
SHA-256 `3bbd6af6e175fec302cf1a0ebbbf13a0dd15a446215e20abec980042d9f27415`). Checked on 2026-12-31 through the public
Hugging Face API: not gated, no login, licence Apache-2.0, and its model card lists text, image and audio inputs. The
image encoder is loaded on demand, which helps the RAM budget. The app can download it anonymously, so no token is
shipped.

Storage: the file lives in the app's private storage, so it is removed when the app is uninstalled. It must also be
excluded from Android auto-backup, or about 2.5 GB would be copied to the cloud backup.

Verified on 2026-12-31 with the merged debug manifest (`processDebugMainManifest`) before and after adding
`com.google.ai.edge.litertlm:litertlm-android:0.21.0`:

- No `android.permission.*` is added; the permission list is the same as before.
- No component (service, receiver, provider) is added.
- The new `android.hardware.npu` feature and the vendor native libraries are all `android:required="false"`; none is
  required, so Play does not filter the app out of any device.
- The artefact pulls LiteRT 2.5.0 transitively. Its manifest declares no permissions.
- The LiteRT-LM 0.21.0 classes are compiled for Java 25 (class file version 69). On JDK 21 the Robolectric suites fail
  with `UnsupportedClassVersionError`, so the project JDK moves to 25 (`.java-version`, README). Version 0.19.1 is
  Java 21 but was not verified against this API or the Gemma 4 model, so it was not used.

Backup: `android:allowBackup="false"` already keeps the model (and all app data) out of cloud backup and device
transfer, so no backup rule is needed for it.

Still to do before the app can download the model: the download source and its SHA-256 are fixed in code, and the
README wording is updated with the download.

## Consequences

- Positive: portion-aware and drink-aware estimates, offline after the one-time download.
- Negative: a network download breaks the current privacy promise unless the README and the consent screen say so; a
  large file on disk; a licence that is not Apache-2.0.
- Measured with the Python LiteRT-LM API 0.21.0 on the same model file (SHA-256 checked), on 8 coffee photos and 3
  other foods from Wikimedia Commons, with the prompt in `ProFoodAnswer`: 7 of the 8 coffees were named as a coffee
  (coffee with milk, latte, cappuccino or coffee); the other foods were named too. About 2 s per photo on a Mac CPU.
  The prompt asks for the common names of the food list, because free names such as "Coffee drink" are not in it.
- Known limits: the model names what it sees, so a photo can still get the wrong food; the portion is one of three
  sizes (×0.75, ×1, ×1.5 of the serving), not a weight; the engine stays loaded until the app is closed, so the
  memory of a deleted model is released only then.
