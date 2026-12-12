package com.originalos.launcher.data

import com.originalos.launcher.ui.buildTaskbarApps
import org.junit.Assert.assertEquals
import org.junit.Test

class AppFilterTest {

    private val sampleApps = listOf(
        AppEntry("Settings", "com.android.settings", ".Settings", null),
        AppEntry("Chrome", "com.android.chrome", ".Main", null),
        AppEntry("Messages", "com.google.android.apps.messaging", ".ui.ConversationListActivity", null)
    )

    @Test
    fun emptyQueryReturnsAllApps() {
        assertEquals(3, filterApps(sampleApps, "   ").size)
    }

    @Test
    fun matchesLabelOrPackageCaseInsensitively() {
        val byLabel = filterApps(sampleApps, "sett")
        assertEquals(listOf("Settings"), byLabel.map { it.label })

        val byPkg = filterApps(sampleApps, "messaging")
        assertEquals(listOf("Messages"), byPkg.map { it.label })
    }

    @Test
    fun filtersByWorkspaceCategory() {
        val media = filterApps(sampleApps, "", AppCategory.MEDIA)
        assertEquals(listOf("Chrome"), media.map { it.label })

        val comm = filterApps(sampleApps, "", AppCategory.COMMUNICATION)
        assertEquals(listOf("Messages"), comm.map { it.label })
    }

    @Test
    fun taskbarMergesPinnedAndActiveWithoutDuplicates() {
        val pinned = listOf(sampleApps[0], sampleApps[1])
        val result = buildTaskbarApps(
            allApps = sampleApps,
            pinnedApps = pinned,
            activePackages = setOf("com.android.chrome", "com.google.android.apps.messaging"),
            maxTotal = 4
        )
        assertEquals(listOf("Settings", "Chrome", "Messages"), result.map { it.label })
    }

    @Test
    fun builtInWallpapersResolveByIdWithFallback() {
        assertEquals("midnight_horizon", BuiltInWallpapers.findById("midnight_horizon").id)
        assertEquals(BuiltInWallpapers.all.first().id, BuiltInWallpapers.findById("non_existent").id)
    }

    @Test
    fun windowLaunchBoundsAreCenteredAndFitTheDisplay() {
        val bounds = centeredWindowBounds(2400, 1080)
        assertEquals(384, bounds.left)
        assertEquals(119, bounds.top)
        assertEquals(2016, bounds.right)
        assertEquals(961, bounds.bottom)
    }
}
