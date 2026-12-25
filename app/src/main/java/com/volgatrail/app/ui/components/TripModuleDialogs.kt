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
import com.volgatrail.app.Accommodation
import com.volgatrail.app.EmergencyContact
import com.volgatrail.app.ItineraryEvent
import com.volgatrail.app.TravelDocument
import com.volgatrail.app.TravelSegment
import com.volgatrail.app.TravelSegmentType
import com.volgatrail.app.TripBudget
import com.volgatrail.app.ui.localization.AppStrings.tr
import com.volgatrail.app.ui.state.calculateStayNights

@Composable
fun ItineraryEventDialog(
    english: Boolean,
    tripId: Long,
    defaultDate: String,
    initial: ItineraryEvent?,
    onDismiss: () -> Unit,
    onSave: (ItineraryEvent) -> String?
) {
    var title by remember(initial?.id) { mutableStateOf(initial?.title.orEmpty()) }
    var date by remember(initial?.id) { mutableStateOf(initial?.date ?: defaultDate) }
    var startTime by remember(initial?.id) { mutableStateOf(initial?.startTime.orEmpty()) }
    var endTime by remember(initial?.id) { mutableStateOf(initial?.endTime.orEmpty()) }
    var location by remember(initial?.id) { mutableStateOf(initial?.location.orEmpty()) }
    var notes by remember(initial?.id) { mutableStateOf(initial?.notes.orEmpty()) }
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
                text = if (initial == null) tr(english, "Новое событие", "New event")
                else tr(english, "Изменить событие", "Edit event"),
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; error = null },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("event_title_input"),
                    label = { Text(tr(english, "Название *", "Title *")) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                )
                OutlinedTextField(
                    value = date,
                    onValueChange = { date = it; error = null },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("event_date_input"),
                    label = { Text(tr(english, "Дата * (ГГГГ-ММ-ДД)", "Date * (YYYY-MM-DD)")) },
                    placeholder = { Text("2027-06-01") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                )
                OutlinedTextField(
                    value = startTime,
                    onValueChange = { startTime = it; error = null },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("event_start_input"),
                    label = { Text(tr(english, "Начало (ЧЧ:ММ)", "Start time (HH:mm)")) },
                    placeholder = { Text("10:00") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                )
                OutlinedTextField(
                    value = endTime,
                    onValueChange = { endTime = it; error = null },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("event_end_input"),
                    label = { Text(tr(english, "Конец (ЧЧ:ММ)", "End time (HH:mm)")) },
                    placeholder = { Text("12:00") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                )
                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("event_location_input"),
                    label = { Text(tr(english, "Место", "Location")) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("event_notes_input"),
                    label = { Text(tr(english, "Заметки", "Notes")) },
                    minLines = 2
                )
                error?.let {
                    Text(
                        text = it,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val event = ItineraryEvent(
                        id = initial?.id ?: 0L,
                        tripId = tripId,
                        title = title.trim(),
                        date = date.trim(),
                        startTime = startTime.trim(),
                        endTime = endTime.trim(),
                        location = location.trim(),
                        notes = notes.trim(),
                        position = initial?.position ?: 0
                    )
                    error = localizeModuleError(onSave(event), english)
                },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("event_save_button")
            ) { Text(tr(english, "Сохранить", "Save")) }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text(tr(english, "Отмена", "Cancel")) }
        }
    )
}

