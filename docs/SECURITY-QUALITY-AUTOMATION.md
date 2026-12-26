# VolgaTrail security and quality automation

## Implemented or being validated in CI

| Control | Tool | Scope | Initial enforcement |
|---|---|---|---|
| Kotlin static analysis | Detekt 2.0.0-alpha.8 | Android Kotlin source and tests | Report-only baseline; findings uploaded as SARIF |
| Dependency inventory | Anchore Syft | Resolved debug runtime classpath (Gradle artifacts) | Required non-empty CycloneDX inventory |
| Dependency vulnerability scan | Anchore Grype | Syft CycloneDX SBOM | Report-only; SARIF uploaded to GitHub code scanning |
| Dependency vulnerability scan | Google OSV-Scanner | Same CycloneDX SBOM | Findings uploaded to GitHub code scanning; scanner errors fail CI |
| Android application static assessment | MobSF | Built debug APK | Report artifact; no score-based merge gate yet |
| Unit-test coverage | Android Gradle Plugin JaCoCo | Debug JVM/Robolectric tests | Baseline only: 430 / 11,560 executable lines (3.72%); no percentage threshold yet |

These checks supplement Android Lint, CodeQL, Gitleaks, Dependency Review, compilation, tests, offline-boundary verification, and APK metadata checks.

## Important scope notes

- JaCoCo currently measures JVM/Robolectric line coverage. The latest successful baseline is 430 / 11,560 executable lines (3.72%); treat this as a signal to expand tests, not as a release gate. It is not instrumentation or physical-device coverage.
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


## Latest PR #18 validation — 2026-12-26

Validated PR #18 head `84096cfb13e3ea1c8d434e6a0b11a72eafa7cce7` (workflow tested GitHub's merge ref `f172a733961db81608b38e5f22c085bdf67690a5` against current main):

