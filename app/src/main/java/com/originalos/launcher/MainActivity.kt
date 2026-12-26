package com.originalos.launcher

import android.app.Activity
import android.app.role.RoleManager
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.originalos.launcher.data.AppEntry
import com.originalos.launcher.data.AppRepository
import com.originalos.launcher.data.BuiltInWallpapers
import com.originalos.launcher.data.SystemStatus
import com.originalos.launcher.data.SystemStatusRepository
import com.originalos.launcher.data.WallpaperRepository
import com.originalos.launcher.data.PrismMode
import com.originalos.launcher.data.PrismModeSettings
import com.originalos.launcher.data.PrismModeRepository
import com.originalos.launcher.data.WallpaperSelection
import com.originalos.launcher.data.HomeLayoutRepository
import com.originalos.launcher.data.HomeLayoutSettings
import com.originalos.launcher.data.HomeAppsRepository
import com.originalos.launcher.data.HomeAppsState
import com.originalos.launcher.data.homeKey
import com.originalos.launcher.data.PrismWidgetRepository
import com.originalos.launcher.ui.LauncherScreen
import com.originalos.launcher.ui.theme.PrismLauncherTheme
import com.originalos.launcher.ui.theme.PrismThemePreset

class MainActivity : ComponentActivity() {

    private lateinit var appRepository: AppRepository
    private lateinit var systemStatusRepository: SystemStatusRepository
    private lateinit var wallpaperRepository: WallpaperRepository
    private lateinit var prismModeRepository: PrismModeRepository
    private lateinit var homeLayoutRepository: HomeLayoutRepository
    private lateinit var homeAppsRepository: HomeAppsRepository
    private lateinit var prismWidgetRepository: PrismWidgetRepository
    private lateinit var appWidgetManager: AppWidgetManager
    private lateinit var appWidgetHost: AppWidgetHost

    private val installedApps = mutableStateListOf<AppEntry>()
    private val homeWidgetIds = mutableStateListOf<Int>()
    private var widgetProviders by mutableStateOf<List<AppWidgetProviderInfo>>(emptyList())
    private var homeLayoutSettings by mutableStateOf(HomeLayoutSettings())
    private var homeAppsState by mutableStateOf(HomeAppsState())
    private var nativeWidgetTypes by mutableStateOf<List<String>>(emptyList())
    private var pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    private var activePackages by mutableStateOf<Set<String>>(emptySet())
    private var systemStatus by mutableStateOf(
        SystemStatus(
            batteryPercent = 100,
            isCharging = false,
            isOnline = false,
            isWifi = false,
            hasUsageAccess = false,
            canWriteBrightness = false,
            brightnessFraction = 0.5f
        )
    )
    private var isDefaultHome by mutableStateOf(false)
    private var canReadNotifications by mutableStateOf(false)
    private val notifications = mutableStateListOf<com.originalos.launcher.data.PrismNotification>()
    private var isDarkTheme by mutableStateOf(true)
    private var prismThemeId by mutableStateOf("obsidian")
    private var prismModeSettings by mutableStateOf(PrismModeSettings())
    private var currentWallpaper by mutableStateOf<WallpaperSelection>(
        WallpaperSelection.BuiltIn(BuiltInWallpapers.all.first().id)
    )
    private var pendingWallpaper by mutableStateOf<WallpaperSelection>(
        WallpaperSelection.BuiltIn(BuiltInWallpapers.all.first().id)
    )

