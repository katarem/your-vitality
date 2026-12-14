package com.katarem.yourvitality.domain.food

import kotlin.test.Test
import kotlin.test.assertEquals

class FoodSuggestionsTest {
    private val catalog = DishCatalog(listOf(applePieDish, blackRiceDish, paellaDish, dish(classIndex = 3), dish(5)))

    @Test
    fun suggestsTheThreeMostLikelyDishesMostLikelyFirst() {
        val probabilities = probabilities(233 to 0.15f, 1176 to 0.2f, 1660 to 0.4f, 3 to 0.12f, 5 to 0.11f)

        val recognition = FoodSuggestions.from(probabilities, catalog)

        assertEquals(
            FoodRecognition.Recognized(
                listOf(
                    FoodSuggestion(paellaDish, 0.4f),
                    FoodSuggestion(blackRiceDish, 0.2f),
                    FoodSuggestion(applePieDish, 0.15f),
                ),
            ),
            recognition,
        )
    }

    @Test
    fun skipsBackgroundAndClassesWithoutADish() {
        // Class 0 is the background and class 12 has no name: neither is in the catalog.
        val probabilities = probabilities(0 to 0.6f, 12 to 0.25f, 1660 to 0.1f)

        val recognition = FoodSuggestions.from(probabilities, catalog)

        assertEquals(FoodRecognition.Recognized(listOf(FoodSuggestion(paellaDish, 0.1f))), recognition)
    }

    @Test
    fun nothingIsRecognisedBelowTheMinimumConfidence() {
        val probabilities = probabilities(0 to 0.5f, 1660 to 0.09f, 233 to 0.08f)

        assertEquals(FoodRecognition.NothingRecognized, FoodSuggestions.from(probabilities, catalog))
    }

    private fun probabilities(vararg classes: Pair<Int, Float>): FloatArray =
        FloatArray(MODEL_CLASSES).also { scores -> classes.forEach { (index, score) -> scores[index] = score } }

    private fun dish(classIndex: Int) =
        Dish(classIndex, kcalPerServing = 100, englishName = "Dish", spanishName = "Plato")

    private companion object {
        const val MODEL_CLASSES = 2024
    }
}
