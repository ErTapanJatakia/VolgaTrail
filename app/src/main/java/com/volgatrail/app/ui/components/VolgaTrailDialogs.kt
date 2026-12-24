package com.volgatrail.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.volgatrail.app.Expense
import com.volgatrail.app.ExpenseDraft
import com.volgatrail.app.PackingItem
import com.volgatrail.app.Trip
import com.volgatrail.app.TripDraft
import com.volgatrail.app.ui.localization.AppStrings.tr

@Composable
fun TripEditorDialog(
    english: Boolean,
    initial: Trip?,
    initialDestination: String?,
    onDismiss: () -> Unit,
    onSave: (TripDraft) -> Unit
) {
    var name by remember(initial?.id) { mutableStateOf(initial?.name.orEmpty()) }
    var destination by remember(initial?.id, initialDestination) {
        mutableStateOf(initial?.destination ?: initialDestination.orEmpty())
    }
    var start by remember(initial?.id) { mutableStateOf(initial?.startDate.orEmpty()) }
    var end by remember(initial?.id) { mutableStateOf(initial?.endDate.orEmpty()) }
    var notes by remember(initial?.id) { mutableStateOf(initial?.notes.orEmpty()) }
    var stopsText by remember(initial?.id) {
        mutableStateOf(initial?.itineraryStops?.joinToString("\n").orEmpty())
    }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .padding(horizontal = 24.dp, vertical = 16.dp)
            .widthIn(max = 560.dp)
            .fillMaxWidth()
            .imePadding(),
        title = {
            Text(
                text = if (initial == null) {
                    tr(english, "Новая поездка", "New trip")
                } else {
                    tr(english, "Изменить поездку", "Edit trip")
                },
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; error = null },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("trip_name_input"),
                    label = { Text(tr(english, "Название", "Trip name")) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                )
                OutlinedTextField(
                    value = destination,
                    onValueChange = { destination = it; error = null },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("trip_destination_input"),
                    label = { Text(tr(english, "Город или регион", "City or region")) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                )
                OutlinedTextField(
                    value = start,
                    onValueChange = { start = it; error = null },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("trip_start_date_input"),
                    label = { Text(tr(english, "Начало (ГГГГ-ММ-ДД)", "Start date (YYYY-MM-DD)")) },
                    placeholder = { Text("2027-06-01") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                )
                OutlinedTextField(
                    value = end,
                    onValueChange = { end = it; error = null },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("trip_end_date_input"),
                    label = { Text(tr(english, "Окончание (ГГГГ-ММ-ДД)", "End date (YYYY-MM-DD)")) },
                    placeholder = { Text("2027-06-05") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("trip_notes_input"),
                    label = { Text(tr(english, "Заметки", "Notes")) },
                    minLines = 2,
                    maxLines = 4
                )
                OutlinedTextField(
                    value = stopsText,
                    onValueChange = { stopsText = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("trip_stops_input"),
                    label = {
                        Text(
                            tr(
                                english,
                                "Остановки (по одной на строку)",
                                "Itinerary stops (one per line)"
                            )
                        )
                    },
                    minLines = 2,
                    maxLines = 5
                )
                error?.let { message ->
                    Text(
                        text = message,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val stops = stopsText.lines().map { it.trim() }.filter { it.isNotEmpty() }
                    val draft = TripDraft(name, destination, start, end, notes, stops)
                    val validation = draft.validationError()
                    error = when {
                        validation == null -> null
                        name.isBlank() || destination.isBlank() -> tr(
                            english,
                            "Укажите название поездки и место назначения",
                            "Trip name and destination are required"
                        )
                        start.isNotBlank() && validation.contains("start date", ignoreCase = true) -> tr(
                            english,
                            "Укажите корректную дату начала (ГГГГ-ММ-ДД)",
                            "Enter a valid start date (YYYY-MM-DD)"
                        )
                        end.isNotBlank() && validation.contains("end date", ignoreCase = true) -> tr(
                            english,
                            "Укажите корректную дату окончания (ГГГГ-ММ-ДД)",
                            "Enter a valid end date (YYYY-MM-DD)"
                        )
                        else -> tr(
                            english,
                            "Дата окончания не может быть раньше даты начала",
                            "End date must not be before start date"
                        )
                    }
                    if (error == null) onSave(draft)
                },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("trip_save_button")
            ) {
                Text(tr(english, "Сохранить", "Save"))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("trip_cancel_button")
            ) {
                Text(tr(english, "Отмена", "Cancel"))
            }
        }
    )
}

@Composable
fun ExpenseEditorDialog(
    english: Boolean,
    trips: List<Trip>,
    initial: Expense?,
    preselectedTripId: Long?,
    onDismiss: () -> Unit,
    onSave: (ExpenseDraft) -> Unit
) {
    var title by remember(initial?.id) { mutableStateOf(initial?.title.orEmpty()) }
    var amount by remember(initial?.id) {
        mutableStateOf(initial?.amount?.toString().orEmpty())
    }
    var selectedTripId by remember(initial?.id, preselectedTripId) {
        mutableStateOf(initial?.tripId ?: preselectedTripId)
    }
    var tripMenuExpanded by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .padding(horizontal = 24.dp, vertical = 16.dp)
            .widthIn(max = 560.dp)
            .fillMaxWidth()
            .imePadding(),
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initial == null) {
                    tr(english, "Новый расход", "New expense")
                } else {
                    tr(english, "Изменить расход", "Edit expense")
                },
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; error = null },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("expense_title_input"),
                    label = { Text(tr(english, "Описание", "Description")) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                )
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it; error = null },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("expense_amount_input"),
                    label = { Text(tr(english, "Сумма в рублях (₽)", "Amount in RUB (₽)")) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Done
                    )
                )
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { tripMenuExpanded = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("expense_trip_selector")
                    ) {
                        val selected = trips.firstOrNull { it.id == selectedTripId }
                        Text(
                            text = selected?.name ?: tr(
                                english,
                                "Без привязки к поездке",
                                "No linked trip"
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.Outlined.ArrowDropDown,
                            contentDescription = null
                        )
                    }
                    DropdownMenu(
                        expanded = tripMenuExpanded,
                        onDismissRequest = { tripMenuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(tr(english, "Без привязки", "No linked trip")) },
                            onClick = {
                                selectedTripId = null
                                tripMenuExpanded = false
                            }
                        )
                        trips.forEach { trip ->
                            DropdownMenuItem(
                                text = { Text(trip.name) },
                                onClick = {
                                    selectedTripId = trip.id
                                    tripMenuExpanded = false
                                }
                            )
                        }
                    }
                }
                error?.let { message ->
                    Text(
                        text = message,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val normalizedAmount = amount.trim().replace(',', '.')
                    val parsed = normalizedAmount.toDoubleOrNull()
                    if (title.isBlank()) {
                        error = tr(english, "Укажите описание расхода", "Enter an expense description")
                        return@Button
                    }
                    if (parsed == null || !parsed.isFinite() || parsed <= 0.0) {
                        error = tr(
                            english,
                            "Введите положительную сумму (например, 1250.50)",
                            "Enter a valid positive amount (e.g. 1250.50)"
                        )
                        return@Button
                    }
                    val draft = ExpenseDraft(title.trim(), parsed, selectedTripId)
                    error = if (draft.validationError() != null) {
                        tr(
                            english,
                            "Укажите описание и положительную сумму",
                            "Enter a description and a positive amount"
                        )
                    } else {
                        null
                    }
                    if (error == null) onSave(draft)
                },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("expense_save_button")
            ) {
                Text(tr(english, "Сохранить", "Save"))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("expense_cancel_button")
            ) {
                Text(tr(english, "Отмена", "Cancel"))
            }
        }
    )
}

