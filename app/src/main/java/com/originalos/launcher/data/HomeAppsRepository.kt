package com.originalos.launcher.data

import android.content.Context

/** Persisted launcher pins. App identity is stable across icon/label changes. */
data class HomeAppsState(
    val homeKeys: List<String> = emptyList(),
    val dockKeys: List<String> = emptyList()
)

fun AppEntry.homeKey(): String = "$packageName/$activityName"

class HomeAppsRepository(context: Context) {
    private val prefs = context.getSharedPreferences("prism_home_apps", Context.MODE_PRIVATE)

    @Synchronized
    fun load(installedApps: List<AppEntry>): HomeAppsState {
        val installedKeys = installedApps.map { it.homeKey() }.toSet()
        if (!prefs.getBoolean(KEY_INITIALIZED, false)) {
            val initial = HomeAppsState(
                homeKeys = installedApps.drop(4).take(16).map { it.homeKey() },
                dockKeys = installedApps.take(4).map { it.homeKey() }
            )
            save(initial)
            prefs.edit().putBoolean(KEY_INITIALIZED, true).apply()
        }

        val home = prefs.getString(KEY_HOME, null)
            ?.split(ENTRY_SEPARATOR)
            ?.filter { it.isNotBlank() && it in installedKeys }
            .orEmpty()
        val dock = prefs.getString(KEY_DOCK, null)
            ?.split(ENTRY_SEPARATOR)
            ?.filter { it.isNotBlank() && it in installedKeys }
            .orEmpty()

        return HomeAppsState(
            homeKeys = home.distinct(),
            dockKeys = dock.distinct().take(MAX_DOCK_ITEMS)
        )
    }

    @Synchronized
    fun save(state: HomeAppsState) {
        prefs.edit()
            .putString(KEY_HOME, state.homeKeys.distinct().joinToString(ENTRY_SEPARATOR))
            .putString(KEY_DOCK, state.dockKeys.distinct().take(MAX_DOCK_ITEMS).joinToString(ENTRY_SEPARATOR))
            .apply()
    }

    companion object {
        const val MAX_DOCK_ITEMS = 5
        private const val KEY_INITIALIZED = "initialized"
        private const val KEY_HOME = "home_app_keys"
        private const val KEY_DOCK = "dock_app_keys"
        private const val ENTRY_SEPARATOR = "\n"
    }
}
