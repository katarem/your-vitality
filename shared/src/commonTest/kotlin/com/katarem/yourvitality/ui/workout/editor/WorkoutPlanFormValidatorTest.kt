package com.katarem.yourvitality.ui.workout.editor

import com.katarem.yourvitality.domain.workout.Exercise
import com.katarem.yourvitality.domain.workout.ExerciseLoad
import com.katarem.yourvitality.domain.workout.TrainingDay
import com.katarem.yourvitality.domain.workout.WorkoutPlan
import kotlinx.collections.immutable.persistentListOf
import kotlinx.datetime.DayOfWeek
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class WorkoutPlanFormValidatorTest {
    private val squat =
        ExerciseDraft(rowId = 1, name = "Squat", sets = "4", reps = "8", usesWeight = true, weightKg = "60")
    private val pushUp = ExerciseDraft(rowId = 2, name = "Push-up", sets = "3", reps = "15")

    @Test
    fun validFormProducesThePlanWithTrimmedNamesAndDaysInWeekOrder() {
        val result =
            WorkoutPlanFormValidator.validate(
                planId = 7,
                name = "  Full body  ",
                days =
                    listOf(
                        TrainingDayDraft(DayOfWeek.FRIDAY, persistentListOf(pushUp)),
                        TrainingDayDraft(DayOfWeek.MONDAY, persistentListOf(squat.copy(name = " Squat "), pushUp)),
                    ),
            )

        assertEquals(
            WorkoutPlanValidation.Valid(
                WorkoutPlan(
                    id = 7,
                    name = "Full body",
                    days =
                        listOf(
                            TrainingDay(
                                DayOfWeek.MONDAY,
                                listOf(
                                    Exercise("Squat", sets = 4, reps = 8, load = ExerciseLoad.Weighted(60.0)),
                                    Exercise("Push-up", sets = 3, reps = 15, load = ExerciseLoad.Bodyweight),
                                ),
                            ),
                            TrainingDay(
                                DayOfWeek.FRIDAY,
                                listOf(Exercise("Push-up", sets = 3, reps = 15, load = ExerciseLoad.Bodyweight)),
                            ),
                        ),
                ),
            ),
            result,
        )
    }

    @Test
    fun blankPlanNameIsRequired() {
        assertEquals(WorkoutFieldError.REQUIRED, errorsOf(name = "   ").name)
    }

    @Test
    fun planNameOf40CharactersIsAcceptedAnd41IsTooLong() {
        assertValid(name = "a".repeat(40))
        assertEquals(WorkoutFieldError.NAME_TOO_LONG, errorsOf(name = "a".repeat(41)).name)
    }

    @Test
    fun planWithoutTrainingDaysIsRejected() {
        val errors = errorsOf(days = emptyList())

        assertEquals(WorkoutPlanFormErrors(noTrainingDays = true), errors)
    }

    @Test
    fun trainingDayWithoutExercisesIsRejected() {
        val errors =
            errorsOf(
                days =
                    listOf(
                        TrainingDayDraft(DayOfWeek.MONDAY, persistentListOf(pushUp)),
                        TrainingDayDraft(DayOfWeek.WEDNESDAY),
                    ),
            )

        assertEquals(setOf(DayOfWeek.WEDNESDAY), errors.daysWithoutExercises)
        assertTrue(errors.exercises.isEmpty())
    }

    @Test
    fun exerciseNameIsRequiredAndAtMost40Characters() {
        assertEquals(WorkoutFieldError.REQUIRED, exerciseErrorsOf(pushUp.copy(name = " ")).name)
        assertEquals(WorkoutFieldError.NAME_TOO_LONG, exerciseErrorsOf(pushUp.copy(name = "a".repeat(41))).name)
        assertValid(exercise = pushUp.copy(name = "a".repeat(40)))
    }

    @Test
    fun setsMustBeAWholeNumberFrom1To20() {
        assertEquals(WorkoutFieldError.SETS_OUT_OF_RANGE, exerciseErrorsOf(pushUp.copy(sets = "0")).sets)
        assertValid(exercise = pushUp.copy(sets = "1"))
        assertValid(exercise = pushUp.copy(sets = "20"))
        assertEquals(WorkoutFieldError.SETS_OUT_OF_RANGE, exerciseErrorsOf(pushUp.copy(sets = "21")).sets)
        assertEquals(WorkoutFieldError.REQUIRED, exerciseErrorsOf(pushUp.copy(sets = "")).sets)
        assertEquals(WorkoutFieldError.INVALID_WHOLE_NUMBER, exerciseErrorsOf(pushUp.copy(sets = "3.5")).sets)
    }

    @Test
    fun repsMustBeAWholeNumberFrom1To100() {
        assertEquals(WorkoutFieldError.REPS_OUT_OF_RANGE, exerciseErrorsOf(pushUp.copy(reps = "0")).reps)
        assertValid(exercise = pushUp.copy(reps = "1"))
        assertValid(exercise = pushUp.copy(reps = "100"))
        assertEquals(WorkoutFieldError.REPS_OUT_OF_RANGE, exerciseErrorsOf(pushUp.copy(reps = "101")).reps)
        assertEquals(WorkoutFieldError.REQUIRED, exerciseErrorsOf(pushUp.copy(reps = " ")).reps)
        assertEquals(WorkoutFieldError.INVALID_WHOLE_NUMBER, exerciseErrorsOf(pushUp.copy(reps = "abc")).reps)
    }

    @Test
    fun weightIsRequiredWhenTheExerciseUsesWeight() {
        assertEquals(WorkoutFieldError.REQUIRED, exerciseErrorsOf(squat.copy(weightKg = " ")).weightKg)
    }

    @Test
    fun weightMustBeFrom0Point5To500Kg() {
        assertEquals(WorkoutFieldError.WEIGHT_OUT_OF_RANGE, exerciseErrorsOf(squat.copy(weightKg = "0.4")).weightKg)
        assertEquals(ExerciseLoad.Weighted(0.5), loadOf(squat.copy(weightKg = "0.5")))
        assertEquals(ExerciseLoad.Weighted(500.0), loadOf(squat.copy(weightKg = "500")))
        assertEquals(WorkoutFieldError.WEIGHT_OUT_OF_RANGE, exerciseErrorsOf(squat.copy(weightKg = "500.1")).weightKg)
    }

    @Test
    fun weightAcceptsACommaAsDecimalSeparator() {
        assertEquals(ExerciseLoad.Weighted(62.5), loadOf(squat.copy(weightKg = "62,5")))
    }

    @Test
    fun weightThatIsNotANumberIsRejected() {
        assertEquals(WorkoutFieldError.INVALID_NUMBER, exerciseErrorsOf(squat.copy(weightKg = "abc")).weightKg)
        assertEquals(WorkoutFieldError.INVALID_NUMBER, exerciseErrorsOf(squat.copy(weightKg = "NaN")).weightKg)
    }

    @Test
    fun exerciseWithoutWeightIsBodyweightWhateverTextIsLeft() {
        assertEquals(ExerciseLoad.Bodyweight, loadOf(squat.copy(usesWeight = false, weightKg = "abc")))
    }

    @Test
    fun errorsAreReportedPerExerciseRow() {
        val errors =
            errorsOf(
                days =
                    listOf(
                        TrainingDayDraft(
                            DayOfWeek.MONDAY,
                            persistentListOf(pushUp, squat.copy(sets = "0", weightKg = "")),
                        ),
                    ),
            )

        assertEquals(
            mapOf(
                squat.rowId to
                    ExerciseFieldErrors(
                        sets = WorkoutFieldError.SETS_OUT_OF_RANGE,
                        weightKg = WorkoutFieldError.REQUIRED,
                    ),
            ),
            errors.exercises,
        )
    }

    private fun validate(
        name: String = "Full body",
        days: List<TrainingDayDraft> = listOf(TrainingDayDraft(DayOfWeek.MONDAY, persistentListOf(pushUp))),
    ): WorkoutPlanValidation = WorkoutPlanFormValidator.validate(planId = 0, name = name, days = days)

    private fun errorsOf(
        name: String = "Full body",
        days: List<TrainingDayDraft> = listOf(TrainingDayDraft(DayOfWeek.MONDAY, persistentListOf(pushUp))),
    ): WorkoutPlanFormErrors = assertIs<WorkoutPlanValidation.Invalid>(validate(name, days)).errors

    private fun exerciseErrorsOf(exercise: ExerciseDraft): ExerciseFieldErrors {
        val errors = errorsOf(days = listOf(TrainingDayDraft(DayOfWeek.MONDAY, persistentListOf(exercise))))
        return errors.exercises.getValue(exercise.rowId)
    }

    private fun loadOf(exercise: ExerciseDraft): ExerciseLoad {
        val result = validate(days = listOf(TrainingDayDraft(DayOfWeek.MONDAY, persistentListOf(exercise))))
        return assertIs<WorkoutPlanValidation.Valid>(result)
            .plan.days
            .single()
            .exercises
            .single()
            .load
    }

    private fun assertValid(
        name: String = "Full body",
        exercise: ExerciseDraft = pushUp,
    ) {
        assertIs<WorkoutPlanValidation.Valid>(
            validate(name = name, days = listOf(TrainingDayDraft(DayOfWeek.MONDAY, persistentListOf(exercise)))),
        )
    }
}
