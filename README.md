# VolgaTrail

**An offline-first Russian domestic travel companion for Android.**

VolgaTrail is being developed in this repository using the existing Roamora project as its starting point. The Android application is the active product; the original static Roamora travel-page prototype is retained unchanged as legacy source material.

## Product direction

- **Application:** VolgaTrail
- **Android application ID:** `com.volgatrail.app`
- **Technology:** Kotlin, Jetpack Compose, Material 3
- **Default language:** Russian (`ru-RU`); English (`en-IN`) is available in-app
- **Storage:** Local SQLite database; user-controlled JSON export/import; core features work offline
- **Synchronization:** None — no accounts, cloud services, or background sync
- **Copyright:** All Rights Reserved

## Initial V1 foundation

- Create and manage trips with destination, dates, route notes and destination notes
- Maintain structured daily itinerary events with dates, times, locations and ordering
- Record transport legs (train, bus, flight, ferry, car or other), booking references and journey details
- Track accommodation, address, stay dates and booking references
- Keep trip-specific travel-document metadata and expiry reminders (not document scans or ID numbers)
- Store emergency contacts for each trip
- Set a trip budget and calculate actual spend, remaining amount and over-budget status
- Maintain a reusable packing checklist with saved completion state
- Record trip expenses in Russian rubles, link them to trips and view totals
- Browse seven bundled bilingual destination guides with offline city and regional search
- Persist trip, checklist and expense data in a local SQLite database
- Migrate existing V1 SharedPreferences JSON data into SQLite on first database creation
- Export and import a versioned JSON backup through a user-selected document location
- Preserve structured travel records in backups and validate cross-record references before transactional restore
- Adaptive Compose layouts for phone and tablet form factors

The initial offline guide catalogue covers Moscow, Saint Petersburg, Kazan, Nizhny Novgorod, Yekaterinburg, Sochi and Kaliningrad. Guide notes are evergreen planning prompts; schedules, prices and access rules must be checked separately. Itinerary sharing remains a future expansion item.

## Build

The project uses JDK 17, Android Gradle Plugin 8.7.3 and Gradle 8.9.

```bash
gradle test
gradle assembleDebug
```

The debug APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.

GitHub Actions runs a focused Android test/build workflow for relevant changes. Release signing will be configured separately with a VolgaTrail-specific keystore and GitHub Actions secrets; private signing material must never be committed.

## Privacy and offline operation

The application requests no network permission and stores user-entered trip information, packing progress, preferences, expenses and structured travel records in a local SQLite database. Existing SharedPreferences data is migrated on first database creation; existing schema version 1 installations receive a data-preserving version 3 migration, including trip-scoped query indexes. Users can explicitly export or import a versioned JSON backup using Android document locations (backend APIs are implemented; settings UI integration is part of the subsequent Google AI Studio phase). Imports validate records and relationships before a transactional replacement. Version 1 backups remain importable. Standard JSON backups are plaintext and should be saved only to trusted locations. An optional password-protected backup format is also implemented using authenticated AES-256-GCM encryption; users must retain the password because it cannot be recovered. The live SQLite database is app-private but is not application-level encrypted at rest. Android automatic backup is disabled. No account, analytics SDK, advertising SDK or paid backend is part of the V1 foundation.

See [Offline Data Contract](docs/OFFLINE-DATA-CONTRACT.md) for the schema, record ownership, validation and portability rules.

## Legacy source preservation

The original Roamora HTML/CSS/JavaScript prototype and its source README are intentionally retained. They are not part of the Android build and are not deleted as part of this migration.

## Publication preparation

RuStore listing copy, final icon artwork, support contact and release signing will be finalized closer to publication. Physical device acceptance and screenshot production are excluded from this 10-app sprint.
