package com.katarem.yourvitality.data.food

import android.graphics.Bitmap
import android.net.Uri
import com.katarem.yourvitality.domain.food.FoodImageClassifier
import com.katarem.yourvitality.domain.food.FoodPhoto
import com.katarem.yourvitality.domain.food.FoodRecognition
import com.katarem.yourvitality.domain.food.FoodRecognizer
import com.katarem.yourvitality.domain.food.FoodSuggestions
import com.katarem.yourvitality.domain.food.FoodSuggestions.ModelOutput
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
 * inputs and runs both models: [dishClassifier] for prepared dishes and [everydayClassifier] for drinks, fruit
 * and other everyday foods. A temporary photo is deleted afterwards, whatever the outcome. Nothing leaves the phone.
 */
class AndroidFoodRecognizer(
    private val photos: FoodPhotoReader,
    private val dishClassifier: FoodImageClassifier,
    private val everydayClassifier: FoodImageClassifier,
    private val catalogs: BundledFoodCatalogs,
    private val dispatcher: CoroutineDispatcher,
) : FoodRecognizer {
    // The classifiers run one image at a time.
    private val classifierMutex = Mutex()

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
                classifierMutex.withLock {
                    FoodSuggestions.from(
                        dishes = ModelOutput(dishClassifier.classify(square), catalogs.dishes()),
                        everydayFoods = ModelOutput(everydayClassifier.classify(square), catalogs.everydayFoods()),
                    )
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
            // LiteRT rejects the input or a model.
            FoodRecognition.Failed
        } catch (error: IllegalStateException) {
            FoodRecognition.Failed
        }

    private fun FoodImageClassifier.classify(square: Bitmap): FloatArray {
        val scaled = Bitmap.createScaledBitmap(square, inputSize, inputSize, true)
        val pixels = IntArray(inputSize * inputSize)
        scaled.getPixels(pixels, 0, inputSize, 0, 0, inputSize, inputSize)
        return classify(ModelImage.rgbBytes(pixels))
    }
}
