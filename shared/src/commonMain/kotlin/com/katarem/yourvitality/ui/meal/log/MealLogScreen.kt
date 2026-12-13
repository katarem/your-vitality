package com.katarem.yourvitality.ui.meal.log

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.katarem.yourvitality.domain.meal.MealType
import com.katarem.yourvitality.resources.Res
import com.katarem.yourvitality.resources.ic_add
import com.katarem.yourvitality.resources.ic_chevron_left
import com.katarem.yourvitality.resources.ic_chevron_right
import com.katarem.yourvitality.resources.meal_kcal
import com.katarem.yourvitality.resources.meal_log_add
import com.katarem.yourvitality.resources.meal_log_add_to
import com.katarem.yourvitality.resources.meal_log_next_day
import com.katarem.yourvitality.resources.meal_log_previous_day
import com.katarem.yourvitality.resources.meal_log_storage_error
import com.katarem.yourvitality.resources.meal_log_title
import com.katarem.yourvitality.ui.meal.CalorieSummary
import com.katarem.yourvitality.ui.meal.MealTags
import com.katarem.yourvitality.ui.meal.dayLabel
import com.katarem.yourvitality.ui.meal.mealTypeLabel
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/**
 * The meal log of a day. [onOpenEntry] opens an entry in the form, [onAddEntry] opens the form for a new entry of
 * the shown day and the tapped meal type, and [onSetUpProfile] opens the Profile tab.
 */
@Composable
fun MealLogScreen(
    onOpenEntry: (Long) -> Unit,
    onAddEntry: (LocalDate, MealType) -> Unit,
    onSetUpProfile: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: MealLogViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    // "Today" may have changed while the view was in the back stack or the app was in the background.
    LifecycleResumeEffect(viewModel) {
        viewModel.onScreenResumed()
        onPauseOrDispose { }
    }
    MealLogContent(
        state = state,
        modifier = modifier,
        onPreviousDay = viewModel::onPreviousDay,
        onNextDay = viewModel::onNextDay,
        onOpenEntry = onOpenEntry,
        onAddEntry = onAddEntry,
        onSetUpProfile = onSetUpProfile,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MealLogContent(
    state: MealLogUiState,
    modifier: Modifier = Modifier,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    onOpenEntry: (Long) -> Unit,
    onAddEntry: (LocalDate, MealType) -> Unit,
    onSetUpProfile: () -> Unit,
) {
    Scaffold(
        modifier = modifier,
        topBar = { TopAppBar(title = { Text(stringResource(Res.string.meal_log_title)) }) },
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
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            DayHeader(state = state, onPreviousDay = onPreviousDay, onNextDay = onNextDay)
            when {
                state.isLoading -> {
                    Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }

                state.storageError -> {
                    Text(
                        text = stringResource(Res.string.meal_log_storage_error),
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.testTag(MealTags.LOG_STORAGE_ERROR),
                    )
                }

                else -> {
                    DayLog(
                        state = state,
                        onOpenEntry = onOpenEntry,
                        onAddEntry = onAddEntry,
                        onSetUpProfile = onSetUpProfile,
                    )
                }
            }
        }
    }
}

@Composable
private fun DayHeader(
    state: MealLogUiState,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onPreviousDay, modifier = Modifier.testTag(MealTags.PREVIOUS_DAY)) {
            Icon(
                painter = painterResource(Res.drawable.ic_chevron_left),
                contentDescription = stringResource(Res.string.meal_log_previous_day),
            )
        }
        Text(
            text = dayLabel(state.date, today = state.isToday),
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f).testTag(MealTags.DATE),
        )
        IconButton(onClick = onNextDay, enabled = !state.isToday, modifier = Modifier.testTag(MealTags.NEXT_DAY)) {
            Icon(
                painter = painterResource(Res.drawable.ic_chevron_right),
                contentDescription = stringResource(Res.string.meal_log_next_day),
            )
        }
    }
}

@Composable
private fun DayLog(
    state: MealLogUiState,
    onOpenEntry: (Long) -> Unit,
    onAddEntry: (LocalDate, MealType) -> Unit,
    onSetUpProfile: () -> Unit,
) {
    state.summary?.let { summary ->
        Card(modifier = Modifier.fillMaxWidth()) {
            CalorieSummary(summary = summary, modifier = Modifier.padding(16.dp), onSetUpProfile = onSetUpProfile)
        }
    }
    state.groups.forEach { group ->
        MealGroupCard(
            group = group,
            onOpenEntry = onOpenEntry,
            onAdd = { onAddEntry(state.date, group.mealType) },
        )
    }
}

@Composable
private fun MealGroupCard(
    group: MealGroupUi,
    onOpenEntry: (Long) -> Unit,
    onAdd: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth().testTag(MealTags.group(group.mealType))) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            val mealTypeName = stringResource(mealTypeLabel(group.mealType))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = mealTypeName, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                if (group.entries.isNotEmpty()) {
                    Text(
                        text = stringResource(Res.string.meal_kcal, group.subtotalKcal),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.testTag(MealTags.subtotal(group.mealType)),
                    )
                }
            }
            group.entries.forEach { entry ->
                EntryRow(entry = entry, onOpen = { onOpenEntry(entry.id) })
            }
            val addDescription = stringResource(Res.string.meal_log_add_to, mealTypeName)
            TextButton(
                onClick = onAdd,
                modifier =
                    Modifier.testTag(MealTags.add(group.mealType)).semantics {
                        contentDescription =
                            addDescription
                    },
            ) {
                Icon(painter = painterResource(Res.drawable.ic_add), contentDescription = null)
                Text(text = stringResource(Res.string.meal_log_add), modifier = Modifier.padding(start = 8.dp))
            }
        }
    }
}

@Composable
private fun EntryRow(
    entry: MealEntryUi,
    onOpen: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable(onClick = onOpen)
                .testTag(MealTags.entry(entry.id)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(text = entry.name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Text(text = stringResource(Res.string.meal_kcal, entry.kcal), style = MaterialTheme.typography.bodyLarge)
    }
}
