package com.katarem.yourvitality.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.katarem.yourvitality.resources.Res
import com.katarem.yourvitality.resources.home_steps_blocked
import com.katarem.yourvitality.resources.home_steps_open_profile
import com.katarem.yourvitality.resources.home_steps_progress
import com.katarem.yourvitality.resources.home_steps_storage_error
import com.katarem.yourvitality.resources.home_todays_steps
import org.jetbrains.compose.resources.stringResource

/** Today's steps against the goal, or why they cannot be counted with a way to the Profile tab ([onOpenProfile]). */
@Composable
internal fun TodaysStepsSection(
    state: HomeUiState,
    onOpenProfile: () -> Unit,
) {
    if (state.stepsStorageError) {
        Text(
            text = stringResource(Res.string.home_steps_storage_error),
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.testTag(HomeTags.STEPS_STORAGE_ERROR),
        )
    }
    val todaysSteps = state.todaysSteps ?: return
    Card(modifier = Modifier.fillMaxWidth().padding(top = 8.dp).testTag(HomeTags.TODAYS_STEPS)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(text = stringResource(Res.string.home_todays_steps), style = MaterialTheme.typography.titleMedium)
            when (todaysSteps) {
                is TodaysStepsUi.Counting -> {
                    Text(
                        text = stringResource(Res.string.home_steps_progress, todaysSteps.steps, todaysSteps.goal),
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.testTag(HomeTags.STEPS_PROGRESS),
                    )
                    LinearProgressIndicator(progress = { todaysSteps.progress }, modifier = Modifier.fillMaxWidth())
                }

                TodaysStepsUi.Blocked -> {
                    Text(
                        text = stringResource(Res.string.home_steps_blocked),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.testTag(HomeTags.STEPS_BLOCKED),
                    )
                    OutlinedButton(onClick = onOpenProfile, modifier = Modifier.testTag(HomeTags.STEPS_OPEN_PROFILE)) {
                        Text(stringResource(Res.string.home_steps_open_profile))
                    }
                }
            }
        }
    }
}
