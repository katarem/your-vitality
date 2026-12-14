package com.katarem.yourvitality.ui.activity

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.katarem.yourvitality.resources.Res
import com.katarem.yourvitality.resources.steps_enabled_label
import com.katarem.yourvitality.resources.steps_error_invalid_whole_number
import com.katarem.yourvitality.resources.steps_error_out_of_range
import com.katarem.yourvitality.resources.steps_explanation
import com.katarem.yourvitality.resources.steps_goal_label
import com.katarem.yourvitality.resources.steps_goal_save
import com.katarem.yourvitality.resources.steps_goal_saved
import com.katarem.yourvitality.resources.steps_no_sensor
import com.katarem.yourvitality.resources.steps_open_settings
import com.katarem.yourvitality.resources.steps_permission_denied
import com.katarem.yourvitality.resources.steps_storage_error
import com.katarem.yourvitality.resources.steps_title
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** The activity tracking card connected to its ViewModel; shown in the Profile tab. */
@Composable
fun StepTrackingSection(
    modifier: Modifier = Modifier,
    viewModel: StepTrackingViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LifecycleResumeEffect(viewModel) {
        viewModel.onEvent(StepTrackingEvent.ScreenResumed)
        onPauseOrDispose { }
    }
    val requestPermission =
        rememberActivityRecognitionPermissionRequest { viewModel.onEvent(StepTrackingEvent.PermissionRequestFinished) }
    LaunchedEffect(state.requestPermission) {
        if (state.requestPermission) {
            viewModel.onEvent(StepTrackingEvent.PermissionRequestLaunched)
            requestPermission()
        }
    }
    StepTrackingContent(state = state, modifier = modifier, onEvent = viewModel::onEvent)
}

@Composable
fun StepTrackingContent(
    state: StepTrackingUiState,
    modifier: Modifier = Modifier,
    onEvent: (StepTrackingEvent) -> Unit,
) {
    Card(modifier = modifier.fillMaxWidth().testTag(StepTrackingTags.SECTION)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(text = stringResource(Res.string.steps_title), style = MaterialTheme.typography.titleSmall)
            EnabledRow(
                enabled = state.enabled,
                switchEnabled = !state.isLoading && state.sensorAvailable,
                onEnabledChange = { onEvent(StepTrackingEvent.EnabledChanged(it)) },
            )
            Text(text = stringResource(Res.string.steps_explanation), style = MaterialTheme.typography.bodySmall)
            if (!state.sensorAvailable) {
                Text(
                    text = stringResource(Res.string.steps_no_sensor),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.testTag(StepTrackingTags.NO_SENSOR),
                )
            }
            if (state.showPermissionDenied) PermissionDenied(onEvent = onEvent)
            GoalField(state = state, onEvent = onEvent)
            if (state.showStorageError) {
                Text(
                    text = stringResource(Res.string.steps_storage_error),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.testTag(StepTrackingTags.STORAGE_ERROR),
                )
            }
        }
    }
}

/** The whole row toggles, so the touch target is larger than the switch alone. */
@Composable
private fun EnabledRow(
    enabled: Boolean,
    switchEnabled: Boolean,
    onEnabledChange: (Boolean) -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            Modifier
                .fillMaxWidth()
                .toggleable(
                    value = enabled,
                    enabled = switchEnabled,
                    role = Role.Switch,
                    onValueChange = onEnabledChange,
                ).testTag(StepTrackingTags.SWITCH),
    ) {
        Text(text = stringResource(Res.string.steps_enabled_label), modifier = Modifier.weight(1f))
        Switch(checked = enabled, onCheckedChange = null, enabled = switchEnabled)
    }
}

@Composable
private fun PermissionDenied(onEvent: (StepTrackingEvent) -> Unit) {
    Text(
        text = stringResource(Res.string.steps_permission_denied),
        color = MaterialTheme.colorScheme.error,
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.testTag(StepTrackingTags.PERMISSION_DENIED),
    )
    OutlinedButton(
        onClick = { onEvent(StepTrackingEvent.OpenPermissionSettings) },
        modifier = Modifier.fillMaxWidth().testTag(StepTrackingTags.OPEN_SETTINGS),
    ) {
        Text(stringResource(Res.string.steps_open_settings))
    }
}

@Composable
private fun GoalField(
    state: StepTrackingUiState,
    onEvent: (StepTrackingEvent) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = state.goalInput,
            onValueChange = { onEvent(StepTrackingEvent.GoalChanged(it)) },
            label = { Text(stringResource(Res.string.steps_goal_label)) },
            supportingText =
                state.goalError?.let { error ->
                    {
                        Text(
                            stringResource(
                                when (error) {
                                    StepGoalError.INVALID_WHOLE_NUMBER -> Res.string.steps_error_invalid_whole_number
                                    StepGoalError.OUT_OF_RANGE -> Res.string.steps_error_out_of_range
                                },
                            ),
                        )
                    }
                },
            isError = state.goalError != null,
            enabled = !state.isLoading,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onEvent(StepTrackingEvent.SaveGoal) }),
            modifier = Modifier.weight(1f).testTag(StepTrackingTags.GOAL),
        )
        TextButton(
            onClick = { onEvent(StepTrackingEvent.SaveGoal) },
            enabled = !state.isLoading,
            modifier = Modifier.testTag(StepTrackingTags.SAVE_GOAL),
        ) {
            Text(stringResource(Res.string.steps_goal_save))
        }
    }
    if (state.goalSaved) {
        Text(
            text = stringResource(Res.string.steps_goal_saved),
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.testTag(StepTrackingTags.GOAL_SAVED),
        )
    }
}
