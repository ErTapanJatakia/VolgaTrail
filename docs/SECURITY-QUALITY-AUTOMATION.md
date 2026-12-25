# VolgaTrail security and quality automation

## Implemented or being validated in CI

| Control | Tool | Scope | Initial enforcement |
|---|---|---|---|
| Kotlin static analysis | Detekt 1.23.8 | Android Kotlin source and tests | Report-only baseline; findings uploaded as SARIF |
| Dependency inventory | Anchore Syft | Resolved debug runtime classpath (Gradle artifacts) | Required non-empty CycloneDX inventory |
| Dependency vulnerability scan | Anchore Grype | Syft CycloneDX SBOM | Report-only; SARIF uploaded to GitHub code scanning |
| Dependency vulnerability scan | Google OSV-Scanner | Same CycloneDX SBOM | Findings uploaded to GitHub code scanning; scanner errors fail CI |
| Android application static assessment | MobSF | Built debug APK | Report artifact; no score-based merge gate yet |
| Unit-test coverage | Android Gradle Plugin JaCoCo | Debug JVM/Robolectric tests | Baseline only: 430 / 11,541 executable lines (3.73%); no percentage threshold yet |

These checks supplement Android Lint, CodeQL, Gitleaks, Dependency Review, compilation, tests, offline-boundary verification, and APK metadata checks.

## Important scope notes

- JaCoCo currently measures JVM/Robolectric line coverage. The latest successful baseline is 432 / 11,875 executable lines (3.64%); treat this as a signal to expand tests, not as a release gate. It is not instrumentation or physical-device coverage.
- The CI pipeline builds a debug APK in an independent job so a test/scanner outage does not block delivery of an installable physical-acceptance build. The artifact is a debug build, not the production-signed release APK.
- Syft inventories the resolved debug runtime classpath copied from Gradle, including transitive runtime artifacts that it can identify. This is a variant-specific dependency inventory, not a full source/build-plugin inventory. The separate Gradle dependency-submission workflow records the broader resolved Gradle graph and is reviewed as a distinct scope.
- Grype and OSV results are advisory during the initial baseline period. Findings must be reviewed for reachability, applicability, and available fixes before introducing merge-blocking severity thresholds.
- MobSF is run locally inside the GitHub Actions runner. The APK is not submitted to a third-party hosted scanning service. The report is retained as a workflow artifact.
- Detekt initially reports findings without failing the build so the existing codebase can be assessed before introducing a clean-baseline gate.

## Services requiring account-side setup

### SonarQube Cloud

SonarQube Cloud is not activated by this repository's current workflows. To add it, the repository owner must create/authorize a SonarQube Cloud organization and project, generate a token, and add it as the repository Actions secret `SONAR_TOKEN`. The organization and project identifiers must also be supplied. Do not add an unconditional workflow that fails while these prerequisites are absent.

### GitHub native Code Quality

The repository is owned by a personal account. GitHub's separate Code Quality ruleset integration is not the same product as CodeQL and is not currently eligible for this repository under the account arrangement documented at implementation time. Do not enable the native **Require code quality results** rule unless repository ownership/plan eligibility changes and the feature is verified in repository settings.

## Rollout policy

1. Validate successful CI execution and inspect Detekt, MobSF, Grype, and OSV artifacts.
2. Fix or formally disposition existing findings.
3. Establish the first reliable JaCoCo coverage baseline.
4. Only then introduce explicit merge-blocking thresholds and update the ruleset's required checks.
5. Never treat static APK analysis as a replacement for physical-device acceptance or expert review.


## Verified scan results — 2026-12-25 (initial baseline)

The initial baseline findings below are superseded where later PR #18 validation evidence is recorded in the follow-up section.

The clean-mainline PR #18 pipeline completed successfully on head
`2c227e8728c8409f0b73abb92b7e3fc3559013e4`:

