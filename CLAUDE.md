# Your Vitality

Offline-first Android app: workout plans with reminders, daily activity tracking, calorie goal and meal
logging with on-device food recognition from photos (Basic classifier mode and Pro on-device VLM mode).

- Build, lint and tests: `./gradlew check`. Format: `./gradlew spotlessApply`.
- Architecture: KMP + Compose Multiplatform, Android target only (docs/adr/0001). All non-platform code,
  UI included, in `shared/src/commonMain`; `androidApp/` is only the entry point.
- UI follows UDF: one `StateFlow<UiState>` per ViewModel, screen/content split, strings in
  `shared/src/commonMain/composeResources/values*/strings.xml` (English default + Spanish).
- DI with Koin (`shared/.../di`). Navigation with type-safe `@Serializable` routes.
- Main branch: `master`.
