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

fun totalExpenses(expenses: List<Expense>): Double {
    val total = expenses.sumOf { it.amount }
    require(total.isFinite()) { "Total expenses exceed the supported numeric range" }
    return total
}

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
    ).mapIndexed { index, label -> PackingItem(index.toLong() + 1L, label, false) }
}

/** Structured, offline itinerary entry. Dates use ISO-8601 local calendar dates. */
data class ItineraryEvent(
    val id: Long,
    val tripId: Long,
    val title: String,
    val date: String,
    val startTime: String = "",
    val endTime: String = "",
    val location: String = "",
    val notes: String = "",
    val position: Int = 0
) {
    fun validationError(): String? = when {
        id <= 0 || tripId <= 0 -> "Itinerary and trip IDs must be positive"
        title.isBlank() -> "Itinerary title is required"
        !isValidIsoDate(date) -> "Use a valid date in YYYY-MM-DD format"
        startTime.isNotBlank() && !startTime.matches(Regex("(?:[01]\\d|2[0-3]):[0-5]\\d")) -> "Use a valid start time in HH:MM format"
        endTime.isNotBlank() && !endTime.matches(Regex("(?:[01]\\d|2[0-3]):[0-5]\\d")) -> "Use a valid end time in HH:MM format"
        startTime.isNotBlank() && endTime.isNotBlank() && endTime < startTime -> "End time must not be before start time"
        position < 0 -> "Itinerary position cannot be negative"
        else -> null
    }
}

private fun isValidIsoLocalDateTime(value: String): Boolean {
    if (!value.matches(Regex("\\d{4}-\\d{2}-\\d{2}T(?:[01]\\d|2[0-3]):[0-5]\\d"))) return false
    return isValidIsoDate(value.substring(0, 10))
}

enum class TravelSegmentType { FLIGHT, TRAIN, BUS, FERRY, CAR, OTHER }

data class TravelSegment(
    val id: Long,
    val tripId: Long,
    val type: TravelSegmentType,
    val provider: String = "",
    val origin: String,
    val destination: String,
    val departureAt: String = "",
    val arrivalAt: String = "",
    val bookingReference: String = "",
    val notes: String = "",
    val position: Int = 0
) {
    fun validationError(): String? = when {
        id <= 0 || tripId <= 0 -> "Travel segment and trip IDs must be positive"
        origin.isBlank() || destination.isBlank() -> "Travel origin and destination are required"
        departureAt.isNotBlank() && !isValidIsoLocalDateTime(departureAt) ->
            "Use a valid departure date and time in YYYY-MM-DDTHH:MM format"
        arrivalAt.isNotBlank() && !isValidIsoLocalDateTime(arrivalAt) ->
            "Use a valid arrival date and time in YYYY-MM-DDTHH:MM format"
        departureAt.isNotBlank() && arrivalAt.isNotBlank() && arrivalAt < departureAt ->
            "Arrival must not be before departure"
        position < 0 -> "Travel segment position cannot be negative"
        else -> null
    }
}

data class Accommodation(
    val id: Long,
    val tripId: Long,
    val name: String,
    val address: String = "",
    val checkInDate: String = "",
    val checkOutDate: String = "",
    val bookingReference: String = "",
    val contact: String = "",
    val notes: String = ""
) {
    fun validationError(): String? = when {
        id <= 0 || tripId <= 0 -> "Accommodation and trip IDs must be positive"
        name.isBlank() -> "Accommodation name is required"
        checkInDate.isNotBlank() && !isValidIsoDate(checkInDate) -> "Use a valid check-in date"
        checkOutDate.isNotBlank() && !isValidIsoDate(checkOutDate) -> "Use a valid check-out date"
        checkInDate.isNotBlank() && checkOutDate.isNotBlank() && checkOutDate < checkInDate -> "Check-out must not be before check-in"
        else -> null
    }
}

/** Metadata only: do not store scans, passport numbers, or identity-document contents here. */
data class TravelDocument(
    val id: Long,
    val tripId: Long,
    val title: String,
    val documentType: String = "",
    val issuer: String = "",
    val expiryDate: String = "",
    val reminderNotes: String = ""
) {
    fun validationError(): String? = when {
        id <= 0 || tripId <= 0 -> "Document and trip IDs must be positive"
        title.isBlank() -> "Document title is required"
        expiryDate.isNotBlank() && !isValidIsoDate(expiryDate) -> "Use a valid document expiry date"
        else -> null
    }
}

data class EmergencyContact(
    val id: Long,
    val tripId: Long,
    val name: String,
    val relationship: String = "",
    val phone: String,
    val notes: String = ""
) {
    fun validationError(): String? = when {
        id <= 0 || tripId <= 0 -> "Contact and trip IDs must be positive"
        name.isBlank() || phone.isBlank() -> "Contact name and phone are required"
        phone.length > 40 -> "Phone number is too long"
        else -> null
    }
}

data class TripBudget(
    val id: Long,
    val tripId: Long,
    val currencyCode: String = "RUB",
    val plannedAmount: Double
) {
    fun validationError(): String? = when {
        id <= 0 || tripId <= 0 -> "Budget and trip IDs must be positive"
        !currencyCode.matches(Regex("[A-Z]{3}")) ||
            runCatching { java.util.Currency.getInstance(currencyCode) }.isFailure ->
            "Currency must be a recognised three-letter ISO 4217 code"
        !plannedAmount.isFinite() || plannedAmount <= 0.0 -> "Planned budget must be positive"
        else -> null
    }
}

data class TripFinancialSummary(
    val tripId: Long,
    val currencyCode: String,
    val plannedAmount: Double?,
    val actualExpenses: Double,
    val remainingAmount: Double?
) {
    val isOverBudget: Boolean get() = remainingAmount != null && remainingAmount < 0.0
    val utilizationRatio: Double?
        get() = plannedAmount?.takeIf { it > 0.0 }?.let { (actualExpenses / it).takeIf(Double::isFinite) }
}

fun tripFinancialSummary(
    tripId: Long,
    expenses: List<Expense>,
    budget: TripBudget?
): TripFinancialSummary {
    require(tripId > 0) { "Trip ID must be positive" }
    require(budget == null || budget.tripId == tripId) { "Budget belongs to a different trip" }
    val actual = totalExpenses(expensesForTrip(expenses, tripId))
    return TripFinancialSummary(
        tripId = tripId,
        currencyCode = budget?.currencyCode ?: "RUB",
        plannedAmount = budget?.plannedAmount,
        actualExpenses = actual,
        remainingAmount = budget?.let { it.plannedAmount - actual }
    )
}
