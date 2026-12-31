package com.katarem.yourvitality.domain.food

/** Turns the probabilities of the two on-device models into what the user is offered. */
object FoodSuggestions {
    /** At most this many recognitions are suggested from each model; foods it cannot tell apart count as one. */
    const val MAX_RECOGNITIONS_PER_MODEL = 3

    /** Dishes below this probability are not suggested. */
    const val MIN_DISH_CONFIDENCE = 0.10f

    /**
     * Everyday foods below this probability are not suggested. Higher than for dishes: on photos of dishes the everyday
     * model often gives a cup or a mug a little over 10% (see ADR 0004).
     */
    const val MIN_EVERYDAY_CONFIDENCE = 0.15f

    /**
     * The most likely [dishes] and [everydayFoods], most likely first. Each model keeps its own places, so neither can
     * push out what the other recognised. [FoodRecognition.NothingRecognized] if no food is likely enough.
     */
    fun from(
        dishes: ModelOutput,
        everydayFoods: ModelOutput,
    ): FoodRecognition {
        val suggestions =
            (dishes.mostLikely(MIN_DISH_CONFIDENCE) + everydayFoods.mostLikely(MIN_EVERYDAY_CONFIDENCE))
                .sortedByDescending { it.confidence }
        return if (suggestions.isEmpty()) FoodRecognition.NothingRecognized else FoodRecognition.Recognized(suggestions)
    }

    private fun ModelOutput.mostLikely(minConfidence: Float): List<FoodSuggestion> =
        catalog.entries
            .groupBy { it.classIndexes }
            .mapValues { (classIndexes, _) -> confidenceOf(classIndexes) }
            .filterValues { it >= minConfidence }
            .entries
            .sortedByDescending { (_, confidence) -> confidence }
            .take(MAX_RECOGNITIONS_PER_MODEL)
            .flatMap { (classIndexes, confidence) ->
                catalog.entries.filter { it.classIndexes == classIndexes }.map { FoodSuggestion(it.food, confidence) }
            }

    /** Quantized probabilities may add up to slightly more than 1. */
    private fun ModelOutput.confidenceOf(classIndexes: Set<Int>): Float =
        classIndexes
            .fold(0f) { sum, classIndex -> sum + probabilities[classIndex] }
            .coerceAtMost(1f)

    /** The [probabilities] a model gave to its classes and the [catalog] of the foods they stand for. */
    class ModelOutput(
        val probabilities: FloatArray,
        val catalog: FoodCatalog,
    )
}
