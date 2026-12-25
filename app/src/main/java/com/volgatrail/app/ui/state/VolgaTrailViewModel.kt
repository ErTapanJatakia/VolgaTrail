package com.volgatrail.app.ui.state

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.volgatrail.app.Accommodation
import com.volgatrail.app.EmergencyContact
import com.volgatrail.app.Expense
import com.volgatrail.app.ExpenseDraft
import com.volgatrail.app.ItineraryEvent
import com.volgatrail.app.LocalTripStore
import com.volgatrail.app.PackingItem
import com.volgatrail.app.TravelDocument
import com.volgatrail.app.TravelSegment
import com.volgatrail.app.Trip
import com.volgatrail.app.TripBudget
import com.volgatrail.app.TripDraft
import com.volgatrail.app.initialPackingItems
import com.volgatrail.app.ui.theme.AccessibilitySettings
import com.volgatrail.app.ui.theme.AppearanceMode
import com.volgatrail.app.ui.theme.ThemePreferences
import com.volgatrail.app.ui.theme.VolgaTrailThemeId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import javax.crypto.AEADBadTagException

/**
 * State holder for the VolgaTrail UI. All travel persistence delegates
 * directly to the SQLite-backed [LocalTripStore].
 */
class VolgaTrailViewModel(
    private val store: LocalTripStore,
    private val themePreferences: ThemePreferences
) : ViewModel() {

    private val _uiState = MutableStateFlow(VolgaTrailUiState())
    val uiState: StateFlow<VolgaTrailUiState> = _uiState.asStateFlow()
    private val idSequence = AtomicLong(0L)
    private val writeInProgress = AtomicBoolean(false)
    private val backupInProgress = AtomicBoolean(false)

    init {
        reloadAll()
    }

    override fun onCleared() {
        runCatching { store.close() }
        super.onCleared()
    }

    fun reloadAll() {
        _uiState.update { it.copy(isLoading = true, loadError = null) }
        runCatching {
            val english = store.loadEnglish()
            val trips = store.loadTrips()
            val expenses = store.loadExpenses()
            val hasSavedPacking = store.hasSavedPackingList()
            val packing = initialPackingItems(store.loadPacking(), hasSavedPacking)
            if (!hasSavedPacking) {
                store.savePacking(packing)
            }
            val themeId = themePreferences.loadThemeId()
            val appearanceMode = themePreferences.loadAppearanceMode()
            val accessibilitySettings = themePreferences.loadAccessibilitySettings()
            val rawRecent = themePreferences.loadRecentTripIds()
            val recentIds = rawRecent.filter { id -> trips.any { it.id == id } }
            if (recentIds != rawRecent) {
                themePreferences.saveRecentTripIds(recentIds)
            }
            val counts = trips.associate { trip -> trip.id to loadCountsForTrip(trip.id) }
            val currentSelectedId = _uiState.value.selectedTripId?.takeIf { id -> trips.any { it.id == id } }
            val detail = currentSelectedId?.let { loadDetailForTrip(it) }
            _uiState.update {
                it.copy(
                    isLoading = false,
                    loadError = null,
                    english = english,
                    trips = trips,
                    expenses = expenses,
                    packing = packing,
                    tripModuleCounts = counts,
                    selectedTripId = currentSelectedId,
                    tripDetail = detail,
                    themeId = themeId,
                    appearanceMode = appearanceMode,
                    accessibilitySettings = accessibilitySettings,
                    recentTripIds = recentIds,
                    todayIso = currentIsoDate()
                )
            }
        }.onFailure { error ->
            _uiState.update { state ->
                val message = if (state.english) {
                    "Could not read local SQLite database: ${error.localizedMessage.orEmpty()}"
                } else {
                    "Не удалось загрузить локальную базу данных: ${error.localizedMessage.orEmpty()}"
                }
                state.copy(isLoading = false, loadError = message)
            }
        }
    }

    private fun loadCountsForTrip(tripId: Long): TripRecordCounts = TripRecordCounts(
        events = store.loadItinerary(tripId).size,
        segments = store.loadTravelSegments(tripId).size,
        accommodations = store.loadAccommodations(tripId).size,
        documents = store.loadTravelDocuments(tripId).size,
        contacts = store.loadEmergencyContacts(tripId).size,
        hasBudget = store.loadTripBudget(tripId) != null
    )

    private fun loadDetailForTrip(tripId: Long): TripDetailData = TripDetailData(
        tripId = tripId,
        events = store.loadItinerary(tripId),
        segments = store.loadTravelSegments(tripId),
        accommodations = store.loadAccommodations(tripId),
        documents = store.loadTravelDocuments(tripId),
        contacts = store.loadEmergencyContacts(tripId),
        budget = store.loadTripBudget(tripId)
    )

    private fun refreshTripDetailAndCounts(tripId: Long) {
        val detail = loadDetailForTrip(tripId)
        val counts = TripRecordCounts(
            events = detail.events.size,
            segments = detail.segments.size,
            accommodations = detail.accommodations.size,
            documents = detail.documents.size,
            contacts = detail.contacts.size,
            hasBudget = detail.budget != null
        )
        _uiState.update { state ->
            state.copy(
                tripDetail = if (state.selectedTripId == tripId) detail else state.tripDetail,
                tripModuleCounts = state.tripModuleCounts + (tripId to counts)
            )
        }
    }

    // ---- Navigation ----

    fun navigateTo(destination: AppDestination) {
        _uiState.update { state ->
            if (destination.isPrimary) {
                state.copy(
                    currentDestination = destination,
                    previousPrimaryDestination = destination,
                    selectedTripModule = null
                )
            } else {
                state.copy(currentDestination = destination)
            }
        }
    }

    fun openPrivacyPolicy() {
        _uiState.update { state ->
            val returnTarget = if (state.currentDestination == AppDestination.PRIVACY_POLICY) {
                state.privacyReturnDestination
            } else {
                state.currentDestination
            }
            state.copy(
                currentDestination = AppDestination.PRIVACY_POLICY,
                privacyReturnDestination = returnTarget
            )
        }
    }

    fun openAccessibilityStatement() {
        _uiState.update { state ->
            val returnTarget = if (state.currentDestination == AppDestination.ACCESSIBILITY_STATEMENT) {
                state.accessibilityReturnDestination
            } else {
                state.currentDestination
            }
            state.copy(
                currentDestination = AppDestination.ACCESSIBILITY_STATEMENT,
                accessibilityReturnDestination = returnTarget
            )
        }
    }

    fun openAccessibilitySettings() {
        _uiState.update { state ->
            val returnTarget = if (state.currentDestination == AppDestination.ACCESSIBILITY_SETTINGS) {
                state.accessibilitySettingsReturnDestination
            } else {
                state.currentDestination
            }
            state.copy(
                currentDestination = AppDestination.ACCESSIBILITY_SETTINGS,
                accessibilitySettingsReturnDestination = returnTarget
            )
        }
    }

    fun updateAccessibilitySettings(transform: (AccessibilitySettings) -> AccessibilitySettings) {
        val next = transform(_uiState.value.accessibilitySettings)
        themePreferences.saveAccessibilitySettings(next)
        _uiState.update { it.copy(accessibilitySettings = next) }
    }

    fun stepTextScale(deltaSteps: Int, systemFontScale: Float) {
        updateAccessibilitySettings { it.stepped(deltaSteps, systemFontScale) }
    }

    fun resetTextScaleToSystem() {
        updateAccessibilitySettings { it.copy(textScalePercent = null) }
    }

    fun navigateBack() {
        _uiState.update { state ->
            when (state.currentDestination) {
                AppDestination.TRIP_MODULE -> state.copy(
                    currentDestination = AppDestination.TRIP_DETAIL,
                    selectedTripModule = null
                )
                AppDestination.TRIP_DETAIL -> state.copy(
                    currentDestination = state.previousPrimaryDestination,
                    selectedTripModule = null
                )
                AppDestination.APPEARANCE -> state.copy(
                    currentDestination = state.previousPrimaryDestination
                )
                AppDestination.PRIVACY_POLICY -> state.copy(
                    currentDestination = state.privacyReturnDestination
                )
                AppDestination.ACCESSIBILITY_STATEMENT -> state.copy(
                    currentDestination = state.accessibilityReturnDestination
                )
                AppDestination.ACCESSIBILITY_SETTINGS -> state.copy(
                    currentDestination = state.accessibilitySettingsReturnDestination
                )
                AppDestination.HOME -> state
                else -> state.copy(
                    currentDestination = AppDestination.HOME,
                    previousPrimaryDestination = AppDestination.HOME
                )
            }
        }
    }

    fun openTripDetail(tripId: Long) {
        val state = _uiState.value
        if (state.trips.none { it.id == tripId }) return
        runCatching {
            val detail = loadDetailForTrip(tripId)
            val counts = TripRecordCounts(
                events = detail.events.size,
                segments = detail.segments.size,
                accommodations = detail.accommodations.size,
                documents = detail.documents.size,
                contacts = detail.contacts.size,
                hasBudget = detail.budget != null
            )
            recordTripAccess(tripId)
            _uiState.update { current ->
                current.copy(
                    selectedTripId = tripId,
                    selectedTripModule = null,
                    tripDetail = detail,
                    tripModuleCounts = current.tripModuleCounts + (tripId to counts),
                    currentDestination = AppDestination.TRIP_DETAIL
                )
            }
        }.onFailure { error ->
            emitError(
                state.english,
                "Не удалось открыть поездку: ${error.localizedMessage.orEmpty()}",
                "Could not open trip: ${error.localizedMessage.orEmpty()}"
            )
        }
    }

    fun openTripModule(module: TripModuleType) {
        val tripId = _uiState.value.selectedTripId ?: return
        runCatching {
            refreshTripDetailAndCounts(tripId)
            _uiState.update {
                it.copy(
                    selectedTripModule = module,
                    currentDestination = AppDestination.TRIP_MODULE
                )
            }
        }.onFailure { error ->
            emitError(
                _uiState.value.english,
                "Не удалось загрузить раздел: ${error.localizedMessage.orEmpty()}",
                "Could not load module: ${error.localizedMessage.orEmpty()}"
            )
        }
    }

    fun openExpensesForTrip(tripId: Long) {
        val state = _uiState.value
        val detail = state.tripDetail?.takeIf { it.tripId == tripId }
            ?: if (state.trips.any { it.id == tripId }) {
                runCatching { loadDetailForTrip(tripId) }.getOrNull()
            } else {
                null
            }
        _uiState.update {
            it.copy(
                expenseTripFilterId = tripId,
                selectedTripId = if (detail?.tripId == tripId) tripId else it.selectedTripId,
                tripDetail = detail,
                currentDestination = AppDestination.EXPENSES,
                previousPrimaryDestination = AppDestination.EXPENSES,
                selectedTripModule = null
            )
        }
    }

    fun clearExpenseTripFilter() {
        _uiState.update { it.copy(expenseTripFilterId = null) }
    }

    // ---- Preferences & Filters ----

    fun toggleLanguage() {
        val next = !_uiState.value.english
        runCatching { store.saveEnglish(next) }
            .onSuccess { _uiState.update { it.copy(english = next) } }
            .onFailure { emitError(next, "Не удалось сохранить язык", "Could not save language") }
    }

    fun setLanguage(english: Boolean) {
        if (_uiState.value.english == english) return
        runCatching { store.saveEnglish(english) }
            .onSuccess { _uiState.update { it.copy(english = english) } }
            .onFailure { emitError(english, "Не удалось сохранить язык", "Could not save language") }
    }

    fun setThemeId(themeId: VolgaTrailThemeId) {
        themePreferences.saveThemeId(themeId)
        _uiState.update { it.copy(themeId = themeId) }
    }

    fun setAppearanceMode(mode: AppearanceMode) {
        themePreferences.saveAppearanceMode(mode)
        _uiState.update { it.copy(appearanceMode = mode) }
    }

    fun setTripFilter(filter: TripFilter) {
        _uiState.update { it.copy(tripFilter = filter) }
    }

    fun setTripSearchQuery(query: String) {
        _uiState.update { it.copy(tripSearchQuery = query) }
    }

    fun setGuideQuery(query: String) {
        _uiState.update { it.copy(guideQuery = query) }
    }

    fun recordTripAccess(tripId: Long) {
        val updated = (listOf(tripId) + _uiState.value.recentTripIds)
            .distinct()
            .filter { id -> _uiState.value.trips.any { it.id == id } }
            .take(5)
        themePreferences.saveRecentTripIds(updated)
        _uiState.update { it.copy(recentTripIds = updated) }
    }

    // ---- Trip CRUD ----

    fun openNewTripDialog(prefillDestination: String? = null) {
        _uiState.update {
            it.copy(
                editingTrip = null,
                plannedDestination = prefillDestination,
                showTripDialog = true
            )
        }
    }

    fun openEditTripDialog(trip: Trip) {
        recordTripAccess(trip.id)
        _uiState.update {
            it.copy(
                editingTrip = trip,
                plannedDestination = null,
                showTripDialog = true
            )
        }
    }

    fun dismissTripDialog() {
        _uiState.update {
            it.copy(showTripDialog = false, editingTrip = null, plannedDestination = null)
        }
    }

    fun saveTrip(draft: TripDraft) {
        if (!writeInProgress.compareAndSet(false, true)) return
        try {
            val validation = draft.validationError()
            if (validation != null) {
                emitError(_uiState.value.english, validation, validation)
                return
            }
            val state = _uiState.value
            val existing = state.editingTrip
            val targetTripId: Long
            val updatedTrips = if (existing == null) {
                targetTripId = nextRecordId("trips", state.trips.map { it.id })
                state.trips + Trip(
                    id = targetTripId,
                    name = draft.name.trim(),
                    destination = draft.destination.trim(),
                    startDate = draft.startDate.trim(),
                    endDate = draft.endDate.trim(),
                    notes = draft.notes.trim(),
                    itineraryStops = draft.itineraryStops
                )
            } else {
                targetTripId = existing.id
                state.trips.map { current ->
                    if (current.id == existing.id) {
                        existing.copy(
                            name = draft.name.trim(),
                            destination = draft.destination.trim(),
                            startDate = draft.startDate.trim(),
                            endDate = draft.endDate.trim(),
                            notes = draft.notes.trim(),
                            itineraryStops = draft.itineraryStops
                        )
                    } else {
                        current
                    }
                }
            }
            runCatching { store.saveTrips(updatedTrips) }
                .onSuccess {
                    val persistedTrips = store.loadTrips()
                    val updatedRecent = (listOf(targetTripId) + state.recentTripIds)
                        .distinct()
                        .filter { id -> persistedTrips.any { it.id == id } }
                        .take(5)
                    themePreferences.saveRecentTripIds(updatedRecent)
                    val counts = persistedTrips.associate { trip ->
                        trip.id to (state.tripModuleCounts[trip.id] ?: TripRecordCounts())
                    }
                    _uiState.update {
                        it.copy(
                            trips = persistedTrips,
                            recentTripIds = updatedRecent,
                            tripModuleCounts = counts,
                            showTripDialog = false,
                            editingTrip = null,
                            plannedDestination = null
                        )
                    }
                    emitSuccess(
                        state.english,
                        if (existing == null) "Поездка добавлена" else "Изменения сохранены",
                        if (existing == null) "Trip created" else "Trip updated"
                    )
                }
                .onFailure { error ->
                    emitError(
                        state.english,
                        "Не удалось сохранить поездку: ${error.localizedMessage.orEmpty()}",
                        "Could not save trip: ${error.localizedMessage.orEmpty()}"
                    )
                }
        } finally {
            writeInProgress.set(false)
        }
    }

    fun requestDeleteTrip(trip: Trip) {
        _uiState.update { it.copy(tripPendingDelete = trip) }
    }

    fun dismissDeleteTrip() {
        _uiState.update { it.copy(tripPendingDelete = null) }
    }

    fun confirmDeleteTrip() {
        if (!writeInProgress.compareAndSet(false, true)) return
        try {
            val state = _uiState.value
            val target = state.tripPendingDelete ?: return
            val updatedTrips = state.trips.filterNot { it.id == target.id }
            // SQLite FK handles ON DELETE CASCADE on all 6 owned tables and
            // ON DELETE SET NULL on linked expenses inside the transaction.
            runCatching { store.saveTrips(updatedTrips) }
                .onSuccess {
                    val persistedTrips = store.loadTrips()
                    val persistedExpenses = store.loadExpenses()
                    val updatedRecent = state.recentTripIds.filterNot { it == target.id }
                    themePreferences.saveRecentTripIds(updatedRecent)
                    val deletedOpenTrip = state.selectedTripId == target.id
                    _uiState.update { current ->
                        current.copy(
                            trips = persistedTrips,
                            expenses = persistedExpenses,
                            recentTripIds = updatedRecent,
                            tripModuleCounts = current.tripModuleCounts - target.id,
                            tripPendingDelete = null,
                            selectedTripId = if (deletedOpenTrip) null else current.selectedTripId,
                            selectedTripModule = if (deletedOpenTrip) null else current.selectedTripModule,
                            tripDetail = if (deletedOpenTrip) null else current.tripDetail,
                            expenseTripFilterId = if (current.expenseTripFilterId == target.id) null else current.expenseTripFilterId,
                            currentDestination = if (deletedOpenTrip &&
                                (current.currentDestination == AppDestination.TRIP_DETAIL ||
                                    current.currentDestination == AppDestination.TRIP_MODULE)
                            ) {
                                AppDestination.TRIPS
                            } else {
                                current.currentDestination
                            }
                        )
                    }
                    emitSuccess(
                        state.english,
                        "Поездка удалена, расходы сохранены",
                        "Trip deleted; linked expenses were kept"
                    )
                }
                .onFailure { error ->
                    emitError(
                        state.english,
                        "Не удалось удалить поездку: ${error.localizedMessage.orEmpty()}",
                        "Could not delete trip: ${error.localizedMessage.orEmpty()}"
                    )
                }
        } finally {
            writeInProgress.set(false)
        }
    }

    // ---- Structured trip module CRUD ----

    fun saveItineraryEvent(event: ItineraryEvent): String? {
        val state = _uiState.value
        val tripId = state.selectedTripId ?: return "No trip selected"
        val current = state.tripDetail?.takeIf { it.tripId == tripId }?.events ?: store.loadItinerary(tripId)
        val id = if (event.id > 0L) event.id else nextRecordId("itinerary_events", current.map { it.id })
        val normalized = event.copy(id = id, tripId = tripId)
        normalized.validationError()?.let { return it }
        val updated = if (current.any { it.id == id }) {
            current.map { if (it.id == id) normalized else it }
        } else {
            current + normalized
        }
        return runCatching {
            store.saveItinerary(tripId, updated)
            refreshTripDetailAndCounts(tripId)
            recordTripAccess(tripId)
            emitSuccess(state.english, "Событие сохранено", "Event saved")
            null
        }.getOrElse { error ->
            error.localizedMessage ?: "Database error"
        }
    }

    fun deleteItineraryEvent(eventId: Long) {
        val state = _uiState.value
        val tripId = state.selectedTripId ?: return
        val current = state.tripDetail?.takeIf { it.tripId == tripId }?.events ?: store.loadItinerary(tripId)
        val updated = current.filterNot { it.id == eventId }
        runCatching {
            store.saveItinerary(tripId, updated)
            refreshTripDetailAndCounts(tripId)
        }.onSuccess {
            emitSuccess(state.english, "Событие удалено", "Event removed")
        }.onFailure { error ->
            emitError(state.english, error.localizedMessage.orEmpty(), error.localizedMessage.orEmpty())
        }
    }

    fun saveTravelSegment(segment: TravelSegment): String? {
        val state = _uiState.value
        val tripId = state.selectedTripId ?: return "No trip selected"
        val current = state.tripDetail?.takeIf { it.tripId == tripId }?.segments ?: store.loadTravelSegments(tripId)
        val id = if (segment.id > 0L) segment.id else nextRecordId("travel_segments", current.map { it.id })
        val normalized = segment.copy(id = id, tripId = tripId)
        normalized.validationError()?.let { return it }
        val updated = if (current.any { it.id == id }) {
            current.map { if (it.id == id) normalized else it }
        } else {
            current + normalized
        }
        return runCatching {
            store.saveTravelSegments(tripId, updated)
            refreshTripDetailAndCounts(tripId)
            recordTripAccess(tripId)
            emitSuccess(state.english, "Транспорт сохранён", "Segment saved")
            null
        }.getOrElse { error ->
            error.localizedMessage ?: "Database error"
        }
    }

    fun deleteTravelSegment(segmentId: Long) {
        val state = _uiState.value
        val tripId = state.selectedTripId ?: return
        val current = state.tripDetail?.takeIf { it.tripId == tripId }?.segments ?: store.loadTravelSegments(tripId)
        val updated = current.filterNot { it.id == segmentId }
        runCatching {
            store.saveTravelSegments(tripId, updated)
            refreshTripDetailAndCounts(tripId)
        }.onSuccess {
            emitSuccess(state.english, "Транспорт удалён", "Segment removed")
        }.onFailure { error ->
            emitError(state.english, error.localizedMessage.orEmpty(), error.localizedMessage.orEmpty())
        }
    }

    fun saveAccommodation(stay: Accommodation): String? {
        val state = _uiState.value
        val tripId = state.selectedTripId ?: return "No trip selected"
        val current = state.tripDetail?.takeIf { it.tripId == tripId }?.accommodations ?: store.loadAccommodations(tripId)
        val id = if (stay.id > 0L) stay.id else nextRecordId("accommodations", current.map { it.id })
        val normalized = stay.copy(id = id, tripId = tripId)
        normalized.validationError()?.let { return it }
        val updated = if (current.any { it.id == id }) {
            current.map { if (it.id == id) normalized else it }
        } else {
            current + normalized
        }
        return runCatching {
            store.saveAccommodations(tripId, updated)
            refreshTripDetailAndCounts(tripId)
            recordTripAccess(tripId)
            emitSuccess(state.english, "Проживание сохранено", "Accommodation saved")
            null
        }.getOrElse { error ->
            error.localizedMessage ?: "Database error"
        }
    }

    fun deleteAccommodation(stayId: Long) {
        val state = _uiState.value
        val tripId = state.selectedTripId ?: return
        val current = state.tripDetail?.takeIf { it.tripId == tripId }?.accommodations ?: store.loadAccommodations(tripId)
        val updated = current.filterNot { it.id == stayId }
        runCatching {
            store.saveAccommodations(tripId, updated)
            refreshTripDetailAndCounts(tripId)
        }.onSuccess {
            emitSuccess(state.english, "Проживание удалено", "Accommodation removed")
        }.onFailure { error ->
            emitError(state.english, error.localizedMessage.orEmpty(), error.localizedMessage.orEmpty())
        }
    }

    fun saveTravelDocument(doc: TravelDocument): String? {
        val state = _uiState.value
        val tripId = state.selectedTripId ?: return "No trip selected"
        val current = state.tripDetail?.takeIf { it.tripId == tripId }?.documents ?: store.loadTravelDocuments(tripId)
        val id = if (doc.id > 0L) doc.id else nextRecordId("travel_documents", current.map { it.id })
        val normalized = doc.copy(id = id, tripId = tripId)
        normalized.validationError()?.let { return it }
        val updated = if (current.any { it.id == id }) {
            current.map { if (it.id == id) normalized else it }
        } else {
            current + normalized
        }
        return runCatching {
            store.saveTravelDocuments(tripId, updated)
            refreshTripDetailAndCounts(tripId)
            recordTripAccess(tripId)
            emitSuccess(state.english, "Документ сохранён", "Document saved")
            null
        }.getOrElse { error ->
            error.localizedMessage ?: "Database error"
        }
    }

    fun deleteTravelDocument(docId: Long) {
        val state = _uiState.value
        val tripId = state.selectedTripId ?: return
        val current = state.tripDetail?.takeIf { it.tripId == tripId }?.documents ?: store.loadTravelDocuments(tripId)
        val updated = current.filterNot { it.id == docId }
        runCatching {
            store.saveTravelDocuments(tripId, updated)
            refreshTripDetailAndCounts(tripId)
        }.onSuccess {
            emitSuccess(state.english, "Документ удалён", "Document removed")
        }.onFailure { error ->
            emitError(state.english, error.localizedMessage.orEmpty(), error.localizedMessage.orEmpty())
        }
    }

    fun saveEmergencyContact(contact: EmergencyContact): String? {
        val state = _uiState.value
        val tripId = state.selectedTripId ?: return "No trip selected"
        val current = state.tripDetail?.takeIf { it.tripId == tripId }?.contacts ?: store.loadEmergencyContacts(tripId)
        val id = if (contact.id > 0L) contact.id else nextRecordId("emergency_contacts", current.map { it.id })
        val normalized = contact.copy(id = id, tripId = tripId)
        normalized.validationError()?.let { return it }
        val updated = if (current.any { it.id == id }) {
            current.map { if (it.id == id) normalized else it }
        } else {
            current + normalized
        }
        return runCatching {
            store.saveEmergencyContacts(tripId, updated)
            refreshTripDetailAndCounts(tripId)
            recordTripAccess(tripId)
            emitSuccess(state.english, "Контакт сохранён", "Contact saved")
            null
        }.getOrElse { error ->
            error.localizedMessage ?: "Database error"
        }
    }

    fun deleteEmergencyContact(contactId: Long) {
        val state = _uiState.value
        val tripId = state.selectedTripId ?: return
        val current = state.tripDetail?.takeIf { it.tripId == tripId }?.contacts ?: store.loadEmergencyContacts(tripId)
        val updated = current.filterNot { it.id == contactId }
        runCatching {
            store.saveEmergencyContacts(tripId, updated)
            refreshTripDetailAndCounts(tripId)
        }.onSuccess {
            emitSuccess(state.english, "Контакт удалён", "Contact removed")
        }.onFailure { error ->
            emitError(state.english, error.localizedMessage.orEmpty(), error.localizedMessage.orEmpty())
        }
    }

    fun saveTripBudget(currencyCode: String, plannedAmount: Double): String? {
        val state = _uiState.value
        val tripId = state.selectedTripId ?: return "No trip selected"
        val existingId = state.tripDetail?.takeIf { it.tripId == tripId }?.budget?.id
            ?: store.loadTripBudget(tripId)?.id
        val id = existingId ?: nextRecordId("trip_budgets")
        val budget = TripBudget(
            id = id,
            tripId = tripId,
            currencyCode = currencyCode.trim().uppercase(),
            plannedAmount = plannedAmount
        )
        budget.validationError()?.let { return it }
        return runCatching {
            store.saveTripBudget(budget)
            refreshTripDetailAndCounts(tripId)
            recordTripAccess(tripId)
            emitSuccess(state.english, "Бюджет сохранён", "Budget saved")
            null
        }.getOrElse { error ->
            error.localizedMessage ?: "Database error"
        }
    }

    fun clearTripBudget() {
        val state = _uiState.value
        val tripId = state.selectedTripId ?: return
        runCatching {
            store.deleteTripBudget(tripId)
            refreshTripDetailAndCounts(tripId)
        }.onSuccess {
            emitSuccess(state.english, "Бюджет удалён", "Budget removed")
        }.onFailure { error ->
            emitError(state.english, error.localizedMessage.orEmpty(), error.localizedMessage.orEmpty())
        }
    }

    // ---- Expenses CRUD ----

    fun openNewExpenseDialog(preselectedTripId: Long? = null) {
        _uiState.update {
            it.copy(
                editingExpense = null,
                preselectedExpenseTripId = preselectedTripId ?: it.expenseTripFilterId,
                showExpenseDialog = true
            )
        }
    }

    fun openEditExpenseDialog(expense: Expense) {
        _uiState.update {
            it.copy(
                editingExpense = expense,
                preselectedExpenseTripId = expense.tripId,
                showExpenseDialog = true
            )
        }
    }

    fun dismissExpenseDialog() {
        _uiState.update {
            it.copy(
                showExpenseDialog = false,
                editingExpense = null,
                preselectedExpenseTripId = null
            )
        }
    }

    fun saveExpense(draft: ExpenseDraft) {
        if (!writeInProgress.compareAndSet(false, true)) return
        try {
            val validation = draft.validationError()
            if (validation != null) {
                emitError(_uiState.value.english, validation, validation)
                return
            }
            val state = _uiState.value
            val existing = state.editingExpense
            val updatedExpenses = if (existing == null) {
                val id = nextRecordId("expenses", state.expenses.map { it.id })
                state.expenses + Expense(id, draft.title.trim(), draft.amount, draft.tripId)
            } else {
                state.expenses.map { current ->
                    if (current.id == existing.id) {
                        existing.copy(
                            title = draft.title.trim(),
                            amount = draft.amount,
                            tripId = draft.tripId
                        )
                    } else {
                        current
                    }
                }
            }
            runCatching { store.saveExpenses(updatedExpenses) }
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            expenses = store.loadExpenses(),
                            showExpenseDialog = false,
                            editingExpense = null,
                            preselectedExpenseTripId = null
                        )
                    }
                    emitSuccess(
                        state.english,
                        if (existing == null) "Расход записан" else "Расход обновлён",
                        if (existing == null) "Expense added" else "Expense updated"
                    )
                }
                .onFailure { error ->
                    emitError(
                        state.english,
                        "Не удалось сохранить расход: ${error.localizedMessage.orEmpty()}",
                        "Could not save expense: ${error.localizedMessage.orEmpty()}"
                    )
                }
        } finally {
            writeInProgress.set(false)
        }
    }

    fun deleteExpense(expense: Expense) {
        val state = _uiState.value
        val updatedExpenses = state.expenses.filterNot { it.id == expense.id }
        runCatching { store.saveExpenses(updatedExpenses) }
            .onSuccess {
                _uiState.update { it.copy(expenses = store.loadExpenses()) }
                emitSuccess(state.english, "Расход удалён", "Expense deleted")
            }
            .onFailure { error ->
                emitError(
                    state.english,
                    "Не удалось удалить расход: ${error.localizedMessage.orEmpty()}",
                    "Could not delete expense: ${error.localizedMessage.orEmpty()}"
                )
            }
    }

    // ---- Packing CRUD ----

    fun openPackingDialog() {
        _uiState.update { it.copy(editingPackingItem = null, showPackingDialog = true) }
    }

    fun openEditPackingDialog(item: PackingItem) {
        _uiState.update { it.copy(editingPackingItem = item, showPackingDialog = true) }
    }

    fun dismissPackingDialog() {
        _uiState.update { it.copy(editingPackingItem = null, showPackingDialog = false) }
    }

    fun setPackingFilter(filter: PackingFilter) {
        _uiState.update { it.copy(packingFilter = filter) }
    }

    fun addPackingItem(rawLabel: String) {
        savePackingItem(rawLabel)
    }

    fun savePackingItem(rawLabel: String) {
        if (!writeInProgress.compareAndSet(false, true)) return
        try {
            val label = rawLabel.trim()
            val state = _uiState.value
            if (label.isEmpty()) {
                emitError(state.english, "Укажите название вещи", "Enter an item name")
                return
            }
            val existing = state.editingPackingItem
            val updated = if (existing == null) {
                val id = nextRecordId("packing_items", state.packing.map { it.id })
                state.packing + PackingItem(id, label, false)
            } else {
                state.packing.map { item ->
                    if (item.id == existing.id) item.copy(label = label) else item
                }
            }
            runCatching { store.savePacking(updated) }
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            packing = store.loadPacking(),
                            editingPackingItem = null,
                            showPackingDialog = false
                        )
                    }
                    emitSuccess(
                        state.english,
                        if (existing == null) "Пункт добавлен в список" else "Пункт обновлён",
                        if (existing == null) "Item added to checklist" else "Item updated"
                    )
                }
                .onFailure { error ->
                    emitError(
                        state.english,
                        "Не удалось сохранить список: ${error.localizedMessage.orEmpty()}",
                        "Could not save checklist: ${error.localizedMessage.orEmpty()}"
                    )
                }
        } finally {
            writeInProgress.set(false)
        }
    }

    fun togglePackingItem(itemId: Long, packed: Boolean) {
        val state = _uiState.value
        val updated = state.packing.map { item ->
            if (item.id == itemId) item.copy(packed = packed) else item
        }
        runCatching { store.savePacking(updated) }
            .onSuccess {
                _uiState.update { it.copy(packing = store.loadPacking()) }
            }
            .onFailure { error ->
                emitError(
                    state.english,
                    "Не удалось обновить список: ${error.localizedMessage.orEmpty()}",
                    "Could not update checklist: ${error.localizedMessage.orEmpty()}"
                )
            }
    }

    fun removePackingItem(item: PackingItem) {
        val state = _uiState.value
        val updated = state.packing.filterNot { it.id == item.id }
        runCatching { store.savePacking(updated) }
            .onSuccess {
                _uiState.update { it.copy(packing = store.loadPacking()) }
            }
            .onFailure { error ->
                emitError(
                    state.english,
                    "Не удалось обновить список: ${error.localizedMessage.orEmpty()}",
                    "Could not update checklist: ${error.localizedMessage.orEmpty()}"
                )
            }
    }

    fun clearFeedback() {
        _uiState.update { it.copy(feedback = null) }
    }

    fun showInfoMessage(message: String) {
        _uiState.update {
            it.copy(feedback = UiFeedback.Success(System.nanoTime(), message))
        }
    }

    // ---- Local Backup, Restore & Integrity ----

    fun runDatabaseIntegrityCheck() {
        if (!backupInProgress.compareAndSet(false, true)) return
        val english = _uiState.value.english
        _uiState.update { it.copy(isBackupBusy = true) }
        viewModelScope.launch {
            try {
                val result = withContext(Dispatchers.IO) {
                    runCatching { store.verifyDatabaseIntegrity() }
                }
                result.onSuccess { report ->
                    _uiState.update { it.copy(isBackupBusy = false, lastIntegrityReport = report) }
                    if (report.isHealthy) {
                        emitSuccess(
                            english,
                            "Проверка базы завершена: ошибок не найдено",
                            "Database integrity check passed: no issues found"
                        )
                    } else {
                        emitError(
                            english,
                            "Обнаружены проблемы целостности базы данных",
                            "Database integrity issues detected"
                        )
                    }
                }.onFailure { error ->
                    _uiState.update { it.copy(isBackupBusy = false) }
                    emitError(
                        english,
                        "Ошибка проверки базы: ${error.localizedMessage.orEmpty()}",
                        "Integrity check failed: ${error.localizedMessage.orEmpty()}"
                    )
                }
            } finally {
                backupInProgress.set(false)
                _uiState.update { if (it.isBackupBusy) it.copy(isBackupBusy = false) else it }
            }
        }
    }

    fun exportBackup(
        resolver: ContentResolver,
        uri: Uri,
        password: CharArray?
    ) {
        if (!backupInProgress.compareAndSet(false, true)) {
            password?.fill('\u0000')
            return
        }
        val english = _uiState.value.english
        _uiState.update { it.copy(isBackupBusy = true) }
        viewModelScope.launch {
            try {
                val result = withContext(Dispatchers.IO) {
                    try {
                        runCatching {
                            val stream = resolver.openOutputStream(uri)
                                ?: error("Could not open destination file")
                            stream.use { output ->
                                if (password != null && password.isNotEmpty()) {
                                    store.exportEncryptedTo(output, password)
                                } else {
                                    store.exportTo(output)
                                }
                            }
                        }
                    } finally {
                        password?.fill('\u0000')
                    }
                }
                _uiState.update { it.copy(isBackupBusy = false) }
                result.onSuccess {
                    emitSuccess(
                        english,
                        if (password != null) "Зашифрованная копия сохранена" else "Резервная копия сохранена",
                        if (password != null) "Encrypted backup exported" else "Plaintext backup exported"
                    )
                }.onFailure { error ->
                    emitError(
                        english,
                        "Не удалось экспортировать копию: ${error.localizedMessage.orEmpty()}",
                        "Backup export failed: ${error.localizedMessage.orEmpty()}"
                    )
                }
            } finally {
                password?.fill('\u0000')
                backupInProgress.set(false)
                _uiState.update { if (it.isBackupBusy) it.copy(isBackupBusy = false) else it }
            }
        }
    }

    fun importBackup(
        resolver: ContentResolver,
        uri: Uri,
        password: CharArray?
    ) {
        if (!backupInProgress.compareAndSet(false, true)) {
            password?.fill('\u0000')
            return
        }
        val english = _uiState.value.english
        _uiState.update { it.copy(isBackupBusy = true) }
        viewModelScope.launch {
            try {
                val result = withContext(Dispatchers.IO) {
                    try {
                        runCatching {
                            val stream = resolver.openInputStream(uri)
                                ?: error("Could not open selected backup file")
                            stream.use { input ->
                                if (password != null && password.isNotEmpty()) {
                                    store.importEncryptedFrom(input, password)
                                } else {
                                    store.importFrom(input)
                                }
                            }
                        }
                    } finally {
                        password?.fill('\u0000')
                    }
                }
                result.onSuccess { imported ->
                    _uiState.update {
                        it.copy(
                            isBackupBusy = false,
                            selectedTripId = null,
                            tripDetail = null,
                            selectedTripModule = null,
                            expenseTripFilterId = null,
                            lastIntegrityReport = null
                        )
                    }
                    reloadAll()
                    emitSuccess(
                        english,
                        "Импортировано: поездок ${imported.tripsImported}, расходов ${imported.expensesImported}",
                        "Imported ${imported.tripsImported} trips, ${imported.expensesImported} expenses"
                    )
                }.onFailure { error ->
                    _uiState.update { it.copy(isBackupBusy = false) }
                    if (isAeadBadTagError(error)) {
                        emitError(
                            english,
                            "Неверный пароль или повреждённый зашифрованный файл",
                            "Wrong passphrase or corrupted encrypted backup file"
                        )
                    } else {
                        emitError(
                            english,
                            "Не удалось импортировать копию: ${error.localizedMessage.orEmpty()}",
                            "Backup import failed: ${error.localizedMessage.orEmpty()}"
                        )
                    }
                }
            } finally {
                password?.fill('\u0000')
                backupInProgress.set(false)
                _uiState.update { if (it.isBackupBusy) it.copy(isBackupBusy = false) else it }
            }
        }
    }

    private fun emitSuccess(english: Boolean, ru: String, en: String) {
        _uiState.update {
            it.copy(feedback = UiFeedback.Success(System.nanoTime(), if (english) en else ru))
        }
    }

    private fun emitError(english: Boolean, ru: String, en: String) {
        _uiState.update {
            it.copy(feedback = UiFeedback.Error(System.nanoTime(), if (english) en else ru))
        }
    }

    private fun nextRecordId(table: String, extraExistingIds: Collection<Long> = emptyList()): Long {
        val dbFloor = runCatching { store.nextRecordId(table) }.getOrDefault(System.currentTimeMillis())
        val extraMax = extraExistingIds.maxOrNull() ?: 0L
        val candidate = maxOf(System.currentTimeMillis(), dbFloor, extraMax + 1L)
        return idSequence.updateAndGet { prev -> if (candidate > prev) candidate else prev + 1L }
    }

    private fun isAeadBadTagError(error: Throwable): Boolean {
        var current: Throwable? = error
        var depth = 0
        while (current != null && depth < 8) {
            if (current is AEADBadTagException) return true
            current = current.cause
            depth++
        }
        return false
    }

    class Factory(
        context: Context
    ) : ViewModelProvider.Factory {
        private val appContext = context.applicationContext

        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val store = LocalTripStore(appContext)
            val themePreferences = ThemePreferences(appContext)
            return VolgaTrailViewModel(store, themePreferences) as T
        }
    }
}
