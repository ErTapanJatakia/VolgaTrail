# VolgaTrail — Release-Candidate Readiness Report

Updated at the end of **Prompt 10 (High-Resolution PNG Logo, Indo-Russian Visual Identity & Complete Splash-Screen Display)**.
Every item carries an explicit status: `PASS`, `FAIL`, `NOT TESTED`, or `BLOCKED`.

> No physical device, Android Emulator/ADB, GitHub Actions runner, or release keystore is available in this build environment.
> Nothing in this report claims physical-device execution, CI execution under Gradle 8.9 / JDK 17, signed release APK generation, or formal WCAG compliance.

---

## Summary Dashboard

| Area | Status | Verification Scope / Notes |
| --- | --- | --- |
| Repository baseline & workspace | `PASS` (local snapshot) | No `.git` metadata directory present in container workspace; root `.gitignore` excludes build/IDE/SDK/binary outputs while preserving `gradle/wrapper/*`, `debug.keystore`, `debug.keystore.base64`, `assets/branding/`, and legacy files |
| Application identity & version | `PASS` | `applicationId = "com.volgatrail.app"`, `namespace = "com.volgatrail.app"`, `versionName = "1.0.0"`, `versionCode = 1`, `minSdk = 24`, `targetSdk = 35`, `compileSdk = 35` |
| APK & merged manifest metadata | `PASS` | `scripts/verify_offline_and_metadata.sh debug` + `apkanalyzer` on `app-debug.apk` confirm `applicationId = com.volgatrail.app`, `versionName = 1.0.0`, `versionCode = 1`, `android:allowBackup="false"`, and zero prohibited permissions |
| Offline-only security boundary | `PASS` | Zero `<uses-permission>` declarations in `AndroidManifest.xml`, only AndroidX `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` in merged manifests, zero cloud/network/auth/ads/analytics/billing libraries in Gradle/Kotlin sources |
| PNG branding & Indo-Russian identity | `PASS` | Master RGBA PNG stored at `assets/branding/volgatrail_logo_master.png` (`1024 × 1024` native resolution, zero synthetic upscaling); derived PNG drawables & mipmaps integrated; obsolete `ic_volgatrail.xml` vector logo removed |
| Launcher icon & native splash | `PASS` (manifest & resources) / `NOT TESTED` (physical launcher) | Adaptive icon (`mipmap-anydpi-v26/ic_launcher*.xml`, `66dp` safe-zone `ic_launcher_foreground.xml`, `#F5EFE1` `ic_launcher_background.xml`), `mdpi`–`xxxhdpi` legacy & circular `ic_launcher_round.png`, plus API 24–30 (`values/styles.xml`) and API 31+ (`values-v31/styles.xml`) native splash resources |
| In-app branded splash screen | `PASS` (Robolectric Compose) / `NOT TESTED` (physical device) | `BrandedSplashScreen.kt` renders uncropped (`ContentScale.Fit`, `1:1` square box, `WindowInsets.safeDrawing`), supports tap-to-dismiss (`branded_splash_screen` & `48dp` `branded_splash_continue_button`), auto-dismisses after `1500 ms` fade-out, and handles `w320×470`, `w360×640`, `w411×915`, `w900×1280`, and `w640×360` landscape at `fontScale = 2.0f` |
| Cross-trip & ViewModel consolidation | `PASS` | Hardened `VolgaTrailViewModel` structured module CRUD and `openExpensesForTrip` so cached `tripDetail` is only used when `tripDetail.tripId == tripId`, falling back to direct SQLite loads otherwise; added Russian error mappings for missing/unselected trips |
| Responsive layout & **200%** font scale (`fontScale = 2.0f`) | `PASS` (Robolectric Compose) / `NOT TESTED` (physical device) | Added `FlowRow` trip action wrapping, `TopAppBar` expanded height scaling above `fontScale > 1.3f`, single-column theme swatches on compact phones at high `fontScale`, `maxLines = 2` on Appearance labels, header end-padding, and `ImeAction.Next`/`Done` across all input dialogs; verified at `w360dp-h640dp` (`200%`), `w320dp-h470dp`, `w411dp-h915dp`, `w900dp-h1280dp`, and `w640dp-h360dp` |
| Automated unit & Robolectric tests (Debug) | `PASS` (latest completed test lane) | **154 / 154** passed across **13** suites (0 failed, 0 errors, 0 skipped, 0 `CloseGuard` warnings); the subsequent CI attempt was stopped earlier by Maven Central HTTP 429 during Android Lint, before tests ran |
| Automated unit & Robolectric tests (Release) | `PASS` (latest completed test lane) | **154 / 154** passed across **13** suites (0 failed, 0 errors, 0 skipped, 0 `CloseGuard` warnings); the subsequent CI attempt was stopped earlier by Maven Central HTTP 429 during Android Lint, before tests ran |
| `:app:assembleDebug` | `PASS` | Debug APK assembled cleanly and verified with `scripts/verify_offline_and_metadata.sh debug` |
| `:app:assembleRelease` | `BLOCKED` (signing) | Release signing still requires the four GitHub Actions secrets. The CI release workflow now uses the repository Gradle wrapper and corrected wrapper-validation action; no signed APK has yet been verified. |
| Build toolchain reproducibility | `PASS` (local Gradle 9.3.1 / JDK 21) / `NOT TESTED` (CI Gradle 8.9 / JDK 17) | Local container provides only JDK 21 + Gradle 9.3.1 (`gradle-wrapper.properties` targets `9.3.1` for offline container support); CI workflows target Temurin JDK 17 + Gradle 8.9 |
| GitHub Actions CI & Release workflows | `PARTIAL PASS` | Main-branch Android CI, CodeQL and Gitleaks passed on merge commit `90b2126674003d260dd7b8087c19261e18d4ec03`; Dependency Review passed on PR #5. PR #15 validates Detekt, JaCoCo, Syft/Grype/OSV/MobSF; a Maven Central HTTP 429 interrupted one run during lint, so CI now retries transient resolution and builds a separate installable debug APK artifact. Signed release workflow wrapper invocation has been aligned; signing execution remains unverified. |
| Physical-device & TalkBack acceptance | `NOT TESTED` | Real SAF picker, cold-start native-to-Compose splash transition, launcher icon mask rendering, soft-keyboard resize, orientation changes, and TalkBack traversal require real hardware |
| RuStore publication readiness | `BLOCKED` | Pending release keystore secrets (`ANDROID_KEYSTORE_*`), signed `:app:assembleRelease` + `apksigner` verification on CI, CI run on Gradle 8.9 / JDK 17, and physical-device visual/UX acceptance |

