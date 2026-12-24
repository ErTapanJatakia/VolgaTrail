# VolgaTrail — Release-Candidate Readiness Report

Updated at the end of **Prompt 8 (Application Identity, Build Reproducibility and Responsive Defect Remediation)**.
Every item carries an explicit status: `PASS`, `FAIL`, `NOT TESTED`, or `BLOCKED`.

> No physical device or Android Emulator/ADB is available in this build environment.
> Nothing in this report claims physical-device execution, CI execution under Gradle 8.9 / JDK 17, or formal WCAG certification.

---

## Summary Table

| Area | Status | Notes |
| --- | --- | --- |
| Application identity & version | `PASS` | Restored `applicationId = "com.volgatrail.app"` matching `namespace = "com.volgatrail.app"` and `README.md`; `versionName = "1.0.0"`, `versionCode = 1`, `minSdk = 24`, `targetSdk = 35`, `compileSdk = 35` |
| APK & merged manifest metadata | `PASS` | `apkanalyzer manifest application-id` on `app-debug.apk` confirms `com.volgatrail.app`; merged `debug` and `release` manifests confirm `package="com.volgatrail.app"` and `android:allowBackup="false"` |
| Build toolchain reproducibility | `PASS` (local Gradle 9.3.1 / JDK 21) / `NOT TESTED` (CI Gradle 8.9 / JDK 17) | Wrapper & CI workflows (`.github/workflows/android-ci.yml`, `android-release.yml`) preserved; AGP `8.7.3`, Kotlin `2.0.21`, and Java 17 target compatibility preserved; local container provides only JDK 21 + Gradle 9.3.1 |
| Offline-only security boundary | `PASS` | Zero `<uses-permission>` tags in `AndroidManifest.xml`, `android:allowBackup="false"`, only AndroidX `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` in merged APK, zero network/cloud/auth/analytics/ad/billing dependencies (`OFFLINE_CLEAN`) |
| Small-screen `Snackbar` overlap (`320dp × 470dp`) | `PASS` | Dynamic `snackbarBottomClearance` in `VolgaTrailApp` clears active `Snackbar` height without hiding buttons, breaking `VolgaTrailBottomBar`, duplicating insets, or shrinking touch targets; verified by `ResponsiveLayoutRegressionTest` |
| `TripEditorDialog` & dialog measurement (`411dp × 915dp`) | `PASS` | All dialogs switched to `DialogProperties(usePlatformDefaultWidth = false)` with `padding(horizontal = 24.dp, vertical = 16.dp).widthIn(max = 560.dp).fillMaxWidth()`, eliminating the `DialogLayout` / `ViewRootImpl` remeasure oscillation loop; verified by `ResponsiveLayoutRegressionTest` |
| Backend SQLite & migrations | `PASS` | Schema v3, 11 tables, foreign keys enabled, legacy migration preserved, `LocalTripStore` verified via 40 unit/Robolectric tests |
| UI integration (Compose + ViewModel) | `PASS` | End-to-end Compose UI acceptance suite exercises Dashboard, Trips CRUD, Trip Detail, Itinerary, Segments, Accommodations, Contacts, Budget, filtered Expenses, Packing, Theme/Language toggle, and Integrity check against real SQLite |
| Backup, restore & encryption | `PASS` (automated) / `NOT TESTED` (system SAF UI) | Plain and AES-GCM encrypted export/import, wrong-passphrase handling (`AEADBadTagException`), buffer zeroing, and failing-URI recovery tested in Robolectric; real Android SAF picker UI requires a physical device |
| Automated unit & Robolectric tests (Debug) | `PASS` | **147 / 147** passed, 0 failed, 0 skipped, 0 errors across **11** test classes; zero `CloseGuard` warnings |
| Automated unit & Robolectric tests (Release) | `PASS` | **147 / 147** passed, 0 failed, 0 skipped, 0 errors across **11** test classes; zero `CloseGuard` warnings |
| Accessibility (internal checks) | `PASS` (automated) / `NOT TESTED` (TalkBack) | 12 color-contrast pairs × 10 themes × light/dark (**240 assertions** >= 4.5:1), heading/role/stateDescription/liveRegion semantics, `>= 48.dp` touch targets. **Not** formal WCAG certification |
| `:app:assembleDebug` | `PASS` | Built cleanly (`BUILD SUCCESSFUL`) |
| `:app:assembleRelease` | `BLOCKED` | `:app:compileReleaseKotlin`, `:app:mergeDexRelease`, `:app:optimizeReleaseResources`, and `:app:lintVitalAnalyzeRelease` succeed; fails **solely** at `:app:packageRelease` (`SigningConfig "release" is missing required property "storeFile"`) |
| GitHub Actions CI run | `NOT TESTED` | Workflows inspected on disk only; not executed in this environment |
| Physical-device / emulator acceptance | `NOT TESTED` | Must be completed on real hardware prior to store release |

