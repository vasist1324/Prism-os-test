package com.originalos.launcher.data

/** Pixel bounds requested for a real Android task window. */
data class PixelBounds(val left: Int, val top: Int, val right: Int, val bottom: Int)

/** Computes a centered starting window without depending on any Android UI classes. */
fun centeredWindowBounds(displayWidth: Int, displayHeight: Int): PixelBounds {
    require(displayWidth > 0 && displayHeight > 0) { "Display dimensions must be positive" }

    val width = (displayWidth * 0.68f).toInt().coerceAtLeast(1)
    val height = (displayHeight * 0.78f).toInt().coerceAtLeast(1)
    val left = (displayWidth - width) / 2
    val top = (displayHeight - height) / 2
    return PixelBounds(left, top, left + width, top + height)
}
