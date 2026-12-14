package com.katarem.yourvitality.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.katarem.yourvitality.resources.Res
import com.katarem.yourvitality.resources.home_calories_storage_error
import com.katarem.yourvitality.resources.home_completion_save_error
import com.katarem.yourvitality.resources.home_create_plan
import com.katarem.yourvitality.resources.home_exercise_bodyweight
import com.katarem.yourvitality.resources.home_exercise_weighted
import com.katarem.yourvitality.resources.home_greeting
import com.katarem.yourvitality.resources.home_log_meal
import com.katarem.yourvitality.resources.home_next_workout
import com.katarem.yourvitality.resources.home_no_plan
import com.katarem.yourvitality.resources.home_rest_day
import com.katarem.yourvitality.resources.home_storage_error
import com.katarem.yourvitality.resources.home_streak
import com.katarem.yourvitality.resources.home_title
import com.katarem.yourvitality.resources.home_todays_calories
import com.katarem.yourvitality.resources.home_todays_workout
import com.katarem.yourvitality.ui.meal.CalorieSummary
import com.katarem.yourvitality.ui.workout.dayOfWeekLabel
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/**
 * [onCreatePlan] opens the new-plan form (inside the Plans tab) from the "Create a plan" button, [onLogMeal] the
 * meal entry form for today (inside the Meals tab) and [onSetUpProfile] the Profile tab.
 */
@Composable
fun HomeScreen(
    onCreatePlan: () -> Unit,
    onLogMeal: (LocalDate) -> Unit,
    onSetUpProfile: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    // "Today" may have changed while Home was in the back stack or the app was in the background.
    LifecycleResumeEffect(viewModel) {
        viewModel.onScreenResumed()
        onPauseOrDispose { }
    }
    HomeContent(
        state = state,
        modifier = modifier,
        onCreatePlan = onCreatePlan,
        onLogMeal = onLogMeal,
        onSetUpProfile = onSetUpProfile,
        onMarkWorkoutDone = viewModel::onMarkWorkoutDone,
        onUndoWorkoutDone = viewModel::onUndoWorkoutDone,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeContent(
    state: HomeUiState,
    modifier: Modifier = Modifier,
    onCreatePlan: () -> Unit,
    onLogMeal: (LocalDate) -> Unit,
    onSetUpProfile: () -> Unit,
    onMarkWorkoutDone: () -> Unit,
    onUndoWorkoutDone: () -> Unit,
) {
    Scaffold(
        modifier = modifier,
        topBar = { TopAppBar(title = { Text(stringResource(Res.string.home_title)) }) },
        // The app scaffold around this screen already consumes the navigation bar insets.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { padding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(Res.string.home_greeting),
                style = MaterialTheme.typography.headlineSmall,
            )
            state.progress?.let { progress ->
                Text(
                    text = pluralStringResource(Res.plurals.home_streak, progress.streakDays, progress.streakDays),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.testTag(HomeTags.STREAK),
                )
            }
            WorkoutSection(
                state = state,
                onCreatePlan = onCreatePlan,
                onMarkWorkoutDone = onMarkWorkoutDone,
                onUndoWorkoutDone = onUndoWorkoutDone,
            )
            TodaysStepsSection(state = state, onOpenProfile = onSetUpProfile)
            if (state.caloriesStorageError) {
                Text(
                    text = stringResource(Res.string.home_calories_storage_error),
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.testTag(HomeTags.CALORIES_STORAGE_ERROR),
                )
            }
            state.todaysCalories?.let { todaysCalories ->
                TodaysCaloriesCard(
                    todaysCalories = todaysCalories,
                    onLogMeal = { onLogMeal(todaysCalories.date) },
                    onSetUpProfile = onSetUpProfile,
                )
            }
        }
    }
}