---

## Application Identity & Upgrade Implications

- **Confirmed Application ID**: `com.volgatrail.app` (`app/build.gradle.kts`, verified via `apkanalyzer` on `app-debug.apk`, `output-metadata.json`, and both merged `debug`/`release` manifests).
- **Confirmed Namespace**: `com.volgatrail.app` (`app/build.gradle.kts`, matching all Kotlin source packages).
- **Generated `BuildConfig`**: Not generated (`buildFeatures.buildConfig` is disabled by default in AGP 8.7.3 with only `compose = true` enabled).
- **Root Cause of Prior Mismatch**: The imported AI Studio workspace previously set `applicationId = "com.aistudio.volgatrail.vtra"` in `app/build.gradle.kts` while `namespace`, Kotlin packages, `README.md`, and `.github/workflows/*` remained `com.volgatrail.app`. No product flavors, `applicationIdSuffix`, or manifest placeholders existed.
- **Installation & Upgrade Implications**:
  - Restoring `applicationId = "com.volgatrail.app"` aligns the APK package identity with the VolgaTrail repository specification (`README.md`) and future RuStore/Play Store release signing identity.
  - Android treats `com.aistudio.volgatrail.vtra` and `com.volgatrail.app` as **two distinct applications**. Devices with an earlier `com.aistudio.volgatrail.vtra` build installed will install `com.volgatrail.app` side-by-side rather than upgrading in place, and SQLite/SharedPreferences data inside `com.aistudio.volgatrail.vtra`'s private sandbox will not automatically migrate unless users export a backup (`.vtb1` or `.json`) and import it into `com.volgatrail.app`.

---

## Build Toolchain & CI Compatibility

- **Project Plugins & SDK**: AGP `8.7.3`, Kotlin `2.0.21`, Compose compiler plugin `2.0.21`, Compose BOM `2024.12.01`, `compileSdk = 35`, `targetSdk = 35`, `minSdk = 24`, Java/Kotlin JVM target `17`, release `isMinifyEnabled = false`.
- **CI Workflows (`.github/workflows/android-ci.yml` & `android-release.yml`)**: Both pin **Temurin JDK 17**, **Gradle 8.9** (invoked as `gradle test`, `gradle assembleDebug`, `gradle assembleRelease`), `platforms;android-35`, and `build-tools;35.0.0`.
- **Local Container Environment**: Provides **Temurin JDK 21 (`21.0.13.1`)** and **Gradle 9.3.1** (`gradle-wrapper.properties` also points to `gradle-9.3.1-bin.zip`). Neither JDK 17 nor Gradle 8.9 is installed locally, so native execution under Gradle `8.9` / JDK `17` remains `NOT TESTED` until the GitHub Actions CI workflow runs.
- **Compatibility Assessment**: `app/build.gradle.kts`, `build.gradle.kts`, and `settings.gradle.kts` use standard Gradle/AGP 8.7.3 APIs compatible with Gradle 8.9 + JDK 17 (a deprecation warning for `kotlinOptions` appears under Kotlin 2.0.21/Gradle 9.3.1 but does not break Gradle 8.9 or 9.3.1 builds). Both the wrapper and CI workflow configurations were preserved.

