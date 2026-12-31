package com.katarem.yourvitality.domain.food.pro

import com.katarem.yourvitality.domain.food.Food
import com.katarem.yourvitality.domain.food.FoodNameLanguage
import com.katarem.yourvitality.domain.food.FoodSearch
import com.katarem.yourvitality.domain.food.blackCoffee
import com.katarem.yourvitality.domain.food.milkCoffee
import com.katarem.yourvitality.domain.food.paellaDish
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ProFoodAnswerTest {
    private val search = FoodSearch(listOf(paellaDish, milkCoffee, blackCoffee), FoodNameLanguage.ENGLISH)

    @Test
    fun parsesOneFoodPerLineWithItsSize() {
        val lines = ProFoodAnswer.parse("Coffee with milk | small\nPaella | large\n")

        assertEquals(
            listOf(
                ProFoodAnswer.FoodLine("Coffee with milk", PortionSize.SMALL),
                ProFoodAnswer.FoodLine("Paella", PortionSize.LARGE),
            ),
            lines,
        )
    }

    @Test
    fun aLineWithoutASizeOrWithAnotherSizeIsATypicalServing() {
        val lines = ProFoodAnswer.parse("Coffee with milk\nPaella | medium")

        assertEquals(listOf(PortionSize.TYPICAL, PortionSize.TYPICAL), lines.map { it.portion })
    }

    @Test
    fun ignoresBlankLinesBulletsAndDuplicates() {
        val lines = ProFoodAnswer.parse("\n- Coffee with milk | typical\n\n* coffee with MILK | large\n  \n")

        assertEquals(listOf("Coffee with milk"), lines.map { it.name })
    }

    @Test
    fun keepsAtMostThreeFoods() {
        val lines = ProFoodAnswer.parse("A | small\nB | small\nC | small\nD | small")

        assertEquals(listOf("A", "B", "C"), lines.map { it.name })
    }

    @Test
    fun scalesTheCaloriesOfTheServingByThePortion() {
        val suggestions =
            ProFoodAnswer.toSuggestions(
                listOf(
                    ProFoodAnswer.FoodLine("Coffee with milk", PortionSize.SMALL),
                    ProFoodAnswer.FoodLine("Paella", PortionSize.LARGE),
                ),
                search,
            )

        assertEquals(listOf(83, 825), suggestions.map { it.food.kcalPerServing })
        assertEquals(listOf("Coffee with milk", "Paella"), suggestions.map { it.food.englishName })
    }

    @Test
    fun leavesOutFoodsTheFoodListDoesNotKnow() {
        val suggestions =
            ProFoodAnswer.toSuggestions(
                listOf(ProFoodAnswer.FoodLine("Dragon fruit", PortionSize.TYPICAL)),
                search,
            )

        assertTrue(suggestions.isEmpty())
    }

    @Test
    fun aNamedFoodIsFullyRecognised() {
        val suggestion =
            ProFoodAnswer
                .toSuggestions(listOf(ProFoodAnswer.FoodLine("Black coffee", PortionSize.TYPICAL)), search)
                .single()

        assertEquals(1f, suggestion.confidence)
    }

    @Test
    fun aFoodFoundTwiceIsSuggestedOnce() {
        val suggestions =
            ProFoodAnswer.toSuggestions(
                listOf(
                    ProFoodAnswer.FoodLine("Coffee with milk", PortionSize.TYPICAL),
                    ProFoodAnswer.FoodLine("Coffee with milk", PortionSize.LARGE),
                ),
                search,
            )

        assertEquals(1, suggestions.size)
    }

    @Test
    fun portionFactorsAreSmallTypicalAndLarge() {
        val serving = Food(kcalPerServing = 100, englishName = "Rice", spanishName = "Arroz")
        val rice = FoodSearch(listOf(serving), FoodNameLanguage.ENGLISH)

        val kcal =
            PortionSize.entries.map { portion ->
                ProFoodAnswer
                    .toSuggestions(
                        listOf(ProFoodAnswer.FoodLine("Rice", portion)),
                        rice,
                    ).single()
                    .food.kcalPerServing
            }

        assertEquals(listOf(75, 100, 150), kcal)
    }
}
