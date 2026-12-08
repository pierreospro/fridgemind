package com.gardemanger.app

import org.junit.Assert.assertEquals
import org.junit.Test

class BitmapDecodeTest {
    @Test
    fun sampleSizeStaysOneWhenTheImageAlreadyFits() {
        assertEquals(1, calculateInSampleSize(200, 180, 256, 256))
        assertEquals(1, calculateInSampleSize(0, 4000, 256, 256))
    }

    @Test
    fun sampleSizeIsTheLargestPowerOfTwoThatKeepsBothEdgesAtTheRequest() {
        assertEquals(2, calculateInSampleSize(1000, 800, 256, 256))
        assertEquals(16, calculateInSampleSize(4096, 4096, PRODUCT_IMAGE_MAX_PX, PRODUCT_IMAGE_MAX_PX))
    }

    @Test
    fun boundedSizeScalesTheLongestEdgeAndLeavesSmallImagesAlone() {
        assertEquals(256 to 128, boundedBitmapSize(1000, 500, 256))
        assertEquals(256 to 256, boundedBitmapSize(4000, 4000, 256))
        assertEquals(200 to 100, boundedBitmapSize(200, 100, 256))
        assertEquals(0 to 0, boundedBitmapSize(0, 100, 256))
    }
}
