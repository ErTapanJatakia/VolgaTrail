package com.volgatrail.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.input.KeyboardType
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme(colorScheme = darkColorScheme()) { VolgaTrailApp(LocalTripStore(this)) } }
    }
}

private enum class Screen { TRIPS, PACKING, EXPENSES, GUIDES }

@Composable
private fun VolgaTrailApp(store: LocalTripStore) {
    var english by remember { mutableStateOf(store.loadEnglish()) }
    var screen by remember { mutableStateOf(Screen.TRIPS) }
    var guideQuery by remember { mutableStateOf("") }
    var plannedDestination by remember { mutableStateOf<String?>(null) }
    val trips = remember { mutableStateListOf<Trip>().apply { addAll(store.loadTrips()) } }
    val expenses = remember { mutableStateListOf<Expense>().apply { addAll(store.loadExpenses()) } }
    val packing = remember { mutableStateListOf<PackingItem>().apply {
        addAll(initialPackingItems(store.loadPacking(), store.hasSavedPackingList()))
        if (!store.hasSavedPackingList()) store.savePacking(this)
    } }
    var showTripDialog by remember { mutableStateOf(false) }
    var editingTrip by remember { mutableStateOf<Trip?>(null) }
    var showExpenseDialog by remember { mutableStateOf(false) }
    var editingExpense by remember { mutableStateOf<Expense?>(null) }
    var showPackingDialog by remember { mutableStateOf(false) }
    fun t(ru: String, en: String) = if (english) en else ru

    Scaffold(
        topBar = {
            // Android 15+ enforces edge-to-edge for targetSdk 35. Keep the
            // custom header below the status bar on gesture and 3-button devices.
            Column(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("VolgaTrail", style = MaterialTheme.typography.headlineMedium)
                    TextButton(onClick = {
                        english = !english
                        store.saveEnglish(english)
                    }) { Text(if (english) "Русский" else "English") }
                }
                Text(t("Путешествия по России — ваши планы всегда под рукой", "Explore Russia. Keep every plan close."), style = MaterialTheme.typography.bodyMedium)
            }
        },
        bottomBar = {
            // NavigationBar's default window insets include the bottom system
            // navigation area, preventing overlap with gesture/3-button controls.
            NavigationBar(windowInsets = WindowInsets.navigationBars) {
                NavigationBarItem(selected = screen == Screen.TRIPS, onClick = { screen = Screen.TRIPS }, icon = { Text("✈") }, label = { Text(t("Поездки", "Trips")) })
                NavigationBarItem(selected = screen == Screen.PACKING, onClick = { screen = Screen.PACKING }, icon = { Text("✓") }, label = { Text(t("Список", "Packing")) })
                NavigationBarItem(selected = screen == Screen.EXPENSES, onClick = { screen = Screen.EXPENSES }, icon = { Text("₽") }, label = { Text(t("Расходы", "Expenses")) })
                NavigationBarItem(selected = screen == Screen.GUIDES, onClick = { screen = Screen.GUIDES }, icon = { Text("⌖") }, label = { Text(t("Гид", "Guide")) })
            }
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            Column(Modifier.fillMaxWidth().widthIn(max = 760.dp).padding(horizontal = 16.dp).verticalScroll(rememberScrollState())) {
            Spacer(Modifier.height(12.dp))
            when (screen) {
                Screen.TRIPS -> {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(t("Мои поездки", "My trips"), style = MaterialTheme.typography.titleLarge)
                        Button(onClick = { editingTrip = null; showTripDialog = true }) { Text(t("Добавить", "Add trip")) }
                    }
                    if (trips.isEmpty()) EmptyState(t("Пока нет поездок. Создайте первую!", "No trips yet. Plan your first journey!"))
                    trips.forEach { trip ->
                        Card(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                            Column(Modifier.padding(16.dp)) {
                                Text(trip.name, style = MaterialTheme.typography.titleMedium)
                                Text("📍 ${trip.destination}")
                                val tripExpenses = expensesForTrip(expenses, trip.id)
                                if (tripExpenses.isNotEmpty()) {
                                    Text(t("Расходы: ", "Expenses: ") + "₽ ${"%.2f".format(Locale.US, tripExpenses.sumOf { it.amount })}", style = MaterialTheme.typography.bodySmall)
                                }
                                if (trip.startDate.isNotBlank() || trip.endDate.isNotBlank()) Text("${trip.startDate} — ${trip.endDate}")
                                if (trip.notes.isNotBlank()) Text(trip.notes, style = MaterialTheme.typography.bodyMedium)
                                if (trip.itineraryStops.isNotEmpty()) {
                                    Text(t("Маршрут", "Itinerary"), style = MaterialTheme.typography.labelLarge)
                                    trip.itineraryStops.forEachIndexed { index, stop ->
                                        Text("${index + 1}. $stop", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                                Row {
                                    TextButton(onClick = { editingTrip = trip; showTripDialog = true }) { Text(t("Изменить", "Edit")) }
                                    TextButton(onClick = {
                                        trips.remove(trip)
                                        val detachedExpenses = detachExpensesFromTrip(expenses, trip.id)
                                        expenses.clear()
                                        expenses.addAll(detachedExpenses)
                                        store.saveTrips(trips)
                                        store.saveExpenses(expenses)
                                    }) { Text(t("Удалить", "Delete")) }
                                }
                            }
                        }
                    }
                    Text(t("Добавляйте города, даты и заметки к маршруту.", "Add destinations, dates and itinerary notes to each trip."), style = MaterialTheme.typography.bodySmall)
                }
                Screen.PACKING -> {
                    Text(t("Список вещей", "Packing checklist"), style = MaterialTheme.typography.titleLarge)
                    Text(t("Отмечайте вещи по мере сборов.", "Tick items as you pack."), style = MaterialTheme.typography.bodyMedium)
                    val packedCount = packing.count { it.packed }
                    Text(
                        packedCount.toString() + if (english) " of " + packing.size + " packed" else " из " + packing.size + " собрано",
                        style = MaterialTheme.typography.labelLarge
                    )
                    if (packing.isNotEmpty()) {
                        LinearProgressIndicator(
                            progress = { packedCount.toFloat() / packing.size.toFloat() },
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                        )
                    }
                    packing.forEachIndexed { index, item ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Row(Modifier.weight(1f)) {
                                Checkbox(checked = item.packed, onCheckedChange = { checked ->
                                    packing[index] = item.copy(packed = checked)
                                    store.savePacking(packing)
                                })
                                Text(item.label, Modifier.padding(top = 12.dp))
                            }
                            TextButton(onClick = { packing.remove(item); store.savePacking(packing) }) { Text(t("Удалить", "Remove")) }
                        }
                    }
                    Button(onClick = { showPackingDialog = true }) { Text(t("+ Добавить пункт", "+ Add item")) }
                }
                Screen.EXPENSES -> {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(t("Расходы поездки", "Travel expenses"), style = MaterialTheme.typography.titleLarge)
                        Button(onClick = { editingExpense = null; showExpenseDialog = true }) { Text(t("Добавить", "Add")) }
                    }
                    if (expenses.isEmpty()) EmptyState(t("Расходов пока нет.", "No expenses recorded yet."))
                    expenses.forEach { expense ->
                        Card(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                            Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(expense.title, Modifier.weight(1f))
                                    Text("₽ ${"%.2f".format(Locale.US, expense.amount)}")
                                }
                                val linkedTrip = trips.firstOrNull { it.id == expense.tripId }
                                if (linkedTrip != null) Text(t("Поездка: ${linkedTrip.name}", "Trip: ${linkedTrip.name}"), style = MaterialTheme.typography.bodySmall)
                                Row {
                                    TextButton(onClick = { editingExpense = expense; showExpenseDialog = true }) { Text(t("Изменить", "Edit")) }
                                    TextButton(onClick = { expenses.remove(expense); store.saveExpenses(expenses) }) { Text(t("Удалить", "Delete")) }
                                }
                            }
                        }
                    }
                    HorizontalDivider(Modifier.padding(vertical = 10.dp))
                    Text(t("Итого", "Total"), style = MaterialTheme.typography.titleMedium)
                    Text("₽ ${"%.2f".format(Locale.US, totalExpenses(expenses))}", style = MaterialTheme.typography.headlineMedium)
                }
                Screen.GUIDES -> {
                    Text(t("Путеводитель по России", "Explore Russia"), style = MaterialTheme.typography.titleLarge)
                    Text(t("Краткие справки доступны без интернета. Проверяйте актуальные условия перед поездкой.", "Compact guides are available offline. Check current conditions before travelling."), style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = guideQuery,
                        onValueChange = { guideQuery = it },
                        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                        label = { Text(t("Поиск города или региона", "Search city or region")) },
                        singleLine = true
                    )
                    val guides = DestinationGuides.all.filter { it.matches(guideQuery) }
                    if (guides.isEmpty()) EmptyState(t("Ничего не найдено.", "No destinations found."))
                    guides.forEach { guide ->
                        Card(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                            Column(Modifier.padding(16.dp)) {
                                Text(if (english) guide.nameEn else guide.nameRu, style = MaterialTheme.typography.titleMedium)
                                Text(if (english) guide.regionEn else guide.regionRu, style = MaterialTheme.typography.labelMedium)
                                Spacer(Modifier.height(6.dp))
                                Text(if (english) guide.summaryEn else guide.summaryRu)
                                Spacer(Modifier.height(8.dp))
                                Text(t("Что посмотреть", "Highlights"), style = MaterialTheme.typography.labelLarge)
                                (if (english) guide.highlightsEn else guide.highlightsRu).forEach { highlight ->
                                    Text("• $highlight", style = MaterialTheme.typography.bodyMedium)
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(t("Совет путешественнику", "Travel note"), style = MaterialTheme.typography.labelLarge)
                                Text(if (english) guide.tipsEn else guide.tipsRu, style = MaterialTheme.typography.bodySmall)
                                Spacer(Modifier.height(10.dp))
                                Button(onClick = {
                                    plannedDestination = if (english) guide.nameEn else guide.nameRu
                                    editingTrip = null
                                    showTripDialog = true
                                }) { Text(t("Запланировать поездку", "Plan a trip here")) }
                            }
                        }
                    }
                    Text(t("Справочная информация не заменяет проверку расписаний, цен и правил доступа.", "Guide content is informational; verify schedules, prices and access rules separately."), style = MaterialTheme.typography.bodySmall)
                }
            }
            Spacer(Modifier.height(28.dp))
            Text(t("Все данные хранятся только на этом устройстве.", "All data is stored locally on this device."), style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(12.dp))
            }
        }
    }

    if (showTripDialog) TripDialog(english, editingTrip, plannedDestination, onDismiss = { showTripDialog = false; editingTrip = null; plannedDestination = null }) { draft ->
        if (draft.validationError() == null) {
            val existing = editingTrip
            if (existing == null) {
                trips.add(Trip(System.currentTimeMillis(), draft.name.trim(), draft.destination.trim(), draft.startDate.trim(), draft.endDate.trim(), draft.notes.trim(), draft.itineraryStops))
            } else {
                val index = trips.indexOfFirst { it.id == existing.id }
                if (index >= 0) trips[index] = existing.copy(name = draft.name.trim(), destination = draft.destination.trim(), startDate = draft.startDate.trim(), endDate = draft.endDate.trim(), notes = draft.notes.trim(), itineraryStops = draft.itineraryStops)
            }
            store.saveTrips(trips)
            showTripDialog = false
            editingTrip = null
            plannedDestination = null
        }
    }
    if (showExpenseDialog) ExpenseDialog(english, trips.toList(), editingExpense, onDismiss = { showExpenseDialog = false; editingExpense = null }) { draft ->
        if (draft.validationError() == null) {
            val existing = editingExpense
            if (existing == null) expenses.add(Expense(System.currentTimeMillis(), draft.title.trim(), draft.amount, draft.tripId))
            else {
                val index = expenses.indexOfFirst { it.id == existing.id }
                if (index >= 0) expenses[index] = existing.copy(title = draft.title.trim(), amount = draft.amount, tripId = draft.tripId)
            }
            store.saveExpenses(expenses)
            showExpenseDialog = false
            editingExpense = null
        }
    }
    if (showPackingDialog) PackingDialog(english, onDismiss = { showPackingDialog = false }) { label ->
        if (label.isNotBlank()) {
            packing.add(PackingItem(System.currentTimeMillis(), label.trim(), false))
            store.savePacking(packing)
            showPackingDialog = false
        }
    }
}

