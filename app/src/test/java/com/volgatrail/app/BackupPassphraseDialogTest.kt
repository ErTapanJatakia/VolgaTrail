package com.volgatrail.app

import androidx.compose.ui.test.assertDoesNotExist
import androidx.compose.ui.test.assertExists
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import com.volgatrail.app.ui.components.BackupPassphraseDialog
import com.volgatrail.app.ui.theme.AppearanceMode
import com.volgatrail.app.ui.theme.VolgaTrailTheme
import com.volgatrail.app.ui.theme.VolgaTrailThemeId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BackupPassphraseDialogTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun exportRequiresMinimumLengthAndMatchingConfirmationBeforeReturningCharacters() {
        var received: CharArray? = null
        var dismissed = false
        composeRule.setContent {
            VolgaTrailTheme(
                themeId = VolgaTrailThemeId.DEFAULT,
                appearanceMode = AppearanceMode.LIGHT
            ) {
                BackupPassphraseDialog(
                    english = true,
                    isExport = true,
                    onDismiss = { dismissed = true },
                    onConfirm = { received = it }
                )
            }
        }

        composeRule.onNodeWithTag("backup_passphrase_confirm_input").assertExists()
        composeRule.onNodeWithTag("backup_passphrase_input").performTextInput("short")
        composeRule.onNodeWithTag("backup_passphrase_confirm_input").performTextInput("short")
        composeRule.onNodeWithTag("backup_passphrase_confirm_button").performClick()
        composeRule.onNodeWithText("Use a passphrase of at least 6 characters").assertExists()
        assertNull(received)

        composeRule.onNodeWithTag("backup_passphrase_input").performTextReplacement("secure-passphrase")
        composeRule.onNodeWithTag("backup_passphrase_confirm_input").performTextReplacement("different-passphrase")
        composeRule.onNodeWithTag("backup_passphrase_confirm_button").performClick()
        composeRule.onNodeWithText("Passphrases do not match").assertExists()
        assertNull(received)

        composeRule.onNodeWithTag("backup_passphrase_confirm_input").performTextInput("secure-passphrase")
        composeRule.onNodeWithTag("backup_passphrase_confirm_button").performClick()
        assertEquals("secure-passphrase", received?.concatToString())
        assertEquals(false, dismissed)
    }

    @Test
    fun importUsesSinglePassphraseFieldAndConfirmsValidInput() {
        var received: CharArray? = null
        composeRule.setContent {
            VolgaTrailTheme(
                themeId = VolgaTrailThemeId.DEFAULT,
                appearanceMode = AppearanceMode.LIGHT
            ) {
                BackupPassphraseDialog(
                    english = false,
                    isExport = false,
                    onDismiss = {},
                    onConfirm = { received = it }
                )
            }
        }

        composeRule.onNodeWithTag("backup_passphrase_confirm_input").assertDoesNotExist()
        composeRule.onNodeWithTag("backup_passphrase_input").performTextInput("пароль-для-импорта")
        composeRule.onNodeWithTag("backup_passphrase_confirm_button").performClick()
        assertEquals("пароль-для-импорта", received?.concatToString())
    }

    @Test
    fun cancelDismissesDialogWithoutReturningPassphrase() {
        var received: CharArray? = null
        var dismissed = false
        composeRule.setContent {
            VolgaTrailTheme(
                themeId = VolgaTrailThemeId.DEFAULT,
                appearanceMode = AppearanceMode.LIGHT
            ) {
                BackupPassphraseDialog(
                    english = true,
                    isExport = false,
                    onDismiss = { dismissed = true },
                    onConfirm = { received = it }
                )
            }
        }

        composeRule.onNodeWithTag("backup_passphrase_input").performTextInput("not-exported")
        composeRule.onNodeWithText("Cancel").performClick()
        assertEquals(true, dismissed)
        assertNull(received)
    }
}
