package com.volgatrail.app.ui.theme

import android.content.Context
import org.json.JSONArray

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

    private companion object {
        const val PREFS_NAME = "volgatrail_appearance"
        const val KEY_THEME_ID = "theme_id"
        const val KEY_APPEARANCE_MODE = "appearance_mode"
        const val KEY_RECENT_TRIP_IDS = "recent_trip_ids"
        const val MAX_RECENT_TRIPS = 5
    }
}
