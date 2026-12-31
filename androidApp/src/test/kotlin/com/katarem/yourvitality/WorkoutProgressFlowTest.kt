package com.katarem.yourvitality

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import com.katarem.yourvitality.domain.workout.Exercise
import com.katarem.yourvitality.domain.workout.ExerciseLoad
import com.katarem.yourvitality.domain.workout.TrainingDay
import com.katarem.yourvitality.domain.workout.WorkoutCompletionRepository
import com.katarem.yourvitality.domain.workout.WorkoutPlan
import com.katarem.yourvitality.domain.workout.WorkoutPlanRepository
import com.katarem.yourvitality.ui.home.HomeTags
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.datetime.DayOfWeek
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
 * Marking today's workout as done from Home, with the real app wiring: a fresh in-memory database per test and a
 * fixed clock on Monday 2027-01-04 10:00 in Madrid.
 */
@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "en")
class WorkoutProgressFlowTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @After
    fun tearDown() {
        stopKoin()
    }

    @Test
    fun beforeTheFirstPlanThereIsNoStreakNoWeekAndNoMarkAsDone() {
        await(hasText("No workout plan yet"))

        composeRule.onNodeWithTag(HomeTags.STREAK).assertDoesNotExist()
        composeRule.onNodeWithTag(HomeTags.THIS_WEEK).assertDoesNotExist()
        composeRule.onNodeWithTag(HomeTags.MARK_DONE).assertDoesNotExist()
    }

    @Test
    fun markingTodaysWorkoutDoneUpdatesTheCardTheStreakAndTheWeekAndSurvivesRecreation() {
        savePlan(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY)
        await(hasTestTag(HomeTags.MARK_DONE))
        composeRule.onNodeWithTag(HomeTags.STREAK).assert(hasText("Current streak: 0 days"))
        await(hasContentDescription("Monday: pending"))
        composeRule.onNodeWithText("0 of 2 training days done").performScrollTo().assertIsDisplayed()

        clickTag(HomeTags.MARK_DONE)

        await(hasTestTag(HomeTags.WORKOUT_DONE) and hasText("Workout done. Well done!"))
        composeRule.onNodeWithTag(HomeTags.MARK_DONE).assertDoesNotExist()
        await(hasTestTag(HomeTags.STREAK) and hasText("Current streak: 1 day"))
        await(hasContentDescription("Monday: done"))
        await(hasContentDescription("Wednesday: pending"))
        composeRule.onNodeWithText("1 of 2 training days done").performScrollTo().assertIsDisplayed()
        assertEquals(setOf(MONDAY), onBackgroundThread { completionRepository().completedDates.first() })

        // A new activity and ViewModel read the completion back from the database.
        composeRule.activityRule.scenario.recreate()
        await(hasTestTag(HomeTags.WORKOUT_DONE))
        await(hasTestTag(HomeTags.STREAK) and hasText("Current streak: 1 day"))
    }

    @Test
    fun undoTakesTheCompletionBack() {
        savePlan(DayOfWeek.MONDAY)
        await(hasTestTag(HomeTags.MARK_DONE))
        clickTag(HomeTags.MARK_DONE)
        await(hasTestTag(HomeTags.UNDO_DONE))

        clickTag(HomeTags.UNDO_DONE)

        await(hasTestTag(HomeTags.MARK_DONE))
        composeRule.onNodeWithTag(HomeTags.WORKOUT_DONE).assertDoesNotExist()
        await(hasTestTag(HomeTags.STREAK) and hasText("Current streak: 0 days"))
        await(hasContentDescription("Monday: pending"))
        assertEquals(emptySet<LocalDate>(), onBackgroundThread { completionRepository().completedDates.first() })
    }

    @Test
    fun aRestDayShowsTheStreakAndTheWeekButNoMarkAsDone() {
        // Monday is a rest day for this plan.
        savePlan(DayOfWeek.TUESDAY, DayOfWeek.THURSDAY)
        await(hasText("Rest day"))

        await(hasTestTag(HomeTags.STREAK) and hasText("Current streak: 0 days"))
        await(hasContentDescription("Tuesday: pending"))
        await(hasContentDescription("Thursday: pending"))
        composeRule.onNodeWithTag(HomeTags.MARK_DONE).assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w320dp-h640dp")
    fun aSevenDayPlanFitsEveryDayOfTheWeekOnANarrowPhone() {
        savePlan(*DayOfWeek.entries.toTypedArray())
        await(hasContentDescription("Sunday: pending"))

        DayOfWeek.entries.forEach { dayOfWeek ->
            val name = dayOfWeek.name.lowercase().replaceFirstChar { it.uppercase() }
            composeRule
                .onNode(hasContentDescription("$name: pending"))
                .performScrollTo()
                .assertIsDisplayed()
                .assertWidthIsAtLeast(MIN_BADGE_SIZE)
                .assertHeightIsAtLeast(MIN_BADGE_SIZE)
        }
    }

    @Test
    @Config(qualifiers = "es")
    fun spanishLocaleShowsTheProgressInSpanish() {
        savePlan(DayOfWeek.MONDAY)
        await(hasText("Marcar como hecho"))
        await(hasTestTag(HomeTags.STREAK) and hasText("Racha actual: 0 días"))

        clickTag(HomeTags.MARK_DONE)

        await(hasText("Entrenamiento hecho. ¡Buen trabajo!"))
        await(hasTestTag(HomeTags.STREAK) and hasText("Racha actual: 1 día"))
        await(hasText("Esta semana"))
        await(hasContentDescription("Lunes: hecho"))
    }

    private fun savePlan(vararg weekdays: DayOfWeek) {
        val plan =
            WorkoutPlan(
                id = 0,
                name = "Full body",
                days = weekdays.map { TrainingDay(it, listOf(Exercise("Squat", 4, 8, ExerciseLoad.Weighted(60.0)))) },
            )
        onBackgroundThread { GlobalContext.get().get<WorkoutPlanRepository>().save(plan) }
    }

    private fun completionRepository(): WorkoutCompletionRepository = GlobalContext.get().get()

    /** For nodes inside the scrollable Home column, which may be off-screen. */
    private fun clickTag(tag: String) {
        composeRule.onNodeWithTag(tag).performScrollTo().performClick()
        composeRule.waitForIdle()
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

    /** Plans and completions are stored and observed on the IO dispatcher, so updates appear asynchronously. */
    private fun await(matcher: SemanticsMatcher) {
        composeRule.waitUntilAtLeastOneExists(matcher, TIMEOUT_MILLIS)
    }

    private companion object {
        const val TIMEOUT_MILLIS = 5_000L
        val MIN_BADGE_SIZE = 32.dp
        val MONDAY = LocalDate(2027, 1, 4)
    }
}
