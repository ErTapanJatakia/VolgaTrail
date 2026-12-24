package com.volgatrail.app

import android.content.Context
import androidx.compose.ui.graphics.Color
import com.volgatrail.app.ui.localization.AppStrings
import com.volgatrail.app.ui.theme.AppearanceMode
import com.volgatrail.app.ui.theme.ThemePreferences
import com.volgatrail.app.ui.theme.VolgaTrailThemeId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ThemePersistenceAndContrastTest {

    @Test
    fun allTenCanonicalRussiaThemesExistAndAreDistinct() {
        val expected = listOf(
            "white_nights" to ("Белые ночи" to "White Nights"),
            "kremlin_ruby" to ("Кремлёвский рубин" to "Kremlin Ruby"),
            "baikal_ice" to ("Байкальский лёд" to "Baikal Ice"),
            "siberian_taiga" to ("Сибирская тайга" to "Siberian Taiga"),
            "northern_aurora" to ("Северное сияние" to "Northern Aurora"),
            "golden_ring" to ("Золотое кольцо" to "Golden Ring"),
            "volga_sunset" to ("Закат над Волгой" to "Volga Sunset"),
            "caucasus_mountains" to ("Кавказские горы" to "Caucasus Mountains"),
            "hermitage_emerald" to ("Изумруд Эрмитажа" to "Hermitage Emerald"),
            "arctic_expedition" to ("Арктическая экспедиция" to "Arctic Expedition")
        )
        assertEquals(10, VolgaTrailThemeId.entries.size)
        expected.forEachIndexed { index, (id, names) ->
            val theme = VolgaTrailThemeId.entries[index]
            assertEquals(id, theme.id)
            assertEquals(names.first, theme.displayName(english = false))
            assertEquals(names.second, theme.displayName(english = true))
        }
        assertEquals(10, VolgaTrailThemeId.entries.map { it.lightColors.primary }.distinct().size)
        assertEquals(10, VolgaTrailThemeId.entries.map { it.darkColors.primary }.distinct().size)
    }

    @Test
    fun allTenThemesMeetWcagAaTextContrastInLightAndDarkModes() {
        VolgaTrailThemeId.entries.forEach { theme ->
            listOf("light" to theme.lightColors, "dark" to theme.darkColors).forEach { (mode, scheme) ->
                val checks = listOf(
                    "onBackground/background" to (scheme.onBackground to scheme.background),
                    "onSurface/surface" to (scheme.onSurface to scheme.surface),
                    "onSurfaceVariant/surface" to (scheme.onSurfaceVariant to scheme.surface),
                    "onPrimary/primary" to (scheme.onPrimary to scheme.primary),
                    "onPrimaryContainer/primaryContainer" to (scheme.onPrimaryContainer to scheme.primaryContainer),
                    "onSecondary/secondary" to (scheme.onSecondary to scheme.secondary),
                    "onSecondaryContainer/secondaryContainer" to (scheme.onSecondaryContainer to scheme.secondaryContainer),
                    "onTertiary/tertiary" to (scheme.onTertiary to scheme.tertiary),
                    "onTertiaryContainer/tertiaryContainer" to (scheme.onTertiaryContainer to scheme.tertiaryContainer),
                    "onError/error" to (scheme.onError to scheme.error),
                    "onErrorContainer/errorContainer" to (scheme.onErrorContainer to scheme.errorContainer),
                    "inverseOnSurface/inverseSurface" to (scheme.inverseOnSurface to scheme.inverseSurface)
                )
                checks.forEach { (label, pair) ->
                    val ratio = contrastRatio(pair.first, pair.second)
                    assertTrue(
                        "${theme.id} [$mode] $label contrast ratio $ratio is below 4.5",
                        ratio >= 4.5
                    )
                }
            }
        }
    }

    @Test
    fun themePreferencesPersistsValidIdsAndRejectsInvalidIds() {
        val context = RuntimeEnvironment.getApplication()
        context.getSharedPreferences("volgatrail_appearance", Context.MODE_PRIVATE).edit().clear().commit()
        val prefs = ThemePreferences(context)

        assertEquals(VolgaTrailThemeId.DEFAULT, prefs.loadThemeId())
        assertEquals(AppearanceMode.SYSTEM, prefs.loadAppearanceMode())

        assertTrue(prefs.trySaveThemeId("hermitage_emerald"))
        assertEquals(VolgaTrailThemeId.HERMITAGE_EMERALD, prefs.loadThemeId())

        assertFalse(prefs.trySaveThemeId("invalid_theme_id"))
        assertFalse(prefs.trySaveThemeId(""))
        assertFalse(prefs.trySaveThemeId(null))
        // Previous valid selection remains intact after invalid save attempts.
        assertEquals(VolgaTrailThemeId.HERMITAGE_EMERALD, prefs.loadThemeId())

        prefs.saveAppearanceMode(AppearanceMode.DARK)
        assertEquals(AppearanceMode.DARK, ThemePreferences(context).loadAppearanceMode())

        // Direct corruption in SharedPreferences falls back safely to default.
        context.getSharedPreferences("volgatrail_appearance", Context.MODE_PRIVATE)
            .edit()
            .putString("theme_id", "corrupted_value")
            .commit()
        assertEquals(VolgaTrailThemeId.DEFAULT, ThemePreferences(context).loadThemeId())
    }

    @Test
    fun appStringsFormatsRubForEnInAndRuRuLocales() {
        val en = AppStrings.formatRub(125000.5, english = true)
        assertEquals("₽ 125,000.50", en)

        val ru = AppStrings.formatRub(125000.5, english = false)
        assertTrue("Expected Russian suffix in ru-RU output: $ru", ru.endsWith(" ₽"))

        val exactEn = AppStrings.formatRubExact(125000.0, english = true)
        assertEquals("₽ 125,000.00", exactEn)
    }

    private fun contrastRatio(foreground: Color, background: Color): Double {
        val l1 = relativeLuminance(foreground)
        val l2 = relativeLuminance(background)
        val lighter = max(l1, l2)
        val darker = min(l1, l2)
        return (lighter + 0.05) / (darker + 0.05)
    }

    private fun relativeLuminance(color: Color): Double {
        fun channel(v: Float): Double {
            val d = v.toDouble()
            return if (d <= 0.03928) d / 12.92 else ((d + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel(color.red) + 0.7152 * channel(color.green) + 0.0722 * channel(color.blue)
    }
}
