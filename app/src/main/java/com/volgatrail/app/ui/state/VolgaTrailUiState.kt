package com.volgatrail.app.ui.state

import com.volgatrail.app.Accommodation
import com.volgatrail.app.DestinationGuide
import com.volgatrail.app.DestinationGuides
import com.volgatrail.app.EmergencyContact
import com.volgatrail.app.Expense
import com.volgatrail.app.ItineraryEvent
import com.volgatrail.app.PackingItem
import com.volgatrail.app.TravelDocument
import com.volgatrail.app.TravelSegment
import com.volgatrail.app.Trip
import com.volgatrail.app.TripBudget
import com.volgatrail.app.totalExpenses
import com.volgatrail.app.ui.theme.AccessibilitySettings
import com.volgatrail.app.ui.theme.AppearanceMode
import com.volgatrail.app.ui.theme.VolgaTrailThemeId
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class AppDestination(val isPrimary: Boolean) {
    HOME(isPrimary = true),
    TRIPS(isPrimary = true),
    PACKING(isPrimary = true),
    EXPENSES(isPrimary = true),
    GUIDES(isPrimary = true),
    APPEARANCE(isPrimary = false),
    PRIVACY_POLICY(isPrimary = false),
    ACCESSIBILITY_STATEMENT(isPrimary = false),
    ACCESSIBILITY_SETTINGS(isPrimary = false),
    TRIP_DETAIL(isPrimary = false),
    TRIP_MODULE(isPrimary = false);

    companion object {
        val primaryItems: List<AppDestination> = entries.filter { it.isPrimary }
    }
}

enum class TripModuleType {
    ITINERARY,
    SEGMENTS,
    ACCOMMODATIONS,
    DOCUMENTS,
    CONTACTS,
    BUDGET;

    fun title(english: Boolean): String = when (this) {
        ITINERARY -> if (english) "Itinerary" else "Маршрут по дням"
        SEGMENTS -> if (english) "Travel segments" else "Транспорт"
        ACCOMMODATIONS -> if (english) "Accommodation" else "Проживание"
        DOCUMENTS -> if (english) "Travel documents" else "Документы"
        CONTACTS -> if (english) "Emergency contacts" else "Контакты"
        BUDGET -> if (english) "Budget" else "Бюджет"
    }

    fun subtitle(english: Boolean): String = when (this) {
        ITINERARY -> if (english) "Scheduled events & stops" else "События и расписание"
        SEGMENTS -> if (english) "Trains, flights & transfers" else "Поезда, рейсы, переезды"
        ACCOMMODATIONS -> if (english) "Hotels & check-in details" else "Отели и бронирования"
        DOCUMENTS -> if (english) "Tickets, passes & expiry" else "Билеты и сроки действия"
        CONTACTS -> if (english) "Hosts, guides & numbers" else "Местные номера и помощь"
        BUDGET -> if (english) "Planned trip spending" else "Плановый лимит поездки"
    }
}

enum class TripTimelineStatus {
    UPCOMING,
    ONGOING,
    COMPLETED,
    UNSCHEDULED;

    fun label(english: Boolean): String = when (this) {
        UPCOMING -> if (english) "Upcoming" else "Предстоящие"
        ONGOING -> if (english) "Ongoing" else "В пути"
        COMPLETED -> if (english) "Completed" else "Завершённые"
        UNSCHEDULED -> if (english) "Flexible dates" else "Без дат"
    }

    fun badgeLabel(english: Boolean): String = when (this) {
        UPCOMING -> if (english) "Upcoming" else "Скоро"
        ONGOING -> if (english) "Ongoing" else "Сейчас"
        COMPLETED -> if (english) "Completed" else "Завершена"
        UNSCHEDULED -> if (english) "Unscheduled" else "Без дат"
    }
}

enum class TripFilter {
    ALL,
    UPCOMING,
    ONGOING,
    COMPLETED,
    UNSCHEDULED;

    fun label(english: Boolean): String = when (this) {
        ALL -> if (english) "All" else "Все"
        UPCOMING -> TripTimelineStatus.UPCOMING.label(english)
        ONGOING -> TripTimelineStatus.ONGOING.label(english)
        COMPLETED -> TripTimelineStatus.COMPLETED.label(english)
        UNSCHEDULED -> TripTimelineStatus.UNSCHEDULED.label(english)
    }

