package com.katarem.yourvitality.domain.food

/** Turns the model's class probabilities into what the user is offered. */
object FoodSuggestions {
    /** At most this many dishes are suggested. */
    const val MAX_SUGGESTIONS = 3

    /** Dishes below this probability are not suggested. */
    const val MIN_CONFIDENCE = 0.10f

    /**
     * The [MAX_SUGGESTIONS] most likely dishes of the [catalog] with at least [MIN_CONFIDENCE], most likely first;
     * classes without a dish (background, unnamed) are skipped. [FoodRecognition.NothingRecognized] if none is left.
     */
    fun from(
        probabilities: FloatArray,
        catalog: DishCatalog,
    ): FoodRecognition {
        val suggestions =
            probabilities
                .withIndex()
                .filter { (_, probability) -> probability >= MIN_CONFIDENCE }
                .mapNotNull { (classIndex, probability) ->
                    catalog[classIndex]?.let { FoodSuggestion(it, probability) }
                }.sortedByDescending { it.confidence }
                .take(MAX_SUGGESTIONS)
        return if (suggestions.isEmpty()) FoodRecognition.NothingRecognized else FoodRecognition.Recognized(suggestions)
    }
}
