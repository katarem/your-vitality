package com.katarem.yourvitality.ui.workout.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.katarem.yourvitality.resources.Res
import com.katarem.yourvitality.resources.workout_editor_last_plan_notice
import com.katarem.yourvitality.resources.workout_plans_active
import com.katarem.yourvitality.resources.workout_view_exercise_bodyweight
import com.katarem.yourvitality.resources.workout_view_exercise_weighted
import com.katarem.yourvitality.ui.workout.WorkoutTags
import com.katarem.yourvitality.ui.workout.dayOfWeekLabel
import com.katarem.yourvitality.ui.workout.formatWeightKg
import org.jetbrains.compose.resources.stringResource

/**
 * Read-only body of a stored plan: the "only plan" notice when it cannot be deleted, the "Active" label, and each
 * training weekday (full name, Monday first) with one line per exercise. The plan name is the top bar title.
 */
@Composable
internal fun WorkoutPlanView(
    details: WorkoutPlanDetailsUi,
    canDelete: Boolean,
    storageError: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.testTag(WorkoutTags.PLAN_VIEW).verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (!canDelete) {
            Text(
                text = stringResource(Res.string.workout_editor_last_plan_notice),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.testTag(WorkoutTags.LAST_PLAN_NOTICE),
            )
        }
        if (storageError) StorageError()
        if (details.isActive) {
            Text(
                text = stringResource(Res.string.workout_plans_active),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        details.days.forEach { day ->
            key(day.dayOfWeek) {
                TrainingDayDetails(day = day)
            }
        }
    }
}

@Composable
private fun TrainingDayDetails(day: TrainingDayDetailsUi) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(text = stringResource(dayOfWeekLabel(day.dayOfWeek)), style = MaterialTheme.typography.titleMedium)
        day.exercises.forEach { exercise ->
            Text(text = exerciseLine(exercise), style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
private fun exerciseLine(exercise: ExerciseDetailsUi): String {
    val weightKg = exercise.weightKg
    return if (weightKg != null) {
        stringResource(
            Res.string.workout_view_exercise_weighted,
            exercise.name,
            exercise.sets,
            exercise.reps,
            formatWeightKg(weightKg),
        )
    } else {
        stringResource(Res.string.workout_view_exercise_bodyweight, exercise.name, exercise.sets, exercise.reps)
    }
}
