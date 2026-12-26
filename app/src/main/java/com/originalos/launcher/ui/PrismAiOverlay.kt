package com.originalos.launcher.ui

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.originalos.launcher.data.AppEntry
import com.originalos.launcher.data.PrismAiCore
import com.originalos.launcher.data.PrismMode
import com.originalos.launcher.ui.theme.LocalPrismColors

private data class PrismAiMessage(val fromAssistant: Boolean, val text: String)

@Composable
fun PrismAiOverlay(
    apps: List<AppEntry>,
    activePrismMode: PrismMode,
    currentTime: String,
    currentDate: String,
    batteryPercent: Int,
    themeName: String,
    onPrismModeChange: (PrismMode) -> Unit,
    onLaunchApp: (AppEntry) -> Unit,
    onToggleTheme: () -> Unit,
    onOpenWallpaper: () -> Unit,
    onOpenWidgets: () -> Unit,
    onOpenLayout: () -> Unit,
    onOpenHomeEdit: () -> Unit,
    onOpenAppDrawer: () -> Unit,
    onOpenPrismModes: () -> Unit,
    onOpenControlCentre: () -> Unit,
    onOpenSystemSettings: () -> Unit,
    onOpenInternetSettings: () -> Unit,
    onOpenSoundSettings: () -> Unit,
    onOpenDisplaySettings: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onOpenLocationSettings: () -> Unit,
    onClose: () -> Unit
) {
    val colors = LocalPrismColors.current
    val context = LocalContext.current
    val preferences = remember(context) { context.getSharedPreferences("prism_ai_memory", Context.MODE_PRIVATE) }
    val learnedAliases = remember { mutableStateMapOf<String, String>() }
    val messages = remember { mutableStateListOf<PrismAiMessage>() }
    val listState = rememberLazyListState()
    var input by remember { mutableStateOf("") }
    var pendingMode by remember { mutableStateOf<PrismMode?>(null) }
    var pendingRoutine by remember { mutableStateOf<List<PrismAiCore.Command>?>(null) }
    var pendingClearAliases by remember { mutableStateOf(false) }

    LaunchedEffect(preferences) {
        preferences.all.entries
            .filter { it.key.startsWith("alias:") && it.value is String }
            .take(PrismAiCore.MAX_ALIAS_COUNT)
            .forEach { (key, value) ->
                val phrase = key.removePrefix("alias:")
                val command = value as String
                if (phrase.length <= PrismAiCore.MAX_ALIAS_PHRASE_LENGTH &&
                    command.length <= PrismAiCore.MAX_ALIAS_COMMAND_LENGTH) {
                    learnedAliases[phrase] = command
                }
            }
    }
    LaunchedEffect(Unit) {
        if (messages.isEmpty()) messages.add(
            PrismAiMessage(true, "Hey! I'm Prism AI. I run entirely on this device: no cloud model, account, API key or network connection. I can control supported Prism features, launch apps, report device status and learn local shortcuts. Try: teach \"focus time\" = \"activate work mode then open Spotify\".")
        )
    }
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.lastIndex)
    }

    fun reply(text: String) { messages.add(PrismAiMessage(true, text)) }

    fun applyTheme(themeId: String, title: String) {
        val themes = listOf("obsidian", "ice", "violet", "emerald", "sunset")
        val current = themes.indexOfFirst { it.equals(themeName, true) }.coerceAtLeast(0)
        val target = themes.indexOf(themeId)
        if (target < 0) { reply("I don't know the theme $title."); return }
        repeat((target - current + themes.size) % themes.size) { onToggleTheme() }
        reply(if (target == current) "$title is already active." else "Switched Prism theme to $title.")
    }

    fun navigate(command: PrismAiCore.Command): Boolean {
        when (command) {
            is PrismAiCore.Command.LaunchApp -> { reply("Opening ${command.app.label}."); onClose(); onLaunchApp(command.app) }
            PrismAiCore.Command.OpenWallpaper -> { reply("Opening Wallpaper Studio."); onClose(); onOpenWallpaper() }
            PrismAiCore.Command.OpenWidgets -> { reply("Opening widgets."); onClose(); onOpenWidgets() }
            PrismAiCore.Command.OpenLayout -> { reply("Opening Home Layout."); onClose(); onOpenLayout() }
            PrismAiCore.Command.OpenHomeEdit -> { reply("Opening Customize Home."); onClose(); onOpenHomeEdit() }
            PrismAiCore.Command.OpenAppDrawer -> { reply("Opening your apps."); onClose(); onOpenAppDrawer() }
            PrismAiCore.Command.OpenPrismModes -> { reply("Opening Prism Modes."); onClose(); onOpenPrismModes() }
            PrismAiCore.Command.OpenControlCentre -> { reply("Opening Control Centre."); onClose(); onOpenControlCentre() }
            PrismAiCore.Command.OpenSystemSettings -> { reply("Opening Android Settings."); onClose(); onOpenSystemSettings() }
            PrismAiCore.Command.OpenInternetSettings -> { reply("Opening Internet settings."); onClose(); onOpenInternetSettings() }
            PrismAiCore.Command.OpenSoundSettings -> { reply("Opening Sound settings."); onClose(); onOpenSoundSettings() }
            PrismAiCore.Command.OpenDisplaySettings -> { reply("Opening Display settings."); onClose(); onOpenDisplaySettings() }
            PrismAiCore.Command.OpenBatterySettings -> { reply("Opening Battery settings."); onClose(); onOpenBatterySettings() }
            PrismAiCore.Command.OpenLocationSettings -> { reply("Opening Location settings."); onClose(); onOpenLocationSettings() }
            else -> return false
        }
        return true
    }

    fun runSteps(steps: List<PrismAiCore.Command>) {
        val last = steps.lastOrNull()
        val navigationLast = last != null && PrismAiCore.isNavigation(last)
        (if (navigationLast) steps.dropLast(1) else steps).forEach { step ->
            when (step) {
                is PrismAiCore.Command.SetMode -> { onPrismModeChange(step.mode); reply("Prism Mode set to ${step.mode.title}.") }
                is PrismAiCore.Command.SetTheme -> applyTheme(step.themeId, step.title)
                PrismAiCore.Command.NextTheme -> { onToggleTheme(); reply("Changed to the next Prism theme.") }
                PrismAiCore.Command.BatteryStatus -> reply("Battery: ${batteryPercent.coerceIn(0, 100)}%.")
                PrismAiCore.Command.CurrentTime -> reply("It's $currentTime.")
                PrismAiCore.Command.CurrentDate -> reply("Today is $currentDate.")
                PrismAiCore.Command.CurrentMode -> reply("Active mode: ${activePrismMode.title}.")
                PrismAiCore.Command.CurrentTheme -> reply("Current theme: $themeName.")
                PrismAiCore.Command.DeviceSummary -> reply("Device status:\nMode: ${activePrismMode.title}\nTheme: $themeName\nBattery: ${batteryPercent.coerceIn(0, 100)}%\nTime: $currentTime\nDate: $currentDate")
                PrismAiCore.Command.ListApps -> {
                    val names = apps.map { it.label }.distinct().sorted().take(30)
                    reply(if (names.isEmpty()) "No launchable apps found." else "Installed apps:\n" + names.joinToString("\n") { "• $it" })
                }
                else -> Unit
            }
        }
        if (navigationLast && last != null) navigate(last) else reply("Routine complete.")
    }

    fun execute(command: PrismAiCore.Command) {
        when (command) {
            is PrismAiCore.Command.TeachAlias -> {
                val key = PrismAiCore.normalize(command.phrase)
                val target = PrismAiCore.parse(command.command, apps)
                val invalid = key.isBlank() || target is PrismAiCore.Command.Unknown ||
                    target is PrismAiCore.Command.TeachAlias || target is PrismAiCore.Command.ForgetAlias ||
                    target is PrismAiCore.Command.ListAliases || target is PrismAiCore.Command.ClearAliases ||
                    target is PrismAiCore.Command.Greeting || target is PrismAiCore.Command.Help
                val safeSize = learnedAliases.containsKey(key) || learnedAliases.size < PrismAiCore.MAX_ALIAS_COUNT
                if (invalid || !PrismAiCore.isSafeAlias(command.phrase, command.command, if (safeSize) 0 else PrismAiCore.MAX_ALIAS_COUNT) ||
                    !safeSize || (target is PrismAiCore.Command.Routine && !PrismAiCore.isValidRoutine(target.steps))) {
                    reply("I can only learn supported Prism commands and safe routines.")
                } else {
                    learnedAliases[key] = command.command
                    preferences.edit().putString("alias:$key", command.command).apply()
                    reply("Learned locally on this device: \"${command.phrase}\".")
                }
            }
            is PrismAiCore.Command.ForgetAlias -> {
                val key = PrismAiCore.normalize(command.phrase)
                if (learnedAliases.remove(key) != null) { preferences.edit().remove("alias:$key").apply(); reply("Forgot that local shortcut.") }
                else reply("I don't have that shortcut.")
            }
            PrismAiCore.Command.ListAliases -> reply(if (learnedAliases.isEmpty()) "No learned shortcuts yet." else learnedAliases.entries.sortedBy { it.key }.joinToString("\n") { "• ${it.key} → ${it.value}" })
            PrismAiCore.Command.ClearAliases -> {
                pendingClearAliases = true
                reply("Clear all ${learnedAliases.size} learned shortcuts from this device? Reply confirm or cancel.")
            }
            is PrismAiCore.Command.Routine -> {
                if (command.steps.filterIsInstance<PrismAiCore.Command.SetMode>().any { it.mode != activePrismMode }) {
                    pendingRoutine = command.steps
                    reply("This routine changes Prism Mode. Reply confirm to run it, or cancel.")
                } else runSteps(command.steps)
            }
            is PrismAiCore.Command.SetMode -> {
                if (command.mode == activePrismMode) reply("${command.mode.title} is already active.")
                else { pendingMode = command.mode; reply("Switch to ${command.mode.title}? Reply confirm or cancel.") }
            }
            is PrismAiCore.Command.AmbiguousApp -> reply("More than one app matches \"${command.query}\": ${command.matches.joinToString()}. Type the full app name.")
            PrismAiCore.Command.BatteryStatus -> reply("Battery: ${batteryPercent.coerceIn(0, 100)}%.")
            PrismAiCore.Command.CurrentTime -> reply("It's $currentTime.")
            PrismAiCore.Command.CurrentDate -> reply("Today is $currentDate.")
            PrismAiCore.Command.CurrentMode -> reply("Active mode: ${activePrismMode.title}.")
            PrismAiCore.Command.CurrentTheme -> reply("Current theme: $themeName.")
            PrismAiCore.Command.DeviceSummary -> reply("Device status:\nMode: ${activePrismMode.title}\nTheme: $themeName\nBattery: ${batteryPercent.coerceIn(0, 100)}%\nTime: $currentTime\nDate: $currentDate")
            PrismAiCore.Command.ListApps -> reply("Installed apps:\n" + apps.map { it.label }.distinct().sorted().take(30).joinToString("\n") { "• $it" })
            PrismAiCore.Command.NextTheme -> { onToggleTheme(); reply("Changed to the next Prism theme.") }
            is PrismAiCore.Command.SetTheme -> applyTheme(command.themeId, command.title)
            PrismAiCore.Command.Greeting -> reply("Hey! I run locally and can launch apps, change Prism settings, report device status and learn shortcuts. Type help for examples.")
            PrismAiCore.Command.Help -> reply("I can launch installed apps; open Prism screens and Android settings; change themes and modes; report battery, time, date and device status; list apps; and learn shortcuts.\n\nTeach: teach \"focus\" = \"activate work mode then open Calendar\"\nManage: list learned phrases • forget \"focus\" • forget all phrases.")
            is PrismAiCore.Command.Unknown -> reply("I don't recognise that supported command. Try \"help\", \"open Chrome\" or \"device status\". I only process commands on this device.")
            else -> if (!navigate(command)) reply("I couldn't safely perform that action. Type help for supported commands.")
        }
    }

    fun submit() {
        val raw = input.trim()
        if (raw.isBlank()) return
        input = ""
        messages.add(PrismAiMessage(false, raw))
        val normalized = PrismAiCore.normalize(raw)
        if (pendingClearAliases) {
            pendingClearAliases = false
            if (normalized in setOf("yes", "confirm", "do it", "go ahead", "clear")) {
                learnedAliases.clear()
                preferences.edit().clear().apply()
                reply("All local shortcuts cleared from this device.")
            } else reply("Memory clear cancelled. Your shortcuts are unchanged.")
            return
        }
        pendingRoutine?.let { queued ->
            pendingRoutine = null
            if (normalized in setOf("yes", "confirm", "do it", "go ahead", "run it")) runSteps(queued)
            else reply("Routine cancelled. No changes made.")
            return
        }
        pendingMode?.let { mode ->
            pendingMode = null
            if (normalized in setOf("yes", "confirm", "do it", "go ahead", "switch")) {
                onPrismModeChange(mode); reply("Confirmed. ${mode.title} mode is now active.")
            } else reply("Mode change cancelled.")
            return
        }
        execute(PrismAiCore.parse(learnedAliases[normalized] ?: raw, apps))
    }

    Box(Modifier.fillMaxSize().background(colors.scrim).padding(12.dp), contentAlignment = Alignment.Center) {
        Column(
            Modifier.fillMaxSize().clip(RoundedCornerShape(28.dp)).background(colors.surfaceElevated)
                .border(1.dp, colors.border, RoundedCornerShape(28.dp)).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Column(Modifier.weight(1f)) {
                    Text("PRISM AI", color = colors.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text("On-device only • ${learnedAliases.size} learned shortcut(s)", color = colors.textSecondary, fontSize = 11.sp)
                }
                TextButton(onClick = onClose) { Text("Close") }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                TextButton(onClick = { input = "help" }) { Text("Help") }
                TextButton(onClick = { input = "device status" }) { Text("Device status") }
                TextButton(onClick = { input = "list apps" }) { Text("List apps") }
            }
            LazyColumn(Modifier.weight(1f).fillMaxWidth(), state = listState, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(messages) { message ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (message.fromAssistant) Arrangement.Start else Arrangement.End) {
                        Box(Modifier.widthIn(max = 320.dp).clip(RoundedCornerShape(18.dp))
                            .background(if (message.fromAssistant) colors.surface else colors.accentPrimary.copy(alpha = 0.20f))
                            .border(1.dp, if (message.fromAssistant) colors.border else colors.accentPrimary.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
                            .padding(horizontal = 13.dp, vertical = 10.dp)) {
                            Text(message.text, color = colors.textPrimary, fontSize = 13.sp)
                        }
                    }
                }
            }
            OutlinedTextField(value = input, onValueChange = { input = it }, modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Tell Prism what to do or teach it a shortcut…") }, singleLine = true)
            Button(onClick = { submit() }, enabled = input.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Text("Send") }
            Text("Offline, private and account-free. Try: open Chrome • set theme to Emerald • teach \"focus\" = \"activate work mode then open Calendar\"",
                color = colors.textSecondary, fontSize = 10.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(2.dp))
        }
    }
}
