# VolgaTrail Offline Data Contract

This document captures the actual local-only storage, backup, encryption, lifecycle, accessibility, and test verification contract implemented in VolgaTrail.

## 1. Offline-Only Boundary
- Zero Android permissions declared in `app/src/main/AndroidManifest.xml` (no `INTERNET`, no broad storage permissions).
- Android automatic backup is disabled (`android:allowBackup="false"`).
- No cloud SDKs, networking libraries, accounts, analytics, advertising, or billing dependencies in `app/build.gradle.kts`.
- Import/export uses Android's zero-permission Storage Access Framework (`OpenDocument` / `CreateDocument`).

## 2. Local Persistence Layer
- **Travel data (`LocalTripStore` / `VolgaTrailDatabaseHelper`, SQLite schema v3):**
  - Core tables: `trips`, `itinerary_stops`, `expenses`, `packing_items`, `app_preferences`.
  - Structured trip-owned tables (FK `ON DELETE CASCADE` on `trip_id`): `itinerary_events`, `travel_segments`, `accommodations`, `travel_documents`, `emergency_contacts`, `trip_budgets`.
  - Linked `expenses.trip_id` uses `ON DELETE SET NULL`, preserving recorded expenses when a trip is deleted.
  - Legacy `SharedPreferences` records are migrated atomically on first open.
- **Appearance preferences (`ThemePreferences`, `volgatrail_appearance`):**
  - Stores active theme ID (validated against the 10 canonical Russia-inspired themes, falling back to `white_nights`), appearance mode (`SYSTEM` / `LIGHT` / `DARK`), and up to 5 recent trip IDs.
- **Ownership & Lifecycle:**
  - `VolgaTrailViewModel.Factory(applicationContext)` lazily creates `LocalTripStore` and `ThemePreferences` inside `create()`, so Activity recreation/rotation does not leak SQLite helpers.
  - `VolgaTrailViewModel.onCleared()` closes `LocalTripStore`.

## 3. Record ID Allocation Guarantees
- `LocalTripStore.nextRecordId(table)` is synchronized on `idAllocationLock`, validates `table` against a fixed 9-table allowlist (`trips`, `expenses`, `packing_items`, `itinerary_events`, `travel_segments`, `accommodations`, `travel_documents`, `emergency_contacts`, `trip_budgets`), rejects invalid or non-ID tables (`itinerary_stops`, `app_preferences`, arbitrary strings) with `IllegalArgumentException`, and checks against `Long.MAX_VALUE` overflow.
- Returns `maxOf(System.currentTimeMillis(), MAX(id) + 1L)` from SQLite so IDs remain above persisted rows after process restart and across trips.
- `VolgaTrailViewModel.nextRecordId(table, extraExistingIds)` layers an `AtomicLong` monotonic sequence over the SQLite floor so rapid cross-trip inserts in the same millisecond never collide on table-wide `PRIMARY KEY (id)`.

## 4. Backup, Restore & Integrity Behaviour
- **Plaintext format (`volgatrail-backup`, schemaVersion 2):** Strict UTF-8, bounded streams (10 MiB max, 1.5 MiB single-row preflight check), strict JSON type checks, optional `payloadSha256` verification, and atomic SQLite replacement inside a transaction (rollback on any failure).
- **Encrypted format (`VTB1`):** PBKDF2-HMAC-SHA256 (120,000 iterations, 16-byte random salt) + AES-256-GCM (12-byte random IV, 128-bit tag, header authenticated via AAD). Derived key bytes and `PBEKeySpec` are cleared in `finally` blocks.
- **Passphrase handling:**
  - Passphrase `CharArray` buffers stay in memory only (never stored in `SavedStateHandle` or `Bundle`) and are zeroed in `finally` blocks on success, failure, cancellation, or rejected concurrent calls.
  - `AEADBadTagException` maps to clear bilingual messages (`"Неверный пароль или повреждённый зашифрованный файл"` / `"Wrong passphrase or corrupted encrypted backup file"`) without echoing secret values.
- **Integrity report state:**
  - `verifyDatabaseIntegrity()` runs `PRAGMA integrity_check` and `PRAGMA foreign_key_check`.
  - Successful `importBackup()` clears `lastIntegrityReport = null` before calling `reloadAll()`. Failed imports preserve existing database rows and prior integrity state.
