package com.katarem.yourvitality.ui.update

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.katarem.yourvitality.domain.update.AvailableUpdate
import com.katarem.yourvitality.domain.update.UpdateChannel
import com.katarem.yourvitality.resources.Res
import com.katarem.yourvitality.resources.updates_channel_debug
import com.katarem.yourvitality.resources.updates_check
import com.katarem.yourvitality.resources.updates_check_failed
import com.katarem.yourvitality.resources.updates_checking
import com.katarem.yourvitality.resources.updates_download_failed
import com.katarem.yourvitality.resources.updates_downloading
import com.katarem.yourvitality.resources.updates_install
import com.katarem.yourvitality.resources.updates_install_failed
import com.katarem.yourvitality.resources.updates_install_permission
import com.katarem.yourvitality.resources.updates_installed
import com.katarem.yourvitality.resources.updates_prompt_later
import com.katarem.yourvitality.resources.updates_prompt_text
import com.katarem.yourvitality.resources.updates_prompt_title
import com.katarem.yourvitality.resources.updates_prompt_view
import com.katarem.yourvitality.resources.updates_size_mb
import com.katarem.yourvitality.resources.updates_title
import com.katarem.yourvitality.resources.updates_up_to_date
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** Card that shows the installed version, checks for updates and installs the one the user picks. */
@Composable
fun UpdatesSection(
    state: UpdatesUiState,
    modifier: Modifier = Modifier,
    onEvent: (UpdatesEvent) -> Unit,
) {
    Card(modifier = modifier.fillMaxWidth().testTag(UpdatesTags.SECTION)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(text = stringResource(Res.string.updates_title), style = MaterialTheme.typography.titleSmall)
            Text(
                text = stringResource(Res.string.updates_installed, state.installedVersion),
                style = MaterialTheme.typography.bodyMedium,
            )
            if (state.channel == UpdateChannel.DEBUG) {
                Text(
                    text = stringResource(Res.string.updates_channel_debug),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            if (state.check == UpdateCheck.DONE && state.updates.isEmpty()) {
                Text(
                    text = stringResource(Res.string.updates_up_to_date),
                    modifier = Modifier.testTag(UpdatesTags.UP_TO_DATE),
                )
            }
            state.updates.forEach { update ->
                UpdateRow(
                    update = update,
                    download = state.download,
                    onInstall = { onEvent(UpdatesEvent.Install(update.versionCode)) },
                )
            }
            state.message?.let { message -> UpdateMessageText(message) }
            OutlinedButton(
                onClick = { onEvent(UpdatesEvent.CheckNow) },
                enabled = state.check != UpdateCheck.CHECKING && state.download == null,
                modifier = Modifier.fillMaxWidth().testTag(UpdatesTags.CHECK),
            ) {
                val label =
                    if (state.check ==
                        UpdateCheck.CHECKING
                    ) {
                        Res.string.updates_checking
                    } else {
                        Res.string.updates_check
                    }
                Text(stringResource(label))
            }
        }
    }
}

@Composable
private fun UpdateRow(
    update: AvailableUpdate,
    download: UpdateDownload?,
    onInstall: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = update.title, style = MaterialTheme.typography.bodyLarge)
                Text(
                    text = "${update.versionName} · ${stringResource(Res.string.updates_size_mb, update.sizeInMb())}",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Button(
                onClick = onInstall,
                enabled = download == null,
                modifier = Modifier.testTag(UpdatesTags.install(update.versionCode)),
            ) {
                Text(stringResource(Res.string.updates_install))
            }
        }
        if (download?.versionCode == update.versionCode) {
            Text(text = stringResource(Res.string.updates_downloading), style = MaterialTheme.typography.bodySmall)
            LinearProgressIndicator(
                progress = { download.progress },
                modifier = Modifier.fillMaxWidth().testTag(UpdatesTags.DOWNLOAD_PROGRESS),
            )
        }
    }
}

@Composable
private fun UpdateMessageText(message: UpdateMessage) {
    val isError = message != UpdateMessage.INSTALL_PERMISSION_NEEDED
    Text(
        text = stringResource(messageText(message)),
        color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.testTag(UpdatesTags.MESSAGE),
    )
}

/** Asks whether to look at the update found when the app started; [onView] should open the updates section. */
@Composable
fun UpdateAvailableDialog(
    update: AvailableUpdate,
    onView: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.updates_prompt_title)) },
        text = { Text(stringResource(Res.string.updates_prompt_text, update.versionName)) },
        confirmButton = {
            TextButton(onClick = onView, modifier = Modifier.testTag(UpdatesTags.PROMPT_VIEW)) {
                Text(stringResource(Res.string.updates_prompt_view))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag(UpdatesTags.PROMPT_LATER)) {
                Text(stringResource(Res.string.updates_prompt_later))
            }
        },
        modifier = Modifier.testTag(UpdatesTags.PROMPT),
    )
}

private fun messageText(message: UpdateMessage): StringResource =
    when (message) {
        UpdateMessage.CHECK_FAILED -> Res.string.updates_check_failed
        UpdateMessage.DOWNLOAD_FAILED -> Res.string.updates_download_failed
        UpdateMessage.INSTALL_FAILED -> Res.string.updates_install_failed
        UpdateMessage.INSTALL_PERMISSION_NEEDED -> Res.string.updates_install_permission
    }

/** Size with one decimal, e.g. `12.4`. */
private fun AvailableUpdate.sizeInMb(): String {
    val tenthsOfMb = (apkSizeBytes + BYTES_PER_TENTH_OF_MB / 2) / BYTES_PER_TENTH_OF_MB
    return "${tenthsOfMb / TENTHS_PER_MB}.${tenthsOfMb % TENTHS_PER_MB}"
}

private const val TENTHS_PER_MB = 10
private const val BYTES_PER_TENTH_OF_MB = 104_858L
