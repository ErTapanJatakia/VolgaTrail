package com.volgatrail.app

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.net.Uri
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.UUID

/**
 * Local-only persistence with an explicit, user-initiated JSON portability format.
 * No network access or background synchronisation is performed by this class.
 */
data class DatabaseIntegrityReport(
    val integrityMessages: List<String>,
    val foreignKeyViolations: List<String>
) {
    val isHealthy: Boolean
        get() = integrityMessages.size == 1 &&
            integrityMessages.single().equals("ok", ignoreCase = true) &&
            foreignKeyViolations.isEmpty()
}

data class BackupImportResult(
    val tripsImported: Int,
    val expensesImported: Int,
    val packingItemsImported: Int,
    val itineraryEventsImported: Int = 0,
    val travelSegmentsImported: Int = 0,
    val accommodationsImported: Int = 0,
    val travelDocumentsImported: Int = 0,
    val emergencyContactsImported: Int = 0,
    val budgetsImported: Int = 0
)

private class WipingByteArrayOutputStream(
    private val maxCapacity: Int = MAX_BACKUP_BYTES
) : java.io.OutputStream() {
    private var buffer = ByteArray(minOf(32 * 1024, maxCapacity))
    private var count = 0

    init {
        require(maxCapacity > 0) { "Maximum backup capacity must be positive" }
    }

    fun size(): Int = count

    override fun write(value: Int) {
        ensureCapacity(count + 1)
        buffer[count++] = value.toByte()
    }

    override fun write(bytes: ByteArray, offset: Int, length: Int) {
        require(offset >= 0 && length >= 0 && offset <= bytes.size - length) {
            "Invalid backup buffer range"
        }
        ensureCapacity(count + length)
        bytes.copyInto(buffer, count, offset, offset + length)
        count += length
    }

    fun takeBytesAndWipe(): ByteArray {
        val copy = buffer.copyOf(count)
        wipe()
        return copy
    }

    fun wipe() {
        buffer.fill(0)
        count = 0
    }

    private fun ensureCapacity(required: Int) {
        require(required <= maxCapacity) { "Backup file exceeds the 10 MB safety limit" }
        if (required <= buffer.size) return
        val nextCapacity = maxOf(required, minOf(maxCapacity, maxOf(1, buffer.size) * 2))
        val replacement = buffer.copyOf(nextCapacity)
        // ByteArrayOutputStream's automatic growth leaves its previous backing
        // array for garbage collection. Clear it immediately before replacing it.
        buffer.fill(0)
        buffer = replacement
    }
}

private const val MAX_BACKUP_BYTES = 10 * 1024 * 1024

private fun decodeBackupUtf8(bytes: ByteArray): String = try {
    StandardCharsets.UTF_8.newDecoder()
        .onMalformedInput(java.nio.charset.CodingErrorAction.REPORT)
        .onUnmappableCharacter(java.nio.charset.CodingErrorAction.REPORT)
        .decode(java.nio.ByteBuffer.wrap(bytes))
        .toString()
} catch (error: java.nio.charset.CharacterCodingException) {
    throw IllegalArgumentException("Backup file is not valid UTF-8", error)
}

private fun readBackupUtf8(input: java.io.InputStream): String {
    val output = WipingByteArrayOutputStream()
    val buffer = ByteArray(8192)
    try {
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            if (count == 0) {
                // Defensive fallback for non-conforming streams that report no progress.
                val singleByte = input.read()
                if (singleByte < 0) break
                require(output.size() < MAX_BACKUP_BYTES) {
                    "Backup file exceeds the 10 MB safety limit"
                }
                output.write(singleByte)
                continue
            }
            require(output.size() <= MAX_BACKUP_BYTES - count) {
                "Backup file exceeds the 10 MB safety limit"
            }
            output.write(buffer, 0, count)
        }
        val bytes = output.takeBytesAndWipe()
        return try {
            decodeBackupUtf8(bytes)
        } finally {
            bytes.fill(0)
        }
    } finally {
        buffer.fill(0)
        output.wipe()
    }
}

class LocalTripStore(context: Context) : AutoCloseable {
    private val appContext = context.applicationContext
    private val helper = VolgaTrailDatabase(appContext)

    /**
     * Runs SQLite's structural integrity check and explicit foreign-key validation.
     * This is an on-demand diagnostic; it does not mutate data or run in the background.
     */
    fun verifyDatabaseIntegrity(): DatabaseIntegrityReport {
        val db = helper.readableDatabase
        // Both PRAGMAs must inspect the same committed database state. Without a
        // transaction, a writer could commit between integrity_check and
        // foreign_key_check, producing a report assembled from two snapshots.
        db.beginTransactionNonExclusive()
        try {
            val integrity = db.rawQuery("PRAGMA integrity_check", null).use { cursor ->
                buildList { while (cursor.moveToNext()) add(cursor.getString(0)) }
            }
            val foreignKeys = db.rawQuery("PRAGMA foreign_key_check", null).use { cursor ->
                buildList {
                    while (cursor.moveToNext()) {
                        val table = cursor.getString(0)
                        val rowId = if (cursor.isNull(1)) "null" else cursor.getString(1)
                        val parent = cursor.getString(2)
                        val constraint = cursor.getInt(3)
                        add("$table row $rowId references missing $parent (constraint $constraint)")
                    }
                }
            }
            db.setTransactionSuccessful()
            return DatabaseIntegrityReport(integrity, foreignKeys)
        } finally {
            db.endTransaction()
        }
    }

    /** Releases the underlying SQLite helper and its open database connection. */
    override fun close() = helper.close()

