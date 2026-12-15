package com.originalos.launcher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PrismAiActionPolicyTest {
    private val apps = listOf(
        AppEntry("Chrome", "com.android.chrome", "com.android.chrome.Main", null),
        AppEntry("Calendar", "com.google.android.calendar", "com.google.android.calendar.Main", null),
        AppEntry("PUBG MOBILE", "com.tencent.ig", "com.tencent.ig.Main", null)
    )

    @Test
    fun acceptsOnlyExactKnownAppLaunches() {
        val plan = PrismAiActionPolicy.validate(listOf("open Chrome"), apps)
        assertEquals(1, plan?.size)
        assertTrue(plan?.single() is PrismAiCore.Command.LaunchApp)
        assertNull(PrismAiActionPolicy.validate(listOf("open a made up app"), apps))
        assertNull(PrismAiActionPolicy.validate(listOf("open Chrome and send a message"), apps))
        assertNull(PrismAiActionPolicy.validate(listOf("open Chrome; then open Calendar"), apps))
    }

    @Test
    fun acceptsCanonicalModeRoutineForConfirmationByUi() {
        val plan = PrismAiActionPolicy.validate(
            listOf("activate gaming mode", "open PUBG MOBILE"),
            apps
        )
        assertEquals(2, plan?.size)
        assertTrue(plan?.first() is PrismAiCore.Command.SetMode)
        assertTrue(plan?.last() is PrismAiCore.Command.LaunchApp)
    }

    @Test
    fun rejectsUnsupportedAndDangerousInstructions() {
        assertNull(PrismAiActionPolicy.validate(listOf("run shell command rm -rf /"), apps))
        assertNull(PrismAiActionPolicy.validate(listOf("send a text to mom"), apps))
        assertNull(PrismAiActionPolicy.validate(listOf("teach focus = activate work mode"), apps))
        assertNull(PrismAiActionPolicy.validate(listOf("activate gaming mode then open Chrome"), apps))
        assertNull(PrismAiActionPolicy.validate(listOf("activate gaming mode", "open Chrome and run rm"), apps))
        assertNull(PrismAiActionPolicy.validate(listOf("open Chrome", "open Calendar", "open PUBG MOBILE", "open Chrome", "open Calendar"), apps))
    }

    @Test
    fun rejectsAmbiguousAppsInsteadOfGuessing() {
        val duplicateApps = apps + AppEntry("Chrome", "com.example.chrome", "com.example.chrome.Main", null)
        assertNull(PrismAiActionPolicy.validate(listOf("open Chrome"), duplicateApps))
    }

    @Test
    fun acceptsOnlyCanonicalBuiltInActions() {
        assertTrue(PrismAiActionPolicy.validate(listOf("open wallpaper studio"), apps)?.single() is PrismAiCore.Command.OpenWallpaper)
        assertTrue(PrismAiActionPolicy.validate(listOf("set theme emerald"), apps)?.single() is PrismAiCore.Command.SetTheme)
        assertNull(PrismAiActionPolicy.validate(listOf("please change the theme to emerald"), apps))
        assertNull(PrismAiActionPolicy.validate(listOf("activate gaming mode now"), apps))
    }
}