@Composable
private fun EmptyState(message: String) {
    Card(Modifier.fillMaxWidth().padding(vertical = 12.dp)) { Text(message, Modifier.padding(18.dp)) }
}

@Composable
private fun TripDialog(english: Boolean, initial: Trip?, initialDestination: String?, onDismiss: () -> Unit, onSave: (TripDraft) -> Unit) {
    var name by remember(initial?.id) { mutableStateOf(initial?.name.orEmpty()) }
    var destination by remember(initial?.id, initialDestination) { mutableStateOf(initial?.destination ?: initialDestination.orEmpty()) }
    var start by remember(initial?.id) { mutableStateOf(initial?.startDate.orEmpty()) }
    var end by remember(initial?.id) { mutableStateOf(initial?.endDate.orEmpty()) }
    var notes by remember(initial?.id) { mutableStateOf(initial?.notes.orEmpty()) }
    var stopsText by remember(initial?.id) { mutableStateOf(initial?.itineraryStops?.joinToString("\n").orEmpty()) }
    var error by remember { mutableStateOf<String?>(null) }
    val tr: (String, String) -> String = { ru, en -> if (english) en else ru }
    AlertDialog(onDismissRequest = onDismiss, title = { Text(if (initial == null) tr("Новая поездка", "New trip") else tr("Изменить поездку", "Edit trip")) },
        text = { Column(Modifier.verticalScroll(rememberScrollState())) {
            OutlinedTextField(name, { name = it }, label = { Text(tr("Название", "Trip name")) }, singleLine = true)
            OutlinedTextField(destination, { destination = it }, label = { Text(tr("Город или регион", "City or region")) }, singleLine = true)
            OutlinedTextField(start, { start = it }, label = { Text(tr("Начало (ГГГГ-ММ-ДД)", "Start date (YYYY-MM-DD)")) }, singleLine = true)
            OutlinedTextField(end, { end = it }, label = { Text(tr("Окончание (ГГГГ-ММ-ДД)", "End date (YYYY-MM-DD)")) }, singleLine = true)
            OutlinedTextField(notes, { notes = it }, label = { Text(tr("Заметки", "Notes")) }, minLines = 2)
            OutlinedTextField(stopsText, { stopsText = it }, label = { Text(tr("Остановки маршрута — по одной на строку", "Itinerary stops — one per line")) }, minLines = 3)
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        } },
        confirmButton = { TextButton(onClick = {
            val stops = stopsText.lines().map { it.trim() }.filter { it.isNotEmpty() }
            val draft = TripDraft(name, destination, start, end, notes, stops)
            val validation = draft.validationError()
            error = when {
                validation == null -> null
                name.isBlank() || destination.isBlank() -> if (english) "Trip name and destination are required" else "Укажите название поездки и место назначения"
                start.isNotBlank() && validation.contains("start date", ignoreCase = true) -> if (english) "Enter a valid start date (YYYY-MM-DD)" else "Укажите корректную дату начала (ГГГГ-ММ-ДД)"
                end.isNotBlank() && validation.contains("end date", ignoreCase = true) -> if (english) "Enter a valid end date (YYYY-MM-DD)" else "Укажите корректную дату окончания (ГГГГ-ММ-ДД)"
                else -> if (english) "End date must not be before start date" else "Дата окончания не может быть раньше даты начала"
            }
            if (error == null) onSave(draft)
        }) { Text(tr("Сохранить", "Save")) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("Отмена", "Cancel")) } })
}