- **SAF Picker & concurrency safeguards:**
  - `AppearanceScreen` persists `pendingImportEncrypted` and `pickerInFlight` via `rememberSaveable` (no secrets serialized).
  - Cancellation (`uri == null`) resets `pickerInFlight = false` without triggering import.
  - Picker launch failures are caught and reported via Snackbar without crashing.
  - Encrypted export after OS process death (where in-memory `pendingExportPassword` was wiped) notifies the user to re-enter the passphrase instead of silently dropping the file.
  - `VolgaTrailViewModel` uses `AtomicBoolean` guards (`writeInProgress`, `backupInProgress`) released in `finally` blocks so rapid double-taps or duplicate callbacks cannot run concurrent writes/backups while failed attempts remain immediately retryable.

## 5. Accessibility Findings & Mitigations
- Added `heading()` semantics on `VolgaTrailTopBar` titles and `SectionHeader` titles.
- Added descriptive bilingual `contentDescription` on the `RU`/`EN` language toggle button.
- Scoped `semantics(mergeDescendants = true)` with `Role.Checkbox` and `stateDescription` to the inner checkbox+label row of `PackingScreen` (with `Checkbox.onCheckedChange = null`) so TalkBack has one checkbox stop while keeping trailing Edit and Remove `IconButton` controls separately focusable.
- Added `stateDescription` on the packing progress indicator and `LiveRegionMode.Polite` on `integrity_report_banner` and dialog validation errors; `LiveRegionMode.Assertive` on `ErrorBanner` and `BackupPassphraseDialog` errors.
- Added `Role.RadioButton` + `selected` semantics on `LanguageOptionCard` and `ThemeSwatchCard`.
- Enforced `heightIn(min = 48.dp)` on dialog dismiss buttons and `ErrorBanner` retry button.
- Added `ImeAction.Next` / `ImeAction.Done` keyboard actions across `BackupPassphraseDialog`, `VolgaTrailDialogs` (`TripEditorDialog`, `ExpenseEditorDialog`, `PackingItemDialog`), and `TripModuleDialogs` (`ItineraryEventDialog`, `TravelSegmentDialog`, `AccommodationDialog`, `DocumentDialog`, `EmergencyContactDialog`, `BudgetDialog`).
- Added 200% text-scale layout hardening: wrapped trip card actions (`FlowRow`), dynamic `TopAppBar` expanded height at elevated `fontScale`, single-column `AppearanceScreen` theme swatch cards at phone widths when `fontScale >= 1.6f`, and two-line wrapping on segmented/backup/language labels (verified via `ResponsiveFontScaleTest` at `fontScale = 2.0f`).
- Automated contrast tests verify `>= 4.5:1` ratio for key text/container pairs across all 10 themes in light and dark modes. This is an internal check, not formal WCAG certification.

## 6. Test Coverage & Reconciliation
- Active test sources live under `app/src/test/java/com/volgatrail/app/`:
  - `BackupValidationTest.kt` (38), `BrandedSplashAndLogoTest.kt` (6), `ComposeUiAcceptanceTest.kt` (6), `DestinationGuideTest.kt` (7), `IntegrationAuditTest.kt` (6), `LocalTripStoreTest.kt` (40), `ReliabilityHardeningTest.kt` (6), `ResponsiveFontScaleTest.kt` (1), `ResponsiveLayoutRegressionTest.kt` (2), `ThemePersistenceAndContrastTest.kt` (4), `TripManagementStateTest.kt` (4), `TripModelTest.kt` (27), `TripWorkspaceHelpersTest.kt` (7) — **154 debug / 154 release** tests passing across 13 test suites, 0 failed, 0 skipped, 0 `CloseGuard` warnings.
- Automated offline & APK boundary script: `scripts/verify_offline_and_metadata.sh` checks Gradle/source dependencies, merged manifests, `output-metadata.json`, and `apkanalyzer` APK metadata (`applicationId = com.volgatrail.app`, `versionName = 1.0.0`, `versionCode = 1`, `allowBackup="false"`, zero prohibited permissions).
- Note on historical count: An earlier Phase 1 report referenced 158 debug / 158 release tests. No git history or archived test list exists in this workspace, so that earlier count cannot be reconciled line-by-line against specific renamed or removed tests. Current suite results are reported directly from Gradle XML test outputs in each verification run.

## 7. Known Manual Acceptance Requirements (No Device/Emulator in CI)
- Physical/emulator verification of SAF `OpenDocument` and `CreateDocument` across Android 10–15 including cancelling the picker, selecting an invalid file, and killing/recreating the Activity while the picker is open.
- End-to-end TalkBack gesture traversal and visual inspection at 200% font scaling across all 10 themes in light and dark modes.
- Release APK signing and installation testing with the production keystore (intentionally excluded from this environment).
