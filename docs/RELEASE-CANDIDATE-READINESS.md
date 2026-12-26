# VolgaTrail — Release-Candidate Readiness Report

Updated after **Release Hardening and clean-mainline quality/security pipeline validation (PR #18)**.  
Every item carries an explicit status: `PASS`, `COMPLETE`, `FAIL`, `NOT TESTED`, `PENDING`, or `BLOCKED`.

> Live GitHub verification: commit `a771e2c89ba7d8c0889a003b484ddce29fc0816c` remains on `main`. PR #18 head `84096cfb13e3ea1c8d434e6a0b11a72eafa7cce7` passed Android CI run `51868287146`, CodeQL run `51868287162`, Gitleaks run `51868287180`, Dependency Review run `51868287157`, and Gradle dependency submission run `51868280898`. Debug and release each passed 181/181 tests; offline-boundary and APK metadata verification passed. Runtime Grype/OSV returned zero findings for the 28-component debug runtime SBOM; separate build/plugin scans reported 94 Grype matches and 96 OSV results across 55 distinct advisory IDs each in the 429-component build graph. MobSF completed against the debug APK. PR #18 remains open and unmerged. Core physical-device acceptance is complete per user confirmation. No production release signing, RuStore upload, publication, or WCAG certification is claimed.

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
| Automated unit & Robolectric tests (Release) | `PASS` | **181 / 181** passed across **17** suites (0 failed, 0 errors, 0 skipped) |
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


## AGP 9.5.3 migration candidate — PR #19 validation (2026-12-26)

Candidate head at validation: `cf171c5e5c74ae84b66784fef4ff8e16c49e3af1`.

| Check | Result | Evidence |
|---|---|---|
| Android CI | `PASS` | [Run 51882917978](https://github.com/ErTapanJatakia/VolgaTrail/actions/runs/51882917978) |
| Debug unit/Robolectric tests | `PASS` | 181/181, 17 suites, 0 failures/errors/skips |
| Release unit/Robolectric tests | `PASS` | 181/181, 17 suites, 0 failures/errors/skips |
| CodeQL | `PASS` | [Run 51882918019](https://github.com/ErTapanJatakia/VolgaTrail/actions/runs/51882918019) |
| Gitleaks | `PASS` | [Run 51882918100](https://github.com/ErTapanJatakia/VolgaTrail/actions/runs/51882918100) |
| Dependency Review | `PASS` | [Run 51882918141](https://github.com/ErTapanJatakia/VolgaTrail/actions/runs/51882918141) |
| Gradle dependency submission | `PASS` | [Run 51882910961](https://github.com/ErTapanJatakia/VolgaTrail/actions/runs/51882910961) |
| Independent installable debug APK | `PASS` | Uploaded as run artifact; debug-signed only |
| Offline boundary / APK metadata | `PASS` | `com.volgatrail.app`, `1.0.0`, code 1, `allowBackup=false`, no app permissions beyond AndroidX dynamic receiver permission |
| Android Lint | `PASS WITH WARNINGS` | 0 errors / 38 warnings |
| JaCoCo | `BASELINE — LOW` | 430 / 11,560 executable lines = 3.72% |
| Runtime dependency SBOM | `PASS — NO FINDINGS` | 28 components; Grype 0 and OSV 0 |
| Gradle build/plugin dependency graph | `REMEDIATION REQUIRED` | 408 components; Grype 20 matches / 19 advisory IDs; OSV 20 results / 19 advisory IDs |
| MobSF | `DEBUG-ONLY / TRIAGE OPEN` | 0 trackers; manifest 2 high / 3 warnings; code 0 high / 2 warnings; one opaque secret-hash indicator remains unidentified |

### AGP 9 release test task root cause and correction

AGP 9 defaults to creating unit-test components only for the tested build type. Setting `enableUnitTestCoverage = true` on the release build type alone did not register the release unit-test task. The candidate now sets `android.onlyEnableUnitTestForTheTestedBuildType=false` in `gradle.properties`, preserving both debug and release test variants. The latest CI run executed both variants successfully (181/181 each). The release test step remains a required CI gate.

### Build/plugin vulnerability comparison

The candidate build graph has 408 components versus 429 in the prior PR #18 baseline. Grype results reduced from 94 matches / 55 distinct advisory IDs to 20 / 19; OSV results reduced from 96 / 55 to 20 / 19. Runtime SBOM remains clean in both scans (28 components, zero findings). The candidate still contains vulnerable build-time packages, including JDOM2 2.0.6, HttpClient 4.5.6, Commons Lang 3.16.0, LZ4 Java 1.7.1, OpenTelemetry API 1.41.0, Bouncy Castle 1.80.2, Guava 33.3.1/33.4.0, and jose4j 0.9.5. These findings must be addressed or formally dispositioned with toolchain-compatible upgrades and a fresh scan. Do not describe the build graph as clean or these components as app runtime dependencies.

### MobSF source review status

The candidate debug APK scan reported no network-security findings and zero trackers. The debug certificate and `debuggable=true` observations are expected for the debug APK; minSdk 24 is the deliberate Android 7.0 support floor. The generic SQLite raw-query warning remains subject to static-query/bind-argument review. A hardcoded-information warning maps to decompiled `ModuleEntry.java`, and the report contains one opaque secret-hash indicator; neither has been conclusively reconciled to a source value. Keep both open and repeat the assessment against the production-signed release APK.

PR #19 remains open and unmerged. Main remains unchanged at `a771e2c89ba7d8c0889a003b484ddce29fc0816c`. No production signing, RuStore upload, or publication has been performed or authorised.


## PR #19 JaCoCo/Robolectric correction and latest validation — 2026-12-26

Latest validated source head: `504e2fc9e7cad95dad4a43b593ebe9fc32a1c58a`.

| Check | Result | Evidence |
|---|---|---|
| Android CI | **PASS** | [Run 51893812586](https://github.com/ErTapanJatakia/VolgaTrail/actions/runs/51893812586) |
| Debug tests | **PASS** | 181/181; 17 suites; 0 failures/errors/skips |
| Release tests | **PASS** | 181/181; 17 suites; 0 failures/errors/skips |
| CodeQL | **PASS** | [Run 51893812558](https://github.com/ErTapanJatakia/VolgaTrail/actions/runs/51893812558) |
| Gitleaks | **PASS** | [Run 51893812494](https://github.com/ErTapanJatakia/VolgaTrail/actions/runs/51893812494) |
| Dependency Review | **PASS** | [Run 51893812518](https://github.com/ErTapanJatakia/VolgaTrail/actions/runs/51893812518) |
| Gradle dependency submission | **PASS** | [Run 51893804841](https://github.com/ErTapanJatakia/VolgaTrail/actions/runs/51893804841) |
| Independent debug APK | **PASS** | Uploaded; debug-signed, not production-signed |
| Offline boundary / metadata | **PASS** | `com.volgatrail.app`, `1.0.0`, code 1, `allowBackup=false`, no INTERNET/network permission |
| JaCoCo lines | **83.27%** | 9,626 / 11,560 |
| JaCoCo branches | **57.51%** | 2,167 / 3,768 |
| JaCoCo instructions | **78.18%** | 72,818 / 93,136 |
| JaCoCo methods | **73.17%** | 1,118 / 1,528 |
| JaCoCo classes | **94.29%** | 99 / 105 |
| Runtime SBOM | **0 scanner results** | 28 components; Grype 0, OSV 0 |
| Gradle build/plugin graph | **REMEDIATION OPEN** | 408 components; Grype 20 / 19 rule IDs; OSV 20 / 19 rule IDs |

### JaCoCo root cause and coverage interpretation

The first attempt configured `JacocoTaskExtension` without applying Gradle's `jacoco` plugin, so the extension was absent when Gradle configured the test tasks. PR #19 now applies `id("jacoco")` in the app module and retains Robolectric no-location instrumentation with `jdk.internal.*` excluded. The corrected report includes previously missing sandbox-defined classes: `LocalTripStore` 1,073/1,081 lines (99.26%), `VolgaTrailDatabaseHelper` 159/159 (100%), and `VolgaTrailViewModel` 522/741 (70.45%). The old 3.72% figure is superseded and should not be used as the current candidate baseline. This remains JVM/Robolectric coverage, not physical-device coverage; branch coverage is 57.51% and should guide risk-based test additions.

### Security and release caveats

- Runtime SBOM is 28 components with zero Grype/OSV results. The broader 408-component Gradle build/plugin graph still has 20 Grype results / 19 rule IDs and 20 OSV results / 19 rule IDs; remediation remains open.
- MobSF debug APK: 0 trackers and no network-security findings. Code analysis reports 0 high / 2 warnings; SQLite raw-query review and the `ModuleEntry.java:100` mapping remain open.
- MobSF also reports one opaque hash-like `secrets` indicator: `64bbee9deb17f2433a2f464e7880a82f306bf117c38a5da5e35bd2560d29022a`. It is not yet reconciled. Do not describe the debug scan as secret-free.
- Debug certificate and debuggable findings are expected for the debug artifact; minSdk24 is intentional. A production-signed release APK scan and signing-certificate verification remain outstanding.
- Core physical-device acceptance remains DONE by user confirmation. Specialised TalkBack, Switch Access, magnification and keyboard traversal remain pending.
- PR #19 remains draft/open/unmerged. No production signing, RuStore upload or publication has occurred or been authorised.


## PR #19 latest head revalidation — 2026-12-26

Latest PR head: `5b215fcfc9b01a5ba2ceb9183df5c50b334f61f6`.

| Gate | Result | Evidence |
|---|---|---|
| Android CI | **PASS** | [Run 51961619215](https://github.com/ErTapanJatakia/VolgaTrail/actions/runs/51961619215) |
| Debug and release unit/Robolectric tests | **PASS** | Both variants completed successfully; prior validated code head reports 181/181 each |
| Independent installable debug APK | **PASS** | Same CI run; debug-signed only |
| CodeQL | **PASS** | [Run 51961619332](https://github.com/ErTapanJatakia/VolgaTrail/actions/runs/51961619332) |
| Gitleaks | **PASS** | [Run 51961619331](https://github.com/ErTapanJatakia/VolgaTrail/actions/runs/51961619331) |
| Dependency Review | **PASS** | [Run 51961619263](https://github.com/ErTapanJatakia/VolgaTrail/actions/runs/51961619263) |
| Gradle dependency submission | **PASS** | [Run 51961609369](https://github.com/ErTapanJatakia/VolgaTrail/actions/runs/51961609369) |
| JaCoCo line / branch coverage | **83.27% / 57.51%** | 9,626/11,560 lines; 2,167/3,768 branches |
| Runtime dependency SBOM | **0 scanner results** | 28 components; Grype 0, OSV 0 |
| Gradle build/plugin graph | **REMEDIATION OPEN** | 408 components; Grype 20 / 19 rule IDs; OSV 20 / 19 rule IDs |
| MobSF debug scan | **TRIAGE PARTIALLY CLOSED** | 0 trackers; no network-security findings; ModuleEntry source mapping resolved; opaque hash remains unresolved |

### MobSF finding disposition

The hardcoded-information warning at decompiled `ModuleEntry.java:100` maps through the fresh JaCoCo source report to the private Kotlin UI data class in `TripDetailScreen.kt:615–621`. Its fields contain only UI module metadata (key/title/subtitle/badge/icon/click callback), not sensitive values. This finding is now dispositioned as a source-mapped false positive. The generic SQLite raw-query warning has also been source-reviewed for the reported query families; values use bound arguments and dynamic identifiers come from fixed allowlists/maps.

One separate opaque MobSF hash-like `secrets` indicator remains unresolved: `64bbee9deb17f2433a2f464e7880a82f306bf117c38a5da5e35bd2560d29022a`. Do not mark MobSF secret-free until it is reconciled. A production-signed release APK scan and signing-certificate verification are still required.

PR #19 remains draft/open/unmerged. Main remains unchanged. Core physical-device acceptance is DONE by user confirmation; specialised TalkBack, Switch Access, magnification and keyboard traversal remain pending. No production signing, RuStore upload or publication has occurred or been authorised.


## Exact-head CI and security status — 2026-12-26 (ff172cb)

| Gate | Result | Evidence |
|---|---|---|
| Android CI full verification | **PASS** | [Run 51963780198](https://github.com/ErTapanJatakia/VolgaTrail/actions/runs/51963780198) |
| Debug / release tests | **PASS** | 181/181 each; zero failures, errors or skips in JUnit artifacts |
| Independent installable debug APK | **PASS** | [Run 51963780198](https://github.com/ErTapanJatakia/VolgaTrail/actions/runs/51963780198); debug-signed artifact only |
| CodeQL | **PASS** | [Run 51963780169](https://github.com/ErTapanJatakia/VolgaTrail/actions/runs/51963780169) |
| Gitleaks | **PASS** | [Run 51963780154](https://github.com/ErTapanJatakia/VolgaTrail/actions/runs/51963780154) |
| Dependency Review | **PASS** | [Run 51963780231](https://github.com/ErTapanJatakia/VolgaTrail/actions/runs/51963780231) |
| Gradle dependency submission | **PASS** | [Run 51963773298](https://github.com/ErTapanJatakia/VolgaTrail/actions/runs/51963773298) |
| JaCoCo lines / branches | **83.27% / 57.51%** | 9,626/11,560 lines; 2,167/3,768 branches |
| Runtime dependency scan | **0 findings** | 28 components; Grype 0, OSV 0 |
| Gradle build/plugin dependency scan | **REMEDIATION OPEN** | 408 components; Grype 20 / 19 rule IDs; OSV 20 / 19 rule IDs |
| MobSF debug scan | **PARTIALLY TRIAGED** | 0 trackers; no network-security findings; SQLite and ModuleEntry reviewed; opaque hash unresolved |

MobSF's `ModuleEntry.java:100` warning maps to `TripDetailScreen.kt:615–621`, a private UI metadata data class containing key/title/subtitle/badge/icon/callback fields. It is dispositioned as a source-mapped false positive. The generic SQLite warning has been source-reviewed for the reported query families. One separate opaque MobSF hash-like indicator remains unresolved: `64bbee9deb17f2433a2f464e7880a82f306bf117c38a5da5e35bd2560d29022a`; raw inspection of the installable APK from CI run 51969451281 found it as a literal DEX string in classes.dex and multiple secondary DEX files; its owning class/source and purpose remain unresolved. Do not mark the scan secret-free. Production-signed release scanning and signing-certificate verification remain pending.

PR #19 remains draft/open/unmerged. Main is unchanged. Core physical-device acceptance remains DONE by user confirmation; specialised accessibility assessments remain pending. No production signing, RuStore upload or publication has occurred or been authorised.


## Toolchain experiment and corrected MobSF finding — 2026-12-26

- Detekt candidate: `2.0.0-alpha.7` replaces `2.0.0-alpha.8` in commit `5d1d03661a408254256e6e9c6677b0b7a1da39c8`, aligning Detekt's Kotlin dependency family with the app's Kotlin Compose plugin 2.4.21. Detekt's official compatibility table pairs alpha.7 with Kotlin 2.4.21 / AGP 9.5.3 / Gradle 9.9.3; the repository retains Gradle 9.9.4 and must pass CI before this candidate is accepted. See https://detekt.dev/docs/introduction/compatibility/ .
- MobSF opaque hash correction: the exact indicator `64bbee9deb17f2433a2f464e7880a82f306bf117c38a5da5e35bd2560d29022a` was found as a literal in `classes.dex` and multiple secondary DEX files of the installable debug APK. It remains unresolved pending class/source attribution; it is not cleared as harmless and the scan is not secret-free.
- The Detekt candidate's fresh CI and SBOM comparison are pending. No runtime code or dependency was changed, and no global force constraints were introduced.


## Detekt alpha.7 exact-head validation — 2026-12-26

- Exact PR head `b3407f8c77a0773e8c8c947a14a1afbe02fcf5c1` passed Android CI, CodeQL, Gitleaks and Dependency Review. Debug/release tests: 181/181 each; installable debug APK lane passed. No merge or release actions were taken.
- Corrected coverage remains 83.27% lines, 57.51% branches, 78.18% instructions, 73.17% methods and 94.29% classes.
- Runtime dependency scan: 28 components, zero Grype/OSV findings. Build/plugin scan: 403 components, 9 Grype and 9 OSV results (9 unique rules each), down from 20/20 results on the previous alpha.8 candidate. Build-time supply-chain risk is reduced, not eliminated.
- Remaining findings are chiefly transitive dependencies of Jetifier, HttpMime/Commons Compress, bundletool and AGP 9.5.3 tool components. Do not force versions globally without testing plugin classpath compatibility. Keep a targeted remediation workstream open.
- Fresh debug MobSF scan: zero trackers and no network-security findings. Opaque DEX hash remains unresolved at class/source level; SQLite heuristic remains under scoped source review. Production-signed release scan is pending.
- Core physical-device acceptance remains DONE by user confirmation. TalkBack, Switch Access, magnification and keyboard traversal remain pending. PR #19 remains draft/open/unmerged; PR #12 remains open. No production signing, RuStore upload or publication is authorised.


## MobSF opaque hash disposition — R8 synthetic marker (2026-12-26)

The opaque hash-like MobSF indicator `64bbee9deb17f2433a2f464e7880a82f306bf117c38a5da5e35bd2560d29022a` is resolved for the debug APK produced by Android CI run [51976497435](https://github.com/ErTapanJatakia/VolgaTrail/actions/runs/51976497435). DEX annotation parsing attributes it exclusively to the `versionHash` field of R8's build-visible `com.android.tools.r8.annotations.SynthesizedClassV2` marker. Across eight DEX files, 1,061 generated synthetic classes carry the marker; no other class-annotation references to the value were found. The inspected DEX code has no runtime string-constant use of the value.

R8's upstream source confirms that the marker identifies compiler-generated synthetic classes and that its version hash is checked against the compiler's synthetic naming version. This is compiler metadata, not an application secret. References: [R8 SyntheticMarker.java](https://r8.googlesource.com/r8.git/%2B/5f7b8d6470ba71ed5f2409076d7ed3669d8f232f/src/main/java/com/android/tools/r8/synthesis/SyntheticMarker.java) and [R8 versioned-marker change](https://r8.googlesource.com/r8.git/%2B/0b159b15433baa592d135f1d396fa2878a90c7a8%5E%21/).

This disposition applies only to this exact MobSF indicator. It does not clear other scan observations. Production-signed release MobSF analysis and signing-certificate verification remain release gates.


## Build-tool supply-chain disposition — 2026-12-26

The latest validated alpha.7 build/plugin graph contains 403 components and 9 Grype / 9 OSV results (9 rule IDs per scanner). The app runtime SBOM contains 28 components and has zero Grype / OSV results. Remaining findings are transitive dependencies of Jetifier Processor, HttpMime/Commons Compress, bundletool, and AGP 9.5.3 build components.

No global dependency forcing or scanner suppression has been introduced. The affected libraries are owned by build plugins; forcing versions without compatibility evidence risks breaking Gradle/AGP internals, resource processing, bundle tooling, or signing. The official AGP 9.5 release notes list 9.5.3 and state that no public issues were marked fixed in that patch: https://developer.android.com/build/releases/agp-9-5-0-release-notes .

Status: **deferred build-tool supply-chain risk; not a runtime dependency finding and not remediated**. Reopen when a stable upstream toolchain/component patch is available, or when a narrow substitution can pass full debug/release tests, dependency scans, and signing/resource-task validation. This remains a pre-publication review item.


## Signed-release workflow toolchain alignment — 2026-12-26

A review found that the signed-release workflow had pinned Gradle 8.9 through `setup-gradle` and called the system `gradle` executable, bypassing the repository's checksum-pinned wrapper. This was incompatible with both candidate toolchains: AGP 8.13.x requires Gradle 8.13 or newer, while AGP 9.5.3 requires Gradle 9.6 or newer. The workflow now uses `./gradlew` for debug/release unit tests and release APK assembly, and no longer overrides the wrapper version.

The Android CI verification job now statically checks that the signed-release workflow continues to use the repository wrapper. This is a workflow correction only. The signed-release workflow was not dispatched, no production keystore was accessed, and no APK was signed or published.


## Offline itinerary sharing feature — implementation candidate (2026-12-27)

A stacked feature PR adds two trip-detail actions: **Share** opens Android's native Sharesheet; **Copy** writes the same generated itinerary text to the system clipboard. Russian and English output is supported. Events and transport segments are sorted chronologically, and line breaks/control characters are sanitized in single-line fields.

Privacy boundary: the generated share text excludes free-form trip/event/transport notes, booking references, accommodation details, travel-document metadata, emergency contacts and phone numbers, budgets, and expenses. It includes only trip name/destination/dates, planned stops, scheduled event titles/times/locations, and transport route/timing. The action is user-initiated; the app does not upload or transmit data itself. No new permission, backend, network access, dependency or database migration is introduced.

Automated coverage includes three formatter unit tests (bilingual output, chronological ordering, private-field exclusions, mismatched detail protection, and line-break sanitization) plus a Compose UI clipboard integration assertion. Full debug/release CI, lint, Detekt, CodeQL, Gitleaks and Dependency Review are pending on PR #20. This is not yet marked validated or merged.


## Emergency contact dialer handoff — implementation candidate (2026-12-27)

The emergency-contact card now exposes an accessible dialer action. It uses Android `ACTION_DIAL` with the saved phone number; it does not initiate a call and does not require `CALL_PHONE`. The existing copy-number action remains. A Compose integration assertion verifies the dial intent action and telephone URI. This is user-initiated and remains fully offline. CI validation is pending on PR #20.


## Android system-bar safe-area requirement — 2026-12-27

The phone Scaffold now applies Android `WindowInsets.safeDrawing` to its bottom and horizontal content edges. The top bar continues to consume the top safe inset itself. This is important on secondary screens that do not display the app's bottom navigation bar: their scrollable content must not extend behind the system navigation buttons or gesture handle. The same phone layout also respects horizontal display-cutout/gesture safe areas. Tablet navigation-rail handling remains unchanged.

A Compose acceptance assertion checks that the Scaffold content viewport ends above the reported Android navigation-bar inset. The app retains edge-to-edge rendering so system bars can remain visually integrated with the selected theme; content, controls and scrollable material must not be obscured by those bars. Physical verification should include gesture navigation and three-button navigation, plus a secondary screen with long content.


The acceptance condition covers both ends of the display: the status-bar/cutout region is reserved by the top app bar, while the navigation-bar/gesture region is reserved by the Scaffold content insets. System-bar backgrounds may extend edge-to-edge, but interactive or informational app content must not be drawn beneath either system bar.


## Exact-head validation update — PR #21 system-bar safe-area candidate (2026-12-26)

Validated application source head: `5ba74338ee80aead3d51ff8dc944919a1140ef86`.

| Check | Result | Evidence |
|---|---|---|
| Android CI | **PASS** | [Run 51997946208](https://github.com/ErTapanJatakia/VolgaTrail/actions/runs/51997946208) |
| Debug unit/Robolectric tests | **PASS** | 185/185 across 18 suites; 0 failures, 0 errors, 0 skipped |
| Release unit/Robolectric tests | **PASS** | 185/185 across 18 suites; 0 failures, 0 errors, 0 skipped |
| Debug/release Kotlin compilation | **PASS** | Both variants compiled successfully |
| Detekt / Android Lint | **PASS** | Both completed; lint had no blocking error |
| JaCoCo debug JVM/Robolectric line coverage | **83.32%** | This is JVM/Robolectric coverage, not physical-device coverage |
| Runtime SBOM Grype scan | **PASS — 0 findings** | 0 vulnerability matches across 14 packages |
| Build/plugin SBOM scans | **REMEDIATION OPEN** | OSV reported medium-or-higher advisories; workflow records findings and completes successfully. Do not interpret CI green as a clean build-tool dependency graph. |
| MobSF debug APK assessment | **COMPLETED — debug only** | Signed-release MobSF assessment remains pending |
| Offline boundary / APK metadata | **PASS** | Verification completed for the debug APK |
| Independent installable debug APK | **PASS** | Artifact ID `17931441450`; workflow run `51997946208` |
| CodeQL / Dependency Review | **PASS** | CodeQL run `51997946211`; Dependency Review run `51997946192` |

The candidate APK is suitable for focused physical smoke testing of the PR #20/#21 changes. It is debug-signed and is **not** a production or RuStore release. The artifact SHA-256 is `72322c7e1d8c44431822c7a4249b2918b8a56f59c36a46ff1ac7b04907d068e5` (18,185,017 bytes). Core physical acceptance remains complete by user confirmation; only the focused new-feature checks below are requested.

### Focused physical checks for this candidate

1. Share a trip itinerary and confirm Android Sharesheet text is bilingual and excludes private notes, booking references, accommodation, documents, contacts, budgets and expenses.
2. Copy an itinerary and paste it into a local text field to verify formatting.
3. Open an emergency contact in the dialler; confirm the number is prefilled and no call is placed automatically.
4. Verify the top status bar and bottom gesture/navigation area do not obscure content, using both gesture and three-button navigation if available.
5. Scroll a long secondary screen and confirm its final controls remain above the navigation area.

PR #21 remains open, draft and unmerged. PR #20, #18 and #19 also remain open/unmerged. No production signing, RuStore upload or publication has occurred.


## Follow-up feature implementation — offline calendar and packing exports (PR pending CI)

A separate feature branch adds two device-mediated export actions:

- **Itinerary calendar:** RFC 5545 calendar payload with selected-trip event filtering, chronological ordering, all-day/timed events, UTF-8 line folding, escaped text, opaque stable UIDs, and no free-form notes or unrelated trip modules. Because the app stores no IANA zone, event times are exported as floating local times rather than guessing a destination zone.
- **Packing list sharing:** bilingual plain-text export with packed state and count summary; internal IDs and unrelated trip data are excluded, and line breaks/control characters are normalised.

Both open Android Sharesheet using \`text/calendar\` and \`text/plain\` respectively. New formatter and Compose UI tests cover the export payloads and user-mediated handoff. This work is on \`feature/offline-calendar-packing-exports\`, stacked on PR #21; it is not yet CI-validated and must not be treated as part of the already-built PR #21 APK. Physical test of the new share targets should wait until this branch's CI and a new APK artifact pass. See \`docs/OFFLINE-EXPORTS.md\`.
