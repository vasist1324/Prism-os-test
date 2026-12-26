package com.originalos.launcher.data

import android.content.Context

/** User-controlled home workspace layout preferences. */
data class HomeLayoutSettings(
    val columns: Int = 4,
    val iconSizeDp: Int = 56,
    val showClock: Boolean = true,
    val showDate: Boolean = true,
    val showDock: Boolean = true
) {
    fun normalized(): HomeLayoutSettings = copy(
        columns = columns.coerceIn(3, 5),
        iconSizeDp = iconSizeDp.coerceIn(44, 64)
    )
}

class HomeLayoutRepository(context: Context) {
    private val prefs = context.getSharedPreferences("prism_home_layout", Context.MODE_PRIVATE)

    fun load(): HomeLayoutSettings = HomeLayoutSettings(
        columns = prefs.getInt(KEY_COLUMNS, 4),
        iconSizeDp = prefs.getInt(KEY_ICON_SIZE, 56),
        showClock = prefs.getBoolean(KEY_SHOW_CLOCK, true),
        showDate = prefs.getBoolean(KEY_SHOW_DATE, true),
        showDock = prefs.getBoolean(KEY_SHOW_DOCK, true)
    ).normalized()

    fun save(settings: HomeLayoutSettings) {
        val value = settings.normalized()
        prefs.edit()
            .putInt(KEY_COLUMNS, value.columns)
            .putInt(KEY_ICON_SIZE, value.iconSizeDp)
            .putBoolean(KEY_SHOW_CLOCK, value.showClock)
            .putBoolean(KEY_SHOW_DATE, value.showDate)
            .putBoolean(KEY_SHOW_DOCK, value.showDock)
            .apply()
    }

    companion object {
        private const val KEY_COLUMNS = "columns"
        private const val KEY_ICON_SIZE = "icon_size_dp"
        private const val KEY_SHOW_CLOCK = "show_clock"
        private const val KEY_SHOW_DATE = "show_date"
        private const val KEY_SHOW_DOCK = "show_dock"
    }
}
