package com.volgatrail.app

import android.content.Context
import com.volgatrail.app.ui.state.AppDestination
import com.volgatrail.app.ui.state.PackingFilter
import com.volgatrail.app.ui.state.TripFilter
import com.volgatrail.app.ui.state.TripModuleType
import com.volgatrail.app.ui.state.VolgaTrailViewModel
import com.volgatrail.app.ui.theme.AccessibilitySettings
import com.volgatrail.app.ui.theme.AppearanceMode
import com.volgatrail.app.ui.theme.ThemePreferences
import com.volgatrail.app.ui.theme.VolgaTrailThemeId
import com.volgatrail.app.ui.state.UiFeedback
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
class VolgaTrailViewModelNavigationTest {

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
    fun secondaryScreensPreserveTheirOriginalReturnDestinations() {
        val store = LocalTripStore(context)
        val vm = VolgaTrailViewModel(store, ThemePreferences(context))
        try {
            vm.navigateTo(AppDestination.TRIPS)
            vm.openPrivacyPolicy()
            assertEquals(AppDestination.PRIVACY_POLICY, vm.uiState.value.currentDestination)
            assertEquals(AppDestination.TRIPS, vm.uiState.value.privacyReturnDestination)

            // Reopening the same legal screen must not replace its original return target.
            vm.openPrivacyPolicy()
            assertEquals(AppDestination.TRIPS, vm.uiState.value.privacyReturnDestination)
            vm.navigateBack()
            assertEquals(AppDestination.TRIPS, vm.uiState.value.currentDestination)

            vm.navigateTo(AppDestination.PACKING)
            vm.openAccessibilityStatement()
            assertEquals(AppDestination.PACKING, vm.uiState.value.accessibilityReturnDestination)
            vm.openAccessibilityStatement()
            assertEquals(AppDestination.PACKING, vm.uiState.value.accessibilityReturnDestination)
            vm.navigateBack()
            assertEquals(AppDestination.PACKING, vm.uiState.value.currentDestination)

            vm.navigateTo(AppDestination.EXPENSES)
            vm.openAccessibilitySettings()
            assertEquals(AppDestination.EXPENSES, vm.uiState.value.accessibilitySettingsReturnDestination)
            vm.openAccessibilitySettings()
            assertEquals(AppDestination.EXPENSES, vm.uiState.value.accessibilitySettingsReturnDestination)
            vm.navigateBack()
            assertEquals(AppDestination.EXPENSES, vm.uiState.value.currentDestination)
        } finally {
            store.close()
        }
    }

    @Test
    fun backNavigationUnwindsTripModuleAndDetailBeforeReturningToPrimaryScreen() {
        val store = LocalTripStore(context)
        val vm = VolgaTrailViewModel(store, ThemePreferences(context))
        try {
            vm.navigateTo(AppDestination.TRIPS)
            vm.openTripDetail(Long.MAX_VALUE)
            assertNull(vm.uiState.value.selectedTripId)

            vm.saveTrip(TripDraft("Navigation trip", "Kazan", "2026-08-01", "2026-08-03", ""))
            val trip = vm.uiState.value.trips.single()
            vm.openTripDetail(trip.id)
            assertEquals(trip.id, vm.uiState.value.selectedTripId)
            assertEquals(AppDestination.TRIP_DETAIL, vm.uiState.value.currentDestination)

            vm.openTripModule(TripModuleType.ITINERARY)
            assertEquals(AppDestination.TRIP_MODULE, vm.uiState.value.currentDestination)
            assertEquals(TripModuleType.ITINERARY, vm.uiState.value.selectedTripModule)

            vm.navigateBack()
            assertEquals(AppDestination.TRIP_DETAIL, vm.uiState.value.currentDestination)
            assertNull(vm.uiState.value.selectedTripModule)

            vm.navigateBack()
            assertEquals(AppDestination.TRIPS, vm.uiState.value.currentDestination)
            assertNull(vm.uiState.value.selectedTripId)

            vm.navigateTo(AppDestination.APPEARANCE)
            vm.navigateBack()
            assertEquals(AppDestination.TRIPS, vm.uiState.value.currentDestination)

            vm.navigateTo(AppDestination.GUIDES)
            vm.navigateBack()
            assertEquals(AppDestination.HOME, vm.uiState.value.currentDestination)
            vm.navigateBack()
            assertEquals(AppDestination.HOME, vm.uiState.value.currentDestination)
        } finally {
            store.close()
        }
    }

