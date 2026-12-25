package com.volgatrail.app.ui.state

import com.volgatrail.app.Accommodation
import com.volgatrail.app.EmergencyContact
import com.volgatrail.app.Expense
import com.volgatrail.app.ItineraryEvent
import com.volgatrail.app.PackingItem
import com.volgatrail.app.TravelSegment
import com.volgatrail.app.Trip
import com.volgatrail.app.TripBudget
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

data class ItineraryDayGroup(
    val date: String,
    val events: List<ItineraryEvent>
)

data class BudgetSnapshot(
    val currencyCode: String,
    val plannedAmount: BigDecimal,
    val spentRub: BigDecimal,
    val isCurrencyComparable: Boolean,
    val remainingRub: BigDecimal?,
    val overBudgetRub: BigDecimal?,
    val progressFraction: Float?
)

enum class PackingFilter {
    ALL,
    REMAINING,
    PACKED
}

data class ExpenseTripGroup(
    val tripId: Long?,
    val tripName: String?,
    val expenses: List<Expense>,
    val totalRub: BigDecimal
)

fun sortAndGroupItineraryByDate(events: List<ItineraryEvent>): List<ItineraryDayGroup> =
    events
        .sortedWith(
            compareBy<ItineraryEvent>(
                { it.date.ifBlank { "9999-99-99" } },
                { it.startTime.ifBlank { "99:99" } },
                { it.endTime.ifBlank { "99:99" } },
                { it.position },
                { it.id }
            )
        )
        .groupBy { it.date.trim() }
        .entries
        .sortedBy { it.key.ifBlank { "9999-99-99" } }
        .map { (date, items) -> ItineraryDayGroup(date = date, events = items) }

fun sortTravelSegmentsChronologically(segments: List<TravelSegment>): List<TravelSegment> =
    segments.sortedWith(
        compareBy<TravelSegment>(
            { it.departureAt.ifBlank { "9999-99-99T99:99" } },
            { it.arrivalAt.ifBlank { "9999-99-99T99:99" } },
            { it.position },
            { it.id }
        )
    )

fun sortAccommodationsChronologically(accommodations: List<Accommodation>): List<Accommodation> =
    accommodations.sortedWith(
        compareBy<Accommodation>(
            { it.checkInDate.ifBlank { "9999-99-99" } },
            { it.checkOutDate.ifBlank { "9999-99-99" } },
            { it.id }
        )
    )

fun sortContactsByName(contacts: List<EmergencyContact>): List<EmergencyContact> =
    contacts.sortedWith(
        compareBy<EmergencyContact>(
            { it.name.trim().lowercase(Locale.ROOT) },
            { it.id }
        )
    )

/**
 * Returns the whole number of nights between two valid ISO dates in UTC to avoid DST drift.
 * Returns null if either date is blank/invalid or check-out precedes check-in.
 */
fun calculateStayNights(checkInDate: String, checkOutDate: String): Int? {
    val start = parseIsoDateUtcMillis(checkInDate) ?: return null
    val end = parseIsoDateUtcMillis(checkOutDate) ?: return null
    if (end < start) return null
    return TimeUnit.MILLISECONDS.toDays(end - start).toInt()
}

fun isDocumentExpired(expiryDate: String, todayIso: String): Boolean {
    if (expiryDate.isBlank() || todayIso.isBlank()) return false
    val expiryMillis = parseIsoDateUtcMillis(expiryDate) ?: return false
    val todayMillis = parseIsoDateUtcMillis(todayIso) ?: return false
    return expiryMillis < todayMillis
}

/**
 * Inclusive duration in days for a trip with valid start and end ISO dates.
 * Returns null if either date is blank/invalid or end precedes start.
 */
fun calculateTripDurationDays(startDate: String, endDate: String): Int? {
    val start = parseIsoDateUtcMillis(startDate) ?: return null
    val end = parseIsoDateUtcMillis(endDate) ?: return null
    if (end < start) return null
    return TimeUnit.MILLISECONDS.toDays(end - start).toInt() + 1
}

/**
 * Signed whole-day offset from [todayIso] to [startDate].
 * Positive values indicate days remaining until departure.
 */
fun calculateDaysUntilStart(startDate: String, todayIso: String): Int? {
    val start = parseIsoDateUtcMillis(startDate) ?: return null
    val today = parseIsoDateUtcMillis(todayIso) ?: return null
    return TimeUnit.MILLISECONDS.toDays(start - today).toInt()
}

/**
 * 1-based current trip day index when [todayIso] lies within [startDate]..[endDate].
 * Returns null if outside the date range or dates are incomplete/invalid.
 */
