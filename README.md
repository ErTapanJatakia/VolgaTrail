<div align="center">

<img src="assets/branding/volgatrail_logo_master.png" alt="VolgaTrail — Russian domestic travel companion" width="240" />

# VolgaTrail

### Your journeys across Russia. Organised offline.

**An offline-first Android travel companion for planning trips, keeping travel details together, and staying organised on the road.**

[![Android](https://img.shields.io/badge/Platform-Android-3DDC84?logo=android&logoColor=white)](https://www.android.com/)
[![Kotlin](https://img.shields.io/badge/Built%20with-Kotlin-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Jetpack Compose](https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/compose)
[![Offline first](https://img.shields.io/badge/Design-Offline--first-0B7285)](#privacy-and-offline-design)
[![License](https://img.shields.io/badge/License-All%20Rights%20Reserved-lightgrey)](LICENSE)

[Features](#what-you-can-do) · [Privacy](#privacy-and-offline-design) · [Accessibility](ACCESSIBILITY.md) · [Build](#build-from-source) · [Project policies](#project-policies)

</div>

---

## Discover VolgaTrail

VolgaTrail is a Russian domestic travel companion built for people who want their trip information organised without depending on an account, cloud service, or a persistent internet connection.

Plan a journey, organise stops and events, keep accommodation and transport details together, track expenses, prepare a packing list, and export selected information when you need to share or back it up. Core planning data stays on the device.

> **Product principle:** your travel plans should remain available when connectivity is limited or unavailable.

## What you can do

| Plan | Organise | Take it with you |
|---|---|---|
| Create trips with destinations and dates | Maintain structured itineraries and route stops | Share a selected itinerary through Android Sharesheet |
| Browse bundled destination guides | Store transport and accommodation details | Copy a privacy-conscious itinerary summary |
| Search the offline guide catalogue | Keep travel-document notes and emergency contacts | Export calendar events and packing lists |
| Add trip notes and route details | Track trip budgets and expenses in RUB | Export or restore a local backup |

### Travel planning, without the clutter

- **Trip management** — create and manage trips with destinations, dates, route notes, and destination notes.
- **Offline destination guides** — seven bundled bilingual guides for Moscow, Saint Petersburg, Kazan, Nizhny Novgorod, Yekaterinburg, Sochi, and Kaliningrad, with offline city and regional search.
- **Structured itinerary** — organise stops, scheduled events, and transport segments.
- **Travel details** — keep accommodation information, travel-document notes, and emergency contacts associated with a trip.
- **Packing checklist** — maintain a reusable packing list with saved completion state.
- **Budgets and expenses** — record expenses in Russian rubles, associate them with trips, and review totals.
- **Useful exports** — share or copy itinerary summaries, export planned stops and events for calendar use, and share packing-list information.
- **Local backup and restore** — create a manual JSON backup or an optional passphrase-protected encrypted backup.

### Thoughtful everyday experience

- Russian (ru-RU) and English (en-IN) interface options.
- Ten Russia-inspired themes, with light, dark, and system appearance options.
- Adaptive phone, landscape, and tablet layouts.
- Accessibility preferences including adjustable text scale, high contrast, reduced motion, enhanced focus outlines, and explicit status labels.
- Emergency contact numbers open in the Android dialler for review; VolgaTrail does not place calls automatically.

<details>
<summary><strong>How itinerary sharing protects private trip details</strong></summary>

The share/copy summary is deliberately limited to itinerary information. It excludes private notes, booking references, accommodation details, travel documents, emergency contacts, budgets, and expenses.

The calendar export is limited to planned stops, scheduled events, and transport timing. It does not export the excluded private trip details.

</details>

## Privacy and offline design

VolgaTrail is designed to operate without an account or a remote application backend.

- The Android app does not request the INTERNET permission.
- Trip records, packing progress, expenses, and preferences are stored locally in app-private storage.
- The primary SQLite database relies on Android's app sandbox and operating-system storage encryption; **it is not encrypted by VolgaTrail using SQLCipher or an equivalent app-level database encryption layer**.
- Android Auto Backup is disabled in the app manifest.
- Backup export is manual and user-initiated. Plain JSON backups are readable; optional .vtb1 backups are passphrase-protected using local cryptography.
- Files exported outside the app's private storage are under the user's control.
- No account, advertising SDK, analytics SDK, or cloud-sync service is part of the V1 app foundation.

Read the implementation-level [Privacy and Data-Flow Disclosure](docs/PRIVACY-DATA-FLOW.md) for the data inventory, storage boundaries, backup behaviour, and limitations.

## Accessibility

Accessibility is an engineering priority, not a badge-only exercise. The app includes adjustable text sizing, high-contrast mode, reduced-motion support, enhanced focus outlines, descriptive status labels, and responsive layouts.

The project uses **WCAG 2.2 Level AA as a design and engineering target**. This is not a claim of independent certification or a blanket assertion of full conformance. Automated checks and core device acceptance are documented separately from manual assistive-technology acceptance.

The project owner has confirmed completion and validation of TalkBack, Switch Access, Android magnification, and physical keyboard/D-pad checks for the accepted tested build. This is owner-confirmed testing, not independent certification.

- [Accessibility Statement](ACCESSIBILITY.md)
- [Accessibility implementation record](docs/ACCESSIBILITY-IMPLEMENTATION.md)
- [Accessibility test results and acceptance record](docs/ACCESSIBILITY-TEST-RESULTS.md)

## Build from source

### Requirements

- JDK 17
- Android SDK compatible with the project's configured Android Gradle Plugin and compile SDK
- Git

Use the repository's Gradle Wrapper so the Gradle version is consistent with CI.

~~~bash
git clone https://github.com/ErTapanJatakia/VolgaTrail.git
cd VolgaTrail

./gradlew test
./gradlew assembleDebug
~~~

The debug APK is generated at:

~~~text
app/build/outputs/apk/debug/app-debug.apk
~~~

The debug APK is intended for development and testing; it is not a production distribution package.

### Project technology

- **Language:** Kotlin
- **UI:** Jetpack Compose and Material 3
- **Persistence:** app-private SQLite plus local preferences
- **Minimum Android version:** API 24 (Android 7.0)
- **JVM toolchain:** JDK 17

## Repository map

| Path | Purpose |
|---|---|
| app/ | Android application source, resources, and tests |
| assets/branding/ | VolgaTrail master logo and accessibility badge artwork |
| docs/ | Implementation records, privacy/data-flow details, quality gates, and release evidence |
| config/ | Static-analysis configuration |
| .github/workflows/ | CI and security automation |
| index.html, styles.css, script.js | Preserved legacy Roamora static-page prototype; not part of the Android app build |
| SOURCE-README.md | Original prototype learning notes |

The Android application is the active product. The original Roamora HTML/CSS/JavaScript prototype is retained as legacy source material and is not the Android application.

## Project policies

- [License — All Rights Reserved](LICENSE)
- [Security Policy](SECURITY.md)
- [Code of Conduct](CODE_OF_CONDUCT.md)
- [Contributing Guide](CONTRIBUTING.md)
- [Accessibility Statement](ACCESSIBILITY.md)

## Current project status

VolgaTrail is under active development and release preparation. The repository contains the Android application source, automated quality/security workflows, implementation documentation, and release-readiness records. A successful source build or CI run does not by itself mean that a production-signed release has been approved or published.

For current engineering gates and evidence, see [Release Candidate Readiness](docs/RELEASE-CANDIDATE-READINESS.md). Do not treat a debug APK as a production release.

## Credits and ownership

VolgaTrail is developed and maintained by **Er. Tapan Jatakia**.

The project is proprietary. No permission to copy, redistribute, modify, or create derivative works is granted by making this repository publicly viewable. See [LICENSE](LICENSE) for the governing notice.

---

<div align="center">

**Plan thoughtfully. Travel confidently. Stay organised offline.**

</div>
