# Contributing to VolgaTrail

Thank you for your interest in improving VolgaTrail. This guide explains how to propose changes while protecting the application's offline-first design, user privacy, Android reliability, and proprietary project ownership.

## Before you start

1. Read the [README](README.md) to understand the product and repository layout.
2. Read the [License](LICENSE). VolgaTrail is **All Rights Reserved**; public repository visibility does not grant a general right to reuse, redistribute, or create derivative works.
3. Read the [Security Policy](SECURITY.md) and [Code of Conduct](CODE_OF_CONDUCT.md).
4. For significant changes, open a discussion or issue first so scope and acceptance criteria can be agreed before implementation.

Submitting a pull request does not guarantee acceptance or grant permission to reuse VolgaTrail code outside the permissions provided in writing by the copyright holder. Do not submit code, assets, translations, or other material that you do not have the right to contribute.

## Project boundaries

VolgaTrail is an Android application for Russian domestic travel planning. Changes should remain relevant to that product.

Preserve these core constraints unless the maintainer explicitly approves a product-direction change:

- Offline-first operation; do not add a network dependency for core trip workflows.
- No account system, advertising, analytics, telemetry, cloud sync, or remote application backend.
- Do not add the Android INTERNET permission or network clients/SDKs without explicit approval and a documented privacy/security review.
- Store user-entered trip information locally and minimise data copied into exports.
- Keep Android system actions user initiated. For example, emergency contacts open the dialler for user review; the app must not silently place calls.
- Preserve Russian (ru-RU) and English (en-IN) coverage for user-facing changes.
- Preserve phone, landscape, tablet, system-bar, and large-text behaviour.
- Do not claim application-level encryption for the primary SQLite database. It relies on Android app sandboxing and OS storage encryption.
- Keep manual backup and restore behaviour explicit; do not silently upload or transmit backups.

## Development environment

Use JDK 17 and the repository's Gradle Wrapper. Use a compatible Android SDK installation for the configured Android Gradle Plugin and compile SDK.

~~~bash
git clone https://github.com/ErTapanJatakia/VolgaTrail.git
cd VolgaTrail

./gradlew test
./gradlew assembleDebug
~~~

Do not commit local build outputs, generated APKs, signing material, credentials, or machine-specific configuration.

## Suggested change workflow

1. Confirm the issue or agreed scope.
2. Create a focused branch from the current main branch. Suggested names:
   - feature/<short-description>
   - fix/<short-description>
   - docs/<short-description>
   - security/<short-description>
3. Make the smallest coherent change that solves the agreed problem.
4. Add or update tests and relevant documentation.
5. Run the applicable checks locally.
6. Open a pull request with the rationale, implementation summary, test evidence, privacy impact, and any known limitations.

Avoid combining unrelated refactors, feature work, and documentation-only changes in one pull request.

## Engineering and quality expectations

### Android and Kotlin

- Follow the existing Kotlin, Jetpack Compose, Material 3, and repository architecture.
- Keep state and persistence changes explicit and testable.
- Handle database migrations and backup compatibility deliberately.
- Avoid introducing unnecessary dependencies.
- Preserve minimum Android API support unless a change is approved and documented.
- Keep UI content clear of system bars, display cut-outs, and gesture navigation areas.

### Privacy and exports

- Collect or persist only information needed for the stated feature.
- Do not log real trip details, travel documents, booking references, emergency contacts, or passphrases.
- Review clipboard, Sharesheet, calendar, and file exports for unintended sensitive fields.
- Use synthetic data in tests and screenshots.
- Document any change to the local data model, retention, deletion, or backup format.

### Accessibility and localisation

- Provide meaningful labels, roles, state descriptions, headings, and focus behaviour.
- Preserve practical touch-target sizing and keyboard/switch discoverability.
- Check text at large font scales and compact widths.
- Keep Russian and English strings semantically equivalent.
- Treat WCAG 2.2 AA as the project's design and engineering target, not a certification claim.

## Tests and validation

Run the checks relevant to your change. At minimum, for Android code changes:

~~~bash
./gradlew test
./gradlew assembleDebug
~~~

Where applicable, also run the repository's lint, static-analysis, offline-boundary, metadata, dependency, and security workflows. CI checks are authoritative for the exact branch state.

For changes involving persistence or exports, add tests for validation, malformed input, restore safety, and privacy exclusions. For UI changes, add Compose/Robolectric coverage for semantics, navigation, responsive layouts, and both supported languages.

Physical-device checks should be requested only when a change materially affects device behaviour or introduces a new defect requiring focused verification. Do not ask users to repeat already accepted checks without a concrete reason.

## Pull request checklist

Before requesting review, confirm as applicable:

- [ ] The change matches an agreed VolgaTrail requirement.
- [ ] No unapproved network, account, analytics, advertising, or cloud dependency was introduced.
- [ ] No secrets, signing keys, keystores, real travel records, or personal data are committed.
- [ ] Russian and English UI text is complete and accurate.
- [ ] Accessibility semantics, large text, focus, and responsive layouts are considered.
- [ ] Exported/shared content does not expose excluded private trip data.
- [ ] Tests and documentation are updated.
- [ ] Relevant Gradle, lint, static-analysis, and security checks pass.
- [ ] Known limitations and follow-up work are clearly described.

## Security-sensitive changes

Do not disclose an exploitable vulnerability in a public issue or pull request. Follow [SECURITY.md](SECURITY.md) and use GitHub private vulnerability reporting. Do not attach real user backups, databases, identity documents, or credentials.

## Review and acceptance

The maintainer may request changes, additional tests, or clarification; may decline changes that conflict with the product constraints or licensing; and determines whether a pull request is accepted and merged. A passing CI run is necessary evidence, not an automatic approval.
