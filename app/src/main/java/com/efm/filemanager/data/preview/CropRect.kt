package com.efm.filemanager.data.preview

/** A pixel-space crop rectangle into a decoded bitmap -- always at least 1x1, never inverted. */
internal data class CropRect(
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int,
) {
    val width: Int get() = (right - left).coerceAtLeast(1)
    val height: Int get() = (bottom - top).coerceAtLeast(1)
}

/** A width/height in pixels -- shared by a decoded bitmap's own size and its on-screen viewport. */
internal data class PixelSize(
    val width: Int,
    val height: Int,
) {
    val isEmpty: Boolean get() = width <= 0 || height <= 0
}

/** The pinch-zoom/pan state [visibleBitmapRegion] inverts, on top of `ContentScale.Fit`'s own base scale. */
internal data class ViewTransform(
    val userScale: Float,
    val offsetX: Float,
    val offsetY: Float,
)

/**
 * The region of a [bitmapSize] bitmap that is currently visible inside a [viewportSize] viewport,
 * given the same `ContentScale.Fit`-then-pinch-zoom-then-pan [transform] Preview's own image
 * gesture already applies (its user scale/offset stacked on top of the `Fit` base scale, both
 * centered on the viewport). This is Preview's "crop to view" action: whatever the user already
 * framed by pinch/pan *is* the crop, so there's no separate drag-handle crop UI to build and get right.
 */
internal fun visibleBitmapRegion(
    bitmapSize: PixelSize,
    viewportSize: PixelSize,
    transform: ViewTransform,
): CropRect {
    if (viewportSize.isEmpty || bitmapSize.isEmpty || transform.userScale <= 0f) {
        return CropRect(0, 0, bitmapSize.width, bitmapSize.height)
    }
    val fitScale = minOf(viewportSize.width.toFloat() / bitmapSize.width, viewportSize.height.toFloat() / bitmapSize.height)
    val totalScale = fitScale * transform.userScale
    val centerX = viewportSize.width / 2f + transform.offsetX
    val centerY = viewportSize.height / 2f + transform.offsetY
    val left = (0f - centerX) / totalScale + bitmapSize.width / 2f
    val right = (viewportSize.width - centerX) / totalScale + bitmapSize.width / 2f
    val top = (0f - centerY) / totalScale + bitmapSize.height / 2f
    val bottom = (viewportSize.height - centerY) / totalScale + bitmapSize.height / 2f
    return CropRect(
        left = left.coerceIn(0f, bitmapSize.width.toFloat()).toInt(),
        top = top.coerceIn(0f, bitmapSize.height.toFloat()).toInt(),
        right = right.coerceIn(0f, bitmapSize.width.toFloat()).toInt(),
        bottom = bottom.coerceIn(0f, bitmapSize.height.toFloat()).toInt(),
    )
}
