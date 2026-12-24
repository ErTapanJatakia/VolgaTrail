# VolgaTrail — Release-Candidate Readiness Report

Updated at the end of **Prompt 9 (Integration Consolidation, CI/CD Hardening & Release-Candidate Verification)**.
Every item carries an explicit status: `PASS`, `FAIL`, `NOT TESTED`, or `BLOCKED`.

> No physical device, Android Emulator/ADB, GitHub Actions runner, or release keystore is available in this build environment.
> Nothing in this report claims physical-device execution, CI execution under Gradle 8.9 / JDK 17, signed release APK generation, or formal WCAG compliance.

---

## Summary Dashboard

| Area | Status | Verification Scope / Notes |
| --- | --- | --- |
| Repository baseline & workspace | `PASS` (local snapshot) | No `.git` metadata directory present in container workspace; added root `.gitignore` excluding build/IDE/SDK/binary outputs while preserving `gradle/wrapper/*`, `debug.keystore`, `debug.keystore.base64`, and legacy files |
| Application identity & version | `PASS` | `applicationId = "com.volgatrail.app"`, `namespace = "com.volgatrail.app"`, `versionName = "1.0.0"`, `versionCode = 1`, `minSdk = 24`, `targetSdk = 35`, `compileSdk = 35` |
| APK & merged manifest metadata | `PASS` | `scripts/verify_offline_and_metadata.sh debug` + `apkanalyzer` on `app-debug.apk` confirm `applicationId = com.volgatrail.app`, `versionName = 1.0.0`, `versionCode = 1`, `android:allowBackup="false"`, and zero prohibited permissions |
| Offline-only security boundary | `PASS` | Zero `<uses-permission>` declarations in `AndroidManifest.xml`, only AndroidX `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` in merged manifests, zero cloud/network/auth/ads/analytics/billing libraries in Gradle/Kotlin sources |
| Cross-trip & ViewModel consolidation | `PASS` | Hardened `VolgaTrailViewModel` structured module CRUD and `openExpensesForTrip` so cached `tripDetail` is only used when `tripDetail.tripId == tripId`, falling back to direct SQLite loads otherwise; added Russian error mappings for missing/unselected trips |
| Responsive layout & **200%** font scale (`fontScale = 2.0f`) | `PASS` (Robolectric Compose) / `NOT TESTED` (physical device) | Added `FlowRow` trip action wrapping, `TopAppBar` expanded height scaling above `fontScale > 1.3f`, single-column theme swatches on compact phones at high `fontScale`, `maxLines = 2` on Appearance labels, header end-padding, and `ImeAction.Next`/`Done` across all input dialogs; verified at `w360dp-h640dp` (`200%`), `w320dp-h470dp`, and `w411dp-h915dp` |
| Automated unit & Robolectric tests (Debug) | `PASS` | **148 / 148** passed across **12** suites (0 failed, 0 errors, 0 skipped, 0 `CloseGuard` warnings) |
| Automated unit & Robolectric tests (Release) | `PASS` | **148 / 148** passed across **12** suites (0 failed, 0 errors, 0 skipped, 0 `CloseGuard` warnings) |
| `:app:assembleDebug` | `PASS` | Debug APK assembled cleanly and verified with `scripts/verify_offline_and_metadata.sh debug` |
| `:app:assembleRelease` | `BLOCKED` | Compiles Kotlin, runs `lintVitalRelease` / `lintVitalAnalyzeRelease`, optimizes resources, compiles ART profile, and merges DEX cleanly; stops **solely** at `:app:packageRelease` (`SigningConfig "release" is missing required property "storeFile"`) |
| Build toolchain reproducibility | `PASS` (local Gradle 9.3.1 / JDK 21) / `NOT TESTED` (CI Gradle 8.9 / JDK 17) | Local container provides only JDK 21 + Gradle 9.3.1 (`gradle-wrapper.properties` targets `9.3.1` for offline container support); CI workflows target Temurin JDK 17 + Gradle 8.9 |
| GitHub Actions CI & Release workflows | `NOT TESTED` | Hardened `.github/workflows/android-ci.yml` and `android-release.yml` (wrapper validation, explicit debug & release tests, `scripts/verify_offline_and_metadata.sh`, `apksigner` cert output, temporary keystore cleanup, verification checksum artifacts); not executed on GitHub Actions |
| Physical-device & TalkBack acceptance | `NOT TESTED` | Real SAF picker, soft-keyboard resize, orientation changes, and TalkBack traversal require real hardware |
| RuStore publication readiness | `BLOCKED` | Pending release keystore secrets (`ANDROID_KEYSTORE_*`), signed `:app:assembleRelease` + `apksigner` verification on CI, CI run on Gradle 8.9 / JDK 17, and physical-device acceptance |

