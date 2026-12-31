package com.katarem.yourvitality.food

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.provider.MediaStore
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.text.AnnotatedString
import androidx.core.content.FileProvider
import com.katarem.yourvitality.MainActivity
import com.katarem.yourvitality.TestYourVitalityApplication
import com.katarem.yourvitality.domain.meal.MealLogRepository
import com.katarem.yourvitality.domain.meal.MealType
import com.katarem.yourvitality.navigation.TopLevelDestination
import com.katarem.yourvitality.ui.meal.MealTags
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.datetime.LocalDate
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.koin.core.context.stopKoin
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Filling a new meal from a photo with the real app wiring: the photo picker and camera app are answered through
 * Robolectric, photos are real images decoded, cropped and scaled by the real recognizer, and only the LiteRT models are
 * replaced by [FakeFoodImageClassifier]. Native graphics decode the images as a phone would.
 */
@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "en")
class FoodPhotoFlowTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private val application = RuntimeEnvironment.getApplication() as TestYourVitalityApplication
    private val classifier = application.foodClassifier
    private val everydayClassifier = application.everydayFoodClassifier

    @Before
    fun forgetFileProviderRoots() {
        // FileProvider caches its roots in a static map, which outlives the per-test data directory Robolectric creates.
        FileProvider::class.java.getDeclaredField("sCache").apply { isAccessible = true }.let {
            (it.get(null) as MutableMap<*, *>).clear()
        }
    }

    @After
    fun tearDown() {
        stopKoin()
    }

    @Test
    fun chosenPhotoOffersTheRecognisedDishesInEnglish() {
        classifier.answer(BACKGROUND to 0.17f, PAELLA to 0.62f, BLACK_RICE to 0.21f)
        openNewLunch()

        clickTag(MealTags.PHOTO_CHOOSE)
        val picker = nextStartedActivity()
        assertNotEquals(MediaStore.ACTION_IMAGE_CAPTURE, picker.action)
        answer(picker, Activity.RESULT_OK, Intent().setData(Uri.fromFile(photoFile(Color.RED))))

        await(hasTestTag(MealTags.photoSuggestion(0)))
        composeRule
            .onNodeWithTag(MealTags.photoSuggestion(0))
            .assert(hasText("Paella") and hasText("≈ 550 kcal per serving · 62% match"))
        composeRule
            .onNodeWithTag(MealTags.photoSuggestion(1))
            .assert(hasText("Arròs negre") and hasText("≈ 500 kcal per serving · 21% match"))
        // The background class is never offered.
        composeRule.onNodeWithTag(MealTags.photoSuggestion(2)).assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "es")
    fun chosenPhotoOffersTheRecognisedDishesInSpanish() {
        classifier.answer(PAELLA to 0.62f, BLACK_RICE to 0.21f)
        openNewLunch()

        choosePhoto(photoFile(Color.RED))

        await(hasTestTag(MealTags.photoSuggestion(1)))
        composeRule
            .onNodeWithTag(MealTags.photoSuggestion(1))
            .assert(hasText("Arroz negro") and hasText("≈ 500 kcal por ración · 21\u00A0% de coincidencia"))
    }

    @Test
    fun theModelsSeeTheCenteredSquareOfThePhotoAtTheirInputSize() {
        classifier.answer(PAELLA to 0.5f)
        openNewLunch()

        // Landscape photo: red middle square between blue side bands, which the center crop removes.
        choosePhoto(photoFile(Color.RED, width = 400, height = 200, sideBand = Color.BLUE))

        await(hasTestTag(MealTags.photoSuggestion(0)))
        assertRedSquare(size = 192, input = requireNotNull(classifier.lastInput))
        assertRedSquare(size = 260, input = requireNotNull(everydayClassifier.lastInput))
    }

    private fun assertRedSquare(
        size: Int,
        input: ByteArray,
    ) {
        assertEquals(size * size * 3, input.size)
        val pixels =
            input.toList().chunked(3).map { (r, g, b) ->
                Triple(
                    r.toInt() and 0xFF,
                    g.toInt() and 0xFF,
                    b.toInt() and 0xFF,
                )
            }
        assertTrue("Every pixel the model sees is red", pixels.all { it == Triple(255, 0, 0) })
    }

    @Test
    fun choosingASuggestionFillsTheFormAndSavesANormalEntry() {
        classifier.answer(PAELLA to 0.62f, BLACK_RICE to 0.21f)
        openNewLunch()
        choosePhoto(photoFile(Color.RED))
        await(hasTestTag(MealTags.photoSuggestion(1)))

        clickTag(MealTags.photoSuggestion(1))

        composeRule.onNodeWithTag(MealTags.NAME).assert(hasEditableText("Arròs negre"))
        composeRule.onNodeWithTag(MealTags.KCAL).assert(hasEditableText("500"))
        composeRule.onNodeWithTag(MealTags.type(MealType.LUNCH)).performScrollTo().assertIsSelected()
        composeRule.onNodeWithTag(MealTags.PHOTO_SUGGESTIONS).assertDoesNotExist()
        clickTag(MealTags.SAVE)
        composeRule.waitUntilDoesNotExist(hasTestTag(MealTags.SAVE), TIMEOUT_MILLIS)
        val stored = onBackgroundThread { mealLogRepository().entriesOn(TODAY).first() }
        assertEquals(
            listOf(Triple("Arròs negre", 500, MealType.LUNCH)),
            stored.map { Triple(it.name, it.kcal, it.mealType) },
        )
    }

    @Test
    @Config(qualifiers = "es")
    fun aPhotoOfACoffeeOffersCoffeeVariants() {
        classifier.answer(PANNA_COTTA to 0.18f)
        everydayClassifier.answer(ESPRESSO to 0.25f, COFFEE_MUG to 0.23f, CUP to 0.13f)
        openNewLunch()

        choosePhoto(photoFile(Color.RED))

        await(hasTestTag(MealTags.photoSuggestion(0)))
        composeRule
            .onNodeWithTag(MealTags.photoSuggestion(0))
            .assert(hasText("Café con leche") and hasText("≈ 110 kcal por ración · 61\u00A0% de coincidencia"))
        composeRule.onNodeWithTag(MealTags.photoSuggestion(1)).assert(hasText("Café solo"))
        composeRule.onNodeWithTag(MealTags.photoSuggestion(2)).assert(hasText("Café cortado"))
        composeRule.onNodeWithTag(MealTags.photoSuggestion(3)).assert(hasText("Panna cotta"))
    }

    @Test
    @Config(qualifiers = "es")
    fun aFoodMissingFromTheSuggestionsIsSearchedInSpanishAndSaved() {
        classifier.answer(PAELLA to 0.62f)
        openNewLunch()
        choosePhoto(photoFile(Color.RED))
        await(hasTestTag(MealTags.PHOTO_SUGGESTIONS))

        search("CAFE CON LECHE")
        composeRule
            .onNodeWithTag(MealTags.searchResult(0))
            .assert(hasText("Café con leche") and hasText("≈ 110 kcal por ración"))
            .performClick()

        await(hasTestTag(MealTags.NAME))
        composeRule.onNodeWithTag(MealTags.NAME).assert(hasEditableText("Café con leche"))
        composeRule.onNodeWithTag(MealTags.KCAL).assert(hasEditableText("110"))
        composeRule.onNodeWithTag(MealTags.type(MealType.LUNCH)).performScrollTo().assertIsSelected()
        composeRule.onNodeWithTag(MealTags.PHOTO_SUGGESTIONS).assertDoesNotExist()
        composeRule.onNodeWithTag(MealTags.KCAL).performScrollTo().performTextReplacement("90")
        clickTag(MealTags.SAVE)
        composeRule.waitUntilDoesNotExist(hasTestTag(MealTags.SAVE), TIMEOUT_MILLIS)
        val stored = onBackgroundThread { mealLogRepository().entriesOn(TODAY).first() }
        assertEquals(listOf("Café con leche" to 90), stored.map { it.name to it.kcal })
    }

    @Test
    fun searchNeedsNoPhotoAndUsesTheEnglishNames() {
        openNewLunch()

        search("coffee milk")

        composeRule.onNodeWithTag(MealTags.searchResult(0)).assert(hasText("Coffee with milk"))
    }

    @Test
    fun aFoodThatIsNotInTheListIsFilledInByHand() {
        openNewLunch()
        clickTag(MealTags.SEARCH_OPEN)
        await(hasTestTag(MealTags.SEARCH_RESULTS))
        composeRule.onNodeWithTag(MealTags.SEARCH_QUERY).performTextReplacement("Lola's stew")
        await(hasTestTag(MealTags.SEARCH_NO_RESULTS))
        composeRule.onNode(hasText("“Lola's stew” is not in the list.")).assertExists()

        composeRule.onNodeWithTag(MealTags.SEARCH_BY_HAND).performClick()

        await(hasTestTag(MealTags.NAME))
        composeRule.onNodeWithTag(MealTags.NAME).assert(hasEditableText("Lola's stew"))
        composeRule.onNodeWithTag(MealTags.KCAL).assert(hasEditableText(""))
    }

    @Test
    fun systemBackClosesTheSearchAndKeepsTheForm() {
        openNewLunch()
        composeRule.onNodeWithTag(MealTags.NAME).performScrollTo().performTextReplacement("Soup")
        search("coffee")

        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }

        await(hasTestTag(MealTags.NAME))
        composeRule.onNodeWithTag(MealTags.NAME).assert(hasEditableText("Soup"))
    }

    @Test
    fun takenPhotoIsRecognisedAndThenDeleted() {
        classifier.answer(PAELLA to 0.62f)
        openNewLunch()

        clickTag(MealTags.PHOTO_TAKE)
        val camera = nextStartedActivity()
        assertEquals(MediaStore.ACTION_IMAGE_CAPTURE, camera.action)
        @Suppress("DEPRECATION") // The typed overload needs API 33; the app supports API 26.
        val output = requireNotNull(camera.getParcelableExtra<Uri>(MediaStore.EXTRA_OUTPUT))
        assertEquals(application.packageName + ".foodphotos", output.authority)
        writePhoto(output, Color.RED)
        assertEquals(1, foodPhotoFiles().size)
        answer(camera, Activity.RESULT_OK, null)

        await(hasTestTag(MealTags.photoSuggestion(0)))
        composeRule.onNodeWithTag(MealTags.photoSuggestion(0)).assert(hasText("Paella"))
        assertEquals(emptyList<File>(), foodPhotoFiles())
    }

    @Test
    fun cancelledPhotoIsDeletedAndNothingIsRecognised() {
        openNewLunch()

        clickTag(MealTags.PHOTO_TAKE)
        val camera = nextStartedActivity()
        // The camera app may already have written to the file when the user backs out.
        @Suppress("DEPRECATION") // The typed overload needs API 33; the app supports API 26.
        writePhoto(requireNotNull(camera.getParcelableExtra<Uri>(MediaStore.EXTRA_OUTPUT)), Color.RED)
        assertEquals(1, foodPhotoFiles().size)
        answer(camera, Activity.RESULT_CANCELED, null)

        assertEquals(emptyList<File>(), foodPhotoFiles())
        composeRule.onNodeWithTag(MealTags.PHOTO_RECOGNIZING).assertDoesNotExist()
        composeRule.onNodeWithTag(MealTags.PHOTO_MESSAGE).assertDoesNotExist()
        assertEquals(null, classifier.lastInput)
    }

    @Test
    fun photoWithoutFoodShowsAMessageAndLeavesTheFormAsItWas() {
        classifier.answer(BACKGROUND to 0.91f, PAELLA to 0.05f)
        openNewLunch()

        choosePhoto(photoFile(Color.GREEN))

        await(hasTestTag(MealTags.PHOTO_MESSAGE))
        assertMessage("No dish was recognised in this photo.")
        composeRule.onNodeWithTag(MealTags.SEARCH_OPEN).assertExists()
        composeRule.onNodeWithTag(MealTags.NAME).assert(hasEditableText(""))
        composeRule.onNodeWithTag(MealTags.KCAL).assert(hasEditableText(""))
        clickTag(MealTags.PHOTO_DISMISS)
        composeRule.onNodeWithTag(MealTags.PHOTO_MESSAGE).assertDoesNotExist()
    }

    @Test
    fun unreadablePhotoShowsAMessageAndLeavesTheFormAsItWas() {
        classifier.answer(PAELLA to 0.62f)
        openNewLunch()
        val notAnImage = File(application.cacheDir, "notes.jpg").apply { writeText("not an image") }

        choosePhoto(notAnImage)

        await(hasTestTag(MealTags.PHOTO_MESSAGE))
        assertMessage("The photo could not be read.")
        composeRule.onNodeWithTag(MealTags.SEARCH_OPEN).assertExists()
        composeRule.onNodeWithTag(MealTags.NAME).assert(hasEditableText(""))
        assertEquals(null, classifier.lastInput)
        // Photos picked from the gallery belong to the user and are never deleted.
        assertTrue(notAnImage.exists())
    }

    @Test
    fun withoutACameraAppTheUserIsToldToChooseAPhoto() {
        // Starting an activity nothing can handle now fails, as on a phone without a camera app.
        shadowOf(application).checkActivities(true)
        openNewLunch()

        clickTag(MealTags.PHOTO_TAKE)

        await(hasTestTag(MealTags.PHOTO_MESSAGE))
        assertMessage("There is no camera app to take the photo.")
        assertEquals(emptyList<File>(), foodPhotoFiles())
    }

    @Test
    fun anExistingEntryCannotBeFilledFromAPhoto() {
        openNewLunch()
        replaceTextAndSave(name = "Paella", kcal = "650")

        composeRule.waitUntilAtLeastOneExists(hasTestTag(MealTags.entry(FIRST_ENTRY_ID)), TIMEOUT_MILLIS)
        composeRule.onNodeWithTag(MealTags.entry(FIRST_ENTRY_ID)).performScrollTo().performClick()
        await(hasTestTag(MealTags.DELETE))

        composeRule.onNodeWithTag(MealTags.PHOTO_TAKE).assertDoesNotExist()
        composeRule.onNodeWithTag(MealTags.PHOTO_CHOOSE).assertDoesNotExist()
        composeRule.onNodeWithTag(MealTags.SEARCH_OPEN).assertDoesNotExist()
    }

    private fun assertMessage(start: String) {
        composeRule
            .onNode(hasText(start, substring = true) and hasAnyAncestor(hasTestTag(MealTags.PHOTO_MESSAGE)))
            .assertExists()
    }

    private fun openNewLunch() {
        composeRule.onNodeWithTag(TopLevelDestination.MEALS.testTag).performClick()
        await(hasTestTag(MealTags.add(MealType.LUNCH)))
        clickTag(MealTags.add(MealType.LUNCH))
        await(hasTestTag(MealTags.PHOTO_CHOOSE))
    }

    private fun choosePhoto(file: File) {
        clickTag(MealTags.PHOTO_CHOOSE)
        answer(nextStartedActivity(), Activity.RESULT_OK, Intent().setData(Uri.fromFile(file)))
    }

    /** Opens the search, waits for the list and types [query]. */
    private fun search(query: String) {
        clickTag(MealTags.SEARCH_OPEN)
        await(hasTestTag(MealTags.SEARCH_RESULTS))
        composeRule.onNodeWithTag(MealTags.SEARCH_QUERY).performTextReplacement(query)
        composeRule.waitForIdle()
    }

    private fun replaceTextAndSave(
        name: String,
        kcal: String,
    ) {
        composeRule.onNodeWithTag(MealTags.NAME).performScrollTo().performTextReplacement(name)
        composeRule.onNodeWithTag(MealTags.KCAL).performScrollTo().performTextReplacement(kcal)
        clickTag(MealTags.SAVE)
        composeRule.waitUntilDoesNotExist(hasTestTag(MealTags.SAVE), TIMEOUT_MILLIS)
    }

    private fun nextStartedActivity(): Intent {
        composeRule.waitForIdle()
        return requireNotNull(shadowOf(composeRule.activity).nextStartedActivityForResult) { "No activity was started" }
            .intent
    }

    private fun answer(
        request: Intent,
        resultCode: Int,
        data: Intent?,
    ) {
        shadowOf(composeRule.activity).receiveResult(request, resultCode, data)
        composeRule.waitForIdle()
    }

    /** A PNG of [color], optionally with [sideBand] coloured bands left and right of its centered square. */
    private fun photoFile(
        color: Int,
        width: Int = 640,
        height: Int = 480,
        sideBand: Int = color,
    ): File {
        val file = File.createTempFile("meal", ".png", application.cacheDir)
        file.outputStream().use { photo(color, width, height, sideBand).compress(Bitmap.CompressFormat.PNG, 100, it) }
        return file
    }

    private fun writePhoto(
        uri: Uri,
        color: Int,
    ) {
        requireNotNull(application.contentResolver.openOutputStream(uri)).use {
            photo(color, width = 640, height = 480, sideBand = color).compress(Bitmap.CompressFormat.JPEG, 95, it)
        }
    }

    private fun photo(
        color: Int,
        width: Int,
        height: Int,
        sideBand: Int,
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(color)
        val bandWidth = (width - minOf(width, height)) / 2
        for (x in 0 until bandWidth) {
            for (y in 0 until height) {
                bitmap.setPixel(x, y, sideBand)
                bitmap.setPixel(width - 1 - x, y, sideBand)
            }
        }
        return bitmap
    }

    private fun foodPhotoFiles(): List<File> = File(application.cacheDir, "food_photos").listFiles().orEmpty().toList()

    private fun clickTag(tag: String) {
        composeRule.onNodeWithTag(tag).performScrollTo().performClick()
        composeRule.waitForIdle()
    }

    private fun hasEditableText(text: String): SemanticsMatcher =
        SemanticsMatcher.expectValue(SemanticsProperties.EditableText, AnnotatedString(text))

    /** Recognition runs on the IO dispatcher, so its result appears asynchronously. */
    private fun await(matcher: SemanticsMatcher) {
        composeRule.waitUntilAtLeastOneExists(matcher, TIMEOUT_MILLIS)
    }

    private fun <T> onBackgroundThread(block: suspend () -> T): T {
        val result = CoroutineScope(Dispatchers.IO).async { block() }
        composeRule.waitUntil(TIMEOUT_MILLIS) {
            // waitUntil does not run the main looper by itself, and DataStore may need it to finish its first read.
            composeRule.waitForIdle()
            result.isCompleted
        }
        return result.getCompleted()
    }

    private fun mealLogRepository(): MealLogRepository = GlobalContext.get().get()

    private companion object {
        const val TIMEOUT_MILLIS = 5_000L
        const val FIRST_ENTRY_ID = 1L
        val TODAY = LocalDate(2027, 1, 4)

        // Class indexes of the AIY food model (see files/food/dishes.tsv).
        const val BACKGROUND = 0
        const val PAELLA = 1660
        const val BLACK_RICE = 1176
        const val PANNA_COTTA = 780

        // Class indexes of EfficientNet-Lite2 (see files/food/everyday_foods.tsv).
        const val COFFEE_MUG = 504
        const val ESPRESSO = 967
        const val CUP = 968
    }
}
