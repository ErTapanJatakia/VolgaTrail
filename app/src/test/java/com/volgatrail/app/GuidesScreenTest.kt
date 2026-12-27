package com.volgatrail.app

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.volgatrail.app.ui.screens.GuidesScreen
import com.volgatrail.app.ui.state.VolgaTrailUiState
import com.volgatrail.app.ui.theme.AppearanceMode
import com.volgatrail.app.ui.theme.VolgaTrailTheme
import com.volgatrail.app.ui.theme.VolgaTrailThemeId
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class GuidesScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun russianGuideCardsRenderAndPlanActionReturnsRussianDestination() {
        var plannedDestination: String? = null
        val guide = DestinationGuides.all.first()

        composeRule.setContent {
            VolgaTrailTheme(
                themeId = VolgaTrailThemeId.DEFAULT,
                appearanceMode = AppearanceMode.LIGHT
            ) {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    GuidesScreen(
                        state = VolgaTrailUiState(english = false),
                        onQueryChange = {},
                        onPlanTripHere = { plannedDestination = it }
                    )
                }
            }
        }

        composeRule.onNodeWithTag("guide_card_${guide.id}").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(guide.nameRu).assertIsDisplayed()
        composeRule.onNodeWithText(guide.summaryRu).assertIsDisplayed()
        composeRule.onNodeWithText(guide.tipsRu).assertIsDisplayed()
        composeRule.onNodeWithTag("guide_plan_trip_${guide.id}")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()

        assertEquals(guide.nameRu, plannedDestination)
    }

    @Test
    fun englishSearchShowsEmptyStateAndResetRestoresGuideCards() {
        var query by mutableStateOf("")
        var plannedDestination: String? = null
        val guide = DestinationGuides.all.first()

        composeRule.setContent {
            VolgaTrailTheme(
                themeId = VolgaTrailThemeId.DEFAULT,
                appearanceMode = AppearanceMode.LIGHT
            ) {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    GuidesScreen(
                        state = VolgaTrailUiState(english = true, guideQuery = query),
                        onQueryChange = { query = it },
                        onPlanTripHere = { plannedDestination = it }
                    )
                }
            }
        }

        composeRule.onNodeWithText("Search city or region").assertIsDisplayed()
        composeRule.onNodeWithTag("guide_search_input").performTextInput("Atlantis")
        composeRule.onNodeWithText("No destinations found").assertIsDisplayed()
        composeRule.onNodeWithText("Try searching for another city or region.").assertIsDisplayed()
        composeRule.onNodeWithTag("guide_reset_search_button").performClick()

        composeRule.onNodeWithTag("guide_card_${guide.id}").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(guide.nameEn).assertIsDisplayed()
        composeRule.onNodeWithTag("guide_plan_trip_${guide.id}")
            .performScrollTo()
            .performClick()
        assertEquals(guide.nameEn, plannedDestination)
    }

    @Test
    @Config(sdk = [35], qualifiers = "w900dp-h1280dp-port-mdpi")
    fun expandedLayoutRendersGuidePairsAndSingleFinalCard() {
        val guides = DestinationGuides.all
        composeRule.setContent {
            VolgaTrailTheme(
                themeId = VolgaTrailThemeId.DEFAULT,
                appearanceMode = AppearanceMode.LIGHT
            ) {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    GuidesScreen(
                        state = VolgaTrailUiState(english = true),
                        onQueryChange = {},
                        onPlanTripHere = {}
                    )
                }
            }
        }

        guides.forEach { guide ->
            composeRule.onNodeWithTag("guide_card_${guide.id}").performScrollTo().assertIsDisplayed()
        }
        // Seven bundled guides leave one item in the final two-column row.
        composeRule.onNodeWithTag("guide_card_${guides.last().id}").performScrollTo().assertIsDisplayed()
    }
}
