# VolgaTrail offline data contract

## Storage and network boundary

- Application records are stored in the app-private SQLite database `volgatrail.db`.
- The app does not need an account, network connection, remote API, or synchronisation service.
- Backup and restore are explicit user actions against a document URI selected through Android's Storage Access Framework.
- URI exports finish database reads, validation, serialization and (for encrypted backups) encryption before opening the destination. This protects an existing document from failures in those preparation steps. A provider I/O failure after opening or during writing can still leave a truncated or partial destination; the Storage Access Framework does not offer a portable atomic-replace guarantee. Prefer exporting to a new document and retain the previous known-good backup until the new file has been verified.
- Export serializes the complete snapshot before opening the selected destination, avoiding premature truncation if database reads or serialization fail.
- Android automatic backup is disabled. A backup exists only where the user deliberately saves it.
- The current Storage Access Framework JSON export remains **plaintext** and includes personal travel details. Users should save it to a trusted location and avoid sharing it publicly. A SHA-256 payload checksum detects accidental corruption or incomplete edits, but it is not encryption and does not authenticate the backup against deliberate tampering.
- An optional password-protected backup path is now integrated at the storage layer through `exportEncryptedTo` and `importEncryptedFrom`, including stream overloads suitable for Storage Access Framework adapters. The existing plaintext JSON `exportTo`/`importFrom` path remains available for compatibility and is not password-protected. The UI must clearly distinguish the two choices.

## Local presentation preferences

- The selected Russia-inspired theme is stored locally in the SQLite `app_preferences` table under the `theme` key. The default is `white_nights`; only the ten supported theme identifiers are accepted by the storage API.
- Theme selection survives application restarts and does not change trip, itinerary, expense or other travel records.
- Theme selection is a device-local presentation preference and is intentionally not included in portable backup payloads. Language preference and packing-list initialisation state remain the preferences currently preserved by backup and restore.

## At-rest data protection boundary

The SQLite database is stored in the Android app-private sandbox, and Android automatic backup is disabled. **The database itself is not application-level encrypted at rest.** Device-level file encryption and the Android app sandbox provide platform protections, but they are not a substitute for database encryption against a compromised or unlocked device. Password-protected export encrypts only the exported backup; it does not encrypt the live SQLite database. Do not store passport numbers, identity-document scans, payment-card data, account credentials or other high-impact secrets in VolgaTrail records. Users should protect the device with a secure screen lock and keep exported backups in trusted storage.

## Record ownership

Every itinerary event, transport segment, accommodation, travel-document metadata record, emergency contact and trip budget belongs to one trip. Deleting a trip cascades deletion of those trip-owned records. Existing expenses are deliberately retained but detached from the deleted trip.

Travel-document records are metadata only. Do not store passport numbers, identity-document scans, payment-card data, or other highly sensitive document contents in these fields.

## Backup format

- Format identifier: `volgatrail-backup`
- Current schema version: `2`
- Character encoding: UTF-8 JSON
- New exports include a SHA-256 checksum over the payload; import verifies it when present. Older backups without a checksum remain importable.
- Backup size limit: 10 MiB for both plaintext and encrypted exports/imports. Exports reject oversized snapshots before writing output; URI-based plaintext and encrypted exports complete snapshot validation (and encrypted-envelope generation) before opening a destination that may be truncated. A single SQL aggregate query checks individual row size against CursorWindow safety limits and aggregate UTF-8 text size; a database whose text payload alone exceeds the limit is rejected before records are materialised.
- Plaintext and authenticated encrypted stream imports use strict UTF-8 decoding; malformed or unmappable byte sequences are rejected before JSON parsing or database replacement.
- Bounded stream readers tolerate zero-progress bulk reads by falling back to a single-byte read, preventing a stalled import loop; interrupted or oversized streams fail before database replacement. Encryption/decryption stream APIs reject passwords shorter than eight characters before consuming the input. Interrupted input streams are also covered by regression tests: encryption and decryption do not write any bytes to their output streams until the complete bounded input has been read (and, for decryption, authenticated). A downstream output-provider failure can still leave a partial destination after writing begins; retain a previous known-good backup until a new export is verified.
- Backup snapshots are read within a single SQLite read transaction so concurrent writes cannot produce a mixed-time export.
- The on-demand integrity diagnostic runs SQLite's structural and foreign-key checks inside one transaction, so both result sets describe the same database snapshot even if another thread is attempting writes.
- Backup generation loads the trip collection once and reads each trip-owned category with one ordered bulk query per category, rather than issuing six category queries per trip. Bulk ordering is by trip ID (the trip primary-key/rowid order) followed by the same stable category-specific keys used by trip-scoped loaders. All reads remain inside the same SQLite read transaction, preserving a consistent snapshot and the established backup record order.
- Trip list loading uses one ordered `LEFT JOIN` for trips and itinerary stops rather than issuing one stop query per trip; this avoids N+1 database round trips while preserving trip row order, stop position order and trips with no stops.
- The backup preserves both language preference and whether the packing list was explicitly initialised; older backups without that preference retain the historical restore default.
- Plaintext stream export/import overloads are available to document adapters; the Android document-URI methods delegate to the same bounded stream implementation.
- Schema version 1 backups remain importable; records introduced in version 2 are treated as empty when absent.
- Import validates the complete dataset before it opens the replacement transaction.
- `previewBackup` and `previewEncryptedBackup` authenticate (for encrypted files), parse and fully validate a backup without writing to SQLite; they return per-category record counts so the UI can present a restore summary and request confirmation before calling the corresponding import method.
- Replacement is atomic at the SQLite transaction level. A failed write rolls back rather than leaving a partially imported dataset.
- Restore reports imported counts for each record category.

