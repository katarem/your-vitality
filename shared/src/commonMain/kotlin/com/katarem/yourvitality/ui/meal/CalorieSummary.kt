package com.katarem.yourvitality.ui.meal

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.katarem.yourvitality.domain.meal.DailyCalorieSummary
import com.katarem.yourvitality.resources.Res
import com.katarem.yourvitality.resources.meal_kcal
import com.katarem.yourvitality.resources.meal_summary_activity_breakdown
import com.katarem.yourvitality.resources.meal_summary_consumed
import com.katarem.yourvitality.resources.meal_summary_left
import com.katarem.yourvitality.resources.meal_summary_over
import com.katarem.yourvitality.resources.meal_summary_profile_prompt
import com.katarem.yourvitality.resources.meal_summary_set_up_profile
import com.katarem.yourvitality.resources.meal_summary_target
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Consumed, target and remaining (or exceeded) kcal of a day; without a profile only the consumed kcal and an
 * invitation to set up the profile ([onSetUpProfile]). While activity is measured, how the target was built (base +
 * activity). Shared by the day view and the Home card.
 */
@Composable
internal fun CalorieSummary(
    summary: DailyCalorieSummary,
    modifier: Modifier = Modifier,
    onSetUpProfile: () -> Unit,
) {
    Column(modifier = modifier.testTag(MealTags.SUMMARY), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SummaryRow(label = Res.string.meal_summary_consumed, kcal = summary.consumedKcal, tag = MealTags.CONSUMED)
        val target = summary.targetKcal
        val remaining = summary.remainingKcal
        if (target != null && remaining != null) {
            SummaryRow(label = Res.string.meal_summary_target, kcal = target, tag = MealTags.TARGET)
            summary.activityBreakdown?.let { breakdown ->
                Text(
                    text =
                        pluralStringResource(
                            Res.plurals.meal_summary_activity_breakdown,
                            breakdown.steps,
                            breakdown.baseKcal,
                            breakdown.activityKcal,
                            breakdown.steps,
                        ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag(MealTags.ACTIVITY_BREAKDOWN),
                )
            }
            val isOver = remaining < 0
            Text(
                text =
                    if (isOver) {
                        stringResource(Res.string.meal_summary_over, -remaining)
                    } else {
                        stringResource(Res.string.meal_summary_left, remaining)
                    },
                style = MaterialTheme.typography.titleMedium,
                color = if (isOver) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag(MealTags.BALANCE),
            )
        } else {
            Text(
                text = stringResource(Res.string.meal_summary_profile_prompt),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.testTag(MealTags.PROFILE_PROMPT),
            )
            OutlinedButton(onClick = onSetUpProfile, modifier = Modifier.testTag(MealTags.SET_UP_PROFILE)) {
                Text(stringResource(Res.string.meal_summary_set_up_profile))
            }
        }
    }
}

@Composable
private fun SummaryRow(
    label: StringResource,
    kcal: Int,
    tag: String,
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(
            text = stringResource(label),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = stringResource(Res.string.meal_kcal, kcal),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.testTag(tag),
        )
    }
}
