package com.efm.filemanager.data.preview

import org.junit.Assert.assertEquals
import org.junit.Test

class ImageEditRepositoryTest {
    @Test
    fun `image already within the cap needs no downsampling`() {
        assertEquals(1, computeInSampleSize(1024, 768, 2048))
    }

    @Test
    fun `oversized image is downsampled by the next power of two`() {
        assertEquals(8, computeInSampleSize(9000, 3000, 2048))
    }

    @Test
    fun `degenerate dimensions fall back to no downsampling`() {
        assertEquals(1, computeInSampleSize(0, 0, 2048))
    }
}