@Composable
fun TravelSegmentDialog(
    english: Boolean,
    tripId: Long,
    initial: TravelSegment?,
    onDismiss: () -> Unit,
    onSave: (TravelSegment) -> String?
) {
    var type by remember(initial?.id) { mutableStateOf(initial?.type ?: TravelSegmentType.TRAIN) }
    var typeMenuOpen by remember { mutableStateOf(false) }
    var provider by remember(initial?.id) { mutableStateOf(initial?.provider.orEmpty()) }
    var origin by remember(initial?.id) { mutableStateOf(initial?.origin.orEmpty()) }
    var destination by remember(initial?.id) { mutableStateOf(initial?.destination.orEmpty()) }
    var departureAt by remember(initial?.id) { mutableStateOf(initial?.departureAt.orEmpty()) }
    var arrivalAt by remember(initial?.id) { mutableStateOf(initial?.arrivalAt.orEmpty()) }
    var bookingRef by remember(initial?.id) { mutableStateOf(initial?.bookingRef.orEmpty()) }
    var notes by remember(initial?.id) { mutableStateOf(initial?.notes.orEmpty()) }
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
                text = if (initial == null) tr(english, "Новый переезд", "New travel segment")
                else tr(english, "Изменить переезд", "Edit travel segment"),
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { typeMenuOpen = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("segment_type_selector")
                    ) {
                        Text(type.label(english), modifier = Modifier.weight(1f))
                        Icon(Icons.Outlined.ArrowDropDown, contentDescription = null)
                    }
                    DropdownMenu(expanded = typeMenuOpen, onDismissRequest = { typeMenuOpen = false }) {
                        TravelSegmentType.entries.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option.label(english)) },
                                onClick = { type = option; typeMenuOpen = false }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = origin,
                    onValueChange = { origin = it; error = null },
                    modifier = Modifier.fillMaxWidth().testTag("segment_origin_input"),
                    label = { Text(tr(english, "Откуда *", "Origin *")) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                )
                OutlinedTextField(
                    value = destination,
                    onValueChange = { destination = it; error = null },
                    modifier = Modifier.fillMaxWidth().testTag("segment_destination_input"),
                    label = { Text(tr(english, "Куда *", "Destination *")) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                )
                OutlinedTextField(
                    value = provider,
                    onValueChange = { provider = it },
                    modifier = Modifier.fillMaxWidth().testTag("segment_provider_input"),
                    label = { Text(tr(english, "Перевозчик", "Provider")) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                )
                OutlinedTextField(
                    value = departureAt,
                    onValueChange = { departureAt = it; error = null },
                    modifier = Modifier.fillMaxWidth().testTag("segment_departure_input"),
                    label = {
                        Text(tr(english, "Отправление (ГГГГ-ММ-ДДTЧЧ:ММ)", "Departure (YYYY-MM-DDTHH:mm)"))
                    },
                    placeholder = { Text("2027-06-01T08:30") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                )
                OutlinedTextField(
                    value = arrivalAt,
                    onValueChange = { arrivalAt = it; error = null },
                    modifier = Modifier.fillMaxWidth().testTag("segment_arrival_input"),
                    label = {
                        Text(tr(english, "Прибытие (ГГГГ-ММ-ДДTЧЧ:ММ)", "Arrival (YYYY-MM-DDTHH:mm)"))
                    },
                    placeholder = { Text("2027-06-01T12:15") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                )
                OutlinedTextField(
                    value = bookingRef,
                    onValueChange = { bookingRef = it },
                    modifier = Modifier.fillMaxWidth().testTag("segment_booking_input"),
                    label = { Text(tr(english, "Номер брони", "Booking ref")) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    modifier = Modifier.fillMaxWidth().testTag("segment_notes_input"),
                    label = { Text(tr(english, "Заметки", "Notes")) },
                    minLines = 2
                )
                error?.let {
                    Text(
                        text = it,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val seg = TravelSegment(
                        id = initial?.id ?: 0L,
                        tripId = tripId,
                        type = type,
                        provider = provider.trim(),
                        origin = origin.trim(),
                        destination = destination.trim(),
                        departureAt = departureAt.trim(),
                        arrivalAt = arrivalAt.trim(),
                        bookingRef = bookingRef.trim(),
                        notes = notes.trim(),
                        position = initial?.position ?: 0
                    )
                    error = localizeModuleError(onSave(seg), english)
                },
                modifier = Modifier.heightIn(min = 48.dp).testTag("segment_save_button")
            ) { Text(tr(english, "Сохранить", "Save")) }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text(tr(english, "Отмена", "Cancel")) }
        }
    )
}

@Composable
fun AccommodationDialog(
    english: Boolean,
    tripId: Long,
    initial: Accommodation?,
    onDismiss: () -> Unit,
    onSave: (Accommodation) -> String?
) {
    var name by remember(initial?.id) { mutableStateOf(initial?.name.orEmpty()) }
    var address by remember(initial?.id) { mutableStateOf(initial?.address.orEmpty()) }
    var checkIn by remember(initial?.id) { mutableStateOf(initial?.checkInDate.orEmpty()) }
    var checkOut by remember(initial?.id) { mutableStateOf(initial?.checkOutDate.orEmpty()) }
    var confirmation by remember(initial?.id) { mutableStateOf(initial?.confirmationCode.orEmpty()) }
    var phone by remember(initial?.id) { mutableStateOf(initial?.phone.orEmpty()) }
    var notes by remember(initial?.id) { mutableStateOf(initial?.notes.orEmpty()) }
    var error by remember { mutableStateOf<String?>(null) }

    val previewNights = remember(checkIn, checkOut) {
        calculateStayNights(checkIn.trim(), checkOut.trim())
    }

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
                text = if (initial == null) tr(english, "Новое проживание", "New accommodation")
                else tr(english, "Изменить проживание", "Edit accommodation"),
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; error = null },
                    modifier = Modifier.fillMaxWidth().testTag("stay_name_input"),
                    label = { Text(tr(english, "Название *", "Name *")) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    modifier = Modifier.fillMaxWidth().testTag("stay_address_input"),
                    label = { Text(tr(english, "Адрес", "Address")) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                )
                OutlinedTextField(
                    value = checkIn,
                    onValueChange = { checkIn = it; error = null },
                    modifier = Modifier.fillMaxWidth().testTag("stay_checkin_input"),
                    label = { Text(tr(english, "Заезд (ГГГГ-ММ-ДД)", "Check-in (YYYY-MM-DD)")) },
                    placeholder = { Text("2027-06-01") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                )
                OutlinedTextField(
                    value = checkOut,
                    onValueChange = { checkOut = it; error = null },
                    modifier = Modifier.fillMaxWidth().testTag("stay_checkout_input"),
                    label = { Text(tr(english, "Выезд (ГГГГ-ММ-ДД)", "Check-out (YYYY-MM-DD)")) },
                    placeholder = { Text("2027-06-04") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    supportingText = previewNights?.let { nights ->
                        {
                            Text(
                                tr(
                                    english,
                                    "Длительность: $nights ноч.",
                                    "Stay length: $nights night${if (nights == 1) "" else "s"}"
                                )
                            )
                        }
                    }
                )
                OutlinedTextField(
                    value = confirmation,
                    onValueChange = { confirmation = it },
                    modifier = Modifier.fillMaxWidth().testTag("stay_confirmation_input"),
                    label = { Text(tr(english, "Код брони", "Confirmation code")) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it; error = null },
                    modifier = Modifier.fillMaxWidth().testTag("stay_phone_input"),
                    label = { Text(tr(english, "Телефон", "Phone")) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Phone,
                        imeAction = ImeAction.Next
                    )
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    modifier = Modifier.fillMaxWidth().testTag("stay_notes_input"),
                    label = { Text(tr(english, "Заметки", "Notes")) },
                    minLines = 2
                )
                error?.let {
                    Text(
                        text = it,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val stay = Accommodation(
                        id = initial?.id ?: 0L,
                        tripId = tripId,
                        name = name.trim(),
                        address = address.trim(),
                        checkInDate = checkIn.trim(),
                        checkOutDate = checkOut.trim(),
                        confirmationCode = confirmation.trim(),
                        phone = phone.trim(),
                        notes = notes.trim()
                    )
                    error = localizeModuleError(onSave(stay), english)
                },
                modifier = Modifier.heightIn(min = 48.dp).testTag("stay_save_button")
            ) { Text(tr(english, "Сохранить", "Save")) }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text(tr(english, "Отмена", "Cancel")) }
        }
    )
}

