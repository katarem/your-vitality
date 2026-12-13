package com.katarem.yourvitality

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.text.AnnotatedString
import com.katarem.yourvitality.navigation.TopLevelDestination
import com.katarem.yourvitality.ui.home.HomeTags
import com.katarem.yourvitality.ui.workout.WorkoutTags
import com.katarem.yourvitality.ui.workout.WorkoutTags.ExerciseField
import kotlinx.datetime.DayOfWeek
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.stopKoin
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Workout plans end to end with the real app wiring: a fresh in-memory database per test and a fixed clock on
 * Monday 2027-01-04 in Madrid, so a Monday plan is today's workout on Home. A plan opens read-only (view mode);
 * Edit switches to the form, Save returns to the view, Cancel or the system back discard the changes.
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "en")
class WorkoutPlansFlowTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @After
    fun tearDown() {
        stopKoin()
    }

    @Test
    fun planCreatedFromThePlansTabIsTodaysWorkoutOnMonday() {
        awaitText("No workout plan yet")
        composeRule.onNodeWithTag(HomeTags.CREATE_PLAN).performClick()

        // Home's button opens an empty new-plan form inside the Plans tab.
        await(hasTestTag(WorkoutTags.NAME))
        composeRule.onNodeWithTag(WorkoutTags.NAME).assert(hasEditableText(""))
        composeRule.onNodeWithText("New plan").assertIsDisplayed()
        composeRule.onNodeWithTag(TopLevelDestination.PLANS.testTag).assertIsSelected()
        fillPlan(FULL_BODY)
        save()

        composeRule.onNodeWithTag(WorkoutTags.NAME).assertDoesNotExist()
        composeRule.onNodeWithText("Full body").assertIsDisplayed()
        awaitText("Active")
        composeRule.onNodeWithText("Squat · 4 x 8 · 60 kg").assertIsDisplayed()
        composeRule.onNodeWithText("Push-up · 3 x 15").assertIsDisplayed()
        backToList()
        await(isPlanItem(FULL_BODY_ID) and hasText("Full body") and hasText("Active"))
        openHome()
        awaitText("Today's workout")
        composeRule.onNodeWithText("Squat").assertIsDisplayed()
        composeRule.onNodeWithText("4 x 8 · 60 kg").assertIsDisplayed()
        composeRule.onNodeWithText("Push-up").assertIsDisplayed()
        // Exact match: the bodyweight row carries no weight.
        composeRule.onNodeWithText("3 x 15").assertIsDisplayed()
        composeRule.onNodeWithText("3 x 15 ·", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("No workout plan yet").assertDoesNotExist()
    }

    @Test
    fun editingThePlanUpdatesTheViewTheListAndHome() {
        openPlansTab()
        createPlan(FULL_BODY)

        tapEdit()
        replaceText(WorkoutTags.exercise(DayOfWeek.MONDAY, 0, ExerciseField.REPS), "10")
        save()
        awaitText("Squat · 4 x 10 · 60 kg")
        openHome()
        awaitText("4 x 10 · 60 kg")

        // The Plans tab comes back on the plan it was showing.
        openPlansTab()
        await(hasTestTag(WorkoutTags.PLAN_VIEW))
        tapEdit()
        clickTag(WorkoutTags.day(DayOfWeek.MONDAY))
        clickTag(WorkoutTags.day(DayOfWeek.WEDNESDAY))
        addExercise(DayOfWeek.WEDNESDAY, index = 0, ExerciseInput("Squat", sets = "4", reps = "8", weightKg = "60"))
        save()
        awaitText("Wednesday")
        composeRule.onNodeWithText("Monday").assertDoesNotExist()
        backToList()
        await(isPlanItem(FULL_BODY_ID) and hasText("Wed"))
        composeRule.onNode(isPlanItem(FULL_BODY_ID) and hasText("Mon")).assertDoesNotExist()
        openHome()
        awaitText("Rest day")
        composeRule.onNodeWithText("Next workout: Wednesday").assertIsDisplayed()
    }

    @Test
    fun onlyPlanCannotBeDeletedAndSaysWhy() {
        openPlansTab()
        createPlan(FULL_BODY)
        backToList()

        openPlan(FULL_BODY_ID)

        awaitText(LAST_PLAN_NOTICE)
        composeRule.onNodeWithTag(WorkoutTags.DELETE).assertIsNotEnabled()
        composeRule.onNodeWithTag(WorkoutTags.LAST_PLAN_NOTICE).assertIsDisplayed()
        composeRule.onNodeWithText(LAST_PLAN_NOTICE).assertIsDisplayed()

        // Delete belongs to the view mode only.
        tapEdit()
        composeRule.onNodeWithTag(WorkoutTags.DELETE).assertDoesNotExist()
        composeRule.onNodeWithTag(WorkoutTags.LAST_PLAN_NOTICE).assertDoesNotExist()
    }

    @Test
    fun deletingTheActivePlanAsksForConfirmationAndActivatesTheOtherPlan() {
        openPlansTab()
        createPlan(FULL_BODY)
        backToList()
        createPlan(UPPER_BODY)
        backToList()
        await(isPlanItem(UPPER_BODY_ID))

        openPlan(FULL_BODY_ID)
        requestDelete()
        tapTag(WorkoutTags.DELETE_CANCEL)
        composeRule.waitUntilDoesNotExist(hasTestTag(WorkoutTags.DELETE_DIALOG), TIMEOUT_MILLIS)
        composeRule.onNodeWithTag(WorkoutTags.PLAN_VIEW).assertIsDisplayed()
        composeRule.onNodeWithText("Full body").assertIsDisplayed()

        requestDelete()
        tapTag(WorkoutTags.DELETE_CONFIRM)

        await(isPlanItem(UPPER_BODY_ID) and hasText("Upper body") and hasText("Active"))
        composeRule.waitUntilDoesNotExist(isPlanItem(FULL_BODY_ID), TIMEOUT_MILLIS)
        openHome()
        awaitText("Bench press")
        composeRule.onNodeWithText("4 x 8 · 40 kg").assertIsDisplayed()
        composeRule.onNodeWithText("No workout plan yet").assertDoesNotExist()
    }

    @Test
    fun choosingAnotherActivePlanMakesHomeFollowIt() {
        openPlansTab()
        createPlan(FULL_BODY)
        backToList()
        createPlan(UPPER_BODY)
        backToList()
        await(isPlanItem(FULL_BODY_ID) and hasText("Active"))

        clickTag(WorkoutTags.setActive(UPPER_BODY_ID))

        await(isPlanItem(UPPER_BODY_ID) and hasText("Active"))
        composeRule.onNode(isPlanItem(FULL_BODY_ID) and hasText("Active")).assertDoesNotExist()
        composeRule.onNodeWithTag(WorkoutTags.setActive(FULL_BODY_ID)).assertExists()
        openHome()
        awaitText("Bench press")
        composeRule.onNodeWithText("Squat").assertDoesNotExist()
    }

    @Test
    fun openingAPlanShowsItReadOnly() {
        openPlansTab()
        createPlan(FULL_BODY)
        backToList()

        openPlan(FULL_BODY_ID)

        composeRule.onNodeWithTag(WorkoutTags.PLAN_VIEW).assertIsDisplayed()
        composeRule.onAllNodes(hasSetTextAction()).assertCountEquals(0)
        composeRule.onNodeWithTag(WorkoutTags.NAME).assertDoesNotExist()
        composeRule.onNodeWithTag(WorkoutTags.SAVE).assertDoesNotExist()
        composeRule.onNodeWithTag(WorkoutTags.CANCEL_EDIT).assertDoesNotExist()
        composeRule.onNodeWithTag(WorkoutTags.EDIT).assertIsDisplayed()
        composeRule.onNodeWithText("Full body").assertIsDisplayed()
        composeRule.onNodeWithText("Active").assertIsDisplayed()
        composeRule.onNodeWithText("Monday").assertIsDisplayed()
        composeRule.onNodeWithText("Squat · 4 x 8 · 60 kg").assertIsDisplayed()
        composeRule.onNodeWithText("Push-up · 3 x 15").assertIsDisplayed()
    }

    @Test
    fun editPrefillsTheFormAndSaveReturnsToTheView() {
        openPlansTab()
        createPlan(FULL_BODY)
        backToList()
        openPlan(FULL_BODY_ID)

        tapEdit()

        composeRule.onNodeWithTag(WorkoutTags.NAME).assert(hasEditableText("Full body"))
        composeRule.onNodeWithTag(squatField(ExerciseField.REPS)).assert(hasEditableText("8"))
        composeRule.onNodeWithTag(squatField(ExerciseField.USES_WEIGHT)).performScrollTo().assertIsOn()
        composeRule.onNodeWithTag(squatField(ExerciseField.WEIGHT)).assert(hasEditableText("60"))
        replaceText(squatField(ExerciseField.REPS), "10")
        save()

        composeRule.onNodeWithTag(WorkoutTags.PLAN_VIEW).assertIsDisplayed()
        composeRule.onNodeWithTag(WorkoutTags.NAME).assertDoesNotExist()
        composeRule.onNodeWithText("Squat · 4 x 10 · 60 kg").assertIsDisplayed()
        // Still on the plan screen: Save does not go back to the list.
        composeRule.onNodeWithTag(WorkoutTags.PLAN_LIST).assertDoesNotExist()
    }

    @Test
    fun cancelAndSystemBackDiscardChanges() {
        openPlansTab()
        createPlan(FULL_BODY)

        tapEdit()
        replaceText(squatField(ExerciseField.REPS), "12")
        tapTag(WorkoutTags.CANCEL_EDIT)
        await(hasTestTag(WorkoutTags.PLAN_VIEW))
        composeRule.onNodeWithText("Squat · 4 x 8 · 60 kg").assertIsDisplayed()

        tapEdit()
        replaceText(squatField(ExerciseField.REPS), "12")
        pressSystemBack()
        await(hasTestTag(WorkoutTags.PLAN_VIEW))
        composeRule.onNodeWithTag(WorkoutTags.NAME).assertDoesNotExist()
        composeRule.onNodeWithText("Squat · 4 x 8 · 60 kg").assertIsDisplayed()
        composeRule.onNodeWithText("Squat · 4 x 12 · 60 kg").assertDoesNotExist()

        // From view mode the system back goes back to the list as usual.
        backToList()
        await(isPlanItem(FULL_BODY_ID))
        openHome()
        awaitText("4 x 8 · 60 kg")
        composeRule.onNodeWithText("4 x 12 · 60 kg").assertDoesNotExist()
    }

    @Test
    fun cancellingANewPlanSavesNothing() {
        openPlansTab()
        await(hasTestTag(WorkoutTags.PLANS_EMPTY))

        tapTag(WorkoutTags.NEW_PLAN)
        replaceText(WorkoutTags.NAME, "Legs")
        tapTag(WorkoutTags.CANCEL_EDIT)
        await(hasTestTag(WorkoutTags.PLANS_EMPTY))
        composeRule.onNodeWithTag(WorkoutTags.PLAN_VIEW).assertDoesNotExist()
        composeRule.onNode(isPlanItem(FULL_BODY_ID)).assertDoesNotExist()

        tapTag(WorkoutTags.NEW_PLAN)
        replaceText(WorkoutTags.NAME, "Legs")
        pressSystemBack()
        await(hasTestTag(WorkoutTags.PLANS_EMPTY))
        composeRule.onNodeWithTag(WorkoutTags.PLAN_VIEW).assertDoesNotExist()
        composeRule.onNode(isPlanItem(FULL_BODY_ID)).assertDoesNotExist()
    }

    @Test
    fun homeCreatePlanAlwaysOpensAnEmptyFormOverThePlanList() {
        openPlansTab()
        await(hasTestTag(WorkoutTags.PLANS_EMPTY))
        tapTag(WorkoutTags.NEW_PLAN)
        replaceText(WorkoutTags.NAME, "Old draft")
        openHome()

        composeRule.onNodeWithTag(HomeTags.CREATE_PLAN).performClick()

        await(hasTestTag(WorkoutTags.NAME))
        composeRule.onNodeWithTag(WorkoutTags.NAME).assert(hasEditableText(""))
        tapTag(WorkoutTags.CANCEL_EDIT)
        await(hasTestTag(WorkoutTags.PLANS_EMPTY))
        composeRule.onNodeWithTag(WorkoutTags.NAME).assertDoesNotExist()
        composeRule.onNodeWithText("Old draft").assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "es")
    fun spanishLocaleShowsPlansAndTodaysWorkoutInSpanish() {
        awaitText("Aún no tienes un plan de entrenamiento")
        composeRule.onNodeWithText("Planes").assertIsDisplayed()

        openPlansTab()
        createPlan(
            PlanInput(
                name = "Cuerpo completo",
                exercisesByDay =
                    mapOf(DayOfWeek.WEDNESDAY to listOf(ExerciseInput("Sentadilla", "4", "8", weightKg = "60"))),
            ),
        )
        awaitText("Activo")
        composeRule.onNodeWithText("Miércoles").assertIsDisplayed()
        composeRule.onNodeWithText("Sentadilla · 4 x 8 · 60 kg").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Editar plan").assertIsDisplayed()
        backToList()
        await(isPlanItem(FULL_BODY_ID) and hasText("Mié"))
        openHome()

        awaitText("Entrenamiento de hoy")
        composeRule.onNodeWithText("Día de descanso").assertIsDisplayed()
        composeRule.onNodeWithText("Próximo entrenamiento: Miércoles").assertIsDisplayed()
    }

    /** Creates a plan from the list's "New plan" button; it ends in the new plan's view mode. */
    private fun createPlan(plan: PlanInput) {
        tapTag(WorkoutTags.NEW_PLAN)
        fillPlan(plan)
        save()
        composeRule.onNodeWithText(plan.name).assertIsDisplayed()
    }

    private fun fillPlan(plan: PlanInput) {
        replaceText(WorkoutTags.NAME, plan.name)
        plan.exercisesByDay.forEach { (day, exercises) ->
            clickTag(WorkoutTags.day(day))
            exercises.forEachIndexed { index, exercise -> addExercise(day, index, exercise) }
        }
    }

    private fun addExercise(
        day: DayOfWeek,
        index: Int,
        exercise: ExerciseInput,
    ) {
        clickTag(WorkoutTags.addExercise(day))
        replaceText(WorkoutTags.exercise(day, index, ExerciseField.NAME), exercise.name)
        replaceText(WorkoutTags.exercise(day, index, ExerciseField.SETS), exercise.sets)
        replaceText(WorkoutTags.exercise(day, index, ExerciseField.REPS), exercise.reps)
        if (exercise.weightKg != null) {
            clickTag(WorkoutTags.exercise(day, index, ExerciseField.USES_WEIGHT))
            replaceText(WorkoutTags.exercise(day, index, ExerciseField.WEIGHT), exercise.weightKg)
        }
    }

    /** Saving goes through Room on the IO dispatcher; the screen then switches to the plan's view mode. */
    private fun save() {
        clickTag(WorkoutTags.SAVE)
        composeRule.waitUntilDoesNotExist(hasTestTag(WorkoutTags.SAVE), TIMEOUT_MILLIS)
        await(hasTestTag(WorkoutTags.PLAN_VIEW))
    }

    private fun openPlan(planId: Long) {
        await(isPlanItem(planId))
        composeRule.onNodeWithTag(WorkoutTags.plan(planId)).performScrollTo().performClick()
        // The view appears once the plan has been read from the database.
        await(hasTestTag(WorkoutTags.PLAN_VIEW))
    }

    private fun tapEdit() {
        await(hasTestTag(WorkoutTags.EDIT) and isEnabled())
        tapTag(WorkoutTags.EDIT)
        await(hasTestTag(WorkoutTags.NAME))
    }

    /** The delete button is enabled only after the plan screen has seen that another plan exists. */
    private fun requestDelete() {
        await(hasTestTag(WorkoutTags.DELETE) and isEnabled())
        tapTag(WorkoutTags.DELETE)
        await(hasTestTag(WorkoutTags.DELETE_DIALOG))
    }

    private fun pressSystemBack() {
        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()
    }

    /** From a plan's view mode, the system back returns to the plan list. */
    private fun backToList() {
        await(hasTestTag(WorkoutTags.PLAN_VIEW))
        pressSystemBack()
        await(hasTestTag(WorkoutTags.NEW_PLAN))
    }

    private fun squatField(field: ExerciseField): String = WorkoutTags.exercise(DayOfWeek.MONDAY, 0, field)

    private fun openHome() = openTab(TopLevelDestination.HOME)

    private fun openPlansTab() = openTab(TopLevelDestination.PLANS)

    private fun openTab(destination: TopLevelDestination) {
        composeRule.onNodeWithTag(destination.testTag).performClick()
        composeRule.waitForIdle()
    }

    /** For nodes outside scrollable containers: the floating action button, the top bar and the dialog. */
    private fun tapTag(tag: String) {
        composeRule.onNodeWithTag(tag).performClick()
        composeRule.waitForIdle()
    }

    /** For nodes inside the editor form or the plan list, which may be off-screen. */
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

    private fun isPlanItem(planId: Long): SemanticsMatcher = hasTestTag(WorkoutTags.plan(planId))

    private fun awaitText(text: String) = await(hasText(text))

    /** Plans are stored and observed through Room on the IO dispatcher, so updates appear asynchronously. */
    private fun await(matcher: SemanticsMatcher) {
        composeRule.waitUntilAtLeastOneExists(matcher, TIMEOUT_MILLIS)
    }

    private data class ExerciseInput(
        val name: String,
        val sets: String,
        val reps: String,
        val weightKg: String? = null,
    )

    private data class PlanInput(
        val name: String,
        val exercisesByDay: Map<DayOfWeek, List<ExerciseInput>>,
    )

    private companion object {
        const val TIMEOUT_MILLIS = 5_000L

        // Every test starts with an empty database, so plans get ids in creation order.
        const val FULL_BODY_ID = 1L
        const val UPPER_BODY_ID = 2L

        const val LAST_PLAN_NOTICE = "Your only plan can't be deleted. Create another plan first."

        val FULL_BODY =
            PlanInput(
                name = "Full body",
                exercisesByDay =
                    mapOf(
                        DayOfWeek.MONDAY to
                            listOf(
                                ExerciseInput("Squat", sets = "4", reps = "8", weightKg = "60"),
                                ExerciseInput("Push-up", sets = "3", reps = "15"),
                            ),
                    ),
            )

        val UPPER_BODY =
            PlanInput(
                name = "Upper body",
                exercisesByDay =
                    mapOf(
                        DayOfWeek.MONDAY to
                            listOf(ExerciseInput("Bench press", sets = "4", reps = "8", weightKg = "40")),
                    ),
            )
    }
}
