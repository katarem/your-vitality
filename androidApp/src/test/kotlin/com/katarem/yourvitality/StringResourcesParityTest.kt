package com.katarem.yourvitality

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Every user-facing text exists in English (default) and Spanish: both files declare the same resource names. */
class StringResourcesParityTest {
    @Test
    fun englishAndSpanishDeclareTheSameStrings() {
        val english = resourceNames("values")
        val spanish = resourceNames("values-es")

        assertTrue("No strings found in values/strings.xml", english.isNotEmpty())
        assertEquals(english, spanish)
    }

    private fun resourceNames(qualifiedDirectory: String): Set<String> {
        val directory =
            requireNotNull(System.getProperty("composeResources.directory")) {
                "The composeResources.directory system property is set by androidApp/build.gradle.kts"
            }
        val xml = File(directory, "$qualifiedDirectory/strings.xml").readText()
        return resourceName.findAll(xml).map { it.groupValues[1] }.toSet()
    }

    private companion object {
        val resourceName = Regex("""<(?:string|plurals)\s+name="([^"]+)"""")
    }
}