- Android CI run [51868287146](https://github.com/ErTapanJatakia/VolgaTrail/actions/runs/51868287146): **PASS**. Debug and release each passed **181/181 tests** across 17 suites, with 0 failures, 0 errors and 0 skipped. Kotlin debug/release compilation, Detekt, Android Lint, JaCoCo, debug APK assembly, runtime SBOM scans, Gradle build-graph scans, MobSF and offline/metadata verification all completed.
- Android Lint: **0 errors / 61 warnings**. Warnings are not equivalent to 61 defects; categories include Cursor lifecycle heuristics, Kotlin/AndroidX idiom suggestions, launcher-icon observations and dependency/toolchain update notices. Review individually; do not blanket-suppress.
- CodeQL [51868287162](https://github.com/ErTapanJatakia/VolgaTrail/actions/runs/51868287162): **PASS**.
- Gitleaks [51868287180](https://github.com/ErTapanJatakia/VolgaTrail/actions/runs/51868287180): **PASS**.
- Dependency Review [51868287157](https://github.com/ErTapanJatakia/VolgaTrail/actions/runs/51868287157): **PASS**.
- Automatic Gradle dependency submission [51868280898](https://github.com/ErTapanJatakia/VolgaTrail/actions/runs/51868280898): **PASS**; 429 resolved build-graph components/dependency nodes were converted and scanned.
- Independent installable debug APK lane: **PASS**. Debug artifacts are not production-signed.
- JaCoCo: **430 / 11,560 executable lines (3.72%)**; branch 222 / 3,789 (5.86%); instructions 2,887 / 93,193 (3.10%); methods 128 / 1,528 (8.38%); classes 25 / 105 (23.81%). This is JVM/Robolectric coverage, not physical-device coverage.

### Dependency scan results and scope

| Inventory / scanner | Results | Interpretation |
|---|---:|---|
| Debug runtime SBOM | 28 components | Runtime classpath inventory |
| Runtime Grype | 0 | No findings in this scanned runtime SBOM |
| Runtime OSV-Scanner | 0 | No findings in this scanned runtime SBOM |
| Gradle build/plugin graph | 429 components / 429 dependency nodes | Broader build/test/tooling graph; distinct from runtime SBOM |
| Build graph Grype | 94 matches / 55 distinct advisory IDs | Build/test dependency findings; SARIF retained as artifact because source artifact locations are empty |
| Build graph OSV-Scanner | 96 results / 55 distinct advisory IDs | Independent advisory matches against the same build graph |

The 55 advisory IDs reported by each build-graph scanner overlap in scope but the 94 Grype matches and 96 OSV results are scanner-specific match counts; do not add them together or describe them as 190 unique vulnerabilities. The 14 package families observed include Netty modules, Bouncy Castle, Commons Compress, Guava, JDOM2, jose4j and protobuf. Dependency-path inspection attributes these to Gradle/Android Gradle Plugin, Google Testing Platform, gRPC and related build/test tooling rather than the app's 28-component runtime inventory. This reduces direct runtime exposure but does **not** make build-chain vulnerabilities irrelevant. Next step is compatibility-aware remediation at the owning plugin/tooling dependency level, not blind global transitive overrides.

### MobSF latest debug-APK observations

- 0 trackers; no detected secrets; no network-security findings.
- Manifest: 2 high and 3 warnings. High items include the debug signing certificate, `debuggable=true`, and the deliberate minSdk 24 compatibility floor (the report's combined summary classifies the high observations; these are debug-build and support-policy context, not a production-release clearance).
- Code: 0 high and 2 warnings. The SQLite/raw-query heuristic remains documented for source-level review; the hardcoded-information warning mapped to decompiled `ModuleEntry.java` remains unresolved pending exact source-line reconciliation.
- MobSF score: 57/100. Treat as a triage score for this debug artifact, not a release certification.
- Re-run MobSF, inspect the merged release manifest and verify the production signing certificate on the eventual signed release APK.

### Remaining interpretation

The build-dependency scanner findings and the previously reported repository-wide Dependabot alert inventory are separate sources. The previously reported **64 Dependabot alerts** have not yet been retrieved and reconciled by unique advisory ID through an available connector endpoint; do not claim they are closed. PR #18 remains open/unmerged. No production signing, RuStore upload or publication has occurred.


## AGP 9.5.3 candidate validation — 2026-12-26 (PR #19)

Validated candidate head `cf171c5e5c74ae84b66784fef4ff8e16c49e3af1`:

- Android CI [51882917978](https://github.com/ErTapanJatakia/VolgaTrail/actions/runs/51882917978): **PASS**. Debug and release each passed **181/181 tests** across 17 suites (0 failures, 0 errors, 0 skipped). The AGP 9 unit-test variant default was corrected with `android.onlyEnableUnitTestForTheTestedBuildType=false`; both release and debug test tasks are now present and executed. Do not remove the release test gate.
- CodeQL [51882918019](https://github.com/ErTapanJatakia/VolgaTrail/actions/runs/51882918019): **PASS** on Kotlin source build.
- Gitleaks [51882918100](https://github.com/ErTapanJatakia/VolgaTrail/actions/runs/51882918100): **PASS**.
- Dependency Review [51882918141](https://github.com/ErTapanJatakia/VolgaTrail/actions/runs/51882918141): **PASS**.
- Gradle dependency submission [51882910961](https://github.com/ErTapanJatakia/VolgaTrail/actions/runs/51882910961): **PASS**.
- Independent installable debug APK lane: **PASS**. The APK remains a debug-signed artifact, not a production release.
- Offline boundary: **PASS**. Merged manifest has `allowBackup=false` and no app permissions other than the AndroidX dynamic receiver permission; package/version metadata verified as `com.volgatrail.app` / `1.0.0` / code `1`.
- Android Lint: **0 errors / 38 warnings**.
- JaCoCo: **430 / 11,560 executable lines (3.72%)**; baseline remains low and is not a release coverage threshold.
- Runtime SBOM: **28 components**, Grype **0 findings**, OSV **0 findings**.
- Gradle build/plugin graph: **408 components**, Grype **20 matches / 19 advisory IDs**, OSV **20 results / 19 advisory IDs**. Compared with the PR #18 baseline (429 components, 94 Grype matches / 55 IDs, 96 OSV results / 55 IDs), the candidate graph has fewer resolved components and fewer scanner matches. This is a measured improvement, not a clean build-tool dependency result.
- The remaining build-graph findings concern build/test tooling, not the app runtime SBOM. Current affected packages include JDOM2 2.0.6, HttpClient 4.5.6, Commons Lang 3.16.0, LZ4 Java 1.7.1, OpenTelemetry API 1.41.0, Bouncy Castle 1.80.2, Guava 33.3.1/33.4.0, and jose4j 0.9.5. Several have known fixed releases; others are pinned transitively by AGP, Kotlin analysis, Jetifier or bundletool. Remediation must preserve toolchain compatibility and be verified by a regenerated graph and full CI. Do not force versions indiscriminately.
- MobSF remains a debug-only assessment: 0 trackers; manifest analysis 2 high / 3 warning (including debug-enabled and minSdk 24 heuristics); code analysis 0 high / 2 warning (generic SQLite raw-query heuristic and a hardcoded-information finding mapped to decompiled `ModuleEntry.java`). The report also contains one opaque secret-hash indicator; its source has not yet been identified, so do not state that the scan is secret-free. No network-security findings were reported. Repeat MobSF against the production-signed release APK and reconcile the opaque indicator before publication.

PR #19 remains open and unmerged. These results validate the candidate branch only; they do not change the main-branch release gates or authorise merge, production signing, RuStore upload, or publication.


## JaCoCo/Robolectric correction and latest PR #19 validation — 2026-12-26

Validated PR #19 source head `504e2fc9e7cad95dad4a43b593ebe9fc32a1c58a` (GitHub merge ref `b7966dc6532fe0cc595c0dbe8ab19dbb41cce056`):

- Android CI [51893812586](https://github.com/ErTapanJatakia/VolgaTrail/actions/runs/51893812586): **PASS**. Kotlin debug/release compile, Detekt, debug and release Robolectric tests, Android Lint, JaCoCo, runtime and build-graph scans, MobSF, offline boundary and metadata verification all completed.
- Debug tests: **181/181**, 17 suites, 0 failures/errors/skips. Release tests: **181/181**, 17 suites, 0 failures/errors/skips.
- CodeQL [51893812558](https://github.com/ErTapanJatakia/VolgaTrail/actions/runs/51893812558): **PASS**.
- Gitleaks [51893812494](https://github.com/ErTapanJatakia/VolgaTrail/actions/runs/51893812494): **PASS**.
- Dependency Review [51893812518](https://github.com/ErTapanJatakia/VolgaTrail/actions/runs/51893812518): **PASS**.
- Gradle dependency submission [51893804841](https://github.com/ErTapanJatakia/VolgaTrail/actions/runs/51893804841): **PASS**.
- Independent installable debug APK lane: **PASS**; debug-signed only.
- Offline boundary and metadata: **PASS**; package `com.volgatrail.app`, version `1.0.0`, code `1`, `allowBackup=false`, no INTERNET/network permission.

### Coverage result — correction is effective

The missing Gradle `jacoco` plugin was the root cause of the first no-location instrumentation attempt failing during task configuration. Applying the plugin registered `JacocoTaskExtension`; retaining `isIncludeNoLocationClasses=true` and excluding `jdk.internal.*` allowed Robolectric sandbox classes to be instrumented safely. The new JaCoCo XML proves the prior 3.72% result was an instrumentation undercount and must be superseded.

| Metric | Covered / total | Coverage |
|---|---:|---:|
| Lines | 9,626 / 11,560 | **83.27%** |
| Branches | 2,167 / 3,768 | **57.51%** |
| Instructions | 72,818 / 93,136 | **78.18%** |
| Methods | 1,118 / 1,528 | **73.17%** |
| Classes | 99 / 105 | **94.29%** |

Critical persistence code is now represented: `LocalTripStore` has 1,073/1,081 lines covered (99.26%), and `VolgaTrailDatabaseHelper` has 159/159 lines covered (100%). `VolgaTrailViewModel` has 522/741 lines covered (70.45%). This is JVM/Robolectric coverage, not physical-device coverage; branch gaps and untested UI/security paths still need risk-based review. Do not set an arbitrary threshold solely from this result.

### Latest security scan — same candidate artifact

- Runtime SBOM: 28 components; Grype 0 results and OSV 0 results.
- Gradle build/plugin graph: 408 components; Grype 20 results / 19 rule IDs; OSV 20 results / 19 rule IDs. Build-time findings remain open and require owning-tool remediation or documented disposition.
- MobSF debug scan: 0 trackers; no network-security findings; code analysis 0 high / 2 warnings. The generic SQLite raw-query heuristic remains for source review. The decompiled `ModuleEntry.java:100` hardcoded-information mapping remains unresolved.
- Important correction to earlier wording: MobSF's `secrets` field contains one opaque hash-like indicator (`64bbee9deb17f2433a2f464e7880a82f306bf117c38a5da5e35bd2560d29022a`). It is **not reconciled**; therefore do not describe this scan as secret-free. Earlier debug-scan statements saying “no detected secrets” are superseded by this finding.
- The debug certificate/`debuggable=true` observations are expected for this debug artifact; minSdk 24 is the intentional Android 7.0 support floor. A production-signed release scan remains mandatory.

PR #19 remains open, draft and unmerged. No production signing, RuStore upload or publication has occurred or been authorised.


## PR #19 latest documentation-head revalidation and MobSF source mapping — 2026-12-26

Latest PR head: `5b215fcfc9b01a5ba2ceb9183df5c50b334f61f6`.

- Android CI [51961619215](https://github.com/ErTapanJatakia/VolgaTrail/actions/runs/51961619215): **PASS**. Debug and release Kotlin compilation, Detekt/SARIF upload, debug and release unit/Robolectric tests, Android Lint, JaCoCo, debug APK assembly, runtime SBOM, Grype/OSV scans, build/plugin graph scans, MobSF, offline-boundary and metadata verification all completed successfully.
- Independent physical-acceptance debug APK lane in the same run: **PASS**; this is still a debug-signed artifact.
- CodeQL [51961619332](https://github.com/ErTapanJatakia/VolgaTrail/actions/runs/51961619332): **PASS**.
- Gitleaks, Dependency Review and Gradle dependency submission on this head: **PASS** (runs 51961619331, 51961619263 and 51961609369 respectively).
- Fresh quality artifact confirms JaCoCo: lines 9,626/11,560 (83.27%); branches 2,167/3,768 (57.51%); instructions 72,818/93,136 (78.18%); methods 1,118/1,528 (73.17%); classes 99/105 (94.29%).
- Fresh build/plugin graph: 408 components; Grype 20 results / 19 rule IDs; OSV 20 results / 19 rule IDs. Runtime SBOM: 28 components; Grype 0 and OSV 0.
- MobSF's decompiled `ModuleEntry.java:100` hardcoded-information warning is now source-mapped using the JaCoCo class/source report to the Kotlin private data class `ModuleEntry` in `TripDetailScreen.kt:615–621`. Its fields are UI metadata (`key`, `title`, `subtitle`, `badge`, `icon`, `onClick`), not credentials or secrets. This specific heuristic is dispositioned as a source-mapped false positive; no code change is warranted. PR comment: https://github.com/ErTapanJatakia/VolgaTrail/pull/19#issuecomment-8095788388.
- The separate opaque MobSF `secrets` hash remains unresolved: `64bbee9deb17f2433a2f464e7880a82f306bf117c38a5da5e35bd2560d29022a`. Do not describe the scan as secret-free. The generic SQLite raw-query heuristic has been source-reviewed for the identified query families; retain normal review on future SQL changes.
- Production-signed release MobSF scan and certificate verification remain outstanding. The debug artifact's debug certificate / debuggable findings are expected for a debug build; minSdk 24 is the intentional support floor.

PR #19 remains draft, open and unmerged. No production signing, RuStore upload or publication has occurred or been authorised.


## PR #19 exact-head revalidation — 2026-12-26 (head ff172cb)

The current PR head is `ff172cb08105d6fb383b035df32dc69c1416a41a`. Fresh checks on this exact revision:

- Android CI [51963780198](https://github.com/ErTapanJatakia/VolgaTrail/actions/runs/51963780198): **PASS**. Both Android CI jobs completed successfully, including the full verification job and independent installable debug APK lane.
- Debug tests: **181/181**, zero failures/errors/skips. Release tests: **181/181**, zero failures/errors/skips (verified from the run's JUnit XML artifacts).
- CodeQL [51963780169](https://github.com/ErTapanJatakia/VolgaTrail/actions/runs/51963780169): **PASS**.
- Gitleaks [51963780154](https://github.com/ErTapanJatakia/VolgaTrail/actions/runs/51963780154): **PASS**.
- Dependency Review [51963780231](https://github.com/ErTapanJatakia/VolgaTrail/actions/runs/51963780231): **PASS**.
- Automatic Gradle dependency submission [51963773298](https://github.com/ErTapanJatakia/VolgaTrail/actions/runs/51963773298): **PASS**.
- Fresh JaCoCo report is unchanged: lines 9,626/11,560 (83.27%); branches 2,167/3,768 (57.51%); instructions 72,818/93,136 (78.18%); methods 1,118/1,528 (73.17%); classes 99/105 (94.29%).
- Fresh SBOM scan results: runtime SBOM 28 components, Grype 0 and OSV 0; Gradle build/plugin graph 408 components, Grype 20 results / 19 rule IDs and OSV 20 results / 19 rule IDs. Build/plugin remediation remains open.
- Fresh MobSF debug APK: 0 trackers and no network-security findings; code analysis 0 high / 2 warnings. The SQLite raw-query heuristic has been source-reviewed for the reported query families. The decompiled `ModuleEntry.java:100` heuristic maps to the Kotlin private UI metadata data class in `TripDetailScreen.kt:615–621`; it contains no credentials or secret fields and is dispositioned as a source-mapped false positive. The separate opaque `secrets` indicator remains unresolved: `64bbee9deb17f2433a2f464e7880a82f306bf117c38a5da5e35bd2560d29022a`. Correction from subsequent raw-APK inspection: the exact value is present as a DEX string in classes.dex and multiple secondary DEX files; its owning class/source and purpose remain unresolved, so the scan must not be called secret-free.
- Debug certificate / debuggable observations are expected for the debug artifact; minSdk 24 is the intentional support floor. A production-signed release scan and signing-certificate verification remain outstanding.

PR #19 remains draft/open/unmerged. No signing, RuStore upload or publication is authorised.


## Toolchain dependency experiment and MobSF hash correction — 2026-12-26

- Candidate commit `5d1d03661a408254256e6e9c6677b0b7a1da39c8` changes only the Detekt plugin from `2.0.0-alpha.8` to `2.0.0-alpha.7`. The project Compose compiler plugin remains Kotlin 2.4.21; Detekt's official compatibility table pairs alpha.7 with Kotlin 2.4.21 and AGP 9.5.3. The Gradle wrapper remains 9.9.4, a newer patch than the 9.9.3 pairing in that table, so compatibility must be established by CI, not assumed. Reference: https://detekt.dev/docs/introduction/compatibility/ .
- The expected benefit is to avoid Detekt alpha.8's Kotlin 2.5.0 Analysis API dependency family, which contributed LZ4, OpenTelemetry and Guava build-graph findings. This is a controlled experiment only; keep alpha.7 only if full Android CI and CodeQL pass and the regenerated SBOM demonstrates a reduction without regressions.
- MobSF opaque hash correction: raw inspection of the installable APK from CI run 51969451281 found `64bbee9deb17f2433a2f464e7880a82f306bf117c38a5da5e35bd2560d29022a` as a literal DEX string in `classes.dex` and multiple secondary DEX files. This supersedes the earlier statement that it was absent from extracted DEX strings. The owning class/source and purpose remain unresolved; do not classify as false positive or mark the APK secret-free.
- The source-mapped `ModuleEntry.java:100` warning remains dispositioned as a false positive; SQLite query-family source review remains scoped to the inspected paths.
- CI for the Detekt alpha.7 candidate is in progress. No claim of vulnerability remediation is made until fresh SBOM results are available.


## Detekt alpha.7 exact-head validation — 2026-12-26

- PR head `b3407f8c77a0773e8c8c947a14a1afbe02fcf5c1` passed Android CI run [51973745858](https://github.com/ErTapanJatakia/VolgaTrail/actions/runs/51973745858), CodeQL [51973745823](https://github.com/ErTapanJatakia/VolgaTrail/actions/runs/51973745823), Gitleaks [51973745772](https://github.com/ErTapanJatakia/VolgaTrail/actions/runs/51973745772), and Dependency Review [51973745794](https://github.com/ErTapanJatakia/VolgaTrail/actions/runs/51973745794). Independent installable debug APK lane passed.
- Debug and release unit/Robolectric suites each passed 181/181 tests (17 suites; zero failures, errors, or skips). Detekt, Android Lint, JaCoCo, SBOM/scanners, MobSF, offline-boundary and APK metadata verification completed successfully.
- JaCoCo: lines 9,626/11,560 (83.27%); branches 2,167/3,768 (57.51%); instructions 72,818/93,136 (78.18%); methods 1,118/1,528 (73.17%); classes 99/105 (94.29%).
- Runtime SBOM: 28 components; Grype 0, OSV 0. Gradle build/plugin SBOM: 403 components; Grype 9 results / 9 rule IDs; OSV 9 results / 9 rule IDs. This is reduced from the previous alpha.8 candidate (408 components; 20 Grype and 20 OSV results, 19 unique rule IDs each), but build-time advisories remain unresolved.
- Remaining build graph parents include JDOM2 2.0.6 under Jetifier Processor; HttpClient 4.5.6 under HttpMime 4.5.6; Commons Lang 3.16.0 under Commons Compress 1.27.1; jose4j 0.9.5 under bundletool 1.18.3; Guava 33.4.0-jre under AGP 9.5.3 tool components; and Bouncy Castle 1.80.2 under AGP 9.5.3 apkzlib/builder/sdk-common. Avoid broad global dependency forcing until plugin classpath compatibility is established. Keep these as explicit build-tool supply-chain remediation items.
- Fresh MobSF debug scan: 0 trackers and no network-security findings; code analysis 0 high / 2 warnings. SQLite raw-query heuristic remains a scoped source-review item. ModuleEntry mapping remains source-triaged. Opaque hash `64bbee9deb17f2433a2f464e7880a82f306bf117c38a5da5e35bd2560d29022a` remains in DEX string tables and its owner/purpose is unresolved; do not call the APK secret-free. Production-signed release MobSF scan remains pending.


## MobSF opaque hash indicator — resolved as R8 metadata (2026-12-26)

The MobSF `secrets` indicator `64bbee9deb17f2433a2f464e7880a82f306bf117c38a5da5e35bd2560d29022a` has been attributed from the installable debug APK produced by Android CI run [51976497435](https://github.com/ErTapanJatakia/VolgaTrail/actions/runs/51976497435).

- Parsed the DEX string tables, class definitions, annotation directories, and encoded annotation values across all eight DEX files.
- The value is used exclusively as the `versionHash` element of the build-visible class annotation `com.android.tools.r8.annotations.SynthesizedClassV2`.
- Counted 1,061 compiler-generated synthetic classes carrying this marker across the eight DEX files. No other class-annotation references to this value were found.
- No matching application-source literal or runtime `const-string` reference was found in the inspected DEX code. The value is annotation metadata, not an app credential, API token, password, or embedded secret.
- R8's own implementation documents this marker as a synthetic-class marker. Its version hash is derived from R8's synthetic naming/version scheme and is used to reject incompatible markers; see [R8 SyntheticMarker.java](https://r8.googlesource.com/r8.git/%2B/5f7b8d6470ba71ed5f2409076d7ed3669d8f232f/src/main/java/com/android/tools/r8/synthesis/SyntheticMarker.java) and [the R8 change introducing versioned synthetic markers](https://r8.googlesource.com/r8.git/%2B/0b159b15433baa592d135f1d396fa2878a90c7a8%5E%21/).

Disposition: **false positive for this specific MobSF hash indicator**, supported by DEX-level ownership and upstream R8 implementation. Do not suppress broader secret scanning. The separate MobSF source-review observations remain scoped as previously documented, and a production-signed release scan plus signing-certificate verification are still pending.


## Build/plugin dependency remediation decision — 2026-12-26

The alpha.7 candidate's remaining Grype/OSV findings are in the Gradle build/plugin dependency graph (403 components; 9 results / 9 rule IDs in each scanner), not in the 28-component app runtime SBOM (zero Grype/OSV results). The mapped parents are Jetifier Processor, HttpMime/Commons Compress, bundletool, and AGP 9.5.3 tool components.

No broad `resolutionStrategy.force`, global substitution, or scanner suppression has been applied. These dependencies are owned by build plugins; forcing JDOM2, HttpClient, Commons Lang, jose4j, Guava, or Bouncy Castle versions without proving the plugin classpath remains compatible could destabilize the build or signing/resource tooling. The official AGP 9.5 release notes list 9.5.3 and state that no public issues were marked fixed in that patch: https://developer.android.com/build/releases/agp-9-5-0-release-notes . No later stable AGP patch with a verified remediation of these exact parent paths has been established in this review.

Disposition: **deferred, non-runtime build-tool supply-chain remediation**. Owner: build/toolchain maintenance. Next trigger: a stable upstream AGP / bundletool / Jetifier / parent-component release that updates the affected dependency paths, or a narrowly scoped substitution proven by full debug/release CI, SBOM diff, and signing/resource-task validation. This remains a pre-release security review item; it is not represented as remediated.
