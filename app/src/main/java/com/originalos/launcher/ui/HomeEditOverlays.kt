package com.originalos.launcher.ui

import android.appwidget.AppWidgetProviderInfo
import android.widget.ImageView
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import kotlin.math.roundToInt
import com.originalos.launcher.data.HomeLayoutSettings
import com.originalos.launcher.data.PrismWidgetCatalog
import com.originalos.launcher.ui.theme.LocalPrismColors

@Composable
fun HomeEditOverlay(
    onWallpaper: () -> Unit,
    onApps: () -> Unit,
    onWidgets: () -> Unit,
    onLayout: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalPrismColors.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(30.dp))
            .background(colors.surfaceElevated)
            .border(1.dp, colors.border, RoundedCornerShape(30.dp))
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Customize Home", color = colors.textPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text("Personalize your home screen.", color = colors.textSecondary, fontSize = 13.sp)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            HomeEditTile(
                title = "Wallpaper",
                subtitle = "Backgrounds & photos",
                icon = { Icon(Icons.Rounded.Wallpaper, null, tint = colors.accentSecondary) },
                onClick = onWallpaper,
                modifier = Modifier.weight(1f)
            )
            HomeEditTile(
                title = "Apps & Dock",
                subtitle = "Add, remove and order apps",
                icon = { Icon(Icons.Rounded.Apps, null, tint = colors.accentSecondary) },
                onClick = onApps,
                modifier = Modifier.weight(1f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            HomeEditTile(
                title = "Widgets",
                subtitle = "Prism & Android widgets",
                icon = { Icon(Icons.Rounded.GridView, null, tint = colors.accentSecondary) },
                onClick = onWidgets,
                modifier = Modifier.weight(1f)
            )
            HomeEditTile(
                title = "Layout",
                subtitle = "Grid, icon size & dock",
                icon = { Icon(Icons.Rounded.Check, null, tint = colors.accentSecondary) },
                onClick = onLayout,
                modifier = Modifier.weight(1f)
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = onDone) { Text("Done", color = colors.accentSecondary) }
        }
        Text(
            "Hold any empty area of your home screen to open this panel.",
            color = colors.textSecondary,
            fontSize = 11.sp
        )
    }
}

