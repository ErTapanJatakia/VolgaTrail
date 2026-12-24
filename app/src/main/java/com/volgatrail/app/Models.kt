package com.volgatrail.app

import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.util.Currency
import java.util.Locale

private val VALID_CURRENCY_CODES: Set<String> by lazy {
    Currency.getAvailableCurrencies().map { it.currencyCode }.toSet()
}

private val ISO_DATE_PATTERN = Regex("\\d{4}-\\d{2}-\\d{2}")
private val TIME_PATTERN = Regex("\\d{2}:\\d{2}")
private val ISO_DATE_TIME_PATTERN = Regex("\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}")
private val CURRENCY_PATTERN = Regex("[A-Z]{3}")

internal fun isValidIsoDate(value: String): Boolean {
    if (!value.matches(ISO_DATE_PATTERN)) return false
    val format = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).apply { isLenient = false }
    val position = ParsePosition(0)
    val parsed = format.parse(value, position)
    return parsed != null && position.index == value.length && format.format(parsed) == value
}

internal fun isValidTime(value: String): Boolean {
    if (!value.matches(TIME_PATTERN)) return false
    val hour = value.substring(0, 2).toIntOrNull() ?: return false
    val minute = value.substring(3, 5).toIntOrNull() ?: return false
    return hour in 0..23 && minute in 0..59
}

internal fun isValidIsoDateTime(value: String): Boolean {
    if (!value.matches(ISO_DATE_TIME_PATTERN)) return false
    return isValidIsoDate(value.substring(0, 10)) && isValidTime(value.substring(11, 16))
}

internal fun isValidCurrencyCode(value: String): Boolean =
    value.matches(CURRENCY_PATTERN) && value in VALID_CURRENCY_CODES

data class TripDraft(
    val name: String,
    val destination: String,
    val startDate: String,
    val endDate: String,
    val notes: String,
    val itineraryStops: List<String> = emptyList()
) {
    fun validationError(): String? {
        if (name.isBlank() || destination.isBlank()) return "Trip name and destination are required"
        if (startDate.isNotBlank() && !isValidIsoDate(startDate)) {
            return "Use a valid date in YYYY-MM-DD format for the start date"
        }
        if (endDate.isNotBlank() && !isValidIsoDate(endDate)) {
            return "Use a valid date in YYYY-MM-DD format for the end date"
        }
        if (startDate.isNotBlank() && endDate.isNotBlank() && startDate > endDate) {
            return "End date must not be before start date"
        }
        if (itineraryStops.any { it.isBlank() }) {
            return "Itinerary stops must not be blank"
        }
        return null
    }
}

data class Trip(
    val id: Long,
    val name: String,
    val destination: String,
    val startDate: String,
    val endDate: String,
    val notes: String,
    val itineraryStops: List<String> = emptyList()
) {
    fun validationError(): String? {
        if (id <= 0L) return "Trip ID must be positive"
        return TripDraft(name, destination, startDate, endDate, notes, itineraryStops).validationError()
    }
}

data class ExpenseDraft(val title: String, val amount: Double, val tripId: Long? = null) {
    fun validationError(): String? =
        if (title.isBlank() || !amount.isFinite() || amount <= 0.0) {
            "Enter a description and a positive amount"
        } else {
            null
        }
}

data class Expense(
    val id: Long,
    val title: String,
    val amount: Double,
    val tripId: Long? = null
) {
    fun validationError(): String? {
        if (id <= 0L) return "Expense ID must be positive"
        return ExpenseDraft(title, amount, tripId).validationError()
    }
}

fun expensesForTrip(expenses: List<Expense>, tripId: Long): List<Expense> =
    expenses.filter { it.tripId == tripId }

fun totalExpenses(expenses: List<Expense>): Double = expenses.sumOf { it.amount }

fun detachExpensesFromTrip(expenses: List<Expense>, tripId: Long): List<Expense> =
    expenses.map { if (it.tripId == tripId) it.copy(tripId = null) else it }

data class PackingItem(val id: Long, val label: String, val packed: Boolean) {
    fun validationError(): String? {
        if (id <= 0L) return "Packing item ID must be positive"
        if (label.isBlank()) return "Packing item label is required"
        return null
    }
}

fun initialPackingItems(saved: List<PackingItem>, hasSavedList: Boolean): List<PackingItem> {
    if (hasSavedList) return saved
    return listOf(
        "Документы / Documents",
        "Телефон и зарядное устройство / Phone charger",
        "Лекарства / Medication",
        "Одежда / Clothing",
        "Бутылка воды / Water bottle"
    ).mapIndexed { index, label -> PackingItem((index + 1).toLong(), label, false) }
}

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
    fun validationError(): String? {
        if (id <= 0L || tripId <= 0L) return "Event and trip IDs must be positive"
        if (title.isBlank()) return "Event title is required"
        if (!isValidIsoDate(date)) return "Event date must use YYYY-MM-DD format"
        if (startTime.isNotBlank() && !isValidTime(startTime)) return "Start time must use HH:mm format"
        if (endTime.isNotBlank() && !isValidTime(endTime)) return "End time must use HH:mm format"
        if (startTime.isNotBlank() && endTime.isNotBlank() && endTime < startTime) {
            return "End time must not be before start time"
        }
        if (position < 0) return "Position must be non-negative"
        return null
    }
}

