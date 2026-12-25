# VolgaTrail — Release-Candidate Readiness Report

Updated after **Release Hardening and clean-mainline quality/security pipeline validation (PR #18)**.  
Every item carries an explicit status: `PASS`, `COMPLETE`, `FAIL`, `NOT TESTED`, `PENDING`, or `BLOCKED`.

> Live GitHub verification: commit `a771e2c89ba7d8c0889a003b484ddce29fc0816c` remains on `main`. PR #18 head `2c227e8728c8409f0b73abb92b7e3fc3559013e4` passed Android CI run `51818664491`, CodeQL run `51818664455`, Gitleaks run `51818664497`, and Dependency Review run `51818664424`. Debug and release each passed 180/180 tests; offline-boundary and APK metadata verification passed; Grype and OSV returned zero findings for the scanned debug runtime SBOM; MobSF completed against the debug APK. PR #18 remains open and unmerged. Core physical-device acceptance is complete per user confirmation. No production release signing, RuStore upload, publication, or WCAG certification is claimed.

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
| JaCoCo debug JVM/Robolectric line coverage | `BASELINE — LOW` | **432 / 11,875 executable lines (3.64%)**. Report generated and inspected; expand meaningful tests before considering a threshold. Not a physical-device coverage metric. |
| `:app:assembleDebug` | `PASS` | Debug APK assembled and verified via `scripts/verify_offline_and_metadata.sh debug` |
| MobSF debug APK assessment | `TRIAGED — DEBUG ONLY` | Score 57/100; 0 trackers, 0 detected secrets, 0 network findings. High items include debug signing/debuggable flags expected in the debug APK and the deliberate minSdk 24 compatibility floor. Generic SQLite warning reviewed against static SQL and bind arguments; hardcoded-information warning remains open for source-line reconciliation. Repeat against signed release APK. |
| Core physical-device acceptance | `COMPLETE` | Confirmed by the user (not re-requested) |
| Specialised accessibility assessments | `PENDING` | End-to-end **TalkBack**, **Switch Access**, **Android magnification**, and **physical keyboard** focus traversal on physical hardware remain separately tracked as pending |
| PR A implementation | `COMPLETE — committed directly to main` | Commit `a771e2c89ba7d8c0889a003b484ddce29fc0816c`; no separate PR A was created |
| Quality/security pipeline integration | `BASELINE PASS — toolchain revalidation pending` | PR #18 baseline head `2c227e8728c8409f0b73abb92b7e3fc3559013e4`: Android CI, CodeQL, Gitleaks, and Dependency Review passed. A coordinated Gradle 8.14.8 / AGP 8.13.2 toolchain is on the PR branch. Kotlin is pinned at 2.4.21 because the current CodeQL extractor rejects Kotlin 2.5.0 (supports versions below 2.4.30); the Kotlin 2.4.21 compatibility set is undergoing fresh CI validation. |
| Production release signing (`:app:assembleRelease`) | `BLOCKED` | Production keystore secrets (`ANDROID_KEYSTORE_*`) are not available in this environment |
| RuStore submission & publication | `BLOCKED` | Pending PR #18 review/merge, production-signed APK + `apksigner` verification, final release audit, specialised accessibility review, and store listing review |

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

1. **Quality pipeline review:** PR #18's clean-mainline baseline Android CI, CodeQL, Gitleaks, and Dependency Review checks passed. A later Kotlin 2.5.0 upgrade compiled and passed Android CI but failed CodeQL extraction because the current CodeQL bundle does not yet support Kotlin 2.5.0; Kotlin is now pinned at 2.4.21 pending fresh CodeQL and Android CI validation. Review the uploaded reports and finish the remaining source-level MobSF warning disposition; keep coverage at a measured 3.64% baseline with no arbitrary threshold.
2. **Release Signing Secrets:** Configure `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, and `ANDROID_KEY_PASSWORD` in GitHub Actions to produce and verify the signed release APK/AAB (`apksigner verify --verbose --print-certs`).
3. **Specialised Accessibility Follow-Up (Optional/Recommended):** Complete real-device TalkBack, Switch Access, Android magnification, and physical-keyboard traversal checks separately from the already-completed core physical-device acceptance.
4. **RuStore Review Inputs:** Confirm store metadata, privacy policy URL/copy, screenshots, and signed release binary checksums before manual upload (no automated upload or publishing performed).