@Composable
fun DocumentDialog(
    english: Boolean,
    tripId: Long,
    initial: TravelDocument?,
    onDismiss: () -> Unit,
    onSave: (TravelDocument) -> String?
) {
    var title by remember(initial?.id) { mutableStateOf(initial?.title.orEmpty()) }
    var docType by remember(initial?.id) { mutableStateOf(initial?.documentType.orEmpty()) }
    var issuer by remember(initial?.id) { mutableStateOf(initial?.issuer.orEmpty()) }
    var expiry by remember(initial?.id) { mutableStateOf(initial?.expiryDate.orEmpty()) }
    var notes by remember(initial?.id) { mutableStateOf(initial?.notes.orEmpty()) }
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
                text = if (initial == null) tr(english, "Новый документ", "New document")
                else tr(english, "Изменить документ", "Edit document"),
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = tr(
                        english,
                        "Сохраняются только текстовые реквизиты и заметки. Файлы и сканы не прикрепляются.",
                        "Only text metadata and notes are stored locally. Files or scans are not attached."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; error = null },
                    modifier = Modifier.fillMaxWidth().testTag("doc_title_input"),
                    label = { Text(tr(english, "Название *", "Title *")) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                )
                OutlinedTextField(
                    value = docType,
                    onValueChange = { docType = it },
                    modifier = Modifier.fillMaxWidth().testTag("doc_type_input"),
                    label = { Text(tr(english, "Тип (билет, полис...)", "Type (ticket, pass...)")) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                )
                OutlinedTextField(
                    value = issuer,
                    onValueChange = { issuer = it },
                    modifier = Modifier.fillMaxWidth().testTag("doc_issuer_input"),
                    label = { Text(tr(english, "Кем выдан", "Issuer")) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                )
                OutlinedTextField(
                    value = expiry,
                    onValueChange = { expiry = it; error = null },
                    modifier = Modifier.fillMaxWidth().testTag("doc_expiry_input"),
                    label = { Text(tr(english, "Срок действия (ГГГГ-ММ-ДД)", "Expiry date (YYYY-MM-DD)")) },
                    placeholder = { Text("2028-12-31") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    modifier = Modifier.fillMaxWidth().testTag("doc_notes_input"),
                    label = { Text(tr(english, "Заметки", "Notes")) },
                    minLines = 2
                )
                error?.let {
                    Text(
                        text = it,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val doc = TravelDocument(
                        id = initial?.id ?: 0L,
                        tripId = tripId,
                        title = title.trim(),
                        documentType = docType.trim(),
                        issuer = issuer.trim(),
                        expiryDate = expiry.trim(),
                        notes = notes.trim()
                    )
                    error = localizeModuleError(onSave(doc), english)
                },
                modifier = Modifier.heightIn(min = 48.dp).testTag("doc_save_button")
            ) { Text(tr(english, "Сохранить", "Save")) }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text(tr(english, "Отмена", "Cancel")) }
        }
    )
}

