# VolgaTrail coverage and quality gates

## Current automated quality controls

The repository currently runs these checks for pull requests targeting `main` and pushes to `main`:

- Android Gradle compilation for debug and release.
- Android Lint.
- Debug and release JVM unit tests, including Robolectric.
- JaCoCo line-coverage generation for debug JVM unit tests.
- Offline-boundary and APK metadata verification.
- CodeQL Java/Kotlin security analysis.
- Gitleaks secret scanning.
- Dependency Review on pull requests.

The three required branch-protection status checks remain the Android CI, CodeQL, and Gitleaks checks. Do not rename those job/check contexts without updating the repository ruleset.

## JaCoCo coverage

The debug build type enables Android Gradle Plugin's built-in unit-test coverage collection with `enableUnitTestCoverage = true`. CI runs:

```bash
./gradlew :app:createDebugUnitTestCoverageReport
```

Expected outputs:

- XML: `app/build/reports/coverage/test/debug/report.xml`
- HTML: `app/build/reports/coverage/test/debug/index.html`

The Android CI job writes the executable-line coverage count and percentage to the GitHub Actions job summary and uploads the HTML/XML report with the test and lint diagnostics.

### Interpretation and threshold policy

This is coverage from debug JVM unit tests, including Robolectric. It is not instrumentation-test coverage and does not replace physical-device acceptance.

The first successful report establishes the measured baseline. Do not enforce a minimum percentage until the report has been inspected for source inclusion, non-zero execution data, and meaningful test coverage. After that, choose a threshold from the measured baseline and ratchet it upward; avoid a speculative threshold that can either block useful work or reward untested code.

## GitHub Code Quality availability

GitHub's separate **Code Quality** product is not enabled by this repository's existing CodeQL workflow. GitHub's current documentation says personal-account repositories cannot enable GitHub Code Quality; the repository must belong to an organization. Public repositories owned by organizations can use it without a paid plan, while private/internal repositories require GitHub Team or Enterprise Cloud with billing. AI-powered capabilities can also incur usage charges.

VolgaTrail currently belongs to the personal account `ErTapanJatakia`. Therefore, do not enable the ruleset's **Require code quality results** rule or represent it as an available free control for this repository. No organization migration or paid subscription is authorized by this implementation.

The existing free checks (Android Lint, CodeQL, tests, and Gitleaks) remain active. If repository ownership or plan eligibility changes later, re-evaluate GitHub Code Quality and its billing before enabling its ruleset gate.

## Coverage enforcement

No hard line-coverage minimum is enforced yet. First inspect a successful CI report and review the baseline. Any future minimum-coverage gate must consume the report produced by the same CI run and must fail closed when the report is missing or invalid.