@Composable
private fun ExpenseDialog(english: Boolean, trips: List<Trip>, initial: Expense?, onDismiss: () -> Unit, onSave: (ExpenseDraft) -> Unit) {
    var title by remember(initial?.id) { mutableStateOf(initial?.title.orEmpty()) }
    var amount by remember(initial?.id) { mutableStateOf(initial?.amount?.toString().orEmpty()) }
    var selectedTripId by remember(initial?.id) { mutableStateOf(initial?.tripId) }
    var tripMenuExpanded by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val tr: (String, String) -> String = { ru, en -> if (english) en else ru }
    AlertDialog(onDismissRequest = onDismiss, title = { Text(if (initial == null) tr("Новый расход", "New expense") else tr("Изменить расход", "Edit expense")) },
        text = { Column(Modifier.verticalScroll(rememberScrollState())) {
            OutlinedTextField(title, { title = it }, label = { Text(tr("Описание", "Description")) }, singleLine = true)
            OutlinedTextField(
                amount,
                { amount = it },
                label = { Text(tr("Сумма в рублях", "Amount in RUB")) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
            )
            Box {
                OutlinedButton(onClick = { tripMenuExpanded = true }) {
                    val selected = trips.firstOrNull { it.id == selectedTripId }
                    Text(selected?.name ?: tr("Без привязки к поездке", "No linked trip"))
                }
                DropdownMenu(expanded = tripMenuExpanded, onDismissRequest = { tripMenuExpanded = false }) {
                    DropdownMenuItem(text = { Text(tr("Без привязки", "No trip")) }, onClick = { selectedTripId = null; tripMenuExpanded = false })
                    trips.forEach { trip ->
                        DropdownMenuItem(text = { Text(trip.name) }, onClick = { selectedTripId = trip.id; tripMenuExpanded = false })
                    }
                }
            }
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        } },
        confirmButton = { TextButton(onClick = {
            val parsed = amount.replace(',', '.').toDoubleOrNull()
            val draft = ExpenseDraft(title, parsed ?: 0.0, selectedTripId)
            error = draft.validationError()
            if (error == null) onSave(draft)
        }) { Text(tr("Сохранить", "Save")) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("Отмена", "Cancel")) } })
}

@Composable
private fun PackingDialog(english: Boolean, onDismiss: () -> Unit, onAdd: (String) -> Unit) {
    var label by remember { mutableStateOf("") }
    val tr: (String, String) -> String = { ru, en -> if (english) en else ru }
    AlertDialog(onDismissRequest = onDismiss, title = { Text(tr("Новый пункт", "New packing item")) },
        text = { OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text(tr("Название вещи", "Item name")) }, singleLine = true) },
        confirmButton = { TextButton(onClick = { onAdd(label) }, enabled = label.isNotBlank()) { Text(tr("Добавить", "Add")) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("Отмена", "Cancel")) } })
}
