package com.originalos.launcher.ui

import android.appwidget.AppWidgetHostView
import android.widget.FrameLayout
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.originalos.launcher.data.AppEntry
import com.originalos.launcher.data.HomeLayoutSettings
import com.originalos.launcher.data.PrismMode
import com.originalos.launcher.data.PrismWidgetCatalog
import com.originalos.launcher.data.SystemStatus
import com.originalos.launcher.data.homeKey
import com.originalos.launcher.ui.theme.LocalPrismColors

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PrismHomeScreen(
    apps: List<AppEntry>,
    currentTime: String,
    currentDate: String,
    isDefaultHome: Boolean,
    layoutSettings: HomeLayoutSettings,
    widgetIds: List<Int>,
    widgetViewFactory: (Int) -> AppWidgetHostView?,
    onRemoveWidget: (Int) -> Unit,
    nativeWidgetTypes: List<String>,
    systemStatus: SystemStatus,
    activePrismMode: PrismMode,
    onRemoveNativeWidget: (String) -> Unit,
    onOpenPrismModes: () -> Unit,
    homeAppKeys: List<String>,
    dockAppKeys: List<String>,
    onRequestAppOptions: (AppEntry) -> Unit,
    onEnterEditMode: () -> Unit,
    onRequestDefaultHome: () -> Unit,
    onLaunchApp: (AppEntry) -> Unit
) {
    val colors = LocalPrismColors.current
    val settings = layoutSettings.normalized()
    val appByKey = remember(apps) { apps.associateBy { it.homeKey() } }
    val homeApps = homeAppKeys.mapNotNull { appByKey[it] }
    val dockApps = dockAppKeys.mapNotNull { appByKey[it] }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .combinedClickable(onClick = {}, onLongClick = onEnterEditMode)
            .navigationBarsPadding()
            .padding(horizontal = 22.dp)
            .padding(top = 34.dp, bottom = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (!isDefaultHome) {
            DefaultHomeBanner(onRequestDefaultHome)
            Spacer(Modifier.height(10.dp))
        }

        if (settings.showClock) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                androidx.compose.material3.Text(
                    text = currentTime,
                    color = colors.textPrimary,
                    fontSize = 58.sp,
                    fontWeight = FontWeight.Light,
                    letterSpacing = (-2).sp
                )
                if (settings.showDate) {
                    androidx.compose.material3.Text(
                        text = currentDate,
                        color = colors.textSecondary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        } else if (settings.showDate) {
            androidx.compose.material3.Text(
                text = currentDate,
                color = colors.textSecondary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
        }

        if (nativeWidgetTypes.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            LazyRow(
                modifier = Modifier.fillMaxWidth().height(126.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(horizontal = 2.dp)
            ) {
                items(nativeWidgetTypes, key = { it }) { type ->
                    NativePrismWidgetCard(
                        type = type,
                        currentTime = currentTime,
                        currentDate = currentDate,
                        systemStatus = systemStatus,
                        activePrismMode = activePrismMode,
                        onRemove = { onRemoveNativeWidget(type) },
                        onClick = { if (type == PrismWidgetCatalog.MODES) onOpenPrismModes() }
                    )
                }
            }
        }

        if (widgetIds.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            LazyRow(
                modifier = Modifier.fillMaxWidth().height(188.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(horizontal = 2.dp)
            ) {
                items(widgetIds, key = { it }) { widgetId ->
                    Box(
                        modifier = Modifier
                            .size(width = 300.dp, height = 180.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(colors.surface.copy(alpha = 0.88f))
                            .border(1.dp, colors.border, RoundedCornerShape(18.dp))
                    ) {
                        AndroidView(
                            factory = { context -> widgetViewFactory(widgetId) ?: FrameLayout(context) },
                            modifier = Modifier.fillMaxSize().padding(end = 34.dp)
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(5.dp)
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(colors.surfaceElevated)
                                .combinedClickable(onClick = { onRemoveWidget(widgetId) }, onLongClick = {}),
                            contentAlignment = Alignment.Center
                        ) {
                            androidx.compose.material3.Text("×", color = colors.textSecondary, fontSize = 17.sp)
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        BoxWithConstraints(
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) {
            val pageWidth = maxWidth
            val rowCount = (maxHeight / 96.dp).toInt().coerceIn(2, 5)
            val totalSlots = settings.columns * rowCount
            // Keep three add-slots available on every page for new apps/widgets.
            val appsPerPage = (totalSlots - 3).coerceAtLeast(1)
            val pages = homeApps.chunked(appsPerPage).ifEmpty { listOf(emptyList()) }
            val pageState = rememberLazyListState()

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
                            repeat(rowCount) { rowIndex ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().weight(1f),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    repeat(settings.columns) { columnIndex ->
                                        val slotIndex = rowIndex * settings.columns + columnIndex
                                        Box(
                                            modifier = Modifier.weight(1f).fillMaxHeight(),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            when {
                                                slotIndex < pageApps.size -> HomeAppTile(
                                                    app = pageApps[slotIndex],
                                                    iconSize = settings.iconSizeDp,
                                                    onClick = { onLaunchApp(pageApps[slotIndex]) },
                                                    onLongClick = { onRequestAppOptions(pageApps[slotIndex]) }
                                                )
                                                slotIndex < pageApps.size + 3 -> Spacer(Modifier.fillMaxSize())
                                                else -> Spacer(Modifier.fillMaxSize())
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
                    androidx.compose.material3.Text(
                        text = "${pageState.firstVisibleItemIndex + 1} / ${pages.size}  •  swipe to move between pages",
                        color = colors.textSecondary,
                        fontSize = 10.sp
                    )
                }
            }
        }

        if (settings.showDock) {
            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .size(width = 18.dp, height = 5.dp)
                    .clip(CircleShape)
                    .background(colors.textPrimary.copy(alpha = 0.65f))
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(colors.surface.copy(alpha = 0.78f))
                    .border(1.dp, colors.border.copy(alpha = 0.8f), RoundedCornerShape(28.dp))
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                dockApps.forEach { app ->
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(15.dp))
                            .combinedClickable(
                                onClick = { onLaunchApp(app) },
                                onLongClick = { onRequestAppOptions(app) }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        AppIconTile(drawable = app.icon, sizeDp = (settings.iconSizeDp - 8).coerceIn(40, 52))
                    }
                }
                if (dockApps.isEmpty()) {
                    androidx.compose.material3.Text(
                        "Hold an app in the drawer to add it here",
                        color = colors.textSecondary,
                        fontSize = 10.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NativePrismWidgetCard(
    type: String,
    currentTime: String,
    currentDate: String,
    systemStatus: SystemStatus,
    activePrismMode: PrismMode,
    onRemove: () -> Unit,
    onClick: () -> Unit
) {
    val colors = LocalPrismColors.current
    Column(
        modifier = Modifier
            .size(width = 190.dp, height = 116.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(colors.surface.copy(alpha = 0.88f))
            .border(1.dp, colors.border, RoundedCornerShape(18.dp))
            .combinedClickable(onClick = onClick, onLongClick = onRemove)
            .padding(12.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            androidx.compose.material3.Text(
                when (type) {
                    PrismWidgetCatalog.CLOCK -> "PRISM CLOCK"
                    PrismWidgetCatalog.BATTERY -> "BATTERY"
                    PrismWidgetCatalog.MODES -> "PRISM MODES"
                    else -> "PRISM"
                },
                modifier = Modifier.weight(1f),
                color = colors.accentSecondary,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
            androidx.compose.material3.Text(
                "×",
                modifier = Modifier
                    .clip(CircleShape)
                    .combinedClickable(onClick = onRemove, onLongClick = {})
                    .padding(horizontal = 6.dp, vertical = 1.dp),
                color = colors.textSecondary,
                fontSize = 16.sp
            )
        }
        when (type) {
            PrismWidgetCatalog.CLOCK -> Column {
                androidx.compose.material3.Text(currentTime, color = colors.textPrimary, fontSize = 28.sp, fontWeight = FontWeight.Light)
                androidx.compose.material3.Text(currentDate, color = colors.textSecondary, fontSize = 11.sp)
            }
            PrismWidgetCatalog.BATTERY -> Column {
                androidx.compose.material3.Text("${systemStatus.batteryPercent}%", color = colors.textPrimary, fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
                androidx.compose.material3.Text(if (systemStatus.isCharging) "Charging" else "Battery level", color = colors.textSecondary, fontSize = 11.sp)
            }
            PrismWidgetCatalog.MODES -> Column {
                androidx.compose.material3.Text(activePrismMode.title, color = colors.textPrimary, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                androidx.compose.material3.Text("Tap to change mode", color = colors.textSecondary, fontSize = 11.sp)
            }
            else -> androidx.compose.material3.Text("Prism widget", color = colors.textPrimary)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HomeAppTile(
    app: AppEntry,
    iconSize: Int,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val colors = LocalPrismColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(vertical = 3.dp, horizontal = 1.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        AppIconTile(drawable = app.icon, sizeDp = iconSize)
        Spacer(Modifier.height(5.dp))
        androidx.compose.material3.Text(
            text = app.label,
            color = colors.textPrimary,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}


