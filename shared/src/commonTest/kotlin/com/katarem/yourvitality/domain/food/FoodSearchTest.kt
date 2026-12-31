package com.katarem.yourvitality.domain.food

import kotlin.test.Test
import kotlin.test.assertEquals

class FoodSearchTest {
    private val iceCreamCoffee = Food(350, "Café liégeois", "Café helado a la lieja")
    private val riceMilk = Food(300, "Rice pudding", "Arroz con leche")
    private val decaf = Food(5, "Decaf coffee", "Descafeinado")
    private val foods = listOf(riceMilk, decaf, blackCoffee, milkCoffee, iceCreamCoffee, paellaDish)
    private val spanish = FoodSearch(foods, FoodNameLanguage.SPANISH)

    @Test
    fun findsIgnoringAccentsAndCase() {
        listOf("cafe con leche", "CAFÉ CON LECHE", "Cafe\u0301 con leche", "  café   con leche ").forEach {
            assertEquals(listOf(milkCoffee), spanish.find(it), "query '$it'")
        }
    }

    @Test
    fun bestMatchesComeFirst() {
        // Whole word "cafe" (in the given order), then the name that only contains it.
        assertEquals(listOf(blackCoffee, milkCoffee, iceCreamCoffee, decaf), spanish.find("cafe"))
        assertEquals(listOf(riceMilk, milkCoffee), spanish.find("leche"))
    }

    @Test
    fun theExactNameComesFirst() {
        val bread = Food(130, "Bread", "Pan")
        val cornBread = Food(200, "Cornbread", "Pan de maíz")

        assertEquals(
            listOf(bread, cornBread),
            FoodSearch(listOf(cornBread, bread), FoodNameLanguage.SPANISH).find("pan"),
        )
    }

    @Test
    fun wordsMatchInAnyOrderAndAllAreNeeded() {
        assertEquals(listOf(milkCoffee), spanish.find("leche caf"))
        assertEquals(emptyList(), spanish.find("cafe paella"))
    }

    @Test
    fun searchesOnlyTheNamesOfItsLanguage() {
        assertEquals(emptyList(), spanish.find("coffee"))
        assertEquals(
            listOf(blackCoffee, milkCoffee, decaf).toSet(),
            FoodSearch(foods, FoodNameLanguage.ENGLISH).find("coffee").toSet(),
        )
    }

    @Test
    fun findsByTheAliasesOfItsLanguageOnly() {
        val croissant =
            Food(
                250,
                "Croissant",
                "Cruasán",
                englishAliases = listOf("Crescent roll"),
                spanishAliases = listOf("Croissant"),
            )
        val search = FoodSearch(foods + croissant, FoodNameLanguage.SPANISH)

        assertEquals(listOf(croissant), search.find("croissant"))
        assertEquals(emptyList(), search.find("crescent"))
    }

    @Test
    fun aBlankQueryFindsEverythingByName() {
        assertEquals(
            listOf(
                "Arroz con leche",
                "Café con leche",
                "Café helado a la lieja",
                "Café solo",
                "Descafeinado",
                "Paella",
            ),
            spanish.find(" - ").map { it.spanishName },
        )
    }

    @Test
    fun foodsWithTheSameNameAndKcalAreFoundOnce() {
        val sundae = Food(400, "Sundae", "Sundae")

        assertEquals(listOf(sundae), FoodSearch(listOf(sundae, sundae.copy()), FoodNameLanguage.ENGLISH).find("sun"))
    }
}