fun calculateTripDayNumber(startDate: String, endDate: String, todayIso: String): Int? {
    val start = parseIsoDateUtcMillis(startDate) ?: return null
    val today = parseIsoDateUtcMillis(todayIso) ?: return null
    if (today < start) return null
    if (endDate.isNotBlank()) {
        val end = parseIsoDateUtcMillis(endDate) ?: return null
        if (today > end) return null
    } else if (today != start) {
        return null
    }
    return TimeUnit.MILLISECONDS.toDays(today - start).toInt() + 1
}

fun populatedWorkspaceModulesCount(counts: TripRecordCounts): Int = listOf(
    counts.events > 0,
    counts.segments > 0,
    counts.accommodations > 0,
    counts.documents > 0,
    counts.contacts > 0,
    counts.hasBudget
).count { it }

const val TOTAL_WORKSPACE_MODULES = 6

fun formatReadableDateTime(value: String): String {
    val trimmed = value.trim()
    return if (trimmed.length == 16 && trimmed[10] == 'T') {
        "${trimmed.substring(0, 10)} · ${trimmed.substring(11, 16)}"
    } else {
        trimmed
    }
}

fun sumExpensesExact(expenses: List<Expense>): BigDecimal {
    var total = BigDecimal.ZERO
    for (expense in expenses) {
        if (expense.amount.isFinite()) {
            total = total.add(BigDecimal.valueOf(expense.amount))
        }
    }
    return total.setScale(2, RoundingMode.HALF_UP)
}

/**
 * Computes exact budget vs recorded RUB spending using [BigDecimal] arithmetic.
 * No exchange-rate conversion is performed; remaining/over-budget values are only
 * computed when the budget currency is RUB.
 */
fun computeBudgetSnapshot(
    budget: TripBudget?,
    tripExpenses: List<Expense>
): BudgetSnapshot? {
    if (budget == null) return null
    val planned = if (budget.plannedAmount.isFinite()) {
        BigDecimal.valueOf(budget.plannedAmount).setScale(2, RoundingMode.HALF_UP)
    } else {
        BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
    }
    val spent = sumExpensesExact(tripExpenses)
    val comparable = budget.currencyCode.equals("RUB", ignoreCase = true)
    if (!comparable) {
        return BudgetSnapshot(
            currencyCode = budget.currencyCode,
            plannedAmount = planned,
            spentRub = spent,
            isCurrencyComparable = false,
            remainingRub = null,
            overBudgetRub = null,
            progressFraction = null
        )
    }
    val diff = planned.subtract(spent).setScale(2, RoundingMode.HALF_UP)
    val progress = if (planned.signum() > 0) {
        spent.divide(planned, 4, RoundingMode.HALF_UP).toFloat().coerceIn(0f, 1f)
    } else {
        0f
    }
    return BudgetSnapshot(
        currencyCode = budget.currencyCode,
        plannedAmount = planned,
        spentRub = spent,
        isCurrencyComparable = true,
        remainingRub = if (diff.signum() >= 0) diff else BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP),
        overBudgetRub = if (diff.signum() < 0) diff.abs() else null,
        progressFraction = progress
    )
}

fun filterPackingItems(items: List<PackingItem>, filter: PackingFilter): List<PackingItem> =
    when (filter) {
        PackingFilter.ALL -> items
        PackingFilter.REMAINING -> items.filterNot { it.packed }
        PackingFilter.PACKED -> items.filter { it.packed }
    }

fun groupExpensesByTrip(
    expenses: List<Expense>,
    trips: List<Trip>
): List<ExpenseTripGroup> {
    val tripNames = trips.associate { it.id to it.name }
    return expenses
        .groupBy { it.tripId }
        .entries
        .sortedWith(
            compareBy<Map.Entry<Long?, List<Expense>>>(
                { if (it.key == null) 1 else 0 },
                { (it.key?.let { id -> tripNames[id] } ?: "").lowercase(Locale.ROOT) }
            )
        )
        .map { (tripId, group) ->
            ExpenseTripGroup(
                tripId = tripId,
                tripName = tripId?.let { tripNames[it] },
                expenses = group,
                totalRub = sumExpensesExact(group)
            )
        }
}

private fun parseIsoDateUtcMillis(value: String): Long? {
    val trimmed = value.trim()
    if (!Regex("\\d{4}-\\d{2}-\\d{2}").matches(trimmed)) return null
    val format = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).apply {
        isLenient = false
        timeZone = TimeZone.getTimeZone("UTC")
    }
    val position = ParsePosition(0)
    val parsed = format.parse(trimmed, position) ?: return null
    if (position.index != trimmed.length || format.format(parsed) != trimmed) return null
    return parsed.time
}
