package com.katarem.yourvitality.domain.food

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class FoodCatalogTest {
    @Test
    fun parsesFoodsWithTheirClassesSkippingCommentsAndBlankLines() {
        val catalog =
            FoodCatalog.parse(
                """
                # classes	id	kcal	en	es
                1660	/m/0dt6q	550	Paella	Paella

                967,968	espresso,cup	110	Coffee with milk	Café con leche
                -	-	250	Croissant	Cruasán|Croissant|Curasán
                """.trimIndent(),
            )

        assertEquals(
            listOf(
                FoodCatalog.Entry(paellaDish, setOf(1660)),
                FoodCatalog.Entry(milkCoffee, setOf(967, 968)),
                FoodCatalog.Entry(
                    Food(250, "Croissant", "Cruasán", spanishAliases = listOf("Croissant", "Curasán")),
                    emptySet(),
                ),
            ),
            catalog.entries,
        )
    }

    @Test
    fun badClassIndexFailsWithItsLineNumber() {
        val error =
            assertFailsWith<IllegalArgumentException> { FoodCatalog.parse("967,cup\t-\t110\tCoffee\tCafé") }

        assertEquals("Bad class index on line 1", error.message)
    }

    @Test
    fun malformedLineFailsWithItsLineNumber() {
        val error =
            assertFailsWith<IllegalArgumentException> {
                FoodCatalog.parse(
                    "233\t/m/01nd0f\t400\tApple pie\tTarta de manzana\n1660\t/m/0dt6q\tmany\tPaella\tPaella",
                )
            }

        assertEquals("Bad kcal on line 2", error.message)
    }

    @Test
    fun missingColumnFails() {
        assertFailsWith<IllegalArgumentException> { FoodCatalog.parse("233\t/m/01nd0f\t400\tApple pie") }
    }

    @Test
    fun foodNameFollowsTheLanguageAndFallsBackToEnglish() {
        assertEquals("Tarta de manzana", applePieDish.name(FoodNameLanguage.fromTag("es")))
        assertEquals("Apple pie", applePieDish.name(FoodNameLanguage.fromTag("en")))
        assertEquals("Apple pie", applePieDish.name(FoodNameLanguage.fromTag("fr")))
    }
}
