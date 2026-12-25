package com.volgatrail.app.ui.screens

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Luggage
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.volgatrail.app.Expense
import com.volgatrail.app.ui.components.ConfirmDeleteRecordDialog
import com.volgatrail.app.ui.components.EmptyStateCard
import com.volgatrail.app.ui.components.HairlineDivider
import com.volgatrail.app.ui.components.JournalCard
import com.volgatrail.app.ui.components.MetaPill
import com.volgatrail.app.ui.components.OfflineFooterNote
import com.volgatrail.app.ui.components.SectionHeader
import com.volgatrail.app.ui.components.WorkspaceNoticeBanner
import com.volgatrail.app.ui.components.tabular
import com.volgatrail.app.ui.localization.AppStrings
import com.volgatrail.app.ui.localization.AppStrings.tr
import com.volgatrail.app.ui.state.VolgaTrailUiState
import com.volgatrail.app.ui.state.computeBudgetSnapshot
import com.volgatrail.app.ui.state.groupExpensesByTrip
import com.volgatrail.app.ui.state.sumExpensesExact
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)

@Composable
fun ExpensesScreen(
    state: VolgaTrailUiState,
    onAddExpense: () -> Unit,
    onEditExpense: (Expense) -> Unit,
    onDeleteExpense: (Expense) -> Unit,
    onClearTripFilter: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val english = state.english
    val filteredTrip = state.expenseTripFilterId?.let { id -> state.trips.firstOrNull { it.id == id } }
    val expenses = state.filteredExpenses
    val totalExact = remember(expenses) { sumExpensesExact(expenses) }
    val unassignedCount = expenses.count { it.tripId == null }
    val tripBudget = filteredTrip?.let { trip ->
        state.tripDetail?.takeIf { it.tripId == trip.id }?.budget
    }
    val budgetSnapshot = remember(tripBudget, expenses) {
        computeBudgetSnapshot(tripBudget, expenses)
    }
    val grouped = remember(expenses, state.trips) {
        groupExpensesByTrip(expenses, state.trips)
    }

    var pendingDeleteExpense by remember { mutableStateOf<Expense?>(null) }

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 720.dp)
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (filteredTrip != null) {
                FilterChip(
                    selected = true,
                    onClick = onClearTripFilter,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("expense_trip_filter_chip"),
                    label = {
                        Text(
                            tr(
                                english,
                                "Поездка: ${filteredTrip.name}",
                                "Trip: ${filteredTrip.name}"
                            )
                        )
                    },
                    trailingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = tr(english, "Сбросить фильтр", "Clear filter"),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                )
            }

            JournalCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f),
                contentPadding = PaddingValues(18.dp)
            ) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterVertically)
                            .padding(end = 8.dp)
                    ) {
                        Text(
                            text = if (filteredTrip != null) {
                                tr(english, "Расходы по поездке", "Trip expenses")
                            } else {
                                tr(english, "Итого расходов", "Total recorded")
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = AppStrings.formatRubExact(totalExact.toDouble(), english),
                            style = MaterialTheme.typography.headlineLarge.tabular(),
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = buildString {
                                append(AppStrings.expensesCountLabel(expenses.size, english))
                                if (unassignedCount > 0 && filteredTrip == null) {
                                    append(" · ")
                                    append(
                                        tr(
                                            english,
                                            "без поездки: $unassignedCount",
                                            "$unassignedCount unassigned"
                                        )
                                    )
                                }
                            },
                            style = MaterialTheme.typography.bodySmall.tabular(),
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                    }
                    Button(
                        onClick = onAddExpense,
                        modifier = Modifier
                            .align(Alignment.CenterVertically)
                            .heightIn(min = 48.dp)
                            .testTag("expenses_add_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.size(6.dp))
                        Text(tr(english, "Добавить", "Add"))
                    }
                }

                if (filteredTrip != null && budgetSnapshot != null) {
                    Spacer(Modifier.height(12.dp))
                    if (budgetSnapshot.isCurrencyComparable && budgetSnapshot.progressFraction != null) {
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
                        Spacer(Modifier.height(6.dp))
                        val line = if (budgetSnapshot.overBudgetRub != null) {
                            tr(
                                english,
                                "План: ${AppStrings.formatRubExact(budgetSnapshot.plannedAmount.toDouble(), false)} · превышение ${AppStrings.formatRubExact(budgetSnapshot.overBudgetRub.toDouble(), false)}",
                                "Planned: ${AppStrings.formatRubExact(budgetSnapshot.plannedAmount.toDouble(), true)} · over by ${AppStrings.formatRubExact(budgetSnapshot.overBudgetRub.toDouble(), true)}"
                            )
                        } else {
                            tr(
                                english,
                                "План: ${AppStrings.formatRubExact(budgetSnapshot.plannedAmount.toDouble(), false)} · остаток ${AppStrings.formatRubExact((budgetSnapshot.remainingRub ?: totalExact).toDouble(), false)}",
                                "Planned: ${AppStrings.formatRubExact(budgetSnapshot.plannedAmount.toDouble(), true)} · remaining ${AppStrings.formatRubExact((budgetSnapshot.remainingRub ?: totalExact).toDouble(), true)}"
                            )
                        }
                        val budgetPercent = if (budgetSnapshot.plannedAmount.signum() > 0) {
                            ((totalExact.toDouble() / budgetSnapshot.plannedAmount.toDouble()) * 100.0).roundToInt()
                        } else {
                            null
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            budgetPercent?.let { pct ->
                                MetaPill(
                                    label = tr(english, "$pct% от бюджета", "$pct% of budget"),
                                    modifier = Modifier.align(Alignment.CenterVertically),
                                    containerColor = if (budgetSnapshot.overBudgetRub != null) {
                                        MaterialTheme.colorScheme.errorContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerLowest
                                    },
                                    contentColor = if (budgetSnapshot.overBudgetRub != null) {
                                        MaterialTheme.colorScheme.onErrorContainer
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    }
                                )
                            }
                            Text(
                                text = line,
                                modifier = Modifier.align(Alignment.CenterVertically),
                                style = MaterialTheme.typography.bodySmall.tabular(),
                                color = if (budgetSnapshot.overBudgetRub != null) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                }
                            )
                        }
                    } else {
                        Text(
                            text = tr(
                                english,
                                "Плановый бюджет задан в ${budgetSnapshot.currencyCode} (${budgetSnapshot.plannedAmount.toPlainString()}). Конвертация валют не выполняется.",
                                "Planned budget is in ${budgetSnapshot.currencyCode} (${budgetSnapshot.plannedAmount.toPlainString()}). No currency conversion is performed."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                        )
                    }
                }
            }

            if (expenses.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Outlined.AccountBalanceWallet,
                    title = tr(english, "Расходов пока нет", "No expenses recorded yet"),
                    description = tr(
                        english,
                        "Записывайте билеты, жильё и кафе в рублях и привязывайте к поездкам.",
                        "Log tickets, stays, and meals in RUB and link them to your trips."
                    ),
                    actionLabel = tr(english, "Добавить расход", "Add expense"),
                    actionTestTag = "expenses_empty_add_button",
                    onAction = onAddExpense
                )
            } else {
                WorkspaceNoticeBanner(
                    text = tr(
                        english,
                        "Суммы учитываются в RUB без конвертации валют. Каждая запись хранит описание, сумму и привязку к поездке.",
                        "Amounts are tracked in RUB without currency conversion. Each record stores description, amount, and optional trip link."
                    )
                )
                if (filteredTrip == null && grouped.size > 1) {
                    grouped.forEach { group ->
                        SectionHeader(
                            title = group.tripName ?: tr(english, "Без привязки к поездке", "Unassigned"),
                            subtitle = AppStrings.formatRubExact(group.totalRub.toDouble(), english)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            group.expenses.forEach { expense ->
                                ExpenseRowCard(
                                    expense = expense,
                                    tripName = group.tripName,
                                    english = english,
                                    onEdit = { onEditExpense(expense) },
                                    onDelete = { pendingDeleteExpense = expense }
                                )
                            }
                        }
                    }
                } else {
                    expenses.forEach { expense ->
                        val linkedTrip = state.trips.firstOrNull { it.id == expense.tripId }
                        ExpenseRowCard(
                            expense = expense,
                            tripName = linkedTrip?.name,
                            english = english,
                            onEdit = { onEditExpense(expense) },
                            onDelete = { pendingDeleteExpense = expense }
                        )
                    }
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

    pendingDeleteExpense?.let { target ->
        ConfirmDeleteRecordDialog(
            english = english,
            title = tr(english, "Удалить расход?", "Delete expense?"),
            message = tr(
                english,
                "Удалить «${target.title}» (${AppStrings.formatRubExact(target.amount, false)})?",
                "Remove \"${target.title}\" (${AppStrings.formatRubExact(target.amount, true)})?"
            ),
            confirmTag = "confirm_delete_expense_button",
            onDismiss = { pendingDeleteExpense = null },
            onConfirm = {
                onDeleteExpense(target)
                pendingDeleteExpense = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExpenseRowCard(
    expense: Expense,
    tripName: String?,
    english: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    JournalCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("expense_card_${expense.id}"),
        contentPadding = PaddingValues(16.dp),
        onClick = onEdit
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
            ) {
                Box(
                    modifier = Modifier.size(36.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AccountBalanceWallet,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = expense.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Luggage,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = tripName ?: tr(
                            english,
                            "Без привязки к поездке",
                            "Unassigned"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Text(
                text = AppStrings.formatRubExact(expense.amount, english),
                style = MaterialTheme.typography.titleMedium.tabular(),
                color = MaterialTheme.colorScheme.primary
            )
        }
        Spacer(Modifier.height(10.dp))
        HairlineDivider()
        Spacer(Modifier.height(4.dp))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            TextButton(
                onClick = onEdit,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("expense_edit_${expense.id}")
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
                onClick = onDelete,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("expense_delete_${expense.id}")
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
}
