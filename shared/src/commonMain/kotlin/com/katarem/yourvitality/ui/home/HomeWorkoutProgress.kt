package com.katarem.yourvitality.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.katarem.yourvitality.domain.workout.TrainingDayProgress
import com.katarem.yourvitality.domain.workout.TrainingDayStatus
import com.katarem.yourvitality.resources.Res
import com.katarem.yourvitality.resources.home_mark_done
import com.katarem.yourvitality.resources.home_this_week
import com.katarem.yourvitality.resources.home_undo_done
import com.katarem.yourvitality.resources.home_week_day_done
import com.katarem.yourvitality.resources.home_week_day_missed
import com.katarem.yourvitality.resources.home_week_day_pending
import com.katarem.yourvitality.resources.home_week_summary
import com.katarem.yourvitality.resources.home_workout_done
import com.katarem.yourvitality.ui.workout.dayOfWeekLabel
import com.katarem.yourvitality.ui.workout.dayOfWeekShortLabel
import kotlinx.collections.immutable.ImmutableList
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun Completion(
    isCompleted: Boolean,
    onMarkWorkoutDone: () -> Unit,
    onUndoWorkoutDone: () -> Unit,
) {
    if (isCompleted) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(Res.string.home_workout_done),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f).testTag(HomeTags.WORKOUT_DONE),
            )
            TextButton(onClick = onUndoWorkoutDone, modifier = Modifier.testTag(HomeTags.UNDO_DONE)) {
                Text(stringResource(Res.string.home_undo_done))
            }
        }
    } else {
        Button(onClick = onMarkWorkoutDone, modifier = Modifier.testTag(HomeTags.MARK_DONE)) {
            Text(stringResource(Res.string.home_mark_done))
        }
    }
}

@Composable
internal fun ThisWeekCard(thisWeek: ImmutableList<TrainingDayProgress>) {
    Card(modifier = Modifier.fillMaxWidth().padding(top = 8.dp).testTag(HomeTags.THIS_WEEK)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(text = stringResource(Res.string.home_this_week), style = MaterialTheme.typography.titleMedium)
            // Up to seven badges share the width, so a seven-day plan still fits on a narrow phone.
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                thisWeek.forEach { day ->
                    WeekDayBadge(
                        day = day,
                        modifier = Modifier.weight(1f, fill = false).widthIn(max = 48.dp).aspectRatio(1f),
                    )
                }
            }
            Text(
                text =
                    stringResource(
                        Res.string.home_week_summary,
                        thisWeek.count { it.status == TrainingDayStatus.DONE },
                        thisWeek.size,
                    ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** The weekday's short name in a circle: filled when done, outlined in the error colour when missed. */
@Composable
private fun WeekDayBadge(
    day: TrainingDayProgress,
    modifier: Modifier = Modifier,
) {
    val shortName = stringResource(dayOfWeekShortLabel(day.date.dayOfWeek))
    // Screen readers get the full weekday name rather than the abbreviation shown in the circle.
    val fullName = stringResource(dayOfWeekLabel(day.date.dayOfWeek))
    val description =
        when (day.status) {
            TrainingDayStatus.DONE -> stringResource(Res.string.home_week_day_done, fullName)
            TrainingDayStatus.MISSED -> stringResource(Res.string.home_week_day_missed, fullName)
            TrainingDayStatus.PENDING -> stringResource(Res.string.home_week_day_pending, fullName)
        }
    val colors = MaterialTheme.colorScheme
    val (container, content, border) =
        when (day.status) {
            TrainingDayStatus.DONE -> Triple(colors.primary, colors.onPrimary, null)
            TrainingDayStatus.MISSED -> Triple(colors.surface, colors.error, BorderStroke(2.dp, colors.error))
            TrainingDayStatus.PENDING -> Triple(colors.surface, colors.onSurface, BorderStroke(1.dp, colors.outline))
        }
    Surface(
        shape = CircleShape,
        color = container,
        contentColor = content,
        border = border,
        modifier = modifier.clearAndSetSemantics { contentDescription = description },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(text = shortName, style = MaterialTheme.typography.labelMedium, maxLines = 1)
        }
    }
}