---

## Prompt 9 Consolidation & Hardening Changes

1. **Cross-trip & Localization Consistency**:
   - Hardened `VolgaTrailViewModel` structured CRUD (`saveItineraryEvent`, `deleteItineraryEvent`, `saveTravelSegment`, `deleteTravelSegment`, `saveAccommodation`, `deleteAccommodation`, `saveTravelDocument`, `deleteTravelDocument`, `saveEmergencyContact`, `deleteEmergencyContact`, `saveTripBudget`) and `openExpensesForTrip` to guard `tripDetail` by `tripId` matching rather than risking reading a different trip's cached `tripDetail`.
   - Added Russian translations for `"No trip selected"` and `"does not exist"` in `TripModuleDialogs.localizeModuleError`.
2. **IME & 200% Accessibility Scaling Hardening**:
   - Added explicit `ImeAction.Next` / `ImeAction.Done` `KeyboardOptions` across all single-line inputs in `VolgaTrailDialogs.kt` and `TripModuleDialogs.kt`.
   - Converted `TripsScreen` trip card bottom actions into `FlowRow` with `heightIn(min = 48.dp)` and added `.padding(end = 8.dp)` on `TripsScreen`, `PackingScreen`, and `ExpensesScreen` headers before trailing `Add` buttons.
   - Scaled `VolgaTrailTopBar` `expandedHeight` dynamically when `fontScale > 1.3f` to prevent multi-element vertical clipping at 200% font scale.
   - Updated `AppearanceScreen` to collapse theme swatches to 1 column on compact phones at high `fontScale >= 1.6f` and relaxed `maxLines = 1` -> `2` on segmented, backup, and language labels.
   - Added `ResponsiveFontScaleTest` verifying `VolgaTrailApp` navigation, `TripCardActionRow`, `VolgaTrailTopBar`, and `AppearanceScreen` on a `w360dp-h640dp` viewport at `fontScale = 2.0f`.
3. **CI/CD Hardening & Automated Boundary Verification**:
   - Added `scripts/verify_offline_and_metadata.sh` enforcing prohibited dependency/API absence, `android:allowBackup="false"`, zero prohibited permissions in merged manifests and compiled APKs, and exact `com.volgatrail.app` / `1.0.0` / `1` metadata checks via `output-metadata.json` + `apkanalyzer`.
   - Hardened `.github/workflows/android-ci.yml`: added `gradle/actions/wrapper-validation-action@v3`, explicit `:app:compileDebugKotlin :app:compileReleaseKotlin`, `:app:testDebugUnitTest`, `:app:testReleaseUnitTest`, `:app:assembleDebug`, `scripts/verify_offline_and_metadata.sh debug`, XML test count summary, and test-report artifact uploads.
   - Hardened `.github/workflows/android-release.yml`: added wrapper validation, fail-fast secret checks (without logging secrets), `chmod 600` temp keystore + `if: always()` keystore cleanup, `:app:testDebugUnitTest :app:testReleaseUnitTest`, `:app:assembleRelease`, `scripts/verify_offline_and_metadata.sh release`, `apksigner verify --verbose --print-certs`, and `release-verification/` checksum + verification report artifacts.
   - Added root `/.gitignore` while preserving `gradle/wrapper/*`, `debug.keystore`, and `debug.keystore.base64`.

---

## Verified Automated Test Inventory (Prompt 9)

Exact counts read from `app/build/test-results/testDebugUnitTest/TEST-*.xml` and `app/build/test-results/testReleaseUnitTest/TEST-*.xml`:

