package com.volgatrail.app

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.ViewModelProvider
import com.volgatrail.app.ui.components.wcagBadgeAccessibilityDescription
import com.volgatrail.app.ui.state.AppDestination
import com.volgatrail.app.ui.state.VolgaTrailViewModel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AccessibilityStatementScreenTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun setUp() {
        resetLocalState()
    }

    @After
    fun tearDown() {
        RuntimeEnvironment.setFontScale(1.0f)
        resetLocalState()
    }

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

    @Test
    @Config(sdk = [35], qualifiers = "w360dp-h740dp-port-mdpi")
    fun russianAccessibilityStatementShowsAllSectionsContactsFinalBadgeAndSettingsAction() {
        dismissLaunchSplash()
        composeRule.onNodeWithTag("appearance_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("open_accessibility_statement_button")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("accessibility_statement_screen").assertIsDisplayed()
        assertTrue(
            composeRule.onAllNodesWithText("Заявление о доступности")
                .fetchSemanticsNodes().isNotEmpty()
        )
        assertTrue(
            composeRule.onAllNodesWithText("Проектный и инженерный ориентир WCAG 2.2 AA")
                .fetchSemanticsNodes().isNotEmpty()
        )

        (1..6).forEach { number ->
            composeRule.onNodeWithTag("accessibility_section_$number")
                .performScrollTo()
                .assertIsDisplayed()
        }

        // Publisher contact card & final WCAG element placement (after publisher card).
        composeRule.onNodeWithTag("accessibility_publisher_card")
            .performScrollTo()
            .assertIsDisplayed()

        composeRule.onNodeWithTag("accessibility_wcag_final_badge")
            .performScrollTo()
            .assertIsDisplayed()
        val publisherBounds = composeRule.onNodeWithTag("accessibility_publisher_card").getBoundsInRoot()
        val badgeBounds = composeRule.onNodeWithTag("accessibility_wcag_final_badge").getBoundsInRoot()
        assertTrue(
            "Final WCAG element must sit below publisher contact card: badgeTop=${badgeBounds.top}, publisherBottom=${publisherBounds.bottom}",
            badgeBounds.top >= publisherBounds.bottom
        )

        val expectedRuDesc = wcagBadgeAccessibilityDescription(english = false)
        composeRule.onNode(hasContentDescription(expectedRuDesc)).assertIsDisplayed()

        // Open Accessibility Settings opens the in-app Accessibility Settings screen.
        composeRule.onNodeWithTag("open_accessibility_settings_button")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("accessibility_settings_screen").assertIsDisplayed()

        // Device accessibility shortcut inside Accessibility Settings still launches system settings.
        composeRule.onNodeWithTag("accessibility_open_system_settings")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()
        val settingsIntent = Shadows.shadowOf(composeRule.activity).nextStartedActivity
        assertEquals(Settings.ACTION_ACCESSIBILITY_SETTINGS, settingsIntent?.action)

        // Back from Accessibility Settings returns to Accessibility Statement, then back to Appearance.
        composeRule.onNodeWithTag("top_bar_back_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("accessibility_statement_screen").assertIsDisplayed()

        composeRule.onNodeWithTag("top_bar_back_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("accessibility_statement_card").performScrollTo().assertIsDisplayed()
    }

    @Test
    @Config(sdk = [35], qualifiers = "w360dp-h740dp-port-mdpi")
    fun englishAccessibilityStatementMatchesRequiredTitleHonestDisclosuresAndContactIntents() {
        dismissLaunchSplash()
        composeRule.onNodeWithTag("language_toggle_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("appearance_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("open_accessibility_statement_button")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()

        assertTrue(
            composeRule.onAllNodesWithText("Accessibility Statement")
                .fetchSemanticsNodes().isNotEmpty()
        )
        assertTrue(
            composeRule.onAllNodesWithText("WCAG 2.2 AA Design and Engineering Target")
                .fetchSemanticsNodes().isNotEmpty()
        )

        composeRule.onNodeWithTag("accessibility_section_2").performScrollTo()
        assertTrue(
            composeRule.onAllNodes(
                hasText("not an independent third-party certification", substring = true)
            ).fetchSemanticsNodes().isNotEmpty()
        )

        val expectedEnDesc = wcagBadgeAccessibilityDescription(english = true)
        composeRule.onNodeWithTag("accessibility_wcag_final_badge")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNode(hasContentDescription(expectedEnDesc)).assertIsDisplayed()

        // Verify contact links fire real intents.
        composeRule.onNodeWithTag("accessibility_contact_email")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()
        val emailIntent = Shadows.shadowOf(composeRule.activity).nextStartedActivity
        assertEquals(Intent.ACTION_SENDTO, emailIntent?.action)
        assertEquals("mailto:cyber.litigation.advisor@gmail.com", emailIntent?.dataString)

        composeRule.onNodeWithTag("accessibility_contact_website")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()
        val webIntent = Shadows.shadowOf(composeRule.activity).nextStartedActivity
        assertEquals(Intent.ACTION_VIEW, webIntent?.action)
        assertEquals("https://linktr.ee/ertapanjatakia", webIntent?.dataString)
    }

    @Test
    @Config(sdk = [35], qualifiers = "w320dp-h640dp-port-mdpi")
    fun accessibilityStatementRemainsReadableAt320dpAnd200PercentFontScale() {
        RuntimeEnvironment.setFontScale(2.0f)
        dismissLaunchSplash()
        val vm = ViewModelProvider(composeRule.activity)[VolgaTrailViewModel::class.java]
        composeRule.runOnUiThread { vm.openAccessibilityStatement() }
        composeRule.waitForIdle()

        assertEquals(AppDestination.ACCESSIBILITY_STATEMENT, vm.uiState.value.currentDestination)
        composeRule.onNodeWithTag("open_accessibility_settings_button")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("accessibility_wcag_final_badge")
            .performScrollTo()
            .assertIsDisplayed()
        val badgeBounds = composeRule.onNodeWithTag("accessibility_wcag_final_badge").getBoundsInRoot()
        assertTrue(
            "Expected Blue WCAG badge image aspect width > height, got ${badgeBounds.right - badgeBounds.left} x ${badgeBounds.bottom - badgeBounds.top}",
            (badgeBounds.right - badgeBounds.left) > (badgeBounds.bottom - badgeBounds.top)
        )
        assertTrue(
            composeRule.onAllNodes(hasText("awaiting upload", substring = true))
                .fetchSemanticsNodes().isEmpty()
        )
        assertTrue(
            composeRule.onAllNodes(hasText("ожидает добавления", substring = true))
                .fetchSemanticsNodes().isEmpty()
        )

        composeRule.runOnUiThread { vm.navigateBack() }
        composeRule.waitForIdle()
        assertEquals(AppDestination.HOME, vm.uiState.value.currentDestination)
    }
}
