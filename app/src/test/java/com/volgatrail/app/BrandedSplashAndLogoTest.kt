package com.volgatrail.app

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.BitmapDrawable
import android.os.Looper
import android.provider.Settings
import androidx.activity.compose.setContent
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.test.core.app.ActivityScenario
import com.volgatrail.app.ui.components.BRANDED_SPLASH_DURATION_MS
import com.volgatrail.app.ui.components.BrandedSplashScreen
import com.volgatrail.app.ui.components.isReducedMotionEnabled
import com.volgatrail.app.ui.components.wcagBadgeAccessibilityDescription
import com.volgatrail.app.ui.theme.AppearanceMode
import com.volgatrail.app.ui.theme.VolgaTrailTheme
import com.volgatrail.app.ui.theme.VolgaTrailThemeId
import kotlinx.coroutines.delay
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
import java.util.concurrent.atomic.AtomicInteger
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
        Settings.Global.putFloat(
            RuntimeEnvironment.getApplication().contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1.0f
        )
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

        // WCAG design-target footer sits below the main logo and inside viewport bounds.
        val footerNode = composeRule.onNodeWithTag("branded_splash_wcag_footer", useUnmergedTree = true)
        footerNode.assertIsDisplayed()
        val footerBounds = footerNode.getBoundsInRoot()
        assertTrue(
            "Expected WCAG footer below or separate from splash logo: footerTop=${footerBounds.top}, logoBottom=${logoBounds.bottom}",
            footerBounds.top >= logoBounds.bottom - 1.dp
        )
        assertTrue(
            "Expected WCAG footer inside bottom viewport edge: footerBottom=${footerBounds.bottom}, rootBottom=${rootBounds.bottom}",
            footerBounds.bottom <= rootBounds.bottom + 1.dp
        )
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
        assertEquals(5_000L, BRANDED_SPLASH_DURATION_MS)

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
    fun brandedSplashDisplaysUncroppedOnStandardPhoneAndAutoDismissesAfterFiveSeconds() {
        launchPausedAtSplash {
            assertSplashLogoUncroppedAndCentered()

            // Still visible just prior to the 5,000 ms duration.
            composeRule.mainClock.advanceTimeBy(4_800L)
            composeRule.onNodeWithTag("branded_splash_screen").assertIsDisplayed()

            // Advances past 5,000 ms + fade transition cleanly.
            composeRule.mainClock.advanceTimeBy(400L)
            composeRule.mainClock.autoAdvance = true
            composeRule.waitForIdle()

            assertTrue(
                composeRule.onAllNodes(hasTestTag("branded_splash_screen")).fetchSemanticsNodes().isEmpty()
            )
            composeRule.onNodeWithTag("topbar_brand_logo").assertIsDisplayed()

            // Navigate to Appearance/About card and confirm PNG brand logo & Accessibility Statement exist independently.
            composeRule.onNodeWithTag("appearance_button").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("about_brand_logo").performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithTag("accessibility_statement_card").performScrollTo().assertIsDisplayed()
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

    @Test
    @Config(sdk = [35], qualifiers = "w360dp-h640dp-port-mdpi")
    fun brandedSplashPreservesElapsedTimeAcrossRecreateAndNeverReplaysAfterDismissal() {
        launchPausedAtSplash { scenario ->
            // Advance 2,500 ms (halfway through 5,000 ms).
            composeRule.mainClock.advanceTimeBy(2_500L)
            composeRule.onNodeWithTag("branded_splash_screen").assertIsDisplayed()

            // Recreate Activity; countdown must continue from saved elapsed time rather than resetting to 5,000 ms.
            scenario.recreate()
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.onNodeWithTag("branded_splash_screen").assertIsDisplayed()

            composeRule.mainClock.advanceTimeBy(2_800L)
            composeRule.mainClock.autoAdvance = true
            composeRule.waitForIdle()

            assertTrue(
                composeRule.onAllNodes(hasTestTag("branded_splash_screen")).fetchSemanticsNodes().isEmpty()
            )

            // Recreating after dismissal must NOT show the launch screen again.
            scenario.recreate()
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.waitForIdle()
            assertTrue(
                composeRule.onAllNodes(hasTestTag("branded_splash_screen")).fetchSemanticsNodes().isEmpty()
            )
            composeRule.onNodeWithTag("topbar_brand_logo").assertIsDisplayed()
        }
    }

    @Test
    @Config(sdk = [35], qualifiers = "w360dp-h640dp-port-mdpi")
    fun wcagBadgeFooterHasHonestAccessibilityDescriptionAndOpensStatement() {
        launchPausedAtSplash {
            val expectedDescription = wcagBadgeAccessibilityDescription(english = false)
            composeRule.onNode(
                hasContentDescription(expectedDescription),
                useUnmergedTree = true
            ).assertIsDisplayed()

            composeRule.onNodeWithTag("branded_splash_wcag_footer").performClick()
            composeRule.mainClock.autoAdvance = true
            composeRule.waitForIdle()

            assertTrue(
                composeRule.onAllNodes(hasTestTag("branded_splash_screen")).fetchSemanticsNodes().isEmpty()
            )
            composeRule.onNodeWithTag("accessibility_statement_screen").assertIsDisplayed()
        }
    }

    @Test
    @Config(sdk = [35], qualifiers = "w360dp-h640dp-port-mdpi")
    fun reducedMotionPreferenceIsDetectedAndDismissesCleanly() {
        val context = RuntimeEnvironment.getApplication()
        Settings.Global.putFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1.0f)
        assertFalse(isReducedMotionEnabled(context))

        Settings.Global.putFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0.0f)
        assertTrue(isReducedMotionEnabled(context))

        launchPausedAtSplash {
            composeRule.onNodeWithTag("branded_splash_logo", useUnmergedTree = true).assertIsDisplayed()
            composeRule.onNodeWithTag("branded_splash_continue_button").performClick()
            composeRule.mainClock.advanceTimeBy(16L)
            composeRule.mainClock.autoAdvance = true
            composeRule.waitForIdle()

            assertTrue(
                composeRule.onAllNodes(hasTestTag("branded_splash_screen")).fetchSemanticsNodes().isEmpty()
            )
        }
    }

    @Test
    @Config(sdk = [35], qualifiers = "w360dp-h640dp-port-mdpi")
    fun brandedSplashDoesNotRestartCountdownOnRecompositionOrDoubleDismiss() {
        val dismissCount = AtomicInteger(0)
        val englishState = mutableStateOf(false)
        val totalDelayed = AtomicInteger(0)

        composeRule.mainClock.autoAdvance = false
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                activity.setContent {
                    VolgaTrailTheme(themeId = VolgaTrailThemeId.DEFAULT, appearanceMode = AppearanceMode.LIGHT) {
                        BrandedSplashScreen(
                            english = englishState.value,
                            onDismiss = { dismissCount.incrementAndGet() },
                            autoDismissDelayMillis = 400L,
                            tickIntervalMillis = 100L,
                            delayFn = { step ->
                                totalDelayed.addAndGet(step.toInt())
                                delay(step)
                            },
                            reducedMotion = true
                        )
                    }
                }
            }
            Shadows.shadowOf(Looper.getMainLooper()).idle()

            composeRule.mainClock.advanceTimeBy(150L)
            assertEquals(0, dismissCount.get())

            // Trigger ordinary recomposition by flipping language mid-countdown.
            composeRule.runOnUiThread { englishState.value = true }
            composeRule.mainClock.advanceTimeBy(150L)
            assertEquals(0, dismissCount.get())

            // Finish remaining ~100ms.
            composeRule.mainClock.advanceTimeBy(200L)
            composeRule.waitForIdle()
            assertEquals(1, dismissCount.get())
            assertEquals(400, totalDelayed.get())

            // Verify clicking after dismissal cannot trigger a second dismiss callback.
            composeRule.onNodeWithTag("branded_splash_continue_button").performClick()
            composeRule.waitForIdle()
            assertEquals(1, dismissCount.get())
        }
    }

    @Test
    @Config(sdk = [35], qualifiers = "w360dp-h640dp-port-mdpi")
    fun brandedSplashRendersCleanlyAcrossAllTenThemesLightAndDark() {
        val themeState = mutableStateOf(VolgaTrailThemeId.DEFAULT)
        val modeState = mutableStateOf(AppearanceMode.LIGHT)
        val englishDesc = wcagBadgeAccessibilityDescription(english = true)

        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                activity.setContent {
                    VolgaTrailTheme(themeId = themeState.value, appearanceMode = modeState.value) {
                        BrandedSplashScreen(
                            english = true,
                            onDismiss = {},
                            autoDismissDelayMillis = 60_000L,
                            reducedMotion = true
                        )
                    }
                }
            }
            Shadows.shadowOf(Looper.getMainLooper()).idle()

            VolgaTrailThemeId.entries.forEach { theme ->
                listOf(AppearanceMode.LIGHT, AppearanceMode.DARK).forEach { mode ->
                    composeRule.runOnUiThread {
                        themeState.value = theme
                        modeState.value = mode
                    }
                    composeRule.waitForIdle()
                    composeRule.onNodeWithTag("branded_splash_logo", useUnmergedTree = true).assertIsDisplayed()
                    composeRule.onNodeWithTag("branded_splash_continue_button").assertIsDisplayed()
                    val footerNode = composeRule.onNodeWithTag("branded_splash_wcag_badge", useUnmergedTree = true)
                    footerNode.assertIsDisplayed()
                    val parentDescriptions = composeRule
                        .onNode(hasContentDescription(englishDesc), useUnmergedTree = true)
                        .fetchSemanticsNode()
                        .config[SemanticsProperties.ContentDescription]
                    assertTrue(parentDescriptions.contains(englishDesc))
                }
            }
        }
    }

    @Test
    @Config(sdk = [35], qualifiers = "w640dp-h360dp-land-mdpi")
    fun wcagBlueBadgeAssetResolvesAndRendersInCompactLandscapeAnd200PercentScale() {
        val context = RuntimeEnvironment.getApplication()
        val drawable = ContextCompat.getDrawable(context, R.drawable.img_wcag_2_2_aa_blue) as? BitmapDrawable
        assertTrue("Expected BitmapDrawable for R.drawable.img_wcag_2_2_aa_blue", drawable != null)
        assertEquals(368, drawable!!.bitmap.width)
        assertEquals(130, drawable.bitmap.height)

        RuntimeEnvironment.setFontScale(2.0f)
        launchPausedAtSplash {
            val splashNode = composeRule.onNodeWithTag("branded_splash_screen")
            val badgeNode = composeRule.onNodeWithTag("branded_splash_wcag_badge", useUnmergedTree = true)
            val footerNode = composeRule.onNodeWithTag("branded_splash_wcag_footer", useUnmergedTree = true)
            splashNode.assertIsDisplayed()
            footerNode.assertIsDisplayed()
            badgeNode.assertIsDisplayed()

            val badgeBounds = badgeNode.getBoundsInRoot()
            val badgeWidth = badgeBounds.right - badgeBounds.left
            val badgeHeight = badgeBounds.bottom - badgeBounds.top
            assertTrue("Expected Blue WCAG badge width > height, got $badgeWidth x $badgeHeight", badgeWidth > badgeHeight)
            assertTrue("Expected Blue WCAG badge height >= 24dp, got $badgeHeight", badgeHeight >= 24.dp)

            val expectedRuDesc = wcagBadgeAccessibilityDescription(english = false)
            composeRule.onNode(hasContentDescription(expectedRuDesc)).assertIsDisplayed()
        }
    }
}