---

## Responsive Layout Defect Remediation

1. **Small-screen `Snackbar` overlap (`w320dp-h470dp`)**:
   - *Cause*: `Scaffold`'s `innerPadding` accounts for `topBar` and `bottomBar` but not transient `snackbarHost` overlays, causing `performScrollTo()` and bottom-most controls in `VolgaTrailApp` (`budget_open_expenses_button`, `verify_integrity_button`) to sit underneath an active `Snackbar`.
   - *Fix*: `VolgaTrailApp` measures `content` container bottom and active `Snackbar` top coordinates via `onGloballyPositioned` and adds exact `snackbarBottomClearance` (`overlap + 8.dp`) to `contentBlock`'s bottom padding while `currentSnackbarData != null`. Zero extra window insets, `VolgaTrailBottomBar` unaffected, `Snackbar` remains in `Scaffold.snackbarHost`, touch targets remain `>= 48.dp`.
   - *Regression evidence*: `ResponsiveLayoutRegressionTest.shortViewportSnackbarDoesNotOverlapBottomButtonsOrBreakBottomBar` (runs at `w320dp-h470dp-port-mdpi`), plus removal of `mainClock.advanceTimeBy(5000L)` workarounds from `ComposeUiAcceptanceTest`.
2. **`TripEditorDialog` & input dialog measurement loop (`w411dp-h915dp`)**:
   - *Cause*: Material 3 `AlertDialog` defaults to `DialogProperties(usePlatformDefaultWidth = true)`, causing Compose's `DialogLayout` (`WRAP_CONTENT` width) and `ViewRootImpl.measureHierarchy()` to oscillate via `NodeCoordinator.onMeasureResultChanged` -> `GraphicsLayerOwnerLayer.triggerRepaint` -> `ViewGroup.onDescendantInvalidated` when measuring scrollable `OutlinedTextField` content at `411dp × 915dp`.
   - *Fix*: Applied `DialogProperties(usePlatformDefaultWidth = false)` with `Modifier.padding(horizontal = 24.dp, vertical = 16.dp).widthIn(max = 560.dp).fillMaxWidth()` across `VolgaTrailDialogs.kt`, `TripModuleDialogs.kt`, and `BackupPassphraseDialog.kt`, preserving 24dp phone margins and Material 3's 560dp tablet cap.
   - *Regression evidence*: `ResponsiveLayoutRegressionTest.tripEditorDialogOpensValidatesAndSavesWithoutMeasureLoopOn411x915` passes cleanly at `w411dp-h915dp-port-mdpi`.

---

## Verified Automated Test Inventory

Exact counts read from `app/build/test-results/testDebugUnitTest/TEST-*.xml` and `app/build/test-results/testReleaseUnitTest/TEST-*.xml`:

