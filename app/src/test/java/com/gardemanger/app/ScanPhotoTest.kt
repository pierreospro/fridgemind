package com.gardemanger.app

import android.graphics.Bitmap
import com.gardemanger.app.scan.encodeScanJpeg
import com.gardemanger.app.scan.fitsScanPayload
import java.util.Random
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class ScanPhotoTest {
    @Test
    fun noisyPhotoIsCompressedUnderTheUploadLimit() {
        val width = 1800
        val height = 1400
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val random = Random(7)
        val row = IntArray(width)
        for (y in 0 until height) {
            for (x in 0 until width) row[x] = random.nextInt()
            bitmap.setPixels(row, 0, width, 0, y, width, 1)
        }
        val bytes = encodeScanJpeg(bitmap)
        bitmap.recycle()
        assertNotNull(bytes)
        assertTrue(fitsScanPayload(bytes!!.size))
    }
}
