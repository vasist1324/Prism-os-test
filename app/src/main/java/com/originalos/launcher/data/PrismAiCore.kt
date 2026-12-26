package com.originalos.launcher.data

import java.util.Locale

/**
 * Prism AI v2: privacy-first intent parsing and user-taught routines.
 * This is a deterministic on-device assistant, not a generative neural model.
 * It only routes to explicitly supported launcher and Android Settings actions.
 */
object PrismAiCore {
    // Alias memory is intentionally bounded: tiny local preferences, never an unbounded data store.
    const val MAX_ALIAS_COUNT = 200
    const val MAX_ALIAS_PHRASE_LENGTH = 64
    const val MAX_ALIAS_COMMAND_LENGTH = 256

    fun isSafeAlias(phrase: String, command: String, existingCount: Int): Boolean {
        val normalizedPhrase = normalize(phrase)
        return normalizedPhrase.isNotBlank() &&
            normalizedPhrase.length <= MAX_ALIAS_PHRASE_LENGTH &&
            command.isNotBlank() &&
            command.length <= MAX_ALIAS_COMMAND_LENGTH &&
            (existingCount < MAX_ALIAS_COUNT)
    }
    sealed interface Command {
        data class TeachAlias(val phrase: String, val command: String) : Command
        data class ForgetAlias(val phrase: String) : Command
        data object ListAliases : Command
        data object ClearAliases : Command
        data class Routine(val steps: List<Command>) : Command
        data class SetMode(val mode: PrismMode) : Command
        data class SetTheme(val themeId: String, val title: String) : Command
        data class LaunchApp(val app: AppEntry) : Command
        data class AmbiguousApp(val query: String, val matches: List<String>) : Command
        data object OpenWallpaper : Command
        data object OpenWidgets : Command
        data object OpenLayout : Command
        data object OpenHomeEdit : Command
        data object OpenAppDrawer : Command
        data object ListApps : Command
        data object OpenPrismModes : Command
        data object OpenControlCentre : Command
        data object OpenSystemSettings : Command
        data object OpenInternetSettings : Command
        data object OpenSoundSettings : Command
        data object OpenDisplaySettings : Command
        data object OpenBatterySettings : Command
        data object OpenLocationSettings : Command
        data object NextTheme : Command
        data object BatteryStatus : Command
        data object CurrentTime : Command
        data object CurrentDate : Command
        data object CurrentMode : Command
        data object CurrentTheme : Command
        data object DeviceSummary : Command
        data object Help : Command
        data object Greeting : Command
        data class Unknown(val input: String) : Command
    }

    private val teachPattern = Regex(
        """^(?:teach|learn|remember|train)\s+["'](.+?)["']\s*(?:=|as|means|to do)\s*["'](.+?)["']$""",
        RegexOption.IGNORE_CASE
    )
    private val naturalTeachPattern = Regex(
        """^(?:when(?:ever)? i say)\s+["'](.+?)["']\s+(?:do|run|then)\s+["'](.+?)["']$""",
        RegexOption.IGNORE_CASE
    )
    private val forgetPattern = Regex(
        """^(?:forget|unlearn|remove)\s+["'](.+?)["']$""",
        RegexOption.IGNORE_CASE
    )
    private val routineSeparator = Regex("\\s+(?:and then|then)\\s+", RegexOption.IGNORE_CASE)

    fun normalize(value: String): String = value
        .lowercase(Locale.ROOT)
        .replace(Regex("[^\\p{L}\\p{N} ]"), " ")
        .replace(Regex("\\s+"), " ")
        .trim()

