package com.volgatrail.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.util.Locale

data class TripDraft(val name: String, val destination: String, val startDate: String, val endDate: String, val notes: String, val itineraryStops: List<String> = emptyList()) {
    fun validationError(): String? {
        if (name.isBlank() || destination.isBlank()) return "Trip name and destination are required"
        if (startDate.isNotBlank() && !isValidIsoDate(startDate)) return "Use a valid date in YYYY-MM-DD format for the start date"
        if (endDate.isNotBlank() && !isValidIsoDate(endDate)) return "Use a valid date in YYYY-MM-DD format for the end date"
        if (startDate.isNotBlank() && endDate.isNotBlank() && startDate > endDate) return "End date must not be before start date"
        return null
    }
}
private fun isValidIsoDate(value: String): Boolean {
    if (!value.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))) return false
    val format = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).apply { isLenient = false }
    val position = ParsePosition(0)
    val parsed = format.parse(value, position)
    return parsed != null && position.index == value.length && format.format(parsed) == value
}

data class Trip(val id: Long, val name: String, val destination: String, val startDate: String, val endDate: String, val notes: String, val itineraryStops: List<String> = emptyList())
data class ExpenseDraft(val title: String, val amount: Double, val tripId: Long? = null) {
    fun validationError(): String? = if (title.isBlank() || !amount.isFinite() || amount <= 0.0) "Enter a description and a positive amount" else null
}
data class Expense(val id: Long, val title: String, val amount: Double, val tripId: Long? = null)

fun expensesForTrip(expenses: List<Expense>, tripId: Long): List<Expense> = expenses.filter { it.tripId == tripId }

fun totalExpenses(expenses: List<Expense>): Double = expenses.sumOf { it.amount }

fun detachExpensesFromTrip(expenses: List<Expense>, tripId: Long): List<Expense> =
    expenses.map { if (it.tripId == tripId) it.copy(tripId = null) else it }
data class PackingItem(val id: Long, val label: String, val packed: Boolean)

fun initialPackingItems(saved: List<PackingItem>, hasSavedList: Boolean): List<PackingItem> {
    if (hasSavedList) return saved
    return listOf(
        "Документы / Documents",
        "Телефон и зарядное устройство / Phone charger",
        "Лекарства / Medication",
        "Одежда / Clothing",
        "Бутылка воды / Water bottle"
    ).mapIndexed { index, label -> PackingItem(index.toLong(), label, false) }
}

class LocalTripStore(context: Context) {
    private val prefs = context.getSharedPreferences("volgatrail_local", Context.MODE_PRIVATE)

    fun loadEnglish(): Boolean = prefs.getBoolean("english", false)
    fun saveEnglish(value: Boolean) { prefs.edit().putBoolean("english", value).apply() }

    fun loadTrips(): List<Trip> = runCatching {
        val a = JSONArray(prefs.getString("trips", "[]"))
        (0 until a.length()).map { i -> a.getJSONObject(i).let { Trip(it.getLong("id"), it.getString("name"), it.getString("destination"), it.optString("start"), it.optString("end"), it.optString("notes"), it.optJSONArray("stops")?.let { stops -> (0 until stops.length()).map { index -> stops.optString(index) }.filter { stop -> stop.isNotBlank() } } ?: emptyList()) } }
    }.getOrDefault(emptyList())

    fun saveTrips(items: List<Trip>) {
        val a = JSONArray()
        items.forEach { a.put(JSONObject().put("id", it.id).put("name", it.name).put("destination", it.destination).put("start", it.startDate).put("end", it.endDate).put("notes", it.notes).put("stops", JSONArray(it.itineraryStops))) }
        prefs.edit().putString("trips", a.toString()).apply()
    }

    fun loadExpenses(): List<Expense> = runCatching {
        val a = JSONArray(prefs.getString("expenses", "[]"))
        (0 until a.length()).map { i -> a.getJSONObject(i).let { Expense(it.getLong("id"), it.getString("title"), it.getDouble("amount"), if (it.has("tripId") && !it.isNull("tripId")) it.getLong("tripId") else null) } }
    }.getOrDefault(emptyList())

    fun saveExpenses(items: List<Expense>) {
        val a = JSONArray()
        items.forEach { a.put(JSONObject().put("id", it.id).put("title", it.title).put("amount", it.amount).put("tripId", it.tripId ?: JSONObject.NULL)) }
        prefs.edit().putString("expenses", a.toString()).apply()
    }

    fun hasSavedPackingList(): Boolean = prefs.contains("packing")

    fun loadPacking(): List<PackingItem> = runCatching {
        val a = JSONArray(prefs.getString("packing", "[]"))
        (0 until a.length()).map { i -> a.getJSONObject(i).let { PackingItem(it.getLong("id"), it.getString("label"), it.getBoolean("packed")) } }
    }.getOrDefault(emptyList())

    fun savePacking(items: List<PackingItem>) {
        val a = JSONArray()
        items.forEach { a.put(JSONObject().put("id", it.id).put("label", it.label).put("packed", it.packed)) }
        prefs.edit().putString("packing", a.toString()).apply()
    }
}
