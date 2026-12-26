package com.originalos.launcher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PrismAiCoreTest {
    private val apps = listOf(
        AppEntry("Chrome", "com.android.chrome", "com.android.chrome.Main", null),
        AppEntry("Calendar", "com.google.android.calendar", "com.google.android.calendar.Main", null),
        AppEntry("PUBG MOBILE", "com.tencent.ig", "com.tencent.ig.Main", null)
    )

    @Test
    fun launchesAnExactInstalledApp() {
        val command = PrismAiCore.parse("please open Chrome", apps)
        assertTrue(command is PrismAiCore.Command.LaunchApp)
        assertEquals("Chrome", (command as PrismAiCore.Command.LaunchApp).app.label)
    }

    @Test
    fun refusesToGuessWhenAnAppNameIsAmbiguous() {
        val duplicate = apps + AppEntry("Chrome", "com.example.chrome", "com.example.chrome.Main", null)
        assertTrue(PrismAiCore.parse("open Chrome", duplicate) is PrismAiCore.Command.AmbiguousApp)
    }

    @Test
    fun parsesOnlySupportedModeAndThemeActions() {
        assertTrue(PrismAiCore.parse("activate gaming mode", apps) is PrismAiCore.Command.SetMode)
        assertTrue(PrismAiCore.parse("set theme emerald", apps) is PrismAiCore.Command.SetTheme)
        assertTrue(PrismAiCore.parse("run shell command", apps) is PrismAiCore.Command.Unknown)
    }

    @Test
    fun parsesBoundedSafeRoutines() {
        val parsed = PrismAiCore.parse("activate work mode then open Calendar", apps)
        assertTrue(parsed is PrismAiCore.Command.Routine)
        assertTrue(PrismAiCore.isValidRoutine((parsed as PrismAiCore.Command.Routine).steps))
        assertTrue(PrismAiCore.parse("activate work mode then open Calendar then open Chrome then open PUBG MOBILE then open Calendar", apps) is PrismAiCore.Command.Unknown)
    }

    @Test
    fun supportsLocalMemoryCommands() {
        assertTrue(PrismAiCore.parse("teach \"focus\" = \"activate work mode\"", apps) is PrismAiCore.Command.TeachAlias)
        assertTrue(PrismAiCore.parse("forget \"focus\"", apps) is PrismAiCore.Command.ForgetAlias)
        assertTrue(PrismAiCore.parse("forget all phrases", apps) is PrismAiCore.Command.ClearAliases)
    }
}
