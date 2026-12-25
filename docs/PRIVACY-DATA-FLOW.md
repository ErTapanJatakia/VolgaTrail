# VolgaTrail — Privacy & Data-Flow Disclosure

**Last Updated:** 24 December 2026  
**Application ID:** `com.volgatrail.app` · **Version:** `1.0.0` (`versionCode = 1`)  
**Languages:** Russian (`ru-RU`) and English (`en-IN`)  
**Note:** This document describes the factual implementation of VolgaTrail's source code. It is not legal certification or an independent legal review.

---

## 1. Data Categories Stored

VolgaTrail stores only data entered by the user plus minimal local UI preferences:

- **Trips & Route Stops (`trips`, `itinerary_stops`):** Trip name, destination, start/end dates, notes, and ordered route stop strings.
- **Itinerary Events (`itinerary_events`):** Title, date, start/end times, location, notes, and ordering position.
- **Travel Segments (`travel_segments`):** Type, provider, origin, destination, departure/arrival timestamps, booking reference, notes, and ordering position.
- **Accommodations (`accommodations`):** Name, address, check-in/check-out dates, confirmation code, phone, and notes.
- **Travel Documents (`travel_documents`):** Title, document type, issuer, expiry date, and notes.
- **Emergency Contacts (`emergency_contacts`):** Name, relationship, phone, and notes.
- **Budgets & Expenses (`trip_budgets`, `expenses`):** Planned currency/amount per trip, expense title, amount (`> 0`), and optional trip link.
- **Packing List (`packing_items`):** Item label and packed flag (`0` or `1`).
- **Preferences (`app_preferences` & `volgatrail_appearance` SharedPreferences):** Language toggle (`ru-RU` / `en-IN`), selected Russia-inspired theme ID, appearance mode (`system` / `light` / `dark`), up to five recently viewed trip IDs, and five device-local accessibility preferences (`a11y_text_scale_percent`, `a11y_high_contrast`, `a11y_reduced_motion`, `a11y_enhanced_focus_outlines`, `a11y_explicit_status_labels`). The accessibility preferences are **excluded from exported trip backups**.

No account credentials, advertising identifiers, analytics profiles, device location history, or contact-book imports are stored.

## 2. Local Storage Architecture

- **Primary Database:** App-private SQLite file `volgatrail.db` (schema version 3, managed by `VolgaTrailDatabaseHelper`).
- **Encryption Clarification:** The primary SQLite database is **not** encrypted by the application itself (no SQLCipher). It relies on Android's app-private sandbox and operating-system storage encryption.
- **UI & Accessibility Preferences:** Stored in app-private `SharedPreferences` (`volgatrail_appearance`, `MODE_PRIVATE`). Legacy migration preferences are retired after migration. Accessibility preferences remain strictly device-local and are never written into `volgatrail-backup.json` / `.vtb1` exports.
- **Android Auto Backup:** Disabled via `android:allowBackup="false"` in `AndroidManifest.xml`.

## 3. Network Boundary & Third-Party Interaction

- **Manifest Permissions:** Zero `<uses-permission>` declarations (`INTERNET`, location/GPS, camera, microphone, contacts, Bluetooth, and broad storage access are not requested). Only AndroidX's internal `com.volgatrail.app.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` appears in the merged manifest.
- **Dependencies:** Only AndroidX/Compose UI and Lifecycle libraries are declared in `app/build.gradle.kts`. There are no networking clients (Retrofit, Ktor, OkHttp), cloud SDKs, ads, analytics, or telemetry libraries.
- **User-Initiated External Actions:** Data can leave the app only when the user explicitly acts:
  - Manual backup export via Android's Storage Access Framework (`CreateDocument` / `OpenDocument`).
  - Copy-to-clipboard actions in trip module screens or as fallback when launching contact links.
  - External contact links shared across the Privacy Policy and Accessibility Statement screens (`mailto:` via `ACTION_SENDTO`, `tel:` via `ACTION_DIAL`, and `https://linktr.ee/ertapanjatakia` via `ACTION_VIEW`), plus the device Accessibility shortcut (`Settings.ACTION_ACCESSIBILITY_SETTINGS`).

## 4. Backup & Export Behaviour

- **Manual Only:** Initiated strictly by the user via Android's system file picker.
- **Plain JSON (`volgatrail-backup.json`):** Unencrypted, human-readable export.
- **Encrypted Format (`volgatrail-backup.vtb1`):** Optional passphrase-protected envelope encrypted locally via `BackupEncryption` (PBKDF2-HMAC-SHA256, 120,000 iterations, 16-byte random salt, 256-bit derived encryption material, AES-GCM, 12-byte random IV, and 128-bit authentication tag, with header integrity verified via associated data). Cannot be recovered without the passphrase.
- **Restore Behaviour:** Atomically replaces local records on the device inside a database transaction after validation.
- **External Copies:** Files saved outside app-private storage (Downloads, SD card, third-party cloud folders) are outside VolgaTrail's control.

## 5. Data Retention & Deletion Behaviour

- Users can edit or delete individual trips, structured module records, expenses, and packing items at any time.
- Deleting a trip cascades (`ON DELETE CASCADE`) to `itinerary_stops`, `itinerary_events`, `travel_segments`, `accommodations`, `travel_documents`, `emergency_contacts`, and `trip_budgets`. Linked `expenses` are detached (`ON DELETE SET NULL`) and remain until deleted separately.
- Uninstalling VolgaTrail or clearing app storage in Android Settings removes the app-private SQLite database and preferences. Exported backup files outside app storage remain until the user deletes them.

## 6. Children & Younger Travellers

VolgaTrail collects no server-side personal data, performs no profiling or tracking, and does not independently verify age or identity. The in-app Privacy Policy uses accessible language and encourages younger travellers to involve a parent or guardian before entering sensitive travel details or exporting backup files.

## 7. Known Privacy Limitations

- The primary SQLite database is protected by Android OS sandboxing and device encryption, not an in-app passphrase lock.
- Exported plain JSON files are readable by anyone with access to those files.
- Encrypted `.vtb1` backups cannot be restored if the user forgets the passphrase.
- VolgaTrail is not a substitute for official travel documents, dedicated password managers, or formal legal/compliance guarantees.

## 8. Publisher & Contact Information

**Developer and Support Team**
- Name: Er. Tapan Jatakia (C.Eng.)
- Email (Russia): `ertapanjatakia@yandex.com`
- Email (regions except Russia): `tapan_ditu_17.20@outlook.com`
- Phone: `+91 9664332984`
- Website: `https://linktr.ee/ertapanjatakia`

**Data Protection Officer (DPO)**
- Name: Er. Tapan Jatakia (C.Eng.)
- Email: `cyber.litigation.advisor@gmail.com`
- Phone: `+91 9664332984`
- Website: `https://linktr.ee/ertapanjatakia`
