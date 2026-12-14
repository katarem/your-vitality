package com.katarem.yourvitality.domain.food

/**
 * The on-device food model. [classify] takes a square RGB image of [inputSize] pixels a side, three bytes per pixel
 * row by row, and returns the probability of every class of the model, indexed by class. It blocks while the model
 * runs and is not thread-safe: callers run it off the main thread, one image at a time.
 */
interface FoodImageClassifier {
    val inputSize: Int

    fun classify(rgb: ByteArray): FloatArray
}
