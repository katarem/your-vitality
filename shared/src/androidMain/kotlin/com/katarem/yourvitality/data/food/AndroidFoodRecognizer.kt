package com.katarem.yourvitality.data.food

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import com.katarem.yourvitality.domain.food.FoodImageClassifier
import com.katarem.yourvitality.domain.food.FoodPhoto
import com.katarem.yourvitality.domain.food.FoodRecognition
import com.katarem.yourvitality.domain.food.FoodRecognizer
import com.katarem.yourvitality.domain.food.FoodSuggestions
import com.katarem.yourvitality.domain.food.ModelImage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.IOException

/**
 * Recognises a photo on the device: decodes it at a reduced size, crops its centered square, scales it to the model
 * input and runs the [classifier]. A temporary photo is deleted afterwards, whatever the outcome. Nothing leaves the
 * phone.
 */
class AndroidFoodRecognizer(
    private val contentResolver: ContentResolver,
    private val classifier: FoodImageClassifier,
    private val catalog: BundledDishCatalog,
    private val dispatcher: CoroutineDispatcher,
) : FoodRecognizer {
    // The classifier runs one image at a time.
    private val classifierMutex = Mutex()

    override suspend fun recognize(photo: FoodPhoto): FoodRecognition {
        val uri = Uri.parse(photo.uri)
        try {
            return withContext(dispatcher) { recognizeOnDevice(uri) }
        } finally {
            // Also when recognising was cancelled before it started, so a camera photo never outlives its use.
            if (photo.isTemporary) withContext(NonCancellable + dispatcher) { deleteTemporaryPhoto(uri) }
        }
    }

    // A photo that cannot be read or a model that cannot run is reported as Failed; there is no logger to report to.
    @Suppress("SwallowedException")
    private suspend fun recognizeOnDevice(uri: Uri): FoodRecognition =
        try {
            val rgb = readModelInput(uri)
            if (rgb == null) {
                FoodRecognition.Failed
            } else {
                val probabilities = classifierMutex.withLock { classifier.classify(rgb) }
                FoodSuggestions.from(probabilities, catalog.load())
            }
        } catch (cancellation: CancellationException) {
            // A CancellationException is an IllegalStateException: it must stop the work, not report Failed.
            throw cancellation
        } catch (error: IOException) {
            FoodRecognition.Failed
        } catch (error: SecurityException) {
            // The permission to read the picked photo was revoked.
            FoodRecognition.Failed
        } catch (error: IllegalArgumentException) {
            // LiteRT rejects the input or the model.
            FoodRecognition.Failed
        } catch (error: IllegalStateException) {
            FoodRecognition.Failed
        }

    /** The photo as model input, or `null` if it is not a readable image. */
    private fun readModelInput(uri: Uri): ByteArray? {
        val photo = decode(uri) ?: return null
        val square = ModelImage.centerSquare(photo.width, photo.height)
        val cropped = Bitmap.createBitmap(photo, square.left, square.top, square.side, square.side)
        val size = classifier.inputSize
        val scaled = Bitmap.createScaledBitmap(cropped, size, size, true)
        val pixels = IntArray(size * size)
        scaled.getPixels(pixels, 0, size, 0, 0, size, size)
        return ModelImage.rgbBytes(pixels)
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
                        inSampleSize =
                            sampleSize(bounds.outWidth, bounds.outHeight)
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

    // The photo was only taken to be recognised; a failed delete leaves it in the cache, which the next photo clears.
    @Suppress("SwallowedException")
    private fun deleteTemporaryPhoto(uri: Uri) {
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
