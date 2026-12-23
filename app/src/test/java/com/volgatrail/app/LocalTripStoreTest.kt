package com.volgatrail.app

import android.content.Context
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class LocalTripStoreTest {
    private lateinit var context: Context
    private lateinit var store: LocalTripStore

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        context.deleteDatabase("volgatrail.db")
        context.getSharedPreferences("volgatrail_local", Context.MODE_PRIVATE)
            .edit().clear().commit()
        store = LocalTripStore(context)
    }

    @After
    fun tearDown() {
        store.close()
        context.deleteDatabase("volgatrail.db")
        context.getSharedPreferences("volgatrail_local", Context.MODE_PRIVATE)
            .edit().clear().commit()
    }

    @Test
    fun tripOwnedTablesDeclareCascadeForeignKeysAndQueryIndexes() {
        // Force SQLiteOpenHelper to create or migrate the schema before inspecting it.
        // Opening the raw Context database first would create an empty file and bypass
        // the helper's onCreate/onUpgrade callbacks, making PRAGMA inspect no tables.
        store.loadTrips()
        val db = context.openOrCreateDatabase("volgatrail.db", Context.MODE_PRIVATE, null)
        try {
            val ownedTables = listOf(
                "itinerary_events", "travel_segments", "accommodations",
                "travel_documents", "emergency_contacts", "trip_budgets"
            )
            ownedTables.forEach { table ->
                val hasCascadeTripForeignKey = db.rawQuery("PRAGMA foreign_key_list($table)", null).use { cursor ->
                    var found = false
                    while (cursor.moveToNext()) {
                        if (cursor.getString(cursor.getColumnIndexOrThrow("table")) == "trips" &&
                            cursor.getString(cursor.getColumnIndexOrThrow("on_delete")).equals("CASCADE", true)
                        ) found = true
                    }
                    found
                }
                assertTrue("$table must cascade when its owning trip is deleted", hasCascadeTripForeignKey)
            }

            val expectedIndexes = mapOf(
                "itinerary_events" to "idx_itinerary_trip_date",
                "travel_segments" to "idx_transport_trip_position",
                "travel_documents" to "idx_documents_trip_expiry",
                "accommodations" to "idx_accommodations_trip_checkin",
                "emergency_contacts" to "idx_contacts_trip_name"
            )
            expectedIndexes.forEach { (table, expectedIndex) ->
                val exists = db.rawQuery("PRAGMA index_list($table)", null).use { cursor ->
                    var found = false
                    while (cursor.moveToNext()) {
                        if (cursor.getString(cursor.getColumnIndexOrThrow("name")) == expectedIndex) found = true
                    }
                    found
                }
                assertTrue("Expected query index $expectedIndex on $table", exists)
            }
        } finally {
            db.close()
        }
    }

    @Test
    fun versionTwoDatabaseReceivesNewTripScopedIndexesDuringUpgrade() {
        store.saveTrips(listOf(Trip(2101L, "Preserved v2 trip", "Kazan", "", "", "")))
        store.saveAccommodations(2101L, listOf(Accommodation(2102L, 2101L, "Existing hotel", "Centre")))
        store.saveEmergencyContacts(2101L, listOf(EmergencyContact(2103L, 2101L, "Existing host", "Local", "+79990000000")))
        store.close()
        val legacyDb = context.openOrCreateDatabase("volgatrail.db", Context.MODE_PRIVATE, null)
        legacyDb.execSQL("DROP INDEX IF EXISTS idx_accommodations_trip_checkin")
        legacyDb.execSQL("DROP INDEX IF EXISTS idx_contacts_trip_name")
        legacyDb.version = 2
        legacyDb.close()

        val upgraded = LocalTripStore(context)
        try {
            upgraded.loadTrips()
            assertEquals("Preserved v2 trip", upgraded.loadTrips().single().name)
            assertEquals("Existing hotel", upgraded.loadAccommodations(2101L).single().name)
            assertEquals("Existing host", upgraded.loadEmergencyContacts(2101L).single().name)
            val db = context.openOrCreateDatabase("volgatrail.db", Context.MODE_PRIVATE, null)
            try {
                assertEquals(3, db.version)
                val expected = mapOf(
                    "accommodations" to "idx_accommodations_trip_checkin",
                    "emergency_contacts" to "idx_contacts_trip_name"
                )
                expected.forEach { (table, indexName) ->
                    val exists = db.rawQuery("PRAGMA index_list($table)", null).use { cursor ->
                        var found = false
                        while (cursor.moveToNext()) {
                            if (cursor.getString(cursor.getColumnIndexOrThrow("name")) == indexName) found = true
                        }
                        found
                    }
                    assertTrue("Upgrade must create $indexName on $table", exists)
                }
            } finally {
                db.close()
            }
        } finally {
            upgraded.close()
        }
    }

    @Test
    fun transportOrderingUsesIdAsStableTieBreakerForEqualPositions() {
        store.saveTrips(listOf(Trip(990L, "Ordering", "Kazan", "", "", "")))
        store.saveTravelSegments(990L, listOf(
            TravelSegment(992L, 990L, TravelSegmentType.BUS, origin = "B", destination = "C", position = 1),
            TravelSegment(991L, 990L, TravelSegmentType.TRAIN, origin = "A", destination = "B", position = 1)
        ))

        assertEquals(listOf(991L, 992L), store.loadTravelSegments(990L).map { it.id })
    }

    @Test
    fun aggregateOversizedBackupIsRejectedBeforeRowsAreMaterialisedOrOutputIsOpened() {
        val oversizedNotes = "x".repeat(1_100_000)
        store.saveTrips((1L..10L).map { id ->
            Trip(id, "Trip $id", "Destination", "", "", oversizedNotes)
        })
        val destination = java.io.ByteArrayOutputStream().apply {
            write("existing destination".toByteArray(Charsets.UTF_8))
        }

        try {
            store.exportTo(destination)
            throw AssertionError("Aggregate text larger than the backup limit must be rejected")
        } catch (_: IllegalArgumentException) {
            // SQL preflight rejects the aggregate before loading large records or writing output.
        }

        assertEquals("existing destination", destination.toString("UTF-8"))
    }

    @Test
    fun backupSizePreflightCountsUnassignedExpenseTextBeforeMaterialisingRows() {
        store.saveTrips(listOf(Trip(502L, "Valid trip", "Kazan", "", "", "")))
        store.saveExpenses(listOf(Expense(503L, "Valid expense", 10.0, null)))
        val db = context.openOrCreateDatabase("volgatrail.db", Context.MODE_PRIVATE, null)
        try {
            // trip_id is intentionally nullable for unassigned expenses. Its
            // text payload must still be counted by the aggregate preflight.
            db.execSQL(
                "UPDATE expenses SET title = ? WHERE id = 503",
                arrayOf("y".repeat(1_600_000))
            )
        } finally {
            db.close()
        }

        val destination = java.io.ByteArrayOutputStream().apply {
            write("keep-me".toByteArray(Charsets.UTF_8))
        }
        val failure = runCatching { store.exportTo(destination) }.exceptionOrNull()
        assertTrue("Oversized nullable-row data must fail the SQL preflight", failure is IllegalArgumentException)
        assertEquals("keep-me", destination.toString("UTF-8"))
    }

    @Test
    fun individuallyOversizedBackupRowIsRejectedBeforeOutputChanges() {
        store.saveTrips(listOf(Trip(501L, "Initially valid", "Kazan", "", "", "")))
        val db = context.openOrCreateDatabase("volgatrail.db", Context.MODE_PRIVATE, null)
        try {
            // Bypass model-level text limits to verify the SQL preflight catches
            // an individually oversized row before any export output is written.
            db.execSQL(
                "UPDATE trips SET name = ? WHERE id = 501",
                arrayOf("x".repeat(1_600_000))
            )
        } finally {
            db.close()
        }

        val destination = java.io.ByteArrayOutputStream().apply {
            write("existing destination".toByteArray(Charsets.UTF_8))
        }
        try {
            store.exportTo(destination)
            throw AssertionError("An individually oversized row must be rejected")
        } catch (_: IllegalArgumentException) {
            // The per-row CursorWindow guard must run before row materialisation.
        }
        assertEquals("existing destination", destination.toString("UTF-8"))
    }

    @Test
    fun backupDigestIsStableAndDetectsPayloadChanges() {
        val original = """{"format":"volgatrail-backup","schemaVersion":2,"trips":[]}"""
        val changed = """{"format":"volgatrail-backup","schemaVersion":2,"trips":[{"id":1}]}"""

        assertEquals(backupPayloadSha256(original), backupPayloadSha256(original))
        assertTrue(backupPayloadSha256(original) != backupPayloadSha256(changed))
        assertEquals(64, backupPayloadSha256(original).length)
    }

    @Test
    fun tripLoadingPreservesTripAndStopOrderingAcrossEmptyAndPopulatedTrips() {
        // Trip IDs are INTEGER PRIMARY KEY values and therefore define rowid order.
        val expected = listOf(
            Trip(12L, "Second", "Perm", "", "", "", emptyList()),
            Trip(27L, "Third", "Ufa", "", "", "", listOf("Airport")),
            Trip(31L, "First", "Kazan", "", "", "", listOf("Station", "Hotel", "Museum"))
        )
        store.saveTrips(expected)

        assertEquals(expected, store.loadTrips())
    }

    @Test
    fun tripEditsPreserveLinkedExpensesAndTripRemovalDetachesThem() {
        val trip = Trip(1L, "Volga weekend", "Kazan", "", "", "Initial note", listOf("Kremlin"))
        store.saveTrips(listOf(trip))
        store.saveExpenses(listOf(Expense(10L, "Train", 2500.0, trip.id)))

        store.saveTrips(listOf(trip.copy(notes = "Updated note")))

        assertEquals("Updated note", store.loadTrips().single().notes)
        assertEquals(1L, store.loadExpenses().single().tripId)

        store.saveTrips(emptyList())

        assertEquals(null, store.loadExpenses().single().tripId)
    }

    @Test
    fun russianThemePreferenceUsesAllowlistAndPersistsAcrossStoreReopen() {
        assertEquals("white_nights", store.loadTheme())

        val supportedThemes = listOf(
            "white_nights", "kremlin_ruby", "baikal_ice", "siberian_taiga",
            "northern_aurora", "golden_ring", "volga_sunset", "caucasus",
            "hermitage_emerald", "arctic_expedition"
        )
        supportedThemes.forEach { themeId ->
            store.saveTheme(themeId)
            assertEquals(themeId, store.loadTheme())
        }

        val rejected = runCatching { store.saveTheme("unknown_theme") }.exceptionOrNull()
        assertTrue("Unknown theme IDs must be rejected", rejected is IllegalArgumentException)
        assertEquals("arctic_expedition", store.loadTheme())

        val reopenedStore = LocalTripStore(context)
        try {
            assertEquals("arctic_expedition", reopenedStore.loadTheme())
        } finally {
            reopenedStore.close()
        }
    }

    @Test
    fun packingAndLanguagePreferencesPersistInSqlite() {
        store.savePacking(listOf(PackingItem(1L, "Passport", true)))
        store.saveEnglish(true)

        val reopenedStore = LocalTripStore(context)

        assertTrue(reopenedStore.hasSavedPackingList())
        assertEquals(listOf(PackingItem(1L, "Passport", true)), reopenedStore.loadPacking())
        assertTrue(reopenedStore.loadEnglish())
        reopenedStore.close()
    }

    @Test
    fun firstLaunchDefaultPackingChecklistCanBeSavedAndReloaded() {
        val defaults = initialPackingItems(emptyList(), hasSavedList = false)
        store.savePacking(defaults)

        assertEquals(defaults, store.loadPacking())
        assertTrue(store.hasSavedPackingList())
    }

    @Test
    fun legacySharedPreferencesAreMigratedOnFirstDatabaseCreation() {
        val legacy = context.getSharedPreferences("volgatrail_local", Context.MODE_PRIVATE)
        legacy.edit()
            .putString(
                "trips",
                """[{"id":7,"name":"Old trip","destination":"Sochi","start":"2026-08-01","end":"2026-08-03","notes":"Legacy note","stops":["Beach"]}]"""
            )
            .putString(
                "expenses",
                """[{"id":8,"title":"Hotel","amount":4200.0,"tripId":7}]"""
            )
            .putString(
                "packing",
                """[{"id":9,"label":"Tickets","packed":true}]"""
            )
            .putBoolean("english", true)
            .commit()

        val migrated = LocalTripStore(context)

        assertEquals("Old trip", migrated.loadTrips().single().name)
        assertEquals(listOf("Beach"), migrated.loadTrips().single().itineraryStops)
        assertEquals(7L, migrated.loadExpenses().single().tripId)
        assertEquals(PackingItem(9L, "Tickets", true), migrated.loadPacking().single())
        assertTrue(migrated.loadEnglish())
        assertTrue(migrated.hasSavedPackingList())
        // Source preferences are retired only after SQLite has committed the migration.
        assertFalse(legacy.contains("trips"))
        assertFalse(legacy.contains("expenses"))
        assertFalse(legacy.contains("packing"))
        assertFalse(legacy.contains("english"))
        migrated.close()
    }

    @Test
    fun malformedLegacyPreferencesAbortMigrationWithoutDiscardingSourceData() {
        val legacy = context.getSharedPreferences("volgatrail_local", Context.MODE_PRIVATE)
        legacy.edit().putString("trips", "[{malformed").commit()

        val failed = LocalTripStore(context)
        try {
            failed.loadTrips()
            throw AssertionError("Malformed legacy JSON must abort database creation")
        } catch (_: org.json.JSONException) {
            // The migration must fail closed instead of creating a partial database.
        } finally {
            failed.close()
        }

        assertEquals("[{malformed", legacy.getString("trips", null))
        legacy.edit().putString("trips", "[]").commit()

        val retried = LocalTripStore(context)
        try {
            assertTrue(retried.loadTrips().isEmpty())
        } finally {
            retried.close()
        }

        // A repaired retry must finish the migration lifecycle and retire every
        // legacy key, not merely the malformed trips payload.
        assertFalse(legacy.contains("trips"))
        assertFalse(legacy.contains("expenses"))
        assertFalse(legacy.contains("packing"))
        assertFalse(legacy.contains("english"))
    }

    @Test
    fun malformedLegacyItineraryStopsAbortMigrationAndRemainRepairable() {
        store.close()
        val legacy = context.getSharedPreferences("volgatrail_local", Context.MODE_PRIVATE)
        val malformed = """[{"id":71,"name":"Legacy trip","destination":"Kazan","stops":"not-an-array"}]"""
        legacy.edit().putString("trips", malformed).commit()

        val failed = LocalTripStore(context)
        try {
            failed.loadTrips()
            throw AssertionError("A present non-array legacy stops value must abort migration")
        } catch (_: Exception) {
            // JSON type errors and validation errors both abort migration without consuming the source.
        } finally {
            failed.close()
        }

        assertEquals(malformed, legacy.getString("trips", null))
        legacy.edit().putString(
            "trips",
            """[{"id":71,"name":"Legacy trip","destination":"Kazan","stops":["Station"]}]"""
        ).commit()

        val retried = LocalTripStore(context)
        try {
            assertEquals(listOf("Station"), retried.loadTrips().single().itineraryStops)
        } finally {
            retried.close()
        }
        assertFalse(legacy.contains("trips"))
    }

    @Test
    fun malformedLegacyStopElementsAbortMigrationWithoutLosingSource() {
        store.close()
        val legacy = context.getSharedPreferences("volgatrail_local", Context.MODE_PRIVATE)
        val malformedCases = listOf(
            """[{"id":72,"name":"Legacy trip","destination":"Kazan","stops":[7]}]""",
            """[{"id":72,"name":"Legacy trip","destination":"Kazan","stops":[" "]}]""",
            """[{"id":72,"name":"Legacy trip","destination":"Kazan","stops":null}]"""
        )

        malformedCases.forEach { malformed ->
            context.deleteDatabase("volgatrail.db")
            legacy.edit().clear().putString("trips", malformed).commit()
            val failed = LocalTripStore(context)
            try {
                failed.loadTrips()
                throw AssertionError("Malformed legacy stop data must abort migration")
            } catch (_: Exception) {
                // JSON type errors and validation errors must both preserve the legacy source.
            } finally {
                failed.close()
            }
            assertEquals("Failed migration must preserve its source", malformed, legacy.getString("trips", null))
        }

        val repaired = """[{"id":72,"name":"Legacy trip","destination":"Kazan","stops":["Station"]}]"""
        legacy.edit().putString("trips", repaired).commit()
        val retried = LocalTripStore(context)
        try {
            assertEquals(listOf("Station"), retried.loadTrips().single().itineraryStops)
        } finally {
            retried.close()
        }
        assertFalse(legacy.contains("trips"))
    }

    @Test
    fun lateLegacyMigrationConstraintFailureRollsBackAllRowsAndCanBeRetried() {
        store.close()
        val legacy = context.getSharedPreferences("volgatrail_local", Context.MODE_PRIVATE)
        val trips = """[{"id":81,"name":"Legacy journey","destination":"Kazan","start":"","end":"","notes":"preserve me","stops":["Station"]}]"""
        val invalidExpenses = """[{"id":82,"title":"Rail fare","amount":-1.0,"tripId":81}]"""
        legacy.edit()
            .putString("trips", trips)
            .putString("expenses", invalidExpenses)
            .putString("packing", """[{"id":83,"label":"Passport","packed":true}]""")
            .putBoolean("english", true)
            .commit()

        val failed = LocalTripStore(context)
        try {
            failed.loadTrips()
            throw AssertionError("A late SQLite constraint failure must abort legacy migration")
        } catch (_: Exception) {
            // The expense constraint fails after the trip and its stop have been inserted.
        } finally {
            failed.close()
        }

        assertEquals(trips, legacy.getString("trips", null))
        assertEquals(invalidExpenses, legacy.getString("expenses", null))
        assertTrue(legacy.contains("packing"))
        assertTrue(legacy.getBoolean("english", false))

        // The SQLiteOpenHelper creation transaction must have rolled back every row,
        // not just the category that failed, so the repaired source can be retried.
        legacy.edit()
            .putString("expenses", """[{"id":82,"title":"Rail fare","amount":1200.0,"tripId":81}]""")
            .commit()
        val retried = LocalTripStore(context)
        try {
            assertEquals("Legacy journey", retried.loadTrips().single().name)
            assertEquals(listOf("Station"), retried.loadTrips().single().itineraryStops)
            assertEquals(Expense(82L, "Rail fare", 1200.0, 81L), retried.loadExpenses().single())
            assertEquals(PackingItem(83L, "Passport", true), retried.loadPacking().single())
            assertTrue(retried.loadEnglish())
            assertTrue(retried.hasSavedPackingList())
            assertTrue(retried.verifyDatabaseIntegrity().isHealthy)
        } finally {
            retried.close()
        }

        assertFalse(legacy.contains("trips"))
        assertFalse(legacy.contains("expenses"))
        assertFalse(legacy.contains("packing"))
        assertFalse(legacy.contains("english"))
    }

    @Test
    fun legacyMigrationRejectsWrongRootCollectionTypesAndPreservesAllSourceKeys() {
        store.close()
        val legacy = context.getSharedPreferences("volgatrail_local", Context.MODE_PRIVATE)
        val malformedCases = listOf(
            mapOf("trips" to """{"id":91}"""),
            mapOf("expenses" to """{"id":92}"""),
            mapOf("packing" to """{"id":93}""")
        )

        malformedCases.forEach { invalid ->
            context.deleteDatabase("volgatrail.db")
            legacy.edit().clear()
                .putString("trips", invalid["trips"] ?: """[{"id":91,"name":"Valid","destination":"Kazan"}]""")
                .putString("expenses", invalid["expenses"] ?: "[]")
                .putString("packing", invalid["packing"] ?: "[]")
                .putBoolean("english", true)
                .commit()

            val failed = LocalTripStore(context)
            try {
                failed.loadTrips()
                throw AssertionError("Legacy collections must be JSON arrays")
            } catch (_: Exception) {
                // Root-type mismatch must abort the SQLiteOpenHelper creation transaction.
            } finally {
                failed.close()
            }

            invalid.forEach { (key, value) ->
                assertEquals("Malformed $key source must remain available", value, legacy.getString(key, null))
            }
            assertTrue(legacy.contains("english"))
        }

        legacy.edit().clear()
            .putString("trips", """[{"id":91,"name":"Recovered","destination":"Kazan"}]""")
            .putString("expenses", "[]")
            .putString("packing", "[]")
            .putBoolean("english", true)
            .commit()
        val retried = LocalTripStore(context)
        try {
            assertEquals("Recovered", retried.loadTrips().single().name)
            assertTrue(retried.loadEnglish())
            assertTrue(retried.verifyDatabaseIntegrity().isHealthy)
        } finally {
            retried.close()
        }
        assertFalse(legacy.contains("trips"))
        assertFalse(legacy.contains("expenses"))
        assertFalse(legacy.contains("packing"))
        assertFalse(legacy.contains("english"))
    }

    @Test
    fun legacyMigrationRejectsOrphanExpenseReferencesAndRetriesAfterRepair() {
        store.close()
        val legacy = context.getSharedPreferences("volgatrail_local", Context.MODE_PRIVATE)
        val trips = """[{"id":101,"name":"Legacy trip","destination":"Moscow"}]"""
        val orphanExpense = """[{"id":102,"title":"Unlinked fare","amount":900.0,"tripId":404}]"""
        legacy.edit()
            .putString("trips", trips)
            .putString("expenses", orphanExpense)
            .putString("packing", "[]")
            .commit()

        val failed = LocalTripStore(context)
        try {
            failed.loadTrips()
            throw AssertionError("Migration must not retain expenses with missing trip owners")
        } catch (_: Exception) {
            // SQLite foreign-key enforcement must abort the complete migration.
        } finally {
            failed.close()
        }
        assertEquals(trips, legacy.getString("trips", null))
        assertEquals(orphanExpense, legacy.getString("expenses", null))

        legacy.edit()
            .putString("expenses", """[{"id":102,"title":"Linked fare","amount":900.0,"tripId":101}]""")
            .commit()
        val retried = LocalTripStore(context)
        try {
            assertEquals("Legacy trip", retried.loadTrips().single().name)
            assertEquals(Expense(102L, "Linked fare", 900.0, 101L), retried.loadExpenses().single())
            assertTrue(retried.verifyDatabaseIntegrity().isHealthy)
        } finally {
            retried.close()
        }
        assertFalse(legacy.contains("trips"))
        assertFalse(legacy.contains("expenses"))
        assertFalse(legacy.contains("packing"))
    }

    @Test
    fun legacyMigrationRejectsInvalidDomainRecordsAndAllowsRepair() {
        store.close()
        val legacy = context.getSharedPreferences("volgatrail_local", Context.MODE_PRIVATE)

        fun assertRejectedAndRepair(
            invalidTrips: String,
            invalidExpenses: String,
            invalidPacking: String,
            repairedTrips: String,
            repairedExpenses: String,
            repairedPacking: String
        ) {
            context.deleteDatabase("volgatrail.db")
            legacy.edit().clear()
                .putString("trips", invalidTrips)
                .putString("expenses", invalidExpenses)
                .putString("packing", invalidPacking)
                .putBoolean("english", true)
                .commit()

            val failed = LocalTripStore(context)
            try {
                failed.loadTrips()
                throw AssertionError("Invalid legacy domain records must abort migration")
            } catch (_: Exception) {
                // The entire first-open transaction must fail closed.
            } finally {
                failed.close()
            }

            assertEquals(invalidTrips, legacy.getString("trips", null))
            assertEquals(invalidExpenses, legacy.getString("expenses", null))
            assertEquals(invalidPacking, legacy.getString("packing", null))
            assertTrue(legacy.contains("english"))

            legacy.edit()
                .putString("trips", repairedTrips)
                .putString("expenses", repairedExpenses)
                .putString("packing", repairedPacking)
                .commit()
            val repaired = LocalTripStore(context)
            try {
                assertTrue(repaired.verifyDatabaseIntegrity().isHealthy)
            } finally {
                repaired.close()
            }
            assertFalse(legacy.contains("trips"))
            assertFalse(legacy.contains("expenses"))
            assertFalse(legacy.contains("packing"))
            assertFalse(legacy.contains("english"))
        }

        val validTrips = """[{"id":201,"name":"Recovered","destination":"Kazan"}]"""
        assertRejectedAndRepair(
            """[{"id":201,"name":"","destination":"Kazan"}]""",
            "[]", "[]",
            validTrips, "[]", "[]"
        )
        assertRejectedAndRepair(
            validTrips,
            """[{"id":202,"title":"","amount":500.0,"tripId":201}]""",
            "[]",
            validTrips, """[{"id":202,"title":"Rail fare","amount":500.0,"tripId":201}]""", "[]"
        )
        assertRejectedAndRepair(
            validTrips, "[]",
            """[{"id":203,"label":"   ","packed":false}]""",
            validTrips, "[]", """[{"id":203,"label":"Passport","packed":false}]"""
        )
    }

    @Test
    fun newInstallationDoesNotClaimThatAnEmptyPackingListWasSaved() {
        assertFalse(store.hasSavedPackingList())
        assertTrue(store.loadPacking().isEmpty())
    }
    @Test
    fun structuredTravelRecordsPersistAndRemainScopedToTheirTrip() {
        store.saveTrips(listOf(
            Trip(101L, "Kazan", "Kazan", "2027-05-01", "2027-05-03", ""),
            Trip(102L, "Sochi", "Sochi", "", "", "")
        ))
        store.saveItinerary(101L, listOf(
            ItineraryEvent(1L, 101L, "Kremlin visit", "2027-05-02", "10:00", "12:00", "Kazan Kremlin", position = 0)
        ))
        store.saveTravelSegments(101L, listOf(
            TravelSegment(1L, 101L, TravelSegmentType.TRAIN, "Railway", "Moscow", "Kazan",
                "2027-05-01T08:00", "2027-05-01T18:00", "ABC123")
        ))
        store.saveAccommodations(101L, listOf(
            Accommodation(1L, 101L, "Volga Hotel", "Kazan", "2027-05-01", "2027-05-03", "HOTEL42")
        ))
        store.saveTravelDocuments(101L, listOf(
            TravelDocument(1L, 101L, "Rail ticket", "Ticket", "Railway", "2027-05-01", "Keep accessible")
        ))
        store.saveEmergencyContacts(101L, listOf(
            EmergencyContact(1L, 101L, "Local contact", "Host", "+79990000000")
        ))
        store.saveTripBudget(TripBudget(1L, 101L, "RUB", 25000.0))

        assertEquals("Kremlin visit", store.loadItinerary(101L).single().title)
        assertEquals(TravelSegmentType.TRAIN, store.loadTravelSegments(101L).single().type)
        assertEquals("Volga Hotel", store.loadAccommodations(101L).single().name)
        assertEquals("Rail ticket", store.loadTravelDocuments(101L).single().title)
        assertEquals("+79990000000", store.loadEmergencyContacts(101L).single().phone)
        assertEquals(25000.0, store.loadTripBudget(101L)?.plannedAmount ?: 0.0, 0.001)
        assertTrue(store.loadItinerary(102L).isEmpty())
    }

    @Test
    fun deletingTripCascadesItsTravelPlanningRecordsAndBudget() {
        store.saveTrips(listOf(Trip(201L, "Trip", "Kazan", "", "", "")))
        store.saveItinerary(201L, listOf(ItineraryEvent(2L, 201L, "Museum", "2027-06-01")))
        store.saveTravelSegments(201L, listOf(
            TravelSegment(2L, 201L, TravelSegmentType.BUS, origin = "A", destination = "B")
        ))
        store.saveAccommodations(201L, listOf(
            Accommodation(3L, 201L, "Volga Hotel", checkInDate = "2027-06-01")
        ))
        store.saveTravelDocuments(201L, listOf(
            TravelDocument(4L, 201L, "Rail ticket", documentType = "Ticket")
        ))
        store.saveEmergencyContacts(201L, listOf(
            EmergencyContact(5L, 201L, "Local host", phone = "+79990000000")
        ))
        store.saveTripBudget(TripBudget(2L, 201L, "RUB", 1000.0))

        store.saveTrips(emptyList())

        assertTrue(store.loadItinerary(201L).isEmpty())
        assertTrue(store.loadTravelSegments(201L).isEmpty())
        assertTrue(store.loadAccommodations(201L).isEmpty())
        assertTrue(store.loadTravelDocuments(201L).isEmpty())
        assertTrue(store.loadEmergencyContacts(201L).isEmpty())
        assertEquals(null, store.loadTripBudget(201L))
    }

    @Test
    fun invalidTravelRecordsAndUnknownTripReferencesAreRejected() {
        store.saveTrips(listOf(Trip(301L, "Trip", "Kazan", "", "", "")))
        val invalid = ItineraryEvent(3L, 301L, "Invalid date", "2027-02-30")
        assertTrue(invalid.validationError() != null)
        try {
            store.saveItinerary(999L, emptyList())
            throw AssertionError("Unknown trip should be rejected")
        } catch (_: IllegalArgumentException) {
            // Expected: no orphan travel records can be written.
        }
    }

    @Test
    fun tripBudgetRequiresPositiveFiniteAmountAndValidCurrency() {
        assertTrue(TripBudget(1L, 1L, "rub", 100.0).validationError() != null)
        assertTrue(TripBudget(1L, 1L, "ZZZ", 100.0).validationError() != null)
        assertTrue(TripBudget(1L, 1L, "RUB", Double.NaN).validationError() != null)
        assertEquals(null, TripBudget(1L, 1L, "RUB", 100.0).validationError())
    }

    @Test
    fun persistenceBoundaryRejectsUnrecognisedBudgetCurrencyWithoutReplacingSavedBudget() {
        store.saveTrips(listOf(Trip(302L, "Budget validation", "Kazan", "", "", "")))
        val valid = TripBudget(10L, 302L, "RUB", 15000.0)
        store.saveTripBudget(valid)

        try {
            store.saveTripBudget(TripBudget(11L, 302L, "ZZZ", 20000.0))
            throw AssertionError("Unknown ISO 4217 currency must not cross the persistence boundary")
        } catch (_: IllegalArgumentException) {
            // Expected: invalid budget data is rejected before any database write.
        }

        assertEquals(valid, store.loadTripBudget(302L))
    }

    @Test
    fun failedTripReplacementRollsBackDeletedAndPartiallyInsertedRows() {
        store.saveTrips(listOf(Trip(303L, "Original trip", "Sochi", "", "", "")))
        val db = context.openOrCreateDatabase("volgatrail.db", Context.MODE_PRIVATE, null)
        db.execSQL(
            "CREATE TRIGGER fail_test_trip BEFORE INSERT ON trips " +
                "WHEN NEW.name = 'FAIL' BEGIN SELECT RAISE(ABORT, 'forced trip write failure'); END"
        )
        db.close()

        try {
            store.saveTrips(listOf(
                Trip(304L, "First incoming trip", "Kazan", "", "", ""),
                Trip(305L, "FAIL", "Moscow", "", "", "")
            ))
            throw AssertionError("A failed trip write must abort the complete replacement")
        } catch (_: android.database.sqlite.SQLiteException) {
            // Expected: the transaction restores the deleted original row and removes            // the earlier successful insert from this failed replacement.
        }

        assertEquals(listOf(Trip(303L, "Original trip", "Sochi", "", "", "")), store.loadTrips())
    }

    @Test
    fun persistenceBoundaryRejectsInvalidTripsAndOrphanExpenses() {
        try {
            store.saveTrips(listOf(Trip(0L, "Invalid", "Kazan", "", "", "")))
            throw AssertionError("Non-positive trip ID should be rejected")
        } catch (_: IllegalArgumentException) {
            // Expected.
        }
        try {
            store.saveExpenses(listOf(Expense(1L, "Orphan", 100.0, 404L)))
            throw AssertionError("Unknown trip reference should be rejected")
        } catch (_: IllegalArgumentException) {
            // Expected.
        }
        assertTrue(store.loadTrips().isEmpty())
        assertTrue(store.loadExpenses().isEmpty())
    }


    @Test
    fun largePlaintextAndEncryptedStreamBackupsRoundTripThroughGrowingBuffers() {
        val trip = Trip(
            8101L,
            "Large stream backup",
            "Kazan",
            "",
            "",
            "travel notes ".repeat(12_000)
        )
        store.saveTrips(listOf(trip))

        val plaintext = java.io.ByteArrayOutputStream()
        store.exportTo(plaintext)
        store.saveTrips(emptyList())
        store.importFrom(java.io.ByteArrayInputStream(plaintext.toByteArray()))
        assertEquals(trip, store.loadTrips().single())

        val password = "correct horse".toCharArray()
        try {
            val encrypted = java.io.ByteArrayOutputStream()
            store.exportEncryptedTo(encrypted, password)
            store.saveTrips(emptyList())
            store.importEncryptedFrom(java.io.ByteArrayInputStream(encrypted.toByteArray()), password)
            assertEquals(trip, store.loadTrips().single())
        } finally {
            password.fill('\u0000')
        }
    }

    @Test
    fun encryptedBackupRoundTripsEveryTravelRecordCategory() {
        store.saveTrips(listOf(Trip(501L, "Full backup", "Kazan", "2027-05-01", "2027-05-03", "notes", listOf("Kremlin"))))
        store.saveExpenses(listOf(Expense(502L, "Train", 1200.0, 501L)))
        store.savePacking(listOf(PackingItem(503L, "Passport", true)))
        store.saveItinerary(501L, listOf(ItineraryEvent(504L, 501L, "Museum", "2027-05-02")))
        store.saveTravelSegments(501L, listOf(TravelSegment(505L, 501L, TravelSegmentType.TRAIN, "Rail", "Moscow", "Kazan")))
        store.saveAccommodations(501L, listOf(Accommodation(506L, 501L, "Hotel", "Centre")))
        store.saveTravelDocuments(501L, listOf(TravelDocument(507L, 501L, "Ticket", "Rail")))
        store.saveEmergencyContacts(501L, listOf(EmergencyContact(508L, 501L, "Host", "Local", "+79990000000")))
        store.saveTripBudget(TripBudget(509L, 501L, "RUB", 5000.0))
        store.saveEnglish(true)

        val encrypted = java.io.ByteArrayOutputStream()
        store.exportEncryptedTo(encrypted, "volga-backup-password".toCharArray())
        // Close the original helper before deleting its database file. Keeping an
        // open handle while replacing the file can poison later Robolectric tests.
        store.close()
        context.deleteDatabase("volgatrail.db")
        val restored = LocalTripStore(context)
        try {
            val result = restored.importEncryptedFrom(
                java.io.ByteArrayInputStream(encrypted.toByteArray()), "volga-backup-password".toCharArray()
            )

            assertEquals(1, result.tripsImported)
            assertEquals(1, result.expensesImported)
            assertEquals(1, result.packingItemsImported)
            assertEquals(1, result.itineraryEventsImported)
            assertEquals(1, result.travelSegmentsImported)
            assertEquals(1, result.accommodationsImported)
            assertEquals(1, result.travelDocumentsImported)
            assertEquals(1, result.emergencyContactsImported)
            assertEquals(1, result.budgetsImported)
            assertEquals("Kazan", restored.loadTrips().single().destination)
            assertEquals("Museum", restored.loadItinerary(501L).single().title)
            assertEquals("Hotel", restored.loadAccommodations(501L).single().name)
            assertEquals(5000.0, restored.loadTripBudget(501L)?.plannedAmount ?: 0.0, 0.001)
            assertTrue(restored.loadEnglish())
            val integrity = restored.verifyDatabaseIntegrity()
            assertTrue("SQLite integrity check: ${integrity.integrityMessages}", integrity.integrityMessages == listOf("ok"))
            assertTrue("Foreign-key violations: ${integrity.foreignKeyViolations}", integrity.foreignKeyViolations.isEmpty())
            assertTrue(integrity.isHealthy)
        } finally {
            restored.close()
        }
    }

    @Test
    fun failedEncryptedRestoreLeavesExistingLocalDataUntouched() {
        store.saveTrips(listOf(Trip(601L, "Keep this trip", "Sochi", "", "", "")))
        val encrypted = java.io.ByteArrayOutputStream()
        store.exportEncryptedTo(encrypted, "correct-backup-password".toCharArray())

        try {
            store.importEncryptedFrom(
                java.io.ByteArrayInputStream(encrypted.toByteArray()), "wrong-backup-password".toCharArray()
            )
            throw AssertionError("Wrong password must not restore data")
        } catch (_: javax.crypto.AEADBadTagException) {
            // Authentication fails before parsing or database writes.
        }
        assertEquals("Keep this trip", store.loadTrips().single().name)
    }

    @Test
    fun malformedPlaintextBackupIsRejectedWithoutChangingExistingData() {
        store.saveTrips(listOf(Trip(701L, "Keep", "Moscow", "", "", "")))
        try {
            store.importBackupTextForTest("{not-json")
            throw AssertionError("Malformed JSON must be rejected")
        } catch (_: IllegalArgumentException) {
            // Expected.
        }
        assertEquals("Keep", store.loadTrips().single().name)
    }


    @Test
    fun existingVersionOneSqliteDatabaseUpgradesWithoutLosingRecords() {
        val legacyDb = context.openOrCreateDatabase("volgatrail.db", Context.MODE_PRIVATE, null)
        legacyDb.execSQL("CREATE TABLE trips (id INTEGER PRIMARY KEY NOT NULL, name TEXT NOT NULL, destination TEXT NOT NULL, start_date TEXT NOT NULL DEFAULT '', end_date TEXT NOT NULL DEFAULT '', notes TEXT NOT NULL DEFAULT '')")
        legacyDb.execSQL("CREATE TABLE itinerary_stops (trip_id INTEGER NOT NULL, position INTEGER NOT NULL, stop TEXT NOT NULL, PRIMARY KEY (trip_id, position), FOREIGN KEY (trip_id) REFERENCES trips(id) ON DELETE CASCADE)")
        legacyDb.execSQL("CREATE TABLE expenses (id INTEGER PRIMARY KEY NOT NULL, title TEXT NOT NULL, amount REAL NOT NULL CHECK(amount > 0), trip_id INTEGER NULL, FOREIGN KEY (trip_id) REFERENCES trips(id) ON DELETE SET NULL)")
        legacyDb.execSQL("CREATE TABLE packing_items (id INTEGER PRIMARY KEY NOT NULL, label TEXT NOT NULL, packed INTEGER NOT NULL DEFAULT 0 CHECK(packed IN (0, 1)))")
        legacyDb.execSQL("CREATE TABLE app_preferences (key TEXT PRIMARY KEY NOT NULL, value TEXT NOT NULL)")
        legacyDb.execSQL("INSERT INTO trips(id,name,destination,start_date,end_date,notes) VALUES(41,'Legacy DB trip','Kazan','2027-01-01','2027-01-03','keep me')")
        legacyDb.execSQL("INSERT INTO itinerary_stops(trip_id,position,stop) VALUES(41,0,'Kremlin')")
        legacyDb.execSQL("INSERT INTO expenses(id,title,amount,trip_id) VALUES(42,'Train',1500,41)")
        legacyDb.execSQL("INSERT INTO packing_items(id,label,packed) VALUES(43,'Tickets',1)")
        legacyDb.execSQL("INSERT INTO app_preferences(key,value) VALUES('english','true')")
        legacyDb.version = 1
        legacyDb.close()

        val upgraded = LocalTripStore(context)
        assertEquals("Legacy DB trip", upgraded.loadTrips().single().name)
        assertEquals(listOf("Kremlin"), upgraded.loadTrips().single().itineraryStops)
        assertEquals(41L, upgraded.loadExpenses().single().tripId)
        assertEquals(PackingItem(43L, "Tickets", true), upgraded.loadPacking().single())
        try {
            upgraded.saveItinerary(41L, listOf(ItineraryEvent(44L, 41L, "Museum", "2027-01-02")))
            assertEquals("Museum", upgraded.loadItinerary(41L).single().title)
            assertTrue(upgraded.loadEnglish())

            upgraded.saveTravelSegments(41L, listOf(
                TravelSegment(45L, 41L, TravelSegmentType.TRAIN, origin = "Kazan", destination = "Moscow")
            ))
            upgraded.saveAccommodations(41L, listOf(Accommodation(46L, 41L, "Legacy-era hotel")))
            upgraded.saveTravelDocuments(41L, listOf(TravelDocument(47L, 41L, "Travel pass")))
            upgraded.saveEmergencyContacts(41L, listOf(EmergencyContact(48L, 41L, "Host", phone = "+70000000000")))
            upgraded.saveTripBudget(TripBudget(49L, 41L, "RUB", 7000.0))

            assertEquals(45L, upgraded.loadTravelSegments(41L).single().id)
            assertEquals(46L, upgraded.loadAccommodations(41L).single().id)
            assertEquals(47L, upgraded.loadTravelDocuments(41L).single().id)
            assertEquals(48L, upgraded.loadEmergencyContacts(41L).single().id)
            assertEquals(7000.0, upgraded.loadTripBudget(41L)!!.plannedAmount, 0.001)
        } finally {
            upgraded.close()
        }
    }


    @Test
    fun checksumMismatchAndUnsupportedBackupVersionAreRejectedBeforeRestore() {
        store.saveTrips(listOf(Trip(801L, "Keep existing", "Moscow", "", "", "")))
        val badChecksum = """{"format":"volgatrail-backup","schemaVersion":2,"trips":[],"expenses":[],"packingItems":[],"payloadSha256":"0000000000000000000000000000000000000000000000000000000000000000"}"""
        try {
            store.importBackupTextForTest(badChecksum)
            throw AssertionError("Checksum mismatch must be rejected")
        } catch (_: IllegalArgumentException) {
            // Expected.
        }
        val unsupported = """{"format":"volgatrail-backup","schemaVersion":999,"trips":[],"expenses":[],"packingItems":[]}"""
        try {
            store.importBackupTextForTest(unsupported)
            throw AssertionError("Unsupported version must be rejected")
        } catch (_: IllegalArgumentException) {
            // Expected.
        }
        assertEquals("Keep existing", store.loadTrips().single().name)
    }

    @Test
    fun legacyVersionOneBackupWithoutNewRecordArraysRemainsImportable() {
        val legacy = """{"format":"volgatrail-backup","schemaVersion":1,"trips":[],"expenses":[],"packingItems":[]}"""
        val result = store.importBackupTextForTest(legacy)
        assertEquals(0, result.tripsImported)
        assertEquals(0, result.itineraryEventsImported)
        assertEquals(0, result.budgetsImported)
    }




    @Test
    fun invalidUtf8PlaintextPreviewIsRejectedWithoutChangingLocalData() {
        store.saveTrips(listOf(Trip(1971L, "UTF-8 guard trip", "Kirov", "", "", "")))
        store.saveExpenses(listOf(Expense(1972L, "Protected expense", 88.0, 1971L)))
        store.saveEnglish(true)

        val invalidUtf8 = byteArrayOf(0x7B, 0x22, 0xC3.toByte(), 0x28, 0x7D)
        try {
            store.previewBackup(java.io.ByteArrayInputStream(invalidUtf8))
            throw AssertionError("Malformed UTF-8 must be rejected before JSON parsing")
        } catch (_: IllegalArgumentException) {
            // Strict UTF-8 decoder fails closed.
        }

        assertEquals(listOf(Trip(1971L, "UTF-8 guard trip", "Kirov", "", "", "")), store.loadTrips())
        assertEquals(listOf(Expense(1972L, "Protected expense", 88.0, 1971L)), store.loadExpenses())
        assertTrue(store.loadEnglish())
        assertTrue(store.verifyDatabaseIntegrity().isHealthy)
    }

    @Test
    fun malformedPlaintextPreviewFailsClosedAndPreservesExistingData() {
        store.saveTrips(listOf(Trip(1951L, "Keep trip", "Perm", "", "", "")))
        store.saveExpenses(listOf(Expense(1952L, "Keep expense", 125.0, 1951L)))
        store.savePacking(listOf(PackingItem(1953L, "Keep item", true)))
        store.saveEnglish(true)

        val malformed = """{"format":"volgatrail-backup","schemaVersion":99,"trips":[],"expenses":[],"packingItems":[]}"""
        try {
            store.previewBackup(java.io.ByteArrayInputStream(malformed.toByteArray(Charsets.UTF_8)))
            throw AssertionError("Unsupported backup versions must not preview")
        } catch (_: IllegalArgumentException) {
            // Unsupported versions are rejected before any writes.
        }

        assertEquals(listOf(Trip(1951L, "Keep trip", "Perm", "", "", "")), store.loadTrips())
        assertEquals(listOf(Expense(1952L, "Keep expense", 125.0, 1951L)), store.loadExpenses())
        assertEquals(listOf(PackingItem(1953L, "Keep item", true)), store.loadPacking())
        assertTrue(store.loadEnglish())
        assertTrue(store.verifyDatabaseIntegrity().isHealthy)
    }

    @Test
    fun tamperedEncryptedPreviewFailsAuthenticationAndPreservesExistingRecords() {
        store.saveTrips(listOf(Trip(1961L, "Protected trip", "Ufa", "", "", "")))
        store.saveExpenses(listOf(Expense(1962L, "Protected fare", 650.0, 1961L)))
        store.saveEnglish(false)
        val password = "correct horse".toCharArray()
        val plaintext = """{"format":"volgatrail-backup","schemaVersion":1,"trips":[],"expenses":[],"packingItems":[]}"""
            .toByteArray(Charsets.UTF_8)
        val envelope = try {
            BackupEncryption.encrypt(plaintext, password)
        } finally {
            plaintext.fill(0)
        }
        envelope[envelope.lastIndex] = (envelope.last().toInt() xor 1).toByte()

        try {
            try {
                store.previewEncryptedBackup(java.io.ByteArrayInputStream(envelope), password)
                throw AssertionError("Tampered encrypted backups must fail authentication")
            } catch (_: java.security.GeneralSecurityException) {
                // GCM rejects tampering before parsing or database access.
            }
            assertEquals(listOf(Trip(1961L, "Protected trip", "Ufa", "", "", "")), store.loadTrips())
            assertEquals(listOf(Expense(1962L, "Protected fare", 650.0, 1961L)), store.loadExpenses())
            assertFalse(store.loadEnglish())
            assertTrue(store.verifyDatabaseIntegrity().isHealthy)
        } finally {
            envelope.fill(0)
            password.fill(Char.MIN_VALUE)
        }
    }

    @Test
    fun plaintextBackupPreviewValidatesCountsWithoutChangingLocalRecordsOrPreferences() {
        store.saveTrips(listOf(Trip(1921L, "Existing trip", "Moscow", "", "", "")))
        store.saveExpenses(listOf(Expense(1922L, "Existing expense", 300.0, 1921L)))
        store.savePacking(listOf(PackingItem(1923L, "Existing passport", true)))
        store.saveEnglish(true)

        val incoming = """
            {
              "format": "volgatrail-backup",
              "schemaVersion": 2,
              "preferences": {"english": false, "packingInitialized": false},
              "trips": [{"id": 1931, "name": "Preview trip", "destination": "Kazan",
                         "startDate": "", "endDate": "", "notes": "", "itineraryStops": []}],
              "expenses": [{"id": 1932, "title": "Preview ticket", "amount": 800.0, "tripId": 1931}],
              "packingItems": [{"id": 1933, "label": "Preview charger", "packed": false}],
              "itineraryEvents": [{"id": 1934, "tripId": 1931, "title": "Museum", "date": "2027-05-02"}]
            }
        """.trimIndent()

        val preview = store.previewBackup(java.io.ByteArrayInputStream(incoming.toByteArray(Charsets.UTF_8)))

        assertEquals(1, preview.tripsImported)
        assertEquals(1, preview.expensesImported)
        assertEquals(1, preview.packingItemsImported)
        assertEquals(1, preview.itineraryEventsImported)
        assertEquals(listOf(Trip(1921L, "Existing trip", "Moscow", "", "", "")), store.loadTrips())
        assertEquals(listOf(Expense(1922L, "Existing expense", 300.0, 1921L)), store.loadExpenses())
        assertEquals(listOf(PackingItem(1923L, "Existing passport", true)), store.loadPacking())
        assertTrue(store.loadEnglish())
        assertTrue(store.hasSavedPackingList())
        assertTrue(store.loadItinerary(1921L).isEmpty())
        assertTrue(store.verifyDatabaseIntegrity().isHealthy)
    }

    @Test
    fun encryptedBackupPreviewAuthenticatesAndValidatesWithoutChangingLocalData() {
        store.saveTrips(listOf(Trip(1941L, "Protected existing trip", "Sochi", "", "", "")))
        store.saveEnglish(true)
        val password = "correct horse".toCharArray()
        val plaintext = """
            {"format":"volgatrail-backup","schemaVersion":1,
             "trips":[],"expenses":[],"packingItems":[]}
        """.trimIndent().toByteArray(Charsets.UTF_8)
        val envelope = try {
            BackupEncryption.encrypt(plaintext, password)
        } finally {
            plaintext.fill(0)
        }

        try {
            val wrongPassword = "incorrect password".toCharArray()
            try {
                store.previewEncryptedBackup(java.io.ByteArrayInputStream(envelope), wrongPassword)
                throw AssertionError("Encrypted preview must reject an incorrect password")
            } catch (_: java.security.GeneralSecurityException) {
                // Authentication must fail before any restore operation is possible.
            } finally {
                wrongPassword.fill(Char.MIN_VALUE)
            }
            assertEquals("Protected existing trip", store.loadTrips().single().name)
            assertTrue(store.loadEnglish())

            val preview = store.previewEncryptedBackup(java.io.ByteArrayInputStream(envelope), password)
            assertEquals(0, preview.tripsImported)
            assertEquals(0, preview.expensesImported)
            assertEquals(0, preview.packingItemsImported)
            assertEquals("Protected existing trip", store.loadTrips().single().name)
            assertTrue(store.loadEnglish())
            assertTrue(store.verifyDatabaseIntegrity().isHealthy)
        } finally {
            envelope.fill(0)
            password.fill(Char.MIN_VALUE)
        }
    }

    @Test
    fun versionOneBackupRestoresLegacyRecordsAndAppliesDocumentedPreferenceDefaults() {
        store.saveTrips(listOf(Trip(1890L, "Replace me", "Old destination", "", "", "")))
        store.saveExpenses(listOf(Expense(1891L, "Old expense", 100.0, 1890L)))
        store.savePacking(listOf(PackingItem(1892L, "Old item", true)))
        store.saveEnglish(true)

        val legacy = """
            {
              "format": "volgatrail-backup",
              "schemaVersion": 1,
              "trips": [{
                "id": 1901, "name": "Legacy trip", "destination": "Kazan",
                "startDate": "", "endDate": "", "notes": "",
                "itineraryStops": ["Railway station", "Hotel"]
              }],
              "expenses": [{"id": 1902, "title": "Rail ticket", "amount": 750.0, "tripId": 1901}],
              "packingItems": [{"id": 1903, "label": "Passport", "packed": true}]
            }
        """.trimIndent()

        val result = store.importBackupTextForTest(legacy)

        assertEquals(1, result.tripsImported)
        assertEquals(1, result.expensesImported)
        assertEquals(1, result.packingItemsImported)
        assertEquals(0, result.itineraryEventsImported)
        assertEquals(listOf(Trip(1901L, "Legacy trip", "Kazan", "", "", "", listOf("Railway station", "Hotel"))), store.loadTrips())
        assertEquals(listOf(Expense(1902L, "Rail ticket", 750.0, 1901L)), store.loadExpenses())
        assertEquals(listOf(PackingItem(1903L, "Passport", true)), store.loadPacking())
        assertFalse(store.loadEnglish())
        assertTrue(store.hasSavedPackingList())
        assertTrue(store.loadItinerary(1901L).isEmpty())
        assertTrue(store.loadTravelSegments(1901L).isEmpty())
        assertTrue(store.loadAccommodations(1901L).isEmpty())
        assertTrue(store.loadTravelDocuments(1901L).isEmpty())
        assertTrue(store.loadEmergencyContacts(1901L).isEmpty())
        assertEquals(null, store.loadTripBudget(1901L))
        assertTrue(store.verifyDatabaseIntegrity().isHealthy)
    }

    @Test
    fun versionTwoBackupMayOmitNewerRecordArraysWithoutLosingLegacyData() {
        val backup = """
            {
              "format": "volgatrail-backup",
              "schemaVersion": 2,
              "preferences": {"english": true, "packingInitialized": false},
              "trips": [{
                "id": 1911, "name": "Version two trip", "destination": "Sochi",
                "startDate": "", "endDate": "", "notes": "",
                "itineraryStops": ["Airport"]
              }],
              "expenses": [{"id": 1912, "title": "Taxi", "amount": 420.0, "tripId": 1911}],
              "packingItems": [{"id": 1913, "label": "Charger", "packed": false}]
            }
        """.trimIndent()

        val result = store.importBackupTextForTest(backup)

        assertEquals(1, result.tripsImported)
        assertEquals(1, result.expensesImported)
        assertEquals(1, result.packingItemsImported)
        assertEquals(0, result.itineraryEventsImported)
        assertEquals(0, result.travelSegmentsImported)
        assertEquals(0, result.accommodationsImported)
        assertEquals(0, result.travelDocumentsImported)
        assertEquals(0, result.emergencyContactsImported)
        assertEquals(0, result.budgetsImported)
        assertEquals("Version two trip", store.loadTrips().single().name)
        assertEquals(listOf(Expense(1912L, "Taxi", 420.0, 1911L)), store.loadExpenses())
        assertEquals(listOf(PackingItem(1913L, "Charger", false)), store.loadPacking())
        assertTrue(store.loadEnglish())
        assertFalse(store.hasSavedPackingList())
        assertTrue(store.verifyDatabaseIntegrity().isHealthy)
    }


    @Test
    fun databaseFailureDuringRestoreRollsBackAllEarlierWrites() {
        store.saveTrips(listOf(Trip(901L, "Original data", "Sochi", "", "", "")))
        val db = context.openOrCreateDatabase("volgatrail.db", Context.MODE_PRIVATE, null)
        db.execSQL(
            "CREATE TRIGGER fail_test_packing BEFORE INSERT ON packing_items " +
                "WHEN NEW.label = 'FAIL' BEGIN SELECT RAISE(ABORT, 'forced test failure'); END"
        )
        db.close()

        val incoming = """{"format":"volgatrail-backup","schemaVersion":2,"trips":[{"id":902,"name":"Incoming","destination":"Kazan","startDate":"","endDate":"","notes":"","itineraryStops":[]}],"expenses":[],"packingItems":[{"id":903,"label":"FAIL","packed":false}]}"""
        try {
            store.importBackupTextForTest(incoming)
            throw AssertionError("Database constraint should abort restore")
        } catch (_: android.database.sqlite.SQLiteException) {
            // Expected: transaction must roll back the earlier trip replacement.
        }

        assertEquals("Original data", store.loadTrips().single().name)
        assertTrue(store.loadPacking().isEmpty())
    }


    @Test
    fun budgetIdCannotReplaceAnotherTripsBudget() {
        store.saveTrips(listOf(
            Trip(1101L, "Trip one", "Moscow", "", "", ""),
            Trip(1102L, "Trip two", "Kazan", "", "", "")
        ))
        store.saveTripBudget(TripBudget(1103L, 1101L, "RUB", 5000.0))

        try {
            store.saveTripBudget(TripBudget(1103L, 1102L, "RUB", 9000.0))
            throw AssertionError("A budget ID owned by another trip must be rejected")
        } catch (_: IllegalArgumentException) {
            // Expected: do not let REPLACE silently delete another trip's budget.
        }

        assertEquals(5000.0, store.loadTripBudget(1101L)!!.plannedAmount, 0.001)
        assertTrue(store.loadTripBudget(1102L) == null)
    }

    @Test
    fun equalSortKeysUseStableIdTieBreakersAcrossTravelRecords() {
        store.saveTrips(listOf(Trip(1201L, "Stable ordering", "Kazan", "", "", "")))
        store.saveItinerary(1201L, listOf(
            ItineraryEvent(12L, 1201L, "Later ID", "2027-05-02", position = 0),
            ItineraryEvent(11L, 1201L, "Earlier ID", "2027-05-02", position = 0)
        ))
        store.saveTravelSegments(1201L, listOf(
            TravelSegment(22L, 1201L, TravelSegmentType.TRAIN, origin = "A", destination = "B", position = 0),
            TravelSegment(21L, 1201L, TravelSegmentType.BUS, origin = "C", destination = "D", position = 0)
        ))
        store.saveAccommodations(1201L, listOf(
            Accommodation(32L, 1201L, "Hotel B", checkInDate = "2027-05-02"),
            Accommodation(31L, 1201L, "Hotel A", checkInDate = "2027-05-02")
        ))
        store.saveTravelDocuments(1201L, listOf(
            TravelDocument(42L, 1201L, "Document B", expiryDate = "2028-01-01"),
            TravelDocument(41L, 1201L, "Document A", expiryDate = "2028-01-01")
        ))
        store.saveEmergencyContacts(1201L, listOf(
            EmergencyContact(52L, 1201L, "Same name", phone = "2"),
            EmergencyContact(51L, 1201L, "Same name", phone = "1")
        ))

        assertEquals(listOf(11L, 12L), store.loadItinerary(1201L).map { it.id })
        assertEquals(listOf(21L, 22L), store.loadTravelSegments(1201L).map { it.id })
        assertEquals(listOf(31L, 32L), store.loadAccommodations(1201L).map { it.id })
        assertEquals(listOf(41L, 42L), store.loadTravelDocuments(1201L).map { it.id })
        assertEquals(listOf(51L, 52L), store.loadEmergencyContacts(1201L).map { it.id })
    }

    @Test
    fun failedPerTripReplacementRollsBackWhenRecordIdBelongsToAnotherTrip() {
        store.saveTrips(listOf(
            Trip(1401L, "Owner trip", "Moscow", "", "", ""),
            Trip(1402L, "Target trip", "Kazan", "", "", "")
        ))
        store.saveItinerary(1401L, listOf(
            ItineraryEvent(1403L, 1401L, "Existing event", "2027-05-02")
        ))

        try {
            store.saveItinerary(1402L, listOf(
                ItineraryEvent(1403L, 1402L, "Conflicting event", "2027-05-03")
            ))
            throw AssertionError("A globally duplicate event ID must fail")
        } catch (_: android.database.sqlite.SQLiteConstraintException) {
            // The replacement transaction must preserve the target trip's prior rows.
        }

        assertEquals("Existing event", store.loadItinerary(1401L).single().title)
        assertTrue(store.loadItinerary(1402L).isEmpty())
    }



    @Test
    fun deletingTripDetachesExpensesAndKeepsTheirFinancialHistory() {
        store.saveTrips(listOf(Trip(1501L, "Expense owner", "Kazan", "", "", "")))
        store.saveExpenses(listOf(
            Expense(1502L, "Rail ticket", 2400.0, 1501L),
            Expense(1503L, "Unassigned cash expense", 500.0, null)
        ))

        store.saveTrips(emptyList())

        assertEquals(2, store.loadExpenses().size)
        assertEquals(null, store.loadExpenses().first { it.id == 1502L }.tripId)
        assertEquals(null, store.loadExpenses().first { it.id == 1503L }.tripId)
    }

    @Test
    fun persistedDatabasePassesSqliteIntegrityAndForeignKeyChecks() {
        store.saveTrips(listOf(
            Trip(1601L, "Integrity trip", "Moscow", "", "", "", listOf("Station", "Hotel"))
        ))
        store.saveItinerary(1601L, listOf(
            ItineraryEvent(1602L, 1601L, "Museum", "2027-07-01")
        ))
        store.saveExpenses(listOf(Expense(1603L, "Train", 900.0, 1601L)))

        store.close()
        val db = context.openOrCreateDatabase("volgatrail.db", Context.MODE_PRIVATE, null)
        try {
            db.rawQuery("PRAGMA integrity_check", null).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("ok", cursor.getString(0))
                assertFalse(cursor.moveToNext())
            }
            db.rawQuery("PRAGMA foreign_key_check", null).use { cursor ->
                assertFalse("Database must not contain orphaned foreign-key rows", cursor.moveToFirst())
            }
        } finally {
            db.close()
        }
    }

    @Test
    fun failedRestoreRollsBackEveryCategoryWhenDatabaseWriteFails() {
        store.saveTrips(listOf(Trip(1701L, "Existing trip", "Sochi", "", "", "preserve")))
        store.saveExpenses(listOf(Expense(1702L, "Existing expense", 750.0, 1701L)))
        store.savePacking(listOf(PackingItem(1703L, "Existing item", true)))
        store.saveEnglish(true)
        val event = ItineraryEvent(1720L, 1701L, "Museum", "2026-08-01")
        val segment = TravelSegment(1721L, 1701L, TravelSegmentType.TRAIN, origin = "Sochi", destination = "Kazan")
        val stay = Accommodation(1722L, 1701L, "Hotel")
        val document = TravelDocument(1723L, 1701L, "Ticket")
        val contact = EmergencyContact(1724L, 1701L, "Contact", phone = "12345")
        val budget = TripBudget(1725L, 1701L, "RUB", 10000.0)
        store.saveItinerary(1701L, listOf(event))
        store.saveTravelSegments(1701L, listOf(segment))
        store.saveAccommodations(1701L, listOf(stay))
        store.saveTravelDocuments(1701L, listOf(document))
        store.saveEmergencyContacts(1701L, listOf(contact))
        store.saveTripBudget(budget)

        val db = context.openOrCreateDatabase("volgatrail.db", Context.MODE_PRIVATE, null)
        db.execSQL(
            "CREATE TRIGGER fail_test_restore BEFORE INSERT ON travel_segments " +
                "BEGIN SELECT RAISE(ABORT, 'forced restore write failure'); END"
        )
        db.close()

        val incoming = """
            {
              "format": "volgatrail-backup",
              "schemaVersion": 2,
              "preferences": {"english": false, "packingInitialized": false},
              "trips": [{"id": 1711, "name": "Incoming trip", "destination": "Kazan",
                         "startDate": "", "endDate": "", "notes": "", "itineraryStops": ["Station"]}],
              "expenses": [{"id": 1712, "title": "Incoming expense", "amount": 1200.0, "tripId": 1711}],
              "packingItems": [{"id": 1713, "label": "Incoming item", "packed": false}],
              "travelSegments": [{"id": 1714, "tripId": 1711, "type": "TRAIN",
                                  "origin": "Moscow", "destination": "Kazan"}]
            }
        """.trimIndent()

        try {
            store.importBackupTextForTest(incoming)
            throw AssertionError("A database write failure must abort the complete restore")
        } catch (_: android.database.sqlite.SQLiteException) {
            // The replacement transaction must restore every pre-import table and preference.
        }

        assertEquals(listOf(Trip(1701L, "Existing trip", "Sochi", "", "", "preserve")), store.loadTrips())
        assertEquals(listOf(Expense(1702L, "Existing expense", 750.0, 1701L)), store.loadExpenses())
        assertEquals(listOf(PackingItem(1703L, "Existing item", true)), store.loadPacking())
        assertTrue(store.loadEnglish())
        assertEquals(listOf(event), store.loadItinerary(1701L))
        assertEquals(listOf(segment), store.loadTravelSegments(1701L))
        assertEquals(listOf(stay), store.loadAccommodations(1701L))
        assertEquals(listOf(document), store.loadTravelDocuments(1701L))
        assertEquals(listOf(contact), store.loadEmergencyContacts(1701L))
        assertEquals(budget, store.loadTripBudget(1701L))
    }


    @Test
    fun failedVersionOneSchemaUpgradeRollsBackAndCanBeRetried() {
        store.close()
        val legacyDb = context.openOrCreateDatabase("volgatrail.db", Context.MODE_PRIVATE, null)
        legacyDb.execSQL("CREATE TABLE trips (id INTEGER PRIMARY KEY NOT NULL, name TEXT NOT NULL, destination TEXT NOT NULL, start_date TEXT NOT NULL DEFAULT '', end_date TEXT NOT NULL DEFAULT '', notes TEXT NOT NULL DEFAULT '')")
        legacyDb.execSQL("CREATE TABLE itinerary_stops (trip_id INTEGER NOT NULL, position INTEGER NOT NULL, stop TEXT NOT NULL, PRIMARY KEY (trip_id, position), FOREIGN KEY (trip_id) REFERENCES trips(id) ON DELETE CASCADE)")
        legacyDb.execSQL("CREATE TABLE expenses (id INTEGER PRIMARY KEY NOT NULL, title TEXT NOT NULL, amount REAL NOT NULL CHECK(amount > 0), trip_id INTEGER NULL, FOREIGN KEY (trip_id) REFERENCES trips(id) ON DELETE SET NULL)")
        legacyDb.execSQL("CREATE TABLE packing_items (id INTEGER PRIMARY KEY NOT NULL, label TEXT NOT NULL, packed INTEGER NOT NULL DEFAULT 0 CHECK(packed IN (0, 1)))")
        legacyDb.execSQL("CREATE TABLE app_preferences (key TEXT PRIMARY KEY NOT NULL, value TEXT NOT NULL)")
        legacyDb.execSQL("INSERT INTO trips(id,name,destination,notes) VALUES(1801,'Preserved v1 trip','Kazan','legacy data')")
        // Simulate a damaged partial v2 schema: CREATE TABLE IF NOT EXISTS
        // leaves this incompatible table in place, so the subsequent index creation
        // fails after the upgrade has already created earlier v2 tables.
        legacyDb.execSQL("CREATE TABLE travel_segments (id INTEGER PRIMARY KEY NOT NULL)")
        legacyDb.version = 1
        legacyDb.close()

        val firstAttempt = LocalTripStore(context)
        try {
            firstAttempt.loadTrips()
            throw AssertionError("A conflicting schema object must abort the v1-to-v3 migration")
        } catch (_: android.database.sqlite.SQLiteException) {
            // SQLiteOpenHelper must roll back the upgrade transaction.
        } finally {
            firstAttempt.close()
        }

        val afterFailure = context.openOrCreateDatabase("volgatrail.db", Context.MODE_PRIVATE, null)
        try {
            assertEquals(1, afterFailure.version)
            assertEquals(0, afterFailure.rawQuery(
                "SELECT name FROM sqlite_master WHERE type = 'table' AND name = 'itinerary_events'", null
            ).use { cursor -> cursor.count })
            assertEquals(1, afterFailure.rawQuery(
                "SELECT name FROM sqlite_master WHERE type = 'table' AND name = 'travel_segments'", null
            ).use { cursor -> cursor.count })
            assertEquals(1, afterFailure.rawQuery("SELECT COUNT(*) FROM trips WHERE id = 1801", null).use {
                it.moveToFirst(); it.getInt(0)
            })
            afterFailure.execSQL("DROP TABLE travel_segments")
        } finally {
            afterFailure.close()
        }

        val retry = LocalTripStore(context)
        try {
            assertEquals("Preserved v1 trip", retry.loadTrips().single().name)
            assertTrue(retry.loadTravelSegments(1801L).isEmpty())
            val upgradedDb = context.openOrCreateDatabase("volgatrail.db", Context.MODE_PRIVATE, null)
            try {
                assertEquals(3, upgradedDb.version)
                assertEquals(1, upgradedDb.rawQuery(
                    "SELECT COUNT(*) FROM sqlite_master WHERE type = 'table' AND name = 'travel_segments'", null
                ).use { it.moveToFirst(); it.getInt(0) })
            } finally {
                upgradedDb.close()
            }
        } finally {
            retry.close()
        }
    }



    @Test
    fun deletingTripCascadesEveryOwnedRecordButDetachesExpensesAndPreservesOtherTrips() {
        store.saveTrips(listOf(
            Trip(1201L, "Trip to remove", "Kazan", "", "", ""),
            Trip(1202L, "Trip to keep", "Sochi", "", "", "")
        ))
        store.saveExpenses(listOf(
            Expense(1210L, "Linked expense", 500.0, 1201L),
            Expense(1211L, "Independent expense", 250.0, null),
            Expense(1212L, "Other trip expense", 700.0, 1202L)
        ))
        store.saveItinerary(1201L, listOf(ItineraryEvent(1220L, 1201L, "Museum", "2027-08-01")))
        store.saveTravelSegments(1201L, listOf(
            TravelSegment(1221L, 1201L, TravelSegmentType.TRAIN, origin = "Moscow", destination = "Kazan")
        ))
        store.saveAccommodations(1201L, listOf(Accommodation(1222L, 1201L, "Hotel", "Centre")))
        store.saveTravelDocuments(1201L, listOf(TravelDocument(1223L, 1201L, "Ticket")))
        store.saveEmergencyContacts(1201L, listOf(EmergencyContact(1224L, 1201L, "Host", phone = "+79990000000")))
        store.saveTripBudget(TripBudget(1225L, 1201L, "RUB", 5000.0))

        store.saveTrips(listOf(Trip(1202L, "Trip to keep", "Sochi", "", "", "")))

        assertEquals(listOf(1202L), store.loadTrips().map { it.id })
        assertEquals(listOf(Expense(1210L, "Linked expense", 500.0, null),
            Expense(1211L, "Independent expense", 250.0, null),
            Expense(1212L, "Other trip expense", 700.0, 1202L)), store.loadExpenses())
        assertTrue(store.loadItinerary(1201L).isEmpty())
        assertTrue(store.loadTravelSegments(1201L).isEmpty())
        assertTrue(store.loadAccommodations(1201L).isEmpty())
        assertTrue(store.loadTravelDocuments(1201L).isEmpty())
        assertTrue(store.loadEmergencyContacts(1201L).isEmpty())
        assertEquals(null, store.loadTripBudget(1201L))
        assertTrue(store.verifyDatabaseIntegrity().isHealthy)
    }

    @Test
    fun lateDatabaseWriteFailureDuringBackupRestoreRollsBackEveryCategoryAndPreference() {
        val trip = Trip(1301L, "Existing trip", "Kazan", "2027-09-01", "2027-09-05", "Keep this", listOf("Old town"))
        val expense = Expense(1302L, "Existing expense", 900.0, 1301L)
        val event = ItineraryEvent(1303L, 1301L, "Existing event", "2027-09-02", "10:00", "11:00", "Centre", "Keep", 1)
        val segment = TravelSegment(1305L, 1301L, TravelSegmentType.TRAIN, "Rail", "Kazan", "Moscow")
        val stay = Accommodation(1306L, 1301L, "Existing hotel", "Old address")
        val document = TravelDocument(1307L, 1301L, "Existing ticket", "Rail")
        val contact = EmergencyContact(1308L, 1301L, "Existing contact", "Friend", "+79990000000")
        val budget = TripBudget(1309L, 1301L, "RUB", 9000.0)
        val packing = PackingItem(1304L, "Existing passport", true)

        store.saveTrips(listOf(trip))
        store.saveExpenses(listOf(expense))
        store.saveItinerary(1301L, listOf(event))
        store.saveTravelSegments(1301L, listOf(segment))
        store.saveAccommodations(1301L, listOf(stay))
        store.saveTravelDocuments(1301L, listOf(document))
        store.saveEmergencyContacts(1301L, listOf(contact))
        store.saveTripBudget(budget)
        store.savePacking(listOf(packing))
        store.saveEnglish(true)

        val backup = java.io.ByteArrayOutputStream().also(store::exportTo).toByteArray()

        // Fail at the final restored category, after trips, expenses, packing and
        // every travel-planning table have already been deleted/reinserted.
        val db = context.openOrCreateDatabase("volgatrail.db", Context.MODE_PRIVATE, null)
        try {
            db.execSQL(
                """CREATE TRIGGER fail_restore_budget BEFORE INSERT ON trip_budgets
                   BEGIN SELECT RAISE(ABORT, 'simulated late storage failure'); END"""
            )
        } finally {
            db.close()
        }

        try {
            store.importFrom(java.io.ByteArrayInputStream(backup))
            throw AssertionError("A late database write failure must abort the complete restore")
        } catch (_: android.database.sqlite.SQLiteException) {
            // Expected: replacement must roll back across all tables and preferences.
        } finally {
            backup.fill(0)
        }

        assertEquals(listOf(trip), store.loadTrips())
        assertEquals(listOf(expense), store.loadExpenses())
        assertEquals(listOf(packing), store.loadPacking())
        assertEquals(listOf(event), store.loadItinerary(1301L))
        assertEquals(listOf(segment), store.loadTravelSegments(1301L))
        assertEquals(listOf(stay), store.loadAccommodations(1301L))
        assertEquals(listOf(document), store.loadTravelDocuments(1301L))
        assertEquals(listOf(contact), store.loadEmergencyContacts(1301L))
        assertEquals(budget, store.loadTripBudget(1301L))
        assertTrue(store.loadEnglish())
        assertTrue(store.hasSavedPackingList())
        assertTrue(store.verifyDatabaseIntegrity().isHealthy)
    }
}
