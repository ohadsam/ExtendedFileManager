package com.efm.filemanager.data.preview

import org.junit.Assert.assertEquals
import org.junit.Test

class ImageCropMathTest {
    @Test
    fun `no zoom or pan crops the full bitmap`() {
        val rect =
            visibleBitmapRegion(
                bitmapSize = PixelSize(1000, 500),
                viewportSize = PixelSize(1000, 1000),
                transform = ViewTransform(userScale = 1f, offsetX = 0f, offsetY = 0f),
            )
        assertEquals(CropRect(0, 0, 1000, 500), rect)
    }

    @Test
    fun `zooming in crops to the centered visible region`() {
        val rect =
            visibleBitmapRegion(
                bitmapSize = PixelSize(1000, 1000),
                viewportSize = PixelSize(1000, 1000),
                transform = ViewTransform(userScale = 2f, offsetX = 0f, offsetY = 0f),
            )
        assertEquals(CropRect(250, 250, 750, 750), rect)
    }

    @Test
    fun `panning shifts the visible region`() {
        val rect =
            visibleBitmapRegion(
                bitmapSize = PixelSize(1000, 1000),
                viewportSize = PixelSize(1000, 1000),
                transform = ViewTransform(userScale = 2f, offsetX = 100f, offsetY = 0f),
            )
        assertEquals(CropRect(200, 250, 700, 750), rect)
    }

    @Test
    fun `region is clamped to the bitmap bounds when zoomed out past the image edge`() {
        val rect =
            visibleBitmapRegion(
                bitmapSize = PixelSize(100, 100),
                viewportSize = PixelSize(1000, 1000),
                transform = ViewTransform(userScale = 1f, offsetX = 0f, offsetY = 0f),
            )
        assertEquals(CropRect(0, 0, 100, 100), rect)
    }

    @Test
    fun `a zero-size viewport falls back to the full bitmap instead of dividing by zero`() {
        val rect =
            visibleBitmapRegion(
                bitmapSize = PixelSize(100, 100),
                viewportSize = PixelSize(0, 0),
                transform = ViewTransform(userScale = 1f, offsetX = 0f, offsetY = 0f),
            )
        assertEquals(CropRect(0, 0, 100, 100), rect)
    }
}
