package com.originalos.launcher.ui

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
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Wallpaper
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.originalos.launcher.data.AppCategory
import com.originalos.launcher.data.AppEntry
import com.originalos.launcher.data.PrismNotification
import com.originalos.launcher.data.SystemStatus
import com.originalos.launcher.data.WallpaperSelection
import com.originalos.launcher.data.filterApps
import com.originalos.launcher.ui.theme.LocalPrismColors
import kotlinx.coroutines.delay
import java.util.Calendar
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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
    isDefaultHome: Boolean,
    isDarkTheme: Boolean,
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
    onLaunchApp: (AppEntry) -> Unit,
    onLaunchAppInWindow: (AppEntry) -> Unit
) {
    val colors = LocalPrismColors.current
    var isAppMenuOpen by remember { mutableStateOf(false) }
    var isQuickSettingsOpen by remember { mutableStateOf(false) }
    var isNotificationCentreOpen by remember { mutableStateOf(false) }
    var isWallpaperStudioOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(AppCategory.ALL) }
    var greeting by remember { mutableStateOf(formatGreeting()) }
    var currentTime by remember { mutableStateOf(formatTime()) }
    var currentDate by remember { mutableStateOf(formatDate()) }
    var appForLaunchOptions by remember { mutableStateOf<AppEntry?>(null) }

    BackHandler(enabled = isAppMenuOpen || isQuickSettingsOpen || isNotificationCentreOpen || isWallpaperStudioOpen) {
        isAppMenuOpen = false
        isQuickSettingsOpen = false
        isNotificationCentreOpen = false
        isWallpaperStudioOpen = false
    }

    LaunchedEffect(isAppMenuOpen, isQuickSettingsOpen, isNotificationCentreOpen, isWallpaperStudioOpen) {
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

    val scrollState = rememberScrollState()
    val filteredApps = remember(apps, searchQuery, selectedCategory) {
        filterApps(apps, searchQuery, selectedCategory)
    }
    val pinnedDesktopApps = remember(apps) { apps.take(4) }
    val taskbarApps = remember(apps, pinnedDesktopApps, activePackages) {
        buildTaskbarApps(
            allApps = apps,
            pinnedApps = pinnedDesktopApps,
            activePackages = activePackages
        )
    }

    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        // Persistent Wallpaper (Built-in or Gallery/Files)
        WallpaperBackdrop(selection = currentWallpaper)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(10.dp))
            val openNotifications = {
                onKeepStatusBarHidden()
                isAppMenuOpen = false
                isWallpaperStudioOpen = false
                isQuickSettingsOpen = false
                isNotificationCentreOpen = true
            }
            val openControls = {
                onKeepStatusBarHidden()
                isAppMenuOpen = false
                isWallpaperStudioOpen = false
                isNotificationCentreOpen = false
                isQuickSettingsOpen = true
            }

            WorkspaceTopBar(
                currentTime = currentTime,
                currentDate = currentDate,
                systemStatus = systemStatus,
                onOpenNotifications = openNotifications,
                onOpenControls = openControls
            )

            Row(Modifier.fillMaxWidth().height(30.dp)) {
                Box(Modifier.weight(1f).fillMaxHeight().pointerInput(Unit) {
                    var dragDistance = 0f
                    var opened = false
                    detectVerticalDragGestures(
                        onDragStart = { dragDistance = 0f; opened = false },
                        onVerticalDrag = { _, amount ->
                            dragDistance += amount
                            if (!opened && dragDistance > 48.dp.toPx()) {
                                opened = true
                                openNotifications()
                            }
                        }
                    )
                })
                Box(Modifier.weight(1f).fillMaxHeight().pointerInput(Unit) {
                    var dragDistance = 0f
                    var opened = false
                    detectVerticalDragGestures(
                        onDragStart = { dragDistance = 0f; opened = false },
                        onVerticalDrag = { _, amount ->
                            dragDistance += amount
                            if (!opened && dragDistance > 48.dp.toPx()) {
                                opened = true
                                openControls()
                            }
                        }
                    )
                })
            }

            if (!isDefaultHome) {
                DefaultHomeBanner(onRequestDefaultHome = onRequestDefaultHome)
                Spacer(modifier = Modifier.height(12.dp))
            }

            // Desktop Workspace Content
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(scrollState),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                WorkspaceHeroCard(
                    greeting = greeting,
                    appCount = apps.size,
                    activeCount = activePackages.size,
                    onOpenMenu = {
                        isQuickSettingsOpen = false
                        isNotificationCentreOpen = false
                        isWallpaperStudioOpen = false
                        selectedCategory = AppCategory.ALL
                        isAppMenuOpen = true
                    },
                    onOpenWallpaper = {
                        isQuickSettingsOpen = false
                        isNotificationCentreOpen = false
                        isAppMenuOpen = false
                        onSelectPendingWallpaper(currentWallpaper)
                        isWallpaperStudioOpen = true
                    }
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "WORKSPACE GROUPS",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(AppCategory.entries) { category ->
                            CategoryChip(
                                title = category.title,
                                selected = isAppMenuOpen && selectedCategory == category,
                                onClick = {
                                    isQuickSettingsOpen = false
                                    isNotificationCentreOpen = false
                                    isWallpaperStudioOpen = false
                                    selectedCategory = category
                                    isAppMenuOpen = true
                                }
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "PINNED WORKSPACE APPS",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary
                    )
                    pinnedDesktopApps.chunked(2).forEach { rowApps ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            rowApps.forEach { app ->
                                DesktopShortcutCard(
                                    app = app,
                                    onClick = { onLaunchApp(app) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (rowApps.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
            }

            // Persistent Prism Taskbar
            PrismTaskbar(
                state = TaskbarState(
                    pinnedApps = pinnedDesktopApps,
                    activePackages = activePackages,
                    isMenuOpen = isAppMenuOpen
                ),
                displayedApps = taskbarApps,
                onToggleMenu = {
                    isQuickSettingsOpen = false
                    isNotificationCentreOpen = false
                    isWallpaperStudioOpen = false
                    isAppMenuOpen = !isAppMenuOpen
                },
                onLaunchApp = onLaunchApp,
                modifier = Modifier.padding(top = 6.dp, bottom = 10.dp)
            )
        }

        AnimatedVisibility(
            visible = isNotificationCentreOpen,
            enter = fadeIn() + slideInVertically(initialOffsetY = { -it / 2 }),
            exit = fadeOut() + slideOutVertically(targetOffsetY = { -it / 2 }),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            PrismNotificationCentre(
                notifications = notifications,
                hasAccess = canReadNotifications,
                onRequestAccess = onRequestNotificationAccess,
                onOpenNotification = { item ->
                    onOpenNotification(item)
                    isNotificationCentreOpen = false
                },
                onClose = { isNotificationCentreOpen = false }
            )
        }

        AnimatedVisibility(
            visible = isQuickSettingsOpen,
            enter = fadeIn() + slideInVertically(initialOffsetY = { -it }),
            exit = fadeOut() + slideOutVertically(targetOffsetY = { -it }),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            PrismQuickSettingsPanel(
                currentTime = currentTime,
                currentDate = currentDate,
                systemStatus = systemStatus,
                isDarkTheme = isDarkTheme,
                onBrightnessChange = onBrightnessChange,
                onGrantBrightnessPermission = onGrantBrightnessPermission,
                onOpenInternetPanel = onOpenInternetPanel,
                onToggleTheme = onToggleTheme,
                onOpenWallpaperStudio = {
                    isQuickSettingsOpen = false
                    onSelectPendingWallpaper(currentWallpaper)
                    isWallpaperStudioOpen = true
                },
                onOpenUsageAccess = onOpenUsageAccess,
                onClose = { isQuickSettingsOpen = false }
            )
        }

        // Floating Prism App Menu Overlay
        AnimatedVisibility(
            visible = isAppMenuOpen,
            enter = fadeIn(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) +
                slideInVertically(
                    initialOffsetY = { it / 6 },
                    animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)
                ),
            exit = fadeOut() + slideOutVertically(targetOffsetY = { it / 6 }),
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, top = 72.dp, bottom = 84.dp)
        ) {
            PrismAppMenuOverlay(
                apps = filteredApps,
                totalCount = apps.size,
                searchQuery = searchQuery,
                selectedCategory = selectedCategory,
                onSearchChange = { searchQuery = it },
                onSelectCategory = { selectedCategory = it },
                onOpenWallpapers = {
                    isAppMenuOpen = false
                    onSelectPendingWallpaper(currentWallpaper)
                    isWallpaperStudioOpen = true
                },
                onLaunchApp = { app ->
                    isAppMenuOpen = false
                    onLaunchApp(app)
                },
                onRequestAppOptions = { app -> appForLaunchOptions = app },
                onClose = { isAppMenuOpen = false }
            )
        }

        appForLaunchOptions?.let { app ->
            AlertDialog(
                onDismissRequest = { appForLaunchOptions = null },
                title = { Text("Open ${app.label}") },
                text = { Text("Choose how Android should open this real app.") },
                confirmButton = {
                    TextButton(onClick = {
                        appForLaunchOptions = null
                        isAppMenuOpen = false
                        onLaunchAppInWindow(app)
                    }) { Text("Open in a window", color = colors.accentSecondary) }
                },
                dismissButton = {
                    Row {
                        TextButton(onClick = { appForLaunchOptions = null }) {
                            Text("Cancel", color = colors.textSecondary)
                        }
                        TextButton(onClick = {
                            appForLaunchOptions = null
                            isAppMenuOpen = false
                            onLaunchApp(app)
                        }) { Text("Open normally", color = colors.accentPrimary) }
                    }
                },
                containerColor = colors.surfaceElevated,
                titleContentColor = colors.textPrimary,
                textContentColor = colors.textSecondary
            )
        }

        // 3. Prism Wallpaper Studio Overlay
        AnimatedVisibility(
            visible = isWallpaperStudioOpen,
            enter = fadeIn() + slideInVertically(
                initialOffsetY = { it / 5 },
                animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)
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
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text("NOTIFICATION CENTRE", color = colors.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text("Prism • ${notifications.size} notifications", color = colors.accentSecondary, fontSize = 11.sp)
            }
            IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, "Close", tint = colors.textSecondary) }
        }
        when {
            !hasAccess -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Notification access is off", color = colors.textPrimary, fontWeight = FontWeight.SemiBold)
                Text("Allow Prism to read notifications to show real alerts here. You can change this permission in Android Settings.", color = colors.textSecondary, fontSize = 12.sp)
                Text("Review notification access", Modifier.clip(RoundedCornerShape(12.dp)).background(colors.accentPrimary.copy(alpha = .18f)).clickable(onClick = onRequestAccess).padding(12.dp), color = colors.accentSecondary, fontWeight = FontWeight.Bold)
            }
            notifications.isEmpty() -> Text("You're all caught up. New notifications from your apps will appear here.", color = colors.textSecondary, fontSize = 13.sp)
            else -> Column(Modifier.height(360.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                notifications.forEach { item ->
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(colors.surface).clickable { onOpenNotification(item) }.padding(12.dp)) {
                        Text(item.appName, color = colors.accentSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Text(item.title.ifBlank { item.appName }, color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        if (item.message.isNotBlank()) Text(item.message, color = colors.textSecondary, fontSize = 12.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
private fun DefaultHomeBanner(onRequestDefaultHome: () -> Unit) {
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
private fun WorkspaceHeroCard(
    greeting: String,
    appCount: Int,
    activeCount: Int,
    onOpenMenu: () -> Unit,
    onOpenWallpaper: () -> Unit
) {
    val colors = LocalPrismColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(colors.surface)
            .border(1.dp, colors.border, RoundedCornerShape(24.dp))
            .padding(20.dp)
    ) {
        Text(
            text = greeting,
            style = MaterialTheme.typography.displaySmall,
            color = colors.textPrimary
        )
        Spacer(modifier = Modifier.height(6.dp))
        val subtitle = if (activeCount > 0) {
            "$appCount apps ready • $activeCount recently active"
        } else {
            "$appCount apps ready in your desktop workspace"
        }
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary
        )
        Spacer(modifier = Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.accentPrimary)
                    .clickable(onClick = onOpenMenu)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Apps,
                    contentDescription = null,
                    tint = colors.chipSelectedText,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Prism Menu",
                    color = colors.chipSelectedText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.surfaceElevated)
                    .border(1.dp, colors.border, RoundedCornerShape(14.dp))
                    .clickable(onClick = onOpenWallpaper)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Wallpaper,
                    contentDescription = null,
                    tint = colors.accentSecondary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Wallpaper",
                    color = colors.textPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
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
    onOpenWallpapers: () -> Unit,
    onLaunchApp: (AppEntry) -> Unit,
    onRequestAppOptions: (AppEntry) -> Unit,
    onClose: () -> Unit
) {
    val colors = LocalPrismColors.current
    val compactLandscape = LocalConfiguration.current.screenHeightDp < 500
    Column(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(26.dp))
            .background(colors.surfaceElevated)
            .border(1.dp, colors.border, RoundedCornerShape(26.dp))
            .padding(16.dp)
    ) {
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
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onOpenWallpapers) {
                    Icon(
                        imageVector = Icons.Rounded.Wallpaper,
                        contentDescription = "Wallpapers",
                        tint = colors.accentSecondary
                    )
                }
                IconButton(onClick = onClose) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close Menu",
                        tint = colors.textSecondary
                    )
                }
            }
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            placeholder = {
                Text("Search $totalCount apps...", color = colors.textSecondary)
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = "Search",
                    tint = colors.accentPrimary
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchChange("") }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Clear",
                            tint = colors.textSecondary
                        )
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
                text = "Tap to open • Long-press for window options",
                color = colors.textSecondary,
                fontSize = 11.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
        } else {
            Spacer(modifier = Modifier.height(4.dp))
        }

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 84.dp),
            contentPadding = PaddingValues(bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(
                items = apps,
                key = { "${it.packageName}/${it.activityName}" }
            ) { app ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .combinedClickable(
                            onClick = { onLaunchApp(app) },
                            onLongClick = { onRequestAppOptions(app) }
                        )
                        .padding(vertical = 8.dp, horizontal = 4.dp)
                ) {
                    AppIconTile(drawable = app.icon, sizeDp = 48)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = app.label,
                        color = colors.textPrimary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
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
