package com.katarem.yourvitality.domain.food

/** Recognises the food in a photo on the device. Main-safe: implementations move the work off the caller's thread. */
fun interface FoodRecognizer {
    suspend fun recognize(photo: FoodPhoto): FoodRecognition
}

/** What recognising a photo found. */
sealed interface FoodRecognition {
    /** The most likely foods, most confident first; never empty. */
    data class Recognized(
        val suggestions: List<FoodSuggestion>,
    ) : FoodRecognition

    /** No food reached the minimum confidence. */
    data object NothingRecognized : FoodRecognition

    /** The photo could not be read or the model could not run. */
    data object Failed : FoodRecognition
}

/** A [food] the photo may show, with the [confidence] of the model from 0 to 1. */
data class FoodSuggestion(
    val food: Food,
    val confidence: Float,
)