    private val homeRoleLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        updateHomeRoleState()
    }

    private val galleryPickerLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            pendingWallpaper = WallpaperSelection.CustomUri(uri.toString())
        }
    }

    private val widgetBindLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val id = pendingWidgetId
        if (result.resultCode == Activity.RESULT_OK && id != AppWidgetManager.INVALID_APPWIDGET_ID) {
            launchWidgetConfiguration(id)
        } else {
            discardPendingWidget()
        }
    }

    private val widgetConfigureLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val id = pendingWidgetId
        if (result.resultCode == Activity.RESULT_OK && id != AppWidgetManager.INVALID_APPWIDGET_ID) {
            persistHomeWidget(id)
        } else {
            discardPendingWidget()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                // Keep Prism open when pressing Back on the Home workspace
            }
        })

        appRepository = AppRepository(this)
        systemStatusRepository = SystemStatusRepository(this)
        wallpaperRepository = WallpaperRepository(this)
        prismModeRepository = PrismModeRepository(this)
        homeLayoutRepository = HomeLayoutRepository(this)
        homeAppsRepository = HomeAppsRepository(this)
        prismWidgetRepository = PrismWidgetRepository(this)
        nativeWidgetTypes = prismWidgetRepository.load()
        appWidgetManager = AppWidgetManager.getInstance(this)
        appWidgetHost = AppWidgetHost(this, APP_WIDGET_HOST_ID)
        prismModeSettings = prismModeRepository.loadSettings()
        homeLayoutSettings = homeLayoutRepository.load()
        loadHomeWidgets()
        refreshWidgetProviders()

        prismThemeId = wallpaperRepository.loadThemeId()
        isDarkTheme = PrismThemePreset.fromId(prismThemeId).colors.isDark
        applyPrismWindowStyle(isDarkTheme)
        currentWallpaper = wallpaperRepository.loadWallpaper()
        pendingWallpaper = currentWallpaper
        refreshWorkspaceState()

        setContent {
            LaunchedEffect(isDarkTheme) { applyPrismWindowStyle(isDarkTheme) }
            PrismLauncherTheme(darkTheme = isDarkTheme, themeId = prismThemeId) {
                LauncherScreen(
                    apps = installedApps,
                    activePackages = activePackages,
                    systemStatus = systemStatus,
                    onKeepStatusBarHidden = { rehidePrismStatusBar() },
                    notifications = notifications,
                    canReadNotifications = canReadNotifications,
                    onRequestNotificationAccess = { showNotificationAccessExplanation() },
                    onOpenNotification = { item -> runCatching { item.contentIntent?.send() } },
                    onDismissNotification = { item ->
                        com.originalos.launcher.data.PrismNotificationListener.dismiss(item.key)
                        notifications.removeAll { it.key == item.key }
                    },
                    onClearAllNotifications = {
                        com.originalos.launcher.data.PrismNotificationListener.dismissAll()
                        notifications.clear()
                    },
                    onOpenSystemSettings = { openSystemSettings() },
                    onOpenSoundSettings = { openSettingsPage(Settings.ACTION_SOUND_SETTINGS) },
                    onOpenDisplaySettings = { openSettingsPage(Settings.ACTION_DISPLAY_SETTINGS) },
                    onOpenBatterySettings = { openSettingsPage(Settings.ACTION_BATTERY_SAVER_SETTINGS) },
                    onOpenLocationSettings = { openSettingsPage(Settings.ACTION_LOCATION_SOURCE_SETTINGS) },
                    isDefaultHome = isDefaultHome,
                    isDarkTheme = isDarkTheme,
                    themeName = PrismThemePreset.fromId(prismThemeId).title,
                    currentWallpaper = currentWallpaper,
                    pendingWallpaper = pendingWallpaper,
                    onSelectPendingWallpaper = { pendingWallpaper = it },
                    onApplyWallpaper = {
                        currentWallpaper = pendingWallpaper
                        wallpaperRepository.saveWallpaper(pendingWallpaper)
                    },
                    onPickGalleryWallpaper = {
                        galleryPickerLauncher.launch(arrayOf("image/*"))
                    },
                    onToggleTheme = {
                        prismThemeId = PrismThemePreset.nextId(prismThemeId)
                        isDarkTheme = PrismThemePreset.fromId(prismThemeId).colors.isDark
                        wallpaperRepository.saveThemeId(prismThemeId)
                        wallpaperRepository.saveDarkTheme(isDarkTheme)
                    },
                    onBrightnessChange = { fraction ->
                        if (systemStatusRepository.setSystemBrightness(fraction)) {
                            systemStatus = systemStatus.copy(brightnessFraction = fraction)
                        }
                    },
                    onGrantBrightnessPermission = { systemStatusRepository.openWriteSettingsPermission() },
                    onOpenInternetPanel = { systemStatusRepository.openInternetPanel() },
                    onRequestDefaultHome = { requestDefaultHomeRole() },
                    onOpenUsageAccess = { systemStatusRepository.openUsageAccessSettings() },
                    homeLayoutSettings = homeLayoutSettings,
                    nativeWidgetTypes = nativeWidgetTypes,
                    onAddNativeWidget = { type ->
                        if (nativeWidgetTypes.none { it == type }) {
                            nativeWidgetTypes = nativeWidgetTypes + type
                            prismWidgetRepository.save(nativeWidgetTypes)
                        }
                    },
                    onRemoveNativeWidget = { type ->
                        nativeWidgetTypes = nativeWidgetTypes - type
                        prismWidgetRepository.save(nativeWidgetTypes)
                    },
                    homeAppKeys = homeAppsState.homeKeys,
                    dockAppKeys = homeAppsState.dockKeys,
                    onToggleHomeApp = { app ->
                        val key = app.homeKey()
                        val next = if (key in homeAppsState.homeKeys) {
                            homeAppsState.homeKeys - key
                        } else {
                            homeAppsState.homeKeys + key
                        }
                        homeAppsState = homeAppsState.copy(homeKeys = next)
                        homeAppsRepository.save(homeAppsState)
                    },
                    onToggleDockApp = { app ->
                        val key = app.homeKey()
                        val next = if (key in homeAppsState.dockKeys) {
                            homeAppsState.dockKeys - key
                        } else if (homeAppsState.dockKeys.size < HomeAppsRepository.MAX_DOCK_ITEMS) {
                            homeAppsState.dockKeys + key
                        } else {
                            homeAppsState.dockKeys
                        }
                        homeAppsState = homeAppsState.copy(dockKeys = next)
                        homeAppsRepository.save(homeAppsState)
                    },
                    onMoveDockApp = { app, direction ->
                        val keys = homeAppsState.dockKeys.toMutableList()
                        val from = keys.indexOf(app.homeKey())
                        val to = (from + direction).coerceIn(0, (keys.size - 1).coerceAtLeast(0))
                        if (from >= 0 && to != from) {
                            val moved = keys.removeAt(from)
                            keys.add(to, moved)
                            homeAppsState = homeAppsState.copy(dockKeys = keys)
                            homeAppsRepository.save(homeAppsState)
                        }
                    },
                    onMoveHomeApp = { app, direction ->
                        val keys = homeAppsState.homeKeys.toMutableList()
                        val from = keys.indexOf(app.homeKey())
                        val to = (from + direction).coerceIn(0, (keys.size - 1).coerceAtLeast(0))
                        if (from >= 0 && to != from) {
                            val moved = keys.removeAt(from)
                            keys.add(to, moved)
                            homeAppsState = homeAppsState.copy(homeKeys = keys)
                            homeAppsRepository.save(homeAppsState)
                        }
                    },
                    widgetIds = homeWidgetIds.toList(),
                    widgetProviders = widgetProviders,
                    widgetViewFactory = { id -> createWidgetHostView(id) },
                    onRemoveWidget = { id -> removeHomeWidget(id) },
                    onRefreshWidgetProviders = { refreshWidgetProviders() },
                    onAddWidgetProvider = { provider -> addWidgetProvider(provider) },
                    onHomeLayoutChange = { settings ->
                        homeLayoutSettings = settings.normalized()
                        homeLayoutRepository.save(homeLayoutSettings)
                    },
                    activePrismMode = prismModeSettings.activeMode,
                    onPrismModeChange = { mode ->
                        prismModeSettings = prismModeSettings.copy(activeMode = mode)
                        prismModeRepository.saveSettings(prismModeSettings)
                    },
                    onLaunchApp = { app -> appRepository.launchApp(app) },
                    onOpenAppInfo = { app ->
                        if (!appRepository.openAppInfo(app)) {
                            Toast.makeText(this, "Could not open app details", Toast.LENGTH_SHORT).show()
                        }
                    },
                    onLaunchAppInWindow = { app ->
                        when (val result = appRepository.launchAppInWindow(app)) {
                            is com.originalos.launcher.data.AppLaunchResult.WindowRequested ->
                                Toast.makeText(
                                    this,
                                    "Asked Android to open ${app.label} in a window",
                                    Toast.LENGTH_SHORT
                                ).show()
                            is com.originalos.launcher.data.AppLaunchResult.FullscreenFallback ->
                                Toast.makeText(
                                    this,
                                    "${result.reason} Opening ${app.label} fullscreen.",
                                    Toast.LENGTH_LONG
                                ).show()
                            is com.originalos.launcher.data.AppLaunchResult.Failed ->
                                Toast.makeText(
                                    this,
                                    "Could not open ${app.label}: ${result.reason}",
                                    Toast.LENGTH_LONG
                                ).show()
                        }
                    }
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        runCatching { appWidgetHost.startListening() }
    }

    override fun onStop() {
        runCatching { appWidgetHost.stopListening() }
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        applyPrismWindowStyle(isDarkTheme)
        refreshWorkspaceState()
        window.decorView.postDelayed(statusRefresh, 5_000L)
    }

    override fun onPause() {
        window.decorView.removeCallbacks(statusRefresh)
        super.onPause()
    }

    private val statusRefresh = object : Runnable {
        override fun run() {
            refreshLiveState()
            window.decorView.postDelayed(this, 5_000L)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        refreshWorkspaceState()
    }

    private fun loadHomeWidgets() {
        val saved = getSharedPreferences(WIDGET_PREFS, MODE_PRIVATE)
            .getStringSet(WIDGET_IDS_KEY, emptySet())
            .orEmpty()
        homeWidgetIds.clear()
        saved.mapNotNull { it.toIntOrNull() }
            .filter { appWidgetManager.getAppWidgetInfo(it) != null }
            .forEach { homeWidgetIds.add(it) }
    }

    private fun saveHomeWidgets() {
        getSharedPreferences(WIDGET_PREFS, MODE_PRIVATE)
            .edit()
            .putStringSet(WIDGET_IDS_KEY, homeWidgetIds.map { it.toString() }.toSet())
            .apply()
    }

    private fun refreshWidgetProviders() {
        widgetProviders = runCatching {
            appWidgetManager.installedProviders.filter { provider ->
                (provider.widgetCategory and AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN) != 0
            }
        }.getOrDefault(emptyList())
    }

    private fun addWidgetProvider(provider: AppWidgetProviderInfo) {
        val id = appWidgetHost.allocateAppWidgetId()
        pendingWidgetId = id
        val widgetOptions = Bundle().apply {
            putInt(
                AppWidgetManager.OPTION_APPWIDGET_HOST_CATEGORY,
                AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN
            )
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, provider.minWidth)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, provider.minHeight)
        }
        val bound = runCatching {
            appWidgetManager.bindAppWidgetIdIfAllowed(id, provider.provider, widgetOptions)
        }.getOrDefault(false)

        if (bound) {
            launchWidgetConfiguration(id)
        } else {
            val bindIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, provider.provider)
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_OPTIONS, widgetOptions)
            }
            runCatching { widgetBindLauncher.launch(bindIntent) }
                .onFailure { discardPendingWidget() }
        }
    }

    private fun launchWidgetConfiguration(id: Int) {
        val info = appWidgetManager.getAppWidgetInfo(id)
        if (info == null) {
            discardPendingWidget()
            return
        }
        val configureComponent: ComponentName? = info.configure
        if (configureComponent == null) {
            persistHomeWidget(id)
            return
        }

        val configureIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
            component = configureComponent
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
        }
        runCatching { widgetConfigureLauncher.launch(configureIntent) }
            .onFailure { discardPendingWidget() }
    }

    private fun persistHomeWidget(id: Int) {
        if (appWidgetManager.getAppWidgetInfo(id) == null) {
            discardPendingWidget()
            return
        }
        if (id !in homeWidgetIds) homeWidgetIds.add(id)
        saveHomeWidgets()
        pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    }

    private fun discardPendingWidget() {
        val id = pendingWidgetId
        if (id != AppWidgetManager.INVALID_APPWIDGET_ID) {
            runCatching { appWidgetHost.deleteAppWidgetId(id) }
        }
        pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    }

    private fun removeHomeWidget(id: Int) {
        homeWidgetIds.remove(id)
        saveHomeWidgets()
        runCatching { appWidgetHost.deleteAppWidgetId(id) }
    }

    private fun createWidgetHostView(id: Int): AppWidgetHostView? {
        val info = appWidgetManager.getAppWidgetInfo(id) ?: return null
        return runCatching {
            appWidgetHost.createView(this, id, info).apply {
                setAppWidget(id, info)
            }
        }.getOrNull()
    }

    private fun refreshWorkspaceState() {
        installedApps.clear()
        installedApps.addAll(appRepository.loadInstalledApps())
        homeAppsState = homeAppsRepository.load(installedApps.toList())
        systemStatus = systemStatusRepository.readSystemStatus()
        activePackages = systemStatusRepository.loadRecentActivePackages()
        updateHomeRoleState()
        refreshNotifications()
    }

    private fun refreshLiveState() {
        systemStatus = systemStatusRepository.readSystemStatus()
        activePackages = systemStatusRepository.loadRecentActivePackages()
        refreshNotifications()
    }

    private fun applyPrismWindowStyle(darkTheme: Boolean) {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT
        WindowInsetsControllerCompat(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            isAppearanceLightNavigationBars = !darkTheme
            hide(WindowInsetsCompat.Type.statusBars())
        }
    }

    private fun rehidePrismStatusBar() {
        if (isFinishing) return
        WindowInsetsControllerCompat(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.statusBars())
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) rehidePrismStatusBar()
    }

    private fun refreshNotifications() {
        canReadNotifications = com.originalos.launcher.data.PrismNotificationListener.isAccessGranted(this)
        notifications.clear()
        if (canReadNotifications) {
            notifications.addAll(com.originalos.launcher.data.PrismNotificationListener.currentNotifications())
        }
    }

    private fun openSystemSettings() {
        openSettingsPage(Settings.ACTION_SETTINGS)
    }

    private fun openSettingsPage(action: String) {
        runCatching { startActivity(Intent(action)) }
            .onFailure {
                Toast.makeText(this, "This Android settings page is unavailable", Toast.LENGTH_SHORT).show()
            }
    }

    private fun showNotificationAccessExplanation() {
        android.app.AlertDialog.Builder(this)
            .setTitle("Allow Prism to read notifications?")
            .setMessage("Prism uses Android's Notification Listener permission to show your real notifications in the Home Notification Centre. Android lets you review and switch off this access in Settings at any time. Prism does not create sample notifications.")
            .setNegativeButton("Not now", null)
            .setPositiveButton("Open Settings") { _, _ ->
                runCatching { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
            }
            .show()
    }

    private fun updateHomeRoleState() {
        val roleManager = getSystemService(RoleManager::class.java)
        isDefaultHome = roleManager?.isRoleHeld(RoleManager.ROLE_HOME) == true
    }

    private fun requestDefaultHomeRole() {
        val roleManager = getSystemService(RoleManager::class.java)
        if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME)) {
            homeRoleLauncher.launch(roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME))
        } else {
            startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
        }
    }

    companion object {
        private const val APP_WIDGET_HOST_ID = 0x50524953
        private const val WIDGET_PREFS = "prism_home_widgets"
        private const val WIDGET_IDS_KEY = "widget_ids"
    }
}
