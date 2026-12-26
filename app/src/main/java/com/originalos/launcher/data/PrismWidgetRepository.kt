package com.originalos.launcher.data

import android.content.Context

data class PrismWidgetOption(
    val id: String,
    val title: String,
    val description: String,
    val sizeLabel: String
)

object PrismWidgetCatalog {
    const val CLOCK = "prism_clock"
    const val BATTERY = "prism_battery"
    const val MODES = "prism_modes"

    val options = listOf(
        PrismWidgetOption(CLOCK, "Prism Clock", "Live time and date in the Prism style.", "2 × 1"),
        PrismWidgetOption(BATTERY, "Battery", "Current battery percentage and charging state.", "2 × 1"),
        PrismWidgetOption(MODES, "Prism Modes", "See and switch between Casual, Gaming and Work.", "2 × 1")
    )
}

class PrismWidgetRepository(context: Context) {
    private val prefs = context.getSharedPreferences("prism_native_widgets", Context.MODE_PRIVATE)

    fun load(): List<String> = prefs.getString(KEY_WIDGETS, "")
        .orEmpty()
        .split(ENTRY_SEPARATOR)
        .filter { value -> PrismWidgetCatalog.options.any { it.id == value } }
        .distinct()

    fun save(widgetIds: List<String>) {
        val valid = widgetIds.filter { id -> PrismWidgetCatalog.options.any { it.id == id } }.distinct()
        prefs.edit().putString(KEY_WIDGETS, valid.joinToString(ENTRY_SEPARATOR)).apply()
    }

    companion object {
        private const val KEY_WIDGETS = "widget_ids"
        private const val ENTRY_SEPARATOR = "\n"
    }
}