| Test Class | Debug | Release | Failed / Skipped / Errors | Focus |
| --- | ---: | ---: | --- | --- |
| `BackupValidationTest` | 38 | 38 | 0 / 0 / 0 | Backup format v1 validation, strict JSON parsing, encryption round-trips, corruption & tamper rejection |
| `ComposeUiAcceptanceTest` | 6 | 6 | 0 / 0 / 0 | End-to-end Compose UI flows via `createAndroidComposeRule<MainActivity>()`, accessibility semantics, integrity check UI, small-phone/landscape/tablet qualifiers |
| `DestinationGuideTest` | 7 | 7 | 0 / 0 / 0 | Bundled destination guide lookup, search, and offline content invariants |
| `IntegrationAuditTest` | 6 | 6 | 0 / 0 / 0 | Prompt 5 backend–UI integration and lifecycle defect regressions |
| `LocalTripStoreTest` | 40 | 40 | 0 / 0 / 0 | SQLite schema v1–v3 migrations, CRUD for all modules, foreign keys, cascades, integrity check |
| `ReliabilityHardeningTest` | 6 | 6 | 0 / 0 / 0 | ID allocation allowlist & overflow guard, concurrent saves, backup guard & passphrase zeroing, failing-URI error recovery, write-guard retry |
| `ResponsiveLayoutRegressionTest` | 2 | 2 | 0 / 0 / 0 | Prompt 8 regressions: `411×915` `TripEditorDialog` loop fix & `320×470` active `Snackbar` non-overlap geometry + direct clickability |
| `ThemePersistenceAndContrastTest` | 4 | 4 | 0 / 0 / 0 | Theme/mode persistence and **240** internal contrast ratio assertions (`>= 4.5:1`) across 10 themes × light/dark × 12 color pairs |
| `TripManagementStateTest` | 4 | 4 | 0 / 0 / 0 | Dashboard summary counters, trip status classification, filtering/sorting |
| `TripModelTest` | 27 | 27 | 0 / 0 / 0 | Domain model validation, ISO date checks, exact numeric rules |
| `TripWorkspaceHelpersTest` | 7 | 7 | 0 / 0 / 0 | Workspace formatting, budget snapshot math, grouping helpers |
| **Total** | **147** | **147** | **0 / 0 / 0** | **11 test classes, 0 `CloseGuard` warnings** |

---

## Signing Prerequisites (`BLOCKED`)

`:app:assembleRelease` compiles Kotlin, merges DEX, optimizes resources, and passes `lintVitalAnalyzeRelease`, stopping **only** at `:app:packageRelease` because `SigningConfig "release"` requires the following GitHub Actions repository secrets / environment variables (used by `.github/workflows/android-release.yml` and `app/build.gradle.kts`):

- `ANDROID_KEYSTORE_BASE64` (decoded in CI to `$RUNNER_TEMP/volgatrail-release.jks` and passed as `ANDROID_KEYSTORE_PATH`)
- `ANDROID_KEYSTORE_PASSWORD`
- `ANDROID_KEY_ALIAS`
- `ANDROID_KEY_PASSWORD`

No keystore or secret values are committed or modified in the repository.

---

## Physical-Device Acceptance Checklist (`NOT TESTED`)

Before public distribution, execute and sign off on real Android hardware (minimum API 24 phone, modern API 34/35 phone, and optionally a tablet/landscape configuration):

- [ ] Execute GitHub Actions `.github/workflows/android-ci.yml` on **Gradle 8.9 / JDK 17** to confirm CI parity.
- [ ] Fresh install of `com.volgatrail.app`, offline launch (Airplane Mode on), verify zero network permissions in system App Info.
- [ ] Confirm data migration warning if upgrading users from prior `com.aistudio.volgatrail.vtra` test builds (export backup before switching to `com.volgatrail.app`).
- [ ] Create, edit, and delete a trip including long Cyrillic & English titles, dates, notes, and stops.
- [ ] Test `TripEditorDialog` and all 6 trip-module dialogs with soft keyboard open and closed on a `~411dp` phone (`windowSoftInputMode="adjustResize"`).
- [ ] Verify transient `Snackbar` clearance over bottom action buttons and bottom navigation on short/compact phones (`~320dp × 470dp`).
- [ ] Rotate device between portrait and landscape; verify state preservation, navigation rail switching, and scrollable reachability (`rail_appearance`).
- [ ] Test all 10 Russia-inspired themes in both Light and Dark mode plus `fontScale = 1.3–1.5x` and `Display Size = Large`.
- [ ] Walk through core flows with **TalkBack** enabled: headings, language toggle label, radio-button state, checkbox row merging, live-region announcements.
- [ ] Export and re-import both **plain JSON** and **encrypted (`.vtb1`)** backups using the real Android SAF file picker (Files / Downloads / SD card).
- [ ] Run `.github/workflows/android-release.yml` with configured signing secrets and smoke-test the signed release APK (`applicationId = com.volgatrail.app`) on device.
