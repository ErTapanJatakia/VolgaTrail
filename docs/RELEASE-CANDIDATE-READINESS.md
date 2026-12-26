# VolgaTrail — Release-Candidate Readiness Report

Updated after **Release Hardening and clean-mainline quality/security pipeline validation (PR #18)**.  
Every item carries an explicit status: `PASS`, `COMPLETE`, `FAIL`, `NOT TESTED`, `PENDING`, or `BLOCKED`.

> Live GitHub verification: commit `a771e2c89ba7d8c0889a003b484ddce29fc0816c` remains on `main`. PR #18 head `84096cfb13e3ea1c8d434e6a0b11a72eafa7cce7` passed Android CI run `51868287146`, CodeQL run `51868287162`, Gitleaks run `51868287180`, Dependency Review run `51868287157`, and Gradle dependency submission run `51868280898`. Debug and release each passed 181/181 tests; offline-boundary and APK metadata verification passed. Runtime Grype/OSV returned zero findings for the 28-component debug runtime SBOM; separate build/plugin scans reported 94 Grype matches and 96 OSV results across 55 distinct advisory IDs each in the 429-component build graph. MobSF completed against the debug APK. PR #18 remains open/unmerged. PR #18 remains open and unmerged. Core physical-device acceptance is complete per user confirmation. No production release signing, RuStore upload, publication, or WCAG certification is claimed.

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
| Automated unit & Robolectric tests (Debug) | `PASS` | **181 / 181** passed across **17** suites (0 failed, 0 errors, 0 skipped) |
| Automated unit & Robolectric tests (Release) | `PASS` | **180 / 180** passed across **17** suites (0 failed, 0 errors, 0 skipped) |
| Android Lint (`:app:lintDebug`) | `PASS` | **`0 errors, 61 warnings`** on latest PR #18 validation; warnings require category-by-category triage and are not 61 confirmed defects |
| JaCoCo debug JVM/Robolectric line coverage | `BASELINE — LOW` | **430 / 11,560 executable lines (3.72%)**. Report generated and inspected; expand meaningful tests before considering a threshold. Not a physical-device coverage metric. |
| `:app:assembleDebug` | `PASS` | Debug APK assembled and verified via `scripts/verify_offline_and_metadata.sh debug` |
| MobSF debug APK assessment | `TRIAGED — DEBUG ONLY` | Latest report: 0 trackers; manifest analysis 2 high / 3 warning, code analysis 0 high / 2 warning. High observations include debug-only `debuggable=true` and the deliberate minSdk 24 compatibility floor; AndroidX/Compose exported components and ProfileInstaller warnings need release-manifest recheck. Generic SQLite raw-query warning reviewed against static SQL and bind arguments; hardcoded-information warning remains open for source-line reconciliation. No security score was reported in this run. Repeat against signed release APK. |
| Core physical-device acceptance | `COMPLETE` | Confirmed by the user (not re-requested) |
| Specialised accessibility assessments | `PENDING` | End-to-end **TalkBack**, **Switch Access**, **Android magnification**, and **physical keyboard** focus traversal on physical hardware remain separately tracked as pending |
| PR A implementation | `COMPLETE — committed directly to main` | Commit `a771e2c89ba7d8c0889a003b484ddce29fc0816c`; no separate PR A was created |
| Quality/security pipeline integration | `PASS — PR validation` | PR #18 head `84096cfb13e3ea1c8d434e6a0b11a72eafa7cce7`: Android CI, CodeQL, Gitleaks, Dependency Review and Gradle dependency submission all passed. Runtime SBOM Grype/OSV: 0 findings each. Build graph Grype: 94 matches / 55 IDs; OSV: 96 results / 55 IDs. Build-tool findings remain under remediation triage. PR is open/unmerged. |
| Production release signing (`:app:assembleRelease`) | `BLOCKED` | Production keystore secrets (`ANDROID_KEYSTORE_*`) are not available in this environment |
| RuStore submission & publication | `BLOCKED` | Pending PR #18 review/merge, production-signed APK + `apksigner` verification, final release audit, specialised accessibility review, and store listing review |

---

## Verified Automated Test Inventory (181 / 181)

Exact counts parsed from `app/build/test-results/testDebugUnitTest/TEST-*.xml` and `app/build/test-results/testReleaseUnitTest/TEST-*.xml` in run `51868287146`:

| Test Class | Debug | Release | Failed / Errors / Skipped |
| --- | ---: | ---: | --- |
| `AccessibilityComplianceTest` | 7 | 7 | 0 / 0 / 0 |
| `AccessibilityStatementScreenTest` | 3 | 3 | 0 / 0 / 0 |
| `BackupValidationTest` | 39 | 39 | 0 / 0 / 0 |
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
| **Total** | **181** | **181** | **0 / 0 / 0** |

---

## Remaining Production Signing & RuStore Submission Requirements

1. **Quality pipeline review:** PR #18 head `0413b34ee1e3cb151ea438a37ec2567d0e2904e4` passed Android CI, CodeQL, Gitleaks and Dependency Review on Gradle 8.14.8 / AGP 8.13.2 / Kotlin 2.4.21. The follow-up backup-preview commit is awaiting fresh validation. Review the uploaded reports and finish the remaining source-level MobSF warning disposition; keep coverage at a measured 3.72% baseline with no arbitrary threshold.
2. **Release Signing Secrets:** Configure `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, and `ANDROID_KEY_PASSWORD` in GitHub Actions to produce and verify the signed release APK/AAB (`apksigner verify --verbose --print-certs`).
3. **Specialised Accessibility Follow-Up (Optional/Recommended):** Complete real-device TalkBack, Switch Access, Android magnification, and physical-keyboard traversal checks separately from the already-completed core physical-device acceptance.
4. **RuStore Review Inputs:** Confirm store metadata, privacy policy URL/copy, screenshots, and signed release binary checksums before manual upload (no automated upload or publishing performed).


## Follow-up implementation — backup preview

PR #18 adds `LocalTripStore.previewBackup(InputStream)` and
`LocalTripStore.previewEncryptedBackup(InputStream, CharArray)`. Both reuse the
current strict parser and checksum/schema validation but skip the database
replacement transaction. Encrypted preview continues to use the existing
`VTB1` envelope; it does not adopt PR #4's incompatible `VGBK` format or
its different KDF defaults. Input, encrypted-envelope, and decrypted plaintext
buffers are wiped after use.

A Robolectric regression test verifies that plaintext and encrypted preview
return import counts while preserving the pre-existing trip records, language
preference, and database-integrity report. The code and test are committed on
PR #18, but fresh CI validation is required before marking this item PASS.


## Latest validation update — 2026-12-26

Latest PR #18 head: `84096cfb13e3ea1c8d434e6a0b11a72eafa7cce7`.

| Check | Result | Evidence |
|---|---|---|
| Android CI | `PASS` | [Run 51868287146](https://github.com/ErTapanJatakia/VolgaTrail/actions/runs/51868287146); debug 181/181 and release 181/181, 17 suites each, zero failures/errors/skips |
| CodeQL | `PASS` | [Run 51868287162](https://github.com/ErTapanJatakia/VolgaTrail/actions/runs/51868287162) |
| Gitleaks | `PASS` | [Run 51868287180](https://github.com/ErTapanJatakia/VolgaTrail/actions/runs/51868287180) |
| Dependency Review | `PASS` | [Run 51868287157](https://github.com/ErTapanJatakia/VolgaTrail/actions/runs/51868287157) |
| Gradle dependency submission | `PASS` | [Run 51868280898](https://github.com/ErTapanJatakia/VolgaTrail/actions/runs/51868280898); 429 resolved components/nodes |
| Independent debug APK | `PASS` | Built and uploaded; debug-only, not production-signed |
| Offline boundary / APK metadata | `PASS` | No INTERNET/network permission; package/version/backup metadata verification completed |
| JaCoCo | `BASELINE — LOW` | 430/11,560 lines = 3.72%; branch 5.86%, instructions 3.10%, methods 8.38%, classes 23.81% |
| Android Lint | `PASS WITH WARNINGS` | 0 errors / 61 warnings; review by category, no blanket suppression |

### Build-tool dependency risk

The separate 429-component Gradle build/plugin graph produced 94 Grype matches across 55 advisory IDs and 96 OSV results across 55 advisory IDs. These are build/test toolchain dependencies, not findings in the 28-component runtime SBOM (which returned zero findings in both scanners). The 14 affected package families include Netty, Bouncy Castle, Commons Compress, Guava, JDOM2, jose4j and protobuf. Do not blindly force transitive versions; remediate through compatible Gradle/AGP/Google Testing Platform/gRPC dependency upgrades and rerun full validation.

### Updated release gate interpretation

- Core physical-device acceptance remains `COMPLETE` by user confirmation; no repeat requested.
- Specialised TalkBack, Switch Access, Android magnification and physical-keyboard traversal remain `PENDING`.
- MobSF is still debug-only: 0 trackers, no detected secrets/network-security findings; debug certificate/debuggable and minSdk24 observations need a production-release scan. Source reconciliation of the decompiled `ModuleEntry.java` hardcoded-information warning remains open.
- The previously reported 64 repository-wide Dependabot alerts remain unreconciled; build graph scanner results do not prove those alerts are resolved.
- PR #18 remains open and unmerged. Production signing, signed-release MobSF/certificate verification, RuStore upload and publication remain blocked pending their respective gates and explicit authorization.
