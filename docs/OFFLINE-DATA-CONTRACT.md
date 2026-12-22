# VolgaTrail offline data contract

## Storage and network boundary

- Application records are stored in the app-private SQLite database `volgatrail.db`. SQLite `secure_delete` is enabled as defence-in-depth for deleted cell content; it is not encryption or a guarantee of forensic sanitisation.
- The app does not need an account, network connection, remote API, or synchronisation service.
- Backup and restore are explicit user actions against a document URI selected through Android's Storage Access Framework.
- Android automatic backup is disabled. A backup exists only where the user deliberately saves it.
- This release's JSON backup is **not encrypted**. Users should save it to a trusted location and avoid sharing it publicly. A SHA-256 payload checksum detects accidental corruption or incomplete edits, but it is not encryption and does not authenticate the backup against deliberate tampering.

## Record ownership

Every itinerary event, transport segment, accommodation, travel-document metadata record, emergency contact and trip budget belongs to one trip. Deleting a trip cascades deletion of those trip-owned records. Existing expenses are deliberately retained but detached from the deleted trip.

Travel-document records are metadata only. Do not store passport numbers, identity-document scans, payment-card data, or other highly sensitive document contents in these fields.

## Backup format

- Format identifier: `volgatrail-backup`
- Current schema version: `2`
- Character encoding: UTF-8 JSON
- New exports include a SHA-256 checksum over the payload; import verifies it when present. Older backups without a checksum remain importable.
- Import size limit: 10 MiB
- Schema version 1 backups remain importable; records introduced in version 2 are treated as empty when absent.
- Import validates the complete dataset before it opens the replacement transaction.
- Replacement is atomic at the SQLite transaction level. A failed write rolls back rather than leaving a partially imported dataset.
- Restore reports imported counts for each record category.

The backup contains preferences, trips and their ordered stops, expenses, packing checklist, itinerary events, travel segments, accommodation records, travel-document metadata, emergency contacts and budgets.

## Data validation

- Trip dates and date-only travel fields use strict `YYYY-MM-DD`.
- Itinerary times use 24-hour `HH:MM`.
- Monetary amounts must be finite and positive.
- Trip references must resolve to a trip in the same imported dataset.
- Record IDs must be positive and unique within their record type.
- Currency codes use three uppercase letters.

## Migration

The first database creation migrates the existing `volgatrail_local` SharedPreferences values for trips, expenses, packing and language preference. Existing SQLite schema version 1 installations receive the additional travel tables through the version 2 migration; existing records are retained.
