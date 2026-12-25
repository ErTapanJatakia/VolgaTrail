# VolgaTrail security and quality automation

## Implemented or being validated in CI

| Control | Tool | Scope | Initial enforcement |
|---|---|---|---|
| Kotlin static analysis | Detekt 1.23.8 | Android Kotlin source and tests | Report-only baseline; findings uploaded as SARIF |
| Dependency inventory | Anchore Syft | Resolved debug runtime classpath (Gradle artifacts) | Required non-empty CycloneDX inventory |
| Dependency vulnerability scan | Anchore Grype | Syft CycloneDX SBOM | Report-only; SARIF uploaded to GitHub code scanning |
| Dependency vulnerability scan | Google OSV-Scanner | Same CycloneDX SBOM | Findings uploaded to GitHub code scanning; scanner errors fail CI |
| Android application static assessment | MobSF | Built debug APK | Report artifact; no score-based merge gate yet |
| Unit-test coverage | Android Gradle Plugin JaCoCo | Debug JVM/Robolectric tests | Baseline only: 372 / 9,428 executable lines (3.95%); no percentage threshold yet |

These checks supplement Android Lint, CodeQL, Gitleaks, Dependency Review, compilation, tests, offline-boundary verification, and APK metadata checks.

## Important scope notes

- JaCoCo currently measures JVM/Robolectric line coverage. The first captured baseline was 3.95%; treat this as a signal to expand tests, not as a release gate. It is not instrumentation or physical-device coverage.
- The CI pipeline builds a debug APK in an independent job so a test/scanner outage does not block delivery of an installable physical-acceptance build. The artifact is a debug build, not the production-signed release APK.
- Syft inventories the resolved debug runtime classpath copied from Gradle, including transitive runtime artifacts that it can identify. This is a variant-specific dependency inventory, not a full source/build-plugin inventory.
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
