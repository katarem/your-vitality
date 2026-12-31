package com.katarem.yourvitality

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.text.AnnotatedString
import com.katarem.yourvitality.domain.meal.MealEntry
import com.katarem.yourvitality.domain.meal.MealLogRepository
import com.katarem.yourvitality.domain.meal.MealType
import com.katarem.yourvitality.domain.profile.ActivityLevel
import com.katarem.yourvitality.domain.profile.Sex
import com.katarem.yourvitality.domain.profile.UserProfile
import com.katarem.yourvitality.domain.profile.UserProfileRepository
import com.katarem.yourvitality.domain.profile.WeightGoal
import com.katarem.yourvitality.navigation.TopLevelDestination
import com.katarem.yourvitality.ui.home.HomeTags
import com.katarem.yourvitality.ui.meal.MealTags
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.datetime.LocalDate
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.koin.core.context.stopKoin
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Meal logging end to end with the real app wiring: a fresh in-memory database and profile per test and a fixed
 * clock on Monday 2027-01-04 10:00 in Madrid. The reference profile targets 1542 kcal a day.
 */
@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "en")
class MealLogFlowTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @After
    fun tearDown() {
        stopKoin()
    }

    @Test
    fun loggedMealAppearsUnderItsMealType() {
        openMealsTab()

        tapAdd(MealType.LUNCH)
        composeRule.onNodeWithText("Monday, 4 January").assertIsDisplayed()
        composeRule.onNodeWithTag(MealTags.type(MealType.LUNCH)).performScrollTo().assertIsSelected()
        fillAndSave(name = "Paella", kcal = "650")

        await(hasText("Paella") and isInGroup(MealType.LUNCH))
        composeRule
            .onNodeWithTag(
                MealTags.entry(FIRST_ENTRY_ID),
            ).assert(hasText("650 kcal") and isInGroup(MealType.LUNCH))
        composeRule.onNodeWithTag(MealTags.subtotal(MealType.LUNCH)).assert(hasText("650 kcal"))
        composeRule.onNode(hasText("Paella") and isInGroup(MealType.DINNER)).assertDoesNotExist()
        val stored = onBackgroundThread { mealLogRepository().entriesOn(LocalDate(2027, 1, 4)).first() }
        assertEquals(listOf("Paella" to 650), stored.map { it.name to it.kcal })
        assertEquals(MealType.LUNCH, stored.single().mealType)
    }

    @Test
    fun invalidInputShowsErrorsAndSavesNothing() {
        openMealsTab()
        tapAdd(MealType.DINNER)

        replaceText(MealTags.NAME, "   ")
        replaceText(MealTags.KCAL, "12.5")
        clickTag(MealTags.SAVE)

        composeRule.onNodeWithText("This field is required").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Enter a whole number").performScrollTo().assertIsDisplayed()
        replaceText(MealTags.NAME, "Soup")
        replaceText(MealTags.KCAL, "5001")
        clickTag(MealTags.SAVE)
        composeRule.onNodeWithText("Calories must be between 0 and 5000").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag(MealTags.SAVE).assertExists()
        assertEquals(emptyList<MealEntry>(), onBackgroundThread { mealLogRepository().entriesOn(TODAY).first() })
    }

    @Test
    fun editAndDeleteEntryUpdateTheDay() {
        openMealsTab()
        logMeal(MealType.LUNCH, "Paella", "650")

        openEntry(FIRST_ENTRY_ID)
        composeRule.onNodeWithText("Edit meal").assertIsDisplayed()
        composeRule.onNodeWithTag(MealTags.KCAL).assert(hasEditableText("650"))
        composeRule.onNodeWithTag(MealTags.NAME).assert(hasEditableText("Paella"))
        replaceText(MealTags.KCAL, "700")
        save()
        await(hasText("700 kcal") and isInGroup(MealType.LUNCH))
        composeRule.onNode(hasText("650 kcal") and isInGroup(MealType.LUNCH)).assertDoesNotExist()

        openEntry(FIRST_ENTRY_ID)
        requestDelete()
        tapTag(MealTags.DELETE_CANCEL)
        composeRule.waitUntilDoesNotExist(hasTestTag(MealTags.DELETE_DIALOG), TIMEOUT_MILLIS)
        composeRule.onNodeWithTag(MealTags.NAME).assert(hasEditableText("Paella"))
        tapTag(MealTags.CANCEL)
        await(hasText("Paella") and isInGroup(MealType.LUNCH))
        composeRule.onNodeWithTag(MealTags.CONSUMED).assert(hasText("700 kcal"))

        openEntry(FIRST_ENTRY_ID)
        requestDelete()
        tapTag(MealTags.DELETE_CONFIRM)
        await(hasTestTag(MealTags.add(MealType.LUNCH)))
        composeRule.waitUntilDoesNotExist(hasText("Paella"), TIMEOUT_MILLIS)
        composeRule.onNodeWithTag(MealTags.CONSUMED).assert(hasText("0 kcal"))
        composeRule.onNodeWithTag(MealTags.subtotal(MealType.LUNCH)).assertDoesNotExist()
    }

    @Test
    fun groupSubtotalAddsItsEntries() {
        openMealsTab()

        logMeal(MealType.LUNCH, "Paella", "650")
        logMeal(MealType.LUNCH, "Yogurt", "120")
        logMeal(MealType.BREAKFAST, "Toast", "200")

        await(hasTestTag(MealTags.subtotal(MealType.LUNCH)) and hasText("770 kcal"))
        composeRule.onNodeWithTag(MealTags.subtotal(MealType.BREAKFAST)).assert(hasText("200 kcal"))
        composeRule.onNodeWithTag(MealTags.subtotal(MealType.DINNER)).assertDoesNotExist()
        composeRule.onNodeWithTag(MealTags.CONSUMED).assert(hasText("970 kcal"))
    }

    @Test
    fun withProfileShowsConsumedTargetAndRemaining() {
        saveReferenceProfile()
        openMealsTab()

        logMeal(MealType.LUNCH, "Paella", "650")

        await(hasTestTag(MealTags.BALANCE) and hasText("892 kcal left"))
        composeRule.onNodeWithTag(MealTags.CONSUMED).assert(hasText("650 kcal"))
        composeRule.onNodeWithTag(MealTags.TARGET).assert(hasText("1542 kcal"))
        composeRule.onNodeWithTag(MealTags.PROFILE_PROMPT).assertDoesNotExist()

        logMeal(MealType.DINNER, "Pizza", "1050")
        await(hasTestTag(MealTags.BALANCE) and hasText("158 kcal over"))
    }

    @Test
    fun withoutProfileShowsConsumedAndProfilePrompt() {
        openMealsTab()
        logMeal(MealType.LUNCH, "Paella", "650")

        await(hasTestTag(MealTags.CONSUMED) and hasText("650 kcal"))
        composeRule.onNodeWithText("kcal left", substring = true).assertDoesNotExist()
        composeRule.onNodeWithTag(MealTags.TARGET).assertDoesNotExist()
        composeRule
            .onNodeWithText("Set up your profile to see your daily calorie target.")
            .performScrollTo()
            .assertIsDisplayed()

        clickTag(MealTags.SET_UP_PROFILE)

        awaitText("Your profile")
        composeRule.onNodeWithTag(TopLevelDestination.PROFILE.testTag).assertIsSelected()
    }

    @Test
    fun previousDayKeepsItsOwnEntries() {
        openMealsTab()
        logMeal(MealType.LUNCH, "Paella", "650")
        composeRule.onNodeWithTag(MealTags.DATE).assert(hasText("Today"))
        composeRule.onNodeWithTag(MealTags.NEXT_DAY).assertIsNotEnabled()

        clickTag(MealTags.PREVIOUS_DAY)
        await(hasTestTag(MealTags.DATE) and hasText("Sunday, 3 January"))
        composeRule.onNodeWithTag(MealTags.NEXT_DAY).assertIsEnabled()
        composeRule.onNodeWithText("Paella").assertDoesNotExist()
        tapAdd(MealType.BREAKFAST)
        composeRule.onNodeWithText("Sunday, 3 January").assertIsDisplayed()
        fillAndSave(name = "Toast", kcal = "200")
        await(hasText("Toast") and isInGroup(MealType.BREAKFAST))
        composeRule.onNodeWithTag(MealTags.DATE).assert(hasText("Sunday, 3 January"))
        composeRule.onNodeWithTag(MealTags.CONSUMED).assert(hasText("200 kcal"))

        clickTag(MealTags.NEXT_DAY)

        await(hasTestTag(MealTags.DATE) and hasText("Today"))
        await(hasText("Paella") and isInGroup(MealType.LUNCH))
        composeRule.onNodeWithText("Toast").assertDoesNotExist()
        composeRule.onNodeWithTag(MealTags.CONSUMED).assert(hasText("650 kcal"))
        composeRule.onNodeWithTag(MealTags.NEXT_DAY).assertIsNotEnabled()
        val sunday = onBackgroundThread { mealLogRepository().entriesOn(LocalDate(2027, 1, 3)).first() }
        assertEquals(listOf("Toast"), sunday.map { it.name })
    }

    @Test
    fun homeCardFollowsTodaysLog() {
        saveReferenceProfile()
        val inHomeCard = hasAnyAncestor(hasTestTag(HomeTags.TODAYS_CALORIES))
        await(hasTestTag(MealTags.BALANCE) and hasText("1542 kcal left") and inHomeCard)
        composeRule.onNode(hasTestTag(MealTags.CONSUMED) and inHomeCard).assert(hasText("0 kcal"))
        composeRule.onNode(hasTestTag(MealTags.TARGET) and inHomeCard).assert(hasText("1542 kcal"))

        clickTag(HomeTags.LOG_MEAL)

        // The form opens for today inside the Meals tab, with no meal type preselected.
        await(hasTestTag(MealTags.NAME))
        composeRule.onNodeWithTag(TopLevelDestination.MEALS.testTag).assertIsSelected()
        composeRule.onNodeWithText("Monday, 4 January").assertIsDisplayed()
        MealType.entries.forEach {
            composeRule
                .onNodeWithTag(
                    MealTags.type(it),
                ).performScrollTo()
                .assertIsNotSelected()
        }
        replaceText(MealTags.NAME, "Paella")
        replaceText(MealTags.KCAL, "650")
        clickTag(MealTags.SAVE)
        composeRule.onNodeWithText("Choose a meal").performScrollTo().assertIsDisplayed()
        clickTag(MealTags.type(MealType.LUNCH))
        save()
        await(hasText("Paella") and isInGroup(MealType.LUNCH))

        openTab(TopLevelDestination.HOME)

        await(hasTestTag(MealTags.BALANCE) and hasText("892 kcal left") and inHomeCard)
        composeRule.onNode(hasTestTag(MealTags.CONSUMED) and inHomeCard).assert(hasText("650 kcal"))
    }

    @Test
    fun logMealFromHomeShowsTodayEvenIfMealsWasLeftOnAPastDay() {
        openMealsTab()
        clickTag(MealTags.PREVIOUS_DAY)
        await(hasTestTag(MealTags.DATE) and hasText("Sunday, 3 January"))
        openTab(TopLevelDestination.HOME)

        clickTag(HomeTags.LOG_MEAL)
        await(hasTestTag(MealTags.NAME))
        composeRule.onNodeWithText("Monday, 4 January").assertIsDisplayed()
        clickTag(MealTags.type(MealType.LUNCH))
        fillAndSave(name = "Paella", kcal = "650")

        await(hasTestTag(MealTags.DATE) and hasText("Today"))
        await(hasText("Paella") and isInGroup(MealType.LUNCH))
        composeRule.onNodeWithTag(MealTags.CONSUMED).assert(hasText("650 kcal"))
    }

    @Test
    fun cancelLogMealFromHomeShowsTodayEvenIfMealsWasLeftOnAPastDay() {
        openMealsTab()
        clickTag(MealTags.PREVIOUS_DAY)
        await(hasTestTag(MealTags.DATE) and hasText("Sunday, 3 January"))
        openTab(TopLevelDestination.HOME)

        clickTag(HomeTags.LOG_MEAL)
        await(hasTestTag(MealTags.NAME))
        tapTag(MealTags.CANCEL)

        await(hasTestTag(MealTags.DATE) and hasText("Today"))
        composeRule.onNodeWithTag(MealTags.NEXT_DAY).assertIsNotEnabled()
    }

    @Test
    fun homeCardWithoutProfileInvitesToSetItUp() {
        val inHomeCard = hasAnyAncestor(hasTestTag(HomeTags.TODAYS_CALORIES))
        await(hasTestTag(MealTags.CONSUMED) and hasText("0 kcal") and inHomeCard)
        composeRule.onNode(hasTestTag(MealTags.BALANCE) and inHomeCard).assertDoesNotExist()

        clickTag(MealTags.SET_UP_PROFILE)

        awaitText("Your profile")
        composeRule.onNodeWithTag(TopLevelDestination.PROFILE.testTag).assertIsSelected()
    }

    @Test
    @Config(qualifiers = "es")
    fun spanishLocaleShowsMealLogInSpanish() {
        saveReferenceProfile()
        composeRule.onNodeWithTag(TopLevelDestination.MEALS.testTag).assert(hasText("Comidas"))
        awaitText("Calorías de hoy")
        composeRule.onNodeWithText("Registrar comida").performScrollTo().assertIsDisplayed()

        openMealsTab()
        composeRule.onNodeWithTag(MealTags.DATE).assert(hasText("Hoy"))
        composeRule.onNode(hasText("Desayuno") and isInGroup(MealType.BREAKFAST)).assertExists()
        composeRule.onNode(hasText("Comida") and isInGroup(MealType.LUNCH)).assertExists()
        composeRule.onNode(hasText("Cena") and isInGroup(MealType.DINNER)).assertExists()
        composeRule.onNode(hasText("Tentempié") and isInGroup(MealType.SNACK)).assertExists()
        logMeal(MealType.LUNCH, "Paella", "650")

        await(hasTestTag(MealTags.BALANCE) and hasText("892 kcal restantes"))
        composeRule.onNodeWithText("Consumidas").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Objetivo").performScrollTo().assertIsDisplayed()
        clickTag(MealTags.PREVIOUS_DAY)
        await(hasTestTag(MealTags.DATE) and hasText("Domingo, 3 de enero"))
    }

    /** Adds an entry from a group's Add button and waits until the day view shows it. */
    private fun logMeal(
        mealType: MealType,
        name: String,
        kcal: String,
    ) {
        tapAdd(mealType)
        fillAndSave(name = name, kcal = kcal)
        await(hasText(name) and isInGroup(mealType))
    }

    private fun tapAdd(mealType: MealType) {
        await(hasTestTag(MealTags.add(mealType)))
        clickTag(MealTags.add(mealType))
        await(hasTestTag(MealTags.NAME))
    }

    private fun fillAndSave(
        name: String,
        kcal: String,
    ) {
        replaceText(MealTags.NAME, name)
        replaceText(MealTags.KCAL, kcal)
        save()
    }

    /** Saving goes through Room on the IO dispatcher; the form then closes and the day view comes back. */
    private fun save() {
        clickTag(MealTags.SAVE)
        composeRule.waitUntilDoesNotExist(hasTestTag(MealTags.SAVE), TIMEOUT_MILLIS)
        await(hasTestTag(MealTags.PREVIOUS_DAY))
    }

    private fun openEntry(entryId: Long) {
        await(hasTestTag(MealTags.entry(entryId)))
        clickTag(MealTags.entry(entryId))
        // The form appears filled once the entry has been read from the database.
        await(hasTestTag(MealTags.NAME))
        await(hasTestTag(MealTags.DELETE) and isEnabled())
    }

    private fun requestDelete() {
        tapTag(MealTags.DELETE)
        await(hasTestTag(MealTags.DELETE_DIALOG))
    }

    /**
     * Runs [block] off the main thread while the test keeps pumping the main looper. A `runBlocking` here would block
     * Robolectric's main thread, and any work the storage layer or a collector posts to it would then never run.
     */
    private fun <T> onBackgroundThread(block: suspend () -> T): T {
        val result = CoroutineScope(Dispatchers.IO).async { block() }
        composeRule.waitUntil(TIMEOUT_MILLIS) {
            // waitUntil does not run the main looper by itself, and DataStore may need it to finish its first read.
            composeRule.waitForIdle()
            result.isCompleted
        }
        return result.getCompleted()
    }

    private fun saveReferenceProfile() {
        onBackgroundThread { GlobalContext.get().get<UserProfileRepository>().save(REFERENCE_PROFILE) }
    }

    private fun mealLogRepository(): MealLogRepository = GlobalContext.get().get()

    private fun openMealsTab() {
        openTab(TopLevelDestination.MEALS)
        await(hasTestTag(MealTags.PREVIOUS_DAY))
    }

    private fun openTab(destination: TopLevelDestination) {
        composeRule.onNodeWithTag(destination.testTag).performClick()
        composeRule.waitForIdle()
    }

    /** For nodes outside scrollable containers: the form's top bar and the dialog. */
    private fun tapTag(tag: String) {
        composeRule.onNodeWithTag(tag).performClick()
        composeRule.waitForIdle()
    }

    /** For nodes inside the scrollable day view, form or Home column, which may be off-screen. */
    private fun clickTag(tag: String) {
        composeRule.onNodeWithTag(tag).performScrollTo().performClick()
        composeRule.waitForIdle()
    }

    private fun replaceText(
        tag: String,
        text: String,
    ) {
        composeRule.onNodeWithTag(tag).performScrollTo().performTextReplacement(text)
    }

    private fun hasEditableText(text: String): SemanticsMatcher =
        SemanticsMatcher.expectValue(SemanticsProperties.EditableText, AnnotatedString(text))

    private fun isInGroup(mealType: MealType): SemanticsMatcher = hasAnyAncestor(hasTestTag(MealTags.group(mealType)))

    private fun awaitText(text: String) = await(hasText(text))

    /** Meals and the profile are stored and observed on the IO dispatcher, so updates appear asynchronously. */
    private fun await(matcher: SemanticsMatcher) {
        composeRule.waitUntilAtLeastOneExists(matcher, TIMEOUT_MILLIS)
    }

    private companion object {
        const val TIMEOUT_MILLIS = 5_000L

        // Every test starts with an empty database, so entries get ids in creation order.
        const val FIRST_ENTRY_ID = 1L

        val TODAY = LocalDate(2027, 1, 4)

        /** Female, 37 years on 2027-01-04, 60 kg, 165 cm, sedentary, maintaining: 1542 kcal/day. */
        val REFERENCE_PROFILE =
            UserProfile(
                birthDate = LocalDate(1990, 1, 4),
                sex = Sex.FEMALE,
                weightKg = 60.0,
                heightCm = 165.0,
                activityLevel = ActivityLevel.SEDENTARY,
                goal = WeightGoal.MAINTAIN,
            )
    }
}