@Composable
private fun HomeEditTile(
    title: String,
    subtitle: String,
    icon: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalPrismColors.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(colors.surface)
            .border(1.dp, colors.border, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Box(Modifier.size(28.dp), contentAlignment = Alignment.Center) { icon() }
        Text(title, color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        Text(subtitle, color = colors.textSecondary, fontSize = 10.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun WidgetPickerOverlay(
    providers: List<AppWidgetProviderInfo>,
    addedNativeWidgets: List<String>,
    onAddNativeWidget: (String) -> Unit,
    onAdd: (AppWidgetProviderInfo) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalPrismColors.current
    val context = LocalContext.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(max = 620.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(colors.surfaceElevated)
            .border(1.dp, colors.border, RoundedCornerShape(28.dp))
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Widget Gallery", color = colors.textPrimary, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                Text("Prism-native widgets and selected Android app widgets.", color = colors.textSecondary, fontSize = 12.sp)
            }
            TextButton(onClick = onClose) { Text("Done", color = colors.accentSecondary) }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Text("PRISM WIDGETS", color = colors.accentSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
            items(PrismWidgetCatalog.options, key = { it.id }) { option ->
                val added = option.id in addedNativeWidgets
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.border, RoundedCornerShape(16.dp))
                        .clickable(enabled = !added) { onAddNativeWidget(option.id) }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier.size(56.dp).clip(RoundedCornerShape(13.dp)).background(colors.accentPrimary.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            when (option.id) {
                                PrismWidgetCatalog.CLOCK -> "12:45"
                                PrismWidgetCatalog.BATTERY -> "86%"
                                else -> "PRISM"
                            },
                            color = colors.accentSecondary,
                            fontSize = if (option.id == PrismWidgetCatalog.MODES) 10.sp else 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(option.title, color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text(option.description, color = colors.textSecondary, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text("Size ${option.sizeLabel}", color = colors.textSecondary, fontSize = 10.sp)
                    }
                    Text(if (added) "Added" else "Add", color = if (added) colors.textSecondary else colors.accentSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }

            item {
                Spacer(Modifier.height(6.dp))
                Text("ANDROID APP WIDGETS", color = colors.accentSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }

            if (providers.isEmpty()) {
                item {
                    Text("No compatible Android app widgets are installed yet.", color = colors.textSecondary, fontSize = 12.sp)
                }
            } else {
                items(providers, key = { it.provider.flattenToString() }) { provider ->
                    val label = runCatching { provider.loadLabel(context.packageManager).toString() }
                        .getOrDefault(provider.provider.className.substringAfterLast('.'))
                    val description = runCatching { provider.loadDescription(context).toString() }
                        .getOrDefault("").takeUnless { it == "null" }.orEmpty()
                    val density = context.resources.displayMetrics.density
                    val widthDp = (provider.minWidth / density).roundToInt()
                    val heightDp = (provider.minHeight / density).roundToInt()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.surface)
                            .border(1.dp, colors.border, RoundedCornerShape(16.dp))
                            .clickable { onAdd(provider) }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            Modifier.size(56.dp).clip(RoundedCornerShape(12.dp)).background(colors.accentPrimary.copy(alpha = 0.10f)),
                            contentAlignment = Alignment.Center
                        ) {
                            AndroidView(
                                factory = { viewContext ->
                                    val preview = runCatching {
                                        provider.loadPreviewImage(context, context.resources.displayMetrics.densityDpi)
                                            ?: provider.loadIcon(context, context.resources.displayMetrics.densityDpi)
                                    }.getOrNull()
                                    ImageView(viewContext).apply {
                                        scaleType = ImageView.ScaleType.FIT_CENTER
                                        setImageDrawable(preview)
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().height(50.dp).padding(3.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(label, color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(provider.provider.packageName, color = colors.textSecondary, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (description.isNotBlank()) {
                                Text(description, color = colors.textSecondary, fontSize = 10.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                            Text("${widthDp} × ${heightDp} dp", color = colors.textSecondary, fontSize = 10.sp)
                        }
                        Text("Add", color = colors.accentSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun HomeLayoutOverlay(
    settings: HomeLayoutSettings,
    onChange: (HomeLayoutSettings) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalPrismColors.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(colors.surfaceElevated)
            .border(1.dp, colors.border, RoundedCornerShape(28.dp))
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Home layout", color = colors.textPrimary, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                Text("Changes save automatically.", color = colors.textSecondary, fontSize = 12.sp)
            }
            TextButton(onClick = onClose) { Text("Done", color = colors.accentSecondary) }
        }

        Text("APP GRID", color = colors.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        SettingChoiceRow(
            label = "Columns",
            choices = listOf(3, 4, 5),
            selected = settings.columns,
            display = { "$it" },
            onSelect = { onChange(settings.copy(columns = it)) }
        )
        Text("ICON SIZE", color = colors.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        SettingChoiceRow(
            label = "Size",
            choices = listOf(44, 52, 60),
            selected = settings.iconSizeDp,
            display = { when (it) { 44 -> "Small"; 52 -> "Medium"; else -> "Large" } },
            onSelect = { onChange(settings.copy(iconSizeDp = it)) }
        )

        HomeSettingSwitch("Show clock", settings.showClock) { onChange(settings.copy(showClock = it)) }
        HomeSettingSwitch("Show date", settings.showDate) { onChange(settings.copy(showDate = it)) }
        HomeSettingSwitch("Show dock", settings.showDock) { onChange(settings.copy(showDock = it)) }
    }
}

@Composable
private fun SettingChoiceRow(
    label: String,
    choices: List<Int>,
    selected: Int,
    display: (Int) -> String,
    onSelect: (Int) -> Unit
) {
    val colors = LocalPrismColors.current
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = colors.textPrimary, fontSize = 13.sp, modifier = Modifier.width(68.dp))
        choices.forEach { choice ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (choice == selected) colors.accentPrimary.copy(alpha = 0.2f) else colors.surface)
                    .border(1.dp, if (choice == selected) colors.accentPrimary else colors.border, RoundedCornerShape(12.dp))
                    .clickable { onSelect(choice) }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(display(choice), color = if (choice == selected) colors.accentSecondary else colors.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun HomeSettingSwitch(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val colors = LocalPrismColors.current
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = colors.textPrimary, fontSize = 13.sp)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
