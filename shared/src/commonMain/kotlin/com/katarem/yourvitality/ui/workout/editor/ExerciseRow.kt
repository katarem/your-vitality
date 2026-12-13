package com.katarem.yourvitality.ui.workout.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.katarem.yourvitality.resources.Res
import com.katarem.yourvitality.resources.ic_delete
import com.katarem.yourvitality.resources.workout_editor_exercise_name_label
import com.katarem.yourvitality.resources.workout_editor_remove_exercise
import com.katarem.yourvitality.resources.workout_editor_reps_label
import com.katarem.yourvitality.resources.workout_editor_sets_label
import com.katarem.yourvitality.resources.workout_editor_uses_weight
import com.katarem.yourvitality.resources.workout_editor_weight_label
import com.katarem.yourvitality.ui.workout.WorkoutTags
import com.katarem.yourvitality.ui.workout.WorkoutTags.ExerciseField
import com.katarem.yourvitality.ui.workout.errorMessage
import kotlinx.datetime.DayOfWeek
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** One exercise of a training day; [index] is its position within the day, used for test tags. */
@Composable
internal fun ExerciseRow(
    dayOfWeek: DayOfWeek,
    index: Int,
    exercise: ExerciseDraft,
    errors: ExerciseFieldErrors?,
    onEvent: (WorkoutPlanEditorEvent) -> Unit,
) {
    val rowId = exercise.rowId
    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                EditorTextField(
                    value = exercise.name,
                    label = Res.string.workout_editor_exercise_name_label,
                    error = errors?.name,
                    keyboardOptions =
                        KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            imeAction = ImeAction.Next,
                        ),
                    modifier = Modifier.weight(1f).testTag(WorkoutTags.exercise(dayOfWeek, index, ExerciseField.NAME)),
                    onValueChange = { onEvent(WorkoutPlanEditorEvent.ExerciseNameChanged(rowId, it)) },
                )
                IconButton(
                    onClick = { onEvent(WorkoutPlanEditorEvent.ExerciseRemoved(rowId)) },
                    modifier = Modifier.testTag(WorkoutTags.exercise(dayOfWeek, index, ExerciseField.REMOVE)),
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_delete),
                        contentDescription = stringResource(Res.string.workout_editor_remove_exercise),
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                EditorTextField(
                    value = exercise.sets,
                    label = Res.string.workout_editor_sets_label,
                    error = errors?.sets,
                    keyboardOptions = numberKeyboard(KeyboardType.Number),
                    modifier = Modifier.weight(1f).testTag(WorkoutTags.exercise(dayOfWeek, index, ExerciseField.SETS)),
                    onValueChange = { onEvent(WorkoutPlanEditorEvent.ExerciseSetsChanged(rowId, it)) },
                )
                EditorTextField(
                    value = exercise.reps,
                    label = Res.string.workout_editor_reps_label,
                    error = errors?.reps,
                    keyboardOptions = numberKeyboard(KeyboardType.Number),
                    modifier = Modifier.weight(1f).testTag(WorkoutTags.exercise(dayOfWeek, index, ExerciseField.REPS)),
                    onValueChange = { onEvent(WorkoutPlanEditorEvent.ExerciseRepsChanged(rowId, it)) },
                )
            }
            WeightFields(
                dayOfWeek = dayOfWeek,
                index = index,
                exercise = exercise,
                error = errors?.weightKg,
                onEvent = onEvent,
            )
        }
    }
}

@Composable
private fun WeightFields(
    dayOfWeek: DayOfWeek,
    index: Int,
    exercise: ExerciseDraft,
    error: WorkoutFieldError?,
    onEvent: (WorkoutPlanEditorEvent) -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .toggleable(
                    value = exercise.usesWeight,
                    role = Role.Switch,
                    onValueChange = { onEvent(WorkoutPlanEditorEvent.ExerciseUsesWeightChanged(exercise.rowId, it)) },
                ).testTag(WorkoutTags.exercise(dayOfWeek, index, ExerciseField.USES_WEIGHT)),
    ) {
        Text(text = stringResource(Res.string.workout_editor_uses_weight), modifier = Modifier.weight(1f))
        Switch(checked = exercise.usesWeight, onCheckedChange = null)
    }
    if (exercise.usesWeight) {
        EditorTextField(
            value = exercise.weightKg,
            label = Res.string.workout_editor_weight_label,
            error = error,
            keyboardOptions = numberKeyboard(KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth().testTag(WorkoutTags.exercise(dayOfWeek, index, ExerciseField.WEIGHT)),
            onValueChange = { onEvent(WorkoutPlanEditorEvent.ExerciseWeightChanged(exercise.rowId, it)) },
        )
    }
}

@Composable
private fun EditorTextField(
    value: String,
    label: StringResource,
    error: WorkoutFieldError?,
    keyboardOptions: KeyboardOptions,
    modifier: Modifier = Modifier,
    onValueChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(stringResource(label)) },
        supportingText = error?.let { { Text(stringResource(errorMessage(it))) } },
        isError = error != null,
        singleLine = true,
        keyboardOptions = keyboardOptions,
        modifier = modifier,
    )
}

private fun numberKeyboard(keyboardType: KeyboardType): KeyboardOptions =
    KeyboardOptions(keyboardType = keyboardType, imeAction = ImeAction.Next)
