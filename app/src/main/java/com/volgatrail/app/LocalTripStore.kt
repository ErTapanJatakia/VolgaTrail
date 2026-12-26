package com.volgatrail.app

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.Closeable
import java.io.InputStream
import java.io.OutputStream
import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.CodingErrorAction

private const val MAX_BACKUP_BYTES = 10 * 1024 * 1024
private const val MAX_SINGLE_ROW_TEXT_BYTES = 1_500_000L
private const val BACKUP_FORMAT = "volgatrail-backup"
private const val BACKUP_SCHEMA_VERSION = 2
private val SHA256_HEX_REGEX = Regex("[0-9a-f]{64}")
private val ID_ALLOCATION_TABLES = setOf(
    "trips",
    "expenses",
    "packing_items",
    "itinerary_events",
    "travel_segments",
    "accommodations",
    "travel_documents",
    "emergency_contacts",
    "trip_budgets"
)

class LocalTripStore(context: Context) : Closeable {
    private val dbHelper = VolgaTrailDatabaseHelper(context.applicationContext)

    override fun close() {
        dbHelper.close()
    }

    // ---- Preferences ----

    fun loadEnglish(): Boolean {
        val db = dbHelper.openReadableSafely()
        return readPreference(db, VolgaTrailDatabaseHelper.PREF_ENGLISH)?.toBooleanStrictOrNull() ?: false
    }

    fun saveEnglish(value: Boolean) {
        val db = dbHelper.openWritableAndFinalizeLegacyMigration()
        VolgaTrailDatabaseHelper.upsertPreference(db, VolgaTrailDatabaseHelper.PREF_ENGLISH, value.toString())
    }

    fun hasSavedPackingList(): Boolean {
        val db = dbHelper.openReadableSafely()
        return readPreference(db, VolgaTrailDatabaseHelper.PREF_PACKING_INITIALIZED) == "true"
    }

