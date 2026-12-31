package com.katarem.yourvitality.food

import com.katarem.yourvitality.domain.food.Food
import com.katarem.yourvitality.domain.food.FoodCatalog
import com.katarem.yourvitality.domain.food.FoodNameLanguage
import com.katarem.yourvitality.domain.food.FoodSearch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.text.Normalizer
import java.util.zip.ZipFile

/**
 * The bundled food catalogs match their models. The dish catalog covers exactly the named classes of the bundled food model: the labels are read from the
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
    private val labels: List<String> = modelLabels("aiy_food_v1.tflite", "probability-labels-en.txt")
    private val knowledgeGraphIds: List<String> = modelLabels("aiy_food_v1.tflite", "probability-labels.txt")
    private val rows: List<List<String>> =
        rowsOf("dishes.tsv")
    private val catalog = FoodCatalog.parse(File(foodDirectory, "dishes.tsv").readText())
    private val everydayRows = rowsOf("everyday_foods.tsv")
    private val everydayCatalog = FoodCatalog.parse(File(foodDirectory, "everyday_foods.tsv").readText())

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
        assertEquals(NAMED_CLASSES, catalog.entries.size)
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
        (catalog.entries + everydayCatalog.entries).map { it.food }.forEach { food ->
            assertTrue("kcal of ${food.englishName}: ${food.kcalPerServing}", food.kcalPerServing in 1..MAX_KCAL)
            assertTrue(
                "Names of ${food.englishName} must fit the entry form",
                food.englishName.length <= MAX_NAME_LENGTH && food.spanishName.length <= MAX_NAME_LENGTH,
            )
        }
    }

    @Test
    fun everydayFoodsUseTheClassesOfTheEverydayModel() {
        val everydayLabels = modelLabels("efficientnet_lite2_int8.tflite", "labels_without_background.txt")
        everydayRows.filter { it[0] != "-" }.forEach { row ->
            assertEquals(
                "Classes of ${row[3]}",
                row[1],
                row[0].split(',').joinToString(",") { everydayLabels[it.toInt()] },
            )
        }
    }

    @Test
    fun everydayFoodsAreNotDishesNorRepeated() {
        listOf(Food::englishName, Food::spanishName).forEach { name ->
            val dishNames = catalog.entries.map { name(it.food).lowercase() }.toSet()
            val everydayNames = everydayCatalog.entries.map { name(it.food).lowercase() }
            assertEquals(emptyList<String>(), everydayNames.filter { it in dishNames })
            assertEquals(everydayNames.distinct(), everydayNames)
        }
    }

    @Test
    fun commonOtherNamesFindTheirFood() {
        val foods = (everydayCatalog.entries + catalog.entries).map { it.food }
        val spanish = FoodSearch(foods, FoodNameLanguage.SPANISH)
        val english = FoodSearch(foods, FoodNameLanguage.ENGLISH)

        assertEquals("Cruasán", spanish.find("croissant").first().spanishName)
        assertEquals("Beicon", spanish.find("bacon").first().spanishName)
        assertEquals("Café solo", spanish.find("espresso").first().spanishName)
        assertTrue(spanish.find("yogurt").any { it.spanishName == "Yogur natural" })
        assertEquals("Refresco de cola", spanish.find("coca cola").first().spanishName)
        assertEquals("Refresco de cola", spanish.find("cola").first().spanishName)
        assertEquals("Courgette", english.find("zucchini").first().englishName)
    }

    @Test
    fun everyFoodIsFoundByItsNameTypedWithoutAccentsInEachLanguage() {
        val foods = (everydayCatalog.entries + catalog.entries).map { it.food }
        FoodNameLanguage.entries.forEach { language ->
            val search = FoodSearch(foods, language)
            foods.map { it.name(language) }.distinct().forEach { name ->
                val typed = Normalizer.normalize(name, Normalizer.Form.NFD).replace(Regex("\\p{M}"), "").uppercase()
                assertEquals(
                    "First result for $typed",
                    name.lowercase(),
                    search
                        .find(typed)
                        .first()
                        .name(language)
                        .lowercase(),
                )
            }
        }
    }

    private fun rowsOf(catalogFile: String): List<List<String>> =
        File(foodDirectory, catalogFile)
            .readLines()
            .filter { it.isNotBlank() && !it.startsWith("#") }
            .map { it.split('\t') }

    private fun modelLabels(
        modelFile: String,
        name: String,
    ): List<String> =
        ZipFile(File(foodDirectory, modelFile)).use { model ->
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