@Composable
fun EmergencyContactDialog(
    english: Boolean,
    tripId: Long,
    initial: EmergencyContact?,
    onDismiss: () -> Unit,
    onSave: (EmergencyContact) -> String?
) {
    var name by remember(initial?.id) { mutableStateOf(initial?.name.orEmpty()) }
    var relationship by remember(initial?.id) { mutableStateOf(initial?.relationship.orEmpty()) }
    var phone by remember(initial?.id) { mutableStateOf(initial?.phone.orEmpty()) }
    var notes by remember(initial?.id) { mutableStateOf(initial?.notes.orEmpty()) }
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
                text = if (initial == null) tr(english, "Новый контакт", "New contact")
                else tr(english, "Изменить контакт", "Edit contact"),
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; error = null },
                    modifier = Modifier.fillMaxWidth().testTag("contact_name_input"),
                    label = { Text(tr(english, "Имя *", "Name *")) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it; error = null },
                    modifier = Modifier.fillMaxWidth().testTag("contact_phone_input"),
                    label = { Text(tr(english, "Телефон *", "Phone *")) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Phone,
                        imeAction = ImeAction.Next
                    )
                )
                OutlinedTextField(
                    value = relationship,
                    onValueChange = { relationship = it },
                    modifier = Modifier.fillMaxWidth().testTag("contact_relationship_input"),
                    label = { Text(tr(english, "Кто это (гид, хозяин...)", "Relationship")) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    modifier = Modifier.fillMaxWidth().testTag("contact_notes_input"),
                    label = { Text(tr(english, "Заметки", "Notes")) },
                    minLines = 2
                )
                error?.let {
                    Text(
                        text = it,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val contact = EmergencyContact(
                        id = initial?.id ?: 0L,
                        tripId = tripId,
                        name = name.trim(),
                        relationship = relationship.trim(),
                        phone = phone.trim(),
                        notes = notes.trim()
                    )
                    error = localizeModuleError(onSave(contact), english)
                },
                modifier = Modifier.heightIn(min = 48.dp).testTag("contact_save_button")
            ) { Text(tr(english, "Сохранить", "Save")) }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text(tr(english, "Отмена", "Cancel")) }
        }
    )
}

