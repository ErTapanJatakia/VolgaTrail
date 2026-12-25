package com.volgatrail.app.ui.screens

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Luggage
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.volgatrail.app.Expense
import com.volgatrail.app.Trip
import com.volgatrail.app.expensesForTrip
import com.volgatrail.app.ui.components.EmptyStateCard
import com.volgatrail.app.ui.components.HairlineDivider
import com.volgatrail.app.ui.components.JournalCard
import com.volgatrail.app.ui.components.MetaPill
import com.volgatrail.app.ui.components.OfflineFooterNote
import com.volgatrail.app.ui.components.StatusBadge
import com.volgatrail.app.ui.components.statusAccentColor
import com.volgatrail.app.ui.components.tabular
import com.volgatrail.app.ui.localization.AppStrings
import com.volgatrail.app.ui.localization.AppStrings.tr
import com.volgatrail.app.ui.state.TripFilter
import com.volgatrail.app.ui.state.TripRecordCounts
import com.volgatrail.app.ui.state.TripTimelineStatus
import com.volgatrail.app.ui.state.VolgaTrailUiState
import com.volgatrail.app.ui.state.calculateDaysUntilStart
import com.volgatrail.app.ui.state.calculateTripDayNumber
import com.volgatrail.app.ui.state.calculateTripDurationDays
import com.volgatrail.app.ui.state.classifyTrip

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TripsScreen(
    state: VolgaTrailUiState,
    onSearchQueryChange: (String) -> Unit,
    onSelectFilter: (TripFilter) -> Unit,
    onAddTrip: () -> Unit,
    onOpenTrip: (Trip) -> Unit,
    onEditTrip: (Trip) -> Unit,
    onRequestDeleteTrip: (Trip) -> Unit,
    onAddExpenseForTrip: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val english = state.english
    val filteredTrips = state.filteredTrips

    BoxWithConstraints(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.TopCenter
    ) {
        val isWide = maxWidth >= 820.dp
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = if (isWide) 1080.dp else 720.dp)
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = AppStrings.tripsCountLabel(state.trips.size, english),
                    modifier = Modifier
                        .align(Alignment.CenterVertically)
                        .padding(end = 8.dp),
                    style = MaterialTheme.typography.titleMedium.tabular(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = onAddTrip,
                    modifier = Modifier
                        .align(Alignment.CenterVertically)
                        .heightIn(min = 48.dp)
                        .testTag("trips_add_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.size(6.dp))
                    Text(tr(english, "Добавить", "Add trip"))
                }
            }

            if (state.trips.isNotEmpty()) {
                val summary = state.summary
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (summary.ongoingTrips > 0) {
                        MetaPill(
                            label = tr(english, "В пути: ${summary.ongoingTrips}", "Ongoing: ${summary.ongoingTrips}"),
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                    if (summary.upcomingTrips > 0) {
                        MetaPill(
                            label = tr(english, "Скоро: ${summary.upcomingTrips}", "Upcoming: ${summary.upcomingTrips}"),
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    if (summary.completedTrips > 0) {
                        MetaPill(
                            label = tr(english, "Завершено: ${summary.completedTrips}", "Completed: ${summary.completedTrips}")
                        )
                    }
                }
                OutlinedTextField(
                    value = state.tripSearchQuery,
                    onValueChange = onSearchQueryChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("trip_search_input"),
                    label = {
                        Text(tr(english, "Поиск по названию, городу или заметкам", "Search name, city, or notes"))
                    },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = {
                        if (state.tripSearchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { onSearchQueryChange("") },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("trip_search_clear_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = tr(english, "Очистить поиск", "Clear search")
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TripFilter.entries.forEach { filter ->
                        FilterChip(
                            selected = state.tripFilter == filter,
                            onClick = { onSelectFilter(filter) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("trip_filter_${filter.name.lowercase()}"),
                            label = { Text(filter.label(english)) }
                        )
                    }
                }
            }

            if (filteredTrips.isEmpty()) {
                val isFilteredEmpty = state.trips.isNotEmpty()
                EmptyStateCard(
                    icon = Icons.Outlined.Luggage,
                    title = if (isFilteredEmpty) {
                        tr(english, "Ничего не найдено", "No matching trips")
                    } else {
                        tr(english, "Пока нет поездок", "No trips yet")
                    },
                    description = if (isFilteredEmpty) {
                        tr(
                            english,
                            "Сбросьте поиск или фильтр, чтобы увидеть все сохранённые маршруты.",
                            "Clear search or switch filter to All to view your saved journeys."
                        )
                    } else {
                        tr(
                            english,
                            "Добавляйте города, даты, заметки и остановки маршрута.",
                            "Add destinations, dates, notes, and itinerary stops to plan your journey."
                        )
                    },
                    actionLabel = if (isFilteredEmpty) {
                        tr(english, "Показать все", "Show all")
                    } else {
                        tr(english, "Создать поездку", "Plan first trip")
                    },
                    actionTestTag = "trips_empty_action",
                    onAction = {
                        if (isFilteredEmpty) {
                            onSearchQueryChange("")
                            onSelectFilter(TripFilter.ALL)
                        } else {
                            onAddTrip()
                        }
                    }
                )
            } else if (isWide) {
                filteredTrips.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        pair.forEach { trip ->
                            TripCard(
                                trip = trip,
                                expenses = state.expenses,
                                counts = state.tripModuleCounts[trip.id] ?: TripRecordCounts(),
                                todayIso = state.todayIso,
                                english = english,
                                onOpen = { onOpenTrip(trip) },
                                onEdit = { onEditTrip(trip) },
                                onDelete = { onRequestDeleteTrip(trip) },
                                onAddExpense = { onAddExpenseForTrip(trip.id) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            } else {
                filteredTrips.forEach { trip ->
                    TripCard(
                        trip = trip,
                        expenses = state.expenses,
                        counts = state.tripModuleCounts[trip.id] ?: TripRecordCounts(),
                        todayIso = state.todayIso,
                        english = english,
                        onOpen = { onOpenTrip(trip) },
                        onEdit = { onEditTrip(trip) },
                        onDelete = { onRequestDeleteTrip(trip) },
                        onAddExpense = { onAddExpenseForTrip(trip.id) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            OfflineFooterNote(
                text = tr(
                    english,
                    "Все данные хранятся только на этом устройстве.",
                    "All data is stored locally on this device."
                )
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TripCard(
    trip: Trip,
    expenses: List<Expense>,
    counts: TripRecordCounts,
    todayIso: String,
    english: Boolean,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onAddExpense: () -> Unit,
    modifier: Modifier = Modifier
) {
    val status = classifyTrip(trip, todayIso)
    val tripExpenses = expensesForTrip(expenses, trip.id)
    val totalRub = tripExpenses.sumOf { it.amount }
    val accent = statusAccentColor(status)
    val borderColor = when (status) {
        TripTimelineStatus.ONGOING -> accent.copy(alpha = 0.55f)
        TripTimelineStatus.UPCOMING -> accent.copy(alpha = 0.35f)
        TripTimelineStatus.COMPLETED -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
        TripTimelineStatus.UNSCHEDULED -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f)
    }
    val durationDays = calculateTripDurationDays(trip.startDate, trip.endDate)
    val daysUntil = if (status == TripTimelineStatus.UPCOMING) {
        calculateDaysUntilStart(trip.startDate, todayIso)
    } else {
        null
    }
    val dayNumber = if (status == TripTimelineStatus.ONGOING) {
        calculateTripDayNumber(trip.startDate, trip.endDate, todayIso)
    } else {
        null
    }

    JournalCard(
        modifier = modifier.testTag("trip_card_${trip.id}"),
        borderColor = borderColor,
        contentPadding = PaddingValues(16.dp),
        onClick = onOpen
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = trip.name,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.LocationOn,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = trip.destination,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.size(8.dp))
            StatusBadge(status = status, english = english)
        }

        if (trip.startDate.isNotBlank() || trip.endDate.isNotBlank() || durationDays != null || daysUntil != null || dayNumber != null) {
            Spacer(Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (trip.startDate.isNotBlank() || trip.endDate.isNotBlank()) {
                    MetaPill(
                        label = listOf(trip.startDate, trip.endDate).filter { it.isNotBlank() }.joinToString(" — "),
                        icon = Icons.Outlined.CalendarMonth
                    )
                }
                dayNumber?.let { day ->
                    MetaPill(
                        label = tr(english, "День $day", "Day $day"),
                        icon = Icons.Outlined.Schedule,
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
                daysUntil?.let { days ->
                    MetaPill(
                        label = AppStrings.tripCountdownLabel(days, english),
                        icon = Icons.Outlined.Schedule,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                durationDays?.let { days ->
                    MetaPill(label = AppStrings.daysCountLabel(days, english))
                }
            }
        }

        if (tripExpenses.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.AccountBalanceWallet,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = tr(english, "Расходы: ", "Expenses: ") + AppStrings.formatRubExact(totalRub, english),
                    style = MaterialTheme.typography.bodySmall.tabular(),
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        if (counts.totalStructured > 0) {
            Spacer(Modifier.height(6.dp))
            val parts = buildList {
                if (counts.events > 0) add(tr(english, "событий: ${counts.events}", "${counts.events} events"))
                if (counts.segments > 0) add(tr(english, "переездов: ${counts.segments}", "${counts.segments} segments"))
                if (counts.accommodations > 0) add(tr(english, "жилья: ${counts.accommodations}", "${counts.accommodations} stays"))
                if (counts.documents > 0) add(tr(english, "док.: ${counts.documents}", "${counts.documents} docs"))
                if (counts.contacts > 0) add(tr(english, "конт.: ${counts.contacts}", "${counts.contacts} contacts"))
                if (counts.hasBudget) add(tr(english, "бюджет задан", "budget set"))
            }
            Text(
                text = parts.joinToString(" · "),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (trip.notes.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = trip.notes,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (trip.itineraryStops.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            val previewStops = trip.itineraryStops.take(3)
            val remaining = trip.itineraryStops.size - previewStops.size
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                previewStops.forEachIndexed { index, stop ->
                    MetaPill(
                        label = "${index + 1}. $stop",
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (remaining > 0) {
                    MetaPill(
                        label = "+$remaining",
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        HairlineDivider()
        Spacer(Modifier.height(4.dp))
        TripCardActionRow(
            tripId = trip.id,
            english = english,
            onEdit = onEdit,
            onAddExpense = onAddExpense,
            onDelete = onDelete
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TripCardActionRow(
    tripId: Long,
    english: Boolean,
    onEdit: () -> Unit,
    onAddExpense: () -> Unit,
    onDelete: () -> Unit
) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            TextButton(
                onClick = onEdit,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("trip_edit_$tripId")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Edit,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.size(4.dp))
                Text(tr(english, "Изменить", "Edit"))
            }
            TextButton(
                onClick = onAddExpense,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("trip_add_expense_$tripId")
            ) {
                Text(tr(english, "+ Расход", "+ Expense"))
            }
        }
        TextButton(
            onClick = onDelete,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("trip_delete_$tripId")
        ) {
            Icon(
                imageVector = Icons.Outlined.DeleteOutline,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.error
            )
            Spacer(Modifier.size(4.dp))
            Text(
                text = tr(english, "Удалить", "Delete"),
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}