- Grype SARIF: **0 findings** in the scanned debug runtime SBOM.
- OSV-Scanner SARIF: **0 findings** in the scanned debug runtime SBOM.
- CycloneDX SBOM: **49 components** from the resolved debug runtime dependency inventory. The separate Gradle dependency-submission manifest recorded 370 resolved dependency entries; these counts have different scopes and must not be conflated.
- MobSF: **57/100 static-analysis score**, 0 trackers, 0 detected secrets, and 0 network-security findings. The report contains 3 high-severity and 5 warning entries; these are triage observations, not eight confirmed exploitable vulnerabilities.
- Android CI: debug and release compilation passed; 180/180 tests passed in each variant; Lint reported 0 errors and 21 warnings; offline-boundary and APK metadata checks passed.
- CodeQL, Gitleaks, and Dependency Review workflows passed.

### MobSF findings and disposition

The MobSF scan was performed against the **debug APK**, not a production release artifact.

- **Debug certificate** and **debuggable=true** are expected characteristics of this debug APK. They are not acceptable in a production APK; repeat MobSF and certificate verification against the eventual signed release artifact before publication.
- **minSdk 24** is the project's deliberate Android 7.0 compatibility floor. MobSF recommends API 29 or later as a general security posture. Do not raise minSdk solely to silence this heuristic without an explicit product-support decision.
- Exported Compose tooling / AndroidX components and the ProfileInstaller receiver appear in the debug manifest analysis. Recheck the release merged manifest before classifying these debug-variant observations as production exposure.
- MobSF's generic SQLite/raw-query warning was manually reviewed against `LocalTripStore.kt` and `VolgaTrailDatabaseHelper.kt`: query text is static; user-controlled values in filtered queries are supplied as bind arguments; the few interpolated identifiers are drawn from fixed internal table/column allowlists. No user-controlled SQL fragment was identified in the reviewed paths. Retain the scanner warning as a documented manual-review disposition rather than suppressing it globally.
- MobSF also emitted a hardcoded-information warning mapped to a decompiled `ModuleEntry.java` location. The source-line mapping has not yet been conclusively reconciled; keep this item open for exact source review. Public publisher contact details are intentionally embedded in the app, but that alone does not prove the warning is a secret or that it maps to those constants.

The Grype/OSV zero-result outputs apply only to the scanned SBOM and scanner databases at this run. They do not close repository-wide Dependabot alerts or establish that every one of the previously reported 64 findings is resolved. Reconcile those alerts by unique advisory ID and affected dependency before claiming closure.


## Follow-up validation — 2026-12-25

PR #18 head `0413b34ee1e3cb151ea438a37ec2567d0e2904e4` completed all four required checks successfully:
- Android CI: 180/180 debug tests and 180/180 release tests; lint 0 errors / 21 warnings; offline-boundary and APK metadata checks passed.
- CodeQL, Gitleaks, and Dependency Review: passed.
- Runtime SBOM: **28 components** on this run; Grype **0 findings** and OSV-Scanner **0 findings**.
- Independent debug APK artifact: `VolgaTrail-physical-acceptance-debug` (artifact ID `17863955560`), debug-only and not production-signed.
- JaCoCo: **430 / 11,541 executable lines (3.73%)**.

MobSF report details for the same debug APK:
- Manifest analysis: **2 high / 3 warning**. High observations include `debuggable=true` (expected for a debug APK) and minSdk 24 (the deliberate Android 7.0 compatibility floor). Warnings include exported AndroidX/Compose debug components and ProfileInstaller.
- Code analysis: **0 high / 2 warnings**. The warnings are generic SQLite raw-query detection and a hardcoded-information mapping to decompiled `ModuleEntry.java`; the latter remains open for exact source-line reconciliation.
- No trackers detected. MobSF did not report a security score in this report.
- These are debug-variant observations. Recheck the merged release manifest and repeat MobSF/certificate verification against the signed release APK.

A subsequent PR #18 commit `467a5c8ad33a10cdcba39b5dfe4e665b28938694` adds plaintext and encrypted backup-preview APIs and a regression test proving preview does not mutate existing records or preferences. Its full Android CI and CodeQL revalidation is pending; do not treat that code change as validated until the new run completes.

The 28-component runtime SBOM remains separate from the broader Gradle dependency-submission graph. The current zero-result Grype/OSV scan does not establish that all build plugins or all repository-wide Dependabot alerts have been cleared.
