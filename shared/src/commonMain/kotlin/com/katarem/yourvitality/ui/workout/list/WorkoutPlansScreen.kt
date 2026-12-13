package com.katarem.yourvitality.ui.workout.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.katarem.yourvitality.resources.Res
import com.katarem.yourvitality.resources.ic_add
import com.katarem.yourvitality.resources.workout_plans_active
import com.katarem.yourvitality.resources.workout_plans_empty
import com.katarem.yourvitality.resources.workout_plans_exercise_count
import com.katarem.yourvitality.resources.workout_plans_new
import com.katarem.yourvitality.resources.workout_plans_set_active
import com.katarem.yourvitality.resources.workout_plans_storage_error
import com.katarem.yourvitality.resources.workout_plans_title
import com.katarem.yourvitality.ui.theme.YourVitalityTheme
import com.katarem.yourvitality.ui.workout.WorkoutTags
import com.katarem.yourvitality.ui.workout.dayOfWeekShortLabel
import kotlinx.collections.immutable.persistentListOf
import kotlinx.datetime.DayOfWeek
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun WorkoutPlansScreen(
    onOpenPlan: (Long) -> Unit,
    onCreatePlan: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: WorkoutPlansViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    WorkoutPlansContent(
        state = state,
        modifier = modifier,
        onOpenPlan = onOpenPlan,
        onCreatePlan = onCreatePlan,
        onSetActive = viewModel::onSetActive,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutPlansContent(
    state: WorkoutPlansUiState,
    modifier: Modifier = Modifier,
    onOpenPlan: (Long) -> Unit,
    onCreatePlan: () -> Unit,
    onSetActive: (Long) -> Unit,
) {
    Scaffold(
        modifier = modifier,
        topBar = { TopAppBar(title = { Text(stringResource(Res.string.workout_plans_title)) }) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onCreatePlan,
                icon = { Icon(painter = painterResource(Res.drawable.ic_add), contentDescription = null) },
                text = { Text(stringResource(Res.string.workout_plans_new)) },
                modifier = Modifier.testTag(WorkoutTags.NEW_PLAN),
            )
        },
        // The app scaffold around this screen already consumes the navigation bar insets.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { padding ->
        val bodyModifier = Modifier.fillMaxSize().padding(padding)
        if (state.isLoading) {
            Box(modifier = bodyModifier, contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        } else {
            PlanList(state = state, onOpenPlan = onOpenPlan, onSetActive = onSetActive, modifier = bodyModifier)
        }
    }
}

@Composable
private fun PlanList(
    state: WorkoutPlansUiState,
    modifier: Modifier = Modifier,
    onOpenPlan: (Long) -> Unit,
    onSetActive: (Long) -> Unit,
) {
    LazyColumn(
        modifier = modifier.testTag(WorkoutTags.PLAN_LIST),
        // Bottom padding keeps the last item clear of the floating action button.
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (state.storageError) {
            item(key = "storage_error") {
                Text(
                    text = stringResource(Res.string.workout_plans_storage_error),
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.testTag(WorkoutTags.PLANS_STORAGE_ERROR),
                )
            }
        }
        if (state.plans.isEmpty() && !state.storageError) {
            item(key = "empty") {
                Text(
                    text = stringResource(Res.string.workout_plans_empty),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.testTag(WorkoutTags.PLANS_EMPTY),
                )
            }
        }
        items(items = state.plans, key = { it.id }) { plan ->
            PlanItem(plan = plan, onOpen = { onOpenPlan(plan.id) }, onSetActive = { onSetActive(plan.id) })
        }
    }
}

@Composable
private fun PlanItem(
    plan: WorkoutPlanSummaryUi,
    onOpen: () -> Unit,
    onSetActive: () -> Unit,
) {
    Card(onClick = onOpen, modifier = Modifier.fillMaxWidth().testTag(WorkoutTags.plan(plan.id))) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = plan.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                if (plan.isActive) {
                    Text(
                        text = stringResource(Res.string.workout_plans_active),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.testTag(WorkoutTags.activeLabel(plan.id)),
                    )
                } else {
                    TextButton(onClick = onSetActive, modifier = Modifier.testTag(WorkoutTags.setActive(plan.id))) {
                        Text(stringResource(Res.string.workout_plans_set_active))
                    }
                }
            }
            Text(
                text = plan.trainingDays.map { stringResource(dayOfWeekShortLabel(it)) }.joinToString(", "),
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text =
                    pluralStringResource(
                        Res.plurals.workout_plans_exercise_count,
                        plan.exerciseCount,
                        plan.exerciseCount,
                    ),
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

private val previewPlans =
    persistentListOf(
        WorkoutPlanSummaryUi(
            id = 1,
            name = "Full body",
            trainingDays = persistentListOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY),
            exerciseCount = 6,
            isActive = true,
        ),
        WorkoutPlanSummaryUi(
            id = 2,
            name = "Upper body",
            trainingDays = persistentListOf(DayOfWeek.TUESDAY),
            exerciseCount = 1,
            isActive = false,
        ),
    )

@Preview
@Composable
private fun WorkoutPlansContentPreview() {
    YourVitalityTheme(darkTheme = false) {
        WorkoutPlansContent(
            state = WorkoutPlansUiState(isLoading = false, plans = previewPlans),
            onOpenPlan = {},
            onCreatePlan = {},
            onSetActive = {},
        )
    }
}

@Preview
@Composable
private fun WorkoutPlansContentDarkPreview() {
    YourVitalityTheme(darkTheme = true) {
        WorkoutPlansContent(
            state = WorkoutPlansUiState(isLoading = false, plans = previewPlans),
            onOpenPlan = {},
            onCreatePlan = {},
            onSetActive = {},
        )
    }
}

@Preview
@Composable
private fun WorkoutPlansContentEmptyPreview() {
    YourVitalityTheme(darkTheme = false) {
        WorkoutPlansContent(state = WorkoutPlansUiState(isLoading = false), onOpenPlan = {
        }, onCreatePlan = {}, onSetActive = {})
    }
}

@Preview
@Composable
private fun WorkoutPlansContentLoadingPreview() {
    YourVitalityTheme(darkTheme = false) {
        WorkoutPlansContent(state = WorkoutPlansUiState(), onOpenPlan = {}, onCreatePlan = {}, onSetActive = {})
    }
}

@Preview
@Composable
private fun WorkoutPlansContentStorageErrorPreview() {
    YourVitalityTheme(darkTheme = false) {
        WorkoutPlansContent(
            state = WorkoutPlansUiState(isLoading = false, storageError = true),
            onOpenPlan = {},
            onCreatePlan = {},
            onSetActive = {},
        )
    }
}
