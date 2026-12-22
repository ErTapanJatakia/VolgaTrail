package com.volgatrail.app

import android.content.Context
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class LocalTripStoreTest {
    private lateinit var context: Context
    private lateinit var store: LocalTripStore

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        context.deleteDatabase("volgatrail.db")
        context.getSharedPreferences("volgatrail_local", Context.MODE_PRIVATE)
            .edit().clear().commit()
        store = LocalTripStore(context)
    }

    @After
    fun tearDown() {
        context.deleteDatabase("volgatrail.db")
        context.getSharedPreferences("volgatrail_local", Context.MODE_PRIVATE)
            .edit().clear().commit()
    }

    @Test
    fun tripEditsPreserveLinkedExpensesAndTripRemovalDetachesThem() {
        val trip = Trip(1L, "Volga weekend", "Kazan", "", "", "Initial note", listOf("Kremlin"))
        store.saveTrips(listOf(trip))
        store.saveExpenses(listOf(Expense(10L, "Train", 2500.0, trip.id)))

        store.saveTrips(listOf(trip.copy(notes = "Updated note")))

        assertEquals("Updated note", store.loadTrips().single().notes)
        assertEquals(1L, store.loadExpenses().single().tripId)

        store.saveTrips(emptyList())

        assertEquals(null, store.loadExpenses().single().tripId)
    }

    @Test
    fun packingAndLanguagePreferencesPersistInSqlite() {
        store.savePacking(listOf(PackingItem(1L, "Passport", true)))
        store.saveEnglish(true)

        val reopenedStore = LocalTripStore(context)

        assertTrue(reopenedStore.hasSavedPackingList())
        assertEquals(listOf(PackingItem(1L, "Passport", true)), reopenedStore.loadPacking())
        assertTrue(reopenedStore.loadEnglish())
    }

    @Test
    fun legacySharedPreferencesAreMigratedOnFirstDatabaseCreation() {
        val legacy = context.getSharedPreferences("volgatrail_local", Context.MODE_PRIVATE)
        legacy.edit()
            .putString(
                "trips",
                """[{"id":7,"name":"Old trip","destination":"Sochi","start":"2026-08-01","end":"2026-08-03","notes":"Legacy note","stops":["Beach"]}]"""
            )
            .putString(
                "expenses",
                """[{"id":8,"title":"Hotel","amount":4200.0,"tripId":7}]"""
            )
            .putString(
                "packing",
                """[{"id":9,"label":"Tickets","packed":true}]"""
            )
            .putBoolean("english", true)
            .commit()

        val migrated = LocalTripStore(context)

        assertEquals("Old trip", migrated.loadTrips().single().name)
        assertEquals(listOf("Beach"), migrated.loadTrips().single().itineraryStops)
        assertEquals(7L, migrated.loadExpenses().single().tripId)
        assertEquals(PackingItem(9L, "Tickets", true), migrated.loadPacking().single())
        assertTrue(migrated.loadEnglish())
        assertTrue(migrated.hasSavedPackingList())
    }

    @Test
    fun newInstallationDoesNotClaimThatAnEmptyPackingListWasSaved() {
        assertFalse(store.hasSavedPackingList())
        assertTrue(store.loadPacking().isEmpty())
    }
}
