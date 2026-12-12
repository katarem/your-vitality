# ADR 0001: Ship the Android target only (for now)

- Status: accepted
- Date: 2026-12-12

## Context

The approved mobile stack is Kotlin Multiplatform + Compose Multiplatform targeting Android and iOS.
The product owner asked for an Android app; there is no iOS requirement yet, and some planned features
(on-device vision-language model, exact alarms) are Android-specific.

## Decision

Keep the KMP + Compose Multiplatform structure (all platform-independent code, UI included, lives in
`shared/src/commonMain`) but declare only the Android target. Platform-specific pieces go behind
interfaces in `commonMain` with Android implementations.

## Consequences

- CI only needs Linux runners; no Xcode project to maintain.
- Adding iOS later means declaring the iOS targets, an `iosApp/` entry point and iOS implementations of the
  platform interfaces; shared code does not need to move.
