package com.volgatrail.app

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.BitmapDrawable
import android.os.Looper
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.test.core.app.ActivityScenario
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BrandedSplashAndLogoTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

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

    private fun launchPausedAtSplash(block: (ActivityScenario<MainActivity>) -> Unit) {
        composeRule.mainClock.autoAdvance = false
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.mainClock.advanceTimeBy(100L)
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            block(scenario)
        }
    }

    private fun assertSplashLogoUncroppedAndCentered() {
        val splashNode = composeRule.onNodeWithTag("branded_splash_screen")
        val logoNode = composeRule.onNodeWithTag("branded_splash_logo", useUnmergedTree = true)
        splashNode.assertIsDisplayed()
        logoNode.assertIsDisplayed()

        val rootBounds = splashNode.getBoundsInRoot()
        val logoBounds = logoNode.getBoundsInRoot()
        val logoWidth = logoBounds.right - logoBounds.left
        val logoHeight = logoBounds.bottom - logoBounds.top

        // ContentScale.Fit inside a square box guarantees zero aspect-ratio distortion.
        assertTrue(
            "Expected square aspect ratio for logo, got width=$logoWidth height=$logoHeight",
            abs(logoWidth.value - logoHeight.value) <= 1.5f
        )
        assertTrue("Expected splash logo >= 96dp, got $logoWidth", logoWidth >= 96.dp)

        // Logo stays inside splash viewport with comfortable margins and zero edge clipping.
        assertTrue("Left margin too small: ${logoBounds.left - rootBounds.left}", logoBounds.left - rootBounds.left >= 16.dp)
        assertTrue("Right margin too small: ${rootBounds.right - logoBounds.right}", rootBounds.right - logoBounds.right >= 16.dp)
        assertTrue("Top margin too small: ${logoBounds.top - rootBounds.top}", logoBounds.top - rootBounds.top >= 16.dp)
        assertTrue("Bottom margin too small: ${rootBounds.bottom - logoBounds.bottom}", rootBounds.bottom - logoBounds.bottom >= 16.dp)
    }

    @Test
    fun pngBrandingAssetsResolveAndObsoleteVectorLogoIsRemoved() {
        val context = RuntimeEnvironment.getApplication()
        // Obsolete XML vector logo resource id must no longer exist.
        val drawableFieldNames = R.drawable::class.java.fields.map { it.name }.toSet()
        assertTrue("Obsolete ic_volgatrail vector must be removed", "ic_volgatrail" !in drawableFieldNames)
        assertTrue("img_volgatrail_logo must exist", "img_volgatrail_logo" in drawableFieldNames)
        assertTrue("img_volgatrail_launcher must exist", "img_volgatrail_launcher" in drawableFieldNames)
        assertTrue("ic_volgatrail_splash_native must exist", "ic_volgatrail_splash_native" in drawableFieldNames)

        // Manifest application icon points to @mipmap/ic_launcher.
        assertEquals(R.mipmap.ic_launcher, context.applicationInfo.icon)

        // Verify derived PNG drawables decode as genuine square bitmaps with transparent corners.
        val uiLogo = ContextCompat.getDrawable(context, R.drawable.img_volgatrail_logo) as BitmapDrawable
        assertEquals(704, uiLogo.bitmap.width)
        assertEquals(704, uiLogo.bitmap.height)
        assertEquals(0, Color.alpha(uiLogo.bitmap.getPixel(0, 0)))
        assertNotEquals(0, Color.alpha(uiLogo.bitmap.getPixel(352, 352)))

        val launcherArt = ContextCompat.getDrawable(context, R.drawable.img_volgatrail_launcher) as BitmapDrawable
        assertEquals(512, launcherArt.bitmap.width)
        assertEquals(512, launcherArt.bitmap.height)

        val nativeSplash = ContextCompat.getDrawable(context, R.drawable.ic_volgatrail_splash_native) as BitmapDrawable
        assertEquals(288, nativeSplash.bitmap.width)
        assertEquals(288, nativeSplash.bitmap.height)
        assertEquals(0, Color.alpha(nativeSplash.bitmap.getPixel(0, 0)))
    }

    @Test
    @Config(sdk = [35], qualifiers = "w320dp-h470dp-port-mdpi")
    fun brandedSplashDisplaysUncroppedOnSmallPhoneAndDismissesOnTap() {
        launchPausedAtSplash {
            assertSplashLogoUncroppedAndCentered()

            composeRule.onNodeWithTag("branded_splash_screen").performClick()
            composeRule.mainClock.autoAdvance = true
            composeRule.waitForIdle()

            assertTrue(
                composeRule.onAllNodes(hasTestTag("branded_splash_screen")).fetchSemanticsNodes().isEmpty()
            )
            composeRule.onNodeWithTag("topbar_brand_logo").assertIsDisplayed()
            composeRule.onNodeWithTag("dashboard_create_first_trip_button")
                .performScrollTo()
                .assertIsDisplayed()
        }
    }

    @Test
    @Config(sdk = [35], qualifiers = "w360dp-h640dp-port-mdpi")
    fun brandedSplashDisplaysUncroppedOnStandardPhoneAndAutoDismissesAfterDuration() {
        launchPausedAtSplash {
            assertSplashLogoUncroppedAndCentered()

            // Still visible prior to the 1500ms duration.
            composeRule.mainClock.advanceTimeBy(1000L)
            composeRule.onNodeWithTag("branded_splash_screen").assertIsDisplayed()

            // Advances past 1500ms + fade transition cleanly.
            composeRule.mainClock.advanceTimeBy(1000L)
            composeRule.mainClock.autoAdvance = true
            composeRule.waitForIdle()

            assertTrue(
                composeRule.onAllNodes(hasTestTag("branded_splash_screen")).fetchSemanticsNodes().isEmpty()
            )
            composeRule.onNodeWithTag("topbar_brand_logo").assertIsDisplayed()

            // Navigate to Appearance/About card and confirm PNG brand logo is displayed there too.
            composeRule.onNodeWithTag("appearance_button").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("about_brand_logo").performScrollTo().assertIsDisplayed()
        }
    }

    @Test
    @Config(sdk = [35], qualifiers = "w411dp-h915dp-port-mdpi")
    fun brandedSplashDisplaysUncroppedOnLargePhone() {
        launchPausedAtSplash {
            assertSplashLogoUncroppedAndCentered()
        }
    }

    @Test
    @Config(sdk = [35], qualifiers = "w900dp-h1280dp-port-mdpi")
    fun brandedSplashDisplaysUncroppedOnTabletAndNavigationRailUsesPngLogo() {
        launchPausedAtSplash {
            assertSplashLogoUncroppedAndCentered()

            composeRule.onNodeWithTag("branded_splash_continue_button").performClick()
            composeRule.mainClock.autoAdvance = true
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("rail_brand_logo").assertIsDisplayed()
        }
    }

    @Test
    @Config(sdk = [35], qualifiers = "w640dp-h360dp-land-mdpi")
    fun brandedSplashDisplaysUncroppedInLandscapeAndSupportsIncreasedFontScale() {
        RuntimeEnvironment.setFontScale(2.0f)
        launchPausedAtSplash {
            assertSplashLogoUncroppedAndCentered()

            composeRule.onNodeWithTag("branded_splash_continue_button")
                .performScrollTo()
                .assertIsDisplayed()
                .performClick()
            composeRule.mainClock.autoAdvance = true
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("rail_brand_logo").assertIsDisplayed()
        }
    }
}