    fun parse(input: String, apps: List<AppEntry>): Command {
        val raw = input.trim()
        teachPattern.matchEntire(raw)?.let {
            return Command.TeachAlias(it.groupValues[1].trim(), it.groupValues[2].trim())
        }
        naturalTeachPattern.matchEntire(raw)?.let {
            return Command.TeachAlias(it.groupValues[1].trim(), it.groupValues[2].trim())
        }
        forgetPattern.matchEntire(raw)?.let {
            return Command.ForgetAlias(it.groupValues[1].trim())
        }

        val parts = routineSeparator.split(raw).map(String::trim).filter(String::isNotBlank)
        if (parts.size > 1) {
            if (parts.size > 4) return Command.Unknown(input)
            val steps = parts.map { parseSingle(it, apps) }
            return if (isValidRoutine(steps)) Command.Routine(steps) else Command.Unknown(input)
        }
        return parseSingle(raw, apps)
    }

    fun isValidRoutine(steps: List<Command>): Boolean {
        if (steps.size !in 2..4) return false
        if (steps.any { it is Command.Unknown || it is Command.TeachAlias || it is Command.ForgetAlias ||
                it is Command.ListAliases || it is Command.ClearAliases || it is Command.Routine ||
                it is Command.Help || it is Command.Greeting || it is Command.AmbiguousApp }) return false

        val navigationCount = steps.count(::isNavigation)
        if (navigationCount > 1) return false
        if (navigationCount == 1 && !isNavigation(steps.last())) return false
        if (steps.count { it is Command.SetMode } > 1) return false
        return true
    }

    fun isNavigation(command: Command): Boolean = when (command) {
        is Command.LaunchApp,
        Command.OpenWallpaper,
        Command.OpenWidgets,
        Command.OpenLayout,
        Command.OpenHomeEdit,
        Command.OpenAppDrawer,
        Command.OpenPrismModes,
        Command.OpenControlCentre,
        Command.OpenSystemSettings,
        Command.OpenInternetSettings,
        Command.OpenSoundSettings,
        Command.OpenDisplaySettings,
        Command.OpenBatterySettings,
        Command.OpenLocationSettings -> true
        else -> false
    }

