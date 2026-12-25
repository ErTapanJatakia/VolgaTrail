package com.volgatrail.app

import android.content.Context
import android.content.Intent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.ViewModelProvider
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
class PrivacyPolicyScreenTest {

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
    fun russianPrivacyPolicyShowsAllSectionsContactsAndNavigatesBack() {
        dismissLaunchSplash()
        composeRule.onNodeWithTag("appearance_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("open_privacy_policy_button")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("privacy_policy_screen").assertIsDisplayed()
        assertTrue(
            composeRule.onAllNodesWithText("Как VolgaTrail обрабатывает ваши данные?")
                .fetchSemanticsNodes().isNotEmpty()
        )
        assertTrue(
            composeRule.onAllNodesWithText("Раскрытие информации о локальных данных и приватности")
                .fetchSemanticsNodes().isNotEmpty()
        )

        (1..8).forEach { number ->
            composeRule.onNodeWithTag("privacy_section_$number")
                .performScrollTo()
                .assertIsDisplayed()
        }

        composeRule.onNodeWithTag("privacy_publisher_support_card")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("privacy_publisher_dpo_card")
            .performScrollTo()
            .assertIsDisplayed()

        assertTrue(
            composeRule.onAllNodes(hasText("ertapanjatakia@yandex.com", substring = true))
                .fetchSemanticsNodes().isNotEmpty()
        )
        assertTrue(
            composeRule.onAllNodes(hasText("tapan_ditu_17.20@outlook.com", substring = true))
                .fetchSemanticsNodes().isNotEmpty()
        )
        assertTrue(
            composeRule.onAllNodes(hasText("cyber.litigation.advisor@gmail.com", substring = true))
                .fetchSemanticsNodes().isNotEmpty()
        )
        assertTrue(
            composeRule.onAllNodes(hasText("+91 9664332984", substring = true))
                .fetchSemanticsNodes().isNotEmpty()
        )
        assertTrue(
            composeRule.onAllNodes(hasText("https://linktr.ee/ertapanjatakia", substring = true))
                .fetchSemanticsNodes().isNotEmpty()
        )

        composeRule.onNodeWithTag("top_bar_back_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("about_privacy_card").performScrollTo().assertIsDisplayed()
    }

    @Test
    @Config(sdk = [35], qualifiers = "w360dp-h740dp-port-mdpi")
    fun englishPrivacyPolicyMatchesRequiredTitleFactualDisclosuresAndCopiesOnFallback() {
        dismissLaunchSplash()
        composeRule.onNodeWithTag("language_toggle_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("appearance_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("open_privacy_policy_button")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()

        assertTrue(
            composeRule.onAllNodesWithText("How VolgaTrail processes your Data?")
                .fetchSemanticsNodes().isNotEmpty()
        )
        assertTrue(
            composeRule.onAllNodesWithText("Local-First Travel Data & Privacy Disclosure")
                .fetchSemanticsNodes().isNotEmpty()
        )

        // Verify honest encryption distinction and zero-permission factual statement.
        composeRule.onNodeWithTag("privacy_section_2").performScrollTo()
        assertTrue(
            composeRule.onAllNodes(
                hasText("not encrypted by the app itself", substring = true)
            ).fetchSemanticsNodes().isNotEmpty()
        )
        composeRule.onNodeWithTag("privacy_section_4").performScrollTo()
        assertTrue(
            composeRule.onAllNodes(
                hasText("AES-256-GCM", substring = true)
            ).fetchSemanticsNodes().isNotEmpty()
        )

        // Tapping email contact launches an ACTION_SENDTO mailto intent for the DPO address.
        composeRule.onNodeWithTag("privacy_publisher_dpo_card_email_cyber.litigation.advisor")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()
        val emailIntent = Shadows.shadowOf(composeRule.activity).nextStartedActivity
        assertEquals(Intent.ACTION_SENDTO, emailIntent?.action)
        assertEquals("mailto:cyber.litigation.advisor@gmail.com", emailIntent?.dataString)

        // Tapping website link launches an ACTION_VIEW intent for the publisher URL.
        composeRule.onNodeWithTag("privacy_publisher_dpo_card_website")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()
        val webIntent = Shadows.shadowOf(composeRule.activity).nextStartedActivity
        assertEquals(Intent.ACTION_VIEW, webIntent?.action)
        assertEquals("https://linktr.ee/ertapanjatakia", webIntent?.dataString)
    }

    @Test
    @Config(sdk = [35], qualifiers = "w320dp-h640dp-port-mdpi")
    fun privacyPolicyRemainsAccessibleOnNarrow320dpAt200PercentFontScale() {
        RuntimeEnvironment.setFontScale(2.0f)
        dismissLaunchSplash()
        composeRule.onNodeWithTag("appearance_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("open_privacy_policy_button")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("privacy_section_1").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("privacy_section_8").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("privacy_publisher_dpo_card_website")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    @Config(sdk = [35], qualifiers = "w360dp-h740dp-port-mdpi")
    fun openPrivacyPolicyRemembersOriginDestinationOnBack() {
        dismissLaunchSplash()
        val vm = ViewModelProvider(composeRule.activity)[VolgaTrailViewModel::class.java]
        assertEquals(AppDestination.HOME, vm.uiState.value.currentDestination)

        composeRule.runOnUiThread { vm.openPrivacyPolicy() }
        composeRule.waitForIdle()
        assertEquals(AppDestination.PRIVACY_POLICY, vm.uiState.value.currentDestination)

        composeRule.runOnUiThread { vm.navigateBack() }
        composeRule.waitForIdle()
        assertEquals(AppDestination.HOME, vm.uiState.value.currentDestination)
    }
}
