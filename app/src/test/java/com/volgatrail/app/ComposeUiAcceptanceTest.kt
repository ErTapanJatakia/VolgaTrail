package com.volgatrail.app

import android.content.Context
import android.content.ClipboardManager
import android.content.Intent
import android.Manifest
import android.content.pm.PackageManager
import android.os.Looper
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ComposeUiAcceptanceTest {

    private val composeRule = createAndroidComposeRule<MainActivity>()

    private val clearStateRule = object : ExternalResource() {
        override fun before() {
            resetLocalState()
        }

        override fun after() {
            resetLocalState()
        }
    }

    @get:Rule
    val ruleChain: RuleChain = RuleChain.outerRule(clearStateRule).around(composeRule)

    private fun resetLocalState() {
        val context = RuntimeEnvironment.getApplication()
        context.deleteDatabase(VolgaTrailDatabaseHelper.DATABASE_NAME)
        context.getSharedPreferences("volgatrail_appearance", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }

    private fun readTrips(): List<Trip> =
        LocalTripStore(RuntimeEnvironment.getApplication()).use { it.loadTrips() }

    private fun readPacking(): List<PackingItem> =
        LocalTripStore(RuntimeEnvironment.getApplication()).use { it.loadPacking() }

    private fun dismissLaunchSplash() {
        composeRule.waitForIdle()
        val hasSplash = composeRule.onAllNodes(androidx.compose.ui.test.hasTestTag("branded_splash_continue_button"))
            .fetchSemanticsNodes()
            .isNotEmpty()
        if (hasSplash) {
            composeRule.onNodeWithTag("branded_splash_continue_button").performClick()
            composeRule.waitForIdle()
        }
    }


    @Test
    fun scaffoldContentRemainsInsideSystemNavigationSafeArea() {
        dismissLaunchSplash()
        val rootBounds = composeRule.onRoot().fetchSemanticsNode().boundsInRoot
        val contentBounds = composeRule.onNodeWithTag("scaffold_safe_content")
            .fetchSemanticsNode()
            .boundsInRoot
        val rootInsets = ViewCompat.getRootWindowInsets(
            composeRule.activity.window.decorView
        )
        val density = composeRule.activity.resources.displayMetrics.density
        val statusInsetDp = (rootInsets
            ?.getInsets(WindowInsetsCompat.Type.statusBars())?.top ?: 0) / density
        val navigationInsetDp = (rootInsets
            ?.getInsets(WindowInsetsCompat.Type.navigationBars())?.bottom ?: 0) / density

        assertTrue(
            "Scaffold content must start below the status bar",
            contentBounds.top >= rootBounds.top + statusInsetDp - 1f
        )
        assertTrue(
            "Scaffold content must remain above the system navigation/gesture area",
            contentBounds.bottom <= rootBounds.bottom - navigationInsetDp + 1f
        )
    }

    @Test
    fun dashboardEmptyTripsValidationCreateEditAndDeleteFlow() {
        dismissLaunchSplash()
        // Initial empty dashboard CTA is visible and reachable.
        composeRule.onNodeWithTag("dashboard_create_first_trip_button")
            .performScrollTo()
            .assertIsDisplayed()

        // Navigate to Trips tab and verify empty trips state.
        composeRule.onNodeWithTag("nav_trips").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("trips_empty_action")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()

        // Validation error appears when saving blank trip.
        composeRule.onNodeWithTag("trip_save_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNode(hasText("Укажите название поездки", substring = true))
            .performScrollTo()
            .assertIsDisplayed()

        // Create a valid trip via UI dialog.
        composeRule.onNodeWithTag("trip_name_input")
            .performScrollTo()
            .performTextReplacement("Казань на выходные")
        composeRule.onNodeWithTag("trip_destination_input")
            .performScrollTo()
            .performTextReplacement("Казань")
        composeRule.onNodeWithTag("trip_start_date_input")
            .performScrollTo()
            .performTextReplacement("2027-06-10")
        composeRule.onNodeWithTag("trip_end_date_input")
            .performScrollTo()
            .performTextReplacement("2027-06-12")
        composeRule.onNodeWithTag("trip_save_button").performClick()
        composeRule.waitForIdle()

        val trips = readTrips()
        assertTrue("Expected 1 trip after saving via UI, got $trips", trips.size == 1)
        val createdTrip = trips.single()
        composeRule.onNodeWithTag("trip_card_${createdTrip.id}")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeRule.waitForIdle()

        // Share and copy actions are available on the trip detail screen.
        composeRule.onNodeWithTag("trip_detail_share_itinerary_button")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("trip_detail_copy_itinerary_button")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeRule.waitForIdle()
        val copiedItinerary = RuntimeEnvironment.getApplication()
            .getSystemService(ClipboardManager::class.java)
            ?.primaryClip
            ?.getItemAt(0)
            ?.coerceToText(RuntimeEnvironment.getApplication())
            ?.toString()
            .orEmpty()
        assertTrue("Copied itinerary should include trip name", copiedItinerary.contains("Казань на выходные"))
        assertTrue("Copied itinerary should include destination", copiedItinerary.contains("Казань"))

        // Edit trip title from Trip Detail.
        composeRule.onNodeWithTag("trip_detail_edit_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("trip_name_input")
            .performScrollTo()
            .performTextReplacement("Казань 2027")
        composeRule.onNodeWithTag("trip_save_button").performClick()
        composeRule.waitForIdle()
        assertTrue(
            composeRule.onAllNodes(hasText("Казань 2027"))
                .fetchSemanticsNodes()
                .isNotEmpty()
        )

        // Delete trip with confirmation dialog.
        composeRule.onNodeWithTag("trip_detail_delete_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("confirm_delete_trip_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("trips_empty_action")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun tripModulesNavigationAndCrudWorkEndToEndThroughComposeUi() {
        dismissLaunchSplash()
        composeRule.onNodeWithTag("dashboard_create_first_trip_button")
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithTag("trip_name_input")
            .performScrollTo()
            .performTextReplacement("Волжский тур")
        composeRule.onNodeWithTag("trip_destination_input")
            .performScrollTo()
            .performTextReplacement("Самара")
        composeRule.onNodeWithTag("trip_start_date_input")
            .performScrollTo()
            .performTextReplacement("2027-07-01")
        composeRule.onNodeWithTag("trip_end_date_input")
            .performScrollTo()
            .performTextReplacement("2027-07-05")
        composeRule.onNodeWithTag("trip_save_button").performClick()
        composeRule.waitForIdle()

        val trips = readTrips()
        assertTrue("Expected 1 trip after saving via UI, got $trips", trips.size == 1)
        val trip = trips.single()
        composeRule.onNodeWithTag("nav_trips").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("trip_card_${trip.id}").performScrollTo().performClick()
        composeRule.waitForIdle()

        // Itinerary CRUD
        composeRule.onNodeWithTag("trip_module_itinerary").performScrollTo().performClick()
        composeRule.onNodeWithTag("module_add_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("event_title_input")
            .performScrollTo()
            .performTextReplacement("Набережная")
        composeRule.onNodeWithTag("event_date_input")
            .performScrollTo()
            .performTextReplacement("2027-07-02")
        composeRule.onNodeWithTag("event_save_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNode(hasText("Набережная")).assertIsDisplayed()
        composeRule.onNodeWithTag("itinerary_export_calendar_button")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeRule.waitForIdle()
        val calendarChooser = requireNotNull(Shadows.shadowOf(composeRule.activity).nextStartedActivity)
        val calendarShare = requireNotNull(calendarChooser.getParcelableExtra<Intent>(Intent.EXTRA_INTENT))
        assertEquals("text/calendar", calendarShare.type)
        assertTrue(calendarShare.getStringExtra(Intent.EXTRA_TEXT).orEmpty().contains("SUMMARY:Набережная"))
        composeRule.onNodeWithTag("top_bar_back_button").performClick()

        // Travel segments CRUD
        composeRule.onNodeWithTag("trip_module_segments").performScrollTo().performClick()
        composeRule.onNodeWithTag("module_add_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("segment_origin_input")
            .performScrollTo()
            .performTextReplacement("Москва")
        composeRule.onNodeWithTag("segment_destination_input")
            .performScrollTo()
            .performTextReplacement("Самара")
        composeRule.onNodeWithTag("segment_save_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNode(hasText("Москва", substring = true)).assertIsDisplayed()
        composeRule.onNodeWithTag("top_bar_back_button").performClick()

        // Accommodation CRUD
        composeRule.onNodeWithTag("trip_module_accommodations").performScrollTo().performClick()
        composeRule.onNodeWithTag("module_add_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("stay_name_input")
            .performScrollTo()
            .performTextReplacement("Отель Волга")
        composeRule.onNodeWithTag("stay_save_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNode(hasText("Отель Волга")).assertIsDisplayed()
        composeRule.onNodeWithTag("top_bar_back_button").performClick()

        // Emergency contact CRUD
        composeRule.onNodeWithTag("trip_module_contacts").performScrollTo().performClick()
        composeRule.onNodeWithTag("module_add_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("contact_name_input")
            .performScrollTo()
            .performTextReplacement("Администратор")
        composeRule.onNodeWithTag("contact_phone_input")
            .performScrollTo()
            .performTextReplacement("+78461234567")
        composeRule.onNodeWithTag("contact_save_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNode(hasText("Администратор")).assertIsDisplayed()
        val savedContact = LocalTripStore(RuntimeEnvironment.getApplication()).use {
            it.loadEmergencyContacts(trip.id).single()
        }
        composeRule.onNodeWithTag("contact_copy_${savedContact.id}")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("contact_dial_${savedContact.id}")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeRule.waitForIdle()
        val dialIntent = Shadows.shadowOf(composeRule.activity).nextStartedActivity
        assertEquals("Emergency contact action should open the dialer, not place a call", Intent.ACTION_DIAL, dialIntent.action)
        assertEquals("+78461234567", dialIntent.data?.schemeSpecificPart)
        val requestedPermissions = RuntimeEnvironment.getApplication().packageManager
            .getPackageInfo(
                RuntimeEnvironment.getApplication().packageName,
                PackageManager.GET_PERMISSIONS
            )
            .requestedPermissions
            .orEmpty()
        assertFalse(
            "Dialer handoff must not request direct-call permission",
            requestedPermissions.contains(Manifest.permission.CALL_PHONE)
        )
        composeRule.onNodeWithTag("top_bar_back_button").performClick()

        // Budget CRUD + navigation to filtered Expenses screen
        composeRule.onNodeWithTag("trip_module_budget").performScrollTo().performClick()
        composeRule.onNodeWithTag("budget_set_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("budget_amount_input")
            .performScrollTo()
            .performTextReplacement("55000")
        composeRule.onNodeWithTag("budget_save_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("budget_summary_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("budget_open_expenses_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("expense_trip_filter_chip").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun packingChecklistThemeLanguageAccessibilityAndBackupEntryPoints() {
        dismissLaunchSplash()
        // Top bar title and sections expose heading semantics; language toggle has descriptive contentDescription.
        assertTrue(
            composeRule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
                .fetchSemanticsNodes()
                .isNotEmpty()
        )
        composeRule.onNode(hasContentDescription("Переключить язык на английский")).assertExists()

        // Packing checklist add & toggle with checkbox semantics.
        composeRule.onNodeWithTag("nav_packing").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("packing_add_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("packing_label_input").performTextReplacement("Фонарик")
        composeRule.onNodeWithTag("packing_save_button").performClick()
        composeRule.waitForIdle()
        val packing = readPacking()
        val added = packing.firstOrNull { it.label == "Фонарик" }
        assertTrue("Expected packing item 'Фонарик' in $packing", added != null)
        composeRule.onNodeWithTag("packing_row_${added!!.id}").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertTrue(
            composeRule.onAllNodes(
                SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Checkbox),
                useUnmergedTree = true
            ).fetchSemanticsNodes().isNotEmpty()
        )
        composeRule.onNodeWithTag("packing_share_button")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeRule.waitForIdle()
        val packingChooser = requireNotNull(Shadows.shadowOf(composeRule.activity).nextStartedActivity)
        val packingShare = requireNotNull(packingChooser.getParcelableExtra<Intent>(Intent.EXTRA_INTENT))
        assertEquals("text/plain", packingShare.type)
        assertTrue(packingShare.getStringExtra(Intent.EXTRA_TEXT).orEmpty().contains("Фонарик"))

        // Appearance screen: language & theme RadioButton semantics + backup entry points.
        composeRule.onNodeWithTag("appearance_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("language_option_en")
            .performScrollTo()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton))
            .performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("language_option_en").assertIsSelected()

        composeRule.onNodeWithTag("theme_swatch_baikal_ice")
            .performScrollTo()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton))
            .performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("theme_swatch_baikal_ice").assertIsSelected()

        composeRule.onNodeWithTag("backup_export_encrypted_button").performScrollTo().assertIsEnabled()
        composeRule.onNodeWithTag("backup_export_plain_button").performScrollTo().assertIsEnabled()
        composeRule.onNodeWithTag("backup_import_encrypted_button").performScrollTo().assertIsEnabled()
        composeRule.onNodeWithTag("backup_import_plain_button").performScrollTo().assertIsEnabled()
        composeRule.onNodeWithTag("verify_integrity_button").performScrollTo().assertIsEnabled().performClick()

        composeRule.waitUntil(timeoutMillis = 5000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            val found = runCatching {
                composeRule.onNodeWithTag("integrity_report_banner").assertExists()
                true
            }.getOrDefault(false)
            if (!found) Thread.sleep(20L)
            found
        }
        composeRule.onNodeWithTag("integrity_report_banner").performScrollTo().assertIsDisplayed()
    }

    @Test
    @Config(sdk = [35], qualifiers = "w320dp-h568dp-port-mdpi")
    fun compactSmallPhoneShowsBottomNavAndReachableCreateButton() {
        dismissLaunchSplash()
        composeRule.onNodeWithTag("nav_home").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_trips").assertIsDisplayed()
        composeRule.onNodeWithTag("dashboard_create_first_trip_button")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    @Config(sdk = [35], qualifiers = "w640dp-h360dp-land-mdpi")
    fun landscapeScreenSwitchesToNavigationRailAndKeepsContentReachable() {
        dismissLaunchSplash()
        composeRule.onNodeWithTag("rail_home").assertIsDisplayed()
        composeRule.onNodeWithTag("rail_trips").assertIsDisplayed()
        composeRule.onNodeWithTag("rail_appearance").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("dashboard_create_first_trip_button")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    @Config(sdk = [35], qualifiers = "w900dp-h1280dp-port-mdpi")
    fun expandedTabletShowsNavigationRailAndSupportsLargeFontScale() {
        val config = composeRule.activity.resources.configuration
        config.fontScale = 1.5f
        @Suppress("DEPRECATION")
        composeRule.activity.resources.updateConfiguration(config, composeRule.activity.resources.displayMetrics)
        dismissLaunchSplash()
        composeRule.onNodeWithTag("rail_home").assertIsDisplayed()
        composeRule.onNodeWithTag("rail_trips").assertIsDisplayed()
        composeRule.onNodeWithTag("dashboard_create_first_trip_button")
            .performScrollTo()
            .assertIsDisplayed()
    }
}
