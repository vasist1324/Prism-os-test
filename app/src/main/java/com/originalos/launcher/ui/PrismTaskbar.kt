package com.originalos.launcher.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.originalos.launcher.data.AppEntry
import com.originalos.launcher.ui.theme.LocalPrismColors

@Immutable
data class TaskbarState(
    val pinnedApps: List<AppEntry>,
    val activePackages: Set<String>,
    val isMenuOpen: Boolean
)

fun buildTaskbarApps(
    allApps: List<AppEntry>,
    pinnedApps: List<AppEntry>,
    activePackages: Set<String>,
    maxTotal: Int = Int.MAX_VALUE
): List<AppEntry> {
    val pinnedPkgs = pinnedApps.mapTo(hashSetOf()) { it.packageName }
    val extras = allApps.filter { it.packageName in activePackages && it.packageName !in pinnedPkgs }
    return (pinnedApps + extras).take(maxTotal)
}

@Composable
fun PrismTaskbar(
    state: TaskbarState,
    displayedApps: List<AppEntry>,
    onToggleMenu: () -> Unit,
    onLaunchApp: (AppEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalPrismColors.current

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Start,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(colors.surface)
            .border(1.dp, colors.border, RoundedCornerShape(22.dp))
            .padding(horizontal = 10.dp, vertical = 7.dp)
    ) {
        // Left: Custom Prism Menu Button + Pinned / Running Apps
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            PrismMenuButton(
                isMenuOpen = state.isMenuOpen,
                onClick = onToggleMenu
            )

            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(26.dp)
                    .background(colors.border)
            )

            LazyRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(displayedApps, key = { it.packageName }) { app ->
                    TaskbarAppButton(
                        app = app,
                        isRunning = app.packageName in state.activePackages,
                        onClick = { onLaunchApp(app) }
                    )
                }
            }
        }


    }
}

@Composable
private fun PrismMenuButton(
    isMenuOpen: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalPrismColors.current
    val bgColor by animateColorAsState(
        targetValue = if (isMenuOpen) colors.accentPrimary.copy(alpha = 0.24f) else colors.surfaceElevated,
        label = "menuBtnBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isMenuOpen) colors.accentPrimary else colors.border,
        label = "menuBtnBorder"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        PrismBrandMark(modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun TaskbarAppButton(
    app: AppEntry,
    isRunning: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalPrismColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.9f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "taskbarIconScale"
    )
    val dotWidth by animateDpAsState(
        targetValue = if (isRunning) 14.dp else 0.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "runningDotWidth"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .scale(scale)
            .clip(RoundedCornerShape(11.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 2.dp, vertical = 2.dp)
    ) {
        AppIconTile(drawable = app.icon, sizeDp = 34)
        Spacer(modifier = Modifier.height(3.dp))
        Box(
            modifier = Modifier
                .width(dotWidth)
                .height(3.dp)
                .clip(CircleShape)
                .background(colors.accentSecondary)
        )
    }
}