    private fun readPreference(db: SQLiteDatabase, key: String): String? =
        db.rawQuery("SELECT value FROM app_preferences WHERE key = ?", arrayOf(key)).use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }

    // ---- Trips ----

    fun loadTrips(): List<Trip> {
        val db = dbHelper.openReadableSafely()
        val stopsByTrip = mutableMapOf<Long, MutableList<String>>()
        db.rawQuery(
            "SELECT trip_id, stop FROM itinerary_stops ORDER BY trip_id ASC, position ASC",
            null
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val tripId = cursor.getLong(0)
                val stop = cursor.getString(1)
                stopsByTrip.getOrPut(tripId) { mutableListOf() }.add(stop)
            }
        }
        return db.rawQuery(
            "SELECT id, name, destination, start_date, end_date, notes FROM trips ORDER BY id ASC",
            null
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    val id = cursor.getLong(0)
                    add(
                        Trip(
                            id = id,
                            name = cursor.getString(1),
                            destination = cursor.getString(2),
                            startDate = cursor.getString(3),
                            endDate = cursor.getString(4),
                            notes = cursor.getString(5),
                            itineraryStops = stopsByTrip[id]?.toList().orEmpty()
                        )
                    )
                }
            }
        }
    }

    fun saveTrips(items: List<Trip>) {
        val seenIds = mutableSetOf<Long>()
        items.forEach { trip ->
            trip.validationError()?.let { throw IllegalArgumentException(it) }
            if (!seenIds.add(trip.id)) throw IllegalArgumentException("Duplicate trip ID: ${trip.id}")
        }
        val db = dbHelper.openWritableAndFinalizeLegacyMigration()
        db.beginTransaction()
        try {
            val existingIds = mutableSetOf<Long>()
            db.rawQuery("SELECT id FROM trips", null).use { cursor ->
                while (cursor.moveToNext()) existingIds.add(cursor.getLong(0))
            }
            val incomingIds = seenIds
            existingIds.filterNot { it in incomingIds }.forEach { removedId ->
                db.delete("trips", "id = ?", arrayOf(removedId.toString()))
            }
            items.forEach { trip ->
                val values = ContentValues().apply {
                    put("id", trip.id)
                    put("name", trip.name)
                    put("destination", trip.destination)
                    put("start_date", trip.startDate)
                    put("end_date", trip.endDate)
                    put("notes", trip.notes)
                }
                if (trip.id in existingIds) {
                    db.update("trips", values, "id = ?", arrayOf(trip.id.toString()))
                } else {
                    db.insertOrThrow("trips", null, values)
                }
                db.delete("itinerary_stops", "trip_id = ?", arrayOf(trip.id.toString()))
                trip.itineraryStops.forEachIndexed { position, stop ->
                    db.insertOrThrow(
                        "itinerary_stops",
                        null,
                        ContentValues().apply {
                            put("trip_id", trip.id)
                            put("position", position)
                            put("stop", stop)
                        }
                    )
                }
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    // ---- Expenses ----

    fun loadExpenses(): List<Expense> {
        val db = dbHelper.openReadableSafely()
        return db.rawQuery(
            "SELECT id, title, amount, trip_id FROM expenses ORDER BY id ASC",
            null
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(
                        Expense(
                            id = cursor.getLong(0),
                            title = cursor.getString(1),
                            amount = cursor.getDouble(2),
                            tripId = if (cursor.isNull(3)) null else cursor.getLong(3)
                        )
                    )
                }
            }
        }
    }

    fun saveExpenses(items: List<Expense>) {
        val seenIds = mutableSetOf<Long>()
        items.forEach { expense ->
            expense.validationError()?.let { throw IllegalArgumentException(it) }
            if (!seenIds.add(expense.id)) throw IllegalArgumentException("Duplicate expense ID: ${expense.id}")
        }
        val db = dbHelper.openWritableAndFinalizeLegacyMigration()
        db.beginTransaction()
        try {
            val validTripIds = loadTripIds(db)
            items.forEach { expense ->
                val tripId = expense.tripId
                if (tripId != null && tripId !in validTripIds) {
                    throw IllegalArgumentException("Expense ${expense.id} references unknown trip $tripId")
                }
            }
            db.delete("expenses", null, null)
            items.forEach { expense ->
                db.insertOrThrow(
                    "expenses",
                    null,
                    ContentValues().apply {
                        put("id", expense.id)
                        put("title", expense.title)
                        put("amount", expense.amount)
                        if (expense.tripId != null) put("trip_id", expense.tripId) else putNull("trip_id")
                    }
                )
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    // ---- Packing ----

    fun loadPacking(): List<PackingItem> {
        val db = dbHelper.openReadableSafely()
        return db.rawQuery(
            "SELECT id, label, packed FROM packing_items ORDER BY id ASC",
            null
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(
                        PackingItem(
                            id = cursor.getLong(0),
                            label = cursor.getString(1),
                            packed = cursor.getInt(2) != 0
                        )
                    )
                }
            }
        }
    }

    fun savePacking(items: List<PackingItem>) {
        val seenIds = mutableSetOf<Long>()
        items.forEach { item ->
            item.validationError()?.let { throw IllegalArgumentException(it) }
            if (!seenIds.add(item.id)) throw IllegalArgumentException("Duplicate packing ID: ${item.id}")
        }
        val db = dbHelper.openWritableAndFinalizeLegacyMigration()
        db.beginTransaction()
        try {
            db.delete("packing_items", null, null)
            items.forEach { item ->
                db.insertOrThrow(
                    "packing_items",
                    null,
                    ContentValues().apply {
                        put("id", item.id)
                        put("label", item.label)
                        put("packed", if (item.packed) 1 else 0)
                    }
                )
            }
            VolgaTrailDatabaseHelper.upsertPreference(db, VolgaTrailDatabaseHelper.PREF_PACKING_INITIALIZED, "true")
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    // ---- Structured trip-owned travel records ----

    fun loadItinerary(tripId: Long): List<ItineraryEvent> {
        val db = dbHelper.openReadableSafely()
        return db.rawQuery(
            """SELECT id, trip_id, title, date, start_time, end_time, location, notes, position
               FROM itinerary_events
               WHERE trip_id = ?
               ORDER BY date ASC, position ASC, id ASC""".trimIndent(),
            arrayOf(tripId.toString())
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(
                        ItineraryEvent(
                            id = cursor.getLong(0),
                            tripId = cursor.getLong(1),
                            title = cursor.getString(2),
                            date = cursor.getString(3),
                            startTime = cursor.getString(4),
                            endTime = cursor.getString(5),
                            location = cursor.getString(6),
                            notes = cursor.getString(7),
                            position = cursor.getInt(8)
                        )
                    )
                }
            }
        }
    }

    fun saveItinerary(tripId: Long, items: List<ItineraryEvent>) {
        val seenIds = mutableSetOf<Long>()
        items.forEach { event ->
            if (event.tripId != tripId) throw IllegalArgumentException("Event ${event.id} does not belong to trip $tripId")
            event.validationError()?.let { throw IllegalArgumentException(it) }
            if (!seenIds.add(event.id)) throw IllegalArgumentException("Duplicate event ID: ${event.id}")
        }
        val db = dbHelper.openWritableAndFinalizeLegacyMigration()
        db.beginTransaction()
        try {
            requireTripExists(db, tripId)
            db.delete("itinerary_events", "trip_id = ?", arrayOf(tripId.toString()))
            items.forEach { event -> insertItineraryEvent(db, event) }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun loadTravelSegments(tripId: Long): List<TravelSegment> {
        val db = dbHelper.openReadableSafely()
        return db.rawQuery(
            """SELECT id, trip_id, type, provider, origin, destination, departure_at, arrival_at, booking_ref, notes, position
               FROM travel_segments
               WHERE trip_id = ?
               ORDER BY position ASC, id ASC""".trimIndent(),
            arrayOf(tripId.toString())
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(
                        TravelSegment(
                            id = cursor.getLong(0),
                            tripId = cursor.getLong(1),
                            type = TravelSegmentType.valueOf(cursor.getString(2)),
                            provider = cursor.getString(3),
                            origin = cursor.getString(4),
                            destination = cursor.getString(5),
                            departureAt = cursor.getString(6),
                            arrivalAt = cursor.getString(7),
                            bookingRef = cursor.getString(8),
                            notes = cursor.getString(9),
                            position = cursor.getInt(10)
                        )
                    )
                }
            }
        }
    }

    fun saveTravelSegments(tripId: Long, items: List<TravelSegment>) {
        val seenIds = mutableSetOf<Long>()
        items.forEach { segment ->
            if (segment.tripId != tripId) throw IllegalArgumentException("Segment ${segment.id} does not belong to trip $tripId")
            segment.validationError()?.let { throw IllegalArgumentException(it) }
            if (!seenIds.add(segment.id)) throw IllegalArgumentException("Duplicate segment ID: ${segment.id}")
        }
        val db = dbHelper.openWritableAndFinalizeLegacyMigration()
        db.beginTransaction()
        try {
            requireTripExists(db, tripId)
            db.delete("travel_segments", "trip_id = ?", arrayOf(tripId.toString()))
            items.forEach { segment -> insertTravelSegment(db, segment) }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun loadAccommodations(tripId: Long): List<Accommodation> {
        val db = dbHelper.openReadableSafely()
        return db.rawQuery(
            """SELECT id, trip_id, name, address, check_in_date, check_out_date, confirmation_code, phone, notes
               FROM accommodations
               WHERE trip_id = ?
               ORDER BY check_in_date ASC, id ASC""".trimIndent(),
            arrayOf(tripId.toString())
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(
                        Accommodation(
                            id = cursor.getLong(0),
                            tripId = cursor.getLong(1),
                            name = cursor.getString(2),
                            address = cursor.getString(3),
                            checkInDate = cursor.getString(4),
                            checkOutDate = cursor.getString(5),
                            confirmationCode = cursor.getString(6),
                            phone = cursor.getString(7),
                            notes = cursor.getString(8)
                        )
                    )
                }
            }
        }
    }

    fun saveAccommodations(tripId: Long, items: List<Accommodation>) {
        val seenIds = mutableSetOf<Long>()
        items.forEach { stay ->
            if (stay.tripId != tripId) throw IllegalArgumentException("Accommodation ${stay.id} does not belong to trip $tripId")
            stay.validationError()?.let { throw IllegalArgumentException(it) }
            if (!seenIds.add(stay.id)) throw IllegalArgumentException("Duplicate accommodation ID: ${stay.id}")
        }
        val db = dbHelper.openWritableAndFinalizeLegacyMigration()
        db.beginTransaction()
        try {
            requireTripExists(db, tripId)
            db.delete("accommodations", "trip_id = ?", arrayOf(tripId.toString()))
            items.forEach { stay -> insertAccommodation(db, stay) }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun loadTravelDocuments(tripId: Long): List<TravelDocument> {
        val db = dbHelper.openReadableSafely()
        return db.rawQuery(
            """SELECT id, trip_id, title, document_type, issuer, expiry_date, notes
               FROM travel_documents
               WHERE trip_id = ?
               ORDER BY expiry_date ASC, id ASC""".trimIndent(),
            arrayOf(tripId.toString())
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(
                        TravelDocument(
                            id = cursor.getLong(0),
                            tripId = cursor.getLong(1),
                            title = cursor.getString(2),
                            documentType = cursor.getString(3),
                            issuer = cursor.getString(4),
                            expiryDate = cursor.getString(5),
                            notes = cursor.getString(6)
                        )
                    )
                }
            }
        }
    }

    fun saveTravelDocuments(tripId: Long, items: List<TravelDocument>) {
        val seenIds = mutableSetOf<Long>()
        items.forEach { doc ->
            if (doc.tripId != tripId) throw IllegalArgumentException("Document ${doc.id} does not belong to trip $tripId")
            doc.validationError()?.let { throw IllegalArgumentException(it) }
            if (!seenIds.add(doc.id)) throw IllegalArgumentException("Duplicate document ID: ${doc.id}")
        }
        val db = dbHelper.openWritableAndFinalizeLegacyMigration()
        db.beginTransaction()
        try {
            requireTripExists(db, tripId)
            db.delete("travel_documents", "trip_id = ?", arrayOf(tripId.toString()))
            items.forEach { doc -> insertTravelDocument(db, doc) }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun loadEmergencyContacts(tripId: Long): List<EmergencyContact> {
        val db = dbHelper.openReadableSafely()
        return db.rawQuery(
            """SELECT id, trip_id, name, relationship, phone, notes
               FROM emergency_contacts
               WHERE trip_id = ?
               ORDER BY name ASC, id ASC""".trimIndent(),
            arrayOf(tripId.toString())
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(
                        EmergencyContact(
                            id = cursor.getLong(0),
                            tripId = cursor.getLong(1),
                            name = cursor.getString(2),
                            relationship = cursor.getString(3),
                            phone = cursor.getString(4),
                            notes = cursor.getString(5)
                        )
                    )
                }
            }
        }
    }

    fun saveEmergencyContacts(tripId: Long, items: List<EmergencyContact>) {
        val seenIds = mutableSetOf<Long>()
        items.forEach { contact ->
            if (contact.tripId != tripId) throw IllegalArgumentException("Contact ${contact.id} does not belong to trip $tripId")
            contact.validationError()?.let { throw IllegalArgumentException(it) }
            if (!seenIds.add(contact.id)) throw IllegalArgumentException("Duplicate contact ID: ${contact.id}")
        }
        val db = dbHelper.openWritableAndFinalizeLegacyMigration()
        db.beginTransaction()
        try {
            requireTripExists(db, tripId)
            db.delete("emergency_contacts", "trip_id = ?", arrayOf(tripId.toString()))
            items.forEach { contact -> insertEmergencyContact(db, contact) }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun loadTripBudget(tripId: Long): TripBudget? {
        val db = dbHelper.openReadableSafely()
        return db.rawQuery(
            "SELECT id, trip_id, currency_code, planned_amount FROM trip_budgets WHERE trip_id = ?",
            arrayOf(tripId.toString())
        ).use { cursor ->
            if (cursor.moveToFirst()) {
                TripBudget(
                    id = cursor.getLong(0),
                    tripId = cursor.getLong(1),
                    currencyCode = cursor.getString(2),
                    plannedAmount = cursor.getDouble(3)
                )
            } else {
                null
            }
        }
    }

    fun saveTripBudget(budget: TripBudget) {
        budget.validationError()?.let { throw IllegalArgumentException(it) }
        val db = dbHelper.openWritableAndFinalizeLegacyMigration()
        db.beginTransaction()
        try {
            requireTripExists(db, budget.tripId)
            val existingOwner = db.rawQuery(
                "SELECT trip_id FROM trip_budgets WHERE id = ?",
                arrayOf(budget.id.toString())
            ).use { cursor ->
                if (cursor.moveToFirst()) cursor.getLong(0) else null
            }
            if (existingOwner != null && existingOwner != budget.tripId) {
                throw IllegalArgumentException("Budget ID ${budget.id} belongs to another trip")
            }
            db.delete("trip_budgets", "trip_id = ?", arrayOf(budget.tripId.toString()))
            insertTripBudget(db, budget)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun deleteTripBudget(tripId: Long) {
        val db = dbHelper.openWritableAndFinalizeLegacyMigration()
        db.delete("trip_budgets", "trip_id = ?", arrayOf(tripId.toString()))
    }

    // ---- Read-only integrity diagnostics ----

    fun verifyDatabaseIntegrity(): DatabaseIntegrityReport {
        val db = dbHelper.openReadableSafely()
        val integrityMessages = db.rawQuery("PRAGMA integrity_check", null).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(cursor.getString(0))
                }
            }
        }
        val foreignKeyViolations = db.rawQuery("PRAGMA foreign_key_check", null).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    val table = cursor.getString(0)
                    val rowId = cursor.getLong(1)
                    val parent = cursor.getString(2)
                    add("$table row $rowId references missing $parent")
                }
            }
        }
        return DatabaseIntegrityReport(
            integrityMessages = integrityMessages,
            foreignKeyViolations = foreignKeyViolations
        )
    }

    private val idAllocationLock = Any()

    /**
     * Computes a table-wide unique record ID strictly above any existing row ID
     * across all trips. Table names are validated against a fixed allowlist.
     */
    internal fun nextRecordId(table: String): Long = synchronized(idAllocationLock) {
        require(table in ID_ALLOCATION_TABLES) { "Unsupported table for ID allocation: $table" }
        val db = dbHelper.openReadableSafely()
        val maxExisting = db.rawQuery("SELECT COALESCE(MAX(id), 0) FROM $table", null).use { cursor ->
            if (cursor.moveToFirst()) cursor.getLong(0) else 0L
        }
        check(maxExisting < Long.MAX_VALUE) { "Record ID range exhausted for table $table" }
        maxOf(System.currentTimeMillis(), maxExisting + 1L)
    }

    // ---- Export / Import (Plaintext & Encrypted) ----

    fun exportTo(output: OutputStream) {
        val bytes = buildBackupPayloadBytes()
        try {
            output.write(bytes)
            output.flush()
        } finally {
            bytes.fill(0)
        }
    }

    fun exportEncryptedTo(output: OutputStream, password: CharArray) {
        val plaintext = buildBackupPayloadBytes()
        val encrypted = try {
            BackupEncryption.encrypt(plaintext, password)
        } finally {
            plaintext.fill(0)
        }
        try {
            output.write(encrypted)
            output.flush()
        } finally {
            encrypted.fill(0)
        }
    }

    fun importFrom(input: InputStream): BackupImportResult {
        val raw = readBoundedStream(input, MAX_BACKUP_BYTES)
        return try {
            importBackupJsonText(decodeStrictUtf8(raw))
        } finally {
            raw.fill(0)
        }
    }

    /**
     * Fully validates a plaintext backup and returns its import counts without
     * changing trips, records, preferences, or the SQLite schema.
     */
    fun previewBackup(input: InputStream): BackupImportResult {
        val raw = readBoundedStream(input, MAX_BACKUP_BYTES)
        return try {
            importBackupJsonText(decodeStrictUtf8(raw), applyRestore = false)
        } finally {
            raw.fill(0)
        }
    }

    fun importEncryptedFrom(input: InputStream, password: CharArray): BackupImportResult {
        val encrypted = readBoundedStream(input, MAX_BACKUP_BYTES + 1024)
        val plaintext = try {
            BackupEncryption.decrypt(encrypted, password)
        } finally {
            encrypted.fill(0)
        }
        return try {
            if (plaintext.size > MAX_BACKUP_BYTES) {
                throw IllegalArgumentException("Decrypted backup exceeds the 10 MiB limit")
            }
            val text = decodeStrictUtf8(plaintext)
            importBackupJsonText(text)
        } finally {
            plaintext.fill(0)
        }
    }

    /**
     * Authenticates and fully validates an encrypted backup without applying it.
     * Uses the existing VTB1 envelope and never retains the supplied passphrase.
     */
    fun previewEncryptedBackup(input: InputStream, password: CharArray): BackupImportResult {
        val encrypted = readBoundedStream(input, MAX_BACKUP_BYTES + 1024)
        val plaintext = try {
            BackupEncryption.decrypt(encrypted, password)
        } finally {
            encrypted.fill(0)
        }
        return try {
            if (plaintext.size > MAX_BACKUP_BYTES) {
                throw IllegalArgumentException("Decrypted backup exceeds the 10 MiB limit")
            }
            importBackupJsonText(decodeStrictUtf8(plaintext), applyRestore = false)
        } finally {
            plaintext.fill(0)
        }
    }

    internal fun importBackupTextForTest(payload: String): BackupImportResult =
        importBackupJsonText(payload)

    internal fun previewBackupTextForTest(payload: String): BackupImportResult =
        importBackupJsonText(payload, applyRestore = false)

    private fun buildBackupPayloadBytes(): ByteArray {
        val db = dbHelper.openReadableSafely()
        preflightCheckExportSize(db)

        val english = readPreference(db, VolgaTrailDatabaseHelper.PREF_ENGLISH)?.toBooleanStrictOrNull() ?: false
        val packingInitialized = readPreference(db, VolgaTrailDatabaseHelper.PREF_PACKING_INITIALIZED) == "true"

        val trips = loadTrips()
        val expenses = loadExpenses()
        val packing = loadPacking()
        val itinerary = loadAllItineraryEvents(db)
        val segments = loadAllTravelSegments(db)
        val stays = loadAllAccommodations(db)
        val documents = loadAllTravelDocuments(db)
        val contacts = loadAllEmergencyContacts(db)
        val budgets = loadAllTripBudgets(db)

        val root = JSONObject()
            .put("format", BACKUP_FORMAT)
            .put("schemaVersion", BACKUP_SCHEMA_VERSION)
            .put(
                "preferences",
                JSONObject()
                    .put("english", english)
                    .put("packingInitialized", packingInitialized)
            )
            .put("trips", JSONArray().apply {
                trips.forEach { trip ->
                    put(
                        JSONObject()
                            .put("id", trip.id)
                            .put("name", trip.name)
                            .put("destination", trip.destination)
                            .put("startDate", trip.startDate)
                            .put("endDate", trip.endDate)
                            .put("notes", trip.notes)
                            .put("itineraryStops", JSONArray(trip.itineraryStops))
                    )
                }
            })
            .put("expenses", JSONArray().apply {
                expenses.forEach { expense ->
                    put(
                        JSONObject()
                            .put("id", expense.id)
                            .put("title", expense.title)
                            .put("amount", expense.amount)
                            .put("tripId", expense.tripId ?: JSONObject.NULL)
                    )
                }
            })
            .put("packingItems", JSONArray().apply {
                packing.forEach { item ->
                    put(
                        JSONObject()
                            .put("id", item.id)
                            .put("label", item.label)
                            .put("packed", item.packed)
                    )
                }
            })
            .put("itineraryEvents", JSONArray().apply {
                itinerary.forEach { event ->
                    put(
                        JSONObject()
                            .put("id", event.id)
                            .put("tripId", event.tripId)
                            .put("title", event.title)
                            .put("date", event.date)
                            .put("startTime", event.startTime)
                            .put("endTime", event.endTime)
                            .put("location", event.location)
                            .put("notes", event.notes)
                            .put("position", event.position)
                    )
                }
            })
            .put("travelSegments", JSONArray().apply {
                segments.forEach { seg ->
                    put(
                        JSONObject()
                            .put("id", seg.id)
                            .put("tripId", seg.tripId)
                            .put("type", seg.type.name)
                            .put("provider", seg.provider)
                            .put("origin", seg.origin)
                            .put("destination", seg.destination)
                            .put("departureAt", seg.departureAt)
                            .put("arrivalAt", seg.arrivalAt)
                            .put("bookingRef", seg.bookingRef)
                            .put("notes", seg.notes)
                            .put("position", seg.position)
                    )
                }
            })
            .put("accommodations", JSONArray().apply {
                stays.forEach { stay ->
                    put(
                        JSONObject()
                            .put("id", stay.id)
                            .put("tripId", stay.tripId)
                            .put("name", stay.name)
                            .put("address", stay.address)
                            .put("checkInDate", stay.checkInDate)
                            .put("checkOutDate", stay.checkOutDate)
                            .put("confirmationCode", stay.confirmationCode)
                            .put("phone", stay.phone)
                            .put("notes", stay.notes)
                    )
                }
            })
            .put("travelDocuments", JSONArray().apply {
                documents.forEach { doc ->
                    put(
                        JSONObject()
                            .put("id", doc.id)
                            .put("tripId", doc.tripId)
                            .put("title", doc.title)
                            .put("documentType", doc.documentType)
                            .put("issuer", doc.issuer)
                            .put("expiryDate", doc.expiryDate)
                            .put("notes", doc.notes)
                    )
                }
            })
            .put("emergencyContacts", JSONArray().apply {
                contacts.forEach { contact ->
                    put(
                        JSONObject()
                            .put("id", contact.id)
                            .put("tripId", contact.tripId)
                            .put("name", contact.name)
                            .put("relationship", contact.relationship)
                            .put("phone", contact.phone)
                            .put("notes", contact.notes)
                    )
                }
            })
            .put("tripBudgets", JSONArray().apply {
                budgets.forEach { budget ->
                    put(
                        JSONObject()
                            .put("id", budget.id)
                            .put("tripId", budget.tripId)
                            .put("currencyCode", budget.currencyCode)
                            .put("plannedAmount", budget.plannedAmount)
                    )
                }
            })

        val unsignedPayload = root.toString()
        val digest = backupPayloadSha256(unsignedPayload)
        root.put("payloadSha256", digest)
        val bytes = root.toString().toByteArray(Charsets.UTF_8)
        if (bytes.size > MAX_BACKUP_BYTES) {
            throw IllegalArgumentException("Backup payload exceeds the 10 MiB limit")
        }
        return bytes
    }

    private fun preflightCheckExportSize(db: SQLiteDatabase) {
        val columnChecks = listOf(
            "trips" to listOf("name", "destination", "start_date", "end_date", "notes"),
            "itinerary_stops" to listOf("stop"),
            "expenses" to listOf("title"),
            "packing_items" to listOf("label"),
            "itinerary_events" to listOf("title", "date", "start_time", "end_time", "location", "notes"),
            "travel_segments" to listOf("type", "provider", "origin", "destination", "departure_at", "arrival_at", "booking_ref", "notes"),
            "accommodations" to listOf("name", "address", "check_in_date", "check_out_date", "confirmation_code", "phone", "notes"),
            "travel_documents" to listOf("title", "document_type", "issuer", "expiry_date", "notes"),
            "emergency_contacts" to listOf("name", "relationship", "phone", "notes"),
            "trip_budgets" to listOf("currency_code")
        )
        var aggregateBytes = 0L
        columnChecks.forEach { (table, cols) ->
            val maxExpr = cols.joinToString(" + ") { "COALESCE(LENGTH(CAST($it AS BLOB)), 0)" }
            db.rawQuery("SELECT COALESCE(MAX($maxExpr), 0), COALESCE(SUM($maxExpr), 0) FROM $table", null).use { cursor ->
                if (cursor.moveToFirst()) {
                    val maxRowBytes = cursor.getLong(0)
                    val totalTableBytes = cursor.getLong(1)
                    if (maxRowBytes > MAX_SINGLE_ROW_TEXT_BYTES) {
                        throw IllegalArgumentException("A record in $table exceeds the safe export row limit")
                    }
                    aggregateBytes += totalTableBytes
                    if (aggregateBytes > MAX_BACKUP_BYTES) {
                        throw IllegalArgumentException("Backup text size exceeds the 10 MiB limit")
                    }
                }
            }
        }
    }

    private fun importBackupJsonText(text: String, applyRestore: Boolean = true): BackupImportResult {
        val byteSize = text.toByteArray(Charsets.UTF_8).size
        if (byteSize > MAX_BACKUP_BYTES) {
            throw IllegalArgumentException("Backup exceeds the 10 MiB limit")
        }
        val root = try {
            val trimmed = text.trim()
            if (!trimmed.startsWith("{")) throw IllegalArgumentException("Backup root must be a JSON object")
            JSONObject(trimmed)
        } catch (e: JSONException) {
            throw IllegalArgumentException("Malformed backup JSON: ${e.message}")
        }

        // Validate format and schemaVersion strictly
        val format = VolgaTrailDatabaseHelper.requireStrictString(root, "format")
        if (format != BACKUP_FORMAT) throw IllegalArgumentException("Unsupported backup format: $format")
        val schemaVersion = VolgaTrailDatabaseHelper.requireStrictLong(root, "schemaVersion")
        if (schemaVersion !in listOf(1L, 2L)) {
            throw IllegalArgumentException("Unsupported backup schemaVersion: $schemaVersion")
        }

        // Optional checksum validation when present
        if (root.has("payloadSha256")) {
            val checksum = VolgaTrailDatabaseHelper.requireStrictString(root, "payloadSha256")
            if (!checksum.matches(SHA256_HEX_REGEX)) {
                throw IllegalArgumentException("Malformed payloadSha256 checksum")
            }
            val unsigned = JSONObject(root.toString())
            unsigned.remove("payloadSha256")
            val computed = backupPayloadSha256(unsigned.toString())
            if (computed != checksum) {
                throw IllegalArgumentException("Backup checksum mismatch")
            }
        }

        // Optional preferences
        var englishPref: Boolean? = null
        var packingInitPref: Boolean? = null
        if (root.has("preferences")) {
            if (root.isNull("preferences")) throw IllegalArgumentException("preferences must be an object")
            val prefsObj = root.optJSONObject("preferences")
                ?: throw IllegalArgumentException("preferences must be an object")
            englishPref = VolgaTrailDatabaseHelper.optionalStrictBoolean(prefsObj, "english")
            packingInitPref = VolgaTrailDatabaseHelper.optionalStrictBoolean(prefsObj, "packingInitialized")
        }

        // Core collections
        val trips = parseTrips(requireStrictArray(root, "trips"))
        val tripIds = trips.map { it.id }.toSet()
        val expenses = parseExpenses(requireStrictArray(root, "expenses"), tripIds)
        val packing = parsePacking(requireStrictArray(root, "packingItems"))

        // Structured v2 collections (optional when schemaVersion == 1 or omitted)
        val itinerary = parseItinerary(optionalStrictArray(root, "itineraryEvents"), tripIds)
        val segments = parseSegments(optionalStrictArray(root, "travelSegments"), tripIds)
        val stays = parseAccommodations(optionalStrictArray(root, "accommodations"), tripIds)
        val documents = parseDocuments(optionalStrictArray(root, "travelDocuments"), tripIds)
        val contacts = parseContacts(optionalStrictArray(root, "emergencyContacts"), tripIds)
        val budgets = parseBudgets(optionalStrictArray(root, "tripBudgets"), tripIds)

        if (applyRestore) {
            // Atomic database replacement
            val db = dbHelper.openWritableAndFinalizeLegacyMigration()
            db.beginTransaction()
            try {
                db.delete("trip_budgets", null, null)
                db.delete("emergency_contacts", null, null)
                db.delete("travel_documents", null, null)
                db.delete("accommodations", null, null)
                db.delete("travel_segments", null, null)
                db.delete("itinerary_events", null, null)
                db.delete("expenses", null, null)
                db.delete("packing_items", null, null)
                db.delete("itinerary_stops", null, null)
                db.delete("trips", null, null)
    
                trips.forEach { trip ->
                    db.insertOrThrow(
                        "trips",
                        null,
                        ContentValues().apply {
                            put("id", trip.id)
                            put("name", trip.name)
                            put("destination", trip.destination)
                            put("start_date", trip.startDate)
                            put("end_date", trip.endDate)
                            put("notes", trip.notes)
                        }
                    )
                    trip.itineraryStops.forEachIndexed { position, stop ->
                        db.insertOrThrow(
                            "itinerary_stops",
                            null,
                            ContentValues().apply {
                                put("trip_id", trip.id)
                                put("position", position)
                                put("stop", stop)
                            }
                        )
                    }
                }
                expenses.forEach { expense ->
                    db.insertOrThrow(
                        "expenses",
                        null,
                        ContentValues().apply {
                            put("id", expense.id)
                            put("title", expense.title)
                            put("amount", expense.amount)
                            if (expense.tripId != null) put("trip_id", expense.tripId) else putNull("trip_id")
                        }
                    )
                }
                packing.forEach { item ->
                    db.insertOrThrow(
                        "packing_items",
                        null,
                        ContentValues().apply {
                            put("id", item.id)
                            put("label", item.label)
                            put("packed", if (item.packed) 1 else 0)
                        }
                    )
                }
                itinerary.forEach { insertItineraryEvent(db, it) }
                segments.forEach { insertTravelSegment(db, it) }
                stays.forEach { insertAccommodation(db, it) }
                documents.forEach { insertTravelDocument(db, it) }
                contacts.forEach { insertEmergencyContact(db, it) }
                budgets.forEach { insertTripBudget(db, it) }
    
                englishPref?.let {
                    VolgaTrailDatabaseHelper.upsertPreference(db, VolgaTrailDatabaseHelper.PREF_ENGLISH, it.toString())
                }
                when {
                    packingInitPref != null -> VolgaTrailDatabaseHelper.upsertPreference(
                        db,
                        VolgaTrailDatabaseHelper.PREF_PACKING_INITIALIZED,
                        packingInitPref.toString()
                    )
                    packing.isNotEmpty() -> VolgaTrailDatabaseHelper.upsertPreference(
                        db,
                        VolgaTrailDatabaseHelper.PREF_PACKING_INITIALIZED,
                        "true"
                    )
                }
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
    
        }

        return BackupImportResult(
            tripsImported = trips.size,
            expensesImported = expenses.size,
            packingItemsImported = packing.size,
            itineraryEventsImported = itinerary.size,
            travelSegmentsImported = segments.size,
            accommodationsImported = stays.size,
            travelDocumentsImported = documents.size,
            emergencyContactsImported = contacts.size,
            budgetsImported = budgets.size
        )
    }

    // ---- Parsing helpers ----

    private fun requireStrictArray(obj: JSONObject, key: String): JSONArray {
        if (!obj.has(key) || obj.isNull(key)) throw IllegalArgumentException("Missing required array '$key'")
        return obj.optJSONArray(key) ?: throw IllegalArgumentException("Field '$key' must be an array")
    }

    private fun optionalStrictArray(obj: JSONObject, key: String): JSONArray {
        if (!obj.has(key)) return JSONArray()
        if (obj.isNull(key)) throw IllegalArgumentException("Optional array '$key' must not be null")
        return obj.optJSONArray(key) ?: throw IllegalArgumentException("Field '$key' must be an array")
    }

    private fun parseTrips(array: JSONArray): List<Trip> {
        val seenIds = mutableSetOf<Long>()
        return (0 until array.length()).map { i ->
            val obj = array.optJSONObject(i) ?: throw IllegalArgumentException("Trip entry must be an object")
            val id = VolgaTrailDatabaseHelper.requireStrictLong(obj, "id")
            if (!seenIds.add(id)) throw IllegalArgumentException("Duplicate trip ID in backup: $id")
            val stops = if (obj.has("itineraryStops")) {
                if (obj.isNull("itineraryStops")) throw IllegalArgumentException("itineraryStops must be an array")
                val arr = obj.optJSONArray("itineraryStops")
                    ?: throw IllegalArgumentException("itineraryStops must be an array")
                (0 until arr.length()).map { idx ->
                    val el = arr.get(idx)
                    if (el !is String) throw IllegalArgumentException("Itinerary stop must be a string")
                    if (el.isBlank()) throw IllegalArgumentException("Itinerary stop must not be blank")
                    el
                }
            } else {
                emptyList()
            }
            val trip = Trip(
                id = id,
                name = VolgaTrailDatabaseHelper.requireStrictString(obj, "name"),
                destination = VolgaTrailDatabaseHelper.requireStrictString(obj, "destination"),
                startDate = VolgaTrailDatabaseHelper.optionalStrictString(obj, "startDate"),
                endDate = VolgaTrailDatabaseHelper.optionalStrictString(obj, "endDate"),
                notes = VolgaTrailDatabaseHelper.optionalStrictString(obj, "notes"),
                itineraryStops = stops
            )
            trip.validationError()?.let { throw IllegalArgumentException(it) }
            trip
        }
    }

    private fun parseExpenses(array: JSONArray, tripIds: Set<Long>): List<Expense> {
        val seenIds = mutableSetOf<Long>()
        return (0 until array.length()).map { i ->
            val obj = array.optJSONObject(i) ?: throw IllegalArgumentException("Expense entry must be an object")
            val id = VolgaTrailDatabaseHelper.requireStrictLong(obj, "id")
            if (!seenIds.add(id)) throw IllegalArgumentException("Duplicate expense ID in backup: $id")
            val tripId = VolgaTrailDatabaseHelper.optionalStrictLong(obj, "tripId")
            if (tripId != null && tripId !in tripIds) {
                throw IllegalArgumentException("Expense $id references unknown trip $tripId")
            }
            val expense = Expense(
                id = id,
                title = VolgaTrailDatabaseHelper.requireStrictString(obj, "title"),
                amount = VolgaTrailDatabaseHelper.requireStrictDouble(obj, "amount"),
                tripId = tripId
            )
            expense.validationError()?.let { throw IllegalArgumentException(it) }
            expense
        }
    }

    private fun parsePacking(array: JSONArray): List<PackingItem> {
        val seenIds = mutableSetOf<Long>()
        return (0 until array.length()).map { i ->
            val obj = array.optJSONObject(i) ?: throw IllegalArgumentException("Packing entry must be an object")
            val id = VolgaTrailDatabaseHelper.requireStrictLong(obj, "id")
            if (!seenIds.add(id)) throw IllegalArgumentException("Duplicate packing ID in backup: $id")
            val item = PackingItem(
                id = id,
                label = VolgaTrailDatabaseHelper.requireStrictString(obj, "label"),
                packed = VolgaTrailDatabaseHelper.requireStrictBoolean(obj, "packed")
            )
            item.validationError()?.let { throw IllegalArgumentException(it) }
            item
        }
    }

    private fun parseItinerary(array: JSONArray, tripIds: Set<Long>): List<ItineraryEvent> {
        val seenIds = mutableSetOf<Long>()
        return (0 until array.length()).map { i ->
            val obj = array.optJSONObject(i) ?: throw IllegalArgumentException("Itinerary entry must be an object")
            val id = VolgaTrailDatabaseHelper.requireStrictLong(obj, "id")
            if (!seenIds.add(id)) throw IllegalArgumentException("Duplicate itinerary ID: $id")
            val tripId = VolgaTrailDatabaseHelper.requireStrictLong(obj, "tripId")
            if (tripId !in tripIds) throw IllegalArgumentException("Itinerary event $id references unknown trip $tripId")
            val event = ItineraryEvent(
                id = id,
                tripId = tripId,
                title = VolgaTrailDatabaseHelper.requireStrictString(obj, "title"),
                date = VolgaTrailDatabaseHelper.requireStrictString(obj, "date"),
                startTime = VolgaTrailDatabaseHelper.optionalStrictString(obj, "startTime"),
                endTime = VolgaTrailDatabaseHelper.optionalStrictString(obj, "endTime"),
                location = VolgaTrailDatabaseHelper.optionalStrictString(obj, "location"),
                notes = VolgaTrailDatabaseHelper.optionalStrictString(obj, "notes"),
                position = VolgaTrailDatabaseHelper.optionalStrictInt(obj, "position", 0)
            )
            event.validationError()?.let { throw IllegalArgumentException(it) }
            event
        }
    }

    private fun parseSegments(array: JSONArray, tripIds: Set<Long>): List<TravelSegment> {
        val seenIds = mutableSetOf<Long>()
        return (0 until array.length()).map { i ->
            val obj = array.optJSONObject(i) ?: throw IllegalArgumentException("Segment entry must be an object")
            val id = VolgaTrailDatabaseHelper.requireStrictLong(obj, "id")
            if (!seenIds.add(id)) throw IllegalArgumentException("Duplicate segment ID: $id")
            val tripId = VolgaTrailDatabaseHelper.requireStrictLong(obj, "tripId")
            if (tripId !in tripIds) throw IllegalArgumentException("Travel segment $id references unknown trip $tripId")
            val typeStr = VolgaTrailDatabaseHelper.requireStrictString(obj, "type")
            val type = runCatching { TravelSegmentType.valueOf(typeStr) }
                .getOrElse { throw IllegalArgumentException("Invalid segment type: $typeStr") }
            val segment = TravelSegment(
                id = id,
                tripId = tripId,
                type = type,
                provider = VolgaTrailDatabaseHelper.optionalStrictString(obj, "provider"),
                origin = VolgaTrailDatabaseHelper.requireStrictString(obj, "origin"),
                destination = VolgaTrailDatabaseHelper.requireStrictString(obj, "destination"),
                departureAt = VolgaTrailDatabaseHelper.optionalStrictString(obj, "departureAt"),
                arrivalAt = VolgaTrailDatabaseHelper.optionalStrictString(obj, "arrivalAt"),
                bookingRef = VolgaTrailDatabaseHelper.optionalStrictString(obj, "bookingRef"),
                notes = VolgaTrailDatabaseHelper.optionalStrictString(obj, "notes"),
                position = VolgaTrailDatabaseHelper.optionalStrictInt(obj, "position", 0)
            )
            segment.validationError()?.let { throw IllegalArgumentException(it) }
            segment
        }
    }

    private fun parseAccommodations(array: JSONArray, tripIds: Set<Long>): List<Accommodation> {
        val seenIds = mutableSetOf<Long>()
        return (0 until array.length()).map { i ->
            val obj = array.optJSONObject(i) ?: throw IllegalArgumentException("Accommodation entry must be an object")
            val id = VolgaTrailDatabaseHelper.requireStrictLong(obj, "id")
            if (!seenIds.add(id)) throw IllegalArgumentException("Duplicate accommodation ID: $id")
            val tripId = VolgaTrailDatabaseHelper.requireStrictLong(obj, "tripId")
            if (tripId !in tripIds) throw IllegalArgumentException("Accommodation $id references unknown trip $tripId")
            val stay = Accommodation(
                id = id,
                tripId = tripId,
                name = VolgaTrailDatabaseHelper.requireStrictString(obj, "name"),
                address = VolgaTrailDatabaseHelper.optionalStrictString(obj, "address"),
                checkInDate = VolgaTrailDatabaseHelper.optionalStrictString(obj, "checkInDate"),
                checkOutDate = VolgaTrailDatabaseHelper.optionalStrictString(obj, "checkOutDate"),
                confirmationCode = VolgaTrailDatabaseHelper.optionalStrictString(obj, "confirmationCode"),
                phone = VolgaTrailDatabaseHelper.optionalStrictString(obj, "phone"),
                notes = VolgaTrailDatabaseHelper.optionalStrictString(obj, "notes")
            )
            stay.validationError()?.let { throw IllegalArgumentException(it) }
            stay
        }
    }

    private fun parseDocuments(array: JSONArray, tripIds: Set<Long>): List<TravelDocument> {
        val seenIds = mutableSetOf<Long>()
        return (0 until array.length()).map { i ->
            val obj = array.optJSONObject(i) ?: throw IllegalArgumentException("Document entry must be an object")
            val id = VolgaTrailDatabaseHelper.requireStrictLong(obj, "id")
            if (!seenIds.add(id)) throw IllegalArgumentException("Duplicate document ID: $id")
            val tripId = VolgaTrailDatabaseHelper.requireStrictLong(obj, "tripId")
            if (tripId !in tripIds) throw IllegalArgumentException("Document $id references unknown trip $tripId")
            val doc = TravelDocument(
                id = id,
                tripId = tripId,
                title = VolgaTrailDatabaseHelper.requireStrictString(obj, "title"),
                documentType = VolgaTrailDatabaseHelper.optionalStrictString(obj, "documentType"),
                issuer = VolgaTrailDatabaseHelper.optionalStrictString(obj, "issuer"),
                expiryDate = VolgaTrailDatabaseHelper.optionalStrictString(obj, "expiryDate"),
                notes = VolgaTrailDatabaseHelper.optionalStrictString(obj, "notes")
            )
            doc.validationError()?.let { throw IllegalArgumentException(it) }
            doc
        }
    }

    private fun parseContacts(array: JSONArray, tripIds: Set<Long>): List<EmergencyContact> {
        val seenIds = mutableSetOf<Long>()
        return (0 until array.length()).map { i ->
            val obj = array.optJSONObject(i) ?: throw IllegalArgumentException("Contact entry must be an object")
            val id = VolgaTrailDatabaseHelper.requireStrictLong(obj, "id")
            if (!seenIds.add(id)) throw IllegalArgumentException("Duplicate contact ID: $id")
            val tripId = VolgaTrailDatabaseHelper.requireStrictLong(obj, "tripId")
            if (tripId !in tripIds) throw IllegalArgumentException("Contact $id references unknown trip $tripId")
            val contact = EmergencyContact(
                id = id,
                tripId = tripId,
                name = VolgaTrailDatabaseHelper.requireStrictString(obj, "name"),
                relationship = VolgaTrailDatabaseHelper.optionalStrictString(obj, "relationship"),
                phone = VolgaTrailDatabaseHelper.requireStrictString(obj, "phone"),
                notes = VolgaTrailDatabaseHelper.optionalStrictString(obj, "notes")
            )
            contact.validationError()?.let { throw IllegalArgumentException(it) }
            contact
        }
    }

    private fun parseBudgets(array: JSONArray, tripIds: Set<Long>): List<TripBudget> {
        val seenIds = mutableSetOf<Long>()
        val seenTripIds = mutableSetOf<Long>()
        return (0 until array.length()).map { i ->
            val obj = array.optJSONObject(i) ?: throw IllegalArgumentException("Budget entry must be an object")
            val id = VolgaTrailDatabaseHelper.requireStrictLong(obj, "id")
            if (!seenIds.add(id)) throw IllegalArgumentException("Duplicate budget ID: $id")
            val tripId = VolgaTrailDatabaseHelper.requireStrictLong(obj, "tripId")
            if (tripId !in tripIds) throw IllegalArgumentException("Budget $id references unknown trip $tripId")
            if (!seenTripIds.add(tripId)) throw IllegalArgumentException("Duplicate budget for trip $tripId")
            val budget = TripBudget(
                id = id,
                tripId = tripId,
                currencyCode = VolgaTrailDatabaseHelper.requireStrictString(obj, "currencyCode"),
                plannedAmount = VolgaTrailDatabaseHelper.requireStrictDouble(obj, "plannedAmount")
            )
            budget.validationError()?.let { throw IllegalArgumentException(it) }
            budget
        }
    }

    // ---- Low-level SQL helpers ----

    private fun loadTripIds(db: SQLiteDatabase): Set<Long> =
        db.rawQuery("SELECT id FROM trips", null).use { cursor ->
            buildSet { while (cursor.moveToNext()) add(cursor.getLong(0)) }
        }

    private fun requireTripExists(db: SQLiteDatabase, tripId: Long) {
        val exists = db.rawQuery("SELECT 1 FROM trips WHERE id = ?", arrayOf(tripId.toString())).use { it.moveToFirst() }
        if (!exists) throw IllegalArgumentException("Trip $tripId does not exist")
    }

    private fun insertItineraryEvent(db: SQLiteDatabase, event: ItineraryEvent) {
        db.insertOrThrow(
            "itinerary_events",
            null,
            ContentValues().apply {
                put("id", event.id)
                put("trip_id", event.tripId)
                put("title", event.title)
                put("date", event.date)
                put("start_time", event.startTime)
                put("end_time", event.endTime)
                put("location", event.location)
                put("notes", event.notes)
                put("position", event.position)
            }
        )
    }

    private fun insertTravelSegment(db: SQLiteDatabase, segment: TravelSegment) {
        db.insertOrThrow(
            "travel_segments",
            null,
            ContentValues().apply {
                put("id", segment.id)
                put("trip_id", segment.tripId)
                put("type", segment.type.name)
                put("provider", segment.provider)
                put("origin", segment.origin)
                put("destination", segment.destination)
                put("departure_at", segment.departureAt)
                put("arrival_at", segment.arrivalAt)
                put("booking_ref", segment.bookingRef)
                put("notes", segment.notes)
                put("position", segment.position)
            }
        )
    }

    private fun insertAccommodation(db: SQLiteDatabase, stay: Accommodation) {
        db.insertOrThrow(
            "accommodations",
            null,
            ContentValues().apply {
                put("id", stay.id)
                put("trip_id", stay.tripId)
                put("name", stay.name)
                put("address", stay.address)
                put("check_in_date", stay.checkInDate)
                put("check_out_date", stay.checkOutDate)
                put("confirmation_code", stay.confirmationCode)
                put("phone", stay.phone)
                put("notes", stay.notes)
            }
        )
    }

    private fun insertTravelDocument(db: SQLiteDatabase, doc: TravelDocument) {
        db.insertOrThrow(
            "travel_documents",
            null,
            ContentValues().apply {
                put("id", doc.id)
                put("trip_id", doc.tripId)
                put("title", doc.title)
                put("document_type", doc.documentType)
                put("issuer", doc.issuer)
                put("expiry_date", doc.expiryDate)
                put("notes", doc.notes)
            }
        )
    }

    private fun insertEmergencyContact(db: SQLiteDatabase, contact: EmergencyContact) {
        db.insertOrThrow(
            "emergency_contacts",
            null,
            ContentValues().apply {
                put("id", contact.id)
                put("trip_id", contact.tripId)
                put("name", contact.name)
                put("relationship", contact.relationship)
                put("phone", contact.phone)
                put("notes", contact.notes)
            }
        )
    }

    private fun insertTripBudget(db: SQLiteDatabase, budget: TripBudget) {
        db.insertOrThrow(
            "trip_budgets",
            null,
            ContentValues().apply {
                put("id", budget.id)
                put("trip_id", budget.tripId)
                put("currency_code", budget.currencyCode)
                put("planned_amount", budget.plannedAmount)
            }
        )
    }

    private fun loadAllItineraryEvents(db: SQLiteDatabase): List<ItineraryEvent> =
        db.rawQuery(
            "SELECT id, trip_id, title, date, start_time, end_time, location, notes, position FROM itinerary_events ORDER BY trip_id ASC, date ASC, position ASC, id ASC",
            null
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(
                        ItineraryEvent(
                            cursor.getLong(0), cursor.getLong(1), cursor.getString(2),
                            cursor.getString(3), cursor.getString(4), cursor.getString(5),
                            cursor.getString(6), cursor.getString(7), cursor.getInt(8)
                        )
                    )
                }
            }
        }

    private fun loadAllTravelSegments(db: SQLiteDatabase): List<TravelSegment> =
        db.rawQuery(
            "SELECT id, trip_id, type, provider, origin, destination, departure_at, arrival_at, booking_ref, notes, position FROM travel_segments ORDER BY trip_id ASC, position ASC, id ASC",
            null
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(
                        TravelSegment(
                            cursor.getLong(0), cursor.getLong(1), TravelSegmentType.valueOf(cursor.getString(2)),
                            cursor.getString(3), cursor.getString(4), cursor.getString(5),
                            cursor.getString(6), cursor.getString(7), cursor.getString(8),
                            cursor.getString(9), cursor.getInt(10)
                        )
                    )
                }
            }
        }

    private fun loadAllAccommodations(db: SQLiteDatabase): List<Accommodation> =
        db.rawQuery(
            "SELECT id, trip_id, name, address, check_in_date, check_out_date, confirmation_code, phone, notes FROM accommodations ORDER BY trip_id ASC, check_in_date ASC, id ASC",
            null
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(
                        Accommodation(
                            cursor.getLong(0), cursor.getLong(1), cursor.getString(2),
                            cursor.getString(3), cursor.getString(4), cursor.getString(5),
                            cursor.getString(6), cursor.getString(7), cursor.getString(8)
                        )
                    )
                }
            }
        }

    private fun loadAllTravelDocuments(db: SQLiteDatabase): List<TravelDocument> =
        db.rawQuery(
            "SELECT id, trip_id, title, document_type, issuer, expiry_date, notes FROM travel_documents ORDER BY trip_id ASC, expiry_date ASC, id ASC",
            null
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(
                        TravelDocument(
                            cursor.getLong(0), cursor.getLong(1), cursor.getString(2),
                            cursor.getString(3), cursor.getString(4), cursor.getString(5),
                            cursor.getString(6)
                        )
                    )
                }
            }
        }

    private fun loadAllEmergencyContacts(db: SQLiteDatabase): List<EmergencyContact> =
        db.rawQuery(
            "SELECT id, trip_id, name, relationship, phone, notes FROM emergency_contacts ORDER BY trip_id ASC, name ASC, id ASC",
            null
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(
                        EmergencyContact(
                            cursor.getLong(0), cursor.getLong(1), cursor.getString(2),
                            cursor.getString(3), cursor.getString(4), cursor.getString(5)
                        )
                    )
                }
            }
        }

    private fun loadAllTripBudgets(db: SQLiteDatabase): List<TripBudget> =
        db.rawQuery(
            "SELECT id, trip_id, currency_code, planned_amount FROM trip_budgets ORDER BY trip_id ASC, id ASC",
            null
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(
                        TripBudget(
                            cursor.getLong(0), cursor.getLong(1), cursor.getString(2), cursor.getDouble(3)
                        )
                    )
                }
            }
        }

    private fun readBoundedStream(input: InputStream, maxBytes: Int): ByteArray {
        val buffer = ByteArray(8192)
        val out = ByteArrayOutputStream()
        var total = 0
        while (true) {
            val read = input.read(buffer)
            if (read <= 0) break
            total += read
            if (total > maxBytes) {
                throw IllegalArgumentException("Backup stream exceeds the 10 MiB limit")
            }
            out.write(buffer, 0, read)
        }
        return out.toByteArray()
    }

    private fun decodeStrictUtf8(bytes: ByteArray): String {
        val decoder = Charsets.UTF_8.newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT)
        return try {
            decoder.decode(ByteBuffer.wrap(bytes)).toString()
        } catch (_: CharacterCodingException) {
            throw IllegalArgumentException("Backup contains invalid UTF-8 bytes")
        }
    }
}