The backup contains preferences, trips and their ordered stops, expenses, packing checklist, itinerary events, travel segments, accommodation records, travel-document metadata, emergency contacts and budgets.

## Data validation

- Trip dates and date-only travel fields use strict `YYYY-MM-DD`.
- Itinerary times use 24-hour `HH:MM`.
- Optional travel-segment departure and arrival values use local ISO date-time `YYYY-MM-DDTHH:MM`; invalid calendar dates/times and arrival-before-departure are rejected.
- Monetary amounts must be finite and positive.
- Trip references must resolve to a trip in the same imported dataset.
- Record IDs must be positive and unique within their record type. Ordered itinerary and transport positions must be non-negative whole integers; event time ranges, accommodation date ranges, contact phone-length limits and positive finite budget amounts are validated before replacement.
- Backup numeric fields must be actual JSON numbers, not numeric strings; IDs and ordering positions must be whole values within their supported integer ranges, and monetary values must be finite before domain validation. Required and optional text fields must be JSON strings, and boolean fields must be JSON booleans; the importer does not coerce strings, numbers or other JSON types into these values. If a payload checksum is supplied, it must be exactly 64 hexadecimal characters and must match the canonical payload digest; a malformed or empty declared checksum is rejected.
- List queries use stable ID tie-breakers where user-visible ordering fields can be equal; transport segments are ordered by position and then ID, so repeated loads do not depend on SQLite's incidental row order. Trip-scoped query indexes cover itinerary date/time, transport position, document expiry, accommodation check-in and emergency-contact name ordering.
- Currency codes must be recognised by the Android runtime's ISO 4217 currency catalogue, in addition to matching the three-letter uppercase syntax; unknown codes such as `ZZZ` are rejected by domain validation and the `LocalTripStore` save/import boundaries. A budget in a backup must include an explicit `currencyCode`; import never guesses a default currency for a missing field.

## Migration

The first database creation migrates the existing `volgatrail_local` SharedPreferences values for trips, expenses, packing and language preference. Migration is fail-closed: malformed source JSON, present-but-invalid optional fields, non-array stop collections, non-string or blank stop entries, non-positive record IDs, invalid trip names/destinations/dates, blank expense descriptions, non-finite or non-positive expense amounts, blank packing labels, or relational/constraint failures abort SQLite creation, and the original preferences remain available for repair and retry. A migration-complete marker is committed in the same SQLite transaction as the imported rows. Only after SQLiteOpenHelper reports a successfully opened database are the migrated legacy preference keys retired; if that preference cleanup cannot be committed, the source remains available and cleanup can be retried on a later open. Existing SQLite schema version 1 installations receive the additional travel tables through the version 3 migration; existing records are retained. Existing version 2 installations receive the accommodation and emergency-contact indexes through the version 3 migration.

## Transactional record ownership

Every trip-scoped save operation verifies that its parent trip exists using the same SQLite connection and inside the same SQLite write transaction that replaces the child records. Expense ownership validation follows the same rule and batches large ID sets below SQLite's bind-parameter limit. Unknown parent IDs are rejected before existing child rows are replaced, and any subsequent write failure rolls back the transaction. This prevents a concurrent trip deletion or replacement from making a pre-transaction ownership check stale; SQLite foreign-key constraints remain the final integrity guard.

## Protected backup engineering

