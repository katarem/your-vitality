package com.katarem.yourvitality.data.food

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import com.katarem.yourvitality.domain.food.ModelImage

/**
 * Reads the photos the food recognisers look at: the centered square of the photo, decoded at a reduced size, and the
 * deletion of the photos that were taken only to be recognised.
 */
class FoodPhotoReader(
    private val contentResolver: ContentResolver,
) {
    /** The part of the photo the models see, or `null` if it is not a readable image. */
    fun readCenteredSquare(uri: Uri): Bitmap? {
        val photo = decode(uri) ?: return null
        val square = ModelImage.centerSquare(photo.width, photo.height)
        return Bitmap.createBitmap(photo, square.left, square.top, square.side, square.side)
    }

    /**
     * Decodes at the largest power-of-two reduction that keeps at least [MIN_DECODED_SIDE] pixels on the short side, so
     * a 12 MP photo never fills the memory. From Android 9 the photo is also turned upright as its EXIF data says.
     */
    private fun decode(uri: Uri): Bitmap? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.setTargetSampleSize(sampleSize(info.size.width, info.size.height))
                // Hardware bitmaps cannot hand their pixels to the model.
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
        } else {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                null
            } else {
                val options =
                    BitmapFactory.Options().apply {
                        inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight)
                    }
                contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
            }
        }

    private fun sampleSize(
        width: Int,
        height: Int,
    ): Int {
        var sampleSize = 1
        while (minOf(width, height) / (sampleSize * 2) >= MIN_DECODED_SIDE) sampleSize *= 2
        return sampleSize
    }

    /**
     * Deletes a photo taken only to be recognised. A failed delete is left alone: the cache directory is cleared before
     * the next photo is taken.
     */
    @Suppress("SwallowedException")
    fun deleteTemporaryPhoto(uri: Uri) {
        try {
            contentResolver.delete(uri, null, null)
        } catch (error: SecurityException) {
            // Nothing else to do: the cache directory is cleared before the next photo is taken.
        } catch (error: IllegalArgumentException) {
            // Same as above.
        }
    }

    private companion object {
        const val MIN_DECODED_SIDE = 384
    }
}
