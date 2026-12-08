package com.gardemanger.app

import android.graphics.Bitmap
import android.graphics.BitmapFactory

/**
 * Longest edge kept for an inventory thumbnail.
 * The row avatar is 46dp, which is 184px at xxxhdpi. 256px leaves a little headroom
 * without decoding a full generated image into the list.
 */
internal const val PRODUCT_IMAGE_MAX_PX = 256

internal fun calculateInSampleSize(width: Int, height: Int, reqWidth: Int, reqHeight: Int): Int {
    if (width <= 0 || height <= 0 || reqWidth <= 0 || reqHeight <= 0) return 1
    var inSampleSize = 1
    if (height > reqHeight || width > reqWidth) {
        val halfHeight = height / 2
        val halfWidth = width / 2
        while (halfHeight / inSampleSize >= reqHeight && halfWidth / inSampleSize >= reqWidth) {
            inSampleSize *= 2
        }
    }
    return inSampleSize
}

internal fun boundedBitmapSize(width: Int, height: Int, maxPx: Int): Pair<Int, Int> {
    if (width <= 0 || height <= 0 || maxPx <= 0) return 0 to 0
    val longest = maxOf(width, height)
    if (longest <= maxPx) return width to height
    val scale = maxPx.toFloat() / longest.toFloat()
    return (width * scale).toInt().coerceAtLeast(1) to (height * scale).toInt().coerceAtLeast(1)
}

internal fun decodeBoundedBitmap(path: String, maxPx: Int = PRODUCT_IMAGE_MAX_PX): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    val options = BitmapFactory.Options().apply {
        inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxPx, maxPx)
        inPreferredConfig = Bitmap.Config.ARGB_8888
        inScaled = false
    }
    val decoded = BitmapFactory.decodeFile(path, options) ?: return null
    val (targetWidth, targetHeight) = boundedBitmapSize(decoded.width, decoded.height, maxPx)
    if (targetWidth == decoded.width && targetHeight == decoded.height) return decoded
    val scaled = Bitmap.createScaledBitmap(decoded, targetWidth, targetHeight, true)
    if (scaled != decoded) decoded.recycle()
    return scaled
}
