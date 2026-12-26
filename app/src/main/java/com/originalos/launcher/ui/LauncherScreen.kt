package com.originalos.launcher.ui

import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetProviderInfo
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.originalos.launcher.data.AppCategory
import com.originalos.launcher.data.AppEntry
import com.originalos.launcher.data.PrismNotification
import com.originalos.launcher.data.PrismMode
import com.originalos.launcher.data.PrismModesOverlay
import com.originalos.launcher.data.SystemStatus
import com.originalos.launcher.data.HomeLayoutSettings
import com.originalos.launcher.data.WallpaperSelection
import com.originalos.launcher.data.filterApps
import com.originalos.launcher.data.homeKey
import com.originalos.launcher.ui.theme.LocalPrismColors
import kotlinx.coroutines.delay
import java.util.Calendar
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

@Composable
fun LauncherScreen(
    apps: List<AppEntry>,
    activePackages: Set<String>,
    systemStatus: SystemStatus,
    onKeepStatusBarHidden: () -> Unit,
    notifications: List<PrismNotification>,
    canReadNotifications: Boolean,
    onRequestNotificationAccess: () -> Unit,
    onOpenNotification: (PrismNotification) -> Unit,
    onDismissNotification: (PrismNotification) -> Unit,
    onClearAllNotifications: () -> Unit,
    onOpenSystemSettings: () -> Unit,
    onOpenSoundSettings: () -> Unit,
    onOpenDisplaySettings: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onOpenLocationSettings: () -> Unit,
    isDefaultHome: Boolean,
    isDarkTheme: Boolean,
    themeName: String,
    currentWallpaper: WallpaperSelection,
    pendingWallpaper: WallpaperSelection,
    onSelectPendingWallpaper: (WallpaperSelection) -> Unit,
    onApplyWallpaper: () -> Unit,
    onPickGalleryWallpaper: () -> Unit,
    onToggleTheme: () -> Unit,
    onBrightnessChange: (Float) -> Unit,
    onGrantBrightnessPermission: () -> Unit,
    onOpenInternetPanel: () -> Unit,
    onRequestDefaultHome: () -> Unit,
    onOpenUsageAccess: () -> Unit,
    homeLayoutSettings: HomeLayoutSettings,
    nativeWidgetTypes: List<String>,
    onAddNativeWidget: (String) -> Unit,
    onRemoveNativeWidget: (String) -> Unit,
    homeAppKeys: List<String>,
    dockAppKeys: List<String>,
    onToggleHomeApp: (AppEntry) -> Unit,
    onToggleDockApp: (AppEntry) -> Unit,
    onMoveHomeApp: (AppEntry, Int) -> Unit,
    onMoveDockApp: (AppEntry, Int) -> Unit,
    widgetIds: List<Int>,
    widgetProviders: List<AppWidgetProviderInfo>,
    widgetViewFactory: (Int) -> AppWidgetHostView?,
    onRemoveWidget: (Int) -> Unit,
    onRefreshWidgetProviders: () -> Unit,
    onAddWidgetProvider: (AppWidgetProviderInfo) -> Unit,
    onHomeLayoutChange: (HomeLayoutSettings) -> Unit,
    activePrismMode: PrismMode,
    onPrismModeChange: (PrismMode) -> Unit,
    onLaunchApp: (AppEntry) -> Unit,
    onOpenAppInfo: (AppEntry) -> Unit,
    onLaunchAppInWindow: (AppEntry) -> Unit
) {
    val colors = LocalPrismColors.current
    val closeThresholdPx = with(LocalDensity.current) { 64.dp.toPx() }

    var isAppMenuOpen by remember { mutableStateOf(false) }
    var isShadeOpen by remember { mutableStateOf(false) }
    var isWallpaperStudioOpen by remember { mutableStateOf(false) }
    var isPrismModesOpen by remember { mutableStateOf(false) }
    var isHomeEditOpen by remember { mutableStateOf(false) }
    var isWidgetPickerOpen by remember { mutableStateOf(false) }
    var isHomeLayoutOpen by remember { mutableStateOf(false) }
    var isPrismAiOpen by remember { mutableStateOf(false) }

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(AppCategory.ALL) }
    var greeting by remember { mutableStateOf(formatGreeting()) }
    var currentTime by remember { mutableStateOf(formatTime()) }
    var currentDate by remember { mutableStateOf(formatDate()) }
    var appForLaunchOptions by remember { mutableStateOf<AppEntry?>(null) }

    val filteredApps = remember(apps, searchQuery, selectedCategory) {
        filterApps(apps, searchQuery, selectedCategory)
    }

    BackHandler(
        enabled = isAppMenuOpen || isShadeOpen || isWallpaperStudioOpen ||
            isPrismModesOpen || isHomeEditOpen || isWidgetPickerOpen || isHomeLayoutOpen || isPrismAiOpen
    ) {
        when {
            isPrismAiOpen -> isPrismAiOpen = false
            isWidgetPickerOpen -> isWidgetPickerOpen = false
            isHomeLayoutOpen -> { isHomeLayoutOpen = false; isHomeEditOpen = true }
            isHomeEditOpen -> isHomeEditOpen = false
            isAppMenuOpen -> isAppMenuOpen = false
            isShadeOpen -> isShadeOpen = false
            isWallpaperStudioOpen -> isWallpaperStudioOpen = false
            isPrismModesOpen -> isPrismModesOpen = false
        }
    }

    LaunchedEffect(
        isAppMenuOpen,
        isShadeOpen,
        isWallpaperStudioOpen,
        isPrismModesOpen,
        isHomeEditOpen,
        isWidgetPickerOpen,
        isHomeLayoutOpen,
        isPrismAiOpen
    ) {
        onKeepStatusBarHidden()
    }

    LaunchedEffect(Unit) {
        while (true) {
            currentTime = formatTime()
            currentDate = formatDate()
            greeting = formatGreeting()
            delay(15_000L)
        }
    }

    val openShade = {
        onKeepStatusBarHidden()
        isAppMenuOpen = false
        isWallpaperStudioOpen = false
        isPrismModesOpen = false
        isHomeEditOpen = false
        isWidgetPickerOpen = false
        isHomeLayoutOpen = false
        isPrismAiOpen = false
        isShadeOpen = true
    }

    val openAppDrawer = {
        isShadeOpen = false
        isWallpaperStudioOpen = false
        isPrismModesOpen = false
        isHomeEditOpen = false
        isWidgetPickerOpen = false
        isHomeLayoutOpen = false
        isPrismAiOpen = false
        searchQuery = ""
        selectedCategory = AppCategory.ALL
        isAppMenuOpen = true
    }

    val openWallpaperStudio = {
        isShadeOpen = false
        isAppMenuOpen = false
        isPrismModesOpen = false
        isHomeEditOpen = false
        isWidgetPickerOpen = false
        isHomeLayoutOpen = false
        isPrismAiOpen = false
        onSelectPendingWallpaper(currentWallpaper)
        isWallpaperStudioOpen = true
    }

    val openPrismAi = {
        isAppMenuOpen = false
        isShadeOpen = false
        isWallpaperStudioOpen = false
        isPrismModesOpen = false
        isHomeEditOpen = false
        isWidgetPickerOpen = false
        isHomeLayoutOpen = false
        appForLaunchOptions = null
        isPrismAiOpen = true
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(
                isAppMenuOpen, isShadeOpen, isWallpaperStudioOpen, isPrismModesOpen,
                isHomeEditOpen, isWidgetPickerOpen, isHomeLayoutOpen, isPrismAiOpen
            ) {
                // Only the home workspace owns global open gestures. Shade and drawer
                // content receive unmodified pointer events and scroll normally.
                val overlaysClosed = !isAppMenuOpen && !isShadeOpen &&
                    !isWallpaperStudioOpen && !isPrismModesOpen &&
                    !isHomeEditOpen && !isWidgetPickerOpen && !isHomeLayoutOpen && !isPrismAiOpen
                if (overlaysClosed) {
                    awaitEachGesture {
                        val down = awaitFirstDown(
                            requireUnconsumed = false,
                            pass = PointerEventPass.Initial
                        )
                        var previousY = down.position.y
                        var totalY = 0f
                        var totalX = 0f
                        var handled = false
                        val threshold = maxOf(56.dp.toPx(), viewConfiguration.touchSlop * 2f)

                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            val dx = change.position.x - down.position.x - totalX
                            val dy = change.position.y - previousY
                            totalX += dx
                            totalY += dy
                            previousY = change.position.y

                            if (!handled && change.pressed &&
                                abs(totalY) >= threshold && abs(totalY) > abs(totalX) * 1.2f
                            ) {
                                handled = true
                                if (totalY > 0f) openShade() else openAppDrawer()
                            }
                            if (handled) change.consume()
                            if (!change.pressed) break
                        }
                    }
                }
            }
    ) {
        WallpaperBackdrop(selection = currentWallpaper)

        PrismHomeScreen(
            apps = apps,
            currentTime = currentTime,
            currentDate = currentDate,
            isDefaultHome = isDefaultHome,
            layoutSettings = homeLayoutSettings,
            widgetIds = widgetIds,
            widgetViewFactory = widgetViewFactory,
            onRemoveWidget = onRemoveWidget,
            nativeWidgetTypes = nativeWidgetTypes,
            systemStatus = systemStatus,
            activePrismMode = activePrismMode,
            onRemoveNativeWidget = onRemoveNativeWidget,
            onOpenPrismModes = { isPrismModesOpen = true },
            homeAppKeys = homeAppKeys,
            dockAppKeys = dockAppKeys,
            onRequestAppOptions = { appForLaunchOptions = it },
            onEnterEditMode = { isHomeEditOpen = true },
            onRequestDefaultHome = onRequestDefaultHome,
            onLaunchApp = onLaunchApp
        )

        val shadeScrollState = rememberScrollState()

        AnimatedVisibility(
            visible = isShadeOpen,
            enter = fadeIn() + slideInVertically(initialOffsetY = { -it }),
            exit = fadeOut() + slideOutVertically(targetOffsetY = { -it }),
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(shadeScrollState, closeThresholdPx) {
                        awaitEachGesture {
                            val down = awaitFirstDown(
                                requireUnconsumed = false,
                                pass = PointerEventPass.Initial
                            )
                            // Only arm dismissal if this NEW touch begins at the bottom.
                            // A normal scroll that reaches the bottom will not close the shade.
                            val beganAtBottom = shadeScrollState.maxValue == 0 ||
                                shadeScrollState.value >= shadeScrollState.maxValue - 1
                            var previousY = down.position.y
                            var direction: Int? = null
                            var accumulatedY = 0f
                            var upwardTravel = 0f
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                val deltaY = change.position.y - previousY
                                previousY = change.position.y

                                if (beganAtBottom && direction == null) {
                                    accumulatedY += deltaY
                                    if (kotlin.math.abs(accumulatedY) >= viewConfiguration.touchSlop) {
                                        direction = if (accumulatedY < 0f) -1 else 1
                                        if (direction == -1) upwardTravel = -accumulatedY
                                    }
                                } else if (beganAtBottom && direction == -1 && deltaY < 0f) {
                                    upwardTravel += -deltaY
                                }

                                if (beganAtBottom && direction == -1) {
                                    change.consume()
                                    if (upwardTravel >= closeThresholdPx) {
                                        isShadeOpen = false
                                        break
                                    }
                                }
                                if (!change.pressed) break
                            }
                        }
                    }
                    .verticalScroll(shadeScrollState)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Visual-only grip. Scroll to the bottom, then start a separate upward swipe to retract.
                PassiveDismissHandle()
                PrismQuickSettingsPanel(
                    currentTime = currentTime,
                    currentDate = currentDate,
                    systemStatus = systemStatus,
                    isDarkTheme = isDarkTheme,
                    themeName = themeName,
                    onBrightnessChange = onBrightnessChange,
                    onGrantBrightnessPermission = onGrantBrightnessPermission,
                    onOpenInternetPanel = onOpenInternetPanel,
                    onToggleTheme = onToggleTheme,
                    onOpenWallpaperStudio = openWallpaperStudio,
                    onOpenUsageAccess = onOpenUsageAccess,
                    onOpenSystemSettings = onOpenSystemSettings,
                    onOpenSoundSettings = onOpenSoundSettings,
                    onOpenDisplaySettings = onOpenDisplaySettings,
                    onOpenBatterySettings = onOpenBatterySettings,
                    onOpenLocationSettings = onOpenLocationSettings,
                    onOpenPrismAi = openPrismAi,
                    onOpenPrismModes = {
                        isShadeOpen = false
                        isPrismModesOpen = true
                    },
                    onClose = { isShadeOpen = false }
                )

                PrismNotificationCentre(
                    notifications = notifications,
                    hasAccess = canReadNotifications,
                    onRequestAccess = onRequestNotificationAccess,
                    onOpenNotification = { item ->
                        onOpenNotification(item)
                        isShadeOpen = false
                    },
                    onDismissNotification = onDismissNotification,
                    onClearAllNotifications = onClearAllNotifications,
                    onClose = { isShadeOpen = false }
                )
            }
        }

        AnimatedVisibility(
            visible = isAppMenuOpen,
            enter = fadeIn(
                animationSpec = spring(
                    stiffness = Spring.StiffnessMediumLow
                )
            ) + slideInVertically(
                initialOffsetY = { it / 6 },
                animationSpec = spring(
                    dampingRatio = 0.85f,
                    stiffness = Spring.StiffnessMediumLow
                )
            ),
            exit = fadeOut() + slideOutVertically(targetOffsetY = { it / 6 }),
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    top = 72.dp,
                    bottom = 84.dp
                )
        ) {
            PrismAppMenuOverlay(
                apps = filteredApps,
                totalCount = apps.size,
                searchQuery = searchQuery,
                selectedCategory = selectedCategory,
                onSearchChange = { searchQuery = it },
                onSelectCategory = { selectedCategory = it },
                onLaunchApp = { app ->
                    isAppMenuOpen = false
                    onLaunchApp(app)
                },
                onRequestAppOptions = { app ->
                    appForLaunchOptions = app
                },
                onClose = { isAppMenuOpen = false }
            )
        }

        AnimatedVisibility(
            visible = isHomeEditOpen,
            enter = fadeIn() + slideInVertically(initialOffsetY = { it / 12 }),
            exit = fadeOut() + slideOutVertically(targetOffsetY = { it / 12 }),
            modifier = Modifier.fillMaxSize()
        ) {
            CenteredModalLayer(onDismiss = { isHomeEditOpen = false }) {
                HomeEditOverlay(
                    onWallpaper = openWallpaperStudio,
                    onApps = {
                        isHomeEditOpen = false
                        openAppDrawer()
                    },
                    onWidgets = {
                        onRefreshWidgetProviders()
                        isHomeEditOpen = false
                        isWidgetPickerOpen = true
                    },
                    onLayout = {
                        isHomeEditOpen = false
                        isHomeLayoutOpen = true
                    },
                    onDone = { isHomeEditOpen = false },
                    modifier = Modifier.widthIn(max = 440.dp)
                )
            }
        }

        AnimatedVisibility(
            visible = isWidgetPickerOpen,
            enter = fadeIn() + slideInVertically(initialOffsetY = { it / 12 }),
            exit = fadeOut() + slideOutVertically(targetOffsetY = { it / 12 }),
            modifier = Modifier.fillMaxSize()
        ) {
            CenteredModalLayer(onDismiss = { isWidgetPickerOpen = false }) {
                WidgetPickerOverlay(
                    providers = widgetProviders,
                    addedNativeWidgets = nativeWidgetTypes,
                    onAddNativeWidget = { type ->
                        onAddNativeWidget(type)
                    },
                    onAdd = { provider ->
                        isWidgetPickerOpen = false
                        onAddWidgetProvider(provider)
                    },
                    onClose = { isWidgetPickerOpen = false },
                    modifier = Modifier.widthIn(max = 460.dp)
                )
            }
        }

        AnimatedVisibility(
            visible = isHomeLayoutOpen,
            enter = fadeIn() + slideInVertically(initialOffsetY = { it / 12 }),
            exit = fadeOut() + slideOutVertically(targetOffsetY = { it / 12 }),
            modifier = Modifier.fillMaxSize()
        ) {
            CenteredModalLayer(onDismiss = {
                isHomeLayoutOpen = false
                isHomeEditOpen = true
            }) {
                HomeLayoutOverlay(
                    settings = homeLayoutSettings,
                    onChange = onHomeLayoutChange,
                    onClose = {
                        isHomeLayoutOpen = false
                        isHomeEditOpen = true
                    },
                    modifier = Modifier.widthIn(max = 440.dp)
                )
            }
        }

        appForLaunchOptions?.let { app ->
            val isPinnedHome = app.homeKey() in homeAppKeys
            val isPinnedDock = app.homeKey() in dockAppKeys
            AlertDialog(
                onDismissRequest = { appForLaunchOptions = null },
                title = { Text(app.label, color = colors.textPrimary) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Manage this app on Prism Home.", color = colors.textSecondary, fontSize = 12.sp)
                        TextButton(onClick = { onToggleHomeApp(app) }) {
                            Text(if (isPinnedHome) "Remove from Home" else "Add to Home", color = colors.accentSecondary)
                        }
                        TextButton(
                            onClick = { onToggleDockApp(app) },
                            enabled = isPinnedDock || dockAppKeys.size < 5
                        ) {
                            Text(if (isPinnedDock) "Remove from Dock" else if (dockAppKeys.size >= 5) "Dock is full (5 apps)" else "Add to Dock", color = colors.accentSecondary)
                        }
                        if (isPinnedHome) {
                            Row {
                                TextButton(onClick = { onMoveHomeApp(app, -1) }) {
                                    Text("Home: earlier", color = colors.textPrimary)
                                }
                                TextButton(onClick = { onMoveHomeApp(app, 1) }) {
                                    Text("Home: later", color = colors.textPrimary)
                                }
                            }
                        }
                        if (isPinnedDock) {
                            Row {
                                TextButton(onClick = { onMoveDockApp(app, -1) }) {
                                    Text("Dock: earlier", color = colors.textPrimary)
                                }
                                TextButton(onClick = { onMoveDockApp(app, 1) }) {
                                    Text("Dock: later", color = colors.textPrimary)
                                }
                            }
                        }
                        TextButton(onClick = {
                            appForLaunchOptions = null
                            onOpenAppInfo(app)
                        }) {
                            Text("App info", color = colors.textPrimary)
                        }
                        TextButton(onClick = {
                            appForLaunchOptions = null
                            isAppMenuOpen = false
                            onLaunchApp(app)
                        }) {
                            Text("Open normally", color = colors.textPrimary)
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            appForLaunchOptions = null
                            isAppMenuOpen = false
                            onLaunchAppInWindow(app)
                        }
                    ) {
                        Text("Open in a window", color = colors.accentSecondary)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { appForLaunchOptions = null }) {
                        Text("Done", color = colors.textSecondary)
                    }
                },
                containerColor = colors.surfaceElevated,
                titleContentColor = colors.textPrimary,
                textContentColor = colors.textSecondary
            )
        }

        AnimatedVisibility(
            visible = isPrismModesOpen,
            enter = fadeIn() + slideInVertically(initialOffsetY = { it / 5 }),
            exit = fadeOut() + slideOutVertically(targetOffsetY = { it / 5 }),
            modifier = Modifier
                .align(Alignment.Center)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
        ) {
            PrismModesOverlay(
                activeMode = activePrismMode,
                onModeConfirmed = onPrismModeChange,
                onClose = { isPrismModesOpen = false }
            )
        }

        AnimatedVisibility(
            visible = isWallpaperStudioOpen,
            enter = fadeIn() + slideInVertically(
                initialOffsetY = { it / 5 },
                animationSpec = spring(
                    dampingRatio = 0.85f,
                    stiffness = Spring.StiffnessMediumLow
                )
            ),
            exit = fadeOut() + slideOutVertically(targetOffsetY = { it / 5 }),
            modifier = Modifier
                .align(Alignment.Center)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
        ) {
            WallpaperStudioOverlay(
                currentSelection = currentWallpaper,
                pendingSelection = pendingWallpaper,
                onSelectPending = onSelectPendingWallpaper,
                onPickFromGallery = onPickGalleryWallpaper,
                onApply = {
                    onApplyWallpaper()
                    isWallpaperStudioOpen = false
                },
                onClose = { isWallpaperStudioOpen = false }
            )
        }

        AnimatedVisibility(
            visible = isPrismAiOpen,
            enter = fadeIn() + slideInVertically(initialOffsetY = { it / 12 }),
            exit = fadeOut() + slideOutVertically(targetOffsetY = { it / 12 }),
            modifier = Modifier.fillMaxSize()
        ) {
            PrismAiOverlay(
                apps = apps,
                activePrismMode = activePrismMode,
                currentTime = currentTime,
                currentDate = currentDate,
                batteryPercent = systemStatus.batteryPercent,
                themeName = themeName,
                onPrismModeChange = onPrismModeChange,
                onLaunchApp = { app ->
                    isPrismAiOpen = false
                    onLaunchApp(app)
                },
                onToggleTheme = onToggleTheme,
                onOpenWallpaper = {
                    isPrismAiOpen = false
                    openWallpaperStudio()
                },
                onOpenWidgets = {
                    isPrismAiOpen = false
                    onRefreshWidgetProviders()
                    isWidgetPickerOpen = true
                },
                onOpenLayout = {
                    isPrismAiOpen = false
                    isHomeLayoutOpen = true
                },
                onOpenHomeEdit = {
                    isPrismAiOpen = false
                    isHomeEditOpen = true
                },
                onOpenAppDrawer = {
                    isPrismAiOpen = false
                    openAppDrawer()
                },
                onOpenPrismModes = {
                    isPrismAiOpen = false
                    isPrismModesOpen = true
                },
                onOpenControlCentre = {
                    isPrismAiOpen = false
                    openShade()
                },
                onOpenSystemSettings = {
                    isPrismAiOpen = false
                    onOpenSystemSettings()
                },
                onOpenInternetSettings = {
                    isPrismAiOpen = false
                    onOpenInternetPanel()
                },
                onOpenSoundSettings = {
                    isPrismAiOpen = false
                    onOpenSoundSettings()
                },
                onOpenDisplaySettings = {
                    isPrismAiOpen = false
                    onOpenDisplaySettings()
                },
                onOpenBatterySettings = {
                    isPrismAiOpen = false
                    onOpenBatterySettings()
                },
                onOpenLocationSettings = {
                    isPrismAiOpen = false
                    onOpenLocationSettings()
                },
                onClose = { isPrismAiOpen = false }
            )
        }
    }
}

