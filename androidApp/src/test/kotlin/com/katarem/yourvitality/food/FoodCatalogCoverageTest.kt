package com.katarem.yourvitality.food

import com.katarem.yourvitality.domain.food.DishCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.zip.ZipFile

/**
 * The bundled dish catalog covers exactly the named classes of the bundled food model: the labels are read from the
 * model file itself (a .tflite with its label files appended as a zip), so the two can never drift apart.
 */
class FoodCatalogCoverageTest {
    private val foodDirectory =
        File(
            requireNotNull(System.getProperty("composeResources.directory")) {
                "The composeResources.directory system property is set by androidApp/build.gradle.kts"
            },
            "files/food",
        )
    private val labels: List<String> = modelLabels("probability-labels-en.txt")
    private val knowledgeGraphIds: List<String> = modelLabels("probability-labels.txt")
    private val rows: List<List<String>> =
        File(foodDirectory, "dishes.tsv")
            .readLines()
            .filter { it.isNotBlank() && !it.startsWith("#") }
            .map { it.split('\t') }
    private val catalog = DishCatalog.parse(File(foodDirectory, "dishes.tsv").readText())

    @Test
    fun modelHasTheExpectedClasses() {
        assertEquals(MODEL_CLASSES, labels.size)
        assertEquals("__background__", labels[0])
    }

    @Test
    fun everyNamedClassHasADishAndNoOtherClassHasOne() {
        val namedClasses = labels.indices.filter { it != 0 && !labels[it].startsWith("/") }.toSet()

        assertEquals(NAMED_CLASSES, namedClasses.size)
        assertEquals(namedClasses, rows.map { it[0].toInt() }.toSet())
        assertEquals(NAMED_CLASSES, catalog.size)
    }

    @Test
    fun dishesKeepTheModelsKnowledgeGraphIdAndEnglishName() {
        rows.forEach { row ->
            val classIndex = row[0].toInt()
            assertEquals("Knowledge Graph id of class $classIndex", knowledgeGraphIds[classIndex], row[1])
            val label = labels[classIndex]
            val expectedName = TRUNCATED_LABELS[label] ?: label
            assertEquals("English name of class $classIndex", expectedName, row[3])
        }
    }

    @Test
    fun everyDishHasAPlausibleServingAndNamesThatFitTheForm() {
        (1 until MODEL_CLASSES).mapNotNull { catalog[it] }.forEach { dish ->
            assertTrue("kcal of ${dish.englishName}: ${dish.kcalPerServing}", dish.kcalPerServing in 1..MAX_KCAL)
            assertTrue("English name of class ${dish.classIndex}", dish.englishName.isNotBlank())
            assertTrue("Spanish name of ${dish.englishName}", dish.spanishName.isNotBlank())
            assertTrue(
                "Names of ${dish.englishName} must fit the entry form",
                dish.englishName.length <= MAX_NAME_LENGTH && dish.spanishName.length <= MAX_NAME_LENGTH,
            )
        }
    }

    private fun modelLabels(name: String): List<String> =
        ZipFile(File(foodDirectory, "aiy_food_v1.tflite")).use { model ->
            model
                .getInputStream(model.getEntry(name))
                .bufferedReader()
                .readText()
                .split('\n')
        }

    private companion object {
        const val MODEL_CLASSES = 2024
        const val NAMED_CLASSES = 1978
        const val MAX_KCAL = 3000

        /** Same limit as the meal entry form. */
        const val MAX_NAME_LENGTH = 80

        /** Two labels of the model were cut at a comma when its label file was written; the catalog has them whole. */
        val TRUNCATED_LABELS =
            mapOf(
                "\"Peanut butter" to "Peanut butter, banana and bacon sandwich",
                "\"Bacon" to "Bacon, egg and cheese sandwich",
            )
    }
}