    @Test
    fun expenseTripShortcutLoadsOnlyTheRequestedTripAndRecentAccessIsUniqueAndBounded() {
        val store = LocalTripStore(context)
        val vm = VolgaTrailViewModel(store, ThemePreferences(context))
        try {
            vm.saveTrip(TripDraft("First trip", "Kazan", "2026-08-01", "2026-08-03", ""))
            val first = vm.uiState.value.trips.single()
            vm.saveTrip(TripDraft("Second trip", "Perm", "2026-08-04", "2026-08-06", ""))
            val second = vm.uiState.value.trips.first { it.name == "Second trip" }

            vm.recordTripAccess(first.id)
            vm.recordTripAccess(first.id)
            vm.recordTripAccess(Long.MAX_VALUE)
            assertEquals(first.id, vm.uiState.value.recentTripIds.first())
            assertEquals(vm.uiState.value.recentTripIds.size, vm.uiState.value.recentTripIds.distinct().size)
            assertTrue(vm.uiState.value.recentTripIds.all { id -> vm.uiState.value.trips.any { it.id == id } })

            vm.openExpensesForTrip(second.id)
            assertEquals(AppDestination.EXPENSES, vm.uiState.value.currentDestination)
            assertEquals(second.id, vm.uiState.value.expenseTripFilterId)
            assertEquals(second.id, vm.uiState.value.selectedTripId)
            assertEquals(second.id, vm.uiState.value.tripDetail?.tripId)

            vm.clearExpenseTripFilter()
            assertNull(vm.uiState.value.expenseTripFilterId)

            vm.openExpensesForTrip(Long.MAX_VALUE)
            assertEquals(Long.MAX_VALUE, vm.uiState.value.expenseTripFilterId)
            assertNull(vm.uiState.value.tripDetail)
            assertEquals(second.id, vm.uiState.value.selectedTripId)
        } finally {
            store.close()
        }
    }

    @Test
    fun preferenceFiltersAndDialogTransitionsUpdateStateAndPersistLocally() {
        val store = LocalTripStore(context)
        val prefs = ThemePreferences(context)
        val vm = VolgaTrailViewModel(store, prefs)
        try {
            vm.setLanguage(true)
            assertTrue(vm.uiState.value.english)
            vm.setLanguage(true) // Same-value update is intentionally a no-op.
            vm.setThemeId(VolgaTrailThemeId.WHITE_NIGHTS)
            vm.setAppearanceMode(AppearanceMode.DARK)
            vm.updateAccessibilitySettings {
                it.copy(highContrast = true, reducedMotion = true, enhancedFocusOutlines = true)
            }
            vm.stepTextScale(deltaSteps = 2, systemFontScale = 1.0f)
            assertEquals(110, vm.uiState.value.accessibilitySettings.textScalePercent)
            vm.resetTextScaleToSystem()
            assertNull(vm.uiState.value.accessibilitySettings.textScalePercent)
            assertTrue(vm.uiState.value.accessibilitySettings.highContrast)

            vm.setTripFilter(TripFilter.COMPLETED)
            vm.setTripSearchQuery("Volga")
            vm.setGuideQuery("museum")
            vm.setPackingFilter(PackingFilter.PACKED)
            assertEquals(TripFilter.COMPLETED, vm.uiState.value.tripFilter)
            assertEquals("Volga", vm.uiState.value.tripSearchQuery)
            assertEquals("museum", vm.uiState.value.guideQuery)
            assertEquals(PackingFilter.PACKED, vm.uiState.value.packingFilter)

            vm.openNewTripDialog("Yaroslavl")
            assertTrue(vm.uiState.value.showTripDialog)
            assertEquals("Yaroslavl", vm.uiState.value.plannedDestination)
            vm.dismissTripDialog()
            assertFalse(vm.uiState.value.showTripDialog)
            assertNull(vm.uiState.value.plannedDestination)

            vm.openNewExpenseDialog(preselectedTripId = 42L)
            assertTrue(vm.uiState.value.showExpenseDialog)
            assertEquals(42L, vm.uiState.value.preselectedExpenseTripId)
            vm.dismissExpenseDialog()
            assertFalse(vm.uiState.value.showExpenseDialog)
            assertNull(vm.uiState.value.preselectedExpenseTripId)

            vm.openPackingDialog()
            assertTrue(vm.uiState.value.showPackingDialog)
            vm.dismissPackingDialog()
            assertFalse(vm.uiState.value.showPackingDialog)

            vm.showInfoMessage("Local-only status")
            assertTrue(vm.uiState.value.feedback is UiFeedback.Success)
            vm.clearFeedback()
            assertNull(vm.uiState.value.feedback)
        } finally {
            store.close()
        }

        val reloadedStore = LocalTripStore(context)
        try {
            val reloaded = VolgaTrailViewModel(reloadedStore, ThemePreferences(context))
            assertTrue(reloaded.uiState.value.english)
            assertEquals(VolgaTrailThemeId.WHITE_NIGHTS, reloaded.uiState.value.themeId)
            assertEquals(AppearanceMode.DARK, reloaded.uiState.value.appearanceMode)
            assertTrue(reloaded.uiState.value.accessibilitySettings.highContrast)
            assertTrue(reloaded.uiState.value.accessibilitySettings.reducedMotion)
            assertTrue(reloaded.uiState.value.accessibilitySettings.enhancedFocusOutlines)
            assertNull(reloaded.uiState.value.accessibilitySettings.textScalePercent)
        } finally {
            reloadedStore.close()
        }
    }
}