| Test Class | Debug | Release | Failed / Skipped / Errors | Focus |
| --- | ---: | ---: | --- | --- |
| `BackupValidationTest` | 38 | 38 | 0 / 0 / 0 | Backup format validation, strict JSON parsing, AES-256-GCM encryption round-trips, corruption & tamper rejection |
| `ComposeUiAcceptanceTest` | 6 | 6 | 0 / 0 / 0 | End-to-end Compose UI flows via `createAndroidComposeRule<MainActivity>()`, accessibility semantics, integrity check UI, compact/landscape/tablet qualifiers |
| `DestinationGuideTest` | 7 | 7 | 0 / 0 / 0 | Bundled destination guide lookup, search, and offline content invariants |
| `IntegrationAuditTest` | 6 | 6 | 0 / 0 / 0 | Backend–UI integration, lifecycle ownership, cross-trip isolation (`openExpensesForTrip` & structured CRUD) |
| `LocalTripStoreTest` | 40 | 40 | 0 / 0 / 0 | SQLite schema v1–v3 migrations, CRUD for all modules, foreign keys, cascades, integrity check |
| `ReliabilityHardeningTest` | 6 | 6 | 0 / 0 / 0 | ID allocation allowlist & overflow guard, concurrent saves, backup guard & passphrase zeroing, failing-URI error recovery |
| `ResponsiveFontScaleTest` | 1 | 1 | 0 / 0 / 0 | Prompt 9: `200%` (`fontScale = 2.0f`) Compose UI verification across `TripsScreen` (`FlowRow` actions `>= 48.dp`) and `AppearanceScreen` single-column themes on `w360dp-h640dp` |
| `ResponsiveLayoutRegressionTest` | 2 | 2 | 0 / 0 / 0 | Prompt 8 regressions: `411×915` `TripEditorDialog` loop fix & `320×470` active `Snackbar` non-overlap geometry + clickability |
| `ThemePersistenceAndContrastTest` | 4 | 4 | 0 / 0 / 0 | Theme/mode persistence and **240** internal contrast ratio assertions (`>= 4.5:1`) across 10 themes × light/dark × 12 color pairs |
| `TripManagementStateTest` | 4 | 4 | 0 / 0 / 0 | Dashboard summary counters, trip status classification, filtering/sorting |
| `TripModelTest` | 27 | 27 | 0 / 0 / 0 | Domain model validation, ISO date checks, exact numeric rules |
| `TripWorkspaceHelpersTest` | 7 | 7 | 0 / 0 / 0 | Workspace formatting, budget snapshot math, grouping helpers |
| **Total** | **148** | **148** | **0 / 0 / 0** | **12 test suites, 0 `CloseGuard` warnings** |

---

## Release Signing & Store Submission Blockers (`BLOCKED` / `NOT TESTED`)

1. **Release Keystore Secrets (`BLOCKED`)**: `:app:assembleRelease` stops cleanly at `:app:packageRelease` (`SigningConfig "release" is missing required property "storeFile"`). GitHub Actions `.github/workflows/android-release.yml` requires `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, and `ANDROID_KEY_PASSWORD` secrets.
2. **GitHub Actions Runner Parity (`NOT TESTED`)**: Local container runs **JDK 21 + Gradle 9.3.1**; CI runs **Temurin JDK 17 + Gradle 8.9**. Run `.github/workflows/android-ci.yml` on GitHub to confirm CI parity and upload debug + test-report artifacts.
3. **Physical-Device Verification Checklist (`NOT TESTED`)**:
   - Fresh install of `com.volgatrail.app` on Android API 24 and API 34/35 hardware with Airplane Mode enabled; verify zero network permissions in system App Info.
   - Verify backup export/restore upgrade notice if migrating from prior `com.aistudio.volgatrail.vtra` test builds.
   - Exercise `OpenDocument` / `CreateDocument` SAF flows (confirm, cancel, malformed file, process death while picker is open).
   - Walk through core screens, dialogs, soft-keyboard IME actions, orientation changes, `200%` text scaling across all 10 themes, and **TalkBack** traversal.
   - Smoke-test signed `app-release.apk` produced by `.github/workflows/android-release.yml` prior to RuStore submission.