---

## Latest CI evidence and physical-test handoff

- The initial security-quality run generated a non-empty CycloneDX SBOM with **28 components** and completed Grype scanning/SARIF upload. The subsequent OSV command was corrected after a shell-continuation defect.
- JaCoCo baseline from that run: **372 / 9,428 executable lines (3.95%)**. This is a measured JVM/Robolectric baseline, not a release gate. Do not set a minimum coverage threshold until test depth is materially improved.
- The latest failed CI attempt did not reveal an application regression: Maven Central returned HTTP **429** while Android Lint attempted to resolve a Robolectric runtime artifact. CI now runs tests before lint, retries transient lint dependency resolution, avoids converting a missing coverage report into a second misleading failure, and has a separate debug-APK build lane.
- The independent physical-acceptance job completed successfully on PR #15 run `51649103769` (head `6676c78ea16c0e450f99263af2a8f6be8ab42963`): `:app:assembleDebug`, `scripts/verify_offline_and_metadata.sh debug`, and artifact upload all passed. Artifact `VolgaTrail-physical-acceptance-debug` (17,401,445 bytes; expires 2027-01-07) is available for installation. The separate quality job failed before tests/scanners because Maven Central returned HTTP 429 for `com/google/code/findbugs/jsr305/3.0.2`; this is repository throttling, not an app compilation diagnostic. The compile step now retries three times with bounded backoff and reduced Gradle worker concurrency. Use `docs/PHYSICAL-DEVICE-ACCEPTANCE.md` for device testing.
- The signed release APK remains a later gate. The keystore secrets must be present and the manual signed-release workflow must complete before a production-signed build is available.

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

