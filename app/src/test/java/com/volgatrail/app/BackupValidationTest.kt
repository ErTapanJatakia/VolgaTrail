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
class BackupValidationTest {
    private lateinit var context: Context
    private lateinit var store: LocalTripStore

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        context.deleteDatabase("volgatrail.db")
        context.getSharedPreferences("volgatrail_local", Context.MODE_PRIVATE)
            .edit().clear().commit()
        store = LocalTripStore(context)
        store.saveTrips(listOf(Trip(1L, "Keep existing", "Moscow", "", "", "")))
    }

    @After
    fun tearDown() {
        store.close()
        context.deleteDatabase("volgatrail.db")
        context.getSharedPreferences("volgatrail_local", Context.MODE_PRIVATE)
            .edit().clear().commit()
    }

    private fun backup(
        trips: String = """[{"id":2,"name":"Incoming","destination":"Kazan","startDate":"","endDate":"","notes":"","itineraryStops":[]}]""",
        expenses: String = "[]",
        packing: String = "[]",
        itinerary: String = "[]",
        segments: String = "[]",
        stays: String = "[]",
        documents: String = "[]",
        contacts: String = "[]",
        budgets: String = "[]"
    ) = """{"format":"volgatrail-backup","schemaVersion":2,"trips":$trips,"expenses":$expenses,"packingItems":$packing,"itineraryEvents":$itinerary,"travelSegments":$segments,"accommodations":$stays,"travelDocuments":$documents,"emergencyContacts":$contacts,"tripBudgets":$budgets}"""

    private fun assertRejectedWithoutReplacement(payload: String) {
        try {
            store.importBackupTextForTest(payload)
            throw AssertionError("Invalid backup should be rejected")
        } catch (_: IllegalArgumentException) {
            // Expected validation failure before database replacement.
        }
        assertEquals("Keep existing", store.loadTrips().single().name)
    }

    @Test
    fun plaintextBackupImportsAllStructuredCategoriesAndPreferences() {
        val payload = backup(
            expenses = """[{"id":3,"title":"Train","amount":1200.0,"tripId":2}]""",
            packing = """[{"id":4,"label":"Passport","packed":true}]""",
            itinerary = """[{"id":5,"tripId":2,"title":"Museum","date":"2027-05-02"}]""",
            segments = """[{"id":6,"tripId":2,"type":"TRAIN","origin":"Moscow","destination":"Kazan"}]""",
            stays = """[{"id":7,"tripId":2,"name":"Hotel"}]""",
            documents = """[{"id":8,"tripId":2,"title":"Ticket"}]""",
            contacts = """[{"id":9,"tripId":2,"name":"Host","phone":"+79990000000"}]""",
            budgets = """[{"id":10,"tripId":2,"currencyCode":"RUB","plannedAmount":5000.0}]"""
        ).replace("\"schemaVersion\":2", "\"schemaVersion\":2,\"preferences\":{\"english\":true}")

        val result = store.importBackupTextForTest(payload)

        assertEquals(1, result.tripsImported)
        assertEquals(1, result.expensesImported)
        assertEquals(1, result.packingItemsImported)
        assertEquals(1, result.itineraryEventsImported)
        assertEquals(1, result.travelSegmentsImported)
        assertEquals(1, result.accommodationsImported)
        assertEquals(1, result.travelDocumentsImported)
        assertEquals(1, result.emergencyContactsImported)
        assertEquals(1, result.budgetsImported)
        assertEquals("Incoming", store.loadTrips().single().name)
        assertEquals("Museum", store.loadItinerary(2L).single().title)
        assertEquals("TRAIN", store.loadTravelSegments(2L).single().type.name)
        assertEquals("Hotel", store.loadAccommodations(2L).single().name)
        assertEquals("Ticket", store.loadTravelDocuments(2L).single().title)
        assertEquals("+79990000000", store.loadEmergencyContacts(2L).single().phone)
        assertEquals(5000.0, store.loadTripBudget(2L)!!.plannedAmount, 0.001)
        assertTrue(store.loadEnglish())
    }

    @Test
    fun duplicateTripIdsAreRejectedBeforeReplacement() {
        assertRejectedWithoutReplacement(backup(
            trips = """[{"id":2,"name":"A","destination":"Kazan"},{"id":2,"name":"B","destination":"Sochi"}]"""
        ))
    }

    @Test
    fun expenseWithUnknownTripReferenceIsRejectedBeforeReplacement() {
        assertRejectedWithoutReplacement(backup(
            expenses = """[{"id":3,"title":"Train","amount":1200.0,"tripId":404}]"""
        ))
    }

    @Test
    fun structuredRecordsWithUnknownTripReferenceAreRejectedBeforeReplacement() {
        assertRejectedWithoutReplacement(backup(
            itinerary = """[{"id":3,"tripId":404,"title":"Museum","date":"2027-05-02"}]"""
        ))
    }

    @Test
    fun invalidStructuredDatesAndEnumValuesAreRejectedBeforeReplacement() {
        assertRejectedWithoutReplacement(backup(
            itinerary = """[{"id":3,"tripId":2,"title":"Museum","date":"2027-02-30"}]"""
        ))
        assertRejectedWithoutReplacement(backup(
            segments = """[{"id":4,"tripId":2,"type":"TELEPORT","origin":"A","destination":"B"}]"""
        ))
    }

    @Test
    fun travelSegmentDateTimesMustBeValidAndChronological() {
        assertRejectedWithoutReplacement(backup(
            segments = """[{"id":6,"tripId":2,"type":"TRAIN","origin":"Moscow","destination":"Kazan","departureAt":"2027-02-30T09:00"}]"""
        ))
        assertRejectedWithoutReplacement(backup(
            segments = """[{"id":6,"tripId":2,"type":"TRAIN","origin":"Moscow","destination":"Kazan","departureAt":"2027-05-02T25:00"}]"""
        ))
        assertRejectedWithoutReplacement(backup(
            segments = """[{"id":6,"tripId":2,"type":"TRAIN","origin":"Moscow","destination":"Kazan","departureAt":"2027-05-02T12:00","arrivalAt":"2027-05-02T11:59"}]"""
        ))
    }

    @Test
    fun validTravelSegmentDateTimesArePersisted() {
        val payload = backup(
            segments = """[{"id":6,"tripId":2,"type":"TRAIN","origin":"Moscow","destination":"Kazan","departureAt":"2027-05-02T09:00","arrivalAt":"2027-05-02T12:30"}]"""
        )
        store.importBackupTextForTest(payload)
        val segment = store.loadTravelSegments(2L).single()
        assertEquals("2027-05-02T09:00", segment.departureAt)
        assertEquals("2027-05-02T12:30", segment.arrivalAt)
    }

    @Test
    fun duplicateIdsWithinStructuredCategoryAreRejectedBeforeReplacement() {
        assertRejectedWithoutReplacement(backup(
            itinerary = """[{"id":3,"tripId":2,"title":"A","date":"2027-05-02"},{"id":3,"tripId":2,"title":"B","date":"2027-05-03"}]"""
        ))
    }

    @Test
    fun invalidBudgetAndDocumentMetadataAreRejectedBeforeReplacement() {
        assertRejectedWithoutReplacement(backup(
            budgets = """[{"id":3,"tripId":2,"currencyCode":"rub","plannedAmount":100.0}]"""
        ))
        assertRejectedWithoutReplacement(backup(
            budgets = """[{"id":3,"tripId":2,"currencyCode":"ZZZ","plannedAmount":100.0}]"""
        ))
        assertRejectedWithoutReplacement(backup(
            budgets = """[{"id":3,"tripId":2,"plannedAmount":100.0}]"""
        ))
        assertRejectedWithoutReplacement(backup(
            documents = """[{"id":4,"tripId":2,"title":"Passport","expiryDate":"2027-02-30"}]"""
        ))
    }
    @Test
    fun schemaOneBackupRemainsImportableAndNewCategoriesDefaultToEmpty() {
        val legacy = """{"format":"volgatrail-backup","schemaVersion":1,"trips":[{"id":2,"name":"Legacy","destination":"Moscow","startDate":"","endDate":"","notes":"","itineraryStops":["Red Square"]}],"expenses":[],"packingItems":[]}"""

        val result = store.importBackupTextForTest(legacy)

        assertEquals(1, result.tripsImported)
        assertEquals(0, result.itineraryEventsImported)
        assertEquals(0, result.travelSegmentsImported)
        assertEquals(0, result.accommodationsImported)
        assertEquals(0, result.travelDocumentsImported)
        assertEquals(0, result.emergencyContactsImported)
        assertEquals(0, result.budgetsImported)
        assertEquals(listOf("Red Square"), store.loadTrips().single().itineraryStops)
        assertTrue(store.loadItinerary(2L).isEmpty())
    }

    @Test
    fun integrityDiagnosticsAreReadOnlyAndRepeatable() {
        store.saveTrips(listOf(
            Trip(41L, "Integrity owner", "Kazan", "", "", "preserve"),
            Trip(42L, "Second trip", "Moscow", "", "", "")
        ))
        store.saveItinerary(41L, listOf(
            ItineraryEvent(43L, 41L, "Museum", "2027-06-01")
        ))
        store.saveExpenses(listOf(Expense(44L, "Rail ticket", 1200.0, 41L)))

        val beforeTrips = store.loadTrips()
        val beforeEvents = store.loadItinerary(41L)
        val beforeExpenses = store.loadExpenses()
        val db = context.openOrCreateDatabase("volgatrail.db", Context.MODE_PRIVATE, null)
        val beforeVersion = db.version
        val beforeTableCount = db.rawQuery(
            "SELECT COUNT(*) FROM sqlite_master WHERE type = 'table'", null
        ).use { it.moveToFirst(); it.getInt(0) }
        db.close()

        val first = store.verifyDatabaseIntegrity()
        val second = store.verifyDatabaseIntegrity()

        assertEquals(listOf("ok"), first.integrityMessages)
        assertTrue(first.foreignKeyViolations.isEmpty())
        assertTrue(first.isHealthy)
        assertEquals(first, second)
        assertEquals(beforeTrips, store.loadTrips())
        assertEquals(beforeEvents, store.loadItinerary(41L))
        assertEquals(beforeExpenses, store.loadExpenses())

        val afterDb = context.openOrCreateDatabase("volgatrail.db", Context.MODE_PRIVATE, null)
        try {
            assertEquals(beforeVersion, afterDb.version)
            val afterTableCount = afterDb.rawQuery(
                "SELECT COUNT(*) FROM sqlite_master WHERE type = 'table'", null
            ).use { it.moveToFirst(); it.getInt(0) }
            assertEquals(beforeTableCount, afterTableCount)
        } finally {
            afterDb.close()
        }
    }

    @Test
    fun malformedNumericBackupFieldsAreRejectedWithoutReplacement() {
        assertRejectedWithoutReplacement(
            backup(trips = """[{"id":"2","name":"Incoming","destination":"Kazan","itineraryStops":[]}]""")
        )
        assertRejectedWithoutReplacement(
            backup(expenses = """[{"id":3,"title":"Train","amount":"1200.0"}]""")
        )
        assertRejectedWithoutReplacement(
            backup(expenses = """[{"id":3,"title":"Train","amount":1200.0,"tripId":2.5}]""")
        )
        assertRejectedWithoutReplacement(
            backup(itinerary = """[{"id":5,"tripId":2,"title":"Museum","date":"2027-05-02","position":"1"}]""")
        )
        assertRejectedWithoutReplacement(
            backup(budgets = """[{"id":10,"tripId":2,"currencyCode":"RUB","plannedAmount":"5000.0"}]""")
        )
        assertRejectedWithoutReplacement(
            backup(trips = """[{"id":9223372036854775808,"name":"Incoming","destination":"Kazan","itineraryStops":[]}]""")
        )
        assertRejectedWithoutReplacement(
            backup(packing = """[{"id":4,"label":"Passport","packed":"true"}]""")
        )
        assertRejectedWithoutReplacement(
            backup(trips = """[{"id":2,"name":"Incoming","destination":"Kazan","notes":7,"itineraryStops":[]}]""")
        )
    }

    @Test
    fun requiredAndOptionalBackupTextFieldsRejectNonStringValues() {
        assertRejectedWithoutReplacement(
            backup(trips = """[{"id":2,"name":7,"destination":"Kazan","itineraryStops":[]}]""")
        )
        assertRejectedWithoutReplacement(
            backup(expenses = """[{"id":3,"title":false,"amount":1200.0}]""")
        )
        assertRejectedWithoutReplacement(
            backup(segments = """[{"id":6,"tripId":2,"type":"TRAIN","origin":"Moscow","destination":"Kazan","provider":9}]""")
        )
        assertRejectedWithoutReplacement(
            backup(trips = """[{"id":2,"name":"Incoming","destination":"Kazan","notes":null,"itineraryStops":[]}]""")
        )
        assertRejectedWithoutReplacement(
            backup(trips = """[{"id":2,"name":"Incoming","destination":"Kazan","itineraryStops":["Kremlin",7]}]""")
        )
    }

    @Test
    fun malformedOptionalCollectionsAndPreferencesAreRejectedWithoutReplacement() {
        listOf("itineraryEvents", "travelSegments", "accommodations", "travelDocuments", "emergencyContacts", "tripBudgets").forEach { key ->
            val malformed = backup().replace("\"$key\":[]", "\"$key\":{}")
            assertRejectedWithoutReplacement(malformed)
        }
        assertRejectedWithoutReplacement(backup().replace("\"schemaVersion\":2", "\"schemaVersion\":2,\"preferences\":[]"))
        assertRejectedWithoutReplacement(backup(
            trips = """[{"id":2,"name":"Incoming","destination":"Kazan","itineraryStops":{}}]"""
        ))
    }
    @Test
    fun malformedBackupMetadataAndPreferenceTypesAreRejectedWithoutReplacement() {
        assertRejectedWithoutReplacement(backup().replace("\"schemaVersion\":2", "\"schemaVersion\":\"2\""))
        assertRejectedWithoutReplacement(backup().replace("\"schemaVersion\":2", "\"schemaVersion\":2.5"))
        assertRejectedWithoutReplacement(backup().replace("\"format\":\"volgatrail-backup\"", "\"format\":2"))
        assertRejectedWithoutReplacement(
            backup().replace("\"schemaVersion\":2", "\"schemaVersion\":2,\"preferences\":{\"english\":\"true\"}")
        )
        assertRejectedWithoutReplacement(
            backup().replace("\"schemaVersion\":2", "\"schemaVersion\":2,\"preferences\":{\"packingInitialized\":1}")
        )
    }

    @Test
    fun unsupportedBackupSchemaIsRejectedWithoutReplacement() {
        assertRejectedWithoutReplacement(
            backup().replace("\"schemaVersion\":2", "\"schemaVersion\":99")
        )
    }

    @Test
    fun malformedPresentBackupChecksumsAreRejectedWithoutReplacement() {
        assertRejectedWithoutReplacement(
            backup().dropLast(1) + ",\"payloadSha256\":\"\"}"
        )
        assertRejectedWithoutReplacement(
            backup().dropLast(1) + ",\"payloadSha256\":7}"
        )
        assertRejectedWithoutReplacement(
            backup().dropLast(1) + ",\"payloadSha256\":\"abcd\"}"
        )
    }

    @Test
    fun checksumMismatchIsRejectedWithoutReplacement() {
        val payload = backup().dropLast(1) + ",\"payloadSha256\":\"0000000000000000000000000000000000000000000000000000000000000000\"}"
        assertRejectedWithoutReplacement(payload)
    }


    @Test
    fun backupBulkLoadsTripCategoriesOnceAndPreservesTripScopedOrdering() {
        val first = Trip(1301L, "First", "Kazan", "", "", "")
        val second = Trip(1302L, "Second", "Moscow", "", "", "")
        store.saveTrips(listOf(first, second))
        store.saveItinerary(1301L, listOf(
            ItineraryEvent(1312L, 1301L, "Later", "2027-08-02", position = 0),
            ItineraryEvent(1311L, 1301L, "Earlier", "2027-08-01", position = 4)
        ))
        store.saveItinerary(1302L, listOf(
            ItineraryEvent(1321L, 1302L, "Second trip event", "2027-08-01")
        ))
        store.saveTravelSegments(1301L, listOf(
            TravelSegment(1332L, 1301L, TravelSegmentType.TRAIN, origin = "A", destination = "B", position = 2),
            TravelSegment(1331L, 1301L, TravelSegmentType.BUS, origin = "B", destination = "C", position = 1)
        ))
        store.saveTravelSegments(1302L, listOf(
            TravelSegment(1341L, 1302L, TravelSegmentType.FLIGHT, origin = "C", destination = "D")
        ))
        store.saveAccommodations(1301L, listOf(
            Accommodation(1352L, 1301L, "Later stay", checkInDate = "2027-08-03"),
            Accommodation(1351L, 1301L, "Earlier stay", checkInDate = "2027-08-01")
        ))
        store.saveAccommodations(1302L, listOf(
            Accommodation(1361L, 1302L, "Second trip stay")
        ))
        store.saveTravelDocuments(1301L, listOf(
            TravelDocument(1371L, 1301L, "Earlier expiry", expiryDate = "2027-08-01")
        ))
        store.saveTravelDocuments(1302L, listOf(
            TravelDocument(1381L, 1302L, "Later expiry", expiryDate = "2028-08-01")
        ))
        store.saveEmergencyContacts(1301L, listOf(
            EmergencyContact(1392L, 1301L, "Zoe", phone = "100"),
            EmergencyContact(1391L, 1301L, "Alice", phone = "101")
        ))
        store.saveEmergencyContacts(1302L, listOf(
            EmergencyContact(1401L, 1302L, "Bob", phone = "102")
        ))
        store.saveTripBudget(TripBudget(1411L, 1301L, "RUB", 1000.0))
        store.saveTripBudget(TripBudget(1421L, 1302L, "INR", 2000.0))

        val output = java.io.ByteArrayOutputStream()
        store.exportTo(output)
        val json = org.json.JSONObject(output.toString("UTF-8"))

        fun tripIds(category: String): List<Long> {
            val records = json.getJSONArray(category)
            return (0 until records.length()).map { records.getJSONObject(it).getLong("tripId") }
        }
        assertEquals(listOf(1301L, 1301L, 1302L), tripIds("itineraryEvents"))
        assertEquals(listOf(1311L, 1312L, 1321L),
            (0 until json.getJSONArray("itineraryEvents").length()).map {
                json.getJSONArray("itineraryEvents").getJSONObject(it).getLong("id")
            })
        assertEquals(listOf(1301L, 1301L, 1302L), tripIds("travelSegments"))
        assertEquals(listOf(1331L, 1332L, 1341L),
            (0 until json.getJSONArray("travelSegments").length()).map {
                json.getJSONArray("travelSegments").getJSONObject(it).getLong("id")
            })
        assertEquals(listOf(1301L, 1301L, 1302L), tripIds("accommodations"))
        assertEquals(listOf(1351L, 1352L, 1361L),
            (0 until json.getJSONArray("accommodations").length()).map {
                json.getJSONArray("accommodations").getJSONObject(it).getLong("id")
            })
        assertEquals(listOf(1301L, 1302L), tripIds("travelDocuments"))
        assertEquals(listOf(1301L, 1301L, 1302L), tripIds("emergencyContacts"))
        assertEquals(listOf(1391L, 1392L, 1401L),
            (0 until json.getJSONArray("emergencyContacts").length()).map {
                json.getJSONArray("emergencyContacts").getJSONObject(it).getLong("id")
            })
        assertEquals(listOf(1301L, 1302L), tripIds("tripBudgets"))
        assertTrue(store.verifyDatabaseIntegrity().isHealthy)
    }

    @Test
    fun plaintextStreamExportAndImportRoundTripEveryRecordCategory() {
        val expectedTrip = Trip(1001L, "Plaintext round trip", "Kazan", "2027-05-01", "2027-05-03", "trip notes", listOf("Kremlin", "Bauman Street"))
        val expectedExpenses = listOf(
            Expense(1002L, "Train", 1200.0, 1001L),
            Expense(1010L, "Unassigned cash expense", 250.5, null)
        )
        val expectedPacking = listOf(PackingItem(1003L, "Passport", true), PackingItem(1011L, "Adapter", false))
        val expectedItinerary = listOf(
            ItineraryEvent(1004L, 1001L, "Museum", "2027-05-02", "10:15", "12:30", "Kremlin", "Timed entry", 2)
        )
        val expectedSegment = TravelSegment(1005L, 1001L, TravelSegmentType.TRAIN, "Rail", "Moscow", "Kazan",
            "2027-05-01T08:10", "2027-05-01T12:40", "PNR-123", "Lower berth", 3)
        val expectedStay = Accommodation(1006L, 1001L, "Hotel", "Centre", "2027-05-01", "2027-05-03",
            "HOTEL-123", "+79990000000", "Late arrival")
        val expectedDocument = TravelDocument(1007L, 1001L, "Ticket", "Rail", "Carrier", "2027-06-01", "Keep offline")
        val expectedContact = EmergencyContact(1008L, 1001L, "Host", "Local guide", "+79990000000", "Call after arrival")
        val expectedBudget = TripBudget(1009L, 1001L, "RUB", 5000.0)

        store.saveTrips(listOf(expectedTrip))
        store.saveExpenses(expectedExpenses)
        store.savePacking(expectedPacking)
        store.saveItinerary(1001L, expectedItinerary)
        store.saveTravelSegments(1001L, listOf(expectedSegment))
        store.saveAccommodations(1001L, listOf(expectedStay))
        store.saveTravelDocuments(1001L, listOf(expectedDocument))
        store.saveEmergencyContacts(1001L, listOf(expectedContact))
        store.saveTripBudget(expectedBudget)
        store.saveEnglish(true)

        val exported = java.io.ByteArrayOutputStream()
        store.exportTo(exported)

        store.close()
        context.deleteDatabase("volgatrail.db")
        val restored = LocalTripStore(context)
        try {
            val result = restored.importFrom(java.io.ByteArrayInputStream(exported.toByteArray()))
            assertEquals(1, result.tripsImported)
            assertEquals(expectedExpenses.size, result.expensesImported)
            assertEquals(expectedPacking.size, result.packingItemsImported)
            assertEquals(expectedItinerary.size, result.itineraryEventsImported)
            assertEquals(1, result.travelSegmentsImported)
            assertEquals(1, result.accommodationsImported)
            assertEquals(1, result.travelDocumentsImported)
            assertEquals(1, result.emergencyContactsImported)
            assertEquals(1, result.budgetsImported)

            assertEquals(listOf(expectedTrip), restored.loadTrips())
            assertEquals(expectedExpenses, restored.loadExpenses())
            assertEquals(expectedPacking, restored.loadPacking())
            assertEquals(expectedItinerary, restored.loadItinerary(1001L))
            assertEquals(listOf(expectedSegment), restored.loadTravelSegments(1001L))
            assertEquals(listOf(expectedStay), restored.loadAccommodations(1001L))
            assertEquals(listOf(expectedDocument), restored.loadTravelDocuments(1001L))
            assertEquals(listOf(expectedContact), restored.loadEmergencyContacts(1001L))
            assertEquals(expectedBudget, restored.loadTripBudget(1001L))
            assertTrue(restored.loadEnglish())
            assertTrue(restored.hasSavedPackingList())
            assertTrue(restored.verifyDatabaseIntegrity().isHealthy)
        } finally {
            restored.close()
        }
    }

    @Test
    fun encryptedStreamExportAndImportPreserveEveryRecordField() {
        val trip = Trip(1101L, "Encrypted round trip", "Moscow", "2027-07-01", "2027-07-04",
            "private notes", listOf("Red Square", "Arbat"))
        val expense = Expense(1102L, "Rail fare", 3456.75, 1101L)
        val packing = PackingItem(1103L, "Documents", true)
        val event = ItineraryEvent(1104L, 1101L, "Gallery", "2027-07-02", "11:00", "13:30",
            "City centre", "Pre-booked", 4)
        val segment = TravelSegment(1105L, 1101L, TravelSegmentType.TRAIN, "Express", "Moscow", "Tver",
            "2027-07-01T08:00", "2027-07-01T10:15", "R-456", "Window seat", 2)
        val stay = Accommodation(1106L, 1101L, "Guesthouse", "Old town", "2027-07-01", "2027-07-04",
            "G-789", "+79991112233", "Arrive before 20:00")
        val document = TravelDocument(1107L, 1101L, "Rail pass", "Pass", "Carrier",
            "2027-08-01", "Carry printed copy")
        val contact = EmergencyContact(1108L, 1101L, "Alex", "Friend", "+79991112233", "Local contact")
        val budget = TripBudget(1109L, 1101L, "RUB", 12000.0)
        store.saveTrips(listOf(trip))
        store.saveExpenses(listOf(expense))
        store.savePacking(listOf(packing))
        store.saveItinerary(1101L, listOf(event))
        store.saveTravelSegments(1101L, listOf(segment))
        store.saveAccommodations(1101L, listOf(stay))
        store.saveTravelDocuments(1101L, listOf(document))
        store.saveEmergencyContacts(1101L, listOf(contact))
        store.saveTripBudget(budget)
        store.saveEnglish(true)

        val password = "strong-offline-backup-passphrase".toCharArray()
        val encrypted = java.io.ByteArrayOutputStream()
        try {
            store.exportEncryptedTo(encrypted, password)
            store.close()
            context.deleteDatabase("volgatrail.db")
            val restored = LocalTripStore(context)
            try {
                val result = restored.importEncryptedFrom(
                    java.io.ByteArrayInputStream(encrypted.toByteArray()), password
                )
                assertEquals(1, result.tripsImported)
                assertEquals(listOf(trip), restored.loadTrips())
                assertEquals(listOf(expense), restored.loadExpenses())
                assertEquals(listOf(packing), restored.loadPacking())
                assertEquals(listOf(event), restored.loadItinerary(1101L))
                assertEquals(listOf(segment), restored.loadTravelSegments(1101L))
                assertEquals(listOf(stay), restored.loadAccommodations(1101L))
                assertEquals(listOf(document), restored.loadTravelDocuments(1101L))
                assertEquals(listOf(contact), restored.loadEmergencyContacts(1101L))
                assertEquals(budget, restored.loadTripBudget(1101L))
                assertTrue(restored.loadEnglish())
                assertTrue(restored.hasSavedPackingList())
                assertTrue(restored.verifyDatabaseIntegrity().isHealthy)
            } finally {
                restored.close()
            }
        } finally {
            encrypted.toByteArray().fill(0)
            password.fill('\u0000')
        }
    }

    @Test
    fun oversizedPlaintextStreamIsRejectedWithoutReplacingExistingData() {
        val oversized = java.io.ByteArrayInputStream(ByteArray(10 * 1024 * 1024 + 1))
        try {
            store.importFrom(oversized)
            throw AssertionError("Oversized backup must be rejected")
        } catch (_: IllegalArgumentException) {
            // Expected size-bound rejection before parsing or database writes.
        }
        assertEquals("Keep existing", store.loadTrips().single().name)
    }


    @Test
    fun databaseWriteFailureRollsBackEntireBackupReplacement() {
        store.saveExpenses(listOf(Expense(50L, "Existing expense", 75.0, null)))
        val db = context.openOrCreateDatabase("volgatrail.db", Context.MODE_PRIVATE, null)
        db.execSQL(
            """CREATE TRIGGER reject_test_restore_expense
                BEFORE INSERT ON expenses
                WHEN NEW.id = 777
                BEGIN
                    SELECT RAISE(ABORT, 'forced restore write failure');
                END""".trimIndent()
        )
        db.close()

        val incoming = backup(
            trips = """[{"id":2,"name":"Incoming","destination":"Kazan"}]""",
            expenses = """[{"id":777,"title":"Trigger failure","amount":10.0}]"""
        )
        try {
            store.importBackupTextForTest(incoming)
            throw AssertionError("The injected SQLite write failure must abort restore")
        } catch (_: RuntimeException) {
            // The SQLite constraint failure must unwind the replacement transaction.
        }

        assertEquals("Keep existing", store.loadTrips().single().name)
        assertEquals(1, store.loadExpenses().size)
        assertEquals("Existing expense", store.loadExpenses().single().title)
    }


    @Test
    fun lateStructuredRestoreFailureRollsBackEveryPreviouslyWrittenCategory() {
        store.saveExpenses(listOf(Expense(51L, "Existing expense", 75.0, 1L)))
        store.savePacking(listOf(PackingItem(52L, "Existing passport", true)))
        store.saveItinerary(1L, listOf(ItineraryEvent(53L, 1L, "Existing event", "2027-05-01")))
        store.saveTravelSegments(1L, listOf(
            TravelSegment(54L, 1L, TravelSegmentType.TRAIN, "Existing rail", "A", "B")
        ))
        store.saveAccommodations(1L, listOf(Accommodation(55L, 1L, "Existing hotel")))
        store.saveTravelDocuments(1L, listOf(TravelDocument(56L, 1L, "Existing ticket")))
        store.saveEmergencyContacts(1L, listOf(EmergencyContact(57L, 1L, "Existing contact", phone = "+79990000000")))
        store.saveTripBudget(TripBudget(58L, 1L, "RUB", 750.0))

        val db = context.openOrCreateDatabase("volgatrail.db", Context.MODE_PRIVATE, null)
        db.execSQL(
            """CREATE TRIGGER reject_test_restore_budget
                BEFORE INSERT ON trip_budgets
                WHEN NEW.id = 777
                BEGIN
                    SELECT RAISE(ABORT, 'forced late restore write failure');
                END""".trimIndent()
        )
        db.close()

        val incoming = backup(
            trips = """[{"id":2,"name":"Incoming","destination":"Kazan"}]""",
            expenses = """[{"id":60,"title":"Incoming expense","amount":10.0,"tripId":2}]""",
            packing = """[{"id":61,"label":"Incoming passport","packed":false}]""",
            itinerary = """[{"id":62,"tripId":2,"title":"Incoming event","date":"2027-06-01"}]""",
            segments = """[{"id":63,"tripId":2,"type":"TRAIN","origin":"A","destination":"B"}]""",
            stays = """[{"id":64,"tripId":2,"name":"Incoming hotel"}]""",
            documents = """[{"id":65,"tripId":2,"title":"Incoming ticket"}]""",
            contacts = """[{"id":66,"tripId":2,"name":"Incoming contact","phone":"+79991111111"}]""",
            budgets = """[{"id":777,"tripId":2,"currencyCode":"RUB","plannedAmount":1000.0}]"""
        )
        try {
            store.importBackupTextForTest(incoming)
            throw AssertionError("Late structured write failure must abort restore")
        } catch (_: RuntimeException) {
            // The single replacement transaction must roll back all earlier category writes.
        }

        assertEquals(listOf("Keep existing"), store.loadTrips().map { it.name })
        assertEquals("Existing expense", store.loadExpenses().single().title)
        assertEquals("Existing passport", store.loadPacking().single().label)
        assertEquals("Existing event", store.loadItinerary(1L).single().title)
        assertEquals("Existing rail", store.loadTravelSegments(1L).single().provider)
        assertEquals("Existing hotel", store.loadAccommodations(1L).single().name)
        assertEquals("Existing ticket", store.loadTravelDocuments(1L).single().title)
        assertEquals("Existing contact", store.loadEmergencyContacts(1L).single().name)
        assertEquals(750.0, store.loadTripBudget(1L)!!.plannedAmount, 0.001)
        assertTrue(store.verifyDatabaseIntegrity().isHealthy)
    }

    @Test
    fun malformedUtf8PlaintextStreamIsRejectedWithoutReplacingExistingData() {
        val malformedUtf8 = java.io.ByteArrayInputStream(byteArrayOf(0xC3.toByte(), 0x28))
        try {
            store.importFrom(malformedUtf8)
            throw AssertionError("Malformed UTF-8 must be rejected")
        } catch (_: IllegalArgumentException) {
            // Expected strict decoder rejection before JSON parsing or database writes.
        }
        assertEquals("Keep existing", store.loadTrips().single().name)
    }


    @Test
    fun blankTripItineraryStopsAreRejectedBeforeReplacement() {
        assertRejectedWithoutReplacement(backup(
            trips = """[{"id":2,"name":"Incoming","destination":"Kazan","itineraryStops":["   "]}]"""
        ))
    }


    @Test
    fun plaintextBackupPreservesUninitialisedPackingState() {
        assertFalse(store.hasSavedPackingList())
        val output = java.io.ByteArrayOutputStream()
        store.exportTo(output)

        store.close()
        context.deleteDatabase("volgatrail.db")
        val restored = LocalTripStore(context)
        try {
            restored.importFrom(java.io.ByteArrayInputStream(output.toByteArray()))
            assertFalse(restored.hasSavedPackingList())
            assertTrue(restored.loadPacking().isEmpty())
        } finally {
            restored.close()
        }
    }

    @Test
    fun plaintextBackupPreservesExplicitlyInitialisedEmptyPackingState() {
        store.savePacking(emptyList())
        assertTrue(store.hasSavedPackingList())
        val output = java.io.ByteArrayOutputStream()
        store.exportTo(output)

        store.close()
        context.deleteDatabase("volgatrail.db")
        val restored = LocalTripStore(context)
        try {
            restored.importFrom(java.io.ByteArrayInputStream(output.toByteArray()))
            assertTrue(restored.hasSavedPackingList())
            assertTrue(restored.loadPacking().isEmpty())
        } finally {
            restored.close()
        }
    }

    @Test
    fun encryptedMalformedUtf8IsRejectedWithoutReplacingExistingData() {
        store.saveTrips(listOf(Trip(1201L, "Keep encrypted target", "Moscow", "", "", "")))
        val password = "volga-backup-password".toCharArray()
        val encrypted = BackupEncryption.encrypt(byteArrayOf(0xC3.toByte(), 0x28), password)
        try {
            store.importEncryptedFrom(java.io.ByteArrayInputStream(encrypted), password)
            throw AssertionError("Malformed UTF-8 inside an authenticated backup must be rejected")
        } catch (_: IllegalArgumentException) {
            // Strict UTF-8 decoding must reject before JSON parsing or database replacement.
        } finally {
            encrypted.fill(0)
            password.fill('\u0000')
        }
        assertEquals("Keep encrypted target", store.loadTrips().single().name)
    }

    @Test
    fun oversizedSnapshotIsRejectedBeforePlaintextOrEncryptedStreamOutputChanges() {
        store.saveTrips(listOf(
            Trip(1301L, "Large backup", "Kazan", "", "", "x".repeat(10 * 1024 * 1024))
        ))
        val plaintextOutput = java.io.ByteArrayOutputStream().apply { write(byteArrayOf(7, 8, 9)) }
        try {
            store.exportTo(plaintextOutput)
            throw AssertionError("Oversized plaintext backup must be rejected")
        } catch (_: IllegalArgumentException) {
            // The same 10 MiB limit applies to export and import.
        }
        assertTrue(plaintextOutput.toByteArray().contentEquals(byteArrayOf(7, 8, 9)))

        val encryptedOutput = java.io.ByteArrayOutputStream().apply { write(byteArrayOf(4, 5, 6)) }
        try {
            store.exportEncryptedTo(encryptedOutput, "correct-backup-password".toCharArray())
            throw AssertionError("Oversized encrypted backup must be rejected")
        } catch (_: IllegalArgumentException) {
            // Reject before any output is written.
        }
        assertTrue(encryptedOutput.toByteArray().contentEquals(byteArrayOf(4, 5, 6)))
    }

    @Test
    fun failingPlaintextOutputStreamDoesNotMutateLocalDatabase() {
        store.saveTrips(listOf(Trip(1501L, "Export source", "Kazan", "", "", "preserve")))
        val before = store.loadTrips()
        val failingOutput = object : java.io.OutputStream() {
            override fun write(value: Int) {
                throw java.io.IOException("simulated destination failure")
            }
            override fun write(bytes: ByteArray, offset: Int, length: Int) {
                throw java.io.IOException("simulated destination failure")
            }
        }

        try {
            store.exportTo(failingOutput)
            throw AssertionError("Destination I/O failure must propagate")
        } catch (_: java.io.IOException) {
            // Expected: the local snapshot remains read-only.
        }

        assertEquals(before, store.loadTrips())
        assertTrue(store.verifyDatabaseIntegrity().isHealthy)
    }

    @Test
    fun failingEncryptedOutputStreamDoesNotMutateLocalDatabase() {
        store.saveTrips(listOf(Trip(1503L, "Encrypted export source", "Kazan", "", "", "preserve")))
        val before = store.loadTrips()
        val password = "correct horse".toCharArray()
        val failingOutput = object : java.io.OutputStream() {
            override fun write(value: Int) {
                throw java.io.IOException("simulated encrypted destination failure")
            }
            override fun write(bytes: ByteArray, offset: Int, length: Int) {
                throw java.io.IOException("simulated encrypted destination failure")
            }
        }

        try {
            store.exportEncryptedTo(failingOutput, password)
            throw AssertionError("Encrypted destination I/O failure must propagate")
        } catch (_: java.io.IOException) {
            // A failed export must never modify the local SQLite snapshot.
        } finally {
            password.fill('\\u0000')
        }

        assertEquals(before, store.loadTrips())
        assertTrue(store.verifyDatabaseIntegrity().isHealthy)
    }

    @Test
    fun failingBackupInputStreamDoesNotReplaceExistingDatabase() {
        store.saveTrips(listOf(Trip(1502L, "Keep on interrupted import", "Moscow", "", "", "")))
        val validBackup = backup().toByteArray(Charsets.UTF_8)
        val failingInput = object : java.io.InputStream() {
            private var delivered = false
            override fun read(): Int {
                if (!delivered) {
                    delivered = true
                    return validBackup[0].toInt() and 0xff
                }
                throw java.io.IOException("simulated interrupted backup read")
            }
            override fun read(bytes: ByteArray, offset: Int, length: Int): Int {
                if (!delivered && length > 0) {
                    delivered = true
                    bytes[offset] = validBackup[0]
                    return 1
                }
                throw java.io.IOException("simulated interrupted backup read")
            }
        }

        try {
            store.importFrom(failingInput)
            throw AssertionError("Interrupted backup input must fail")
        } catch (_: java.io.IOException) {
            // The full stream is read and validated before database replacement.
        } finally {
            validBackup.fill(0)
        }

        assertEquals("Keep on interrupted import", store.loadTrips().single().name)
        assertTrue(store.verifyDatabaseIntegrity().isHealthy)
    }

    @Test
    fun zeroProgressBulkReadsAreHandledForPlaintextAndEncryptedPreview() {
        fun zeroProgressOnce(bytes: ByteArray): java.io.InputStream =
            object : java.io.ByteArrayInputStream(bytes) {
                private var returnZero = true
                override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
                    if (returnZero) {
                        returnZero = false
                        return 0
                    }
                    return super.read(buffer, offset, length)
                }
            }

        val plaintext = backup().toByteArray(Charsets.UTF_8)
        val plaintextPreview = store.previewBackup(zeroProgressOnce(plaintext))
        assertEquals(1, plaintextPreview.tripsImported)
        assertEquals("Preview must not replace existing records", "Keep existing", store.loadTrips().single().name)

        val password = "volga-backup-password".toCharArray()
        val encrypted = BackupEncryption.encrypt(plaintext, password)
        try {
            val encryptedPreview = store.previewEncryptedBackup(zeroProgressOnce(encrypted), password)
            assertEquals(1, encryptedPreview.tripsImported)
            assertEquals("Encrypted preview must not replace existing records", "Keep existing", store.loadTrips().single().name)
        } finally {
            plaintext.fill(0)
            encrypted.fill(0)
            password.fill('\u0000')
        }
    }

    @Test
    fun interruptedEncryptedStreamsDoNotReplaceExistingDatabaseDuringPreviewOrImport() {
        store.saveTrips(listOf(Trip(1701L, "Keep encrypted stream target", "Moscow", "", "", "")))
        val password = "volga-backup-password".toCharArray()
        val plaintext = backup().toByteArray(Charsets.UTF_8)
        val encrypted = BackupEncryption.encrypt(plaintext, password)

        fun interruptedStream(): java.io.InputStream = object : java.io.InputStream() {
            private var delivered = false
            override fun read(): Int {
                if (!delivered) {
                    delivered = true
                    return encrypted[0].toInt() and 0xff
                }
                throw java.io.IOException("simulated encrypted stream interruption")
            }
            override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
                if (!delivered && length > 0) {
                    delivered = true
                    buffer[offset] = encrypted[0]
                    return 1
                }
                throw java.io.IOException("simulated encrypted stream interruption")
            }
        }

        try {
            try {
                store.previewEncryptedBackup(interruptedStream(), password)
                throw AssertionError("Interrupted encrypted preview must fail")
            } catch (_: java.io.IOException) {
                // The full envelope is buffered before authentication or parsing.
            }
            try {
                store.importEncryptedFrom(interruptedStream(), password)
                throw AssertionError("Interrupted encrypted import must fail")
            } catch (_: java.io.IOException) {
                // The database replacement must not begin for an incomplete envelope.
            }
        } finally {
            plaintext.fill(0)
            encrypted.fill(0)
            password.fill('\u0000')
        }

        assertEquals("Keep encrypted stream target", store.loadTrips().single().name)
        assertTrue(store.verifyDatabaseIntegrity().isHealthy)
    }

    @Test
    fun oversizedBackupPreviewsAreRejectedWithoutChangingExistingRecords() {
        val oversizedPlaintext = java.io.ByteArrayInputStream(ByteArray(10 * 1024 * 1024 + 1))
        try {
            store.previewBackup(oversizedPlaintext)
            throw AssertionError("Oversized plaintext preview must be rejected")
        } catch (_: IllegalArgumentException) {
            // Preview and import share the same strict plaintext limit.
        }

        val encryptedEnvelopeLimit = 4 + 1 + 4 + 16 + 12 + 10 * 1024 * 1024 + 16
        val oversizedEncrypted = java.io.ByteArrayInputStream(ByteArray(encryptedEnvelopeLimit + 1))
        try {
            store.previewEncryptedBackup(oversizedEncrypted, "volga-backup-password".toCharArray())
            throw AssertionError("Oversized encrypted preview must be rejected")
        } catch (_: IllegalArgumentException) {
            // Reject the envelope before allocating or attempting key derivation.
        }

        assertEquals("Keep existing", store.loadTrips().single().name)
        assertTrue(store.verifyDatabaseIntegrity().isHealthy)
    }

    @Test
    fun integrityDiagnosticApiReportsHealthyRestoredDatabase() {
        store.saveTrips(listOf(Trip(2L, "Integrity target", "Kazan", "", "", "")))
        store.saveItinerary(2L, listOf(ItineraryEvent(3L, 2L, "Museum", "2027-05-02")))

        val report = store.verifyDatabaseIntegrity()

        assertTrue("SQLite integrity messages: ${report.integrityMessages}", report.integrityMessages == listOf("ok"))
        assertTrue("Foreign-key violations: ${report.foreignKeyViolations}", report.foreignKeyViolations.isEmpty())
        assertTrue(report.isHealthy)
    }

    @Test
    fun integrityDiagnosticCompletesSnapshotAndReleasesConnectionForWrites() {
        store.saveTrips(listOf(Trip(9911L, "Diagnostic lifecycle", "Kazan", "", "", "")))

        val report = store.verifyDatabaseIntegrity()

        assertTrue(report.isHealthy)
        // The diagnostic's transaction must always end, including on the normal
        // success path, so subsequent persistence operations remain available.
        store.saveExpenses(listOf(Expense(9912L, "Post-diagnostic write", 25.0, 9911L)))
        assertEquals(
            listOf(Expense(9912L, "Post-diagnostic write", 25.0, 9911L)),
            store.loadExpenses()
        )
        assertTrue(store.verifyDatabaseIntegrity().isHealthy)
    }

    @Test
    fun integrityDiagnosticApiDetectsForeignKeyViolations() {
        // Initialise the helper/schema first, then deliberately bypass FK enforcement
        // on a separate connection to model a damaged or externally modified database.
        store.loadTrips()
        val raw = context.openOrCreateDatabase("volgatrail.db", Context.MODE_PRIVATE, null)
        try {
            raw.execSQL("PRAGMA foreign_keys = OFF")
            raw.execSQL(
                """INSERT INTO itinerary_events (id, trip_id, title, date)
                   VALUES (991, 999999, 'Orphaned event', '2027-05-02')""".trimIndent()
            )
        } finally {
            raw.close()
        }

        val report = store.verifyDatabaseIntegrity()

        assertTrue("Structural SQLite check should remain clean", report.integrityMessages == listOf("ok"))
        assertTrue("Diagnostic must identify the orphaned itinerary row: ${report.foreignKeyViolations}",
            report.foreignKeyViolations.any { it.contains("itinerary_events") && it.contains("row 991") && it.contains("missing trips") })
        assertFalse(report.isHealthy)
    }

    @Test
    fun integrityDiagnosticApiIsReadOnlyAcrossRepeatedChecks() {
        store.saveTrips(listOf(Trip(1401L, "Read-only check", "Kazan", "", "", "")))
        store.saveExpenses(listOf(Expense(1402L, "Train", 1200.0, 1401L)))
        store.saveItinerary(1401L, listOf(ItineraryEvent(1403L, 1401L, "Museum", "2027-05-02")))
        store.savePacking(listOf(PackingItem(1404L, "Passport", true)))
        store.saveEnglish(true)

        store.loadTrips()
        val db = context.openOrCreateDatabase("volgatrail.db", Context.MODE_PRIVATE, null)
        fun snapshot(): List<Long> = buildList {
            add(db.rawQuery("PRAGMA schema_version", null).use { it.moveToFirst(); it.getLong(0) })
            add(db.rawQuery("PRAGMA user_version", null).use { it.moveToFirst(); it.getLong(0) })
            listOf(
                "trips", "itinerary_stops", "expenses", "packing_items", "itinerary_events",
                "travel_segments", "accommodations", "travel_documents", "emergency_contacts",
                "trip_budgets", "app_preferences"
            ).forEach { table ->
                add(db.rawQuery("SELECT COUNT(*) FROM $table", null).use { it.moveToFirst(); it.getLong(0) })
            }
        }

        try {
            val before = snapshot()
            repeat(3) {
                val report = store.verifyDatabaseIntegrity()
                assertTrue(report.isHealthy)
            }
            assertEquals("Integrity diagnostics must not change rows or schema metadata", before, snapshot())
        } finally {
            db.close()
        }
    }

    @Test
    fun restoredDatabasePassesSqliteIntegrityAndForeignKeyChecks() {
        val payload = backup(
            expenses = """[{"id":3,"title":"Train","amount":1200.0,"tripId":2}]""",
            itinerary = """[{"id":4,"tripId":2,"title":"Museum","date":"2027-05-02"}]""",
            segments = """[{"id":5,"tripId":2,"type":"TRAIN","origin":"Moscow","destination":"Kazan"}]""",
            stays = """[{"id":6,"tripId":2,"name":"Hotel"}]""",
            documents = """[{"id":7,"tripId":2,"title":"Ticket"}]""",
            contacts = """[{"id":8,"tripId":2,"name":"Host","phone":"+79990000000"}]""",
            budgets = """[{"id":9,"tripId":2,"currencyCode":"RUB","plannedAmount":5000.0}]"""
        )
        store.importBackupTextForTest(payload)

        // Initialise SQLiteOpenHelper before opening the raw database for PRAGMA checks.
        store.loadTrips()
        val db = context.openOrCreateDatabase("volgatrail.db", Context.MODE_PRIVATE, null)
        try {
            db.rawQuery("PRAGMA integrity_check", null).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("ok", cursor.getString(0).lowercase())
            }
            db.rawQuery("PRAGMA foreign_key_check", null).use { cursor ->
                assertFalse("Restored data must not contain orphaned foreign keys", cursor.moveToFirst())
            }
        } finally {
            db.close()
        }
    }

    @Test
    fun structuredRecordOrderingAndTimeRangesAreValidatedBeforeReplacement() {
        assertRejectedWithoutReplacement(backup(
            itinerary = """[{"id":3,"tripId":2,"title":"Museum","date":"2027-05-02","position":-1}]"""
        ))
        assertRejectedWithoutReplacement(backup(
            itinerary = """[{"id":3,"tripId":2,"title":"Museum","date":"2027-05-02","startTime":"18:00","endTime":"17:00"}]"""
        ))
        assertRejectedWithoutReplacement(backup(
            segments = """[{"id":4,"tripId":2,"type":"TRAIN","origin":"Moscow","destination":"Kazan","position":-1}]"""
        ))
        assertRejectedWithoutReplacement(backup(
            segments = """[{"id":4,"tripId":2,"type":"TRAIN","origin":"Moscow","destination":"Kazan","position":1.5}]"""
        ))
    }

    @Test
    fun accommodationContactAndBudgetDomainLimitsAreValidatedBeforeReplacement() {
        assertRejectedWithoutReplacement(backup(
            stays = """[{"id":5,"tripId":2,"name":"Hotel","checkInDate":"2027-05-04","checkOutDate":"2027-05-03"}]"""
        ))
        assertRejectedWithoutReplacement(backup(
            contacts = """[{"id":6,"tripId":2,"name":"Host","phone":"${"9".repeat(41)}"}]"""
        ))
        assertRejectedWithoutReplacement(backup(
            budgets = """[{"id":7,"tripId":2,"currencyCode":"INR","plannedAmount":0}]"""
        ))
        assertRejectedWithoutReplacement(backup(
            budgets = """[{"id":7,"tripId":2,"currencyCode":"INR","plannedAmount":-1}]"""
        ))
    }

    @Test
    fun malformedRequiredAndOptionalStructuredTextIsRejectedBeforeReplacement() {
        assertRejectedWithoutReplacement(backup(
            itinerary = """[{"id":3,"tripId":2,"title":42,"date":"2027-05-02"}]"""
        ))
        assertRejectedWithoutReplacement(backup(
            segments = """[{"id":4,"tripId":2,"type":"TRAIN","origin":"Moscow","destination":"Kazan","provider":null}]"""
        ))
        assertRejectedWithoutReplacement(backup(
            stays = """[{"id":5,"tripId":2,"name":"Hotel","address":false}]"""
        ))
        assertRejectedWithoutReplacement(backup(
            contacts = """[{"id":6,"tripId":2,"name":"Host","phone":123456}]"""
        ))
    }


    @Test
    fun concurrentAtomicUpdatesNeverProduceMixedBackupSnapshots() {
        // Seed both sides with the same baseline before the writer starts. The
        // first export may legitimately happen before its first committed update.
        store.saveTrips(listOf(Trip(1L, "revision-0", "Moscow", "", "", "")))
        store.saveExpenses(listOf(Expense(1601L, "revision-0", 10.0, 1L)))
        val ready = java.util.concurrent.CountDownLatch(1)
        val writerFailure = java.util.concurrent.atomic.AtomicReference<Throwable?>(null)
        val writer = Thread {
            val db = context.openOrCreateDatabase("volgatrail.db", Context.MODE_PRIVATE, null)
            try {
                ready.countDown()
                repeat(80) { revision ->
                    db.beginTransaction()
                    try {
                        db.execSQL("UPDATE trips SET name = ? WHERE id = 1", arrayOf("revision-${revision + 1}"))
                        db.execSQL("UPDATE expenses SET title = ? WHERE id = 1601", arrayOf("revision-${revision + 1}"))
                        db.setTransactionSuccessful()
                    } finally {
                        db.endTransaction()
                    }
                    Thread.yield()
                }
            } catch (error: Throwable) {
                writerFailure.set(error)
            } finally {
                db.close()
            }
        }
        writer.start()
        assertTrue("Writer did not start", ready.await(5, java.util.concurrent.TimeUnit.SECONDS))

        repeat(80) {
            val output = java.io.ByteArrayOutputStream()
            store.exportTo(output)
            val snapshot = org.json.JSONObject(output.toString("UTF-8"))
            val tripName = snapshot.getJSONArray("trips").getJSONObject(0).getString("name")
            val expenseTitle = snapshot.getJSONArray("expenses").getJSONObject(0).getString("title")
            assertEquals(
                "A backup must represent one committed SQLite state, not a mixture of two revisions",
                tripName,
                expenseTitle
            )
        }

        writer.join(10_000)
        assertFalse("Concurrent writer did not finish", writer.isAlive)
        writerFailure.get()?.let { throw AssertionError("Concurrent writer failed", it) }
        assertTrue(store.verifyDatabaseIntegrity().isHealthy)
    }


    @Test
    fun bulkExpenseOwnershipValidationStaysWithinSqliteBindParameterLimits() {
        val trips = (1L..1_005L).map { id ->
            Trip(2_000L + id, "Trip $id", "Moscow", "", "", "")
        }
        store.saveTrips(trips)

        val expenses = trips.mapIndexed { index, trip ->
            Expense(4_000L + index, "Expense $index", 10.0, trip.id)
        }
        store.saveExpenses(expenses)

        assertEquals(1_005, store.loadExpenses().size)
        assertTrue(store.verifyDatabaseIntegrity().isHealthy)
    }


    @Test
    fun invalidTripOwnershipIsRejectedBeforeReplacingExistingRecords() {
        val existingTrip = Trip(1L, "Existing trip", "Kazan", "", "", "")
        store.saveTrips(listOf(existingTrip))
        store.saveExpenses(listOf(Expense(2L, "Existing expense", 25.0, 1L)))
        store.saveItinerary(1L, listOf(ItineraryEvent(3L, 1L, "Existing event", "2027-05-01")))
        store.saveTripBudget(TripBudget(4L, 1L, "RUB", 500.0))

        val expenseFailure = runCatching {
            store.saveExpenses(listOf(Expense(5L, "Invalid reference", 40.0, 999_999L)))
        }.exceptionOrNull()
        assertTrue("Unknown expense trip references must be rejected", expenseFailure is IllegalArgumentException)
        assertEquals(listOf(Expense(2L, "Existing expense", 25.0, 1L)), store.loadExpenses())

        val itineraryFailure = runCatching {
            store.saveItinerary(999_999L, emptyList())
        }.exceptionOrNull()
        assertTrue("Unknown itinerary parent trips must be rejected", itineraryFailure is IllegalArgumentException)
        assertEquals(listOf(ItineraryEvent(3L, 1L, "Existing event", "2027-05-01")), store.loadItinerary(1L))

        val budgetFailure = runCatching {
            store.saveTripBudget(TripBudget(6L, 999_999L, "RUB", 700.0))
        }.exceptionOrNull()
        assertTrue("Unknown budget parent trips must be rejected", budgetFailure is IllegalArgumentException)
        assertEquals(TripBudget(4L, 1L, "RUB", 500.0), store.loadTripBudget(1L))
        assertTrue(store.verifyDatabaseIntegrity().isHealthy)
    }

}
