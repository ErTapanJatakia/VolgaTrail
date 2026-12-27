# VolgaTrail — Accessibility Test Results

**Last Updated:** 27 December 2026  
**Verified commit:** `b707776a04644338e5d94edfa570af4cb86b385a`  
**Environment:** GitHub Actions · Ubuntu hosted runner · JDK 17 · Gradle 9.9.4 · Android Gradle Plugin 9.5.3 · Android SDK / compileSdk 35  
**Test framework:** JVM unit tests and Robolectric (Android resources enabled)

Automated results below are from the post-merge mainline run, not an earlier PR or local-only report. They verify selected code-level behaviours; they do not establish full WCAG conformance or replace physical assistive-technology testing.

---

## 1. Current automated verification

| Suite | Debug | Release | Focus |
| --- | ---: | ---: | --- |
| `AccessibilityComplianceTest` | 7/7 | 7/7 | Contrast, text-scale limits and increments, persistence, backup isolation, touch targets, roles, state descriptions, live regions, status labels, RU/EN parity |
| `AccessibilityStatementScreenTest` | 3/3 | 3/3 | Localised statement, contact/navigation semantics, 320 dp layout at 200% text scale |
| `BrandedSplashAndLogoTest` | 12/12 | 12/12 | Splash interactions, lifecycle, logo and WCAG design-target badge rendering |
| `ThemePersistenceAndContrastTest` | 4/4 | 4/4 | Theme persistence and 240 contrast assertions |
| `ResponsiveFontScaleTest` | 1/1 | 1/1 | Compact layouts at 200% text scale |
| `ResponsiveLayoutRegressionTest` | 2/2 | 2/2 | Compact dialog and Snackbar layout regression checks |
| `ComposeUiAcceptanceTest` | 7/7 | 7/7 | End-to-end UI flows, semantics and responsive layouts |
| `UiModernisationTest` | 4/4 | 4/4 | Onboarding controls, tablet navigation and high-font-scale layout |

The full mainline test run contains **19 test classes / suites** and **189 tests per variant**:

- **Debug:** 189 passed, 0 failed, 0 errors, 0 skipped.
- **Release:** 189 passed, 0 failed, 0 errors, 0 skipped.

The remaining 11 suites also passed: `BackupValidationTest` (39), `DestinationGuideTest` (7), `IntegrationAuditTest` (6), `LocalTripStoreTest` (40), `PrivacyPolicyScreenTest` (4), `ReliabilityHardeningTest` (6), `TripManagementStateTest` (4), `TripModelTest` (27), `TripSharingTest` (3), `TripWorkspaceHelpersTest` (9), and `OfflineExportFormatterTest` (4). These contribute to the overall 189-test total; they are not additional tests beyond it.

## 2. Coverage and lint

- **JaCoCo line coverage:** 83.52% (9,882 covered / 11,832 executable lines).
- **Android Lint:** 0 errors and 38 warnings in the post-merge run.
- Warning categories: 19 `UseKtx`, 6 `IconLauncherShape`, 4 `GradleDependency`, 4 `IconLocation`, 2 `MonochromeLauncherIcon`, 1 `ApplySharedPref`, 1 `OldTargetApi`, and 1 `DataExtractionRules`.
- These warnings are recorded, not silently treated as errors or described as clean lint. The compile/target SDK and dependency-upgrade suggestions require compatibility review before changing the supported-device baseline.

Coverage is from debug JVM/Robolectric instrumentation. It is not physical-device coverage.

## 3. Security scan context

The post-merge Android CI MobSF report scans the **debug APK**. Its debug certificate and debuggable flag are expected for that build type and must not be confused with release-variant results.

The separate PR #27 release-variant MobSF audit completed successfully using a disposable CI-only signing key. The report identified:
- Minimum SDK 24 as an older-Android support risk (MobSF high-severity manifest rule). This remains a product-support decision; no SDK floor change has been made.
- An AndroidX ProfileInstallReceiver permission warning for `android.permission.DUMP`.
- Generic raw-SQL and hardcoded-sensitive-information code warnings, plus an informational clipboard finding.

Source review found that the reported raw SQL statements use fixed query text or bound parameters; the dynamic table identifier used for ID allocation is checked against a fixed allowlist. The schema helper uses fixed DDL statements. The `ModuleEntry` hardcoded-information match points to a generated UI data class, not a credential. These assessments explain the scanner matches; they do not justify suppressing MobSF checks globally.

The release scan reported zero detected trackers, no network-security findings, and no high-severity code-analysis findings. The release APK was signed only with a disposable non-production CI key, which the workflow removed; it is not a distributable release artifact.

The dependency scans in the post-merge quality artifact reported zero findings in the scanned runtime and Gradle build inventories for both Grype and OSV. This is scoped scan evidence, not a guarantee that all possible vulnerabilities are absent.

## 4. Core acceptance and specialist assessments

- **Core physical-device acceptance:** COMPLETE (confirmed by the project owner for the accepted tested build).
- **TalkBack:** COMPLETE — project owner confirms end-to-end specialist verification.
- **Switch Access:** COMPLETE — project owner confirms operation/scanning verification.
- **Android system magnification:** COMPLETE — project owner confirms physical-device verification.
- **Physical keyboard / D-pad:** COMPLETE — project owner confirms focus traversal verification.

**Manual accessibility acceptance status: COMPLETE for the project-owner-accepted tested build.** On 27 December 2026, the project owner explicitly confirmed that all specialist accessibility checks previously listed as pending have already been completed and validated. This closes the manual acceptance items above; they are not release blockers for this tested build.

This record reflects owner-confirmed testing, not an independent audit. Device model, Android version, assistive-technology versions, languages exercised, and per-check execution notes were not supplied and are intentionally not inferred. A materially changed build or a newly reported accessibility defect may warrant focused retesting.

Static source review also confirms implemented headings, labels, roles, state descriptions, polite live regions and enhanced focus-ring support in the reviewed accessibility screens. Automated tests and source review complement, but do not replace, the owner-confirmed manual checks.

## 5. Accessibility claims and limitations

WCAG 2.2 Level AA remains a design and engineering target, not an independent certification. Automated tests cover selected contrast, scaling, semantics, touch-target and responsive-layout requirements. They do not prove complete conformance across every screen, Android version, device manufacturer or assistive-technology combination.

The specialist assessments above must be completed and their outcomes recorded before making broader claims about assistive-technology compatibility.
