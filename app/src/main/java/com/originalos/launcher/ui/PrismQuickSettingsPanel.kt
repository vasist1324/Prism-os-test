package com.originalos.launcher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.originalos.launcher.data.SystemStatus
import com.originalos.launcher.ui.theme.LocalPrismColors
import kotlin.math.roundToInt

/**
 * Custom Prism Quick Settings Panel (Home workspace shade).
 * Designed for future SystemUI integration; controls only real Android APIs.
 */
@Composable
fun PrismQuickSettingsPanel(
    currentTime: String,
    currentDate: String,
    systemStatus: SystemStatus,
    isDarkTheme: Boolean,
    themeName: String,
    onBrightnessChange: (Float) -> Unit,
    onGrantBrightnessPermission: () -> Unit,
    onOpenInternetPanel: () -> Unit,
    onToggleTheme: () -> Unit,
    onOpenWallpaperStudio: () -> Unit,
    onOpenUsageAccess: () -> Unit,
    onOpenSystemSettings: () -> Unit,
    onOpenSoundSettings: () -> Unit,
    onOpenDisplaySettings: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onOpenLocationSettings: () -> Unit,
    onOpenPrismModes: () -> Unit,
    onOpenPrismAi: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalPrismColors.current

    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(colors.surfaceElevated)
            .border(1.dp, colors.border, RoundedCornerShape(28.dp))
            .padding(18.dp)
    ) {
        // Header: Time, Date, Battery & Close
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = currentTime,
                    color = colors.textPrimary,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "$currentDate • Prism Control",
                    color = colors.textSecondary,
                    fontSize = 12.sp
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(colors.surface)
                    .border(1.dp, colors.border, CircleShape)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Icon(
                    imageVector = if (systemStatus.isCharging) {
                        Icons.Rounded.BatteryChargingFull
                    } else {
                        Icons.Rounded.BatteryStd
                    },
                    contentDescription = "Battery",
                    tint = colors.accentSecondary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "${systemStatus.batteryPercent}%",
                    color = colors.textPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // Brightness Control (honest: real Settings.System write or permission prompt)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(colors.surface)
                .border(1.dp, colors.border, RoundedCornerShape(18.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Brightness6,
                        contentDescription = null,
                        tint = colors.accentSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Display Brightness",
                        color = colors.textPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                Text(
                    text = "${(systemStatus.brightnessFraction * 100).roundToInt()}%",
                    color = colors.textSecondary,
                    fontSize = 12.sp
                )
            }

            if (systemStatus.canWriteBrightness) {
                Slider(
                    value = systemStatus.brightnessFraction,
                    onValueChange = onBrightnessChange,
                    valueRange = 0.04f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = colors.accentSecondary,
                        activeTrackColor = colors.accentPrimary,
                        inactiveTrackColor = colors.border
                    )
                )
            } else {
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.accentPrimary.copy(alpha = 0.16f))
                        .border(1.dp, colors.accentPrimary.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                        .clickable(onClick = onGrantBrightnessPermission)
                        .padding(vertical = 8.dp)
                ) {
                    Text(
                        text = "Allow System Brightness Control",
                        color = colors.accentPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // 2x2 Quick Setting Tiles
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickTile(
                icon = when {
                    systemStatus.isWifi -> Icons.Rounded.Wifi
                    systemStatus.isOnline -> Icons.Rounded.Public
                    else -> Icons.Rounded.WifiOff
                },
                title = if (systemStatus.isWifi) "Wi-Fi" else if (systemStatus.isOnline) "Network" else "Offline",
                subtitle = if (systemStatus.isOnline) "Connected • Tap to manage" else "Disconnected",
                active = systemStatus.isOnline,
                onClick = onOpenInternetPanel,
                modifier = Modifier.weight(1f)
            )
            QuickTile(
                icon = if (isDarkTheme) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                title = "Theme",
                subtitle = themeName,
                active = true,
                onClick = onToggleTheme,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickTile(
                icon = Icons.Rounded.Wallpaper,
                title = "Wallpaper",
                subtitle = "Built-in & Gallery",
                active = false,
                onClick = onOpenWallpaperStudio,
                modifier = Modifier.weight(1f)
            )
            QuickTile(
                icon = Icons.Rounded.Apps,
                title = "App Dots",
                subtitle = if (systemStatus.hasUsageAccess) "Active" else "Tap to allow",
                active = systemStatus.hasUsageAccess,
                onClick = onOpenUsageAccess,
                modifier = Modifier.weight(1f)
            )
        }

        // Prism Modes
        QuickTile(
            icon = Icons.Rounded.Tune,
            title = "Prism Modes",
            subtitle = "Casual • Gaming • Work",
            active = true,
            onClick = onOpenPrismModes,
            modifier = Modifier.fillMaxWidth()
        )

        QuickTile(
            icon = Icons.Rounded.AutoAwesome,
            title = "Prism AI",
            subtitle = "Learn shortcuts • Control Prism",
            active = true,
            onClick = onOpenPrismAi,
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickTile(
                icon = Icons.Rounded.VolumeUp,
                title = "Sound",
                subtitle = "Volume & audio",
                active = false,
                onClick = onOpenSoundSettings,
                modifier = Modifier.weight(1f)
            )
            QuickTile(
                icon = Icons.Rounded.Brightness6,
                title = "Display",
                subtitle = "Screen settings",
                active = false,
                onClick = onOpenDisplaySettings,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickTile(
                icon = Icons.Rounded.BatteryStd,
                title = "Battery",
                subtitle = "Power settings",
                active = false,
                onClick = onOpenBatterySettings,
                modifier = Modifier.weight(1f)
            )
            QuickTile(
                icon = Icons.Rounded.LocationOn,
                title = "Location",
                subtitle = "Location access",
                active = false,
                onClick = onOpenLocationSettings,
                modifier = Modifier.weight(1f)
            )
        }

        QuickTile(
            icon = Icons.Rounded.Settings,
            title = "Android Settings",
            subtitle = "More system controls and permissions",
            active = false,
            onClick = onOpenSystemSettings,
            modifier = Modifier.fillMaxWidth()
        )

        // Pull handle hint
        Box(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .width(42.dp)
                .height(4.dp)
                .clip(CircleShape)
                .background(colors.border)
        )
    }
}

@Composable
private fun QuickTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalPrismColors.current
    val bg = if (active) colors.accentPrimary.copy(alpha = 0.18f) else colors.surface
    val border = if (active) colors.accentPrimary.copy(alpha = 0.5f) else colors.border
    val iconTint = if (active) colors.accentSecondary else colors.textSecondary

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = iconTint,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = colors.textPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
            Text(
                text = subtitle,
                color = colors.textSecondary,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
