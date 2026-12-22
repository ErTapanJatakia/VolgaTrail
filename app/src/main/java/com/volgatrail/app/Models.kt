package com.volgatrail.app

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
