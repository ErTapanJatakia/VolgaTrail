package com.volgatrail.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.FlightTakeoff
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Luggage
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SuggestionChip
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
import com.volgatrail.app.ui.components.HairlineDivider
import com.volgatrail.app.ui.components.HeroJournalCard
import com.volgatrail.app.ui.components.JournalCard
import com.volgatrail.app.ui.components.MetaPill
import com.volgatrail.app.ui.components.MetricTile
import com.volgatrail.app.ui.components.OfflinePrivacyBadge
import com.volgatrail.app.ui.components.QuickActionTile
import com.volgatrail.app.ui.components.SectionHeader
import com.volgatrail.app.ui.components.StatusBadge
import com.volgatrail.app.ui.components.statusAccentColor
import com.volgatrail.app.ui.components.tabular
import com.volgatrail.app.ui.localization.AppStrings
import com.volgatrail.app.ui.localization.AppStrings.tr
import com.volgatrail.app.ui.state.TOTAL_WORKSPACE_MODULES
import com.volgatrail.app.ui.state.TripFilter
import com.volgatrail.app.ui.state.TripRecordCounts
import com.volgatrail.app.ui.state.TripTimelineStatus
import com.volgatrail.app.ui.state.calculateDaysUntilStart
import com.volgatrail.app.ui.state.calculateTripDayNumber
import com.volgatrail.app.ui.state.calculateTripDurationDays
import com.volgatrail.app.ui.state.classifyTrip
import com.volgatrail.app.ui.state.populatedWorkspaceModulesCount
import kotlin.math.roundToInt

