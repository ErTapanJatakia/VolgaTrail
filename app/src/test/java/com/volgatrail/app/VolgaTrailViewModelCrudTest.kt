package com.volgatrail.app

import android.content.Context
import com.volgatrail.app.ui.state.AppDestination
import com.volgatrail.app.ui.state.UiFeedback
import com.volgatrail.app.ui.state.VolgaTrailViewModel
import com.volgatrail.app.ui.theme.ThemePreferences
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class VolgaTrailViewModelCrudTest {

    private lateinit var context: Context
    private lateinit var store: LocalTripStore
    private lateinit var viewModel: VolgaTrailViewModel

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        context.deleteDatabase(VolgaTrailDatabaseHelper.DATABASE_NAME)
        context.getSharedPreferences("volgatrail_appearance", Context.MODE_PRIVATE)
            .edit().clear().commit()
        store = LocalTripStore(context)
        viewModel = VolgaTrailViewModel(store, ThemePreferences(context))
        viewModel.setLanguage(true)
    }

    @After
    fun tearDown() {
        store.close()
        context.deleteDatabase(VolgaTrailDatabaseHelper.DATABASE_NAME)
        context.getSharedPreferences("volgatrail_appearance", Context.MODE_PRIVATE)
            .edit().clear().commit()
    }

    private fun createTrip(name: String = "Volga trip"): Trip {
        viewModel.saveTrip(TripDraft(name, "Kazan", "2026-08-01", "2026-08-03", ""))
        return viewModel.uiState.value.trips.first { it.name == name }
    }

    @Test
    fun tripCreateEditValidationAndDeleteKeepLinkedExpenses() {
        viewModel.saveTrip(TripDraft("", "Kazan", "", "", ""))
        assertTrue(viewModel.uiState.value.feedback is UiFeedback.Error)
        assertTrue(viewModel.uiState.value.trips.isEmpty())

        val trip = createTrip()
        viewModel.openEditTripDialog(trip)
        viewModel.saveTrip(TripDraft("Updated trip", "Perm", "2026-08-01", "2026-08-04", "Edited"))
        val updated = viewModel.uiState.value.trips.single()
        assertEquals(trip.id, updated.id)
        assertEquals("Updated trip", updated.name)
        assertEquals("Perm", updated.destination)
        assertFalse(viewModel.uiState.value.showTripDialog)

        viewModel.saveExpense(ExpenseDraft("Train", 1200.0, trip.id))
        assertEquals(1, viewModel.uiState.value.expenses.size)
        viewModel.openTripDetail(trip.id)
        viewModel.requestDeleteTrip(updated)
        assertNotNull(viewModel.uiState.value.tripPendingDelete)
        viewModel.confirmDeleteTrip()

        assertTrue(viewModel.uiState.value.trips.isEmpty())
        assertNull(viewModel.uiState.value.tripPendingDelete)
        assertNull(viewModel.uiState.value.selectedTripId)
        assertEquals(1, viewModel.uiState.value.expenses.size)
        assertNull(viewModel.uiState.value.expenses.single().tripId)
        assertTrue(viewModel.uiState.value.feedback is UiFeedback.Success)
    }

    @Test
    fun structuredTripModulesCreateUpdateAndDeleteRecords() {
        val trip = createTrip()
        viewModel.openTripDetail(trip.id)

        assertNull(viewModel.saveItineraryEvent(ItineraryEvent(0L, trip.id, "Museum", "2026-08-02")))
        val event = viewModel.uiState.value.tripDetail!!.events.single()
        assertTrue(event.id > 0L)
        assertNull(viewModel.saveItineraryEvent(event.copy(title = "Updated museum")))
        assertEquals("Updated museum", viewModel.uiState.value.tripDetail!!.events.single().title)
        viewModel.deleteItineraryEvent(event.id)
        assertTrue(viewModel.uiState.value.tripDetail!!.events.isEmpty())

        assertNull(viewModel.saveTravelSegment(TravelSegment(
            0L, trip.id, TravelSegmentType.TRAIN, origin = "Kazan",
            destination = "Perm"
        )))
        val segment = viewModel.uiState.value.tripDetail!!.segments.single()
        assertNull(viewModel.saveTravelSegment(segment.copy(bookingRef = "REF-1")))
        assertEquals("REF-1", viewModel.uiState.value.tripDetail!!.segments.single().bookingRef)
        viewModel.deleteTravelSegment(segment.id)
        assertTrue(viewModel.uiState.value.tripDetail!!.segments.isEmpty())

        assertNull(viewModel.saveAccommodation(Accommodation(0L, trip.id, "Hotel")))
        val stay = viewModel.uiState.value.tripDetail!!.accommodations.single()
        assertNull(viewModel.saveAccommodation(stay.copy(address = "Central street")))
        assertEquals("Central street", viewModel.uiState.value.tripDetail!!.accommodations.single().address)
        viewModel.deleteAccommodation(stay.id)
        assertTrue(viewModel.uiState.value.tripDetail!!.accommodations.isEmpty())

        assertNull(viewModel.saveTravelDocument(TravelDocument(0L, trip.id, "Passport")))
        val document = viewModel.uiState.value.tripDetail!!.documents.single()
        assertNull(viewModel.saveTravelDocument(document.copy(issuer = "Authority")))
        assertEquals("Authority", viewModel.uiState.value.tripDetail!!.documents.single().issuer)
        viewModel.deleteTravelDocument(document.id)
        assertTrue(viewModel.uiState.value.tripDetail!!.documents.isEmpty())

        assertNull(viewModel.saveEmergencyContact(EmergencyContact(
            0L, trip.id, "Alex", phone = "+70000000000"
        )))
        val contact = viewModel.uiState.value.tripDetail!!.contacts.single()
        assertNull(viewModel.saveEmergencyContact(contact.copy(relationship = "Friend")))
        assertEquals("Friend", viewModel.uiState.value.tripDetail!!.contacts.single().relationship)
        viewModel.deleteEmergencyContact(contact.id)
        assertTrue(viewModel.uiState.value.tripDetail!!.contacts.isEmpty())

        assertNull(viewModel.saveTripBudget("rub", 25000.0))
        assertEquals("RUB", viewModel.uiState.value.tripDetail!!.budget!!.currencyCode)
        assertNotNull(viewModel.saveTripBudget("INVALID", 100.0))
        viewModel.clearTripBudget()
        assertNull(viewModel.uiState.value.tripDetail!!.budget)
        assertFalse(viewModel.uiState.value.tripModuleCounts[trip.id]!!.hasBudget)
    }

    @Test
    fun moduleValidationAndMissingSelectionReturnUsefulErrors() {
        assertEquals("No trip selected", viewModel.saveItineraryEvent(
            ItineraryEvent(0L, 0L, "", "bad")
        ))
        assertEquals("No trip selected", viewModel.saveTravelSegment(
            TravelSegment(0L, 0L, TravelSegmentType.OTHER, origin = "", destination = "")
        ))
        assertEquals("No trip selected", viewModel.saveAccommodation(Accommodation(0L, 0L, "")))
        assertEquals("No trip selected", viewModel.saveTravelDocument(TravelDocument(0L, 0L, "")))
        assertEquals("No trip selected", viewModel.saveEmergencyContact(
            EmergencyContact(0L, 0L, "", phone = "")
        ))
        assertEquals("No trip selected", viewModel.saveTripBudget("RUB", 10.0))

        val trip = createTrip()
        viewModel.openTripDetail(trip.id)
        assertNotNull(viewModel.saveItineraryEvent(
            ItineraryEvent(0L, trip.id, "", "not-a-date")
        ))
        assertNotNull(viewModel.saveTravelSegment(
            TravelSegment(0L, trip.id, TravelSegmentType.TRAIN, origin = "", destination = "")
        ))
        assertNotNull(viewModel.saveAccommodation(Accommodation(0L, trip.id, "")))
        assertNotNull(viewModel.saveTravelDocument(TravelDocument(0L, trip.id, "")))
        assertNotNull(viewModel.saveEmergencyContact(EmergencyContact(0L, trip.id, "", phone = "")))
        assertNotNull(viewModel.saveTripBudget("RUB", 0.0))
    }

    @Test
    fun expensesAndPackingSupportCreateEditToggleDeleteAndValidation() {
        viewModel.saveExpense(ExpenseDraft("", -1.0))
        assertTrue(viewModel.uiState.value.feedback is UiFeedback.Error)
        viewModel.saveExpense(ExpenseDraft("Train", 1500.0))
        val expense = viewModel.uiState.value.expenses.single()
        viewModel.openEditExpenseDialog(expense)
        viewModel.saveExpense(ExpenseDraft("Updated train", 1750.0))
        assertEquals("Updated train", viewModel.uiState.value.expenses.single().title)
        assertEquals(1750.0, viewModel.uiState.value.expenses.single().amount, 0.001)
        viewModel.deleteExpense(viewModel.uiState.value.expenses.single())
        assertTrue(viewModel.uiState.value.expenses.isEmpty())

        val initialCount = viewModel.uiState.value.packing.size
        viewModel.addPackingItem("  Camera  ")
        assertEquals(initialCount + 1, viewModel.uiState.value.packing.size)
        val item = viewModel.uiState.value.packing.last()
        assertEquals("Camera", item.label)
        viewModel.openEditPackingDialog(item)
        viewModel.savePackingItem(" Lens ")
        val edited = viewModel.uiState.value.packing.last()
        assertEquals(item.id, edited.id)
        assertEquals("Lens", edited.label)
        viewModel.togglePackingItem(edited.id, true)
        assertTrue(viewModel.uiState.value.packing.first { it.id == edited.id }.packed)
        viewModel.removePackingItem(viewModel.uiState.value.packing.first { it.id == edited.id })
        assertFalse(viewModel.uiState.value.packing.any { it.id == edited.id })

        viewModel.savePackingItem(" ")
        assertTrue(viewModel.uiState.value.feedback is UiFeedback.Error)
    }

    @Test
    fun tripDeleteCanBeDismissedAndNoPendingDeleteIsSafe() {
        val trip = createTrip()
        viewModel.requestDeleteTrip(trip)
        viewModel.dismissDeleteTrip()
        assertNull(viewModel.uiState.value.tripPendingDelete)
        viewModel.confirmDeleteTrip()
        assertEquals(1, viewModel.uiState.value.trips.size)
        assertEquals(AppDestination.HOME, viewModel.uiState.value.currentDestination)
    }
}
