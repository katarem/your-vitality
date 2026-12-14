package com.katarem.yourvitality.ui.reminder

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.katarem.yourvitality.resources.Res
import com.katarem.yourvitality.resources.reminders_cancel
import com.katarem.yourvitality.resources.reminders_delivery_note
import com.katarem.yourvitality.resources.reminders_enabled_label
import com.katarem.yourvitality.resources.reminders_notifications_blocked
import com.katarem.yourvitality.resources.reminders_ok
import com.katarem.yourvitality.resources.reminders_open_settings
import com.katarem.yourvitality.resources.reminders_storage_error
import com.katarem.yourvitality.resources.reminders_time_label
import com.katarem.yourvitality.resources.reminders_time_picker_title
import com.katarem.yourvitality.resources.reminders_title
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** The workout reminders card connected to its ViewModel; shown in the Profile tab. */
@Composable
fun WorkoutRemindersSection(
    modifier: Modifier = Modifier,
    viewModel: WorkoutRemindersViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LifecycleResumeEffect(viewModel) {
        viewModel.onEvent(WorkoutRemindersEvent.ScreenResumed)
        onPauseOrDispose { }
    }
    val requestPermission =
        rememberNotificationPermissionRequest { viewModel.onEvent(WorkoutRemindersEvent.PermissionRequestFinished) }
    LaunchedEffect(state.requestPermission) {
        if (state.requestPermission) {
            viewModel.onEvent(WorkoutRemindersEvent.PermissionRequestLaunched)
            requestPermission()
        }
    }
    WorkoutRemindersContent(state = state, modifier = modifier, onEvent = viewModel::onEvent)
}

@Composable
fun WorkoutRemindersContent(
    state: WorkoutRemindersUiState,
    modifier: Modifier = Modifier,
    onEvent: (WorkoutRemindersEvent) -> Unit,
) {
    Card(modifier = modifier.fillMaxWidth().testTag(WorkoutRemindersTags.SECTION)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(text = stringResource(Res.string.reminders_title), style = MaterialTheme.typography.titleSmall)
            EnabledRow(
                enabled = state.enabled,
                isLoading = state.isLoading,
                onEnabledChange = { onEvent(WorkoutRemindersEvent.EnabledChanged(it)) },
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = stringResource(Res.string.reminders_time_label), modifier = Modifier.weight(1f))
                TextButton(
                    onClick = { onEvent(WorkoutRemindersEvent.TimeClicked) },
                    enabled = !state.isLoading,
                    modifier = Modifier.testTag(WorkoutRemindersTags.TIME),
                ) {
                    Text(text = state.time.toClockText(), style = MaterialTheme.typography.titleMedium)
                }
            }
            Text(text = stringResource(Res.string.reminders_delivery_note), style = MaterialTheme.typography.bodySmall)
            if (state.showNotificationsBlocked) NotificationsBlocked(onEvent = onEvent)
            if (state.showStorageError) {
                Text(
                    text = stringResource(Res.string.reminders_storage_error),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.testTag(WorkoutRemindersTags.STORAGE_ERROR),
                )
            }
        }
    }
    if (state.isTimePickerOpen) {
        ReminderTimeDialog(
            initialTime = state.time,
            onConfirm = { onEvent(WorkoutRemindersEvent.TimePicked(it)) },
            onDismiss = { onEvent(WorkoutRemindersEvent.TimePickerDismissed) },
        )
    }
}

/** The whole row toggles, so the touch target is larger than the switch alone. */
@Composable
private fun EnabledRow(
    enabled: Boolean,
    isLoading: Boolean,
    onEnabledChange: (Boolean) -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            Modifier
                .fillMaxWidth()
                .toggleable(value = enabled, enabled = !isLoading, role = Role.Switch, onValueChange = onEnabledChange)
                .testTag(WorkoutRemindersTags.SWITCH),
    ) {
        Text(text = stringResource(Res.string.reminders_enabled_label), modifier = Modifier.weight(1f))
        Switch(checked = enabled, onCheckedChange = null, enabled = !isLoading)
    }
}

@Composable
private fun NotificationsBlocked(onEvent: (WorkoutRemindersEvent) -> Unit) {
    Text(
        text = stringResource(Res.string.reminders_notifications_blocked),
        color = MaterialTheme.colorScheme.error,
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.testTag(WorkoutRemindersTags.NOTIFICATIONS_BLOCKED),
    )
    OutlinedButton(
        onClick = { onEvent(WorkoutRemindersEvent.OpenNotificationSettings) },
        modifier = Modifier.fillMaxWidth().testTag(WorkoutRemindersTags.OPEN_SETTINGS),
    ) {
        Text(stringResource(Res.string.reminders_open_settings))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReminderTimeDialog(
    initialTime: LocalTime,
    onConfirm: (LocalTime) -> Unit,
    onDismiss: () -> Unit,
) {
    val pickerState = rememberTimePickerState(initialHour = initialTime.hour, initialMinute = initialTime.minute)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.reminders_time_picker_title)) },
        text = { TimePicker(state = pickerState) },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(LocalTime(hour = pickerState.hour, minute = pickerState.minute)) },
                modifier = Modifier.testTag(WorkoutRemindersTags.TIME_PICKER_CONFIRM),
            ) {
                Text(stringResource(Res.string.reminders_ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(Res.string.reminders_cancel)) }
        },
        modifier = Modifier.testTag(WorkoutRemindersTags.TIME_PICKER),
    )
}

/** `HH:mm`, e.g. `07:05`. */
internal fun LocalTime.toClockText(): String =
    "${hour.toString().padStart(2, '0')}:${minute.toString().padStart(2, '0')}"
