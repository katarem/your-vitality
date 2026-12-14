package com.katarem.yourvitality.domain.food

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class DishCatalogTest {
    @Test
    fun parsesDishesByClassIndexSkippingCommentsAndBlankLines() {
        val catalog =
            DishCatalog.parse(
                """
                # index	id	kcal	en	es
                233	/m/01nd0f	400	Apple pie	Tarta de manzana

                1660	/m/0dt6q	550	Paella	Paella
                """.trimIndent(),
            )

        assertEquals(2, catalog.size)
        assertEquals(applePieDish, catalog[233])
        assertEquals(paellaDish, catalog[1660])
        assertNull(catalog[0])
    }

    @Test
    fun malformedLineFailsWithItsLineNumber() {
        val error =
            assertFailsWith<IllegalArgumentException> {
                DishCatalog.parse(
                    "233\t/m/01nd0f\t400\tApple pie\tTarta de manzana\n1660\t/m/0dt6q\tmany\tPaella\tPaella",
                )
            }

        assertEquals("Bad kcal on line 2", error.message)
    }

    @Test
    fun missingColumnFails() {
        assertFailsWith<IllegalArgumentException> { DishCatalog.parse("233\t/m/01nd0f\t400\tApple pie") }
    }

    @Test
    fun duplicatedClassIndexFails() {
        assertFailsWith<IllegalArgumentException> { DishCatalog(listOf(paellaDish, paellaDish)) }
    }

    @Test
    fun dishNameFollowsTheLanguageAndFallsBackToEnglish() {
        assertEquals("Tarta de manzana", applePieDish.name(DishNameLanguage.fromTag("es")))
        assertEquals("Apple pie", applePieDish.name(DishNameLanguage.fromTag("en")))
        assertEquals("Apple pie", applePieDish.name(DishNameLanguage.fromTag("fr")))
    }
}
