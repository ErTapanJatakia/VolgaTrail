package com.volgatrail.app.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ContactPhone
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.DirectionsTransit
import androidx.compose.material.icons.outlined.EventNote
import androidx.compose.material.icons.outlined.Hotel
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.volgatrail.app.Accommodation
import com.volgatrail.app.EmergencyContact
import com.volgatrail.app.ItineraryEvent
import com.volgatrail.app.TravelDocument
import com.volgatrail.app.TravelSegment
import com.volgatrail.app.expensesForTrip
import com.volgatrail.app.ui.components.AccommodationCard
import com.volgatrail.app.ui.components.AccommodationDialog
import com.volgatrail.app.ui.components.BudgetDialog
import com.volgatrail.app.ui.components.ConfirmDeleteRecordDialog
import com.volgatrail.app.ui.components.DocumentDialog
import com.volgatrail.app.ui.components.EmergencyContactCard
import com.volgatrail.app.ui.components.EmergencyContactDialog
import com.volgatrail.app.ui.components.EmptyStateCard
import com.volgatrail.app.ui.components.HairlineDivider
import com.volgatrail.app.ui.components.ItineraryEventDialog
import com.volgatrail.app.ui.components.ItineraryTimelineRow
import com.volgatrail.app.ui.components.JournalCard
import com.volgatrail.app.ui.components.MetaPill
import com.volgatrail.app.ui.components.OfflineFooterNote
import com.volgatrail.app.ui.components.SectionHeader
import com.volgatrail.app.ui.components.TravelDocumentCard
import com.volgatrail.app.ui.components.TravelSegmentCard
import com.volgatrail.app.ui.components.TravelSegmentDialog
import com.volgatrail.app.ui.components.WorkspaceNoticeBanner
import com.volgatrail.app.ui.components.tabular
import com.volgatrail.app.ui.localization.AppStrings
import com.volgatrail.app.ui.localization.AppStrings.tr
import com.volgatrail.app.ui.state.TripModuleType
import com.volgatrail.app.ui.state.VolgaTrailUiState
import com.volgatrail.app.ui.state.computeBudgetSnapshot
import com.volgatrail.app.ui.state.formatTripCalendarIcs
import com.volgatrail.app.ui.state.sortAccommodationsChronologically
import com.volgatrail.app.ui.state.sortAndGroupItineraryByDate
import com.volgatrail.app.ui.state.sortContactsByName
import com.volgatrail.app.ui.state.sortTravelSegmentsChronologically
import com.volgatrail.app.ui.state.sumExpensesExact

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TripModuleScreen(
    state: VolgaTrailUiState,
    onSaveEvent: (ItineraryEvent) -> String?,
    onDeleteEvent: (Long) -> Unit,
    onSaveSegment: (TravelSegment) -> String?,
    onDeleteSegment: (Long) -> Unit,
    onSaveAccommodation: (Accommodation) -> String?,
    onDeleteAccommodation: (Long) -> Unit,
    onSaveDocument: (TravelDocument) -> String?,
    onDeleteDocument: (Long) -> Unit,
    onSaveContact: (EmergencyContact) -> String?,
    onDeleteContact: (Long) -> Unit,
    onSaveBudget: (String, Double) -> String?,
    onClearBudget: () -> Unit,
    onOpenExpenses: (Long) -> Unit,
    onAddExpense: (Long) -> Unit,
    onNotifyCopied: (String) -> Unit,
    onDialPhone: (String) -> Unit,
    onExportCalendar: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val english = state.english
    val trip = state.selectedTrip
    val detail = state.tripDetail?.takeIf { it.tripId == trip?.id }
    val module = state.selectedTripModule
    val clipboard = LocalClipboardManager.current

    if (trip == null || detail == null || module == null) {
        Column(modifier = modifier.fillMaxWidth().padding(16.dp)) {
            EmptyStateCard(
                icon = Icons.Outlined.EventNote,
                title = tr(english, "Раздел недоступен", "Module unavailable"),
                description = tr(english, "Вернитесь к карточке поездки.", "Return to the trip overview."),
                actionLabel = tr(english, "Назад", "Back"),
                onAction = onBack
            )
        }
        return
    }

    var editingEvent by remember { mutableStateOf<ItineraryEvent?>(null) }
    var showEventDialog by remember { mutableStateOf(false) }
    var pendingDeleteEvent by remember { mutableStateOf<ItineraryEvent?>(null) }

    var editingSegment by remember { mutableStateOf<TravelSegment?>(null) }
    var showSegmentDialog by remember { mutableStateOf(false) }
    var pendingDeleteSegment by remember { mutableStateOf<TravelSegment?>(null) }

    var editingStay by remember { mutableStateOf<Accommodation?>(null) }
    var showStayDialog by remember { mutableStateOf(false) }
    var pendingDeleteStay by remember { mutableStateOf<Accommodation?>(null) }

    var editingDoc by remember { mutableStateOf<TravelDocument?>(null) }
    var showDocDialog by remember { mutableStateOf(false) }
    var pendingDeleteDoc by remember { mutableStateOf<TravelDocument?>(null) }

    var editingContact by remember { mutableStateOf<EmergencyContact?>(null) }
    var showContactDialog by remember { mutableStateOf(false) }
    var pendingDeleteContact by remember { mutableStateOf<EmergencyContact?>(null) }

    var showBudgetDialog by remember { mutableStateOf(false) }
    var pendingClearBudget by remember { mutableStateOf(false) }

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 760.dp)
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (module != TripModuleType.BUDGET) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = trip.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .align(Alignment.CenterVertically)
                            .padding(end = 8.dp)
                    )
                    if (module == TripModuleType.ITINERARY && detail.events.isNotEmpty()) {
                        OutlinedButton(
                            onClick = {
                                onExportCalendar(
                                    formatTripCalendarIcs(
                                        trip = trip,
                                        events = detail.events,
                                        english = english
                                    )
                                )
                            },
                            modifier = Modifier
                                .align(Alignment.CenterVertically)
                                .heightIn(min = 48.dp)
                                .testTag("itinerary_export_calendar_button")
                        ) {
                            Icon(Icons.Outlined.EventNote, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text(tr(english, "Календарь", "Calendar"))
                        }
                    }
                    Button(
                        onClick = {
                            when (module) {
                                TripModuleType.ITINERARY -> { editingEvent = null; showEventDialog = true }
                                TripModuleType.SEGMENTS -> { editingSegment = null; showSegmentDialog = true }
                                TripModuleType.ACCOMMODATIONS -> { editingStay = null; showStayDialog = true }
                                TripModuleType.DOCUMENTS -> { editingDoc = null; showDocDialog = true }
                                TripModuleType.CONTACTS -> { editingContact = null; showContactDialog = true }
                                TripModuleType.BUDGET -> Unit
                            }
                        },
                        modifier = Modifier
                            .align(Alignment.CenterVertically)
                            .heightIn(min = 48.dp)
                            .testTag("module_add_button")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text(tr(english, "Добавить", "Add"))
                    }
                }
            }

            when (module) {
                TripModuleType.ITINERARY -> {
                    val grouped = remember(detail.events) { sortAndGroupItineraryByDate(detail.events) }
                    if (grouped.isEmpty()) {
                        EmptyStateCard(
                            icon = Icons.Outlined.EventNote,
                            title = tr(english, "Событий пока нет", "No itinerary events yet"),
                            description = tr(
                                english,
                                "Добавьте экскурсии, встречи и планы по датам — они выстроятся в хронологическую ленту.",
                                "Add visits, reservations, and daily plans — they will appear as a chronological timeline."
                            ),
                            actionLabel = tr(english, "Добавить событие", "Add event"),
                            actionTestTag = "itinerary_empty_add_button",
                            onAction = { editingEvent = null; showEventDialog = true }
                        )
                    } else {
                        var scheduledDayIndex = 0
                        grouped.forEach { day ->
                            val dayBadge = if (day.date.isNotBlank()) {
                                scheduledDayIndex += 1
                                tr(english, "День $scheduledDayIndex", "Day $scheduledDayIndex")
                            } else {
                                null
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (dayBadge != null) {
                                    MetaPill(
                                        label = dayBadge,
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                                SectionHeader(
                                    title = day.date.ifBlank { tr(english, "Без даты", "Unscheduled") },
                                    subtitle = tr(
                                        english,
                                        "Событий: ${day.events.size}",
                                        "${day.events.size} event${if (day.events.size == 1) "" else "s"}"
                                    )
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                day.events.forEachIndexed { index, event ->
                                    ItineraryTimelineRow(
                                        event = event,
                                        isLastInDay = index == day.events.lastIndex,
                                        english = english,
                                        onEdit = { editingEvent = event; showEventDialog = true },
                                        onDelete = { pendingDeleteEvent = event }
                                    )
                                }
                            }
                        }
                    }
                }

                TripModuleType.SEGMENTS -> {
                    val ordered = remember(detail.segments) { sortTravelSegmentsChronologically(detail.segments) }
                    if (ordered.isEmpty()) {
                        EmptyStateCard(
                            icon = Icons.Outlined.DirectionsTransit,
                            title = tr(english, "Транспорт не добавлен", "No travel segments yet"),
                            description = tr(
                                english,
                                "Сохраните поезда, рейсы, автобусы и номера броней в хронологическом порядке.",
                                "Save trains, flights, buses, and booking codes in chronological order."
                            ),
                            actionLabel = tr(english, "Добавить переезд", "Add segment"),
                            actionTestTag = "segments_empty_add_button",
                            onAction = { editingSegment = null; showSegmentDialog = true }
                        )
                    } else {
                        ordered.forEach { seg ->
                            TravelSegmentCard(
                                segment = seg,
                                english = english,
                                onEdit = { editingSegment = seg; showSegmentDialog = true },
                                onDelete = { pendingDeleteSegment = seg }
                            )
                        }
                    }
                }

                TripModuleType.ACCOMMODATIONS -> {
                    val ordered = remember(detail.accommodations) {
                        sortAccommodationsChronologically(detail.accommodations)
                    }
                    if (ordered.isEmpty()) {
                        EmptyStateCard(
                            icon = Icons.Outlined.Hotel,
                            title = tr(english, "Проживание не указано", "No accommodation saved"),
                            description = tr(
                                english,
                                "Добавьте отели, адреса, даты заезда и выезда и код бронирования.",
                                "Add hotels, addresses, check-in/check-out dates, and confirmation codes."
                            ),
                            actionLabel = tr(english, "Добавить жильё", "Add stay"),
                            actionTestTag = "accommodations_empty_add_button",
                            onAction = { editingStay = null; showStayDialog = true }
                        )
                    } else {
                        ordered.forEach { stay ->
                            AccommodationCard(
                                stay = stay,
                                english = english,
                                onEdit = { editingStay = stay; showStayDialog = true },
                                onDelete = { pendingDeleteStay = stay }
                            )
                        }
                    }
                }

                TripModuleType.DOCUMENTS -> {
                    WorkspaceNoticeBanner(
                        text = tr(
                            english,
                            "Хранятся только метаданные и текстовые заметки на устройстве. Сканы и файлы не прикрепляются и не загружаются.",
                            "Only local metadata and text notes are stored here. Document files or scans are not attached or uploaded."
                        )
                    )
                    if (detail.documents.isEmpty()) {
                        EmptyStateCard(
                            icon = Icons.Outlined.Description,
                            title = tr(english, "Документы не добавлены", "No travel documents yet"),
                            description = tr(
                                english,
                                "Ведите учёт билетов, полисов, организаций и сроков действия.",
                                "Track ticket references, passes, issuers, and expiry dates."
                            ),
                            actionLabel = tr(english, "Добавить документ", "Add document"),
                            actionTestTag = "documents_empty_add_button",
                            onAction = { editingDoc = null; showDocDialog = true }
                        )
                    } else {
                        detail.documents.forEach { doc ->
                            TravelDocumentCard(
                                document = doc,
                                todayIso = state.todayIso,
                                english = english,
                                onEdit = { editingDoc = doc; showDocDialog = true },
                                onDelete = { pendingDeleteDoc = doc }
                            )
                        }
                    }
                }

                TripModuleType.CONTACTS -> {
                    val ordered = remember(detail.contacts) { sortContactsByName(detail.contacts) }
                    WorkspaceNoticeBanner(
                        text = tr(
                            english,
                            "Контакты хранятся только локально на этом устройстве и никуда не передаются.",
                            "Contacts remain strictly on this device and are never uploaded or shared."
                        )
                    )
                    if (ordered.isEmpty()) {
                        EmptyStateCard(
                            icon = Icons.Outlined.ContactPhone,
                            title = tr(english, "Контакты не добавлены", "No emergency contacts yet"),
                            description = tr(
                                english,
                                "Сохраните телефоны хозяев, гидов и служб поддержки для доступа офлайн.",
                                "Keep hosts, local guides, and emergency numbers ready offline."
                            ),
                            actionLabel = tr(english, "Добавить контакт", "Add contact"),
                            actionTestTag = "contacts_empty_add_button",
                            onAction = { editingContact = null; showContactDialog = true }
                        )
                    } else {
                        ordered.forEach { contact ->
                            EmergencyContactCard(
                                contact = contact,
                                english = english,
                                onCopyPhone = { phone ->
                                    clipboard.setText(AnnotatedString(phone))
                                    onNotifyCopied(
                                        tr(english, "Номер скопирован", "Phone number copied")
                                    )
                                },
                                onDialPhone = onDialPhone,
                                onEdit = { editingContact = contact; showContactDialog = true },
                                onDelete = { pendingDeleteContact = contact }
                            )
                        }
                    }
                }

                TripModuleType.BUDGET -> {
                    val tripExpenses = remember(state.expenses, trip.id) {
                        expensesForTrip(state.expenses, trip.id)
                    }
                    val spentRub = remember(tripExpenses) { sumExpensesExact(tripExpenses) }
                    val snapshot = remember(detail.budget, tripExpenses) {
                        computeBudgetSnapshot(detail.budget, tripExpenses)
                    }
                    if (snapshot == null) {
                        EmptyStateCard(
                            icon = Icons.Outlined.Payments,
                            title = tr(english, "Бюджет не задан", "No budget set"),
                            description = tr(
                                english,
                                "Установите плановую сумму и валюту (ISO 4217, например RUB), чтобы видеть остаток по поездке.",
                                "Set a planned amount and currency (ISO 4217, e.g. RUB) to track remaining funds."
                            ),
                            actionLabel = tr(english, "Задать бюджет", "Set budget"),
                            actionTestTag = "budget_set_button",
                            onAction = { showBudgetDialog = true }
                        )
                    } else {
                        JournalCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("budget_summary_card"),
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                            borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f),
                            contentPadding = PaddingValues(18.dp)
                        ) {
                            Text(
                                text = tr(english, "Плановый бюджет", "Planned budget"),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "${snapshot.plannedAmount.toPlainString()} ${snapshot.currencyCode}",
                                style = MaterialTheme.typography.headlineLarge.tabular(),
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = tr(
                                    english,
                                    "Записанные расходы по поездке: ${AppStrings.formatRubExact(spentRub.toDouble(), false)}",
                                    "Recorded trip expenses: ${AppStrings.formatRubExact(spentRub.toDouble(), true)}"
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            if (snapshot.isCurrencyComparable && snapshot.progressFraction != null) {
                                Spacer(Modifier.height(10.dp))
                                LinearProgressIndicator(
                                    progress = { snapshot.progressFraction },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(MaterialTheme.shapes.small),
                                    color = if (snapshot.overBudgetRub != null) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    }
                                )
                                Spacer(Modifier.height(8.dp))
                                val statusLine = if (snapshot.overBudgetRub != null) {
                                    tr(
                                        english,
                                        "Превышение бюджета: ${AppStrings.formatRubExact(snapshot.overBudgetRub.toDouble(), false)}",
                                        "Over budget by ${AppStrings.formatRubExact(snapshot.overBudgetRub.toDouble(), true)}"
                                    )
                                } else {
                                    tr(
                                        english,
                                        "Остаток: ${AppStrings.formatRubExact((snapshot.remainingRub ?: spentRub).toDouble(), false)}",
                                        "Remaining: ${AppStrings.formatRubExact((snapshot.remainingRub ?: spentRub).toDouble(), true)}"
                                    )
                                }
                                Text(
                                    text = statusLine,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (snapshot.overBudgetRub != null) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    }
                                )
                            } else {
                                Spacer(Modifier.height(10.dp))
                                WorkspaceNoticeBanner(
                                    text = tr(
                                        english,
                                        "Валюта бюджета (${snapshot.currencyCode}) отличается от RUB. Конвертация валют не выполняется, поэтому остаток в рублях не рассчитывается.",
                                        "Budget currency (${snapshot.currencyCode}) differs from RUB. No exchange-rate conversion is performed, so remaining RUB balance is not calculated."
                                    )
                                )
                            }
                            Spacer(Modifier.height(14.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = { showBudgetDialog = true },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("budget_edit_button")
                                ) {
                                    Text(tr(english, "Изменить", "Edit"))
                                }
                                OutlinedButton(
                                    onClick = { pendingClearBudget = true },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("budget_clear_button")
                                ) {
                                    Text(tr(english, "Удалить", "Remove"))
                                }
                            }
                        }
                    }

                    JournalCard(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tr(english, "Расходы этой поездки", "Linked expenses"),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = AppStrings.expensesCountLabel(tripExpenses.size, english),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = AppStrings.formatRubExact(spentRub.toDouble(), english),
                                style = MaterialTheme.typography.titleMedium.tabular(),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        HairlineDivider()
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            FilledTonalButton(
                                onClick = { onAddExpense(trip.id) },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("budget_add_expense_button")
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(4.dp))
                                Text(tr(english, "Расход", "Add expense"))
                            }
                            OutlinedButton(
                                onClick = { onOpenExpenses(trip.id) },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("budget_open_expenses_button")
                            ) {
                                Icon(Icons.Outlined.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(4.dp))
                                Text(tr(english, "Список", "View all"))
                            }
                        }
                    }
                }
            }

            OfflineFooterNote(
                text = tr(
                    english,
                    "Все записи этого раздела сохраняются локально в SQLite.",
                    "All records in this module are stored locally in SQLite."
                )
            )
        }
    }

    if (showEventDialog) {
        ItineraryEventDialog(
            english = english,
            tripId = trip.id,
            defaultDate = trip.startDate,
            initial = editingEvent,
            onDismiss = { showEventDialog = false; editingEvent = null },
            onSave = { event ->
                val error = onSaveEvent(event)
                if (error == null) {
                    showEventDialog = false
                    editingEvent = null
                }
                error
            }
        )
    }

    if (showSegmentDialog) {
        TravelSegmentDialog(
            english = english,
            tripId = trip.id,
            initial = editingSegment,
            onDismiss = { showSegmentDialog = false; editingSegment = null },
            onSave = { seg ->
                val error = onSaveSegment(seg)
                if (error == null) {
                    showSegmentDialog = false
                    editingSegment = null
                }
                error
            }
        )
    }

    if (showStayDialog) {
        AccommodationDialog(
            english = english,
            tripId = trip.id,
            initial = editingStay,
            onDismiss = { showStayDialog = false; editingStay = null },
            onSave = { stay ->
                val error = onSaveAccommodation(stay)
                if (error == null) {
                    showStayDialog = false
                    editingStay = null
                }
                error
            }
        )
    }

    if (showDocDialog) {
        DocumentDialog(
            english = english,
            tripId = trip.id,
            initial = editingDoc,
            onDismiss = { showDocDialog = false; editingDoc = null },
            onSave = { doc ->
                val error = onSaveDocument(doc)
                if (error == null) {
                    showDocDialog = false
                    editingDoc = null
                }
                error
            }
        )
    }

    if (showContactDialog) {
        EmergencyContactDialog(
            english = english,
            tripId = trip.id,
            initial = editingContact,
            onDismiss = { showContactDialog = false; editingContact = null },
            onSave = { contact ->
                val error = onSaveContact(contact)
                if (error == null) {
                    showContactDialog = false
                    editingContact = null
                }
                error
            }
        )
    }

    if (showBudgetDialog) {
        BudgetDialog(
            english = english,
            initial = detail.budget,
            onDismiss = { showBudgetDialog = false },
            onSave = { code, amount ->
                val error = onSaveBudget(code, amount)
                if (error == null) showBudgetDialog = false
                error
            }
        )
    }

    pendingDeleteEvent?.let { target ->
        ConfirmDeleteRecordDialog(
            english = english,
            title = tr(english, "Удалить событие?", "Delete event?"),
            message = tr(english, "Удалить «${target.title}» из маршрута?", "Remove \"${target.title}\" from your itinerary?"),
            confirmTag = "confirm_delete_event_button",
            onDismiss = { pendingDeleteEvent = null },
            onConfirm = {
                onDeleteEvent(target.id)
                pendingDeleteEvent = null
            }
        )
    }

    pendingDeleteSegment?.let { target ->
        ConfirmDeleteRecordDialog(
            english = english,
            title = tr(english, "Удалить переезд?", "Delete travel segment?"),
            message = tr(
                english,
                "Удалить ${target.origin} → ${target.destination}?",
                "Remove ${target.origin} → ${target.destination}?"
            ),
            confirmTag = "confirm_delete_segment_button",
            onDismiss = { pendingDeleteSegment = null },
            onConfirm = {
                onDeleteSegment(target.id)
                pendingDeleteSegment = null
            }
        )
    }

    pendingDeleteStay?.let { target ->
        ConfirmDeleteRecordDialog(
            english = english,
            title = tr(english, "Удалить проживание?", "Delete accommodation?"),
            message = tr(english, "Удалить «${target.name}»?", "Remove \"${target.name}\"?"),
            confirmTag = "confirm_delete_stay_button",
            onDismiss = { pendingDeleteStay = null },
            onConfirm = {
                onDeleteAccommodation(target.id)
                pendingDeleteStay = null
            }
        )
    }

    pendingDeleteDoc?.let { target ->
        ConfirmDeleteRecordDialog(
            english = english,
            title = tr(english, "Удалить документ?", "Delete document?"),
            message = tr(english, "Удалить запись «${target.title}»?", "Remove document record \"${target.title}\"?"),
            confirmTag = "confirm_delete_doc_button",
            onDismiss = { pendingDeleteDoc = null },
            onConfirm = {
                onDeleteDocument(target.id)
                pendingDeleteDoc = null
            }
        )
    }

    pendingDeleteContact?.let { target ->
        ConfirmDeleteRecordDialog(
            english = english,
            title = tr(english, "Удалить контакт?", "Delete contact?"),
            message = tr(english, "Удалить контакт «${target.name}»?", "Remove contact \"${target.name}\"?"),
            confirmTag = "confirm_delete_contact_button",
            onDismiss = { pendingDeleteContact = null },
            onConfirm = {
                onDeleteContact(target.id)
                pendingDeleteContact = null
            }
        )
    }

    if (pendingClearBudget) {
        ConfirmDeleteRecordDialog(
            english = english,
            title = tr(english, "Удалить бюджет?", "Remove budget?"),
            message = tr(
                english,
                "Плановый бюджет поездки будет удалён. Записанные расходы сохранятся.",
                "The planned trip budget will be removed. Recorded expenses will be kept."
            ),
            confirmTag = "confirm_clear_budget_button",
            onDismiss = { pendingClearBudget = false },
            onConfirm = {
                onClearBudget()
                pendingClearBudget = false
            }
        )
    }
}
