package com.originalos.launcher.data

import android.graphics.drawable.Drawable

enum class AppCategory(val title: String) {
    ALL("All"),
    COMMUNICATION("Connect"),
    MEDIA("Media & Web"),
    TOOLS("Tools")
}

data class AppEntry(
    val label: String,
    val packageName: String,
    val activityName: String,
    val icon: Drawable?,
    val category: AppCategory = categorizeApp(label, packageName)
)

fun categorizeApp(label: String, packageName: String): AppCategory {
    val key = "${label.lowercase()} ${packageName.lowercase()}"
    return when {
        key.contains("mail") || key.contains("message") || key.contains("dialer") ||
            key.contains("phone") || key.contains("contact") || key.contains("meet") ->
            AppCategory.COMMUNICATION
        key.contains("chrome") || key.contains("browser") || key.contains("youtube") ||
            key.contains("photo") || key.contains("music") || key.contains("camera") ||
            key.contains("maps") ->
            AppCategory.MEDIA
        else -> AppCategory.TOOLS
    }
}

fun filterApps(
    apps: List<AppEntry>,
    query: String,
    category: AppCategory = AppCategory.ALL
): List<AppEntry> {
    val trimmed = query.trim()
    return apps.filter { app ->
        val matchesCategory = category == AppCategory.ALL || app.category == category
        val matchesQuery = trimmed.isEmpty() ||
            app.label.contains(trimmed, ignoreCase = true) ||
            app.packageName.contains(trimmed, ignoreCase = true)
        matchesCategory && matchesQuery
    }
}
