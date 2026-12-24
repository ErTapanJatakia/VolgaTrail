package com.volgatrail.app

import android.content.Context
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import com.volgatrail.app.ui.theme.VolgaTrailThemeId
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h640dp-port-mdpi")
class ResponsiveFontScaleTest {

    private val composeRule = createAndroidComposeRule<MainActivity>()
    private var seededTripId: Long = 0L

    private val setupFontScaleRule = object : ExternalResource() {
        override fun before() {
            resetLocalState()
            RuntimeEnvironment.setFontScale(2.0f)
            val context = RuntimeEnvironment.getApplication()
            LocalTripStore(context).use { store ->
                val trip = Trip(
                    id = 1L,
                    name = "Золотое кольцо России",
                    destination = "Ярославль и Кострома",
                    startDate = "2027-07-01",
                    endDate = "2027-07-07",
                    notes = "Длинное описание поездки для проверки 200% масштаба шрифта"
                )
                store.saveTrips(listOf(trip))
                seededTripId = trip.id
            }
        }

        override fun after() {
            RuntimeEnvironment.setFontScale(1.0f)
            resetLocalState()
        }
    }

    @get:Rule
    val ruleChain: RuleChain = RuleChain.outerRule(setupFontScaleRule).around(composeRule)

    private fun resetLocalState() {
        val context = RuntimeEnvironment.getApplication()
        context.deleteDatabase(VolgaTrailDatabaseHelper.DATABASE_NAME)
        context.getSharedPreferences("volgatrail_appearance", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }

    @Test
    fun tripsActionRowAndAppearanceSingleColumnRemainAccessibleAt200PercentFontScale() {
        composeRule.waitForIdle()
        assertEquals(2.0f, composeRule.density.fontScale, 0.01f)
        composeRule.onNodeWithTag("branded_splash_continue_button")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("nav_trips").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        // All wrapped FlowRow trip action buttons remain visible, enabled, and >= 48dp tall at 200% fontScale.
        composeRule.onNodeWithTag("trip_edit_$seededTripId")
            .performScrollTo()
            .assertIsDisplayed()
            .assertIsEnabled()
            .assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("trip_add_expense_$seededTripId")
            .performScrollTo()
            .assertIsDisplayed()
            .assertIsEnabled()
            .assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("trip_delete_$seededTripId")
            .performScrollTo()
            .assertIsDisplayed()
            .assertIsEnabled()
            .assertHeightIsAtLeast(48.dp)

        // Open Appearance screen at 200% fontScale; single-column swatch cards remain readable and clickable.
        composeRule.onNodeWithTag("appearance_button")
            .assertIsDisplayed()
            .performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("appearance_mode_dark")
            .performScrollTo()
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)

        composeRule.onNodeWithTag("theme_swatch_${VolgaTrailThemeId.BAIKAL_ICE.id}")
            .performScrollTo()
            .assertIsDisplayed()
            .assertIsEnabled()
            .performClick()
        composeRule.waitForIdle()
    }
}
