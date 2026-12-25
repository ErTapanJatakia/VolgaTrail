package com.volgatrail.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.volgatrail.app.Trip
import com.volgatrail.app.expensesForTrip
import com.volgatrail.app.ui.components.OfflineFooterNote
import com.volgatrail.app.ui.localization.AppStrings.tr
import com.volgatrail.app.ui.state.AppDestination
import com.volgatrail.app.ui.state.TripFilter
import com.volgatrail.app.ui.state.TripRecordCounts
import com.volgatrail.app.ui.state.VolgaTrailUiState
import com.volgatrail.app.ui.state.classifyTrip

@Composable
fun HomeScreen(
    state: VolgaTrailUiState,
    onCreateTrip: (prefillDestination: String?) -> Unit,
    onOpenTrip: (Trip) -> Unit,
    onAddExpense: (tripId: Long?) -> Unit,
    onNavigate: (AppDestination) -> Unit,
    onNavigateTripsWithFilter: (TripFilter) -> Unit,
    modifier: Modifier = Modifier
) {
    val english = state.english
    val summary = state.summary
    val totalStructuredDetails = state.tripModuleCounts.values.sumOf { it.totalStructured }

    BoxWithConstraints(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.TopCenter
    ) {
        val isWide = maxWidth >= 820.dp
        val contentModifier = Modifier
            .fillMaxWidth()
            .widthIn(max = if (isWide) 1080.dp else 720.dp)
            .padding(horizontal = 16.dp, vertical = 16.dp)

        if (summary.totalTrips == 0) {
            Column(
                modifier = contentModifier,
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                DashboardGreetingHeader(english = english, hasTrips = false)
                FirstTripOnboardingCard(
                    english = english,
                    starterDestinations = summary.featuredGuides,
                    onCreateTrip = onCreateTrip
                )
                QuickActionsSection(
                    english = english,
                    onCreateTrip = { onCreateTrip(null) },
                    onAddExpense = { onAddExpense(null) },
                    onOpenPacking = { onNavigate(AppDestination.PACKING) },
                    onOpenGuides = { onNavigate(AppDestination.GUIDES) }
                )
                ReadinessStrip(
                    english = english,
                    packedCount = summary.packedCount,
                    packingTotal = summary.packingTotal,
                    packingFraction = summary.packingFraction,
                    totalStructuredDetails = totalStructuredDetails,
                    totalExpensesRub = summary.totalExpensesRub,
                    expenseCount = summary.expenseCount,
                    onOpenPacking = { onNavigate(AppDestination.PACKING) },
                    onOpenExpenses = { onNavigate(AppDestination.EXPENSES) }
                )
                FeaturedGuidesSection(
                    english = english,
                    guides = summary.featuredGuides,
                    totalCount = summary.guideCount,
                    isWide = isWide,
                    onPlanHere = { destination -> onCreateTrip(destination) },
                    onViewAll = { onNavigate(AppDestination.GUIDES) }
                )
                OfflineFooterNote(
                    text = tr(
                        english,
                        "Работает полностью офлайн · данные только на устройстве",
                        "Works fully offline · data stays on this device"
                    )
                )
            }
        } else if (isWide) {
            Column(
                modifier = contentModifier,
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                DashboardGreetingHeader(english = english, hasTrips = true)
                TripMetricsGrid(
                    english = english,
                    total = summary.totalTrips,
                    upcoming = summary.upcomingTrips,
                    ongoing = summary.ongoingTrips,
                    completed = summary.completedTrips,
                    compactColumns = 4,
                    onSelectFilter = onNavigateTripsWithFilter
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier.weight(1.15f),
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        summary.spotlightTrip?.let { trip ->
                            SpotlightTripCard(
                                english = english,
                                trip = trip,
                                status = summary.spotlightStatus ?: classifyTrip(trip, state.todayIso),
                                todayIso = state.todayIso,
                                linkedExpensesRub = expensesForTrip(state.expenses, trip.id).sumOf { it.amount },
                                recordCounts = state.tripModuleCounts[trip.id] ?: TripRecordCounts(),
                                onOpen = { onOpenTrip(trip) },
                                onAddExpense = { onAddExpense(trip.id) }
                            )
                        }
                        QuickActionsSection(
                            english = english,
                            onCreateTrip = { onCreateTrip(null) },
                            onAddExpense = { onAddExpense(null) },
                            onOpenPacking = { onNavigate(AppDestination.PACKING) },
                            onOpenGuides = { onNavigate(AppDestination.GUIDES) }
                        )
                    }
                    Column(
                        modifier = Modifier.weight(0.85f),
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        ReadinessStrip(
                            english = english,
                            packedCount = summary.packedCount,
                            packingTotal = summary.packingTotal,
                            packingFraction = summary.packingFraction,
                            totalStructuredDetails = totalStructuredDetails,
                            totalExpensesRub = summary.totalExpensesRub,
                            expenseCount = summary.expenseCount,
                            onOpenPacking = { onNavigate(AppDestination.PACKING) },
                            onOpenExpenses = { onNavigate(AppDestination.EXPENSES) }
                        )
                        RecentTripsSection(
                            english = english,
                            trips = summary.recentTrips,
                            completedCount = summary.completedTrips,
                            todayIso = state.todayIso,
                            onOpenTrip = onOpenTrip,
                            onViewAll = { onNavigateTripsWithFilter(TripFilter.ALL) },
                            onViewCompleted = { onNavigateTripsWithFilter(TripFilter.COMPLETED) }
                        )
                    }
                }
                FeaturedGuidesSection(
                    english = english,
                    guides = summary.featuredGuides,
                    totalCount = summary.guideCount,
                    isWide = true,
                    onPlanHere = { destination -> onCreateTrip(destination) },
                    onViewAll = { onNavigate(AppDestination.GUIDES) }
                )
                OfflineFooterNote(
                    text = tr(
                        english,
                        "Все записи хранятся локально · без интернета и облачных сервисов",
                        "All records stored locally · no internet or cloud services"
                    )
                )
            }
        } else {
            // Compact & medium layouts prioritize the active/upcoming spotlight trip above the fold.
            Column(
                modifier = contentModifier,
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                DashboardGreetingHeader(english = english, hasTrips = true)
                summary.spotlightTrip?.let { trip ->
                    SpotlightTripCard(
                        english = english,
                        trip = trip,
                        status = summary.spotlightStatus ?: classifyTrip(trip, state.todayIso),
                        todayIso = state.todayIso,
                        linkedExpensesRub = expensesForTrip(state.expenses, trip.id).sumOf { it.amount },
                        recordCounts = state.tripModuleCounts[trip.id] ?: TripRecordCounts(),
                        onOpen = { onOpenTrip(trip) },
                        onAddExpense = { onAddExpense(trip.id) }
                    )
                }
                TripMetricsGrid(
                    english = english,
                    total = summary.totalTrips,
                    upcoming = summary.upcomingTrips,
                    ongoing = summary.ongoingTrips,
                    completed = summary.completedTrips,
                    compactColumns = 2,
                    onSelectFilter = onNavigateTripsWithFilter
                )
                QuickActionsSection(
                    english = english,
                    onCreateTrip = { onCreateTrip(null) },
                    onAddExpense = { onAddExpense(null) },
                    onOpenPacking = { onNavigate(AppDestination.PACKING) },
                    onOpenGuides = { onNavigate(AppDestination.GUIDES) }
                )
                ReadinessStrip(
                    english = english,
                    packedCount = summary.packedCount,
                    packingTotal = summary.packingTotal,
                    packingFraction = summary.packingFraction,
                    totalStructuredDetails = totalStructuredDetails,
                    totalExpensesRub = summary.totalExpensesRub,
                    expenseCount = summary.expenseCount,
                    onOpenPacking = { onNavigate(AppDestination.PACKING) },
                    onOpenExpenses = { onNavigate(AppDestination.EXPENSES) }
                )
                RecentTripsSection(
                    english = english,
                    trips = summary.recentTrips,
                    completedCount = summary.completedTrips,
                    todayIso = state.todayIso,
                    onOpenTrip = onOpenTrip,
                    onViewAll = { onNavigateTripsWithFilter(TripFilter.ALL) },
                    onViewCompleted = { onNavigateTripsWithFilter(TripFilter.COMPLETED) }
                )
                FeaturedGuidesSection(
                    english = english,
                    guides = summary.featuredGuides,
                    totalCount = summary.guideCount,
                    isWide = false,
                    onPlanHere = { destination -> onCreateTrip(destination) },
                    onViewAll = { onNavigate(AppDestination.GUIDES) }
                )
                OfflineFooterNote(
                    text = tr(
                        english,
                        "Все записи хранятся локально · без интернета и облачных сервисов",
                        "All records stored locally · no internet or cloud services"
                    )
                )
            }
        }
    }
}
