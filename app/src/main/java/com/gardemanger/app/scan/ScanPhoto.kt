package com.gardemanger.app.scan

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.exifinterface.media.ExifInterface
import java.io.ByteArrayOutputStream
import java.io.File

internal fun decodeScanBitmap(file: File, maxEdge: Int = 1600): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.absolutePath, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    val decoded = BitmapFactory.decodeFile(
        file.absolutePath,
        BitmapFactory.Options().apply { inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight, maxEdge) },
    ) ?: return null
    return rotateByExif(decoded, file)
}

internal fun encodeScanJpeg(source: Bitmap): ByteArray? {
    var scale = 1f
    var quality = 82
    repeat(8) {
        val bitmap = if (scale == 1f) source else source.scaled(scale) ?: return null
        try {
            val bytes = ByteArrayOutputStream().use { out ->
                if (!bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)) return null
                out.toByteArray()
            }
            if (fitsScanPayload(bytes.size)) return bytes
        } finally {
            if (bitmap !== source) bitmap.recycle()
        }
        if (quality > 52) quality -= 10 else scale *= 0.72f
        if (scale < 0.15f) return null
    }
    return null
}

private fun sampleSize(width: Int, height: Int, maxEdge: Int): Int {
    var sample = 1
    var wide = width
    var high = height
    while (wide / 2 >= maxEdge || high / 2 >= maxEdge) {
        wide /= 2
        high /= 2
        sample *= 2
    }
    return sample.coerceAtLeast(1)
}

private fun rotateByExif(bitmap: Bitmap, file: File): Bitmap {
    val orientation = runCatching {
        ExifInterface(file.absolutePath).getAttributeInt(
            ExifInterface.TAG_ORIENTATION,
            ExifInterface.ORIENTATION_NORMAL,
        )
    }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
    val degrees = when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
        else -> return bitmap
    }
    val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, Matrix().apply { postRotate(degrees) }, true)
    if (rotated !== bitmap) bitmap.recycle()
    return rotated
}

private fun Bitmap.scaled(scale: Float): Bitmap? {
    val targetWidth = (width * scale).toInt().coerceAtLeast(1)
    val targetHeight = (height * scale).toInt().coerceAtLeast(1)
    if (targetWidth == width && targetHeight == height) return this
    return Bitmap.createScaledBitmap(this, targetWidth, targetHeight, true)
}