## Prompt 10 PNG Branding & Splash Architecture

1. **Master & Derived PNG Assets (No Synthetic Upscaling)**:
   - Master archive asset: `assets/branding/volgatrail_logo_master.png` (`1024 × 1024` RGBA PNG32 with transparent outer margin around an Indo-Russian mountain, pine valley, golden-sun, river-trail circular emblem; native generated pixels without synthetic upscaling).
   - App UI & Splash drawable: `app/src/main/res/drawable/img_volgatrail_logo.png` (`704 × 704` RGBA PNG32 native crop around the circular emblem).
   - Adaptive launcher foreground art: `app/src/main/res/drawable/img_volgatrail_launcher.png` (`512 × 512` RGBA PNG32) rendered inside `ic_launcher_foreground.xml` (`66dp × 66dp` centered safe zone) over `ic_launcher_background.xml` (`#F5EFE1`).
   - Native splash badge: `app/src/main/res/drawable/ic_volgatrail_splash_native.png` (`288 × 288` RGBA PNG32 with centered `176 × 176` emblem inside Android 12+ circular mask safe zone).
   - Legacy & circular launcher mipmaps (`mipmap-{mdpi,hdpi,xhdpi,xxhdpi,xxxhdpi}/ic_launcher.png` and `ic_launcher_round.png` at `48`, `72`, `96`, `144`, `192` px) + `mipmap-anydpi-v26/ic_launcher*.xml`.
   - Removed obsolete XML vector logo `app/src/main/res/drawable/ic_volgatrail.xml`.
2. **Integration Points**:
   - `AndroidManifest.xml`: `android:icon="@mipmap/ic_launcher"`, `android:roundIcon="@mipmap/ic_launcher_round"`, `android:theme="@style/Theme.VolgaTrail.Splash"`.
   - Native splash themes: `values/styles.xml` (`Theme.VolgaTrail.Splash` using `bg_splash_window.xml`) and `values-v31/styles.xml` (`android:windowSplashScreenBackground` `#F5EFE1` + `android:windowSplashScreenAnimatedIcon`).
   - In-app branded splash screen: `BrandedSplashScreen.kt` (triggered in `VolgaTrailApp.kt` with `showSplashOnLaunch: Boolean = true`, uncropped `ContentScale.Fit` square `aspectRatio(1f)` logo, `WindowInsets.safeDrawing`, scrollable `BoxWithConstraints` landscape/tablet/font-scale responsiveness, tap-to-dismiss backdrop & `48dp` continue button, `1500 ms` auto-dismiss fade-out).
   - In-app branding surfaces: `VolgaTrailChrome.kt` (`VolgaTrailTopBar` & `VolgaTrailNavigationRail`) and `AppearanceScreen.kt` (`About / Privacy` card showing `R.drawable.img_volgatrail_logo` + `"VolgaTrail · v1.0.0"`).

---

## Verified Automated Test Inventory (Prompt 10)

Exact counts read from `app/build/test-results/testDebugUnitTest/TEST-*.xml` and `app/build/test-results/testReleaseUnitTest/TEST-*.xml`:

| Test Class | Debug | Release | Failed / Skipped / Errors | Focus |
| --- | ---: | ---: | --- | --- |
| `BackupValidationTest` | 38 | 38 | 0 / 0 / 0 | Backup format validation, strict JSON parsing, AES-256-GCM encryption round-trips, corruption & tamper rejection |
| `BrandedSplashAndLogoTest` | 6 | 6 | 0 / 0 / 0 | Prompt 10: PNG drawables & manifest icon resolution, removed `ic_volgatrail` guard, uncropped square splash logo layout across `w320×470`, `w360×640`, `w411×915`, `w900×1280`, `w640×360` + `fontScale = 2.0f`, tap-to-dismiss, `1500 ms` auto-dismiss, TopBar/Rail/About PNG branding |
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
| **Total** | **154** | **154** | **0 / 0 / 0** | **13 test suites, 0 `CloseGuard` warnings** |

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
