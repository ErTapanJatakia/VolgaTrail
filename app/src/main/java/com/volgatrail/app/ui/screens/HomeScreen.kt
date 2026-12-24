package com.volgatrail.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.FlightTakeoff
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Luggage
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.volgatrail.app.DestinationGuide
import com.volgatrail.app.Trip
import com.volgatrail.app.expensesForTrip
import com.volgatrail.app.ui.components.EmptyStateCard
import com.volgatrail.app.ui.components.HairlineDivider
import com.volgatrail.app.ui.components.JournalCard
import com.volgatrail.app.ui.components.MetricTile
import com.volgatrail.app.ui.components.OfflineFooterNote
import com.volgatrail.app.ui.components.OfflinePrivacyBadge
import com.volgatrail.app.ui.components.QuickActionTile
import com.volgatrail.app.ui.components.SectionHeader
import com.volgatrail.app.ui.components.StatusBadge
import com.volgatrail.app.ui.localization.AppStrings
import com.volgatrail.app.ui.localization.AppStrings.tr
import com.volgatrail.app.ui.state.AppDestination
import com.volgatrail.app.ui.state.TripFilter
import com.volgatrail.app.ui.state.TripRecordCounts
import com.volgatrail.app.ui.state.TripTimelineStatus
import com.volgatrail.app.ui.state.VolgaTrailUiState
import com.volgatrail.app.ui.state.classifyTrip

