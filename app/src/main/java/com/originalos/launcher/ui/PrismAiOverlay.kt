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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.originalos.launcher.data.AppEntry
import com.originalos.launcher.data.PrismAiCore
import com.originalos.launcher.data.PrismAiCredentialStore
import com.originalos.launcher.data.PrismAiCloudClient
import com.originalos.launcher.data.PrismAiCloudException
import com.originalos.launcher.data.PrismAiChatMessage
import com.originalos.launcher.data.PrismAiActionPolicy
import com.originalos.launcher.data.PrismMode
import com.originalos.launcher.ui.theme.LocalPrismColors
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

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
    val preferences = remember(context) {
        context.getSharedPreferences("prism_ai_memory", Context.MODE_PRIVATE)
    }
    val cloudPreferences = remember(context) {
        context.getSharedPreferences("prism_ai_cloud_settings", Context.MODE_PRIVATE)
    }
    val credentialStore = remember(context) { PrismAiCredentialStore(context) }
    val coroutineScope = rememberCoroutineScope()
    val learnedAliases = remember { mutableStateMapOf<String, String>() }
    val messages = remember { mutableStateListOf<PrismAiMessage>() }
    val cloudHistory = remember { mutableStateListOf<PrismAiChatMessage>() }
    val listState = rememberLazyListState()
    var input by remember { mutableStateOf("") }
    var pendingMode by remember { mutableStateOf<PrismMode?>(null) }
    var pendingRoutine by remember { mutableStateOf<List<PrismAiCore.Command>?>(null) }
    var pendingCloudCommands by remember { mutableStateOf<List<PrismAiCore.Command>?>(null) }
    var cloudEnabled by remember { mutableStateOf(false) }
    var cloudConfigured by remember { mutableStateOf(false) }
    var cloudSettingsOpen by remember { mutableStateOf(false) }
    var apiKeyDraft by remember { mutableStateOf("") }
    var modelId by remember { mutableStateOf(PrismAiCloudClient.DEFAULT_MODEL) }
    var cloudStatus by remember { mutableStateOf("Local AI is ready. Cloud AI is optional.") }
    var isBusy by remember { mutableStateOf(false) }

    LaunchedEffect(preferences) {
        preferences.all.forEach { (key, value) ->
            if (key.startsWith("alias:") && value is String) {
                learnedAliases[key.removePrefix("alias:")] = value
            }
        }
    }
    LaunchedEffect(cloudPreferences, credentialStore) {
        cloudConfigured = credentialStore.hasApiKey()
        modelId = cloudPreferences.getString("model", PrismAiCloudClient.DEFAULT_MODEL)
            ?: PrismAiCloudClient.DEFAULT_MODEL
        cloudEnabled = cloudPreferences.getBoolean("enabled", false) && cloudConfigured
        if (!cloudConfigured) cloudEnabled = false
    }
    LaunchedEffect(Unit) {
        if (messages.isEmpty()) {
            messages.add(
                PrismAiMessage(
                    true,
                    "Hey! I'm Prism AI. I can control supported Prism features, launch installed apps, report device status, and learn local shortcuts. I work offline by default; connect an optional cloud model in AI Engine settings for more flexible conversation. Try: teach \"focus time\" = \"activate work mode then open Spotify\"."
                )
            )
        }
    }
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.lastIndex)
    }

    fun addReply(text: String) {
        messages.add(PrismAiMessage(true, text))
    }

    fun applyTheme(themeId: String, title: String) {
        val themes = listOf(
            "obsidian" to "Obsidian",
            "ice" to "Ice",
            "violet" to "Violet",
            "emerald" to "Emerald",
            "sunset" to "Sunset"
        )
        val currentIndex = themes.indexOfFirst { it.second.equals(themeName, ignoreCase = true) }.coerceAtLeast(0)
        val targetIndex = themes.indexOfFirst { it.first == themeId }
        if (targetIndex < 0) {
            addReply("I don't know the theme $title.")
            return
        }
        val changes = (targetIndex - currentIndex + themes.size) % themes.size
        repeat(changes) { onToggleTheme() }
        addReply(if (changes == 0) "$title is already your active Prism theme." else "Switched Prism theme to $title.")
    }

    fun handleNavigation(command: PrismAiCore.Command): Boolean {
        when (command) {
            is PrismAiCore.Command.LaunchApp -> {
                addReply("Opening ${command.app.label}.")
                onClose(); onLaunchApp(command.app)
            }
            PrismAiCore.Command.OpenWallpaper -> {
                addReply("Opening Wallpaper Studio.")
                onClose(); onOpenWallpaper()
            }
            PrismAiCore.Command.OpenWidgets -> {
                addReply("Opening the widget picker.")
                onClose(); onOpenWidgets()
            }
            PrismAiCore.Command.OpenLayout -> {
                addReply("Opening Home Layout settings.")
                onClose(); onOpenLayout()
            }
            PrismAiCore.Command.OpenHomeEdit -> {
                addReply("Opening Customize Home.")
                onClose(); onOpenHomeEdit()
            }
            PrismAiCore.Command.OpenAppDrawer -> {
                addReply("Opening your apps.")
                onClose(); onOpenAppDrawer()
            }
            PrismAiCore.Command.OpenPrismModes -> {
                addReply("Opening Prism Modes.")
                onClose(); onOpenPrismModes()
            }
            PrismAiCore.Command.OpenControlCentre -> {
                addReply("Opening the Prism Control Centre.")
                onClose(); onOpenControlCentre()
            }
            PrismAiCore.Command.OpenSystemSettings -> {
                addReply("Opening Android Settings.")
                onClose(); onOpenSystemSettings()
            }
            PrismAiCore.Command.OpenInternetSettings -> {
                addReply("Opening Android's Internet panel.")
                onClose(); onOpenInternetSettings()
            }
            PrismAiCore.Command.OpenSoundSettings -> {
                addReply("Opening Sound settings.")
                onClose(); onOpenSoundSettings()
            }
            PrismAiCore.Command.OpenDisplaySettings -> {
                addReply("Opening Display settings.")
                onClose(); onOpenDisplaySettings()
            }
            PrismAiCore.Command.OpenBatterySettings -> {
                addReply("Opening Battery settings.")
                onClose(); onOpenBatterySettings()
            }
            PrismAiCore.Command.OpenLocationSettings -> {
                addReply("Opening Location settings.")
                onClose(); onOpenLocationSettings()
            }
            else -> return false
        }
        return true
    }

    fun executeRoutine(steps: List<PrismAiCore.Command>) {
        val hasNavigation = steps.lastOrNull()?.let { PrismAiCore.isNavigation(it) } == true
        val actionSteps = if (hasNavigation) steps.dropLast(1) else steps
        actionSteps.forEach { step ->
            when (step) {
                is PrismAiCore.Command.SetMode -> {
                    onPrismModeChange(step.mode)
                    addReply("Prism Mode set to ${step.mode.title}.")
                }
                PrismAiCore.Command.NextTheme -> {
                    onToggleTheme()
                    addReply("Moved to the next Prism theme from $themeName.")
                }
                is PrismAiCore.Command.SetTheme -> applyTheme(step.themeId, step.title)
                PrismAiCore.Command.BatteryStatus -> addReply("Battery is at ${batteryPercent.coerceIn(0, 100)}%.")
                PrismAiCore.Command.CurrentTime -> addReply("It's $currentTime.")
                PrismAiCore.Command.CurrentDate -> addReply("Today is $currentDate.")
                PrismAiCore.Command.CurrentMode -> addReply("Your active Prism Mode is ${activePrismMode.title}.")
                PrismAiCore.Command.CurrentTheme -> addReply("Your current Prism theme is $themeName.")
                PrismAiCore.Command.DeviceSummary -> addReply(
                    "Prism status:\n• Mode: ${activePrismMode.title}\n• Theme: $themeName\n• Battery: ${batteryPercent.coerceIn(0, 100)}%\n• Time: $currentTime\n• Date: $currentDate"
                )
                PrismAiCore.Command.ListApps -> {
                    val names = apps.map { it.label }.distinct().sorted().take(24)
                    addReply(if (names.isEmpty()) "I couldn't find any launchable apps." else "Installed apps${if (apps.size > names.size) " (first ${names.size})" else ""}:\n" + names.joinToString("\n") { "• $it" })
                }
                else -> Unit
            }
        }
        if (hasNavigation) {
            handleNavigation(steps.last())
        } else {
            addReply("Routine complete.")
        }
    }

    fun executeParsedCommand(command: PrismAiCore.Command) {
        when (command) {
            is PrismAiCore.Command.TeachAlias -> {
                val key = PrismAiCore.normalize(command.phrase)
                val target = PrismAiCore.parse(command.command, apps)
                val safeToLearn = key.isNotBlank() && target !is PrismAiCore.Command.Unknown &&
                    target !is PrismAiCore.Command.TeachAlias && target !is PrismAiCore.Command.ForgetAlias &&
                    target !is PrismAiCore.Command.ListAliases && target !is PrismAiCore.Command.ClearAliases &&
                    target !is PrismAiCore.Command.Greeting && target !is PrismAiCore.Command.Help
                if (!safeToLearn || (target is PrismAiCore.Command.Routine && !PrismAiCore.isValidRoutine(target.steps))) {
                    addReply("I can learn supported commands and safe routines. Example: teach \"focus time\" = \"activate work mode then open Spotify\".")
                } else {
                    learnedAliases[key] = command.command
                    preferences.edit().putString("alias:$key", command.command).apply()
                    addReply("Learned and saved on this device: \"${command.phrase}\" means \"${command.command}\". This shortcut will survive a restart.")
                }
            }
            is PrismAiCore.Command.ForgetAlias -> {
                val key = PrismAiCore.normalize(command.phrase)
                if (learnedAliases.remove(key) != null) {
                    preferences.edit().remove("alias:$key").apply()
                    addReply("Forgot the shortcut \"${command.phrase}\" on this device.")
                } else addReply("I don't have a learned shortcut called \"${command.phrase}\".")
            }
            PrismAiCore.Command.ListAliases -> {
                val list = learnedAliases.keys.sorted()
                addReply(if (list.isEmpty()) "I haven't learned any shortcuts yet. Teach one with: teach \"focus time\" = \"activate work mode\"." else "Learned shortcuts and routines:\n" + list.joinToString("\n") { "• $it → ${learnedAliases[it]}" })
            }
            PrismAiCore.Command.ClearAliases -> {
                learnedAliases.clear()
                preferences.edit().clear().apply()
                addReply("All locally learned phrases and routines have been cleared.")
            }
            is PrismAiCore.Command.Routine -> {
                val requestedMode = command.steps.filterIsInstance<PrismAiCore.Command.SetMode>().firstOrNull()?.mode
                if (requestedMode != null && requestedMode != activePrismMode) {
                    pendingRoutine = command.steps
                    addReply("This routine includes changing Prism Mode to ${requestedMode.title}. Reply \"confirm\" to run the full routine, or \"cancel\" to stop.")
                } else {
                    executeRoutine(command.steps)
                }
            }
            is PrismAiCore.Command.SetMode -> {
                if (command.mode == activePrismMode) {
                    addReply("${command.mode.title} mode is already active.")
                } else {
                    pendingMode = command.mode
                    addReply("Switch from ${activePrismMode.title} to ${command.mode.title}? Reply \"confirm\" to apply or \"cancel\" to keep the current mode.")
                }
            }
            is PrismAiCore.Command.AmbiguousApp -> {
                addReply("I found more than one match for \"${command.query}\": ${command.matches.joinToString(", ")}. Please type the full app name.")
            }
            PrismAiCore.Command.BatteryStatus -> addReply("Battery is at ${batteryPercent.coerceIn(0, 100)}%.")
            PrismAiCore.Command.CurrentTime -> addReply("It's $currentTime.")
            PrismAiCore.Command.CurrentDate -> addReply("Today is $currentDate.")
            PrismAiCore.Command.CurrentMode -> addReply("Your active Prism Mode is ${activePrismMode.title}.")
            PrismAiCore.Command.CurrentTheme -> addReply("Your current Prism theme is $themeName.")
            PrismAiCore.Command.DeviceSummary -> addReply(
                "Prism status:\n• Mode: ${activePrismMode.title}\n• Theme: $themeName\n• Battery: ${batteryPercent.coerceIn(0, 100)}%\n• Time: $currentTime\n• Date: $currentDate"
            )
            PrismAiCore.Command.ListApps -> {
                val names = apps.map { it.label }.distinct().sorted().take(24)
                addReply(if (names.isEmpty()) "I couldn't find any launchable apps." else "Installed apps${if (apps.size > names.size) " (first ${names.size})" else ""}:\n" + names.joinToString("\n") { "• $it" })
            }
            PrismAiCore.Command.NextTheme -> {
                onToggleTheme()
                addReply("Changing to the next Prism theme from $themeName.")
            }
            is PrismAiCore.Command.SetTheme -> applyTheme(command.themeId, command.title)
            PrismAiCore.Command.Greeting -> addReply("Hey! What should we do? I can open apps, customize Home, change themes, open settings, and run learned routines. Try \"help\".")
            PrismAiCore.Command.Help -> addReply(
                "I understand natural variations of commands. I can open installed apps; open Wallpaper Studio, Widgets, Customize Home, Home Layout, App Drawer, Control Centre, Prism Modes and Android settings; change to the next Prism theme; report battery, time, date, mode and theme; choose any of the five built-in themes by name; list apps; and learn shortcuts or routines.\n\nTeach: teach \"focus time\" = \"activate work mode\"\nRoutine: teach \"stream time\" = \"activate casual mode then open Spotify\"\nNatural form: when I say \"study\" do \"activate work mode then open Calendar\"\nManage memory: list learned phrases • forget \"study\" • forget all phrases"
            )
            is PrismAiCore.Command.Unknown -> {
                val learnedHint = if (learnedAliases.isEmpty()) "" else " I remember ${learnedAliases.size} custom shortcut(s)."
                addReply("I don't recognise that command yet. Try a phrase like \"please open Chrome\", \"customize my home screen\", or \"device status\". You can also teach me a shortcut.$learnedHint")
            }
            else -> {
                if (!handleNavigation(command)) addReply("I couldn't safely perform that action. Try \"help\" to see supported commands.")
            }
        }
    }

    fun executeLocalCommand(raw: String) {
        if (raw.isBlank()) return
        val normalized = PrismAiCore.normalize(raw)

        val queuedCloudCommands = pendingCloudCommands
        if (queuedCloudCommands != null) {
            if (normalized in setOf("yes", "confirm", "do it", "go ahead", "run it")) {
                pendingCloudCommands = null
                addReply("Confirmed. Running the approved Prism actions.")
                executeRoutine(queuedCloudCommands)
                return
            }
            if (normalized in setOf("no", "cancel", "stop", "never mind")) {
                pendingCloudCommands = null
                addReply("Cloud-proposed actions cancelled. No device action was run.")
                return
            }
            pendingCloudCommands = null
        }

        val queuedRoutine = pendingRoutine
        if (queuedRoutine != null) {
            if (normalized in setOf("yes", "confirm", "do it", "go ahead", "run it")) {
                pendingRoutine = null
                executeRoutine(queuedRoutine)
                return
            }
            if (normalized in setOf("no", "cancel", "stop", "never mind")) {
                pendingRoutine = null
                addReply("Routine cancelled. No changes were made.")
                return
            }
            pendingRoutine = null
        }

        val pending = pendingMode
        if (pending != null && normalized in setOf("yes", "confirm", "do it", "switch", "go ahead")) {
            onPrismModeChange(pending)
            addReply("Confirmed. Prism Mode is now ${pending.title}.")
            pendingMode = null
            return
        }
        if (pending != null && normalized in setOf("no", "cancel", "stop", "never mind")) {
            addReply("Mode change cancelled. ${activePrismMode.title} mode remains active.")
            pendingMode = null
            return
        }
        if (pending != null) pendingMode = null

        val rememberedCommand = learnedAliases[normalized]
        val command = PrismAiCore.parse(rememberedCommand ?: raw, apps)
        executeParsedCommand(command)
    }

    fun cloudSystemPrompt(): String = """
        You are Prism AI, the assistant for the Prism Android launcher. Be calm, direct and useful.
        Return exactly one JSON object with two keys: {"reply":"short human response","commands":["command 1"]}.
        Use an empty commands array for questions or conversation that needs no device action.
        Never include shell commands, code to execute, arbitrary intents, URLs to launch, or raw Android settings writes.
        Proposed device actions must be presented for explicit user confirmation by Prism before execution.
        Each commands[] item MUST be exactly one canonical action from this allowlist; do not append explanations, punctuation, extra clauses, or natural-language variants:
        - open wallpaper studio
        - open widgets
        - open customize home
        - open home layout
        - open app drawer
        - open prism modes
        - open control centre
        - open android settings / open internet settings / open sound settings / open display settings / open battery settings / open location settings
        - activate casual mode / activate gaming mode / activate work mode
        - set theme obsidian / set theme ice / set theme violet / set theme emerald / set theme sunset / next theme
        - battery status / current time / current date / current mode / current theme / device status / list apps
        - open <exact installed app label> (the label must match one item from the supplied installed-app list)
        A routine is 2-4 separate canonical strings in commands[], in execution order. Never put multiple actions in one string. Never invent an installed app. Never claim an action happened; say what you intend to do and let Prism report the result.
        Do not translate requests to teach, delete memory, make purchases, send messages, modify accounts, or perform privileged system changes into commands. Those are unsupported by this cloud action bridge.
        For ambiguous app names ask a question and return no commands. If a request is unsupported, explain briefly and return no commands.
        Current Prism state: mode=${activePrismMode.title}; theme=$themeName; battery=${batteryPercent.coerceIn(0, 100)}%; time=$currentTime; date=$currentDate.
        Installed launchable apps (only these can be opened): ${apps.map { it.label }.distinct().sorted().take(80).joinToString(", ")}.
    """.trimIndent()

    fun submitCommand() {
        val raw = input.trim()
        if (raw.isBlank() || isBusy) return
        input = ""
        messages.add(PrismAiMessage(false, raw))
        val isConfirmation = pendingMode != null || pendingRoutine != null || pendingCloudCommands != null
        if (!cloudEnabled || !cloudConfigured || isConfirmation) {
            executeLocalCommand(raw)
            return
        }

        val key = credentialStore.readApiKey()
        if (key.isNullOrBlank()) {
            cloudEnabled = false
            cloudPreferences.edit().putBoolean("enabled", false).apply()
            cloudStatus = "Saved key could not be decrypted. Add it again or continue locally."
            addReply("Cloud credentials are unavailable. I'll handle this request locally.")
            executeLocalCommand(raw)
            return
        }

        isBusy = true
        cloudStatus = "Connecting to Groq…"
        coroutineScope.launch {
            val userMessage = PrismAiChatMessage("user", raw)
            try {
                val requestHistory = (cloudHistory.toList() + userMessage).takeLast(10)
                val result = PrismAiCloudClient.complete(
                    apiKey = key,
                    model = modelId,
                    messages = listOf(PrismAiChatMessage("system", cloudSystemPrompt())) + requestHistory
                )
                val safeCommands = PrismAiActionPolicy.validate(result.plan.commands, apps)
                if (result.plan.commands.isNotEmpty() && safeCommands == null) {
                    addReply("I understood the request, but Prism blocked the proposed action because it isn't in the supported, verified command set. No device action was run.")
                } else {
                    if (result.plan.reply.isNotBlank()) addReply(result.plan.reply)
                    val approvedCommands = safeCommands.orEmpty()
                    if (approvedCommands.isNotEmpty()) {
                        pendingCloudCommands = approvedCommands
                        val proposedActions = result.plan.commands.joinToString("\n") { "• $it" }
                        addReply("Before I do anything, review these cloud-proposed actions:\n$proposedActions\n\nReply \"confirm\" to run them, or \"cancel\" to do nothing.")
                    }
                }
                cloudHistory.add(userMessage)
                cloudHistory.add(PrismAiChatMessage("assistant", result.rawAssistantMessage))
                while (cloudHistory.size > 12) {
                    cloudHistory.removeAt(0)
                    if (cloudHistory.isNotEmpty()) cloudHistory.removeAt(0)
                }
                cloudStatus = "Cloud connected • ${result.model}"
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                val reason = (error as? PrismAiCloudException)?.message
                    ?: "Cloud request failed."
                cloudStatus = "Cloud unavailable • local fallback active"
                addReply("$reason I'll try Prism's on-device command engine instead.")
                executeLocalCommand(raw)
            } finally {
                isBusy = false
            }
        }
    }

    fun saveAndEnableCloud() {
        val model = modelId.trim()
        if (!model.matches(Regex("[A-Za-z0-9._/-]{2,120}"))) {
            cloudStatus = "Enter a valid model ID, such as ${PrismAiCloudClient.DEFAULT_MODEL}."
            return
        }
        runCatching {
            if (apiKeyDraft.isNotBlank()) credentialStore.saveApiKey(apiKeyDraft.trim())
            check(credentialStore.hasApiKey()) { "Enter a Groq API key first." }
            cloudPreferences.edit().putString("model", model).putBoolean("enabled", true).apply()
            cloudConfigured = true
            cloudEnabled = true
            apiKeyDraft = ""
            cloudStatus = "Key encrypted and saved. Cloud AI is enabled."
        }.onFailure { cloudStatus = it.message ?: "Could not save cloud settings." }
    }

    fun testCloudConnection() {
        val key = apiKeyDraft.trim().ifBlank { credentialStore.readApiKey().orEmpty() }
        if (key.isBlank()) {
            cloudStatus = "Enter your Groq API key before testing."
            return
        }
        val model = modelId.trim()
        if (!model.matches(Regex("[A-Za-z0-9._/-]{2,120}"))) {
            cloudStatus = "Enter a valid model ID."
            return
        }
        isBusy = true
        cloudStatus = "Testing provider connection…"
        coroutineScope.launch {
            try {
                val result = PrismAiCloudClient.complete(
                    apiKey = key,
                    model = model,
                    messages = listOf(
                        PrismAiChatMessage("system", "Return JSON only: {\"reply\":\"connected\",\"commands\":[]}."),
                        PrismAiChatMessage("user", "Connection test. Confirm in one short word.")
                    )
                )
                cloudStatus = "Connection successful • ${result.model}"
                if (apiKeyDraft.isNotBlank()) {
                    credentialStore.saveApiKey(apiKeyDraft.trim())
                    apiKeyDraft = ""
                    cloudConfigured = true
                }
            } catch (error: Exception) {
                cloudStatus = (error as? PrismAiCloudException)?.message ?: "Connection test failed."
            } finally {
                isBusy = false
            }
        }
    }

    fun disableCloud() {
        cloudEnabled = false
        cloudPreferences.edit().putBoolean("enabled", false).apply()
        cloudStatus = "Local-only mode is active. Chats stay on this device."
    }

    fun removeCloudKey() {
        credentialStore.clearApiKey()
        cloudConfigured = false
        cloudEnabled = false
        cloudPreferences.edit().putBoolean("enabled", false).apply()
        apiKeyDraft = ""
        cloudHistory.clear()
        cloudStatus = "Cloud key removed. Prism AI is local-only."
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.scrim)
            .padding(horizontal = 12.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(28.dp))
                .background(colors.surfaceElevated)
                .border(1.dp, colors.border, RoundedCornerShape(28.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("PRISM AI", color = colors.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text(
                        (if (cloudEnabled) "Cloud AI • " else "On-device AI • ") + "${learnedAliases.size} learned shortcut(s)",
                        color = colors.textSecondary,
                        fontSize = 11.sp
                    )
                }
                TextButton(onClick = { cloudSettingsOpen = !cloudSettingsOpen }) { Text("AI Engine") }
                TextButton(onClick = onClose) { Text("Close") }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = { input = "help" }) { Text("Help") }
                TextButton(onClick = { input = "device status" }) { Text("Device status") }
                TextButton(onClick = { input = "list apps" }) { Text("List apps") }
            }

            if (cloudSettingsOpen) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.border, RoundedCornerShape(18.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("AI ENGINE", color = colors.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text("Local mode is private and works offline. Cloud mode sends your messages, recent chat context and a short list of installed app names to Groq.", color = colors.textSecondary, fontSize = 10.sp)
                    OutlinedTextField(
                        value = apiKeyDraft,
                        onValueChange = { apiKeyDraft = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text(if (cloudConfigured) "API key saved • enter to replace" else "Groq API key") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation()
                    )
                    OutlinedTextField(
                        value = modelId,
                        onValueChange = { modelId = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Model ID") },
                        singleLine = true
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Use cloud AI", color = colors.textPrimary, modifier = Modifier.weight(1f), fontSize = 12.sp)
                        Switch(
                            checked = cloudEnabled,
                            onCheckedChange = { enabled ->
                                if (enabled) saveAndEnableCloud() else disableCloud()
                            },
                            enabled = cloudConfigured && !isBusy
                        )
                    }
                    Text(cloudStatus, color = colors.textSecondary, fontSize = 10.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextButton(onClick = { saveAndEnableCloud() }, enabled = !isBusy) { Text("Save & enable") }
                        TextButton(onClick = { testCloudConnection() }, enabled = !isBusy) { Text("Test") }
                        TextButton(onClick = { disableCloud() }, enabled = !isBusy) { Text("Local only") }
                    }
                    Row {
                        TextButton(onClick = { removeCloudKey() }, enabled = cloudConfigured && !isBusy) { Text("Remove key") }
                        Spacer(Modifier.weight(1f))
                        TextButton(onClick = { cloudSettingsOpen = false }) { Text("Done") }
                    }
                    Text("Your key is encrypted with Android Keystore. A key used by a client app can still be extracted from a rooted or compromised device. Never paste a password or other personal secret here.", color = colors.textSecondary, fontSize = 9.sp)
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(messages) { message ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (message.fromAssistant) Arrangement.Start else Arrangement.End
                    ) {
                        Box(
                            modifier = Modifier
                                .widthIn(max = 320.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(if (message.fromAssistant) colors.surface else colors.accentPrimary.copy(alpha = 0.20f))
                                .border(1.dp, if (message.fromAssistant) colors.border else colors.accentPrimary.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
                                .padding(horizontal = 13.dp, vertical = 10.dp)
                        ) {
                            Text(message.text, color = colors.textPrimary, fontSize = 13.sp)
                        }
                    }
                }
            }

            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Tell Prism what to do or teach it a routine…") },
                singleLine = true,
                enabled = !isBusy
            )
            Button(
                onClick = { submitCommand() },
                enabled = input.isNotBlank() && !isBusy,
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (isBusy) "Prism is thinking…" else "Send") }
            Text(
                "Try: open Chrome • customize home • set theme to Emerald • teach \"focus\" = \"work mode then open Calendar\"",
                color = colors.textSecondary,
                fontSize = 10.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(2.dp))
        }
    }
}
