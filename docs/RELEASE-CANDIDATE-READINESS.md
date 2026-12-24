# VolgaTrail Release-Candidate Readiness

**Last updated:** 2026-12-24  
**Application:** `com.volgatrail.app`  
**Version:** `1.0.0` (versionCode `1`)  
**Release branch:** `feature/backend-local-database-export`  
**Pull request:** [#4 — Build offline SQLite backend with manual data portability](https://github.com/ErTapanJatakia/VolgaTrail/pull/4)  
**Prompt 9 audit head:** `9541231a419d77e73f9d41ea5628896df7ee9229`

This document separates repository/CI evidence from checks that still require release credentials or a physical Android device. A passing automated test suite is not a substitute for device acceptance.

## Verified repository and CI gates

| Gate | Evidence | Status |
|---|---|---|
| Android application identity | `app/build.gradle.kts`: namespace and applicationId are both `com.volgatrail.app` | PASS |
| Version identity | versionCode `1`, versionName `1.0.0` | PASS |
| Android SDK levels | minSdk `24`, targetSdk `35`, compileSdk `35` | PASS |
| Release signing configuration | Release signing reads keystore path/password/alias from environment variables; no credential values are stored in source | CONFIGURED IN CODE; SECRET AVAILABILITY NOT VERIFIED |
| Pinned CI toolchain | GitHub Actions run [#243](https://github.com/ErTapanJatakia/VolgaTrail/actions/runs/51456201806), then-current PR head `6962884d84b9a8d9967cc6bfbd88a21d7b3dc1ef): Temurin JDK 17 and Gradle 8.9 setup steps passed | PASS |
| Unit tests on pinned CI toolchain | Run #243 — `gradle test` completed successfully | PASS |
| Debug APK assembly | Run #243 — `gradle assembleDebug` completed successfully | PASS |
| Offline/local-data boundary | Run #243 — `scripts/verify-offline-boundary.sh` completed successfully | PASS |
| CI artifacts | Run #243 uploaded `VolgaTrail-debug` and `VolgaTrail-test-reports` | PASS |
| CI workflow path coverage | `android-ci.yml` now triggers for any workflow file change under `.github/workflows/**` | IMPLEMENTED; current validation run pending |
| PR governance | PR #4 remains open and unmerged | PRESERVED |

The latest local Google AI Studio report records 147 debug and 147 release unit/Robolectric tests passing, with `:app:assembleDebug` successful and `OFFLINE_CLEAN`. Those local counts are reported separately from the GitHub Actions run summary; do not infer the exact test count from the CI job status alone.

### Prompt 9 commits

- `7eb2741a37925c5b634fff05b8572ae04204dbc7` — add this release-readiness checklist.
- `e2ae5597536693004693e720d655a8716889715e` — add release APK identity, signature, and checksum verification.
- `f553ab1034348b9e9f6970d35d2e2cdd0d0c23d5` — make CI validate all workflow-file changes.
- `9541231a419d77e73f9d41ea5628896df7ee9229` — keep release verification evidence beside the APK in the downloadable artifact.

The current PR head's CI run [#248](https://github.com/ErTapanJatakia/VolgaTrail/actions/runs/51490781374) was pending at the time of this update. It must finish successfully before treating the Prompt 9 workflow edits as CI-validated.

## Release artifact gates

| Gate | Required evidence | Status |
|---|---|---|
| Release signing secrets | Repository Actions secrets named `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, and `ANDROID_KEY_PASSWORD` | NOT VERIFIED — secret values are intentionally not readable through this audit |
| Signed release build | Successful `android-release.yml` workflow run and downloadable release APK artifact | PENDING |
| APK package/version metadata | Release workflow now checks `com.volgatrail.app`, versionName `1.0.0`, versionCode `1` using `apkanalyzer` | IMPLEMENTED; PENDING EXECUTION |
| APK signature verification | Release workflow now runs `apksigner verify --verbose --print-certs` and retains the certificate SHA-256 fingerprint in the artifact evidence | IMPLEMENTED; PENDING EXECUTION |
| APK integrity record | Release workflow now generates a SHA-256 checksum for the signed APK and retains it in the artifact evidence | IMPLEMENTED; PENDING EXECUTION |
| Certificate continuity | Compare release APK signer SHA-256 fingerprint against the separately retained production certificate record | PENDING — do not rotate or replace the production key |

The debug APK is not a substitute for the production-signed release APK. Never paste keystore passwords, private key material, or base64 keystore contents into chat, source files, workflow logs, or issue comments.

## Physical-device / emulator acceptance

Complete these checks against the signed release APK and record device model, Android version, build identifier, result, and any defect:

- [ ] Airplane Mode launch and normal core navigation; verify no network dependency.
- [ ] Trip editor and module dialogs, keyboard/IME behavior, validation, save and dismissal on an approximately 411dp-wide device.
- [ ] Compact-screen Snackbar clearance; confirm bottom actions remain visible and reachable.
- [ ] Rotation, landscape navigation rail, and tablet layout.
- [ ] TalkBack traversal, meaningful labels/headings, focus order, and touch-target reachability.
- [ ] System Storage Access Framework: create/export, cancel, invalid file, import/restore, wrong passphrase, and recovery after Activity recreation.
- [ ] Encrypted backup export/import and plaintext JSON export/import using real document providers.
- [ ] Signed APK install/launch smoke test; confirm package is `com.volgatrail.app`.
- [ ] If migrating from an earlier `com.aistudio.volgatrail.vtra` installation, export its data there and import it into `com.volgatrail.app`; Android treats these as separate package identities.

Robolectric and Compose UI tests do not satisfy these physical acceptance items.

## Release controls

- Keep version `1.0.0` until the user explicitly approves a version change.
- Keep PR #4 open and unmerged until separately authorized.
- Do not create, replace, rotate, or disclose production signing credentials as part of this audit.
- Do not upload to RuStore or publish without explicit authorization.
- A successful signed build is a release-candidate artifact, not publication approval.

## Current assessment

**CI compatibility on the pinned Gradle 8.9 / JDK 17 toolchain is verified by run #243.** Prompt 9's workflow and documentation changes are committed to PR #4; run #248 is pending. The remaining release blockers are confirmation of the four Actions secrets through a controlled release workflow run, signed APK metadata/signature inspection, and physical-device/emulator acceptance.