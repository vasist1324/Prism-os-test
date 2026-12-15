package com.originalos.launcher.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.graphics.Color

data class BuiltInWallpaper(
    val id: String,
    val name: String,
    val topColor: Color,
    val bottomColor: Color,
    val glowPrimary: Color,
    val glowSecondary: Color
)

sealed class WallpaperSelection {
    data class BuiltIn(val id: String) : WallpaperSelection()
    data class CustomUri(val uriString: String) : WallpaperSelection()
}

object BuiltInWallpapers {
    val all = listOf(
        BuiltInWallpaper(
            id = "obsidian_prism",
            name = "Prism Obsidian",
            topColor = Color(0xFF06080C),
            bottomColor = Color(0xFF0E131C),
            glowPrimary = Color(0xFF3B82F6),
            glowSecondary = Color(0xFF22D3EE)
        ),
        BuiltInWallpaper(
            id = "midnight_horizon",
            name = "Midnight Horizon",
            topColor = Color(0xFF070B14),
            bottomColor = Color(0xFF132238),
            glowPrimary = Color(0xFF2563EB),
            glowSecondary = Color(0xFF38BDF8)
        ),
        BuiltInWallpaper(
            id = "cobalt_pulse",
            name = "Cobalt Pulse",
            topColor = Color(0xFF0A0D12),
            bottomColor = Color(0xFF182032),
            glowPrimary = Color(0xFF60A5FA),
            glowSecondary = Color(0xFF06B6D4)
        ),
        BuiltInWallpaper(
            id = "arctic_glass",
            name = "Arctic Glass",
            topColor = Color(0xFFEAF0F8),
            bottomColor = Color(0xFFD5E1F2),
            glowPrimary = Color(0xFF2563EB),
            glowSecondary = Color(0xFF0891B2)
        )
    )

    fun findById(id: String): BuiltInWallpaper =
        all.firstOrNull { it.id == id } ?: all.first()
}

class WallpaperRepository(context: Context) {

    private val prefs = context.getSharedPreferences("prism_prefs", Context.MODE_PRIVATE)
    private val appContext = context.applicationContext

    fun loadDarkTheme(): Boolean = prefs.getBoolean(KEY_DARK_THEME, true)

    fun loadThemeId(): String {
        // Migrate existing installations without changing their saved appearance.
        return prefs.getString(KEY_THEME_ID, null)
            ?: if (loadDarkTheme()) THEME_OBSIDIAN else THEME_ICE
    }

    fun saveThemeId(themeId: String) {
        prefs.edit().putString(KEY_THEME_ID, themeId).apply()
    }

    fun saveDarkTheme(isDark: Boolean) {
        prefs.edit().putBoolean(KEY_DARK_THEME, isDark).apply()
    }

    fun loadWallpaper(): WallpaperSelection {
        val type = prefs.getString(KEY_WALLPAPER_TYPE, TYPE_BUILTIN)
        if (type == TYPE_URI) {
            val uri = prefs.getString(KEY_WALLPAPER_URI, null)
            if (!uri.isNullOrBlank()) {
                return WallpaperSelection.CustomUri(uri)
            }
        }
        val id = prefs.getString(KEY_WALLPAPER_ID, BuiltInWallpapers.all.first().id)
            ?: BuiltInWallpapers.all.first().id
        return WallpaperSelection.BuiltIn(id)
    }

    fun saveWallpaper(selection: WallpaperSelection) {
        when (selection) {
            is WallpaperSelection.BuiltIn -> {
                prefs.edit()
                    .putString(KEY_WALLPAPER_TYPE, TYPE_BUILTIN)
                    .putString(KEY_WALLPAPER_ID, selection.id)
                    .apply()
            }
            is WallpaperSelection.CustomUri -> {
                runCatching {
                    appContext.contentResolver.takePersistableUriPermission(
                        Uri.parse(selection.uriString),
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                }
                prefs.edit()
                    .putString(KEY_WALLPAPER_TYPE, TYPE_URI)
                    .putString(KEY_WALLPAPER_URI, selection.uriString)
                    .apply()
            }
        }
    }

    companion object {
        private const val KEY_DARK_THEME = "is_dark_theme"
        private const val KEY_THEME_ID = "prism_theme_id"
        private const val THEME_OBSIDIAN = "obsidian"
        private const val THEME_ICE = "ice"
        private const val KEY_WALLPAPER_TYPE = "wallpaper_type"
        private const val KEY_WALLPAPER_ID = "wallpaper_builtin_id"
        private const val KEY_WALLPAPER_URI = "wallpaper_uri"
        private const val TYPE_BUILTIN = "builtin"
        private const val TYPE_URI = "uri"
    }
}
