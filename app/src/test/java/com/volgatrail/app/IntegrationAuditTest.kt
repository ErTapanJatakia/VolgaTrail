package com.volgatrail.app

import android.content.Context
import android.net.Uri
import android.os.Looper
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import com.volgatrail.app.ui.state.TripModuleType
import com.volgatrail.app.ui.state.UiFeedback
import com.volgatrail.app.ui.state.VolgaTrailViewModel
import com.volgatrail.app.ui.theme.AppearanceMode
import com.volgatrail.app.ui.theme.ThemePreferences
import com.volgatrail.app.ui.theme.VolgaTrailThemeId
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import javax.crypto.AEADBadTagException

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class IntegrationAuditTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        context.deleteDatabase(VolgaTrailDatabaseHelper.DATABASE_NAME)
        context.getSharedPreferences("volgatrail_appearance", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }

    @After
    fun tearDown() {
        context.deleteDatabase(VolgaTrailDatabaseHelper.DATABASE_NAME)
        context.getSharedPreferences("volgatrail_appearance", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }

    @Test
    fun emptyDatabaseInitializesCleanlyWithHealthyIntegrityAndDefaultPacking() {
        val store = LocalTripStore(context)
        val prefs = ThemePreferences(context)
        val vm = VolgaTrailViewModel(store, prefs)
        try {
            val state = vm.uiState.value
            assertTrue(state.trips.isEmpty())
            assertTrue(state.expenses.isEmpty())
            assertEquals(5, state.packing.size)
            assertEquals(VolgaTrailThemeId.WHITE_NIGHTS, state.themeId)
            assertEquals(AppearanceMode.SYSTEM, state.appearanceMode)
            assertTrue(store.verifyDatabaseIntegrity().isHealthy)
        } finally {
            store.close()
        }
    }

    @Test
    fun crossTripModuleCreationProducesUniqueIdsWithoutPkCollisions() {
        val store = LocalTripStore(context)
        val prefs = ThemePreferences(context)
        val vm = VolgaTrailViewModel(store, prefs)
        try {
            vm.saveTrip(TripDraft("Trip A", "Kazan", "2026-06-01", "2026-06-05", "Notes A"))
            vm.saveTrip(TripDraft("Trip B", "Sochi", "2026-07-01", "2026-07-05", "Notes B"))
            val tripA = vm.uiState.value.trips.first { it.name == "Trip A" }
            val tripB = vm.uiState.value.trips.first { it.name == "Trip B" }

            // Create every trip-owned module record back-to-back on Trip A.
            vm.openTripDetail(tripA.id)
            assertNull(vm.saveItineraryEvent(ItineraryEvent(0, tripA.id, "Kremlin Walk", "2026-06-02")))
            assertNull(vm.saveTravelSegment(TravelSegment(0, tripA.id, TravelSegmentType.TRAIN, "RZD", "Moscow", "Kazan")))
            assertNull(vm.saveAccommodation(Accommodation(0, tripA.id, "Hotel A")))
            assertNull(vm.saveTravelDocument(TravelDocument(0, tripA.id, "Ticket A")))
            assertNull(vm.saveEmergencyContact(EmergencyContact(0, tripA.id, "Contact A", phone = "+79001112233")))
            assertNull(vm.saveTripBudget("RUB", 45000.0))

            // Create matching records on Trip B immediately in the same session/millisecond.
            vm.openTripDetail(tripB.id)
            assertNull(vm.saveItineraryEvent(ItineraryEvent(0, tripB.id, "Rosa Khutor", "2026-07-02")))
            assertNull(vm.saveTravelSegment(TravelSegment(0, tripB.id, TravelSegmentType.FLIGHT, "Aeroflot", "Moscow", "Sochi")))
            assertNull(vm.saveAccommodation(Accommodation(0, tripB.id, "Hotel B")))
            assertNull(vm.saveTravelDocument(TravelDocument(0, tripB.id, "Ticket B")))
            assertNull(vm.saveEmergencyContact(EmergencyContact(0, tripB.id, "Contact B", phone = "+79004445566")))
            assertNull(vm.saveTripBudget("RUB", 70000.0))

            val eventsA = store.loadItinerary(tripA.id)
            val eventsB = store.loadItinerary(tripB.id)
            val segmentsA = store.loadTravelSegments(tripA.id)
            val segmentsB = store.loadTravelSegments(tripB.id)
            val staysA = store.loadAccommodations(tripA.id)
            val staysB = store.loadAccommodations(tripB.id)
            val docsA = store.loadTravelDocuments(tripA.id)
            val docsB = store.loadTravelDocuments(tripB.id)
            val contactsA = store.loadEmergencyContacts(tripA.id)
            val contactsB = store.loadEmergencyContacts(tripB.id)
            val budgetA = store.loadTripBudget(tripA.id)
            val budgetB = store.loadTripBudget(tripB.id)

            assertEquals(1, eventsA.size)
            assertEquals(1, eventsB.size)
            assertNotEquals(eventsA.single().id, eventsB.single().id)
            assertNotEquals(segmentsA.single().id, segmentsB.single().id)
            assertNotEquals(staysA.single().id, staysB.single().id)
            assertNotEquals(docsA.single().id, docsB.single().id)
            assertNotEquals(contactsA.single().id, contactsB.single().id)
            assertNotNull(budgetA)
            assertNotNull(budgetB)
            assertNotEquals(budgetA!!.id, budgetB!!.id)

            // Verify openExpensesForTrip refreshes tripDetail so ExpensesScreen shows matching budget.
            vm.openTripDetail(tripA.id)
            assertEquals(tripA.id, vm.uiState.value.tripDetail?.tripId)
            vm.openExpensesForTrip(tripB.id)
            assertEquals(tripB.id, vm.uiState.value.expenseTripFilterId)
            assertEquals(tripB.id, vm.uiState.value.tripDetail?.tripId)
            assertEquals(70000.0, vm.uiState.value.tripDetail?.budget?.plannedAmount ?: 0.0, 0.001)

            // Verify opening expenses for a non-existent trip ID never exposes another trip's detail.
            vm.openExpensesForTrip(999999L)
            assertNull(vm.uiState.value.tripDetail)
            assertTrue(store.verifyDatabaseIntegrity().isHealthy)
        } finally {
            store.close()
        }
    }

    @Test
    fun allUserDataAndPreferencesPersistAcrossStoreAndViewModelRestart() {
        val store1 = LocalTripStore(context)
        val prefs1 = ThemePreferences(context)
        val vm1 = VolgaTrailViewModel(store1, prefs1)
        val tripId: Long
        val customItemLabel = "Термос / Thermos"

        vm1.setLanguage(true)
        vm1.setThemeId(VolgaTrailThemeId.BAIKAL_ICE)
        vm1.setAppearanceMode(AppearanceMode.DARK)
        vm1.saveTrip(TripDraft("Baikal Winter", "Irkutsk", "2027-02-10", "2027-02-16", "Ice tour"))
        tripId = vm1.uiState.value.trips.single().id
        vm1.openTripDetail(tripId)
        vm1.openTripModule(TripModuleType.ITINERARY)
        assertNull(vm1.saveItineraryEvent(ItineraryEvent(0, tripId, "Olkhon Island", "2027-02-12", "09:00", "17:00")))
        assertNull(vm1.saveTripBudget("RUB", 90000.0))
        vm1.saveExpense(ExpenseDraft("Hovercraft", 12500.5, tripId))
        vm1.savePackingItem("Thermos")
        val added = vm1.uiState.value.packing.first { it.label == "Thermos" }
        vm1.openEditPackingDialog(added)
        vm1.savePackingItem(customItemLabel)
        vm1.togglePackingItem(added.id, true)
        store1.close()

        // Simulate process/app restart with brand-new instances.
        val store2 = LocalTripStore(context)
        val prefs2 = ThemePreferences(context)
        val vm2 = VolgaTrailViewModel(store2, prefs2)
        try {
            val state = vm2.uiState.value
            assertTrue(state.english)
            assertEquals(VolgaTrailThemeId.BAIKAL_ICE, state.themeId)
            assertEquals(AppearanceMode.DARK, state.appearanceMode)
            assertEquals(1, state.trips.size)
            assertEquals("Baikal Winter", state.trips.single().name)
            assertEquals(1, state.expenses.size)
            assertEquals(12500.5, state.expenses.single().amount, 0.001)
            val persistedItem = state.packing.first { it.id == added.id }
            assertEquals(customItemLabel, persistedItem.label)
            assertTrue(persistedItem.packed)
            assertEquals(1, state.tripModuleCounts[tripId]?.events)
            assertTrue(state.tripModuleCounts[tripId]?.hasBudget == true)
        } finally {
            store2.close()
        }
    }

    @Test
    fun deletingTripCascadesOwnedModulesDetachesExpensesAndPreservesOtherTrips() {
        val store = LocalTripStore(context)
        val prefs = ThemePreferences(context)
        val vm = VolgaTrailViewModel(store, prefs)
        try {
            vm.saveTrip(TripDraft("Trip Alpha", "Suzdal", "2026-08-01", "2026-08-03", ""))
            vm.saveTrip(TripDraft("Trip Beta", "Vladimir", "2026-08-04", "2026-08-06", ""))
            val alpha = vm.uiState.value.trips.first { it.name == "Trip Alpha" }
            val beta = vm.uiState.value.trips.first { it.name == "Trip Beta" }

            vm.openTripDetail(alpha.id)
            assertNull(vm.saveItineraryEvent(ItineraryEvent(0, alpha.id, "Alpha Event", "2026-08-02")))
            assertNull(vm.saveTravelSegment(TravelSegment(0, alpha.id, TravelSegmentType.BUS, origin = "Moscow", destination = "Suzdal")))
            assertNull(vm.saveAccommodation(Accommodation(0, alpha.id, "Alpha Inn")))
            assertNull(vm.saveTravelDocument(TravelDocument(0, alpha.id, "Alpha Pass")))
            assertNull(vm.saveEmergencyContact(EmergencyContact(0, alpha.id, "Alpha Help", phone = "112")))
            assertNull(vm.saveTripBudget("RUB", 15000.0))
            vm.saveExpense(ExpenseDraft("Alpha Meal", 2200.0, alpha.id))

            vm.openTripDetail(beta.id)
            assertNull(vm.saveItineraryEvent(ItineraryEvent(0, beta.id, "Beta Event", "2026-08-05")))
            vm.saveExpense(ExpenseDraft("Beta Ticket", 1800.0, beta.id))

            // Delete Trip Alpha while Trip Alpha is open.
            vm.openTripDetail(alpha.id)
            vm.requestDeleteTrip(alpha)
            vm.confirmDeleteTrip()

            assertEquals(listOf(beta.id), vm.uiState.value.trips.map { it.id })
            assertTrue(store.loadItinerary(alpha.id).isEmpty())
            assertTrue(store.loadTravelSegments(alpha.id).isEmpty())
            assertTrue(store.loadAccommodations(alpha.id).isEmpty())
            assertTrue(store.loadTravelDocuments(alpha.id).isEmpty())
            assertTrue(store.loadEmergencyContacts(alpha.id).isEmpty())
            assertNull(store.loadTripBudget(alpha.id))

            // Alpha expense preserved with tripId = null; Beta data untouched.
            val alphaExpense = vm.uiState.value.expenses.first { it.title == "Alpha Meal" }
            assertNull(alphaExpense.tripId)
            val betaExpense = vm.uiState.value.expenses.first { it.title == "Beta Ticket" }
            assertEquals(beta.id, betaExpense.tripId)
            assertEquals(1, store.loadItinerary(beta.id).size)
            assertTrue(store.verifyDatabaseIntegrity().isHealthy)
        } finally {
            store.close()
        }
    }

    @Test
    fun backupImportClearsStaleIntegrityReportHandlesWrongPassphraseAndRollsBackMalformedFile() {
        val store = LocalTripStore(context)
        val prefs = ThemePreferences(context)
        val vm = VolgaTrailViewModel(store, prefs)
        val encryptedFile = File.createTempFile("volgatrail-test-", ".vtb1", context.cacheDir)
        val malformedFile = File.createTempFile("volgatrail-bad-", ".json", context.cacheDir)
        try {
            vm.setLanguage(true)
            vm.saveTrip(TripDraft("Original Trip", "Volgograd", "2026-09-01", "2026-09-04", "Keep me"))
            val encryptedOut = ByteArrayOutputStream()
            store.exportEncryptedTo(encryptedOut, "StrongPass!42".toCharArray())
            encryptedFile.writeBytes(encryptedOut.toByteArray())

            // Direct encrypted decrypt with wrong passphrase raises AEADBadTagException.
            var sawAead = false
            try {
                store.importEncryptedFrom(ByteArrayInputStream(encryptedOut.toByteArray()), "WrongPass!99".toCharArray())
            } catch (_: AEADBadTagException) {
                sawAead = true
            }
            assertTrue("Expected AEADBadTagException for wrong passphrase", sawAead)

            // Malformed backup import rolls back atomically leaving existing trip intact.
            malformedFile.writeText("{invalid json")
            vm.importBackup(context.contentResolver, Uri.fromFile(malformedFile), null)
            waitUntil { !vm.uiState.value.isBackupBusy && vm.uiState.value.feedback is UiFeedback.Error }
            assertEquals("Original Trip", vm.uiState.value.trips.single().name)

            // Run integrity check so lastIntegrityReport is populated.
            vm.runDatabaseIntegrityCheck()
            waitUntil { !vm.uiState.value.isBackupBusy && vm.uiState.value.lastIntegrityReport != null }
            assertTrue(vm.uiState.value.lastIntegrityReport!!.isHealthy)

            // Wrong passphrase via ViewModel shows clear bilingual message (never raw null/Tag mismatch).
            vm.clearFeedback()
            vm.importBackup(context.contentResolver, Uri.fromFile(encryptedFile), "WrongPass!99".toCharArray())
            waitUntil { !vm.uiState.value.isBackupBusy && vm.uiState.value.feedback is UiFeedback.Error }
            val wrongPassMsg = (vm.uiState.value.feedback as UiFeedback.Error).message
            assertTrue("Expected clear passphrase error, got: $wrongPassMsg", wrongPassMsg.contains("Wrong passphrase"))
            assertTrue("Integrity report should remain untouched on failed import", vm.uiState.value.lastIntegrityReport != null)

            // Mutate DB then restore valid encrypted backup — stale integrity report must be cleared.
            vm.saveTrip(TripDraft("Extra Trip", "Samara", "2026-10-01", "2026-10-02", ""))
            assertEquals(2, vm.uiState.value.trips.size)
            vm.clearFeedback()
            vm.importBackup(context.contentResolver, Uri.fromFile(encryptedFile), "StrongPass!42".toCharArray())
            waitUntil { !vm.uiState.value.isBackupBusy && vm.uiState.value.feedback is UiFeedback.Success }
            assertNull("Stale integrity report must be cleared after import", vm.uiState.value.lastIntegrityReport)
            assertEquals(listOf("Original Trip"), vm.uiState.value.trips.map { it.name })
        } finally {
            encryptedFile.delete()
            malformedFile.delete()
            store.close()
        }
    }

    @Test
    fun contextFactoryCreatesWorkingViewModelAndClosesStoreOnClear() {
        val vmStore = ViewModelStore()
        val provider = ViewModelProvider(vmStore, VolgaTrailViewModel.Factory(context))
        val vm = provider[VolgaTrailViewModel::class.java]
        vm.saveTrip(TripDraft("Factory Trip", "Perm", "2026-11-01", "2026-11-02", ""))
        assertEquals(1, vm.uiState.value.trips.size)

        // Calling Factory-backed ViewModelProvider again returns the same instance.
        val vmAgain = provider[VolgaTrailViewModel::class.java]
        assertTrue(vm === vmAgain)
        vmStore.clear()

        // Data persisted via Factory-managed store survives clearing ViewModelStore.
        val verifyStore = LocalTripStore(context)
        try {
            assertEquals("Factory Trip", verifyStore.loadTrips().single().name)
        } finally {
            verifyStore.close()
        }
    }

    private fun waitUntil(timeoutMs: Long = 5000L, condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            if (condition()) return
            Thread.sleep(20L)
        }
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        assertTrue("Timed out waiting for async ViewModel state transition", condition())
    }
}
