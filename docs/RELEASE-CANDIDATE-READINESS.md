# VolgaTrail — Release-Candidate Readiness Report

Updated after **Release Hardening (Gitleaks wording, original PR #16 Blue WCAG badge integration, and acceptance/release-gate reconciliation)**.  
Every item carries an explicit status: `PASS`, `COMPLETE`, `FAIL`, `NOT TESTED`, `PENDING`, or `BLOCKED`.

> Live GitHub verification: commit `a771e2c89ba7d8c0889a003b484ddce29fc0816c` is on `main`; its Gitleaks, Android CI, CodeQL, and Gradle dependency-submission workflows have all passed. Core physical-device acceptance is complete per user confirmation. The quality-baseline pipeline is being ported from the diverged PR #15 branch onto a clean branch based on current `main`; the new pull request's CI must pass before the scanners/coverage baseline can be accepted. No production release signing, RuStore upload, publication, or WCAG certification is claimed.

---

## Summary Release-Gate Table

| Release Gate | Status | Verification Scope / Notes |
| --- | --- | --- |
| Application identity & version | `PASS` | `applicationId = "com.volgatrail.app"`, `namespace = "com.volgatrail.app"`, `versionName = "1.0.0"`, `versionCode = 1`, `minSdk = 24`, `targetSdk = 35`, `compileSdk = 35` |
| Offline-only privacy boundary | `PASS` | Zero `<uses-permission>` declarations in `AndroidManifest.xml`, only AndroidX `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` in merged manifest, `allowBackup="false"`, zero network/cloud/ads/analytics/billing dependencies |
| APK & merged manifest metadata | `PASS` | `scripts/verify_offline_and_metadata.sh debug` + `apkanalyzer` confirm `com.volgatrail.app`, `1.0.0`, `1`, `allowBackup=false`, zero prohibited permissions |
| Gitleaks wording fix (`docs/PRIVACY-DATA-FLOW.md`) | `PASS` | GitHub Secret Leak Detection run `51716705608` passed on `main` commit `a771e2c89ba7d8c0889a003b484ddce29fc0816c`; no allowlist or encryption implementation changes |
| Original Blue & Gold WCAG badge assets (PR #16) | `PASS` | Retrieved verbatim from PR #16 (`ErTapanJatakia-patch-1`, commit `1d90979433c281b0a93e296a503d8a9633589bc6`) and stored in `assets/branding/`: Blue (`368 × 130`, SHA-256 `e9ca9c2b3a39228322e0ce8b26570a69ad9179487994199e9045cc542ea77d27`) and Gold (`368 × 130`, SHA-256 `b2e2ade377cfd0e0ddf244cbe2a66abce61d5bffc0ee113dd38937045f94a531`). Blue PNG copied verbatim to `app/src/main/res/drawable/img_wcag_2_2_aa_blue.png` and supplied to both `BrandedSplashScreen` and `AccessibilityStatementScreen` from `VolgaTrailApp.kt`. Outdated `"awaiting upload"` copy removed |
| Kotlin compilation (Debug & Release) | `PASS` | `:app:compileDebugKotlin` and `:app:compileReleaseKotlin` succeeded |
| Automated unit & Robolectric tests (Debug) | `PASS` | **180 / 180** passed across **17** suites (0 failed, 0 errors, 0 skipped) |
| Automated unit & Robolectric tests (Release) | `PASS` | **180 / 180** passed across **17** suites (0 failed, 0 errors, 0 skipped) |
| Android Lint (`:app:lintDebug`) | `PASS` | **`0 errors, 21 warnings`** (new densityless `drawable/img_wcag_2_2_aa_blue.png` `IconLocation` warning matches existing PNG drawables) |
| `:app:assembleDebug` | `PASS` | Debug APK assembled and verified via `scripts/verify_offline_and_metadata.sh debug` |
| Core physical-device acceptance | `COMPLETE` | Confirmed by the user (not re-requested) |
| Specialised accessibility assessments | `PENDING` | End-to-end **TalkBack**, **Switch Access**, **Android magnification**, and **physical keyboard** focus traversal on physical hardware remain separately tracked as pending |
| PR A implementation | `COMPLETE — committed directly to main` | Commit `a771e2c89ba7d8c0889a003b484ddce29fc0816c`; no separate PR A was created |
| Quality/security pipeline integration | `IN PROGRESS — clean mainline port` | PR #15's branch diverged from current `main` and GitHub reported merge conflicts; the Detekt retry, JaCoCo, SBOM, Grype, OSV, and MobSF workflow is being reapplied on a clean branch based on current `main`. No fresh run has validated it yet |
| Production release signing (`:app:assembleRelease`) | `BLOCKED` | Production keystore secrets (`ANDROID_KEYSTORE_*`) are not available in this environment |
| RuStore submission & publication | `BLOCKED` | Pending PR #15 review/merge, production-signed APK + `apksigner` verification, final release audit, and store listing review |

---

## Verified Automated Test Inventory (180 / 180)

Exact counts parsed from `app/build/test-results/testDebugUnitTest/TEST-*.xml` and `app/build/test-results/testReleaseUnitTest/TEST-*.xml`:

| Test Class | Debug | Release | Failed / Errors / Skipped |
| --- | ---: | ---: | --- |
| `AccessibilityComplianceTest` | 7 | 7 | 0 / 0 / 0 |
| `AccessibilityStatementScreenTest` | 3 | 3 | 0 / 0 / 0 |
| `BackupValidationTest` | 38 | 38 | 0 / 0 / 0 |
| `BrandedSplashAndLogoTest` | 12 | 12 | 0 / 0 / 0 |
| `ComposeUiAcceptanceTest` | 6 | 6 | 0 / 0 / 0 |
| `DestinationGuideTest` | 7 | 7 | 0 / 0 / 0 |
| `IntegrationAuditTest` | 6 | 6 | 0 / 0 / 0 |
| `LocalTripStoreTest` | 40 | 40 | 0 / 0 / 0 |
| `PrivacyPolicyScreenTest` | 4 | 4 | 0 / 0 / 0 |
| `ReliabilityHardeningTest` | 6 | 6 | 0 / 0 / 0 |
| `ResponsiveFontScaleTest` | 1 | 1 | 0 / 0 / 0 |
| `ResponsiveLayoutRegressionTest` | 2 | 2 | 0 / 0 / 0 |
| `ThemePersistenceAndContrastTest` | 4 | 4 | 0 / 0 / 0 |
| `TripManagementStateTest` | 4 | 4 | 0 / 0 / 0 |
| `TripModelTest` | 27 | 27 | 0 / 0 / 0 |
| `TripWorkspaceHelpersTest` | 9 | 9 | 0 / 0 / 0 |
| `UiModernisationTest` | 4 | 4 | 0 / 0 / 0 |
| **Total** | **180** | **180** | **0 / 0 / 0** |

---

## Remaining Production Signing & RuStore Submission Requirements

1. **Quality pipeline validation:** Run the clean-mainline quality/security PR; confirm Detekt succeeds, downstream tests/scans execute, and record actual JaCoCo coverage without forcing arbitrary thresholds. Main's Android CI, CodeQL, and Gitleaks have already passed for commit `a771e2c`.
2. **Release Signing Secrets:** Configure `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, and `ANDROID_KEY_PASSWORD` in GitHub Actions to produce and verify the signed release APK/AAB (`apksigner verify --verbose --print-certs`).
3. **Specialised Accessibility Follow-Up (Optional/Recommended):** Complete real-device TalkBack, Switch Access, Android magnification, and physical-keyboard traversal checks separately from the already-completed core physical-device acceptance.
4. **RuStore Review Inputs:** Confirm store metadata, privacy policy URL/copy, screenshots, and signed release binary checksums before manual upload (no automated upload or publishing performed).
