package com.volgatrail.app

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

internal class VolgaTrailDatabaseHelper(
    private val appContext: Context
) : SQLiteOpenHelper(appContext, DATABASE_NAME, null, DATABASE_VERSION) {

    @Volatile
    private var legacyMigrationCompleted = false

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        createCoreTables(db)
        createStructuredTables(db)
        createVersionTwoIndexes(db)
        createVersionThreeIndexes(db)
        migrateLegacySharedPreferencesIfPresent(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            createStructuredTables(db)
            createVersionTwoIndexes(db)
        }
        if (oldVersion < 3) {
            createVersionThreeIndexes(db)
        }
    }

    fun openWritableAndFinalizeLegacyMigration(): SQLiteDatabase {
        val db = writableDatabase
        if (legacyMigrationCompleted) {
            retireLegacySharedPreferences()
            legacyMigrationCompleted = false
        }
        return db
    }

    fun openReadableSafely(): SQLiteDatabase {
        // Ensure onCreate/onUpgrade run through writableDatabase first so legacy
        // migration or schema upgrades never silently hit an uninitialized file.
        return openWritableAndFinalizeLegacyMigration()
    }

    private fun createCoreTables(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE IF NOT EXISTS trips (
                id INTEGER PRIMARY KEY NOT NULL,
                name TEXT NOT NULL,
                destination TEXT NOT NULL,
                start_date TEXT NOT NULL DEFAULT '',
                end_date TEXT NOT NULL DEFAULT '',
                notes TEXT NOT NULL DEFAULT ''
            )""".trimIndent()
        )
        db.execSQL(
            """CREATE TABLE IF NOT EXISTS itinerary_stops (
                trip_id INTEGER NOT NULL,
                position INTEGER NOT NULL,
                stop TEXT NOT NULL,
                PRIMARY KEY (trip_id, position),
                FOREIGN KEY (trip_id) REFERENCES trips(id) ON DELETE CASCADE
            )""".trimIndent()
        )
        db.execSQL(
            """CREATE TABLE IF NOT EXISTS expenses (
                id INTEGER PRIMARY KEY NOT NULL,
                title TEXT NOT NULL,
                amount REAL NOT NULL CHECK(amount > 0),
                trip_id INTEGER NULL,
                FOREIGN KEY (trip_id) REFERENCES trips(id) ON DELETE SET NULL
            )""".trimIndent()
        )
        db.execSQL(
            """CREATE TABLE IF NOT EXISTS packing_items (
                id INTEGER PRIMARY KEY NOT NULL,
                label TEXT NOT NULL,
                packed INTEGER NOT NULL DEFAULT 0 CHECK(packed IN (0, 1))
            )""".trimIndent()
        )
        db.execSQL(
            """CREATE TABLE IF NOT EXISTS app_preferences (
                key TEXT PRIMARY KEY NOT NULL,
                value TEXT NOT NULL
            )""".trimIndent()
        )
    }

    private fun createStructuredTables(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE IF NOT EXISTS itinerary_events (
                id INTEGER PRIMARY KEY NOT NULL,
                trip_id INTEGER NOT NULL,
                title TEXT NOT NULL,
                date TEXT NOT NULL,
                start_time TEXT NOT NULL DEFAULT '',
                end_time TEXT NOT NULL DEFAULT '',
                location TEXT NOT NULL DEFAULT '',
                notes TEXT NOT NULL DEFAULT '',
                position INTEGER NOT NULL DEFAULT 0 CHECK(position >= 0),
                FOREIGN KEY (trip_id) REFERENCES trips(id) ON DELETE CASCADE
            )""".trimIndent()
        )
        db.execSQL(
            """CREATE TABLE IF NOT EXISTS travel_segments (
                id INTEGER PRIMARY KEY NOT NULL,
                trip_id INTEGER NOT NULL,
                type TEXT NOT NULL,
                provider TEXT NOT NULL DEFAULT '',
                origin TEXT NOT NULL,
                destination TEXT NOT NULL,
                departure_at TEXT NOT NULL DEFAULT '',
                arrival_at TEXT NOT NULL DEFAULT '',
                booking_ref TEXT NOT NULL DEFAULT '',
                notes TEXT NOT NULL DEFAULT '',
                position INTEGER NOT NULL DEFAULT 0 CHECK(position >= 0),
                FOREIGN KEY (trip_id) REFERENCES trips(id) ON DELETE CASCADE
            )""".trimIndent()
        )
        db.execSQL(
            """CREATE TABLE IF NOT EXISTS accommodations (
                id INTEGER PRIMARY KEY NOT NULL,
                trip_id INTEGER NOT NULL,
                name TEXT NOT NULL,
                address TEXT NOT NULL DEFAULT '',
                check_in_date TEXT NOT NULL DEFAULT '',
                check_out_date TEXT NOT NULL DEFAULT '',
                confirmation_code TEXT NOT NULL DEFAULT '',
                phone TEXT NOT NULL DEFAULT '',
                notes TEXT NOT NULL DEFAULT '',
                FOREIGN KEY (trip_id) REFERENCES trips(id) ON DELETE CASCADE
            )""".trimIndent()
        )
        db.execSQL(
            """CREATE TABLE IF NOT EXISTS travel_documents (
                id INTEGER PRIMARY KEY NOT NULL,
                trip_id INTEGER NOT NULL,
                title TEXT NOT NULL,
                document_type TEXT NOT NULL DEFAULT '',
                issuer TEXT NOT NULL DEFAULT '',
                expiry_date TEXT NOT NULL DEFAULT '',
                notes TEXT NOT NULL DEFAULT '',
                FOREIGN KEY (trip_id) REFERENCES trips(id) ON DELETE CASCADE
            )""".trimIndent()
        )
        db.execSQL(
            """CREATE TABLE IF NOT EXISTS emergency_contacts (
                id INTEGER PRIMARY KEY NOT NULL,
                trip_id INTEGER NOT NULL,
                name TEXT NOT NULL,
                relationship TEXT NOT NULL DEFAULT '',
                phone TEXT NOT NULL DEFAULT '',
                notes TEXT NOT NULL DEFAULT '',
                FOREIGN KEY (trip_id) REFERENCES trips(id) ON DELETE CASCADE
            )""".trimIndent()
        )
        db.execSQL(
            """CREATE TABLE IF NOT EXISTS trip_budgets (
                id INTEGER PRIMARY KEY NOT NULL,
                trip_id INTEGER NOT NULL UNIQUE,
                currency_code TEXT NOT NULL,
                planned_amount REAL NOT NULL CHECK(planned_amount > 0),
                FOREIGN KEY (trip_id) REFERENCES trips(id) ON DELETE CASCADE
            )""".trimIndent()
        )
    }

    private fun createVersionTwoIndexes(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS idx_itinerary_trip_date ON itinerary_events(trip_id, date, position, id)"
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS idx_transport_trip_position ON travel_segments(trip_id, position, id)"
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS idx_documents_trip_expiry ON travel_documents(trip_id, expiry_date, id)"
        )
    }

    private fun createVersionThreeIndexes(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS idx_accommodations_trip_checkin ON accommodations(trip_id, check_in_date, id)"
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS idx_contacts_trip_name ON emergency_contacts(trip_id, name, id)"
        )
    }

    private fun migrateLegacySharedPreferencesIfPresent(db: SQLiteDatabase) {
        val prefs = appContext.getSharedPreferences(LEGACY_PREFS_NAME, Context.MODE_PRIVATE)
        val hasAny = LEGACY_KEYS.any { prefs.contains(it) }
        if (!hasAny) return

        val tripsRaw = prefs.getString("trips", null)
        if (tripsRaw != null) {
            val array = parseStrictJsonArray(tripsRaw, "trips")
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: throw JSONException("Legacy trip entry must be an object")
                val id = requireStrictLong(obj, "id")
                val name = requireStrictString(obj, "name")
                val destination = requireStrictString(obj, "destination")
                val start = optionalStrictString(obj, "start")
                val end = optionalStrictString(obj, "end")
                val notes = optionalStrictString(obj, "notes")
                val stops = if (obj.has("stops")) {
                    if (obj.isNull("stops")) throw JSONException("Legacy stops must be an array")
                    val stopsArray = obj.optJSONArray("stops")
                        ?: throw JSONException("Legacy stops must be an array")
                    (0 until stopsArray.length()).map { idx ->
                        val stopVal = stopsArray.get(idx)
                        if (stopVal !is String) {
                            throw JSONException("Legacy itinerary stop must be a string")
                        }
                        if (stopVal.isBlank()) {
                            throw IllegalArgumentException("Legacy itinerary stop must not be blank")
                        }
                        stopVal
                    }
                } else {
                    emptyList()
                }
                val trip = Trip(id, name, destination, start, end, notes, stops)
                trip.validationError()?.let { throw IllegalArgumentException(it) }

                val values = ContentValues().apply {
                    put("id", trip.id)
                    put("name", trip.name)
                    put("destination", trip.destination)
                    put("start_date", trip.startDate)
                    put("end_date", trip.endDate)
                    put("notes", trip.notes)
                }
                db.insertOrThrow("trips", null, values)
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
        }

        val expensesRaw = prefs.getString("expenses", null)
        if (expensesRaw != null) {
            val array = parseStrictJsonArray(expensesRaw, "expenses")
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: throw JSONException("Legacy expense entry must be an object")
                val id = requireStrictLong(obj, "id")
                val title = requireStrictString(obj, "title")
                val amount = requireStrictDouble(obj, "amount")
                val tripId = optionalStrictLong(obj, "tripId")
                val expense = Expense(id, title, amount, tripId)
                expense.validationError()?.let { throw IllegalArgumentException(it) }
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
        }

        val packingRaw = prefs.getString("packing", null)
        if (packingRaw != null) {
            val array = parseStrictJsonArray(packingRaw, "packing")
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: throw JSONException("Legacy packing entry must be an object")
                val id = requireStrictLong(obj, "id")
                val label = requireStrictString(obj, "label")
                val packed = requireStrictBoolean(obj, "packed")
                val item = PackingItem(id, label, packed)
                item.validationError()?.let { throw IllegalArgumentException(it) }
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
            upsertPreference(db, PREF_PACKING_INITIALIZED, "true")
        }

        if (prefs.contains("english")) {
            upsertPreference(db, PREF_ENGLISH, prefs.getBoolean("english", false).toString())
        }

        legacyMigrationCompleted = true
    }

    private fun retireLegacySharedPreferences() {
        val prefs = appContext.getSharedPreferences(LEGACY_PREFS_NAME, Context.MODE_PRIVATE)
        val editor = prefs.edit()
        LEGACY_KEYS.forEach { editor.remove(it) }
        editor.commit()
    }

    private fun parseStrictJsonArray(raw: String, field: String): JSONArray {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("[")) throw JSONException("Legacy $field must be a JSON array")
        return JSONArray(trimmed)
    }

    companion object {
        const val DATABASE_NAME = "volgatrail.db"
        const val DATABASE_VERSION = 3
        const val LEGACY_PREFS_NAME = "volgatrail_local"
        const val PREF_ENGLISH = "english"
        const val PREF_PACKING_INITIALIZED = "packing_initialized"
        private val LEGACY_KEYS = listOf("trips", "expenses", "packing", "english")

        internal fun upsertPreference(db: SQLiteDatabase, key: String, value: String) {
            val values = ContentValues().apply {
                put("key", key)
                put("value", value)
            }
            db.insertWithOnConflict("app_preferences", null, values, SQLiteDatabase.CONFLICT_REPLACE)
        }

        internal fun requireStrictString(obj: JSONObject, key: String): String {
            if (!obj.has(key) || obj.isNull(key)) {
                throw IllegalArgumentException("Missing required text field '$key'")
            }
            val value = obj.get(key)
            if (value !is String) {
                throw IllegalArgumentException("Field '$key' must be a string")
            }
            return value
        }

        internal fun optionalStrictString(obj: JSONObject, key: String): String {
            if (!obj.has(key)) return ""
            if (obj.isNull(key)) throw IllegalArgumentException("Optional field '$key' must not be null")
            val value = obj.get(key)
            if (value !is String) {
                throw IllegalArgumentException("Field '$key' must be a string")
            }
            return value
        }

        internal fun requireStrictLong(obj: JSONObject, key: String): Long {
            if (!obj.has(key) || obj.isNull(key)) {
                throw IllegalArgumentException("Missing required integer field '$key'")
            }
            return parseExactLong(obj.get(key), key)
        }

        internal fun optionalStrictLong(obj: JSONObject, key: String): Long? {
            if (!obj.has(key) || obj.isNull(key)) return null
            return parseExactLong(obj.get(key), key)
        }

        internal fun optionalStrictInt(obj: JSONObject, key: String, defaultValue: Int = 0): Int {
            if (!obj.has(key)) return defaultValue
            if (obj.isNull(key)) throw IllegalArgumentException("Field '$key' must not be null")
            val value = parseExactLong(obj.get(key), key)
            if (value < Int.MIN_VALUE || value > Int.MAX_VALUE) {
                throw IllegalArgumentException("Field '$key' is out of integer range")
            }
            return value.toInt()
        }

        private fun parseExactLong(value: Any, key: String): Long {
            return when (value) {
                is Int -> value.toLong()
                is Long -> value
                is Short -> value.toLong()
                is Byte -> value.toLong()
                is java.math.BigInteger -> {
                    if (value.bitLength() > 63) {
                        throw IllegalArgumentException("Field '$key' overflows 64-bit integer range")
                    }
                    // The bit-length guard proves the value fits in a signed Long,
                    // including Long.MIN_VALUE, while longValue() is API 1 compatible.
                    value.toLong()
                }
                else -> throw IllegalArgumentException("Field '$key' must be an exact integer")
            }
        }

        internal fun requireStrictDouble(obj: JSONObject, key: String): Double {
            if (!obj.has(key) || obj.isNull(key)) {
                throw IllegalArgumentException("Missing required numeric field '$key'")
            }
            val value = obj.get(key)
            if (value !is Number) {
                throw IllegalArgumentException("Field '$key' must be a number")
            }
            val d = value.toDouble()
            if (!d.isFinite()) throw IllegalArgumentException("Field '$key' must be finite")
            return d
        }

        internal fun requireStrictBoolean(obj: JSONObject, key: String): Boolean {
            if (!obj.has(key) || obj.isNull(key)) {
                throw IllegalArgumentException("Missing required boolean field '$key'")
            }
            val value = obj.get(key)
            if (value !is Boolean) {
                throw IllegalArgumentException("Field '$key' must be a boolean")
            }
            return value
        }

        internal fun optionalStrictBoolean(obj: JSONObject, key: String): Boolean? {
            if (!obj.has(key)) return null
            if (obj.isNull(key)) throw IllegalArgumentException("Field '$key' must not be null")
            val value = obj.get(key)
            if (value !is Boolean) {
                throw IllegalArgumentException("Field '$key' must be a boolean")
            }
            return value
        }
    }
}
