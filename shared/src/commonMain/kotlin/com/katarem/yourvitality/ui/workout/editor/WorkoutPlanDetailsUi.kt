package com.katarem.yourvitality.ui.workout.editor

import com.katarem.yourvitality.domain.workout.ExerciseLoad
import com.katarem.yourvitality.domain.workout.WorkoutPlan
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.datetime.DayOfWeek

/** Read-only projection of a stored plan for the view mode; [days] are ordered Monday to Sunday. */
data class WorkoutPlanDetailsUi(
    val name: String,
    val isActive: Boolean,
    val days: ImmutableList<TrainingDayDetailsUi>,
)

/** A training weekday with its exercises in the order they were added. */
data class TrainingDayDetailsUi(
    val dayOfWeek: DayOfWeek,
    val exercises: ImmutableList<ExerciseDetailsUi>,
)

/** [weightKg] is `null` for a bodyweight exercise. */
data class ExerciseDetailsUi(
    val name: String,
    val sets: Int,
    val reps: Int,
    val weightKg: Double?,
)

internal fun WorkoutPlan.toDetailsUi(isActive: Boolean): WorkoutPlanDetailsUi =
    WorkoutPlanDetailsUi(
        name = name,
        isActive = isActive,
        days =
            days
                .sortedBy { it.dayOfWeek }
                .map { day ->
                    TrainingDayDetailsUi(
                        dayOfWeek = day.dayOfWeek,
                        exercises =
                            day.exercises
                                .map { exercise ->
                                    val load = exercise.load
                                    ExerciseDetailsUi(
                                        name = exercise.name,
                                        sets = exercise.sets,
                                        reps = exercise.reps,
                                        weightKg = if (load is ExerciseLoad.Weighted) load.kg else null,
                                    )
                                }.toImmutableList(),
                    )
                }.toImmutableList(),
    )
