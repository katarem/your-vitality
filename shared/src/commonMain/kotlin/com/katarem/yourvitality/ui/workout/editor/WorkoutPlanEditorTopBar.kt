package com.katarem.yourvitality.ui.workout.editor

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import com.katarem.yourvitality.resources.Res
import com.katarem.yourvitality.resources.ic_arrow_back
import com.katarem.yourvitality.resources.ic_close
import com.katarem.yourvitality.resources.ic_delete
import com.katarem.yourvitality.resources.ic_edit
import com.katarem.yourvitality.resources.workout_editor_back
import com.katarem.yourvitality.resources.workout_editor_delete
import com.katarem.yourvitality.resources.workout_editor_discard
import com.katarem.yourvitality.resources.workout_editor_title_edit
import com.katarem.yourvitality.resources.workout_editor_title_new
import com.katarem.yourvitality.resources.workout_view_edit
import com.katarem.yourvitality.ui.workout.WorkoutTags
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** View mode: back arrow, the plan name, Edit and Delete. Edit mode: a close icon that discards, no Delete. */
@Composable
internal fun EditorTopBar(
    state: WorkoutPlanEditorUiState,
    onNavigateUp: () -> Unit,
    onEvent: (WorkoutPlanEditorEvent) -> Unit,
) {
    if (state.isEditing) {
        EditModeTopBar(isNew = state.isNew, isSaving = state.isSaving, onEvent = onEvent)
    } else {
        ViewModeTopBar(state = state, onNavigateUp = onNavigateUp, onEvent = onEvent)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ViewModeTopBar(
    state: WorkoutPlanEditorUiState,
    onNavigateUp: () -> Unit,
    onEvent: (WorkoutPlanEditorEvent) -> Unit,
) {
    TopAppBar(
        title = { Text(text = state.details?.name.orEmpty(), maxLines = 1, overflow = TextOverflow.Ellipsis) },
        navigationIcon = {
            IconButton(onClick = onNavigateUp) {
                Icon(
                    painter = painterResource(Res.drawable.ic_arrow_back),
                    contentDescription = stringResource(Res.string.workout_editor_back),
                )
            }
        },
        actions = {
            IconButton(
                onClick = { onEvent(WorkoutPlanEditorEvent.EditRequested) },
                enabled = state.details != null && !state.isLoading && !state.isSaving,
                modifier = Modifier.testTag(WorkoutTags.EDIT),
            ) {
                Icon(
                    painter = painterResource(Res.drawable.ic_edit),
                    contentDescription = stringResource(Res.string.workout_view_edit),
                )
            }
            IconButton(
                onClick = { onEvent(WorkoutPlanEditorEvent.DeleteRequested) },
                enabled = state.canDelete && !state.isSaving,
                modifier = Modifier.testTag(WorkoutTags.DELETE),
            ) {
                Icon(
                    painter = painterResource(Res.drawable.ic_delete),
                    contentDescription = stringResource(Res.string.workout_editor_delete),
                )
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditModeTopBar(
    isNew: Boolean,
    isSaving: Boolean,
    onEvent: (WorkoutPlanEditorEvent) -> Unit,
) {
    TopAppBar(
        title = {
            val title = if (isNew) Res.string.workout_editor_title_new else Res.string.workout_editor_title_edit
            Text(stringResource(title))
        },
        navigationIcon = {
            IconButton(
                onClick = { onEvent(WorkoutPlanEditorEvent.EditCancelled) },
                enabled = !isSaving,
                modifier = Modifier.testTag(WorkoutTags.CANCEL_EDIT),
            ) {
                Icon(
                    painter = painterResource(Res.drawable.ic_close),
                    contentDescription = stringResource(Res.string.workout_editor_discard),
                )
            }
        },
    )
}