@Composable
internal fun DashboardGreetingHeader(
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
                tr(english, "Ваши маршруты", "Your journeys at a glance")
            } else {
                tr(english, "Куда отправимся?", "Where to next?")
            },
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = if (hasTrips) {
                tr(
                    english,
                    "Актуальная поездка, сборы и бюджет по России — всё под рукой офлайн.",
                    "Your next journey, packing checklist, and budget ready offline."
                )
            } else {
                tr(
                    english,
                    "Спокойный планировщик поездок по России: маршруты, вещи и расходы только на вашем устройстве.",
                    "A calm travel companion for Russia: routes, packing, and expenses kept solely on this device."
                )
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FirstTripOnboardingCard(
    english: Boolean,
    starterDestinations: List<DestinationGuide>,
    onCreateTrip: (String?) -> Unit
) {
    HeroJournalCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(20.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer
        ) {
            Box(
                modifier = Modifier.size(52.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Luggage,
                    contentDescription = null,
                    modifier = Modifier.size(26.dp),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = tr(english, "Начните первую поездку", "Start your first journey"),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = tr(
                english,
                "Создайте поездку с датами и остановками, затем добавьте билеты, жильё, список вещей и бюджет.",
                "Create a trip with dates and stops, then organize tickets, stays, packing, and budget."
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(14.dp))
        OnboardingStepsStrip(english = english)
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = { onCreateTrip(null) },
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("dashboard_create_first_trip_button")
        ) {
            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.size(6.dp))
            Text(tr(english, "Запланировать поездку", "Plan your first trip"))
        }
        if (starterDestinations.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            HairlineDivider()
            Spacer(Modifier.height(10.dp))
            Text(
                text = tr(english, "Быстрый старт по городу:", "Quick start with a destination:"),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                starterDestinations.forEach { guide ->
                    val name = if (english) guide.nameEn else guide.nameRu
                    SuggestionChip(
                        onClick = { onCreateTrip(name) },
                        label = { Text(name) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("onboarding_starter_${guide.id}")
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OnboardingStepsStrip(english: Boolean) {
    val steps = listOf(
        "1" to tr(english, "Маршрут и даты", "Route & dates"),
        "2" to tr(english, "Жильё и билеты", "Stays & tickets"),
        "3" to tr(english, "Вещи и бюджет", "Packing & budget")
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        steps.forEach { (number, label) ->
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary
                    ) {
                        Box(
                            modifier = Modifier.size(18.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = number,
                                style = MaterialTheme.typography.labelSmall.tabular(),
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SpotlightTripCard(
    english: Boolean,
    trip: Trip,
    status: TripTimelineStatus,
    todayIso: String,
    linkedExpensesRub: Double,
    recordCounts: TripRecordCounts,
    onOpen: () -> Unit,
    onAddExpense: () -> Unit
) {
    val durationDays = calculateTripDurationDays(trip.startDate, trip.endDate)
    val daysUntil = calculateDaysUntilStart(trip.startDate, todayIso)
    val dayNumber = calculateTripDayNumber(trip.startDate, trip.endDate, todayIso)
    val populatedModules = populatedWorkspaceModulesCount(recordCounts)

    HeroJournalCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("spotlight_trip_card"),
        accentColor = statusAccentColor(status),
        contentPadding = PaddingValues(20.dp),
        onClick = onOpen
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.align(Alignment.CenterVertically),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = when (status) {
                        TripTimelineStatus.ONGOING -> tr(english, "Сейчас в пути", "Active journey")
                        TripTimelineStatus.UPCOMING -> tr(english, "Ближайшая поездка", "Next journey")
                        TripTimelineStatus.COMPLETED -> tr(english, "Недавняя поездка", "Latest journey")
                        TripTimelineStatus.UNSCHEDULED -> tr(english, "Запланировано", "Planned trip")
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                StatusBadge(status = status, english = english)
            }
            val timingPill = when {
                status == TripTimelineStatus.ONGOING && dayNumber != null ->
                    if (durationDays != null) {
                        tr(english, "День $dayNumber из $durationDays", "Day $dayNumber of $durationDays")
                    } else {
                        tr(english, "День $dayNumber", "Day $dayNumber")
                    }
                status == TripTimelineStatus.UPCOMING && daysUntil != null && daysUntil >= 0 ->
                    AppStrings.tripCountdownLabel(daysUntil, english)
                durationDays != null -> AppStrings.daysCountLabel(durationDays, english)
                else -> null
            }
            if (timingPill != null) {
                MetaPill(
                    label = timingPill,
                    modifier = Modifier.align(Alignment.CenterVertically),
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.85f),
                    contentColor = MaterialTheme.colorScheme.primary
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = trip.name,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(6.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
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
            if (trip.startDate.isNotBlank() || trip.endDate.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CalendarMonth,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = listOf(trip.startDate, trip.endDate)
                            .filter { it.isNotBlank() }
                            .joinToString(" — "),
                        style = MaterialTheme.typography.bodySmall.tabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        if (trip.itineraryStops.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                trip.itineraryStops.take(3).forEach { stop ->
                    MetaPill(
                        label = stop,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.8f),
                        contentColor = MaterialTheme.colorScheme.onSurface
                    )
                }
                if (trip.itineraryStops.size > 3) {
                    MetaPill(
                        label = "+${trip.itineraryStops.size - 3}",
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = tr(
                    english,
                    "Готовность разделов: $populatedModules / $TOTAL_WORKSPACE_MODULES",
                    "Workspace planned: $populatedModules / $TOTAL_WORKSPACE_MODULES"
                ),
                style = MaterialTheme.typography.labelMedium.tabular(),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (linkedExpensesRub > 0.0) {
                Text(
                    text = AppStrings.formatRub(linkedExpensesRub, english),
                    style = MaterialTheme.typography.labelLarge.tabular(),
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { (populatedModules.toFloat() / TOTAL_WORKSPACE_MODULES.toFloat()).coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
        )
        Spacer(Modifier.height(14.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onOpen,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(tr(english, "Открыть поездку", "Open trip"))
                Spacer(Modifier.size(6.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            }
            OutlinedButton(
                onClick = onAddExpense,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("spotlight_add_expense_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.AccountBalanceWallet,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.size(6.dp))
                Text(tr(english, "Расход", "Add expense"))
            }
        }
    }
}

@Composable
internal fun TripMetricsGrid(
    english: Boolean,
    total: Int,
    upcoming: Int,
    ongoing: Int,
    completed: Int,
    compactColumns: Int = 2,
    onSelectFilter: (TripFilter) -> Unit
) {
    val items = listOf(
        Triple(total.toString(), tr(english, "Всего", "Total"), Triple(Icons.Outlined.Luggage, TripFilter.ALL, "metric_total_trips")),
        Triple(upcoming.toString(), tr(english, "Скоро", "Upcoming"), Triple(Icons.Outlined.Schedule, TripFilter.UPCOMING, "metric_upcoming_trips")),
        Triple(ongoing.toString(), tr(english, "В пути", "Ongoing"), Triple(Icons.Outlined.FlightTakeoff, TripFilter.ONGOING, "metric_ongoing_trips")),
        Triple(completed.toString(), tr(english, "Завершены", "Completed"), Triple(Icons.Outlined.CheckCircle, TripFilter.COMPLETED, "metric_completed_trips"))
    )
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items.chunked(compactColumns).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowItems.forEach { (value, label, meta) ->
                    MetricTile(
                        value = value,
                        label = label,
                        icon = meta.first,
                        highlight = meta.second == TripFilter.ALL,
                        modifier = Modifier
                            .weight(1f)
                            .testTag(meta.third),
                        onClick = { onSelectFilter(meta.second) }
                    )
                }
            }
        }
    }
}

@Composable
internal fun QuickActionsSection(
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
internal fun RecentTripsSection(
    english: Boolean,
    trips: List<Trip>,
    completedCount: Int,
    todayIso: String,
    onOpenTrip: (Trip) -> Unit,
    onViewAll: () -> Unit,
    onViewCompleted: () -> Unit
) {
    if (trips.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionHeader(
            title = tr(english, "Недавние планы", "Recent travel plans"),
            subtitle = if (completedCount > 0) {
                tr(english, "Завершённых поездок: $completedCount", "$completedCount completed trip${if (completedCount == 1) "" else "s"}")
            } else {
                null
            },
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
                        .heightIn(min = 58.dp)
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
                                style = MaterialTheme.typography.bodySmall.tabular(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.size(8.dp))
                        StatusBadge(status = status, english = english)
                    }
                }
                if (index < trips.lastIndex) {
                    HairlineDivider(modifier = Modifier.padding(horizontal = 16.dp))
                }
            }
            if (completedCount > 0 && trips.none { classifyTrip(it, todayIso) == TripTimelineStatus.COMPLETED }) {
                HairlineDivider(modifier = Modifier.padding(horizontal = 16.dp))
                Surface(
                    onClick = onViewCompleted,
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = tr(
                                english,
                                "Показать завершённые ($completedCount)",
                                "View completed trips ($completedCount)"
                            ),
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
    }
}

@Composable
internal fun ReadinessStrip(
    english: Boolean,
    packedCount: Int,
    packingTotal: Int,
    packingFraction: Float,
    totalStructuredDetails: Int,
    totalExpensesRub: Double,
    expenseCount: Int,
    onOpenPacking: () -> Unit,
    onOpenExpenses: () -> Unit
) {
    val percentage = (packingFraction.coerceIn(0f, 1f) * 100f).roundToInt()
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionHeader(title = tr(english, "Готовность и бюджет", "Readiness & budget"))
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Checklist,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = tr(english, "Список вещей", "Packing checklist"),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                MetaPill(
                    label = if (packingTotal > 0) "$packedCount/$packingTotal · $percentage%" else "0/0",
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { packingFraction.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(CircleShape)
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
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AccountBalanceWallet,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = tr(english, "Записанные расходы", "Recorded expenses"),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = AppStrings.expensesCountLabel(expenseCount, english),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = AppStrings.formatRub(totalExpensesRub, english),
                    style = MaterialTheme.typography.titleLarge.tabular(),
                    color = MaterialTheme.colorScheme.primary
                )
            }
            if (totalStructuredDetails > 0) {
                Spacer(Modifier.height(10.dp))
                HairlineDivider()
                Spacer(Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.FolderOpen,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = tr(
                            english,
                            "В разделах поездок сохранено записей: $totalStructuredDetails",
                            "$totalStructuredDetails trip workspace details saved offline"
                        ),
                        style = MaterialTheme.typography.bodySmall.tabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
internal fun FeaturedGuidesSection(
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
    JournalCard(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
        contentPadding = PaddingValues(16.dp),
        onClick = onPlanHere
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MetaPill(
                label = if (english) guide.regionEn else guide.regionRu,
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
            )
            Text(
                text = AppStrings.highlightsCountLabel(guide.highlightsEn.size, english),
                style = MaterialTheme.typography.labelSmall.tabular(),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = if (english) guide.nameEn else guide.nameRu,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = if (english) guide.summaryEn else guide.summaryRu,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(12.dp))
        FilledTonalButton(
            onClick = onPlanHere,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("featured_guide_plan_${guide.id}")
        ) {
            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.size(4.dp))
            Text(tr(english, "Запланировать", "Plan trip"))
        }
    }
}