@Composable
fun PackingItemDialog(
    english: Boolean,
    initial: PackingItem? = null,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var label by remember(initial?.id) { mutableStateOf(initial?.label.orEmpty()) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .padding(horizontal = 24.dp, vertical = 16.dp)
            .widthIn(max = 560.dp)
            .fillMaxWidth()
            .imePadding(),
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initial == null) {
                    tr(english, "Новый пункт", "New packing item")
                } else {
                    tr(english, "Изменить пункт", "Edit packing item")
                },
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it; error = null },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("packing_label_input"),
                    label = { Text(tr(english, "Название вещи", "Item name")) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done)
                )
                error?.let { message ->
                    Text(
                        text = message,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (label.isBlank()) {
                        error = tr(english, "Укажите название вещи", "Enter an item name")
                    } else {
                        onSave(label.trim())
                    }
                },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("packing_save_button")
            ) {
                Text(if (initial == null) tr(english, "Добавить", "Add") else tr(english, "Сохранить", "Save"))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("packing_cancel_button")
            ) {
                Text(tr(english, "Отмена", "Cancel"))
            }
        }
    )
}

@Composable
fun ConfirmDeleteRecordDialog(
    english: Boolean,
    title: String,
    message: String,
    confirmTag: String = "confirm_delete_record_button",
    confirmLabel: String? = null,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .padding(horizontal = 24.dp, vertical = 16.dp)
            .widthIn(max = 560.dp)
            .fillMaxWidth(),
        onDismissRequest = onDismiss,
        title = {
            Text(text = title, style = MaterialTheme.typography.headlineSmall)
        },
        text = {
            Text(text = message, style = MaterialTheme.typography.bodyMedium)
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag(confirmTag)
            ) {
                Text(confirmLabel ?: tr(english, "Удалить", "Delete"))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("cancel_delete_record_button")
            ) {
                Text(tr(english, "Отмена", "Cancel"))
            }
        }
    )
}

@Composable
fun ConfirmDeleteTripDialog(
    english: Boolean,
    trip: Trip,
    linkedExpensesCount: Int,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val body = if (linkedExpensesCount > 0) {
        tr(
            english,
            "Поездка «${trip.name}» будет удалена. Связанные расходы ($linkedExpensesCount) сохранятся без привязки к поездке.",
            "\"${trip.name}\" will be deleted. Its linked expenses ($linkedExpensesCount) will be kept without a trip."
        )
    } else {
        tr(
            english,
            "Поездка «${trip.name}» будет удалена с этого устройства.",
            "\"${trip.name}\" will be deleted from this device."
        )
    }
    AlertDialog(
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .padding(horizontal = 24.dp, vertical = 16.dp)
            .widthIn(max = 560.dp)
            .fillMaxWidth(),
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = tr(english, "Удалить поездку?", "Delete trip?"),
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Text(text = body, style = MaterialTheme.typography.bodyMedium)
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("confirm_delete_trip_button")
            ) {
                Text(tr(english, "Удалить", "Delete"))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("cancel_delete_trip_button")
            ) {
                Text(tr(english, "Отмена", "Cancel"))
            }
        }
    )
}
