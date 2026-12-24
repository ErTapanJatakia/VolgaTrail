package com.volgatrail.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.ContactPhone
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.DirectionsTransit
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EventNote
import androidx.compose.material.icons.outlined.Hotel
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.volgatrail.app.Trip
import com.volgatrail.app.expensesForTrip
import com.volgatrail.app.ui.components.EmptyStateCard
import com.volgatrail.app.ui.components.HairlineDivider
import com.volgatrail.app.ui.components.JournalCard
import com.volgatrail.app.ui.components.OfflineFooterNote
import com.volgatrail.app.ui.components.SectionHeader
import com.volgatrail.app.ui.components.StatusBadge
import com.volgatrail.app.ui.localization.AppStrings
import com.volgatrail.app.ui.localization.AppStrings.tr
import com.volgatrail.app.ui.state.TripDetailData
import com.volgatrail.app.ui.state.TripModuleType
import com.volgatrail.app.ui.state.VolgaTrailUiState
import com.volgatrail.app.ui.state.classifyTrip
import com.volgatrail.app.ui.state.computeBudgetSnapshot
import com.volgatrail.app.ui.state.sumExpensesExact

@Composable
fun TripDetailScreen(
    state: VolgaTrailUiState,
    onEditTrip: (Trip) -> Unit,
    onDeleteTrip: (Trip) -> Unit,
    onOpenModule: (TripModuleType) -> Unit,
    onOpenExpenses: (Long) -> Unit,
    onOpenPacking: () -> Unit,
    onAddExpense: (Long) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val english = state.english
    val trip = state.selectedTrip
    val detail: TripDetailData? = state.tripDetail?.takeIf { it.tripId == trip?.id }

    if (trip == null) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            EmptyStateCard(
                icon = Icons.Outlined.LocationOn,
                title = tr(english, "Поездка не найдена", "Trip not found"),
                description = tr(
                    english,
                    "Возможно, эта запись была удалена.",
                    "This trip may have been deleted."
                ),
                actionLabel = tr(english, "К списку поездок", "Back to trips"),
                onAction = onBack
            )
        }
        return
    }

    val status = classifyTrip(trip, state.todayIso)
    val tripExpenses = expensesForTrip(state.expenses, trip.id)
    val totalExact = sumExpensesExact(tripExpenses)
    val totalRub = totalExact.toDouble()
    val budget = detail?.budget
    val budgetSnapshot = computeBudgetSnapshot(budget, tripExpenses)
    val packedCount = state.packing.count { it.packed }

    val modules = listOf(
        ModuleEntry(
            key = "itinerary",
            title = TripModuleType.ITINERARY.title(english),
            subtitle = TripModuleType.ITINERARY.subtitle(english),
            badge = (detail?.events?.size ?: 0).toString(),
            icon = Icons.Outlined.EventNote,
            onClick = { onOpenModule(TripModuleType.ITINERARY) }
        ),
        ModuleEntry(
            key = "segments",
            title = TripModuleType.SEGMENTS.title(english),
            subtitle = TripModuleType.SEGMENTS.subtitle(english),
            badge = (detail?.segments?.size ?: 0).toString(),
            icon = Icons.Outlined.DirectionsTransit,
            onClick = { onOpenModule(TripModuleType.SEGMENTS) }
        ),
        ModuleEntry(
            key = "accommodations",
            title = TripModuleType.ACCOMMODATIONS.title(english),
            subtitle = TripModuleType.ACCOMMODATIONS.subtitle(english),
            badge = (detail?.accommodations?.size ?: 0).toString(),
            icon = Icons.Outlined.Hotel,
            onClick = { onOpenModule(TripModuleType.ACCOMMODATIONS) }
        ),
        ModuleEntry(
            key = "documents",
            title = TripModuleType.DOCUMENTS.title(english),
            subtitle = TripModuleType.DOCUMENTS.subtitle(english),
            badge = (detail?.documents?.size ?: 0).toString(),
            icon = Icons.Outlined.Description,
            onClick = { onOpenModule(TripModuleType.DOCUMENTS) }
        ),
        ModuleEntry(
            key = "contacts",
            title = TripModuleType.CONTACTS.title(english),
            subtitle = TripModuleType.CONTACTS.subtitle(english),
            badge = (detail?.contacts?.size ?: 0).toString(),
            icon = Icons.Outlined.ContactPhone,
            onClick = { onOpenModule(TripModuleType.CONTACTS) }
        ),
        ModuleEntry(
            key = "budget",
            title = TripModuleType.BUDGET.title(english),
            subtitle = TripModuleType.BUDGET.subtitle(english),
            badge = if (budget != null) budget.currencyCode else "—",
            icon = Icons.Outlined.Payments,
            onClick = { onOpenModule(TripModuleType.BUDGET) }
        ),
        ModuleEntry(
            key = "expenses",
            title = tr(english, "Расходы", "Expenses"),
            subtitle = tr(english, "Записи по этой поездке", "Linked RUB spending"),
            badge = tripExpenses.size.toString(),
            icon = Icons.Outlined.AccountBalanceWallet,
            onClick = { onOpenExpenses(trip.id) }
        ),
        ModuleEntry(
            key = "packing",
            title = tr(english, "Список вещей", "Packing checklist"),
            subtitle = tr(english, "Общий чек-лист сборов", "Reusable checklist"),
            badge = "$packedCount/${state.packing.size}",
            icon = Icons.Outlined.Checklist,
            onClick = onOpenPacking
        )
    )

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
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Trip Header Summary Card
            JournalCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("trip_detail_header_card"),
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                contentPadding = PaddingValues(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = trip.name,
                            style = MaterialTheme.typography.headlineMedium,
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
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = trip.destination,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.size(8.dp))
                    StatusBadge(status = status, english = english)
                }

                if (trip.startDate.isNotBlank() || trip.endDate.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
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
                            text = listOf(trip.startDate, trip.endDate)
                                .filter { it.isNotBlank() }
                                .joinToString(" — "),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (trip.notes.isNotBlank()) {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = trip.notes,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                if (trip.itineraryStops.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = tr(english, "Ключевые остановки", "Planned stops"),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(4.dp))
                    trip.itineraryStops.forEachIndexed { index, stop ->
                        Text(
                            text = "${index + 1}. $stop",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))
                HairlineDivider()
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledTonalButton(
                        onClick = { onEditTrip(trip) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("trip_detail_edit_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.size(6.dp))
                        Text(tr(english, "Изменить", "Edit"))
                    }
                    OutlinedButton(
                        onClick = { onDeleteTrip(trip) },
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("trip_detail_delete_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.size(6.dp))
                        Text(tr(english, "Удалить", "Delete"))
                    }
                }
            }

            // Financial snapshot for this trip
            JournalCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("trip_detail_budget_snapshot"),
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                contentPadding = PaddingValues(16.dp),
                onClick = { onOpenModule(TripModuleType.BUDGET) }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr(english, "Бюджет и расходы", "Budget & spending"),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (budget != null) {
                                tr(
                                    english,
                                    "План: ${budget.plannedAmount} ${budget.currencyCode}",
                                    "Planned: ${budget.plannedAmount} ${budget.currencyCode}"
                                )
                            } else {
                                tr(
                                    english,
                                    "Плановый бюджет не задан — нажмите, чтобы указать",
                                    "No planned budget yet — tap to set one"
                                )
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = AppStrings.formatRub(totalRub, english),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                if (budgetSnapshot != null) {
                    if (budgetSnapshot.isCurrencyComparable && budgetSnapshot.progressFraction != null) {
                        Spacer(Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { budgetSnapshot.progressFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(MaterialTheme.shapes.small),
                            color = if (budgetSnapshot.overBudgetRub != null) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.primary
                            }
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (budgetSnapshot.overBudgetRub != null) {
                                tr(
                                    english,
                                    "Превышение: ${AppStrings.formatRubExact(budgetSnapshot.overBudgetRub.toDouble(), false)}",
                                    "Over budget: ${AppStrings.formatRubExact(budgetSnapshot.overBudgetRub.toDouble(), true)}"
                                )
                            } else {
                                tr(
                                    english,
                                    "Остаток: ${AppStrings.formatRubExact((budgetSnapshot.remainingRub ?: totalExact).toDouble(), false)}",
                                    "Remaining: ${AppStrings.formatRubExact((budgetSnapshot.remainingRub ?: totalExact).toDouble(), true)}"
                                )
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (budgetSnapshot.overBudgetRub != null) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    } else {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = tr(
                                english,
                                "Конвертация из ${budgetSnapshot.currencyCode} в RUB не выполняется",
                                "No automatic conversion from ${budgetSnapshot.currencyCode} to RUB"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                FilledTonalButton(
                    onClick = { onAddExpense(trip.id) },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("trip_detail_add_expense_button")
                ) {
                    Text(tr(english, "+ Записать расход по поездке", "+ Add expense for this trip"))
                }
            }

            // Travel Workspace Modules Grid
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(
                    title = tr(english, "Разделы поездки", "Trip workspace"),
                    subtitle = tr(
                        english,
                        "Все разделы сохраняются локально в базе SQLite",
                        "All modules persist locally in SQLite"
                    )
                )
                val cols = if (isWide) 4 else 2
                modules.chunked(cols).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEach { entry ->
                            TripModuleTile(
                                entry = entry,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        repeat(cols - rowItems.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }

            OfflineFooterNote(
                text = tr(
                    english,
                    "При удалении поездки связанные разделы удаляются каскадно, а расходы сохраняются без привязки.",
                    "Deleting a trip cascades its modules while keeping linked expenses unassigned."
                )
            )
        }
    }
}

private data class ModuleEntry(
    val key: String,
    val title: String,
    val subtitle: String,
    val badge: String,
    val icon: ImageVector,
    val onClick: () -> Unit
)

@Composable
private fun TripModuleTile(
    entry: ModuleEntry,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = entry.onClick,
        modifier = modifier
            .heightIn(min = 112.dp)
            .testTag("trip_module_${entry.key}"),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f)
                ) {
                    Box(
                        modifier = Modifier.size(36.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = entry.icon,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Text(
                        text = entry.badge,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = entry.subtitle,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                }
            }
        }
    }
}