@Composable
private fun CenteredModalLayer(
    onDismiss: () -> Unit,
    content: @Composable () -> Unit
) {
    val backdropInteractions = remember { MutableInteractionSource() }
    val cardInteractions = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.54f))
            .clickable(
                interactionSource = backdropInteractions,
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .clickable(
                        interactionSource = cardInteractions,
                        indication = null,
                        onClick = {}
                    ),
                contentAlignment = Alignment.Center
            ) {
                content()
            }
        }
    }
}

@Composable
private fun PassiveDismissHandle() {
    val colors = LocalPrismColors.current
    Box(
        modifier = Modifier.fillMaxWidth().height(28.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
                .width(42.dp)
                .height(4.dp)
                .clip(CircleShape)
                .background(colors.border)
        )
    }
}

@Composable
private fun WorkspaceTopBar(
    currentTime: String,
    currentDate: String,
    systemStatus: SystemStatus,
    onOpenNotifications: () -> Unit,
    onOpenControls: () -> Unit
) {
    val colors = LocalPrismColors.current
    Row(
        modifier = Modifier.fillMaxWidth()
            .pointerInput(onOpenNotifications, onOpenControls) {
                var dragDistance = 0f
                var startX = 0f
                var opened = false
                detectVerticalDragGestures(
                    onDragStart = { position ->
                        dragDistance = 0f
                        startX = position.x
                        opened = false
                    },
                    onVerticalDrag = { _, amount ->
                        dragDistance += amount
                        if (!opened && dragDistance > 48.dp.toPx()) {
                            opened = true
                            if (startX < size.width / 2f) onOpenNotifications() else onOpenControls()
                        }
                    }
                )
            }
            .clip(RoundedCornerShape(18.dp))
            .background(colors.surface)
            .border(1.dp, colors.border, RoundedCornerShape(18.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PrismBrandMark(Modifier.size(25.dp))
            Spacer(Modifier.width(9.dp))
            Text("PRISM", color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.6.sp)
        }
        Row(
            Modifier.weight(1f),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(horizontalAlignment = Alignment.End) {
                Text(currentTime, color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Text(currentDate, color = colors.textSecondary, fontSize = 10.sp)
            }
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = if (systemStatus.isWifi) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                contentDescription = if (systemStatus.isWifi) "Wi-Fi connected" else "No Wi-Fi",
                tint = colors.accentSecondary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text("${systemStatus.batteryPercent}%", color = colors.textPrimary, fontSize = 11.sp)
        }
    }
}

@Composable
private fun PrismNotificationCentre(
    notifications: List<PrismNotification>,
    hasAccess: Boolean,
    onRequestAccess: () -> Unit,
    onOpenNotification: (PrismNotification) -> Unit,
    onDismissNotification: (PrismNotification) -> Unit,
    onClearAllNotifications: () -> Unit,
    onClose: () -> Unit
) {
    val colors = LocalPrismColors.current
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp))
            .background(colors.surfaceElevated)
            .border(1.dp, colors.border, RoundedCornerShape(26.dp))
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("NOTIFICATION CENTRE", color = colors.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text("Prism • ${notifications.size} notifications", color = colors.accentSecondary, fontSize = 11.sp)
                if (notifications.isNotEmpty()) {
                    Text("Swipe left on an alert to clear it", color = colors.textSecondary, fontSize = 10.sp)
                }
            }
            if (notifications.isNotEmpty()) {
                TextButton(onClick = onClearAllNotifications) {
                    Text("Clear all", color = colors.accentSecondary, fontSize = 12.sp)
                }
            }
        }
        when {
            !hasAccess -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Notification access is off", color = colors.textPrimary, fontWeight = FontWeight.SemiBold)
                Text("Allow Prism to read notifications to show real alerts here. You can change this permission in Android Settings.", color = colors.textSecondary, fontSize = 12.sp)
                Text("Review notification access", Modifier.clip(RoundedCornerShape(12.dp)).background(colors.accentPrimary.copy(alpha = .18f)).clickable(onClick = onRequestAccess).padding(12.dp), color = colors.accentSecondary, fontWeight = FontWeight.Bold)
            }
            notifications.isEmpty() -> Text("You're all caught up. New notifications from your apps will appear here.", color = colors.textSecondary, fontSize = 13.sp)
            else -> {
                val appGroups = notifications.groupBy { it.packageName }
                appGroups.values.forEach { appItems ->
                    Column(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                            .background(colors.surface).padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(appItems.first().appName, color = colors.accentSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        appItems.groupBy { it.groupKey }.values.forEach { conversationItems ->
                            conversationItems.forEach { item ->
                                Row(
                                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                                        .clickable { onOpenNotification(item) }
                                        .pointerInput(item.key) {
                                            var drag = 0f
                                            var dismissed = false
                                            val threshold = 64.dp.toPx()
                                            detectHorizontalDragGestures(
                                                onHorizontalDrag = { change, amount ->
                                                    if (!dismissed) {
                                                        drag += amount
                                                        if (drag <= -threshold) {
                                                            dismissed = true
                                                            change.consume()
                                                            onDismissNotification(item)
                                                        }
                                                    }
                                                },
                                                onDragEnd = { drag = 0f },
                                                onDragCancel = { drag = 0f }
                                            )
                                        }
                                        .padding(start = 4.dp, top = 5.dp, bottom = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f).padding(end = 6.dp)) {
                                        Text(item.title.ifBlank { item.appName }, color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                        if (item.message.isNotBlank()) {
                                            Text(item.message, color = colors.textSecondary, fontSize = 12.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DefaultHomeBanner(onRequestDefaultHome: () -> Unit) {
    val colors = LocalPrismColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(colors.accentPrimary.copy(alpha = 0.16f))
            .border(1.dp, colors.accentPrimary.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
            .clickable(onClick = onRequestDefaultHome)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Prism is not your default Home app yet",
            color = colors.textPrimary,
            fontSize = 13.sp,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = "Set as Home",
            color = colors.accentSecondary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun DesktopShortcutCard(
    app: AppEntry,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalPrismColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "cardScale"
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .scale(scale)
            .clip(RoundedCornerShape(18.dp))
            .background(colors.surface)
            .border(1.dp, colors.border, RoundedCornerShape(18.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(12.dp)
    ) {
        AppIconTile(drawable = app.icon, sizeDp = 42)
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = app.label,
                color = colors.textPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = app.category.title,
                color = colors.textSecondary,
                fontSize = 11.sp,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun CategoryChip(
    title: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalPrismColors.current
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (selected) colors.chipSelectedBg else colors.surface)
            .border(1.dp, if (selected) colors.chipSelectedBg else colors.border, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(
            text = title,
            color = if (selected) colors.chipSelectedText else colors.textPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
@OptIn(ExperimentalFoundationApi::class)
private fun PrismAppMenuOverlay(
    apps: List<AppEntry>,
    totalCount: Int,
    searchQuery: String,
    selectedCategory: AppCategory,
    onSearchChange: (String) -> Unit,
    onSelectCategory: (AppCategory) -> Unit,
    onLaunchApp: (AppEntry) -> Unit,
    onRequestAppOptions: (AppEntry) -> Unit,
    onClose: () -> Unit
) {
    val colors = LocalPrismColors.current
    val compactLandscape = LocalConfiguration.current.screenHeightDp < 500
    val pageState = rememberLazyListState()
    val closeThresholdPx = with(LocalDensity.current) { 64.dp.toPx() }
    val drawerBottomZonePx = with(LocalDensity.current) { 72.dp.toPx() }

    LaunchedEffect(searchQuery, selectedCategory) { pageState.scrollToItem(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(onClose, drawerBottomZonePx) {
                var drag = 0f
                var startedAtBottomEdge = false
                detectVerticalDragGestures(
                    onDragStart = { position ->
                        drag = 0f
                        startedAtBottomEdge = position.y >= size.height - drawerBottomZonePx
                    },
                    onVerticalDrag = { change, amount ->
                        // The app grid is horizontally paged. A fresh upward gesture from
                        // its bottom edge closes the drawer without stealing horizontal swipes.
                        if (startedAtBottomEdge && amount < 0f) {
                            drag += -amount
                            if (drag >= closeThresholdPx) {
                                drag = 0f
                                onClose()
                            }
                            change.consume()
                        }
                    },
                    onDragEnd = { drag = 0f; startedAtBottomEdge = false },
                    onDragCancel = { drag = 0f; startedAtBottomEdge = false }
                )
            }
            .clip(RoundedCornerShape(26.dp))
            .background(colors.surfaceElevated)
            .border(1.dp, colors.border, RoundedCornerShape(26.dp))
            .padding(16.dp)
    ) {
        // The drawer uses horizontal pages; swipe upward from its bottom edge to close.
        PassiveDismissHandle()
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Prism App Menu",
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary
            )
            Text("$totalCount apps", color = colors.textSecondary, fontSize = 11.sp)
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            placeholder = { Text("Search $totalCount apps...", color = colors.textSecondary) },
            leadingIcon = {
                Icon(Icons.Rounded.Search, contentDescription = "Search", tint = colors.accentPrimary)
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchChange("") }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Clear", tint = colors.textSecondary)
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = colors.surface,
                unfocusedContainerColor = colors.surface,
                focusedBorderColor = colors.accentPrimary,
                unfocusedBorderColor = colors.border,
                focusedTextColor = colors.textPrimary,
                unfocusedTextColor = colors.textPrimary
            ),
            modifier = Modifier.fillMaxWidth()
        )

        if (!compactLandscape) {
            Spacer(modifier = Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(AppCategory.entries) { category ->
                    CategoryChip(
                        title = category.title,
                        selected = selectedCategory == category,
                        onClick = { onSelectCategory(category) }
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Tap to open • Hold to manage • Swipe up from the bottom edge to close",
                color = colors.textSecondary,
                fontSize = 11.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
        } else {
            Spacer(modifier = Modifier.height(4.dp))
        }

        if (apps.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text("No apps match this search or category.", color = colors.textSecondary, textAlign = TextAlign.Center)
            }
        } else {
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                val pageWidth = maxWidth
                val columns = (maxWidth / 88.dp).toInt().coerceIn(3, 5)
                val rows = (maxHeight / 100.dp).toInt().coerceIn(2, 6)
                val appsPerPage = (columns * rows).coerceAtLeast(1)
                val pages = apps.chunked(appsPerPage)
                Column(Modifier.fillMaxSize()) {
                    LazyRow(
                        state = pageState,
                        flingBehavior = rememberSnapFlingBehavior(pageState),
                        modifier = Modifier.fillMaxWidth().weight(1f)
                    ) {
                        items(pages.size) { pageIndex ->
                            val pageApps = pages[pageIndex]
                            Column(
                                modifier = Modifier.width(pageWidth).fillMaxHeight(),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                repeat(rows) { rowIndex ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth().weight(1f),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        repeat(columns) { columnIndex ->
                                            val itemIndex = rowIndex * columns + columnIndex
                                            Box(
                                                Modifier.weight(1f).fillMaxHeight(),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (itemIndex < pageApps.size) {
                                                    val app = pageApps[itemIndex]
                                                    Column(
                                                        horizontalAlignment = Alignment.CenterHorizontally,
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .clip(RoundedCornerShape(16.dp))
                                                            .combinedClickable(
                                                                onClick = { onLaunchApp(app) },
                                                                onLongClick = { onRequestAppOptions(app) }
                                                            )
                                                            .padding(vertical = 5.dp, horizontal = 2.dp)
                                                    ) {
                                                        AppIconTile(drawable = app.icon, sizeDp = 46)
                                                        Spacer(Modifier.height(5.dp))
                                                        Text(
                                                            text = app.label,
                                                            color = colors.textPrimary,
                                                            fontSize = 11.sp,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                            textAlign = TextAlign.Center
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (pages.size > 1) {
                        Spacer(Modifier.height(5.dp))
                        Text(
                            "${pageState.firstVisibleItemIndex + 1} / ${pages.size}  •  swipe sideways",
                            modifier = Modifier.align(Alignment.CenterHorizontally),
                            color = colors.textSecondary,
                            fontSize = 10.sp
                        )
                    }
                }
            }
        }
    }
}

private fun formatTime(): String =
    SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())

private fun formatDate(): String =
    SimpleDateFormat("MMM d", Locale.getDefault()).format(Date())

private fun formatGreeting(): String {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    return when {
        hour < 12 -> "Good morning"
        hour < 17 -> "Good afternoon"
        else -> "Good evening"
    }
}