`BackupEncryption` provides a versioned binary envelope with authenticated header and ciphertext, a random 128-bit salt, a random 96-bit GCM nonce, AES-256-GCM authentication, and PBKDF2-HMAC-SHA256 key derivation. Passwords must be at least eight characters. Decryption rejects malformed headers, unsupported versions, KDF iteration counts outside the supported 100,000–600,000 range, wrong passwords and modified ciphertext. Regression tests verify both lower and upper KDF bounds and confirm that failed stream authentication leaves any pre-existing destination bytes unchanged. The encrypted path authenticates the complete envelope before releasing plaintext to the parser; the parser validates the full backup before the existing transactional database replacement. Wrong passwords, modified ciphertext and malformed payloads therefore do not begin a restore transaction. Import read buffers, bounded stream backing storage, encryption intermediates and temporary byte arrays are cleared on success and failure paths. Encrypted-envelope assembly uses a bounded wipeable accumulator rather than `ByteArrayOutputStream`, so its backing storage is cleared after the caller-owned envelope copy is produced; the accumulator also wipes superseded backing arrays immediately when growing, rather than relying on garbage collection to reclaim old copies. JVM strings and parsed JSON objects are immutable or runtime-managed, so their in-memory contents cannot be reliably zeroized; this is best-effort buffer hygiene, not a guarantee of complete process-memory erasure.

## CI test dependency resolution

Robolectric fetches Android framework `android-all` jars at test runtime using its own HTTP client; Gradle's normal dependency repository declarations do not control that separate downloader. Unit-test JVMs therefore receive the `robolectric.dependency.repo.url` and `robolectric.dependency.repo.id` system properties and use the same Google-hosted Maven Central mirror configured for Gradle dependencies. This affects build-time tests only. It does not add an application network permission, runtime endpoint, account, backend or synchronisation service, and it does not change VolgaTrail's offline application boundary.

## Phase 1 backend acceptance checklist

The backend is considered ready for the UI integration phase only after the following checks are complete on the final feature-branch commit:

- [x] CI unit-test suite passes: 158 debug unit tests and 158 release unit tests, with zero failures, errors or skipped tests (workflow run 51453980923).
- [x] Debug APK assembles and is retained as a CI artifact; the artifact ZIP digest and extracted APK SHA-256 were independently verified (workflow run 51453980923).
- [x] Offline-boundary verification passes against the source and merged Android manifests (workflow run 51453980923).
- [x] `verifyDatabaseIntegrity()` reports `integrity_check = ok` and no foreign-key violations after a representative full-category encrypted restore (regression test in `LocalTripStoreTest`).
- [x] Version 1-to-3 and version 2-to-3 database migrations, plus version 1 backup compatibility, remain covered by regression tests.
- [x] Plaintext and password-protected backup/restore paths have round-trip and validation regression coverage across the supported record categories and preserved preferences.
- [x] The ten supported theme identifiers are allowlisted, and the selected theme persists after reopening the local store.
- [x] Wrong passwords, authentication failures, malformed UTF-8, invalid checksums, invalid references and oversized payloads are covered by fail-closed regression tests.
- [x] Present-but-malformed optional backup collections, nested itinerary-stop arrays and preferences are rejected rather than silently imported as empty/default values.
- [x] CI concurrency is configured with `cancel-in-progress: false`, so an active verification run is not cancelled by a newer push.
- [x] Physical-device acceptance: user confirmed successful installation and runtime smoke testing on a real Android phone, and explicitly confirmed the device-layout acceptance checks covering status/navigation-bar insets, cutouts, portrait/landscape behaviour and bottom-of-content reachability.
- [x] Merge, production signing, store upload and publication remain separate gates and are not implied by backend acceptance.

### Recorded verification evidence

- Final application-code verification commit at this checkpoint: `e095e56feda5aa4c41b9faa100a2949946d538b1`.
- Latest Phase 1 documentation/acceptance commit before recording physical acceptance: `73a1c6ff9227b73125b118ac8836d976ebe522bf`.
- GitHub Actions run `51453980923` — all test, APK assembly and offline-boundary steps passed for application-code commit `e095e56`.
- GitHub Actions run `51455493072` — all unit-test, APK assembly, offline-boundary and artifact-upload steps passed for documentation commit `73a1c6f`.
- Debug and release test reports each record 158 tests, 0 failures, 0 errors and 0 skipped.
- Debug APK artifact: `VolgaTrail-debug`; artifact SHA-256: `8e6a664e513d50a36bcb52c202f4eb4d83a793a50554f8a5524c4bf804c13e40`.
- Extracted `app-debug.apk` SHA-256: `2d6fe5161ea90d85509f5aef67d8a036feea57d131c0b4dd3a0c75c7e2f234ca`.
- Physical-device and layout acceptance: user confirmation received 2026-12-24. This is user-acceptance evidence, not a claim that CI executed physical-device tests.
- These checks establish Phase 1 backend and device-acceptance readiness; they do not establish production signing, merge approval or store publication.

The UI handoff must expose plaintext and password-protected export as distinct choices, explain that plaintext exports contain personal travel data, and never claim that the live database is application-level encrypted.