    fun matches(status: TripTimelineStatus): Boolean = when (this) {
        ALL -> true
        UPCOMING -> status == TripTimelineStatus.UPCOMING
        ONGOING -> status == TripTimelineStatus.ONGOING
        COMPLETED -> status == TripTimelineStatus.COMPLETED
        UNSCHEDULED -> status == TripTimelineStatus.UNSCHEDULED
    }
}

data class TripRecordCounts(
    val events: Int = 0,
    val segments: Int = 0,
    val accommodations: Int = 0,
    val documents: Int = 0,
    val contacts: Int = 0,
    val hasBudget: Boolean = false
) {
    val totalStructured: Int
        get() = events + segments + accommodations + documents + contacts + (if (hasBudget) 1 else 0)
}

data class TripDetailData(
    val tripId: Long,
    val events: List<ItineraryEvent> = emptyList(),
    val segments: List<TravelSegment> = emptyList(),
    val accommodations: List<Accommodation> = emptyList(),
    val documents: List<TravelDocument> = emptyList(),
    val contacts: List<EmergencyContact> = emptyList(),
    val budget: TripBudget? = null
)

private val ISO_DATE_REGEX = Regex("\\d{4}-\\d{2}-\\d{2}")

fun currentIsoDate(): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(Date())

fun classifyTrip(trip: Trip, todayIso: String = currentIsoDate()): TripTimelineStatus {
    val start = trip.startDate.trim().takeIf { ISO_DATE_REGEX.matches(it) }
    val end = trip.endDate.trim().takeIf { ISO_DATE_REGEX.matches(it) }
    return when {
        start == null && end == null -> TripTimelineStatus.UNSCHEDULED
        start != null && end != null -> when {
            todayIso < start -> TripTimelineStatus.UPCOMING
            todayIso > end -> TripTimelineStatus.COMPLETED
            else -> TripTimelineStatus.ONGOING
        }
        start != null -> when {
            todayIso < start -> TripTimelineStatus.UPCOMING
            todayIso == start -> TripTimelineStatus.ONGOING
            else -> TripTimelineStatus.COMPLETED
        }
        else -> when {
            todayIso <= end!! -> TripTimelineStatus.UPCOMING
            else -> TripTimelineStatus.COMPLETED
        }
    }
}

fun tripMatchesQuery(trip: Trip, query: String): Boolean {
    val normalized = query.trim()
    if (normalized.isEmpty()) return true
    return trip.name.contains(normalized, ignoreCase = true) ||
        trip.destination.contains(normalized, ignoreCase = true) ||
        trip.notes.contains(normalized, ignoreCase = true) ||
        trip.itineraryStops.any { it.contains(normalized, ignoreCase = true) }
}

data class DashboardSummary(
    val totalTrips: Int = 0,
    val upcomingTrips: Int = 0,
    val ongoingTrips: Int = 0,
    val completedTrips: Int = 0,
    val unscheduledTrips: Int = 0,
    val spotlightTrip: Trip? = null,
    val spotlightStatus: TripTimelineStatus? = null,
    val recentTrips: List<Trip> = emptyList(),
    val packedCount: Int = 0,
    val packingTotal: Int = 0,
    val totalExpensesRub: Double = 0.0,
    val expenseCount: Int = 0,
    val guideCount: Int = DestinationGuides.all.size,
    val featuredGuides: List<DestinationGuide> = DestinationGuides.all.take(3)
) {
    val packingFraction: Float
        get() = if (packingTotal <= 0) 0f else packedCount.toFloat() / packingTotal.toFloat()
}

fun buildDashboardSummary(
    trips: List<Trip>,
    expenses: List<Expense>,
    packing: List<PackingItem>,
    recentTripIds: List<Long>,
    todayIso: String = currentIsoDate()
): DashboardSummary {
    val classified = trips.map { it to classifyTrip(it, todayIso) }
    val ongoing = classified.filter { it.second == TripTimelineStatus.ONGOING }
    val upcoming = classified.filter { it.second == TripTimelineStatus.UPCOMING }
        .sortedBy { it.first.startDate.ifBlank { it.first.endDate } }
    val completed = classified.filter { it.second == TripTimelineStatus.COMPLETED }
        .sortedByDescending { it.first.endDate.ifBlank { it.first.startDate } }
    val unscheduled = classified.filter { it.second == TripTimelineStatus.UNSCHEDULED }

    val spotlight = ongoing.firstOrNull()
        ?: upcoming.firstOrNull()
        ?: unscheduled.firstOrNull()
        ?: completed.firstOrNull()

    val tripById = trips.associateBy { it.id }
    val orderedRecent = buildList {
        recentTripIds.forEach { id ->
            tripById[id]?.let { add(it) }
        }
        trips.sortedByDescending { it.id }.forEach { trip ->
            if (none { it.id == trip.id }) add(trip)
        }
    }.take(4)

    return DashboardSummary(
        totalTrips = trips.size,
        upcomingTrips = upcoming.size,
        ongoingTrips = ongoing.size,
        completedTrips = completed.size,
        unscheduledTrips = unscheduled.size,
        spotlightTrip = spotlight?.first,
        spotlightStatus = spotlight?.second,
        recentTrips = orderedRecent,
        packedCount = packing.count { it.packed },
        packingTotal = packing.size,
        totalExpensesRub = totalExpenses(expenses),
        expenseCount = expenses.size,
        guideCount = DestinationGuides.all.size,
        featuredGuides = DestinationGuides.all.take(3)
    )
}

