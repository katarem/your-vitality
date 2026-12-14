package com.katarem.yourvitality.domain.food

/** Recognises the dish in a photo on the device. Main-safe: implementations move the work off the caller's thread. */
fun interface FoodRecognizer {
    suspend fun recognize(photo: FoodPhoto): FoodRecognition
}

/** What recognising a photo found. */
sealed interface FoodRecognition {
    /** The most likely dishes, most confident first; never empty. */
    data class Recognized(
        val suggestions: List<FoodSuggestion>,
    ) : FoodRecognition

    /** No dish reached the minimum confidence. */
    data object NothingRecognized : FoodRecognition

    /** The photo could not be read or the model could not run. */
    data object Failed : FoodRecognition
}

/** A dish the photo may show, with the model's [confidence] from 0 to 1. */
data class FoodSuggestion(
    val dish: Dish,
    val confidence: Float,
)
