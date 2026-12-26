# VolgaTrail

**An offline-first Russian domestic travel companion for Android.**

VolgaTrail is being developed in this repository using the existing Roamora project as its starting point. The Android application is the active product; the original static Roamora travel-page prototype is retained unchanged as legacy source material.

## Product direction

- **Application:** VolgaTrail
- **Android application ID:** `com.volgatrail.app`
- **Technology:** Kotlin, Jetpack Compose, Material 3
- **Default language:** Russian (`ru-RU`); English (`en-IN`) is available in-app
- **Storage:** Local device storage; core features work offline
- **Copyright:** All Rights Reserved

## Initial V1 foundation

- Create and manage trips with destination, dates, route notes and destination notes
- Maintain a reusable packing checklist with saved completion state
- Record trip expenses in Russian rubles, link them to trips and view totals
- Browse seven bundled bilingual destination guides with offline city and regional search
- Maintain structured itineraries, transport segments, accommodation, travel documents, emergency contacts and trip budgets
- Share or copy a bilingual, privacy-conscious itinerary summary through Android Sharesheet or clipboard
- Open saved emergency contact numbers in Android's dialer for user-reviewed calling, without direct-call permission
- Export only planned stops, scheduled events and transport timing; private notes, booking references, accommodation details, documents, emergency contacts, budgets and expenses are excluded
- Export and restore local backups, including optional passphrase-protected encrypted backups
- Use ten Russia-inspired themes, accessibility preferences and adaptive phone/tablet layouts

The offline guide catalogue covers Moscow, Saint Petersburg, Kazan, Nizhny Novgorod, Yekaterinburg, Sochi and Kaliningrad. Guide notes are evergreen planning prompts; schedules, prices and access rules must be checked separately.

## Build

The project uses JDK 17 and the repository's checksum-pinned Gradle Wrapper. Always use the wrapper so local builds match CI.

```bash
./gradlew test
./gradlew assembleDebug
```

The debug APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.

GitHub Actions validates debug/release compilation and tests, lint, offline boundaries, APK metadata, static analysis and dependency/security scans. Production signing uses a VolgaTrail-specific keystore held only in GitHub Actions secrets; private signing material must never be committed.

## Privacy and offline operation

The initial application requests no network permission and stores user-entered trip information, packing progress and expenses locally. Android automatic backup is disabled in the application manifest. No account, analytics SDK, advertising SDK or paid backend is part of the V1 foundation.

## Legacy source preservation

The original Roamora HTML/CSS/JavaScript prototype and its source README are intentionally retained. They are not part of the Android build and are not deleted as part of this migration.

## Publication preparation

RuStore listing copy, final icon artwork, support contact and release signing will be finalized closer to publication. Physical device acceptance and screenshot production are excluded from this 10-app sprint.
