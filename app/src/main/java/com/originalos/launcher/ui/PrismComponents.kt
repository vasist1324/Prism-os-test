package com.originalos.launcher.ui

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.drawable.Drawable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp
import com.originalos.launcher.ui.theme.LocalPrismColors

@Composable
fun PrismBrandMark(modifier: Modifier = Modifier) {
    val colors = LocalPrismColors.current
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val leftFacet = Path().apply {
            moveTo(w * 0.5f, 0f)
            lineTo(0f, h * 0.65f)
            lineTo(w * 0.5f, h)
            close()
        }
        val rightFacet = Path().apply {
            moveTo(w * 0.5f, 0f)
            lineTo(w, h * 0.65f)
            lineTo(w * 0.5f, h)
            close()
        }
        drawPath(leftFacet, color = colors.accentPrimary)
        drawPath(rightFacet, color = colors.accentSecondary)
    }
}

@Composable
fun AppIconTile(drawable: Drawable?, sizeDp: Int) {
    val colors = LocalPrismColors.current
    val bitmap = remember(drawable) { drawable?.toBitmapSafe() }
    if (bitmap != null) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = null,
            modifier = Modifier
                .size(sizeDp.dp)
                .clip(RoundedCornerShape(11.dp))
        )
    } else {
        Box(
            modifier = Modifier
                .size(sizeDp.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(colors.accentSecondary.copy(alpha = 0.2f))
                .border(1.dp, colors.border, RoundedCornerShape(11.dp))
        )
    }
}

private fun Drawable.toBitmapSafe(sizePx: Int = 128): Bitmap {
    val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bmp)
    setBounds(0, 0, canvas.width, canvas.height)
    draw(canvas)
    return bmp
}
