package com.volgatrail.app

import android.content.Context
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import com.volgatrail.app.ui.state.VolgaTrailViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class UiModernisationTest {

    private val composeRule = createAndroidComposeRule<MainActivity>()

    private val clearStateRule = object : ExternalResource() {
        override fun before() {
            resetLocalState()
        }

        override fun after() {
            RuntimeEnvironment.setFontScale(1.0f)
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

    private fun dismissLaunchSplash() {
        composeRule.waitForIdle()
        val hasSplash = composeRule.onAllNodes(hasTestTag("branded_splash_continue_button"))
            .fetchSemanticsNodes()
            .isNotEmpty()
        if (hasSplash) {
            val btn = composeRule.onNodeWithTag("branded_splash_continue_button")
            runCatching { btn.performScrollTo() }
            btn.performClick()
            composeRule.waitForIdle()
        }
    }

    private fun isoDateOffsetDays(offsetDays: Int): String {
        val format = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return format.format(Date(System.currentTimeMillis() + offsetDays * 86_400_000L))
    }

    private fun readExpenses(): List<Expense> =
        LocalTripStore(RuntimeEnvironment.getApplication()).use { it.loadExpenses() }

    @Test
    @Config(sdk = [35], qualifiers = "w360dp-h740dp-port-mdpi")
    fun onboardingStarterChipPrefillsNewTripDialogDestination() {
        dismissLaunchSplash()
        val firstGuide = DestinationGuides.all.first()
        composeRule.onNodeWithTag("onboarding_starter_${firstGuide.id}")
            .performScrollTo()
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("trip_destination_input")
            .performScrollTo()
            .assertIsDisplayed()
            .assert(hasText(firstGuide.nameRu))
    }

    @Test
    @Config(sdk = [35], qualifiers = "w360dp-h780dp-port-mdpi")
    fun spotlightCardShowsReadinessAndPreselectsTripForQuickExpense() {
        val start = isoDateOffsetDays(5)
        val end = isoDateOffsetDays(9)
        var createdId = 0L
        LocalTripStore(RuntimeEnvironment.getApplication()).use { store ->
            val trip = Trip(
                id = 10L,
                name = "Байкальский экспресс",
                destination = "Иркутск",
                startDate = start,
                endDate = end,
                notes = "",
                itineraryStops = listOf("Листвянка", "Ольхон", "Аршан", "Слюдянка")
            )
            store.saveTrips(listOf(trip))
            createdId = trip.id
            store.saveTripBudget(TripBudget(1L, createdId, "RUB", 40000.0))
            store.saveItinerary(
                createdId,
                listOf(ItineraryEvent(1L, createdId, "Прогулка по набережной", start, "10:00", "12:00"))
            )
        }
        composeRule.runOnUiThread {
            ViewModelProvider(composeRule.activity)[VolgaTrailViewModel::class.java].reloadAll()
        }
        dismissLaunchSplash()

        composeRule.onNodeWithTag("spotlight_trip_card")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNode(hasText("2 / 6", substring = true))
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNode(hasText("+1", substring = true))
            .assertExists()

        // Quick expense from Spotlight preselects the spotlight trip in SQLite.
        composeRule.onNodeWithTag("spotlight_add_expense_button")
            .performScrollTo()
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("expense_title_input").performScrollTo().performTextReplacement("Билет на катер")
        composeRule.onNodeWithTag("expense_amount_input").performScrollTo().performTextReplacement("2500")
        composeRule.onNodeWithTag("expense_save_button").performClick()
        composeRule.waitForIdle()

        val expenses = readExpenses()
        assertEquals(1, expenses.size)
        assertEquals(createdId, expenses.single().tripId)
        assertEquals("Билет на катер", expenses.single().title)
    }

    @Test
    @Config(sdk = [35], qualifiers = "w720dp-h1024dp-port-mdpi")
    fun tabletNavigationRailHighlightsAppearanceWhenOpen() {
        dismissLaunchSplash()
        composeRule.onNodeWithTag("rail_appearance")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("rail_appearance").assertIsSelected()
        composeRule.onNodeWithTag("backup_integrity_card").performScrollTo().assertIsDisplayed()
    }

    @Test
    @Config(sdk = [35], qualifiers = "w320dp-h640dp-port-mdpi")
    fun narrow320dpAt200PercentFontScaleKeepsTripDetailAndAppearanceAccessible() {
        RuntimeEnvironment.setFontScale(2.0f)
        var tripId = 0L
        LocalTripStore(RuntimeEnvironment.getApplication()).use { store ->
            val trip = Trip(
                id = 5L,
                name = "Казань и Свияжск",
                destination = "Татарстан",
                startDate = isoDateOffsetDays(3),
                endDate = isoDateOffsetDays(6),
                notes = "Проверка переноса кнопок и карточек при 320dp и 200%"
            )
            store.saveTrips(listOf(trip))
            tripId = trip.id
            store.saveTripBudget(TripBudget(1L, tripId, "RUB", 30000.0))
        }
        composeRule.activityRule.scenario.recreate()
        composeRule.runOnUiThread {
            ViewModelProvider(composeRule.activity)[VolgaTrailViewModel::class.java].reloadAll()
        }
        dismissLaunchSplash()
        assertEquals(2.0f, composeRule.density.fontScale, 0.01f)

        composeRule.onNodeWithTag("nav_trips").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("trips_add_button")
            .performScrollTo()
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)

        composeRule.onNodeWithTag("trip_card_$tripId")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("trip_detail_readiness_card")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("trip_detail_edit_button")
            .performScrollTo()
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("trip_detail_delete_button")
            .performScrollTo()
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)

        composeRule.onNodeWithTag("appearance_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("language_option_ru")
            .performScrollTo()
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("language_option_en")
            .performScrollTo()
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
        assertTrue(
            composeRule.onNodeWithTag("theme_swatch_volga_sunset")
                .performScrollTo()
                .fetchSemanticsNode()
                .boundsInRoot.height > 0f
        )
    }
}
