package com.originalos.launcher

import android.app.role.RoleManager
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
import com.originalos.launcher.data.WallpaperSelection
import com.originalos.launcher.ui.LauncherScreen
import com.originalos.launcher.ui.theme.PrismLauncherTheme

class MainActivity : ComponentActivity() {

    private lateinit var appRepository: AppRepository
    private lateinit var systemStatusRepository: SystemStatusRepository
    private lateinit var wallpaperRepository: WallpaperRepository

    private val installedApps = mutableStateListOf<AppEntry>()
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

        isDarkTheme = wallpaperRepository.loadDarkTheme()
        applyPrismWindowStyle(isDarkTheme)
        currentWallpaper = wallpaperRepository.loadWallpaper()
        pendingWallpaper = currentWallpaper
        refreshWorkspaceState()

        setContent {
            LaunchedEffect(isDarkTheme) { applyPrismWindowStyle(isDarkTheme) }
            PrismLauncherTheme(darkTheme = isDarkTheme) {
                LauncherScreen(
                    apps = installedApps,
                    activePackages = activePackages,
                    systemStatus = systemStatus,
                    onKeepStatusBarHidden = { rehidePrismStatusBar() },
                    notifications = notifications,
                    canReadNotifications = canReadNotifications,
                    onRequestNotificationAccess = { showNotificationAccessExplanation() },
                    onOpenNotification = { item -> runCatching { item.contentIntent?.send() } },
                    isDefaultHome = isDefaultHome,
                    isDarkTheme = isDarkTheme,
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
                        isDarkTheme = !isDarkTheme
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
                    onLaunchApp = { app -> appRepository.launchApp(app) },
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

    private fun refreshWorkspaceState() {
        installedApps.clear()
        installedApps.addAll(appRepository.loadInstalledApps())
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
}
