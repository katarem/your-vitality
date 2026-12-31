package com.katarem.yourvitality.data.food.pro

import android.graphics.Bitmap
import android.net.Uri
import com.google.ai.edge.litertlm.LiteRtLmJniException
import com.katarem.yourvitality.data.food.FoodPhotoReader
import com.katarem.yourvitality.domain.food.FoodNameLanguage
import com.katarem.yourvitality.domain.food.FoodPhoto
import com.katarem.yourvitality.domain.food.FoodRecognition
import com.katarem.yourvitality.domain.food.FoodRecognizer
import com.katarem.yourvitality.domain.food.FoodSearchProvider
import com.katarem.yourvitality.domain.food.pro.ProFoodAnswer
import com.katarem.yourvitality.domain.food.pro.VisionFoodDescriber
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.IOException

/**
 * Recognises a photo with the downloaded vision-language model: the centered square of the photo, as a JPEG, is
 * described in English and the answer is matched against the food list (see [ProFoodAnswer]). A temporary photo is
 * deleted afterwards, whatever the outcome. Nothing leaves the phone.
 */
class AndroidProFoodRecognizer(
    private val photos: FoodPhotoReader,
    private val describer: VisionFoodDescriber,
    private val foodSearchProvider: FoodSearchProvider,
    private val dispatcher: CoroutineDispatcher,
) : FoodRecognizer {
    override suspend fun recognize(photo: FoodPhoto): FoodRecognition {
        val uri = Uri.parse(photo.uri)
        try {
            return withContext(dispatcher) { recognizeOnDevice(uri) }
        } finally {
            // Also when recognising was cancelled before it started, so a camera photo never outlives its use.
            if (photo.isTemporary) withContext(NonCancellable + dispatcher) { photos.deleteTemporaryPhoto(uri) }
        }
    }

    // A photo that cannot be read or a model that cannot run is reported as Failed; there is no logger to report to.
    @Suppress("SwallowedException")
    private suspend fun recognizeOnDevice(uri: Uri): FoodRecognition =
        try {
            val square = photos.readCenteredSquare(uri)
            if (square == null) {
                FoodRecognition.Failed
            } else {
                val answer = describer.describe(square.toJpeg(), ProFoodAnswer.PROMPT)
                val search = foodSearchProvider.search(FoodNameLanguage.ENGLISH)
                val suggestions = ProFoodAnswer.toSuggestions(ProFoodAnswer.parse(answer), search)
                if (suggestions.isEmpty()) {
                    FoodRecognition.NothingRecognized
                } else {
                    FoodRecognition.Recognized(suggestions)
                }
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
            FoodRecognition.Failed
        } catch (error: IllegalStateException) {
            FoodRecognition.Failed
        } catch (error: LiteRtLmJniException) {
            // The model could not load or answer, e.g. it was deleted or the device cannot run it.
            FoodRecognition.Failed
        }

    private fun Bitmap.toJpeg(): ByteArray {
        val scaled = Bitmap.createScaledBitmap(this, MODEL_SIDE_PX, MODEL_SIDE_PX, true)
        return ByteArrayOutputStream().use { output ->
            scaled.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, output)
            output.toByteArray()
        }
    }

    private companion object {
        /** The side the model sees the photo at; larger images only cost time and memory. */
        const val MODEL_SIDE_PX = 448
        const val JPEG_QUALITY = 90
    }
}
