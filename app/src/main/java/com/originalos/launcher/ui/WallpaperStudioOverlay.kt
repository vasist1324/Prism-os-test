package com.originalos.launcher.ui

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.provider.MediaStore
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.originalos.launcher.data.BuiltInWallpaper
import com.originalos.launcher.data.BuiltInWallpapers
import com.originalos.launcher.data.WallpaperSelection
import com.originalos.launcher.ui.theme.LocalPrismColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun WallpaperBackdrop(
    selection: WallpaperSelection,
    modifier: Modifier = Modifier
) {
    val colors = LocalPrismColors.current
    val context = LocalContext.current
    var customBitmap by remember { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(selection) {
        customBitmap = if (selection is WallpaperSelection.CustomUri) {
            withContext(Dispatchers.IO) {
                runCatching {
                    val uri = Uri.parse(selection.uriString)
                    val source = ImageDecoder.createSource(context.contentResolver, uri)
                    ImageDecoder.decodeBitmap(source)
                }.getOrNull()
            }
        } else {
            null
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        val bmp = customBitmap
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            // Adaptive readability scrim so text & cards stay legible over any photo
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.scrim)
            )
        } else {
            val builtIn = when (selection) {
                is WallpaperSelection.BuiltIn -> BuiltInWallpapers.findById(selection.id)
                is WallpaperSelection.CustomUri -> BuiltInWallpapers.all.first()
            }
            BuiltInWallpaperCanvas(wallpaper = builtIn, modifier = Modifier.fillMaxSize())
        }
    }
}

@Composable
fun BuiltInWallpaperCanvas(
    wallpaper: BuiltInWallpaper,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.background(
            Brush.verticalGradient(listOf(wallpaper.topColor, wallpaper.bottomColor))
        )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(wallpaper.glowPrimary.copy(alpha = 0.28f), Color.Transparent),
                    center = Offset(size.width * 0.85f, size.height * 0.16f),
                    radius = size.width * 0.72f
                ),
                radius = size.width * 0.72f,
                center = Offset(size.width * 0.85f, size.height * 0.16f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(wallpaper.glowSecondary.copy(alpha = 0.20f), Color.Transparent),
                    center = Offset(size.width * 0.12f, size.height * 0.80f),
                    radius = size.width * 0.60f
                ),
                radius = size.width * 0.60f,
                center = Offset(size.width * 0.12f, size.height * 0.80f)
            )
        }
    }
}

@Composable
fun WallpaperStudioOverlay(
    currentSelection: WallpaperSelection,
    pendingSelection: WallpaperSelection,
    onSelectPending: (WallpaperSelection) -> Unit,
    onPickFromGallery: () -> Unit,
    onApply: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalPrismColors.current

    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(colors.surfaceElevated)
            .border(1.dp, colors.border, RoundedCornerShape(26.dp))
            .padding(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Prism Wallpapers",
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary
            )
            IconButton(onClick = onClose) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close Wallpaper Studio",
                    tint = colors.textSecondary
                )
            }
        }

        // Live Preview Card before applying
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp)
                .clip(RoundedCornerShape(20.dp))
                .border(1.dp, colors.border, RoundedCornerShape(20.dp))
        ) {
            WallpaperBackdrop(selection = pendingSelection, modifier = Modifier.fillMaxSize())
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(16.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.surface)
                    .border(1.dp, colors.border, RoundedCornerShape(16.dp))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Desktop Preview",
                    color = colors.textPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = if (pendingSelection == currentSelection) "Currently active" else "Tap Apply to save",
                    color = colors.textSecondary,
                    fontSize = 11.sp
                )
            }
        }

        Text(
            text = "BUILT-IN BACKGROUNDS",
            style = MaterialTheme.typography.labelMedium,
            color = colors.textSecondary
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(BuiltInWallpapers.all) { wp ->
                val isSelected = pendingSelection is WallpaperSelection.BuiltIn && pendingSelection.id == wp.id
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(86.dp)
                        .clickable { onSelectPending(WallpaperSelection.BuiltIn(wp.id)) }
                ) {
                    Box(
                        modifier = Modifier
                            .size(86.dp, 64.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) colors.accentPrimary else colors.border,
                                shape = RoundedCornerShape(14.dp)
                            )
                    ) {
                        BuiltInWallpaperCanvas(wallpaper = wp, modifier = Modifier.fillMaxSize())
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = wp.name,
                        color = if (isSelected) colors.accentSecondary else colors.textSecondary,
                        fontSize = 11.sp,
                        maxLines = 1
                    )
                }
            }
        }

        // Gallery / Files + Apply buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.surface)
                    .border(1.dp, colors.border, RoundedCornerShape(14.dp))
                    .clickable(onClick = onPickFromGallery)
                    .padding(vertical = 12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.PhotoLibrary,
                    contentDescription = null,
                    tint = colors.accentSecondary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Gallery / Files",
                    color = colors.textPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.accentPrimary)
                    .clickable(onClick = onApply)
                    .padding(vertical = 12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = colors.chipSelectedText,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Apply Wallpaper",
                    color = colors.chipSelectedText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
