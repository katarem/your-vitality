package com.katarem.yourvitality.food

import com.katarem.yourvitality.domain.food.FoodImageClassifier

/**
 * Stands in for a LiteRT model with the given input size and class count, whose native library cannot load on the Robolectric host JVM: answers every image
 * with [probabilities] and keeps the last image it was given, so tests see exactly what the model would receive.
 */
class FakeFoodImageClassifier(
    override val inputSize: Int,
    private val classCount: Int,
) : FoodImageClassifier {
    /** Indexed by class, as the real model returns them; nothing recognised until a test sets it. */
    @Volatile
    var probabilities: FloatArray = FloatArray(classCount)

    @Volatile
    var lastInput: ByteArray? = null
        private set

    override fun classify(rgb: ByteArray): FloatArray {
        lastInput = rgb.copyOf()
        return probabilities.copyOf()
    }

    /** Sets the probabilities of the given classes; every other class gets 0. */
    fun answer(vararg classes: Pair<Int, Float>) {
        probabilities = FloatArray(classCount).also { scores -> classes.forEach { (index, p) -> scores[index] = p } }
    }

    companion object {
        /** The AIY food model: 192 x 192 RGB input, 2024 classes (class 0 is the background). */
        fun dishes() = FakeFoodImageClassifier(inputSize = 192, classCount = 2024)

        /** EfficientNet-Lite2: 260 x 260 RGB input, the 1000 ImageNet classes. */
        fun everydayFoods() = FakeFoodImageClassifier(inputSize = 260, classCount = 1000)
    }
}