@Composable
fun BudgetDialog(
    english: Boolean,
    initial: TripBudget?,
    onDismiss: () -> Unit,
    onSave: (currencyCode: String, plannedAmount: Double) -> String?
) {
    var currency by remember(initial?.id) { mutableStateOf(initial?.currencyCode ?: "RUB") }
    var amount by remember(initial?.id) { mutableStateOf(initial?.plannedAmount?.toString().orEmpty()) }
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
                text = if (initial == null) tr(english, "Задать бюджет", "Set budget")
                else tr(english, "Изменить бюджет", "Edit budget"),
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = tr(
                        english,
                        "Автоматической конвертации валют нет. Расходы в приложении учитываются в RUB.",
                        "No live currency conversion is performed. Recorded expenses are tracked in RUB."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = currency,
                    onValueChange = { currency = it.uppercase(); error = null },
                    modifier = Modifier.fillMaxWidth().testTag("budget_currency_input"),
                    label = { Text(tr(english, "Валюта (ISO 4217)", "Currency (ISO 4217)")) },
                    placeholder = { Text("RUB") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                )
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it; error = null },
                    modifier = Modifier.fillMaxWidth().testTag("budget_amount_input"),
                    label = { Text(tr(english, "Плановая сумма", "Planned amount")) },
                    placeholder = { Text("50000") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Done
                    )
                )
                error?.let {
                    Text(
                        text = it,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val code = currency.trim().uppercase()
                    val parsed = amount.trim().replace(',', '.').toDoubleOrNull()
                    if (parsed == null || !parsed.isFinite() || parsed <= 0.0) {
                        error = tr(
                            english,
                            "Введите положительную сумму бюджета",
                            "Enter a valid positive budget amount"
                        )
                        return@Button
                    }
                    error = localizeModuleError(onSave(code, parsed), english)
                },
                modifier = Modifier.heightIn(min = 48.dp).testTag("budget_save_button")
            ) { Text(tr(english, "Сохранить", "Save")) }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text(tr(english, "Отмена", "Cancel")) }
        }
    )
}

private fun localizeModuleError(raw: String?, english: Boolean): String? {
    if (raw == null) return null
    if (english) return raw
    return when {
        raw.contains("Event title is required", ignoreCase = true) ->
            "Укажите название события"
        raw.contains("Event date must use", ignoreCase = true) ->
            "Укажите дату в формате ГГГГ-ММ-ДД"
        raw.contains("Start time must use", ignoreCase = true) ->
            "Время начала должно быть в формате ЧЧ:ММ"
        raw.contains("End time must use", ignoreCase = true) ->
            "Время окончания должно быть в формате ЧЧ:ММ"
        raw.contains("End time must not be before start time", ignoreCase = true) ->
            "Время окончания не может быть раньше начала"
        raw.contains("Origin and destination are required", ignoreCase = true) ->
            "Укажите пункт отправления и назначения"
        raw.contains("Departure time must use", ignoreCase = true) ->
            "Время отправления: ГГГГ-ММ-ДДTЧЧ:ММ"
        raw.contains("Arrival time must use", ignoreCase = true) ->
            "Время прибытия: ГГГГ-ММ-ДДTЧЧ:ММ"
        raw.contains("Arrival time must not be before departure time", ignoreCase = true) ->
            "Время прибытия не может быть раньше отправления"
        raw.contains("Accommodation name is required", ignoreCase = true) ->
            "Укажите название проживания"
        raw.contains("Check-in date must use", ignoreCase = true) ->
            "Дата заезда должна быть в формате ГГГГ-ММ-ДД"
        raw.contains("Check-out date must use", ignoreCase = true) ->
            "Дата выезда должна быть в формате ГГГГ-ММ-ДД"
        raw.contains("Check-out date must not be before check-in date", ignoreCase = true) ->
            "Дата выезда не может быть раньше даты заезда"
        raw.contains("Phone number must not exceed", ignoreCase = true) ->
            "Номер телефона не должен превышать 40 символов"
        raw.contains("Document title is required", ignoreCase = true) ->
            "Укажите название документа"
        raw.contains("Expiry date must use", ignoreCase = true) ->
            "Срок действия должен быть в формате ГГГГ-ММ-ДД"
        raw.contains("Contact name and phone are required", ignoreCase = true) ->
            "Укажите имя и телефон контакта"
        raw.contains("Currency code must be", ignoreCase = true) ->
            "Укажите корректный трёхбуквенный код валюты ISO 4217 (например, RUB)"
        raw.contains("No trip selected", ignoreCase = true) ->
            "Поездка не выбрана"
        raw.contains("does not exist", ignoreCase = true) ->
            "Выбранная поездка не найдена"
        raw.contains("Planned budget must be positive", ignoreCase = true) ->
            "Плановая сумма бюджета должна быть положительным числом"
        else -> raw
    }
}
