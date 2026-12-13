package com.katarem.yourvitality.ui.workout.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.katarem.yourvitality.resources.Res
import com.katarem.yourvitality.resources.ic_add
import com.katarem.yourvitality.resources.workout_editor_add_exercise
import com.katarem.yourvitality.resources.workout_editor_days_label
import com.katarem.yourvitality.resources.workout_editor_delete_cancel
import com.katarem.yourvitality.resources.workout_editor_delete_confirm
import com.katarem.yourvitality.resources.workout_editor_delete_message
import com.katarem.yourvitality.resources.workout_editor_delete_title
import com.katarem.yourvitality.resources.workout_editor_name_label
import com.katarem.yourvitality.resources.workout_editor_save
import com.katarem.yourvitality.resources.workout_editor_storage_error
import com.katarem.yourvitality.ui.workout.WorkoutTags
import com.katarem.yourvitality.ui.workout.dayOfWeekLabel
import com.katarem.yourvitality.ui.workout.dayOfWeekShortLabel
import com.katarem.yourvitality.ui.workout.dayWithoutExercisesMessage
import com.katarem.yourvitality.ui.workout.errorMessage
import com.katarem.yourvitality.ui.workout.noTrainingDaysMessage
import kotlinx.datetime.DayOfWeek
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * Views a plan read-only and edits it after Edit (a new plan opens in edit mode). [onNavigateUp] is the view mode's
 * back arrow; [onFinished] leaves the screen once the plan was deleted, no longer exists, or a new plan was cancelled.
 */
@Composable
fun WorkoutPlanEditorScreen(
    planId: Long?,
    onNavigateUp: () -> Unit,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: WorkoutPlanEditorViewModel = koinViewModel { parametersOf(planId) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val isFinished = state.isDeleted || state.notFound || state.isDiscarded
    LaunchedEffect(isFinished) {
        if (isFinished) onFinished()
    }
    // In edit mode the system back discards the input like the close icon; in view mode it navigates back as usual.
    NavigationBackHandler(
        state = rememberNavigationEventState(currentInfo = NavigationEventInfo.None),
        isBackEnabled = state.isEditing,
        onBackCompleted = { viewModel.onEvent(WorkoutPlanEditorEvent.EditCancelled) },
    )
    WorkoutPlanEditorContent(
        state = state,
        modifier = modifier,
        onNavigateUp = onNavigateUp,
        onEvent = viewModel::onEvent,
    )
}

@Composable
fun WorkoutPlanEditorContent(
    state: WorkoutPlanEditorUiState,
    modifier: Modifier = Modifier,
    onNavigateUp: () -> Unit,
    onEvent: (WorkoutPlanEditorEvent) -> Unit,
) {
    Scaffold(
        modifier = modifier,
        topBar = { EditorTopBar(state = state, onNavigateUp = onNavigateUp, onEvent = onEvent) },
        // The app scaffold around this screen already consumes the navigation bar insets.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { padding ->
        // The keyboard covers the form under edge-to-edge, so the viewport shrinks by the IME height.
        val bodyModifier =
            Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
                .imePadding()
        val details = state.details
        when {
            state.isLoading -> {
                LoadingBody(storageError = state.storageError, modifier = bodyModifier)
            }

            state.isEditing -> {
                EditorForm(state = state, onEvent = onEvent, modifier = bodyModifier)
            }

            details != null -> {
                WorkoutPlanView(
                    details = details,
                    canDelete = state.canDelete,
                    storageError = state.storageError,
                    modifier = bodyModifier,
                )
            }

            else -> {
                LoadingBody(storageError = state.storageError, modifier = bodyModifier)
            }
        }
    }
    if (state.isDeleteConfirmationVisible) {
        DeleteConfirmationDialog(planName = state.details?.name.orEmpty(), onEvent = onEvent)
    }
}

@Composable
private fun LoadingBody(
    storageError: Boolean,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.padding(16.dp), contentAlignment = Alignment.Center) {
        if (storageError) StorageError() else CircularProgressIndicator()
    }
}

