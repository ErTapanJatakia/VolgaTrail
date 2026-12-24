package com.volgatrail.app

import android.content.Context
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ResponsiveLayoutRegressionTest {

    private val composeRule = createAndroidComposeRule<MainActivity>()

    private val clearStateRule = object : ExternalResource() {
        override fun before() = resetLocalState()
        override fun after() = resetLocalState()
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
    @Config(sdk = [35], qualifiers = "w411dp-h915dp-port-mdpi")
    fun tripEditorDialogOpensValidatesAndSavesWithoutMeasureLoopOn411x915() {
        dismissLaunchSplash()
        composeRule.onNodeWithTag("dashboard_create_first_trip_button")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeRule.waitForIdle()

        // Blank validation works cleanly without infinite measure/invalidation looping.
        composeRule.onNodeWithTag("trip_save_button")
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        composeRule.waitForIdle()
        composeRule.onNode(hasText("Укажите название поездки", substring = true))
            .performScrollTo()
            .assertIsDisplayed()

        // Valid input persists cleanly in SQLite on the 411x915 viewport.
        composeRule.onNodeWithTag("trip_name_input").performScrollTo().performTextReplacement("Казань 411")
        composeRule.onNodeWithTag("trip_destination_input").performScrollTo().performTextReplacement("Казань")
        composeRule.onNodeWithTag("trip_start_date_input").performScrollTo().performTextReplacement("2027-08-01")
        composeRule.onNodeWithTag("trip_end_date_input").performScrollTo().performTextReplacement("2027-08-03")
        composeRule.onNodeWithTag("trip_save_button").performClick()
        composeRule.waitForIdle()

        val saved = readTrips()
        assertTrue("Expected 1 persisted trip, got $saved", saved.size == 1 && saved.single().name == "Казань 411")
    }

    @Test
    @Config(sdk = [35], qualifiers = "w320dp-h470dp-port-mdpi")
    fun shortViewportSnackbarDoesNotOverlapBottomButtonsOrBreakBottomBar() {
        dismissLaunchSplash()
        // Trigger a packing-item Snackbar while BottomBar is visible on the 320x470 viewport.
        composeRule.onNodeWithTag("nav_packing").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("packing_add_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("packing_label_input").performTextReplacement("Термос")
        composeRule.onNodeWithTag("packing_save_button").performClick()
        composeRule.waitForIdle()

        val packingSnackbar = composeRule.onNode(hasText("Пункт добавлен в список"))
        packingSnackbar.assertIsDisplayed()
        composeRule.onNodeWithTag("nav_home").assertIsDisplayed()

        // Create a trip & budget, then verify bottom-scrolled button stays completely above active Snackbar.
        composeRule.onNodeWithTag("nav_home").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dashboard_create_first_trip_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("trip_name_input").performScrollTo().performTextReplacement("Плёс")
        composeRule.onNodeWithTag("trip_destination_input").performScrollTo().performTextReplacement("Ивановская область")
        composeRule.onNodeWithTag("trip_save_button").performClick()
        composeRule.waitForIdle()

        val trip = readTrips().single()
        composeRule.onNodeWithTag("nav_trips").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("trip_card_${trip.id}").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("trip_module_budget").performScrollTo().performClick()
        composeRule.onNodeWithTag("budget_set_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("budget_amount_input").performScrollTo().performTextReplacement("25000")
        composeRule.onNodeWithTag("budget_save_button").performClick()
        composeRule.waitForIdle()

        val budgetSnackbarNode = composeRule.onNode(hasText("Бюджет сохранён"))
        budgetSnackbarNode.assertIsDisplayed()
        val snackbarTop = budgetSnackbarNode.getBoundsInRoot().top

        val expensesBtn = composeRule.onNodeWithTag("budget_open_expenses_button")
        expensesBtn.performScrollTo()
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
        val buttonBottom = expensesBtn.getBoundsInRoot().bottom
        assertTrue(
            "Expected bottom button bottom ($buttonBottom) <= Snackbar top ($snackbarTop)",
            buttonBottom <= snackbarTop
        )

        // Button must be directly clickable without dismissing or waiting out the Snackbar.
        expensesBtn.performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("expense_trip_filter_chip").performScrollTo().assertIsDisplayed()
    }
}
