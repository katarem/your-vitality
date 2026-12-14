package com.katarem.yourvitality.food

import com.katarem.yourvitality.domain.food.FoodImageClassifier

/**
 * Stands in for the LiteRT model, whose native library cannot load on the Robolectric host JVM: answers every image
 * with [probabilities] and keeps the last image it was given, so tests see exactly what the model would receive.
 */
class FakeFoodImageClassifier : FoodImageClassifier {
    override val inputSize: Int = MODEL_INPUT_SIZE

    /** Indexed by class, as the real model returns them; nothing recognised until a test sets it. */
    @Volatile
    var probabilities: FloatArray = FloatArray(MODEL_CLASSES)

    @Volatile
    var lastInput: ByteArray? = null
        private set

    override fun classify(rgb: ByteArray): FloatArray {
        lastInput = rgb.copyOf()
        return probabilities.copyOf()
    }

    /** Sets the probabilities of the given classes; every other class gets 0. */
    fun answer(vararg classes: Pair<Int, Float>) {
        probabilities = FloatArray(MODEL_CLASSES).also { scores -> classes.forEach { (index, p) -> scores[index] = p } }
    }

    companion object {
        /** The AIY food model: 192 x 192 RGB input, 2024 classes (class 0 is the background). */
        const val MODEL_INPUT_SIZE = 192
        const val MODEL_CLASSES = 2024
    }
}