@Composable
private fun EditorForm(
    state: WorkoutPlanEditorUiState,
    modifier: Modifier = Modifier,
    onEvent: (WorkoutPlanEditorEvent) -> Unit,
) {
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (state.storageError) StorageError()
        OutlinedTextField(
            value = state.name,
            onValueChange = { onEvent(WorkoutPlanEditorEvent.NameChanged(it)) },
            label = { Text(stringResource(Res.string.workout_editor_name_label)) },
            supportingText = state.errors.name?.let { { Text(stringResource(errorMessage(it))) } },
            isError = state.errors.name != null,
            singleLine = true,
            keyboardOptions =
                KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Next,
                ),
            modifier = Modifier.fillMaxWidth().testTag(WorkoutTags.NAME),
        )
        DaySelector(
            selectedDays = state.days.map { it.dayOfWeek }.toSet(),
            showNoDaysError = state.errors.noTrainingDays,
            onToggle = { onEvent(WorkoutPlanEditorEvent.DayToggled(it)) },
        )
        state.days.forEach { day ->
            key(day.dayOfWeek) {
                DaySection(
                    day = day,
                    errors = state.errors,
                    onEvent = onEvent,
                )
            }
        }
        Button(
            onClick = { onEvent(WorkoutPlanEditorEvent.Save) },
            enabled = !state.isSaving,
            modifier = Modifier.fillMaxWidth().testTag(WorkoutTags.SAVE),
        ) {
            Text(stringResource(Res.string.workout_editor_save))
        }
    }
}

@Composable
private fun DaySelector(
    selectedDays: Set<DayOfWeek>,
    showNoDaysError: Boolean,
    onToggle: (DayOfWeek) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(text = stringResource(Res.string.workout_editor_days_label), style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DayOfWeek.entries.forEach { dayOfWeek ->
                FilterChip(
                    selected = dayOfWeek in selectedDays,
                    onClick = { onToggle(dayOfWeek) },
                    label = { Text(stringResource(dayOfWeekShortLabel(dayOfWeek))) },
                    modifier = Modifier.testTag(WorkoutTags.day(dayOfWeek)),
                )
            }
        }
        if (showNoDaysError) {
            ErrorText(message = noTrainingDaysMessage, modifier = Modifier.testTag(WorkoutTags.NO_TRAINING_DAYS_ERROR))
        }
    }
}

@Composable
private fun DaySection(
    day: TrainingDayDraft,
    errors: WorkoutPlanFormErrors,
    onEvent: (WorkoutPlanEditorEvent) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(text = stringResource(dayOfWeekLabel(day.dayOfWeek)), style = MaterialTheme.typography.titleMedium)
        day.exercises.forEachIndexed { index, exercise ->
            key(exercise.rowId) {
                ExerciseRow(
                    dayOfWeek = day.dayOfWeek,
                    index = index,
                    exercise = exercise,
                    errors = errors.exercises[exercise.rowId],
                    onEvent = onEvent,
                )
            }
        }
        if (day.dayOfWeek in errors.daysWithoutExercises) {
            ErrorText(
                message = dayWithoutExercisesMessage,
                modifier = Modifier.testTag(WorkoutTags.dayError(day.dayOfWeek)),
            )
        }
        TextButton(
            onClick = { onEvent(WorkoutPlanEditorEvent.ExerciseAdded(day.dayOfWeek)) },
            modifier = Modifier.testTag(WorkoutTags.addExercise(day.dayOfWeek)),
        ) {
            Icon(painter = painterResource(Res.drawable.ic_add), contentDescription = null)
            Text(
                text = stringResource(Res.string.workout_editor_add_exercise),
                modifier = Modifier.padding(start = 8.dp),
            )
        }
    }
}

@Composable
private fun DeleteConfirmationDialog(
    planName: String,
    onEvent: (WorkoutPlanEditorEvent) -> Unit,
) {
    AlertDialog(
        onDismissRequest = { onEvent(WorkoutPlanEditorEvent.DeleteDismissed) },
        title = { Text(stringResource(Res.string.workout_editor_delete_title)) },
        text = { Text(stringResource(Res.string.workout_editor_delete_message, planName.trim())) },
        confirmButton = {
            TextButton(
                onClick = { onEvent(WorkoutPlanEditorEvent.DeleteConfirmed) },
                modifier = Modifier.testTag(WorkoutTags.DELETE_CONFIRM),
            ) {
                Text(stringResource(Res.string.workout_editor_delete_confirm))
            }
        },
        dismissButton = {
            TextButton(
                onClick = { onEvent(WorkoutPlanEditorEvent.DeleteDismissed) },
                modifier = Modifier.testTag(WorkoutTags.DELETE_CANCEL),
            ) {
                Text(stringResource(Res.string.workout_editor_delete_cancel))
            }
        },
        modifier = Modifier.testTag(WorkoutTags.DELETE_DIALOG),
    )
}

@Composable
internal fun StorageError() {
    Text(
        text = stringResource(Res.string.workout_editor_storage_error),
        color = MaterialTheme.colorScheme.error,
        modifier = Modifier.testTag(WorkoutTags.EDITOR_STORAGE_ERROR),
    )
}

@Composable
internal fun ErrorText(
    message: StringResource,
    modifier: Modifier = Modifier,
) {
    Text(
        text = stringResource(message),
        color = MaterialTheme.colorScheme.error,
        style = MaterialTheme.typography.bodySmall,
        modifier = modifier,
    )
}