/** The workout errors, today's workout card and this week's progress. */
@Composable
private fun WorkoutSection(
    state: HomeUiState,
    onCreatePlan: () -> Unit,
    onMarkWorkoutDone: () -> Unit,
    onUndoWorkoutDone: () -> Unit,
) {
    if (state.storageError) {
        Text(
            text = stringResource(Res.string.home_storage_error),
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.testTag(HomeTags.STORAGE_ERROR),
        )
    }
    if (state.completionSaveError) {
        Text(
            text = stringResource(Res.string.home_completion_save_error),
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.testTag(HomeTags.COMPLETION_SAVE_ERROR),
        )
    }
    state.todaysWorkout?.let { todaysWorkout ->
        TodaysWorkoutCard(
            todaysWorkout = todaysWorkout,
            onCreatePlan = onCreatePlan,
            onMarkWorkoutDone = onMarkWorkoutDone,
            onUndoWorkoutDone = onUndoWorkoutDone,
        )
    }
    state.progress?.let { progress -> ThisWeekCard(thisWeek = progress.thisWeek) }
}

@Composable
private fun TodaysCaloriesCard(
    todaysCalories: TodaysCaloriesUi,
    onLogMeal: () -> Unit,
    onSetUpProfile: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth().padding(top = 8.dp).testTag(HomeTags.TODAYS_CALORIES)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(text = stringResource(Res.string.home_todays_calories), style = MaterialTheme.typography.titleMedium)
            CalorieSummary(summary = todaysCalories.summary, onSetUpProfile = onSetUpProfile)
            Button(onClick = onLogMeal, modifier = Modifier.testTag(HomeTags.LOG_MEAL)) {
                Text(stringResource(Res.string.home_log_meal))
            }
        }
    }
}

@Composable
private fun TodaysWorkoutCard(
    todaysWorkout: TodaysWorkoutUi,
    onCreatePlan: () -> Unit,
    onMarkWorkoutDone: () -> Unit,
    onUndoWorkoutDone: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth().padding(top = 8.dp).testTag(HomeTags.TODAYS_WORKOUT)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            when (todaysWorkout) {
                TodaysWorkoutUi.NoActivePlan -> {
                    NoPlan(onCreatePlan = onCreatePlan)
                }

                is TodaysWorkoutUi.Rest -> {
                    RestDay(rest = todaysWorkout)
                }

                is TodaysWorkoutUi.Training -> {
                    Training(training = todaysWorkout)
                    Completion(
                        isCompleted = todaysWorkout.isCompleted,
                        onMarkWorkoutDone = onMarkWorkoutDone,
                        onUndoWorkoutDone = onUndoWorkoutDone,
                    )
                }
            }
        }
    }
}

@Composable
private fun NoPlan(onCreatePlan: () -> Unit) {
    Text(text = stringResource(Res.string.home_no_plan), style = MaterialTheme.typography.titleMedium)
    Button(onClick = onCreatePlan, modifier = Modifier.testTag(HomeTags.CREATE_PLAN)) {
        Text(stringResource(Res.string.home_create_plan))
    }
}

@Composable
private fun RestDay(rest: TodaysWorkoutUi.Rest) {
    CardTitle(planName = rest.planName)
    Text(text = stringResource(Res.string.home_rest_day), style = MaterialTheme.typography.titleLarge)
    Text(
        text = stringResource(Res.string.home_next_workout, stringResource(dayOfWeekLabel(rest.nextTrainingDay))),
        style = MaterialTheme.typography.bodyLarge,
    )
}

@Composable
private fun Training(training: TodaysWorkoutUi.Training) {
    CardTitle(planName = training.planName)
    training.exercises.forEach { exercise ->
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.fillMaxWidth()) {
            Text(text = exercise.name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            Text(
                text =
                    if (exercise.weightKg != null) {
                        stringResource(
                            Res.string.home_exercise_weighted,
                            exercise.sets,
                            exercise.reps,
                            exercise.weightKg,
                        )
                    } else {
                        stringResource(Res.string.home_exercise_bodyweight, exercise.sets, exercise.reps)
                    },
                style = MaterialTheme.typography.bodyLarge,
            )
        }
    }
}

@Composable
private fun CardTitle(planName: String) {
    Text(text = stringResource(Res.string.home_todays_workout), style = MaterialTheme.typography.titleMedium)
    Text(
        text = planName,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