@Composable
fun HomeScreen(
    state: VolgaTrailUiState,
    onCreateTrip: (prefillDestination: String?) -> Unit,
    onOpenTrip: (Trip) -> Unit,
    onAddExpense: () -> Unit,
    onNavigate: (AppDestination) -> Unit,
    onNavigateTripsWithFilter: (TripFilter) -> Unit,
    modifier: Modifier = Modifier
) {
    val english = state.english
    val summary = state.summary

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
                EmptyStateCard(
                    icon = Icons.Outlined.Luggage,
                    title = tr(
                        english,
                        "Ваш журнал поездок пуст",
                        "Your travel journal is ready"
                    ),
                    description = tr(
                        english,
                        "Создайте первую поездку по России с датами, остановками и заметками. Все записи хранятся только на этом устройстве.",
                        "Create your first trip across Russia with dates, itinerary stops, and notes. Everything stays locally on this device."
                    ),
                    actionLabel = tr(english, "Запланировать поездку", "Plan your first trip"),
                    actionTestTag = "dashboard_create_first_trip_button",
                    onAction = { onCreateTrip(null) }
                )
                QuickActionsSection(
                    english = english,
                    onCreateTrip = { onCreateTrip(null) },
                    onAddExpense = onAddExpense,
                    onOpenPacking = { onNavigate(AppDestination.PACKING) },
                    onOpenGuides = { onNavigate(AppDestination.GUIDES) }
                )
                ReadinessStrip(
                    english = english,
                    packedCount = summary.packedCount,
                    packingTotal = summary.packingTotal,
                    packingFraction = summary.packingFraction,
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier.weight(1.15f),
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        TripMetricsGrid(
                            english = english,
                            total = summary.totalTrips,
                            upcoming = summary.upcomingTrips,
                            ongoing = summary.ongoingTrips,
                            completed = summary.completedTrips,
                            onSelectFilter = onNavigateTripsWithFilter
                        )
                        summary.spotlightTrip?.let { trip ->
                            SpotlightTripCard(
                                english = english,
                                trip = trip,
                                status = summary.spotlightStatus ?: classifyTrip(trip, state.todayIso),
                                linkedExpensesRub = expensesForTrip(state.expenses, trip.id).sumOf { it.amount },
                                recordCounts = state.tripModuleCounts[trip.id] ?: TripRecordCounts(),
                                onOpen = { onOpenTrip(trip) }
                            )
                        }
                        QuickActionsSection(
                            english = english,
                            onCreateTrip = { onCreateTrip(null) },
                            onAddExpense = onAddExpense,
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
                            totalExpensesRub = summary.totalExpensesRub,
                            expenseCount = summary.expenseCount,
                            onOpenPacking = { onNavigate(AppDestination.PACKING) },
                            onOpenExpenses = { onNavigate(AppDestination.EXPENSES) }
                        )
                        RecentTripsSection(
                            english = english,
                            trips = summary.recentTrips,
                            todayIso = state.todayIso,
                            onOpenTrip = onOpenTrip,
                            onViewAll = { onNavigateTripsWithFilter(TripFilter.ALL) }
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
            Column(
                modifier = contentModifier,
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                DashboardGreetingHeader(english = english, hasTrips = true)
                TripMetricsGrid(
                    english = english,
                    total = summary.totalTrips,
                    upcoming = summary.upcomingTrips,
                    ongoing = summary.ongoingTrips,
                    completed = summary.completedTrips,
                    onSelectFilter = onNavigateTripsWithFilter
                )
                summary.spotlightTrip?.let { trip ->
                    SpotlightTripCard(
                        english = english,
                        trip = trip,
                        status = summary.spotlightStatus ?: classifyTrip(trip, state.todayIso),
                        linkedExpensesRub = expensesForTrip(state.expenses, trip.id).sumOf { it.amount },
                        recordCounts = state.tripModuleCounts[trip.id] ?: TripRecordCounts(),
                        onOpen = { onOpenTrip(trip) }
                    )
                }
                QuickActionsSection(
                    english = english,
                    onCreateTrip = { onCreateTrip(null) },
                    onAddExpense = onAddExpense,
                    onOpenPacking = { onNavigate(AppDestination.PACKING) },
                    onOpenGuides = { onNavigate(AppDestination.GUIDES) }
                )
                RecentTripsSection(
                    english = english,
                    trips = summary.recentTrips,
                    todayIso = state.todayIso,
                    onOpenTrip = onOpenTrip,
                    onViewAll = { onNavigateTripsWithFilter(TripFilter.ALL) }
                )
                ReadinessStrip(
                    english = english,
                    packedCount = summary.packedCount,
                    packingTotal = summary.packingTotal,
                    packingFraction = summary.packingFraction,
                    totalExpensesRub = summary.totalExpensesRub,
                    expenseCount = summary.expenseCount,
                    onOpenPacking = { onNavigate(AppDestination.PACKING) },
                    onOpenExpenses = { onNavigate(AppDestination.EXPENSES) }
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

@Composable
private fun DashboardGreetingHeader(
    english: Boolean,
    hasTrips: Boolean
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OfflinePrivacyBadge(
            label = tr(english, "Локально · без сети", "Local-only · offline")
        )
        Text(
            text = if (hasTrips) {
                tr(english, "С возвращением в маршрут", "Your journeys at a glance")
            } else {
                tr(english, "Куда отправимся?", "Where to next?")
            },
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = tr(
                english,
                "Планируйте поездки, сборы и бюджет по России спокойно и без лишнего шума.",
                "Organize trips, packing, and budgets across Russia in one calm offline place."
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun TripMetricsGrid(
    english: Boolean,
    total: Int,
    upcoming: Int,
    ongoing: Int,
    completed: Int,
    onSelectFilter: (TripFilter) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MetricTile(
                value = total.toString(),
                label = tr(english, "Всего поездок", "Total trips"),
                icon = Icons.Outlined.Luggage,
                highlight = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("metric_total_trips"),
                onClick = { onSelectFilter(TripFilter.ALL) }
            )
            MetricTile(
                value = upcoming.toString(),
                label = tr(english, "Предстоящие", "Upcoming"),
                icon = Icons.Outlined.Schedule,
                modifier = Modifier
                    .weight(1f)
                    .testTag("metric_upcoming_trips"),
                onClick = { onSelectFilter(TripFilter.UPCOMING) }
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MetricTile(
                value = ongoing.toString(),
                label = tr(english, "В пути", "Ongoing"),
                icon = Icons.Outlined.FlightTakeoff,
                modifier = Modifier
                    .weight(1f)
                    .testTag("metric_ongoing_trips"),
                onClick = { onSelectFilter(TripFilter.ONGOING) }
            )
            MetricTile(
                value = completed.toString(),
                label = tr(english, "Завершённые", "Completed"),
                icon = Icons.Outlined.CheckCircle,
                modifier = Modifier
                    .weight(1f)
                    .testTag("metric_completed_trips"),
                onClick = { onSelectFilter(TripFilter.COMPLETED) }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SpotlightTripCard(
    english: Boolean,
    trip: Trip,
    status: TripTimelineStatus,
    linkedExpensesRub: Double,
    recordCounts: TripRecordCounts,
    onOpen: () -> Unit
) {
    JournalCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("spotlight_trip_card"),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
        contentPadding = PaddingValues(18.dp),
        onClick = onOpen
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = when (status) {
                    TripTimelineStatus.ONGOING -> tr(english, "Текущая поездка", "Current trip")
                    TripTimelineStatus.UPCOMING -> tr(english, "Ближайшая поездка", "Next trip")
                    TripTimelineStatus.COMPLETED -> tr(english, "Недавняя поездка", "Recent trip")
                    TripTimelineStatus.UNSCHEDULED -> tr(english, "В планах", "Planned trip")
                },
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            StatusBadge(status = status, english = english)
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = trip.name,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(6.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.LocationOn,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = trip.destination,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (trip.startDate.isNotBlank() || trip.endDate.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.CalendarMonth,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = listOf(trip.startDate, trip.endDate).filter { it.isNotBlank() }.joinToString(" — "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        HairlineDivider()
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            FlowRow(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = AppStrings.stopsCountLabel(trip.itineraryStops.size, english),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (recordCounts.totalStructured > 0) {
                    Text(
                        text = tr(
                            english,
                            "Записей: ${recordCounts.totalStructured}",
                            "${recordCounts.totalStructured} details"
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (linkedExpensesRub > 0.0) {
                    Text(
                        text = AppStrings.formatRub(linkedExpensesRub, english),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = tr(english, "Открыть", "Open"),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun QuickActionsSection(
    english: Boolean,
    onCreateTrip: () -> Unit,
    onAddExpense: () -> Unit,
    onOpenPacking: () -> Unit,
    onOpenGuides: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionHeader(title = tr(english, "Быстрые действия", "Quick actions"))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickActionTile(
                label = tr(english, "Новая поездка", "New trip"),
                icon = Icons.Outlined.Add,
                testTag = "quick_action_new_trip",
                modifier = Modifier.weight(1f),
                onClick = onCreateTrip
            )
            QuickActionTile(
                label = tr(english, "Записать расход", "Add expense"),
                icon = Icons.Outlined.AccountBalanceWallet,
                testTag = "quick_action_add_expense",
                modifier = Modifier.weight(1f),
                onClick = onAddExpense
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickActionTile(
                label = tr(english, "Список вещей", "Packing list"),
                icon = Icons.Outlined.Checklist,
                testTag = "quick_action_packing",
                modifier = Modifier.weight(1f),
                onClick = onOpenPacking
            )
            QuickActionTile(
                label = tr(english, "Путеводитель", "Browse guides"),
                icon = Icons.Outlined.Explore,
                testTag = "quick_action_guides",
                modifier = Modifier.weight(1f),
                onClick = onOpenGuides
            )
        }
    }
}

@Composable
private fun RecentTripsSection(
    english: Boolean,
    trips: List<Trip>,
    todayIso: String,
    onOpenTrip: (Trip) -> Unit,
    onViewAll: () -> Unit
) {
    if (trips.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionHeader(
            title = tr(english, "Недавние планы", "Recent travel plans"),
            actionLabel = tr(english, "Все поездки", "See all"),
            actionTestTag = "recent_trips_see_all",
            onAction = onViewAll
        )
        JournalCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(vertical = 4.dp)
        ) {
            trips.forEachIndexed { index, trip ->
                val status = classifyTrip(trip, todayIso)
                Surface(
                    onClick = { onOpenTrip(trip) },
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .testTag("recent_trip_item_${trip.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = trip.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = buildString {
                                    append(trip.destination)
                                    if (trip.startDate.isNotBlank()) {
                                        append(" · ")
                                        append(trip.startDate)
                                    }
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.padding(start = 8.dp))
                        StatusBadge(status = status, english = english)
                    }
                }
                if (index < trips.lastIndex) {
                    HairlineDivider(modifier = Modifier.padding(horizontal = 16.dp))
                }
            }
        }
    }
}

@Composable
private fun ReadinessStrip(
    english: Boolean,
    packedCount: Int,
    packingTotal: Int,
    packingFraction: Float,
    totalExpensesRub: Double,
    expenseCount: Int,
    onOpenPacking: () -> Unit,
    onOpenExpenses: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionHeader(title = tr(english, "Сводка сборов и бюджета", "Trip readiness"))
        JournalCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("readiness_packing_card"),
            contentPadding = PaddingValues(16.dp),
            onClick = onOpenPacking
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = tr(english, "Готовность списка вещей", "Packing checklist"),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "$packedCount / $packingTotal",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { packingFraction.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(MaterialTheme.shapes.small)
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = if (packingTotal == 0) {
                    tr(english, "Добавьте вещи, чтобы отслеживать сборы", "Add items to track what to pack")
                } else if (packedCount == packingTotal) {
                    tr(english, "Всё необходимое уже отмечено", "Everything on your checklist is packed")
                } else {
                    tr(
                        english,
                        "Осталось собрать: ${packingTotal - packedCount}",
                        "${packingTotal - packedCount} remaining to pack"
                    )
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        JournalCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("readiness_expenses_card"),
            contentPadding = PaddingValues(16.dp),
            onClick = onOpenExpenses
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr(english, "Записанные расходы", "Recorded expenses"),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = AppStrings.expensesCountLabel(expenseCount, english),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = AppStrings.formatRub(totalExpensesRub, english),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun FeaturedGuidesSection(
    english: Boolean,
    guides: List<DestinationGuide>,
    totalCount: Int,
    isWide: Boolean,
    onPlanHere: (String) -> Unit,
    onViewAll: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionHeader(
            title = tr(english, "Идеи для маршрута", "Destination ideas"),
            subtitle = tr(
                english,
                "Доступно офлайн: ${AppStrings.guidesCountLabel(totalCount, english)}",
                "${AppStrings.guidesCountLabel(totalCount, english)} available offline"
            ),
            actionLabel = tr(english, "Все города", "Browse all"),
            actionTestTag = "featured_guides_browse_all",
            onAction = onViewAll
        )
        if (isWide) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                guides.forEach { guide ->
                    FeaturedGuideCard(
                        guide = guide,
                        english = english,
                        modifier = Modifier.weight(1f),
                        onPlanHere = { onPlanHere(if (english) guide.nameEn else guide.nameRu) }
                    )
                }
            }
        } else {
            guides.forEach { guide ->
                FeaturedGuideCard(
                    guide = guide,
                    english = english,
                    modifier = Modifier.fillMaxWidth(),
                    onPlanHere = { onPlanHere(if (english) guide.nameEn else guide.nameRu) }
                )
            }
        }
    }
}

@Composable
private fun FeaturedGuideCard(
    guide: DestinationGuide,
    english: Boolean,
    modifier: Modifier = Modifier,
    onPlanHere: () -> Unit
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = if (english) guide.regionEn else guide.regionRu,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (english) guide.nameEn else guide.nameRu,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = if (english) guide.summaryEn else guide.summaryRu,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            FilledTonalButton(
                onClick = onPlanHere,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("featured_guide_plan_${guide.id}")
            ) {
                Text(tr(english, "Запланировать", "Plan trip"))
            }
        }
    }
}
