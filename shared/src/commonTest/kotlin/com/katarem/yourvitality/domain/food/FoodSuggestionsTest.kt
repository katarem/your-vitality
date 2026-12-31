package com.katarem.yourvitality.domain.food

import com.katarem.yourvitality.domain.food.FoodSuggestions.ModelOutput
import kotlin.test.Test
import kotlin.test.assertEquals

class FoodSuggestionsTest {
    private val dishes =
        FoodCatalog(
            listOf(
                FoodCatalog.Entry(applePieDish, setOf(233)),
                FoodCatalog.Entry(blackRiceDish, setOf(1176)),
                FoodCatalog.Entry(paellaDish, setOf(1660)),
                FoodCatalog.Entry(Food(100, "Dish", "Plato"), setOf(3)),
            ),
        )
    private val cortado = Food(35, "Cortado coffee", "Café cortado")
    private val banana = Food(105, "Banana", "Plátano")
    private val everydayFoods =
        FoodCatalog(
            listOf(
                FoodCatalog.Entry(milkCoffee, setOf(504, 967, 968)),
                FoodCatalog.Entry(blackCoffee, setOf(504, 967, 968)),
                FoodCatalog.Entry(cortado, setOf(504, 967, 968)),
                FoodCatalog.Entry(banana, setOf(954)),
                FoodCatalog.Entry(Food(40, "Carrot", "Zanahoria"), emptySet()),
            ),
        )

    @Test
    fun suggestsTheThreeMostLikelyDishesMostLikelyFirst() {
        val recognition = suggest(dishes = classes(233 to 0.15f, 1176 to 0.2f, 1660 to 0.4f, 3 to 0.12f))

        assertRecognized(recognition, paellaDish to 0.4f, blackRiceDish to 0.2f, applePieDish to 0.15f)
    }

    @Test
    fun aCoffeeIsRecognisedByAllItsClassesTogetherAndOffersItsVariantsInCatalogOrder() {
        // None of the classes is likely enough by itself.
        val recognition = suggest(everydayFoods = classes(504 to 0.125f, 967 to 0.125f, 968 to 0.125f))

        assertRecognized(recognition, milkCoffee to 0.375f, blackCoffee to 0.375f, cortado to 0.375f)
    }

    @Test
    fun neitherEverydayFoodsNorCoffeeVariantsPushOutOtherFoods() {
        val recognition =
            suggest(
                dishes = classes(233 to 0.15f, 1176 to 0.2f, 1660 to 0.4f),
                everydayFoods = classes(967 to 0.5f, 954 to 0.3f),
            )

        assertRecognized(
            recognition,
            milkCoffee to 0.5f,
            blackCoffee to 0.5f,
            cortado to 0.5f,
            paellaDish to 0.4f,
            banana to 0.3f,
            blackRiceDish to 0.2f,
            applePieDish to 0.15f,
        )
    }

    @Test
    fun skipsBackgroundAndClassesWithoutAFood() {
        // Class 0 is the background and class 12 has no name: neither is in the catalog.
        val recognition =
            suggest(dishes = classes(0 to 0.6f, 12 to 0.25f, 1660 to 0.1f), everydayFoods = classes(923 to 0.9f))

        assertRecognized(recognition, paellaDish to 0.1f)
    }

    @Test
    fun nothingIsRecognisedBelowTheMinimumConfidenceOfEachModel() {
        val recognition =
            suggest(dishes = classes(0 to 0.5f, 1660 to 0.09f, 233 to 0.08f), everydayFoods = classes(954 to 0.14f))

        assertEquals(FoodRecognition.NothingRecognized, recognition)
    }

    private fun suggest(
        dishes: FloatArray = classes(),
        everydayFoods: FloatArray = classes(),
    ): FoodRecognition =
        FoodSuggestions.from(ModelOutput(dishes, this.dishes), ModelOutput(everydayFoods, this.everydayFoods))

    private fun assertRecognized(
        recognition: FoodRecognition,
        vararg foods: Pair<Food, Float>,
    ) {
        assertEquals(FoodRecognition.Recognized(foods.map { (food, p) -> FoodSuggestion(food, p) }), recognition)
    }

    private fun classes(vararg classes: Pair<Int, Float>): FloatArray =
        FloatArray(MODEL_CLASSES).also { scores -> classes.forEach { (index, score) -> scores[index] = score } }

    private companion object {
        const val MODEL_CLASSES = 2024
    }
}