sealed interface UiFeedback {
    val id: Long
    val message: String

    data class Success(override val id: Long, override val message: String) : UiFeedback
    data class Error(override val id: Long, override val message: String) : UiFeedback
}

data class VolgaTrailUiState(
    val isLoading: Boolean = true,
    val loadError: String? = null,
    val english: Boolean = false,
    val themeId: VolgaTrailThemeId = VolgaTrailThemeId.DEFAULT,
    val appearanceMode: AppearanceMode = AppearanceMode.SYSTEM,
    val accessibilitySettings: AccessibilitySettings = AccessibilitySettings(),
    val currentDestination: AppDestination = AppDestination.HOME,
    val previousPrimaryDestination: AppDestination = AppDestination.HOME,
    val privacyReturnDestination: AppDestination = AppDestination.APPEARANCE,
    val accessibilityReturnDestination: AppDestination = AppDestination.APPEARANCE,
    val accessibilitySettingsReturnDestination: AppDestination = AppDestination.APPEARANCE,
    val trips: List<Trip> = emptyList(),
    val expenses: List<Expense> = emptyList(),
    val packing: List<PackingItem> = emptyList(),
    val recentTripIds: List<Long> = emptyList(),
    val tripModuleCounts: Map<Long, TripRecordCounts> = emptyMap(),
    val selectedTripId: Long? = null,
    val selectedTripModule: TripModuleType? = null,
    val tripDetail: TripDetailData? = null,
    val tripFilter: TripFilter = TripFilter.ALL,
    val tripSearchQuery: String = "",
    val expenseTripFilterId: Long? = null,
    val guideQuery: String = "",
    val todayIso: String = currentIsoDate(),
    val editingTrip: Trip? = null,
    val plannedDestination: String? = null,
    val showTripDialog: Boolean = false,
    val tripPendingDelete: Trip? = null,
    val editingExpense: Expense? = null,
    val preselectedExpenseTripId: Long? = null,
    val showExpenseDialog: Boolean = false,
    val editingPackingItem: PackingItem? = null,
    val packingFilter: PackingFilter = PackingFilter.ALL,
    val showPackingDialog: Boolean = false,
    val isBackupBusy: Boolean = false,
    val lastIntegrityReport: com.volgatrail.app.DatabaseIntegrityReport? = null,
    val feedback: UiFeedback? = null
) {
    val summary: DashboardSummary
        get() = buildDashboardSummary(trips, expenses, packing, recentTripIds, todayIso)

    val selectedTrip: Trip?
        get() = selectedTripId?.let { id -> trips.firstOrNull { it.id == id } }

    val filteredTrips: List<Trip>
        get() = trips
            .filter {
                tripFilter.matches(classifyTrip(it, todayIso)) &&
                    tripMatchesQuery(it, tripSearchQuery)
            }
            .sortedWith(
                compareBy<Trip>(
                    {
                        when (classifyTrip(it, todayIso)) {
                            TripTimelineStatus.ONGOING -> 0
                            TripTimelineStatus.UPCOMING -> 1
                            TripTimelineStatus.UNSCHEDULED -> 2
                            TripTimelineStatus.COMPLETED -> 3
                        }
                    },
                    { it.startDate.ifBlank { "9999-99-99" } },
                    { -it.id }
                )
            )

    val filteredExpenses: List<Expense>
        get() = expenseTripFilterId?.let { tripId ->
            expenses.filter { it.tripId == tripId }
        } ?: expenses

    val filteredGuides: List<DestinationGuide>
        get() = DestinationGuides.all.filter { it.matches(guideQuery) }
}
