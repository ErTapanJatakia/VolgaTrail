package com.volgatrail.app.ui.theme

import android.content.Context
import org.json.JSONArray

const val MIN_TEXT_SCALE_PERCENT = 50
const val MAX_TEXT_SCALE_PERCENT = 200
const val STEP_TEXT_SCALE_PERCENT = 5

/**
 * Device-local accessibility preferences stored separately from travel records
 * so they are never transmitted or included in exported backups.
 */
data class AccessibilitySettings(
    /** Null follows Android's system font scale without double-scaling. */
    val textScalePercent: Int? = null,
    val highContrast: Boolean = false,
    val reducedMotion: Boolean = false,
    val enhancedFocusOutlines: Boolean = false,
    val explicitStatusLabels: Boolean = true
) {
    fun clampedPercent(value: Int): Int {
        val clamped = value.coerceIn(MIN_TEXT_SCALE_PERCENT, MAX_TEXT_SCALE_PERCENT)
        val remainder = clamped % STEP_TEXT_SCALE_PERCENT
        return if (remainder == 0) {
            clamped
        } else {
            val rounded = if (remainder >= 3) clamped + (STEP_TEXT_SCALE_PERCENT - remainder) else clamped - remainder
            rounded.coerceIn(MIN_TEXT_SCALE_PERCENT, MAX_TEXT_SCALE_PERCENT)
        }
    }

    fun stepped(deltaSteps: Int, systemFontScale: Float): AccessibilitySettings {
        val base = textScalePercent ?: clampedPercent((systemFontScale * 100f).toInt())
        return copy(textScalePercent = clampedPercent(base + deltaSteps * STEP_TEXT_SCALE_PERCENT))
    }

    companion object {
        fun sanitizePercent(raw: Int): Int? =
            if (raw < MIN_TEXT_SCALE_PERCENT || raw > MAX_TEXT_SCALE_PERCENT) {
                null
            } else {
                val remainder = raw % STEP_TEXT_SCALE_PERCENT
                if (remainder == 0) raw else (raw - remainder).coerceIn(MIN_TEXT_SCALE_PERCENT, MAX_TEXT_SCALE_PERCENT)
            }
    }
}

/**
 * Local-only appearance and UI state preferences stored separately from
 * [com.volgatrail.app.LocalTripStore] so existing travel records and
 * preference keys remain completely untouched.
 */
class ThemePreferences(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadThemeId(): VolgaTrailThemeId =
        VolgaTrailThemeId.fromId(prefs.getString(KEY_THEME_ID, null))

    fun saveThemeId(themeId: VolgaTrailThemeId) {
        prefs.edit().putString(KEY_THEME_ID, themeId.id).apply()
    }

    fun trySaveThemeId(rawId: String?): Boolean {
        if (!VolgaTrailThemeId.isValidId(rawId)) return false
        prefs.edit().putString(KEY_THEME_ID, rawId).apply()
        return true
    }

    fun loadAppearanceMode(): AppearanceMode =
        AppearanceMode.fromId(prefs.getString(KEY_APPEARANCE_MODE, null))

    fun saveAppearanceMode(mode: AppearanceMode) {
        prefs.edit().putString(KEY_APPEARANCE_MODE, mode.id).apply()
    }

    fun loadRecentTripIds(): List<Long> = runCatching {
        val raw = prefs.getString(KEY_RECENT_TRIP_IDS, "[]") ?: "[]"
        val array = JSONArray(raw)
        buildList {
            for (i in 0 until array.length()) {
                val id = array.optLong(i, -1L)
                if (id > 0L && id !in this) add(id)
            }
        }.take(MAX_RECENT_TRIPS)
    }.getOrDefault(emptyList())

    fun saveRecentTripIds(ids: List<Long>) {
        val array = JSONArray()
        ids.distinct().take(MAX_RECENT_TRIPS).forEach { array.put(it) }
        prefs.edit().putString(KEY_RECENT_TRIP_IDS, array.toString()).apply()
    }

    fun loadAccessibilitySettings(): AccessibilitySettings {
        val rawScale = prefs.getInt(KEY_TEXT_SCALE_PERCENT, UNSET_TEXT_SCALE)
        return AccessibilitySettings(
            textScalePercent = if (rawScale == UNSET_TEXT_SCALE) null else AccessibilitySettings.sanitizePercent(rawScale),
            highContrast = prefs.getBoolean(KEY_HIGH_CONTRAST, false),
            reducedMotion = prefs.getBoolean(KEY_REDUCED_MOTION, false),
            enhancedFocusOutlines = prefs.getBoolean(KEY_ENHANCED_FOCUS_OUTLINES, false),
            explicitStatusLabels = prefs.getBoolean(KEY_EXPLICIT_STATUS_LABELS, true)
        )
    }

    fun saveAccessibilitySettings(settings: AccessibilitySettings) {
        val sanitized = settings.textScalePercent?.let(settings::clampedPercent)
        prefs.edit()
            .putInt(KEY_TEXT_SCALE_PERCENT, sanitized ?: UNSET_TEXT_SCALE)
            .putBoolean(KEY_HIGH_CONTRAST, settings.highContrast)
            .putBoolean(KEY_REDUCED_MOTION, settings.reducedMotion)
            .putBoolean(KEY_ENHANCED_FOCUS_OUTLINES, settings.enhancedFocusOutlines)
            .putBoolean(KEY_EXPLICIT_STATUS_LABELS, settings.explicitStatusLabels)
            .apply()
    }

    private companion object {
        const val PREFS_NAME = "volgatrail_appearance"
        const val KEY_THEME_ID = "theme_id"
        const val KEY_APPEARANCE_MODE = "appearance_mode"
        const val KEY_RECENT_TRIP_IDS = "recent_trip_ids"
        const val KEY_TEXT_SCALE_PERCENT = "a11y_text_scale_percent"
        const val KEY_HIGH_CONTRAST = "a11y_high_contrast"
        const val KEY_REDUCED_MOTION = "a11y_reduced_motion"
        const val KEY_ENHANCED_FOCUS_OUTLINES = "a11y_enhanced_focus_outlines"
        const val KEY_EXPLICIT_STATUS_LABELS = "a11y_explicit_status_labels"
        const val UNSET_TEXT_SCALE = -1
        const val MAX_RECENT_TRIPS = 5
    }
}