    private fun parseSingle(raw: String, apps: List<AppEntry>): Command {
        val text = normalize(raw)
        if (text.isBlank()) return Command.Unknown(raw)
        val politeText = text
            .removePrefix("please ")
            .removePrefix("hey prism ")
            .removePrefix("can you ")
            .removePrefix("could you ")
            .removePrefix("would you ")
            .removePrefix("i want you to ")
            .trim()

        if (text in setOf("hi", "hello", "hey", "hey prism", "hello prism", "good morning", "good morning prism", "good evening", "good afternoon", "good night")) {
            return Command.Greeting
        }
        if (text in setOf("help", "what can you do", "what can prism ai do", "commands", "features", "show examples", "how do i use you")) {
            return Command.Help
        }
        if (text in setOf("list learned phrases", "what have you learned", "show learned commands", "show my shortcuts", "list my routines", "show routines")) {
            return Command.ListAliases
        }
        if (text in setOf("forget all phrases", "clear learned phrases", "delete all shortcuts", "clear prism memory")) {
            return Command.ClearAliases
        }
        if (text in setOf("status", "current mode", "what mode am i in", "which mode is active", "what is my prism mode")) {
            return Command.CurrentMode
        }
        if (text in setOf("theme", "current theme", "what theme am i using", "which theme is active", "theme status")) {
            return Command.CurrentTheme
        }
        if (text in setOf("device status", "prism status", "phone status", "how is my phone", "system summary", "give me a status report")) {
            return Command.DeviceSummary
        }
        if (text in setOf("battery", "battery status", "battery percentage", "what is my battery", "how much battery do i have", "how much battery is left", "battery level", "show battery", "check battery", "how charged is my phone")) {
            return Command.BatteryStatus
        }
        if (text in setOf("time", "what time is it", "tell me the time", "current time", "what is the time", "show time", "check the time")) {
            return Command.CurrentTime
        }
        if (text in setOf("date", "what is the date", "what date is it", "today s date", "current date", "what day is it", "show date", "check the date")) {
            return Command.CurrentDate
        }
        if (text in setOf("list apps", "list my apps", "show installed apps", "what apps do i have", "show all apps", "how many apps do i have")) {
            return Command.ListApps
        }

        val modeToken = when {
            Regex("\\b(gaming|game)\\b").containsMatchIn(politeText) -> PrismMode.GAMING
            Regex("\\bwork\\b").containsMatchIn(politeText) -> PrismMode.WORK
            Regex("\\bcasual\\b").containsMatchIn(politeText) -> PrismMode.CASUAL
            else -> null
        }
        val modeAction = listOf("switch", "change", "set", "activate", "enable", "turn on", "go to", "use", "start")
            .any { it in politeText }
        if (modeToken != null && (modeAction || politeText in setOf("gaming", "game", "work", "casual", "gaming mode", "game mode", "work mode", "casual mode"))) {
            return Command.SetMode(modeToken)
        }

        val namedTheme = listOf("obsidian", "ice", "violet", "emerald", "sunset")
            .firstOrNull { Regex("\\b$it\\b").containsMatchIn(politeText) }
        val themeAction = listOf("set", "change", "switch", "use", "activate")
            .any { it in politeText } && "theme" in politeText
        if (namedTheme != null && themeAction) {
            val title = namedTheme.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.ROOT) else it.toString() }
            return Command.SetTheme(namedTheme, title)
        }

        when {
            listOf("wallpaper", "background", "wallpaper studio", "change my wallpaper", "set my wallpaper").any { it in politeText } -> return Command.OpenWallpaper
            listOf("widget", "widgets", "add a widget", "manage widgets").any { it in politeText } -> return Command.OpenWidgets
            listOf("customize home", "customize my home", "customise home", "customise my home", "edit home", "edit my home", "home screen editor", "arrange home", "arrange my home", "organize home", "organise home", "manage home screen").any { it in politeText } -> return Command.OpenHomeEdit
            listOf("home layout", "grid size", "icon size", "layout settings", "home screen layout", "home studio").any { it in politeText } -> return Command.OpenLayout
            listOf("app drawer", "all apps", "open apps", "manage apps", "apps menu", "application drawer").any { it in politeText } -> return Command.OpenAppDrawer
            listOf("prism modes", "open modes", "mode settings", "mode manager").any { it in politeText } -> return Command.OpenPrismModes
            listOf("control centre", "control center", "quick settings", "notification shade", "notification centre", "notification center").any { it in politeText } -> return Command.OpenControlCentre
            listOf("wifi", "wi fi", "internet settings", "network settings", "mobile network", "connectivity settings").any { it in politeText } -> return Command.OpenInternetSettings
            listOf("sound settings", "volume settings", "open sound", "audio settings", "change volume", "volume controls", "ringer settings").any { it in politeText } -> return Command.OpenSoundSettings
            listOf("display settings", "brightness settings", "open display", "screen settings", "change brightness", "brightness controls").any { it in politeText } -> return Command.OpenDisplaySettings
            listOf("battery settings", "open battery settings", "power settings").any { it in politeText } -> return Command.OpenBatterySettings
            listOf("location settings", "open location", "gps settings").any { it in politeText } -> return Command.OpenLocationSettings
            listOf("android settings", "open settings", "system settings", "phone settings").any { it in politeText } -> return Command.OpenSystemSettings
            listOf("change theme", "next theme", "switch theme", "cycle theme", "change prism theme").any { it in politeText } -> return Command.NextTheme
        }

        val appPattern = Regex("^(?:(?:please|hey prism|can you|could you|would you) )*(?:open|launch|start|run|play) (.+?)(?: app)?$")
        val appMatch = appPattern.matchEntire(politeText)
        if (appMatch != null) {
            val query = appMatch.groupValues[1].trim()
            if (query.isNotBlank()) {
                val exact = apps.filter { normalize(it.label) == query || normalize(it.packageName) == query }
                val matches = if (exact.isNotEmpty()) exact else apps.filter {
                    normalize(it.label).contains(query) || normalize(it.packageName).contains(query)
                }
                if (matches.size == 1) return Command.LaunchApp(matches.first())
                if (matches.size > 1) return Command.AmbiguousApp(query, matches.take(6).map { it.label })
            }
        }

        return Command.Unknown(raw)
    }
}
