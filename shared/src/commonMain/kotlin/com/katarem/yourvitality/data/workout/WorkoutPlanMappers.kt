package com.katarem.yourvitality.data.workout

import com.katarem.yourvitality.domain.workout.Exercise
import com.katarem.yourvitality.domain.workout.ExerciseLoad
import com.katarem.yourvitality.domain.workout.TrainingDay
import com.katarem.yourvitality.domain.workout.WorkoutPlan
import com.katarem.yourvitality.domain.workout.WorkoutPlans
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.isoDayNumber

internal fun List<PlanWithDays>.toWorkoutPlans(): WorkoutPlans =
    WorkoutPlans(
        plans = map { it.toWorkoutPlan() },
        activePlanId = firstOrNull { it.plan.isActive }?.plan?.id,
    )

// Room relations do not guarantee any order, so days and exercises are sorted here.
private fun PlanWithDays.toWorkoutPlan(): WorkoutPlan =
    WorkoutPlan(
        id = plan.id,
        name = plan.name,
        days =
            days
                .sortedBy { it.day.isoDayOfWeek }
                .map { trainingDay ->
                    TrainingDay(
                        dayOfWeek = DayOfWeek(trainingDay.day.isoDayOfWeek),
                        exercises = trainingDay.exercises.sortedBy { it.position }.map { it.toExercise() },
                    )
                },
    )

private fun ExerciseEntity.toExercise(): Exercise =
    Exercise(
        name = name,
        sets = sets,
        reps = reps,
        load = weightKg?.let { ExerciseLoad.Weighted(it) } ?: ExerciseLoad.Bodyweight,
    )

internal fun TrainingDay.toEntity(planId: Long): TrainingDayEntity =
    TrainingDayEntity(planId = planId, isoDayOfWeek = dayOfWeek.isoDayNumber)

internal fun Exercise.toEntity(
    trainingDayId: Long,
    position: Int,
): ExerciseEntity =
    ExerciseEntity(
        trainingDayId = trainingDayId,
        position = position,
        name = name,
        sets = sets,
        reps = reps,
        weightKg =
            when (load) {
                ExerciseLoad.Bodyweight -> null
                is ExerciseLoad.Weighted -> load.kg
            },
    )