    fun loadTheme(): String = helper.readableDatabase.rawQuery(
        "SELECT value FROM app_preferences WHERE key = ?", arrayOf("theme")
    ).use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else "white_nights" }

    fun saveTheme(value: String) {
        require(value in setOf(
            "white_nights", "kremlin_ruby", "baikal_ice", "siberian_taiga",
            "northern_aurora", "golden_ring", "volga_sunset", "caucasus",
            "hermitage_emerald", "arctic_expedition"
        )) { "Unsupported VolgaTrail theme" }
        helper.writableDatabase.insertWithOnConflict(
            "app_preferences", null,
            ContentValues().apply { put("key", "theme"); put("value", value) },
            SQLiteDatabase.CONFLICT_REPLACE
        )
    }

    fun loadEnglish(): Boolean = helper.readableDatabase.rawQuery(
        "SELECT value FROM app_preferences WHERE key = ?", arrayOf("english")
    ).use { cursor ->
        cursor.moveToFirst() && cursor.getString(0) == "true"
    }

    fun saveEnglish(value: Boolean) {
        val values = ContentValues().apply {
            put("key", "english")
            put("value", value.toString())
        }
        helper.writableDatabase.insertWithOnConflict(
            "app_preferences", null, values, SQLiteDatabase.CONFLICT_REPLACE
        )
    }

    /**
     * Loads trips and ordered stops in one joined query. The previous per-trip
     * stop lookup made list loading issue one additional SQLite query per trip.
     */
    fun loadTrips(): List<Trip> = helper.readableDatabase.rawQuery(
        """SELECT t.id, t.name, t.destination, t.start_date, t.end_date, t.notes, s.stop
            FROM trips t
            LEFT JOIN itinerary_stops s ON s.trip_id = t.id
            ORDER BY t.rowid, s.position""".trimIndent(),
        null
    ).use { cursor ->
        val rows = LinkedHashMap<Long, Pair<Trip, MutableList<String>>>()
        while (cursor.moveToNext()) {
            val id = cursor.getLong(0)
            val entry = rows.getOrPut(id) {
                Trip(
                    id = id,
                    name = cursor.getString(1),
                    destination = cursor.getString(2),
                    startDate = cursor.getString(3),
                    endDate = cursor.getString(4),
                    notes = cursor.getString(5)
                ) to mutableListOf()
            }
            if (!cursor.isNull(6)) entry.second.add(cursor.getString(6))
        }
        rows.values.map { (trip, stops) -> trip.copy(itineraryStops = stops.toList()) }
    }

    fun saveTrips(items: List<Trip>) {
        require(items.map { it.id }.distinct().size == items.size) { "Trip IDs must be unique" }
        require(items.all { it.id > 0 && TripDraft(
            it.name, it.destination, it.startDate, it.endDate, it.notes, it.itineraryStops
        ).validationError() == null && it.itineraryStops.none { stop -> stop.isBlank() } }) {
            "Trips must have valid IDs, dates, names, destinations and itinerary stops"
        }
        val db = helper.writableDatabase
        db.beginTransaction()
        try {
            val retainedIds = items.map { it.id }.toSet()
            loadTrips().map { it.id }.filterNot { it in retainedIds }.forEach { removedId ->
                db.delete("trips", "id = ?", arrayOf(removedId.toString()))
            }
            items.forEach { trip ->
                val values = ContentValues().apply {
                    put("id", trip.id); put("name", trip.name); put("destination", trip.destination)
                    put("start_date", trip.startDate); put("end_date", trip.endDate); put("notes", trip.notes)
                }
                db.insertWithOnConflict("trips", null, values, SQLiteDatabase.CONFLICT_IGNORE)
                db.update("trips", values, "id = ?", arrayOf(trip.id.toString()))
                db.delete("itinerary_stops", "trip_id = ?", arrayOf(trip.id.toString()))
                trip.itineraryStops.forEachIndexed { index, stop ->
                    db.insertOrThrow(
                        "itinerary_stops", null,
                        ContentValues().apply { put("trip_id", trip.id); put("position", index); put("stop", stop) }
                    )
                }
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun loadExpenses(): List<Expense> = helper.readableDatabase.rawQuery(
        "SELECT id, title, amount, trip_id FROM expenses ORDER BY rowid", null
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

    fun saveExpenses(items: List<Expense>) {
        require(items.map { it.id }.distinct().size == items.size && items.all { it.id > 0 }) {
            "Expense IDs must be positive and unique"
        }
        require(items.all { it.title.isNotBlank() && it.amount.isFinite() && it.amount > 0.0 }) {
            "Expenses must have a description and a positive finite amount"
        }
        val db = helper.writableDatabase
        db.beginTransaction()
        try {
            requireTripIds(db, items.mapNotNull { it.tripId })
            db.delete("expenses", null, null)
            items.forEach { expense ->
                db.insertOrThrow(
                    "expenses",
                    null,
                    ContentValues().apply {
                        put("id", expense.id)
                        put("title", expense.title)
                        put("amount", expense.amount)
                        if (expense.tripId == null) putNull("trip_id") else put("trip_id", expense.tripId)
                    }
                )
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun hasSavedPackingList(): Boolean = helper.readableDatabase.rawQuery(
        "SELECT value FROM app_preferences WHERE key = ?", arrayOf("packing_initialized")
    ).use { it.moveToFirst() && it.getString(0) == "true" }

    fun loadPacking(): List<PackingItem> = helper.readableDatabase.rawQuery(
        "SELECT id, label, packed FROM packing_items ORDER BY rowid", null
    ).use { cursor ->
        buildList {
            while (cursor.moveToNext()) {
                add(PackingItem(cursor.getLong(0), cursor.getString(1), cursor.getInt(2) == 1))
            }
        }
    }

    fun savePacking(items: List<PackingItem>) {
        require(items.map { it.id }.distinct().size == items.size && items.all { it.id > 0 }) {
            "Packing item IDs must be positive and unique"
        }
        require(items.all { it.label.isNotBlank() }) { "Packing item labels cannot be blank" }
        val db = helper.writableDatabase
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
            db.insertWithOnConflict(
                "app_preferences",
                null,
                ContentValues().apply { put("key", "packing_initialized"); put("value", "true") },
                SQLiteDatabase.CONFLICT_REPLACE
            )
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }


    /**
     * Checks trip ownership on the same SQLite connection and inside the caller's
     * write transaction. This closes the validation/write race with concurrent
     * trip deletion or replacement.
     */
    private fun requireTripIds(db: SQLiteDatabase, ids: Collection<Long>) {
        val uniqueIds = ids.toSet()
        if (uniqueIds.isEmpty()) return
        // Stay below SQLite's bind-parameter ceiling even when a bulk expense
        // replacement references a very large number of distinct trips.
        var found = 0
        uniqueIds.toList().chunked(900).forEach { chunk ->
            val placeholders = chunk.joinToString(",") { "?" }
            found += db.rawQuery(
                "SELECT COUNT(*) FROM trips WHERE id IN ($placeholders)",
                chunk.map(Long::toString).toTypedArray()
            ).use { cursor -> cursor.moveToFirst(); cursor.getInt(0) }
        }
        require(found == uniqueIds.size) { "Every travel record must reference an existing trip" }
    }

    fun loadItinerary(tripId: Long): List<ItineraryEvent> =
        helper.readableDatabase.rawQuery(
            "SELECT id, trip_id, title, date, start_time, end_time, location, notes, position FROM itinerary_events WHERE trip_id = ? ORDER BY date, start_time, position, id",
            arrayOf(tripId.toString())
        ).use { cursor ->
            buildList { while (cursor.moveToNext()) add(ItineraryEvent(
                cursor.getLong(0), cursor.getLong(1), cursor.getString(2), cursor.getString(3),
                cursor.getString(4), cursor.getString(5), cursor.getString(6), cursor.getString(7), cursor.getInt(8)
            )) }
        }

    fun saveItinerary(tripId: Long, items: List<ItineraryEvent>) {
        require(items.all { it.tripId == tripId && it.validationError() == null })
        require(items.map { it.id }.distinct().size == items.size)
        val db = helper.writableDatabase
        db.beginTransaction()
        try {
            requireTripIds(db, listOf(tripId))
            db.delete("itinerary_events", "trip_id = ?", arrayOf(tripId.toString()))
            items.forEach { item -> db.insertOrThrow("itinerary_events", null, ContentValues().apply {
                put("id", item.id); put("trip_id", tripId); put("title", item.title); put("date", item.date)
                put("start_time", item.startTime); put("end_time", item.endTime); put("location", item.location)
                put("notes", item.notes); put("position", item.position)
            }) }
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
    }

    fun loadTravelSegments(tripId: Long): List<TravelSegment> =
        helper.readableDatabase.rawQuery(
            "SELECT id, trip_id, type, provider, origin, destination, departure_at, arrival_at, booking_reference, notes, position FROM travel_segments WHERE trip_id = ? ORDER BY position, id",
            arrayOf(tripId.toString())
        ).use { cursor ->
            buildList { while (cursor.moveToNext()) add(TravelSegment(
                cursor.getLong(0), cursor.getLong(1), TravelSegmentType.valueOf(cursor.getString(2)),
                cursor.getString(3), cursor.getString(4), cursor.getString(5), cursor.getString(6),
                cursor.getString(7), cursor.getString(8), cursor.getString(9), cursor.getInt(10)
            )) }
        }

    fun saveTravelSegments(tripId: Long, items: List<TravelSegment>) {
        require(items.all { it.tripId == tripId && it.validationError() == null })
        require(items.map { it.id }.distinct().size == items.size)
        val db = helper.writableDatabase
        db.beginTransaction()
        try {
            requireTripIds(db, listOf(tripId))
            db.delete("travel_segments", "trip_id = ?", arrayOf(tripId.toString()))
            items.forEach { item -> db.insertOrThrow("travel_segments", null, ContentValues().apply {
                put("id", item.id); put("trip_id", tripId); put("type", item.type.name); put("provider", item.provider)
                put("origin", item.origin); put("destination", item.destination); put("departure_at", item.departureAt)
                put("arrival_at", item.arrivalAt); put("booking_reference", item.bookingReference)
                put("notes", item.notes); put("position", item.position)
            }) }
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
    }

    fun loadAccommodations(tripId: Long): List<Accommodation> =
        helper.readableDatabase.rawQuery(
            "SELECT id, trip_id, name, address, check_in_date, check_out_date, booking_reference, contact, notes FROM accommodations WHERE trip_id = ? ORDER BY check_in_date, id",
            arrayOf(tripId.toString())
        ).use { cursor ->
            buildList { while (cursor.moveToNext()) add(Accommodation(
                cursor.getLong(0), cursor.getLong(1), cursor.getString(2), cursor.getString(3),
                cursor.getString(4), cursor.getString(5), cursor.getString(6), cursor.getString(7), cursor.getString(8)
            )) }
        }

    fun saveAccommodations(tripId: Long, items: List<Accommodation>) {
        require(items.all { it.tripId == tripId && it.validationError() == null })
        require(items.map { it.id }.distinct().size == items.size)
        val db = helper.writableDatabase
        db.beginTransaction()
        try {
            requireTripIds(db, listOf(tripId))
            db.delete("accommodations", "trip_id = ?", arrayOf(tripId.toString()))
            items.forEach { item -> db.insertOrThrow("accommodations", null, ContentValues().apply {
                put("id", item.id); put("trip_id", tripId); put("name", item.name); put("address", item.address)
                put("check_in_date", item.checkInDate); put("check_out_date", item.checkOutDate)
                put("booking_reference", item.bookingReference); put("contact", item.contact); put("notes", item.notes)
            }) }
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
    }

    fun loadTravelDocuments(tripId: Long): List<TravelDocument> =
        helper.readableDatabase.rawQuery(
            "SELECT id, trip_id, title, document_type, issuer, expiry_date, reminder_notes FROM travel_documents WHERE trip_id = ? ORDER BY expiry_date, id",
            arrayOf(tripId.toString())
        ).use { cursor ->
            buildList { while (cursor.moveToNext()) add(TravelDocument(
                cursor.getLong(0), cursor.getLong(1), cursor.getString(2), cursor.getString(3),
                cursor.getString(4), cursor.getString(5), cursor.getString(6)
            )) }
        }

    fun saveTravelDocuments(tripId: Long, items: List<TravelDocument>) {
        require(items.all { it.tripId == tripId && it.validationError() == null })
        require(items.map { it.id }.distinct().size == items.size)
        val db = helper.writableDatabase
        db.beginTransaction()
        try {
            requireTripIds(db, listOf(tripId))
            db.delete("travel_documents", "trip_id = ?", arrayOf(tripId.toString()))
            items.forEach { item -> db.insertOrThrow("travel_documents", null, ContentValues().apply {
                put("id", item.id); put("trip_id", tripId); put("title", item.title); put("document_type", item.documentType)
                put("issuer", item.issuer); put("expiry_date", item.expiryDate); put("reminder_notes", item.reminderNotes)
            }) }
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
    }

    fun loadEmergencyContacts(tripId: Long): List<EmergencyContact> =
        helper.readableDatabase.rawQuery(
            "SELECT id, trip_id, name, relationship, phone, notes FROM emergency_contacts WHERE trip_id = ? ORDER BY name, id",
            arrayOf(tripId.toString())
        ).use { cursor ->
            buildList { while (cursor.moveToNext()) add(EmergencyContact(
                cursor.getLong(0), cursor.getLong(1), cursor.getString(2), cursor.getString(3),
                cursor.getString(4), cursor.getString(5)
            )) }
        }

    fun saveEmergencyContacts(tripId: Long, items: List<EmergencyContact>) {
        require(items.all { it.tripId == tripId && it.validationError() == null })
        require(items.map { it.id }.distinct().size == items.size)
        val db = helper.writableDatabase
        db.beginTransaction()
        try {
            requireTripIds(db, listOf(tripId))
            db.delete("emergency_contacts", "trip_id = ?", arrayOf(tripId.toString()))
            items.forEach { item -> db.insertOrThrow("emergency_contacts", null, ContentValues().apply {
                put("id", item.id); put("trip_id", tripId); put("name", item.name); put("relationship", item.relationship)
                put("phone", item.phone); put("notes", item.notes)
            }) }
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
    }

    fun loadTripBudget(tripId: Long): TripBudget? =
        helper.readableDatabase.rawQuery(
            "SELECT id, trip_id, currency_code, planned_amount FROM trip_budgets WHERE trip_id = ?",
            arrayOf(tripId.toString())
        ).use { cursor ->
            if (!cursor.moveToFirst()) null else TripBudget(cursor.getLong(0), cursor.getLong(1), cursor.getString(2), cursor.getDouble(3))
        }

    fun saveTripBudget(budget: TripBudget) {
        require(budget.validationError() == null) { budget.validationError() ?: "Invalid budget" }
        val db = helper.writableDatabase
        // Keep trip existence, ID ownership and REPLACE in one write transaction.
        db.beginTransaction()
        try {
            requireTripIds(db, listOf(budget.tripId))
            val existingTripForId = db.rawQuery(
                "SELECT trip_id FROM trip_budgets WHERE id = ?",
                arrayOf(budget.id.toString())
            ).use { cursor -> if (cursor.moveToFirst()) cursor.getLong(0) else null }
            require(existingTripForId == null || existingTripForId == budget.tripId) {
                "Budget ID is already assigned to another trip"
            }
            db.insertWithOnConflict("trip_budgets", null, ContentValues().apply {
                put("id", budget.id); put("trip_id", budget.tripId); put("currency_code", budget.currencyCode)
                put("planned_amount", budget.plannedAmount)
            }, SQLiteDatabase.CONFLICT_REPLACE)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun deleteTripBudget(tripId: Long) {
        helper.writableDatabase.delete("trip_budgets", "trip_id = ?", arrayOf(tripId.toString()))
    }

    /**
     * SQLite materializes each result row in a CursorWindow (typically around 2 MiB).
     * Reject an individually oversized row using SQL byte counts before loading any
     * user text into a Cursor. This keeps export failure deterministic and prevents
     * SQLiteBlobTooBigException from bypassing the normal backup-size validation.
     */
    private fun ensureBackupRowsFitCursorWindow(db: SQLiteDatabase) {
        val maxSafeRowBytes = 1_500_000L
        // Nullable columns must contribute zero, not NULL: SQL arithmetic with
        // any NULL operand otherwise hides the entire row from MAX/SUM preflight.
        fun textBytes(vararg columns: String): String =
            columns.joinToString(" + ") { "COALESCE(length(CAST($it AS BLOB)), 0)" }
        val rowTextExpressions = listOf(
            "trips" to textBytes("name", "destination", "start_date", "end_date", "notes"),
            "itinerary_stops" to textBytes("stop"),
            "expenses" to textBytes("title"),
            "packing_items" to textBytes("label"),
            "itinerary_events" to textBytes("title", "date", "start_time", "end_time", "location", "notes"),
            "travel_segments" to textBytes("type", "provider", "origin", "destination", "departure_at", "arrival_at", "booking_reference", "notes"),
            "accommodations" to textBytes("name", "address", "check_in_date", "check_out_date", "booking_reference", "contact", "notes"),
            "travel_documents" to textBytes("title", "document_type", "issuer", "expiry_date", "reminder_notes"),
            "emergency_contacts" to textBytes("name", "relationship", "phone", "notes"),
            "trip_budgets" to textBytes("currency_code")
        )
        // Keep the preflight to one SQLite round trip. Scalar aggregates avoid
        // materialising user text in CursorWindows while checking every table.
        val aggregateColumns = rowTextExpressions.flatMap { (table, expression) ->
            listOf(
                "(SELECT COALESCE(MAX($expression), 0) FROM $table)",
                "(SELECT COALESCE(SUM($expression), 0) FROM $table)"
            )
        }
        db.rawQuery("SELECT " + aggregateColumns.joinToString(", "), null).use { cursor ->
            check(cursor.moveToFirst()) { "Backup size preflight did not return aggregate results" }
            var totalTextBytes = 0L
            rowTextExpressions.indices.forEach { index ->
                val largestRowBytes = cursor.getLong(index * 2)
                val tableTextBytes = cursor.getLong(index * 2 + 1)
                require(largestRowBytes <= maxSafeRowBytes) {
                    "A backup record is too large to safely export (10 MB safety limit)"
                }
                // The aggregate UTF-8 payload is a lower bound for final JSON size.
                // Reject definitely oversized data before materialising any rows.
                require(tableTextBytes <= MAX_BACKUP_BYTES.toLong() - totalTextBytes) {
                    "Backup exceeds the 10 MB safety limit"
                }
                totalTextBytes += tableTextBytes
            }
        }
    }

    /** Writes a complete, portable snapshot to a user-selected document URI. */
    @Throws(IOException::class)
    private fun buildBackupJson(): JSONObject {
        val db = helper.readableDatabase
        db.beginTransactionNonExclusive()
        try {
            ensureBackupRowsFitCursorWindow(db)
            val trips = loadTrips()

            // Read each trip-owned category once, in the same SQLite snapshot.
            // Ordering starts with trip_id (the trips INTEGER PRIMARY KEY/rowid),
            // then exactly matches each trip-scoped loader's stable ordering.
            val itineraryEvents = db.rawQuery(
                "SELECT id, trip_id, title, date, start_time, end_time, location, notes, position FROM itinerary_events ORDER BY trip_id, date, start_time, position, id",
                null
            ).use { cursor ->
                buildList { while (cursor.moveToNext()) add(ItineraryEvent(
                    cursor.getLong(0), cursor.getLong(1), cursor.getString(2), cursor.getString(3),
                    cursor.getString(4), cursor.getString(5), cursor.getString(6), cursor.getString(7), cursor.getInt(8)
                )) }
            }
            val travelSegments = db.rawQuery(
                "SELECT id, trip_id, type, provider, origin, destination, departure_at, arrival_at, booking_reference, notes, position FROM travel_segments ORDER BY trip_id, position, id",
                null
            ).use { cursor ->
                buildList { while (cursor.moveToNext()) add(TravelSegment(
                    cursor.getLong(0), cursor.getLong(1), TravelSegmentType.valueOf(cursor.getString(2)),
                    cursor.getString(3), cursor.getString(4), cursor.getString(5), cursor.getString(6),
                    cursor.getString(7), cursor.getString(8), cursor.getString(9), cursor.getInt(10)
                )) }
            }
            val accommodations = db.rawQuery(
                "SELECT id, trip_id, name, address, check_in_date, check_out_date, booking_reference, contact, notes FROM accommodations ORDER BY trip_id, check_in_date, id",
                null
            ).use { cursor ->
                buildList { while (cursor.moveToNext()) add(Accommodation(
                    cursor.getLong(0), cursor.getLong(1), cursor.getString(2), cursor.getString(3),
                    cursor.getString(4), cursor.getString(5), cursor.getString(6), cursor.getString(7), cursor.getString(8)
                )) }
            }
            val travelDocuments = db.rawQuery(
                "SELECT id, trip_id, title, document_type, issuer, expiry_date, reminder_notes FROM travel_documents ORDER BY trip_id, expiry_date, id",
                null
            ).use { cursor ->
                buildList { while (cursor.moveToNext()) add(TravelDocument(
                    cursor.getLong(0), cursor.getLong(1), cursor.getString(2), cursor.getString(3),
                    cursor.getString(4), cursor.getString(5), cursor.getString(6)
                )) }
            }
            val emergencyContacts = db.rawQuery(
                "SELECT id, trip_id, name, relationship, phone, notes FROM emergency_contacts ORDER BY trip_id, name, id",
                null
            ).use { cursor ->
                buildList { while (cursor.moveToNext()) add(EmergencyContact(
                    cursor.getLong(0), cursor.getLong(1), cursor.getString(2), cursor.getString(3),
                    cursor.getString(4), cursor.getString(5)
                )) }
            }
            val tripBudgets = db.rawQuery(
                "SELECT id, trip_id, currency_code, planned_amount FROM trip_budgets ORDER BY trip_id, id",
                null
            ).use { cursor ->
                buildList { while (cursor.moveToNext()) add(TripBudget(
                    cursor.getLong(0), cursor.getLong(1), cursor.getString(2), cursor.getDouble(3)
                )) }
            }

            val root = JSONObject()
                .put("format", "volgatrail-backup")
                .put("schemaVersion", BACKUP_SCHEMA_VERSION)
                .put("exportId", UUID.randomUUID().toString())
                .put("exportedAtEpochMillis", System.currentTimeMillis())
                .put("preferences", JSONObject()
                    .put("english", loadEnglish())
                    .put("packingInitialized", hasSavedPackingList()))
                .put("trips", JSONArray().apply {
                    trips.forEach { trip ->
                        put(JSONObject()
                            .put("id", trip.id)
                            .put("name", trip.name)
                            .put("destination", trip.destination)
                            .put("startDate", trip.startDate)
                            .put("endDate", trip.endDate)
                            .put("notes", trip.notes)
                            .put("itineraryStops", JSONArray(trip.itineraryStops)))
                    }
                })
                .put("expenses", JSONArray().apply {
                    loadExpenses().forEach { expense ->
                        put(JSONObject()
                            .put("id", expense.id)
                            .put("title", expense.title)
                            .put("amount", expense.amount)
                            .put("tripId", expense.tripId ?: JSONObject.NULL))
                    }
                })
                .put("packingItems", JSONArray().apply {
                    loadPacking().forEach { item ->
                        put(JSONObject().put("id", item.id).put("label", item.label).put("packed", item.packed))
                    }
                })
                .put("itineraryEvents", JSONArray().apply {
                    itineraryEvents.forEach { item ->
                        put(JSONObject().put("id", item.id).put("tripId", item.tripId).put("title", item.title)
                            .put("date", item.date).put("startTime", item.startTime).put("endTime", item.endTime)
                            .put("location", item.location).put("notes", item.notes).put("position", item.position))
                    }
                })
                .put("travelSegments", JSONArray().apply {
                    travelSegments.forEach { item ->
                        put(JSONObject().put("id", item.id).put("tripId", item.tripId).put("type", item.type.name)
                            .put("provider", item.provider).put("origin", item.origin).put("destination", item.destination)
                            .put("departureAt", item.departureAt).put("arrivalAt", item.arrivalAt)
                            .put("bookingReference", item.bookingReference).put("notes", item.notes).put("position", item.position))
                    }
                })
                .put("accommodations", JSONArray().apply {
                    accommodations.forEach { item ->
                        put(JSONObject().put("id", item.id).put("tripId", item.tripId).put("name", item.name)
                            .put("address", item.address).put("checkInDate", item.checkInDate).put("checkOutDate", item.checkOutDate)
                            .put("bookingReference", item.bookingReference).put("contact", item.contact).put("notes", item.notes))
                    }
                })
                .put("travelDocuments", JSONArray().apply {
                    travelDocuments.forEach { item ->
                        put(JSONObject().put("id", item.id).put("tripId", item.tripId).put("title", item.title)
                            .put("documentType", item.documentType).put("issuer", item.issuer)
                            .put("expiryDate", item.expiryDate).put("reminderNotes", item.reminderNotes))
                    }
                })
                .put("emergencyContacts", JSONArray().apply {
                    emergencyContacts.forEach { item ->
                        put(JSONObject().put("id", item.id).put("tripId", item.tripId).put("name", item.name)
                            .put("relationship", item.relationship).put("phone", item.phone).put("notes", item.notes))
                    }
                })
                .put("tripBudgets", JSONArray().apply {
                    tripBudgets.forEach { item ->
                        put(JSONObject().put("id", item.id).put("tripId", item.tripId)
                            .put("currencyCode", item.currencyCode).put("plannedAmount", item.plannedAmount))
                    }
                })

            root.put("payloadSha256", backupPayloadSha256(root.toString()))
            db.setTransactionSuccessful()
            return root
        } finally {
            db.endTransaction()
        }
    }

    private fun buildBackupBytes(): ByteArray {
        val bytes = buildBackupJson().toString(2).toByteArray(StandardCharsets.UTF_8)
        if (bytes.size > MAX_BACKUP_BYTES) {
            bytes.fill(0)
            throw IllegalArgumentException("Backup exceeds the 10 MB safety limit")
        }
        return bytes
    }

    private fun writeBackupBytes(output: java.io.OutputStream, bytes: ByteArray) {
        output.write(bytes)
        output.flush()
    }

    /** Writes the current portable JSON snapshot to a user-selected document. */
    @Throws(IOException::class)
    fun exportTo(uri: Uri) {
        // Build and validate the complete snapshot before opening the destination.
        // Some document providers truncate an existing file as soon as it is opened.
        val bytes = buildBackupBytes()
        try {
            val output = appContext.contentResolver.openOutputStream(uri, "wt")
                ?: throw IOException("Unable to open the selected backup destination")
            output.use { writeBackupBytes(it, bytes) }
        } finally {
            bytes.fill(0)
        }
    }

    /** Stream overload for document adapters and deterministic offline tests. */
    fun exportTo(output: java.io.OutputStream) {
        val bytes = buildBackupBytes()
        try {
            writeBackupBytes(output, bytes)
        } finally {
            bytes.fill(0)
        }
    }

    /** Writes an authenticated, password-protected backup to a user-selected document. */
    @Throws(IOException::class, java.security.GeneralSecurityException::class)
    fun exportEncryptedTo(uri: Uri, password: CharArray) {
        // Snapshot first so a database/read/serialization failure cannot truncate
        // a previously existing user-selected destination.
        val payload = buildBackupBytes()
        val envelope = try {
            BackupEncryption.encrypt(payload, password)
        } finally {
            payload.fill(0)
        }
        try {
            // Finish validation and encryption before opening a destination that may
            // be truncated immediately by a document provider.
            val output = appContext.contentResolver.openOutputStream(uri, "w")
                ?: throw IOException("Unable to open the selected encrypted backup destination")
            output.use {
                it.write(envelope)
                it.flush()
            }
        } finally {
            envelope.fill(0)
        }
    }

    /** Stream overload used by document adapters and deterministic offline tests. */
    fun exportEncryptedTo(output: java.io.OutputStream, password: CharArray) {
        val payload = buildBackupBytes()
        try {
            BackupEncryption.encryptStream(java.io.ByteArrayInputStream(payload), output, password)
        } finally {
            payload.fill(0)
        }
    }

    /**
     * Validates the entire backup before changing local data. Replacement is atomic:
     * malformed input or a database error leaves the existing dataset intact.
     */
    @Throws(IOException::class, IllegalArgumentException::class)
    fun importFrom(uri: Uri): BackupImportResult {
        val input = appContext.contentResolver.openInputStream(uri)
            ?: throw IOException("Unable to open the selected backup file")
        return input.use { importFrom(it) }
    }

    /**
     * Validates a plaintext backup without changing the local database.
     * Use this to show an import summary and obtain confirmation before restore.
     */
    fun previewBackup(uri: Uri): BackupImportResult {
        val input = appContext.contentResolver.openInputStream(uri)
            ?: throw IOException("Unable to open the selected backup file")
        return input.use { previewBackup(it) }
    }

    /** Stream overload for non-mutating plaintext backup validation. */
    fun previewBackup(input: java.io.InputStream): BackupImportResult =
        parseBackupText(readBackupUtf8(input), applyRestore = false)

    /** Stream overload with the same size and strict UTF-8 checks as document restore. */
    fun importFrom(input: java.io.InputStream): BackupImportResult =
        parseBackupText(readBackupUtf8(input), applyRestore = true)

    /** Decrypts and validates a backup before the atomic database replacement begins. */
    @Throws(IOException::class, IllegalArgumentException::class, java.security.GeneralSecurityException::class)
    fun importEncryptedFrom(uri: Uri, password: CharArray): BackupImportResult {
        val input = appContext.contentResolver.openInputStream(uri)
            ?: throw IOException("Unable to open the selected encrypted backup")
        return input.use { importEncryptedFrom(it, password) }
    }

    /**
     * Authenticates and validates an encrypted backup without changing local data.
     * The password is used only for this operation and is never retained by the store.
     */
    @Throws(IOException::class, IllegalArgumentException::class, java.security.GeneralSecurityException::class)
    fun previewEncryptedBackup(uri: Uri, password: CharArray): BackupImportResult {
        val input = appContext.contentResolver.openInputStream(uri)
            ?: throw IOException("Unable to open the selected encrypted backup")
        return input.use { previewEncryptedBackup(it, password) }
    }

    /** Stream overload for non-mutating authenticated encrypted-backup validation. */
    fun previewEncryptedBackup(input: java.io.InputStream, password: CharArray): BackupImportResult {
        val plaintext = WipingByteArrayOutputStream()
        return try {
            BackupEncryption.decryptStream(input, plaintext, password)
            val bytes = plaintext.takeBytesAndWipe()
            try {
                parseBackupText(decodeBackupUtf8(bytes), applyRestore = false)
            } finally {
                bytes.fill(0)
            }
        } finally {
            plaintext.wipe()
        }
    }

    /** Stream overload authenticates the full envelope before parsing or changing local data. */
    fun importEncryptedFrom(input: java.io.InputStream, password: CharArray): BackupImportResult {
        val plaintext = WipingByteArrayOutputStream()
        return try {
            BackupEncryption.decryptStream(input, plaintext, password)
            val bytes = plaintext.takeBytesAndWipe()
            try {
                parseBackupText(decodeBackupUtf8(bytes), applyRestore = true)
            } finally {
                bytes.fill(0)
            }
        } finally {
            // Also clear the backing buffer if decryption or parsing fails.
            plaintext.wipe()
        }
    }

    internal fun importBackupTextForTest(jsonText: String): BackupImportResult =
        parseBackupText(jsonText, applyRestore = true)

    internal fun previewBackupTextForTest(jsonText: String): BackupImportResult =
        parseBackupText(jsonText, applyRestore = false)

    private fun parseBackupText(jsonText: String, applyRestore: Boolean): BackupImportResult = try {
        parseBackupTextUnchecked(jsonText, applyRestore)
    } catch (error: JSONException) {
        throw IllegalArgumentException("The backup contains malformed or missing data", error)
    }

    private fun parseBackupTextUnchecked(jsonText: String, applyRestore: Boolean): BackupImportResult {
        val root = try {
            JSONObject(jsonText)
        } catch (error: JSONException) {
            throw IllegalArgumentException("The selected file is not a valid VolgaTrail backup", error)
        }
        require(root.has("format") && root.get("format") is String &&
            root.getString("format") == "volgatrail-backup") { "Unsupported backup file format" }
        val suppliedDigest = if (root.has("payloadSha256")) root.optionalString("payloadSha256") else ""
        if (root.has("payloadSha256")) {
            require(suppliedDigest.matches(Regex("[0-9a-fA-F]{64}"))) {
                "Backup checksum must be a 64-character SHA-256 hexadecimal string"
            }
            root.remove("payloadSha256")
            val calculatedDigest = backupPayloadSha256(root.toString())
            require(suppliedDigest.equals(calculatedDigest, ignoreCase = true)) {
                "Backup integrity check failed; the file may be incomplete or modified"
            }
            root.put("payloadSha256", suppliedDigest)
        }
        val schemaValue = root.opt("schemaVersion")
        require(schemaValue is Number &&
            schemaValue.toDouble().isFinite() &&
            schemaValue.toDouble() % 1.0 == 0.0 &&
            schemaValue.toDouble() in 1.0..BACKUP_SCHEMA_VERSION.toDouble()) {
            "This backup version is not supported by this app version"
        }

        val tripsJson = root.getJSONArray("trips")
        val trips = (0 until tripsJson.length()).map { index ->
            val item = tripsJson.getJSONObject(index)
            val stopsJson = item.optionalArray("itineraryStops") ?: JSONArray()
            Trip(
                id = item.requiredLong("id"),
                name = item.requiredString("name"),
                destination = item.requiredString("destination"),
                startDate = item.optionalString("startDate"),
                endDate = item.optionalString("endDate"),
                notes = item.optionalString("notes"),
                itineraryStops = (0 until stopsJson.length()).map { index ->
                    stopsJson.get(index) as? String
                        ?: throw IllegalArgumentException("Backup itinerary stops must contain only strings")
                }
            )
        }
        require(trips.map { it.id }.distinct().size == trips.size) { "Backup contains duplicate trip IDs" }
        trips.forEach { trip ->
            require(trip.id > 0 && TripDraft(
                trip.name, trip.destination, trip.startDate, trip.endDate, trip.notes, trip.itineraryStops
            ).validationError() == null && trip.itineraryStops.none { it.isBlank() }) {
                "Backup contains an invalid trip or blank itinerary stop"
            }
        }

        val expensesJson = root.getJSONArray("expenses")
        val expenses = (0 until expensesJson.length()).map { index ->
            val item = expensesJson.getJSONObject(index)
            Expense(
                id = item.requiredLong("id"),
                title = item.requiredString("title"),
                amount = item.requiredFiniteDouble("amount"),
                tripId = if (!item.has("tripId") || item.isNull("tripId")) null else item.requiredLong("tripId")
            )
        }
        require(expenses.map { it.id }.distinct().size == expenses.size) { "Backup contains duplicate expense IDs" }
        val tripIds = trips.map { it.id }.toSet()
        expenses.forEach { expense ->
            require(
                expense.id > 0 && ExpenseDraft(expense.title, expense.amount, expense.tripId).validationError() == null &&
                    (expense.tripId == null || expense.tripId in tripIds)
            ) { "Backup contains an invalid expense or broken trip reference" }
        }

        val packingJson = root.getJSONArray("packingItems")
        val packing = (0 until packingJson.length()).map { index ->
            val item = packingJson.getJSONObject(index)
            PackingItem(item.requiredLong("id"), item.requiredString("label"), item.requiredBoolean("packed"))
        }
        require(packing.map { it.id }.distinct().size == packing.size) { "Backup contains duplicate packing IDs" }
        require(packing.all { it.id > 0 && it.label.isNotBlank() }) { "Backup contains an invalid packing item" }

        val itinerary = root.optionalArray("itineraryEvents").toRecords { item -> ItineraryEvent(
            item.requiredLong("id"), item.requiredLong("tripId"), item.requiredString("title"), item.requiredString("date"),
            item.optionalString("startTime"), item.optionalString("endTime"), item.optionalString("location"),
            item.optionalString("notes"), item.optionalInt("position", 0)
        ) }
        val segments = root.optionalArray("travelSegments").toRecords { item -> TravelSegment(
            item.requiredLong("id"), item.requiredLong("tripId"), TravelSegmentType.valueOf(item.requiredString("type")),
            item.optionalString("provider"), item.requiredString("origin"), item.requiredString("destination"),
            item.optionalString("departureAt"), item.optionalString("arrivalAt"), item.optionalString("bookingReference"),
            item.optionalString("notes"), item.optionalInt("position", 0)
        ) }
        val stays = root.optionalArray("accommodations").toRecords { item -> Accommodation(
            item.requiredLong("id"), item.requiredLong("tripId"), item.requiredString("name"), item.optionalString("address"),
            item.optionalString("checkInDate"), item.optionalString("checkOutDate"), item.optionalString("bookingReference"),
            item.optionalString("contact"), item.optionalString("notes")
        ) }
        val documents = root.optionalArray("travelDocuments").toRecords { item -> TravelDocument(
            item.requiredLong("id"), item.requiredLong("tripId"), item.requiredString("title"), item.optionalString("documentType"),
            item.optionalString("issuer"), item.optionalString("expiryDate"), item.optionalString("reminderNotes")
        ) }
        val contacts = root.optionalArray("emergencyContacts").toRecords { item -> EmergencyContact(
            item.requiredLong("id"), item.requiredLong("tripId"), item.requiredString("name"), item.optionalString("relationship"),
            item.requiredString("phone"), item.optionalString("notes")
        ) }
        val budgets = root.optionalArray("tripBudgets").toRecords { item -> TripBudget(
            item.requiredLong("id"), item.requiredLong("tripId"), item.requiredString("currencyCode"), item.requiredFiniteDouble("plannedAmount")
        ) }
        val tripIdsForRecords = trips.map { it.id }.toSet()
        val recordIds = listOf(
            itinerary.map { it.id }, segments.map { it.id }, stays.map { it.id },
            documents.map { it.id }, contacts.map { it.id }, budgets.map { it.id }
        )
        require(recordIds.all { ids -> ids.all { it > 0 } && ids.distinct().size == ids.size }) {
            "Backup contains duplicate or invalid travel record IDs"
        }
        require((itinerary.map { it.tripId } + segments.map { it.tripId } + stays.map { it.tripId } +
            documents.map { it.tripId } + contacts.map { it.tripId } + budgets.map { it.tripId }).all { it in tripIdsForRecords }) {
            "Backup contains a travel record linked to a missing trip"
        }
        require(itinerary.all { it.validationError() == null } && segments.all { it.validationError() == null } &&
            stays.all { it.validationError() == null } && documents.all { it.validationError() == null } &&
            contacts.all { it.validationError() == null } && budgets.all { it.validationError() == null }) {
            "Backup contains invalid travel planning data"
        }

        val preferences = if (root.has("preferences")) {
            require(!root.isNull("preferences")) { "Backup preferences must be a JSON object" }
            root.getJSONObject("preferences")
        } else null
        val english = preferences?.optionalBoolean("english", false) ?: false
        // Older backups did not record this UI state; preserve historical restore behaviour.
        val packingInitialized = preferences?.optionalBoolean("packingInitialized", true) ?: true
        if (applyRestore) {
            replaceAll(trips, expenses, packing, itinerary, segments, stays, documents, contacts, budgets, english, packingInitialized)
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

    private fun replaceAll(
        trips: List<Trip>,
        expenses: List<Expense>,
        packing: List<PackingItem>,
        itinerary: List<ItineraryEvent>,
        segments: List<TravelSegment>,
        stays: List<Accommodation>,
        documents: List<TravelDocument>,
        contacts: List<EmergencyContact>,
        budgets: List<TripBudget>,
        english: Boolean,
        packingInitialized: Boolean
    ) {
        val db = helper.writableDatabase
        db.beginTransaction()
        try {
            db.delete("expenses", null, null)
            db.delete("itinerary_stops", null, null)
            listOf("itinerary_events", "travel_segments", "accommodations", "travel_documents", "emergency_contacts", "trip_budgets")
                .forEach { db.delete(it, null, null) }
            db.delete("trips", null, null)
            db.delete("packing_items", null, null)

            trips.forEach { trip ->
                db.insertOrThrow(
                    "trips", null,
                    ContentValues().apply {
                        put("id", trip.id); put("name", trip.name); put("destination", trip.destination)
                        put("start_date", trip.startDate); put("end_date", trip.endDate); put("notes", trip.notes)
                    }
                )
                trip.itineraryStops.forEachIndexed { index, stop ->
                    db.insertOrThrow(
                        "itinerary_stops", null,
                        ContentValues().apply { put("trip_id", trip.id); put("position", index); put("stop", stop) }
                    )
                }
            }
            expenses.forEach { expense ->
                db.insertOrThrow(
                    "expenses", null,
                    ContentValues().apply {
                        put("id", expense.id); put("title", expense.title); put("amount", expense.amount)
                        if (expense.tripId == null) putNull("trip_id") else put("trip_id", expense.tripId)
                    }
                )
            }
            packing.forEach { item ->
                db.insertOrThrow(
                    "packing_items", null,
                    ContentValues().apply {
                        put("id", item.id); put("label", item.label); put("packed", if (item.packed) 1 else 0)
                    }
                )
            }
            itinerary.forEach { item -> db.insertOrThrow("itinerary_events", null, ContentValues().apply {
                put("id", item.id); put("trip_id", item.tripId); put("title", item.title); put("date", item.date)
                put("start_time", item.startTime); put("end_time", item.endTime); put("location", item.location)
                put("notes", item.notes); put("position", item.position)
            }) }
            segments.forEach { item -> db.insertOrThrow("travel_segments", null, ContentValues().apply {
                put("id", item.id); put("trip_id", item.tripId); put("type", item.type.name); put("provider", item.provider)
                put("origin", item.origin); put("destination", item.destination); put("departure_at", item.departureAt)
                put("arrival_at", item.arrivalAt); put("booking_reference", item.bookingReference)
                put("notes", item.notes); put("position", item.position)
            }) }
            stays.forEach { item -> db.insertOrThrow("accommodations", null, ContentValues().apply {
                put("id", item.id); put("trip_id", item.tripId); put("name", item.name); put("address", item.address)
                put("check_in_date", item.checkInDate); put("check_out_date", item.checkOutDate)
                put("booking_reference", item.bookingReference); put("contact", item.contact); put("notes", item.notes)
            }) }
            documents.forEach { item -> db.insertOrThrow("travel_documents", null, ContentValues().apply {
                put("id", item.id); put("trip_id", item.tripId); put("title", item.title); put("document_type", item.documentType)
                put("issuer", item.issuer); put("expiry_date", item.expiryDate); put("reminder_notes", item.reminderNotes)
            }) }
            contacts.forEach { item -> db.insertOrThrow("emergency_contacts", null, ContentValues().apply {
                put("id", item.id); put("trip_id", item.tripId); put("name", item.name); put("relationship", item.relationship)
                put("phone", item.phone); put("notes", item.notes)
            }) }
            budgets.forEach { item -> db.insertOrThrow("trip_budgets", null, ContentValues().apply {
                put("id", item.id); put("trip_id", item.tripId); put("currency_code", item.currencyCode)
                put("planned_amount", item.plannedAmount)
            }) }
            listOf("english" to english.toString(), "packing_initialized" to packingInitialized.toString()).forEach { (key, value) ->
                db.insertWithOnConflict(
                    "app_preferences", null,
                    ContentValues().apply { put("key", key); put("value", value) },
                    SQLiteDatabase.CONFLICT_REPLACE
                )
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    companion object {
        private const val BACKUP_SCHEMA_VERSION = 2
    }
}


/**
 * Detects accidental corruption and incomplete edits. This is not encryption or
 * an authenticity signature: users must still protect exported files.
 */
internal fun backupPayloadSha256(payload: String): String =
    MessageDigest.getInstance("SHA-256")
        .digest(payload.toByteArray(StandardCharsets.UTF_8))
        .joinToString("") { byte -> "%02x".format(byte.toInt() and 0xff) }

private fun JSONObject.requiredLong(name: String): Long {
    val value = opt(name)
    require(value is Number) { "Backup field '$name' must be a number" }
    return try {
        java.math.BigDecimal(value.toString()).longValueExact()
    } catch (error: ArithmeticException) {
        throw IllegalArgumentException("Backup field '$name' must be a whole 64-bit integer", error)
    } catch (error: NumberFormatException) {
        throw IllegalArgumentException("Backup field '$name' must be a whole 64-bit integer", error)
    }
}

private fun JSONObject.requiredString(name: String): String {
    val value = opt(name)
    return value as? String
        ?: throw IllegalArgumentException("Backup field '$name' must be a string")
}

private fun JSONObject.optionalString(name: String, defaultValue: String = ""): String {
    if (!has(name)) return defaultValue
    require(!isNull(name)) { "Backup field '$name' must be a string" }
    return get(name) as? String
        ?: throw IllegalArgumentException("Backup field '$name' must be a string")
}

private fun JSONObject.requiredBoolean(name: String): Boolean {
    val value = opt(name)
    return value as? Boolean
        ?: throw IllegalArgumentException("Backup field '$name' must be a boolean")
}

private fun JSONObject.requiredFiniteDouble(name: String): Double {
    val value = opt(name)
    require(value is Number) { "Backup field '$name' must be a number" }
    val number = value.toDouble()
    require(number.isFinite()) { "Backup field '$name' must be finite" }
    return number
}

private fun JSONObject.optionalInt(name: String, defaultValue: Int): Int {
    if (!has(name)) return defaultValue
    val value = requiredLong(name)
    require(value in Int.MIN_VALUE.toLong()..Int.MAX_VALUE.toLong()) {
        "Backup field '$name' is outside the supported integer range"
    }
    return value.toInt()
}

private fun JSONObject.optionalBoolean(name: String, defaultValue: Boolean): Boolean? {
    if (!has(name)) return defaultValue
    require(!isNull(name)) { "Backup preference '$name' must be a boolean" }
    return get(name) as? Boolean
        ?: throw IllegalArgumentException("Backup preference '$name' must be a boolean")
}

private fun JSONObject.optionalArray(name: String): JSONArray? {
    if (!has(name)) return null
    require(!isNull(name)) { "Backup collection must be a JSON array" }
    return getJSONArray(name)
}

private inline fun <T> JSONArray?.toRecords(mapper: (JSONObject) -> T): List<T> {
    if (this == null) return emptyList()
    return (0 until length()).map { mapper(getJSONObject(it)) }
}

private class VolgaTrailDatabase(context: Context) :
    SQLiteOpenHelper(context.applicationContext, "volgatrail.db", null, 3) {

    private val legacyPreferences = context.applicationContext.getSharedPreferences("volgatrail_local", Context.MODE_PRIVATE)

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE trips (
                id INTEGER PRIMARY KEY NOT NULL,
                name TEXT NOT NULL,
                destination TEXT NOT NULL,
                start_date TEXT NOT NULL DEFAULT '',
                end_date TEXT NOT NULL DEFAULT '',
                notes TEXT NOT NULL DEFAULT ''
            )""".trimIndent()
        )
        db.execSQL(
            """CREATE TABLE itinerary_stops (
                trip_id INTEGER NOT NULL,
                position INTEGER NOT NULL,
                stop TEXT NOT NULL,
                PRIMARY KEY (trip_id, position),
                FOREIGN KEY (trip_id) REFERENCES trips(id) ON DELETE CASCADE
            )""".trimIndent()
        )
        db.execSQL(
            """CREATE TABLE expenses (
                id INTEGER PRIMARY KEY NOT NULL,
                title TEXT NOT NULL,
                amount REAL NOT NULL CHECK(amount > 0),
                trip_id INTEGER NULL,
                FOREIGN KEY (trip_id) REFERENCES trips(id) ON DELETE SET NULL
            )""".trimIndent()
        )
        db.execSQL(
            """CREATE TABLE packing_items (
                id INTEGER PRIMARY KEY NOT NULL,
                label TEXT NOT NULL,
                packed INTEGER NOT NULL DEFAULT 0 CHECK(packed IN (0, 1))
            )""".trimIndent()
        )
        db.execSQL("CREATE TABLE app_preferences (key TEXT PRIMARY KEY NOT NULL, value TEXT NOT NULL)")
        createTravelTables(db)
        migrateLegacyPreferences(db)
        // The marker is committed in the same SQLite transaction as the migrated rows.
        db.insertOrThrow(
            "app_preferences", null,
            ContentValues().apply {
                put("key", "legacy_preferences_migrated")
                put("value", "true")
            }
        )
    }

    override fun onOpen(db: SQLiteDatabase) {
        super.onOpen(db)
        // SQLiteOpenHelper calls onOpen only after onCreate/onUpgrade has committed.
        // Retire the old source only after the new database is durable; if this
        // preference commit fails, the source remains available for a safe retry.
        val migrationComplete = db.rawQuery(
            "SELECT value FROM app_preferences WHERE key = ?",
            arrayOf("legacy_preferences_migrated")
        ).use { cursor -> cursor.moveToFirst() && cursor.getString(0) == "true" }
        if (migrationComplete) {
            legacyPreferences.edit()
                .remove("trips")
                .remove("expenses")
                .remove("packing")
                .remove("english")
                .commit()
        }
    }


    private fun createTravelTables(db: SQLiteDatabase) {
        db.execSQL("""CREATE TABLE IF NOT EXISTS itinerary_events (
            id INTEGER PRIMARY KEY NOT NULL, trip_id INTEGER NOT NULL, title TEXT NOT NULL,
            date TEXT NOT NULL, start_time TEXT NOT NULL DEFAULT '', end_time TEXT NOT NULL DEFAULT '',
            location TEXT NOT NULL DEFAULT '', notes TEXT NOT NULL DEFAULT '', position INTEGER NOT NULL DEFAULT 0,
            FOREIGN KEY (trip_id) REFERENCES trips(id) ON DELETE CASCADE
        )""".trimIndent())
        db.execSQL("""CREATE TABLE IF NOT EXISTS travel_segments (
            id INTEGER PRIMARY KEY NOT NULL, trip_id INTEGER NOT NULL, type TEXT NOT NULL,
            provider TEXT NOT NULL DEFAULT '', origin TEXT NOT NULL, destination TEXT NOT NULL,
            departure_at TEXT NOT NULL DEFAULT '', arrival_at TEXT NOT NULL DEFAULT '',
            booking_reference TEXT NOT NULL DEFAULT '', notes TEXT NOT NULL DEFAULT '', position INTEGER NOT NULL DEFAULT 0,
            FOREIGN KEY (trip_id) REFERENCES trips(id) ON DELETE CASCADE
        )""".trimIndent())
        db.execSQL("""CREATE TABLE IF NOT EXISTS accommodations (
            id INTEGER PRIMARY KEY NOT NULL, trip_id INTEGER NOT NULL, name TEXT NOT NULL,
            address TEXT NOT NULL DEFAULT '', check_in_date TEXT NOT NULL DEFAULT '',
            check_out_date TEXT NOT NULL DEFAULT '', booking_reference TEXT NOT NULL DEFAULT '',
            contact TEXT NOT NULL DEFAULT '', notes TEXT NOT NULL DEFAULT '',
            FOREIGN KEY (trip_id) REFERENCES trips(id) ON DELETE CASCADE
        )""".trimIndent())
        db.execSQL("""CREATE TABLE IF NOT EXISTS travel_documents (
            id INTEGER PRIMARY KEY NOT NULL, trip_id INTEGER NOT NULL, title TEXT NOT NULL,
            document_type TEXT NOT NULL DEFAULT '', issuer TEXT NOT NULL DEFAULT '',
            expiry_date TEXT NOT NULL DEFAULT '', reminder_notes TEXT NOT NULL DEFAULT '',
            FOREIGN KEY (trip_id) REFERENCES trips(id) ON DELETE CASCADE
        )""".trimIndent())
        db.execSQL("""CREATE TABLE IF NOT EXISTS emergency_contacts (
            id INTEGER PRIMARY KEY NOT NULL, trip_id INTEGER NOT NULL, name TEXT NOT NULL,
            relationship TEXT NOT NULL DEFAULT '', phone TEXT NOT NULL, notes TEXT NOT NULL DEFAULT '',
            FOREIGN KEY (trip_id) REFERENCES trips(id) ON DELETE CASCADE
        )""".trimIndent())
        db.execSQL("""CREATE TABLE IF NOT EXISTS trip_budgets (
            id INTEGER PRIMARY KEY NOT NULL, trip_id INTEGER NOT NULL UNIQUE,
            currency_code TEXT NOT NULL CHECK(length(currency_code) = 3),
            planned_amount REAL NOT NULL CHECK(planned_amount > 0),
            FOREIGN KEY (trip_id) REFERENCES trips(id) ON DELETE CASCADE
        )""".trimIndent())
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_itinerary_trip_date ON itinerary_events(trip_id, date, start_time)")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_transport_trip_position ON travel_segments(trip_id, position)")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_documents_trip_expiry ON travel_documents(trip_id, expiry_date)")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_accommodations_trip_checkin ON accommodations(trip_id, check_in_date, id)")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_contacts_trip_name ON emergency_contacts(trip_id, name, id)")
    }

    private fun migrateLegacyPreferences(db: SQLiteDatabase) {
        // Migration is deliberately fail-closed: malformed legacy data must abort
        // database creation rather than silently dropping one or more categories.
        // SQLiteOpenHelper wraps onCreate in a transaction, so a failed migration
        // leaves the database eligible for a clean retry after the source is fixed.
        val legacy = legacyPreferences
        val trips = legacy.getString("trips", "[]") ?: "[]"
        val expenses = legacy.getString("expenses", "[]") ?: "[]"
        val packing = legacy.getString("packing", "[]") ?: "[]"
        val english = legacy.getBoolean("english", false)

        val tripArray = JSONArray(trips)
        for (index in 0 until tripArray.length()) {
            val item = tripArray.getJSONObject(index)
            val tripId = item.requiredLong("id")
            val name = item.requiredString("name")
            val destination = item.requiredString("destination")
            val startDate = item.optionalString("start")
            val endDate = item.optionalString("end")
            val notes = item.optionalString("notes")
            val stops = item.optionalArray("stops") ?: JSONArray()
            val stopValues = (0 until stops.length()).map { stopIndex ->
                (stops.get(stopIndex) as? String
                    ?: throw IllegalArgumentException("Legacy itinerary stops must contain only strings"))
                    .also { stop ->
                        require(stop.isNotBlank()) { "Legacy itinerary stops cannot be blank" }
                    }
            }
            require(tripId > 0 && TripDraft(name, destination, startDate, endDate, notes, stopValues).validationError() == null) {
                "Legacy trips must have positive IDs, valid names, destinations and dates"
            }
            db.insertOrThrow(
                "trips", null,
                ContentValues().apply {
                    put("id", tripId); put("name", name); put("destination", destination)
                    put("start_date", startDate); put("end_date", endDate); put("notes", notes)
                }
            )
            stopValues.forEachIndexed { stopIndex, stop ->
                db.insertOrThrow(
                    "itinerary_stops", null,
                    ContentValues().apply {
                        put("trip_id", tripId); put("position", stopIndex); put("stop", stop)
                    }
                )
            }
        }

        val expenseArray = JSONArray(expenses)
        for (index in 0 until expenseArray.length()) {
            val item = expenseArray.getJSONObject(index)
            val expenseId = item.requiredLong("id")
            val title = item.requiredString("title")
            val amount = item.requiredFiniteDouble("amount")
            val tripId = if (item.has("tripId") && !item.isNull("tripId")) item.requiredLong("tripId") else null
            require(expenseId > 0 && ExpenseDraft(title, amount, tripId).validationError() == null) {
                "Legacy expenses must have positive IDs, descriptions and finite positive amounts"
            }
            db.insertOrThrow(
                "expenses", null,
                ContentValues().apply {
                    put("id", expenseId); put("title", title); put("amount", amount)
                    if (tripId == null) putNull("trip_id") else put("trip_id", tripId)
                }
            )
        }

        val packingArray = JSONArray(packing)
        for (index in 0 until packingArray.length()) {
            val item = packingArray.getJSONObject(index)
            val itemId = item.requiredLong("id")
            val label = item.requiredString("label")
            val packed = item.requiredBoolean("packed")
            require(itemId > 0 && label.isNotBlank()) {
                "Legacy packing items must have positive IDs and nonblank labels"
            }
            db.insertOrThrow(
                "packing_items", null,
                ContentValues().apply {
                    put("id", itemId); put("label", label); put("packed", if (packed) 1 else 0)
                }
            )
        }

        db.insertOrThrow(
            "app_preferences", null,
            ContentValues().apply { put("key", "english"); put("value", english.toString()) }
        )
        db.insertOrThrow(
            "app_preferences", null,
            ContentValues().apply {
                put("key", "packing_initialized")
                put("value", if (legacy.contains("packing")) "true" else "false")
            }
        )
    }

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 3) createTravelTables(db)
    }
}