enum class TravelSegmentType {
    TRAIN,
    FLIGHT,
    BUS,
    CAR,
    FERRY,
    OTHER;

    fun label(english: Boolean): String = when (this) {
        TRAIN -> if (english) "Train" else "Поезд"
        FLIGHT -> if (english) "Flight" else "Перелёт"
        BUS -> if (english) "Bus" else "Автобус"
        CAR -> if (english) "Car" else "Автомобиль"
        FERRY -> if (english) "Ferry" else "Паром"
        OTHER -> if (english) "Other" else "Другое"
    }
}

data class TravelSegment(
    val id: Long,
    val tripId: Long,
    val type: TravelSegmentType,
    val provider: String = "",
    val origin: String,
    val destination: String,
    val departureAt: String = "",
    val arrivalAt: String = "",
    val bookingRef: String = "",
    val notes: String = "",
    val position: Int = 0
) {
    fun validationError(): String? {
        if (id <= 0L || tripId <= 0L) return "Segment and trip IDs must be positive"
        if (origin.isBlank() || destination.isBlank()) return "Origin and destination are required"
        if (departureAt.isNotBlank() && !isValidIsoDateTime(departureAt)) {
            return "Departure time must use YYYY-MM-DDTHH:mm format"
        }
        if (arrivalAt.isNotBlank() && !isValidIsoDateTime(arrivalAt)) {
            return "Arrival time must use YYYY-MM-DDTHH:mm format"
        }
        if (departureAt.isNotBlank() && arrivalAt.isNotBlank() && arrivalAt < departureAt) {
            return "Arrival time must not be before departure time"
        }
        if (position < 0) return "Position must be non-negative"
        return null
    }
}

data class Accommodation(
    val id: Long,
    val tripId: Long,
    val name: String,
    val address: String = "",
    val checkInDate: String = "",
    val checkOutDate: String = "",
    val confirmationCode: String = "",
    val phone: String = "",
    val notes: String = ""
) {
    fun validationError(): String? {
        if (id <= 0L || tripId <= 0L) return "Accommodation and trip IDs must be positive"
        if (name.isBlank()) return "Accommodation name is required"
        if (checkInDate.isNotBlank() && !isValidIsoDate(checkInDate)) {
            return "Check-in date must use YYYY-MM-DD format"
        }
        if (checkOutDate.isNotBlank() && !isValidIsoDate(checkOutDate)) {
            return "Check-out date must use YYYY-MM-DD format"
        }
        if (checkInDate.isNotBlank() && checkOutDate.isNotBlank() && checkOutDate < checkInDate) {
            return "Check-out date must not be before check-in date"
        }
        if (phone.length > 40) return "Phone number must not exceed 40 characters"
        return null
    }
}

data class TravelDocument(
    val id: Long,
    val tripId: Long,
    val title: String,
    val documentType: String = "",
    val issuer: String = "",
    val expiryDate: String = "",
    val notes: String = ""
) {
    fun validationError(): String? {
        if (id <= 0L || tripId <= 0L) return "Document and trip IDs must be positive"
        if (title.isBlank()) return "Document title is required"
        if (expiryDate.isNotBlank() && !isValidIsoDate(expiryDate)) {
            return "Expiry date must use YYYY-MM-DD format"
        }
        return null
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
    fun validationError(): String? {
        if (id <= 0L || tripId <= 0L) return "Contact and trip IDs must be positive"
        if (name.isBlank() || phone.isBlank()) return "Contact name and phone are required"
        if (phone.length > 40) return "Phone number must not exceed 40 characters"
        return null
    }
}

data class TripBudget(
    val id: Long,
    val tripId: Long,
    val currencyCode: String,
    val plannedAmount: Double
) {
    fun validationError(): String? {
        if (id <= 0L || tripId <= 0L) return "Budget and trip IDs must be positive"
        if (!isValidCurrencyCode(currencyCode)) return "Currency code must be a valid uppercase ISO 4217 code"
        if (!plannedAmount.isFinite() || plannedAmount <= 0.0) return "Planned budget must be positive and finite"
        return null
    }
}

data class BackupImportResult(
    val tripsImported: Int,
    val expensesImported: Int,
    val packingItemsImported: Int,
    val itineraryEventsImported: Int,
    val travelSegmentsImported: Int,
    val accommodationsImported: Int,
    val travelDocumentsImported: Int,
    val emergencyContactsImported: Int,
    val budgetsImported: Int
)

data class DatabaseIntegrityReport(
    val integrityMessages: List<String>,
    val foreignKeyViolations: List<String>
) {
    val isHealthy: Boolean
        get() = integrityMessages == listOf("ok") && foreignKeyViolations.isEmpty()
}
