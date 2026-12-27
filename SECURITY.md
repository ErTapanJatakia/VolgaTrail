# Security Policy

VolgaTrail is an offline-first Android travel-planning application. Security reports are welcome, especially reports involving local data handling, backup and restore, Android platform integration, dependency vulnerabilities, build/release integrity, or unintended network behaviour.

## Supported versions

Security fixes are prioritised for:

- The latest published VolgaTrail release, when a release is available.
- The current development branch (main).

Older development builds may no longer receive fixes. Please reproduce a finding on the latest available build before reporting it where practical.

## Reporting a vulnerability privately

**Please do not publish exploitable vulnerabilities, proof-of-concept exploit code, or sensitive reproduction details in public issues or pull requests.**

Use GitHub's **Report a vulnerability** feature from the repository's **Security** tab to submit a private vulnerability report:

https://github.com/ErTapanJatakia/VolgaTrail/security

If GitHub private vulnerability reporting is unavailable, contact the maintainer through the contact route published on the maintainer's GitHub profile. Do not send secrets or real travel records in an initial message.

Include, where possible:

- A concise description of the issue and its security impact.
- The affected VolgaTrail version, commit, Android version/API level, and device model.
- Reproduction steps and a minimal proof of concept using synthetic data.
- The relevant component or file, if known.
- Any suggested mitigation or fix.
- Whether the issue is reproducible on the latest main build.

## What is in scope

Examples of in-scope areas include:

- Unauthorised access to or unintended disclosure of another app's or user's local data.
- Data corruption, unsafe restore behaviour, or backup-encryption implementation defects.
- Sensitive information unexpectedly included in itinerary, calendar, packing-list, or clipboard exports.
- Unexpected network access or introduction of an unapproved network-dependent SDK.
- Android component, intent, file-handling, or permission weaknesses.
- Dependency, build-tool, CI, signing, or release-pipeline vulnerabilities that affect VolgaTrail.
- Material accessibility or privacy defects that create a security-relevant exposure.

The absence of an account or remote backend does not make local security findings out of scope.

## Please do not include real personal data

VolgaTrail may contain sensitive travel information. Never include any of the following in a report:

- Real itineraries, travel dates, route history, or location records.
- Identity documents, passport details, booking references, or accommodation confirmations.
- Real emergency-contact details, phone numbers, or personal notes.
- Passwords, passphrases, private keys, keystores, access tokens, or GitHub Actions secrets.
- Unredacted backups or database files from a real device.

Use synthetic trips, fictional contacts, and test backup files instead. Redact screenshots, logs, and device identifiers where they are not essential.

## Response and coordinated disclosure

The maintainer will review reports and respond as reasonably practicable. Acknowledgement, triage, remediation, and disclosure timing depend on severity, reproducibility, maintainer availability, and the complexity of the fix; no fixed response-time or remediation SLA is promised.

Please allow a reasonable opportunity to investigate and coordinate a fix before public disclosure. The maintainer may request additional information or coordinate a public advisory once users can take appropriate action.

## Security design context

The Android application is designed to work offline and currently does not request the Android INTERNET permission. User trip data is stored in app-private SQLite storage and local preferences. The primary SQLite database is **not encrypted by an application-level database encryption layer**; it relies on Android's app sandbox and operating-system storage encryption.

Manual backup export is user initiated. Plain JSON backups are not encrypted. Optional .vtb1 backups use a passphrase-protected encrypted format. Exported files outside app-private storage are outside the application's control.

These design details are context, not a guarantee that the application is free from vulnerabilities. See [Privacy and Data-Flow Disclosure](docs/PRIVACY-DATA-FLOW.md) and [Offline Data Contract](docs/OFFLINE-DATA-CONTRACT.md) for implementation details.
