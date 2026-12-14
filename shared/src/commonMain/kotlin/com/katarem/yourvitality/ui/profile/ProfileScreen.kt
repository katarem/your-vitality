package com.katarem.yourvitality.ui.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.katarem.yourvitality.domain.profile.ActivityLevel
import com.katarem.yourvitality.domain.profile.Sex
import com.katarem.yourvitality.domain.profile.WeightGoal
import com.katarem.yourvitality.resources.Res
import com.katarem.yourvitality.resources.profile_activity_label
import com.katarem.yourvitality.resources.profile_activity_measured_notice
import com.katarem.yourvitality.resources.profile_base_target_label
import com.katarem.yourvitality.resources.profile_floor_notice
import com.katarem.yourvitality.resources.profile_goal_label
import com.katarem.yourvitality.resources.profile_height_label
import com.katarem.yourvitality.resources.profile_save
import com.katarem.yourvitality.resources.profile_sex_label
import com.katarem.yourvitality.resources.profile_storage_error
import com.katarem.yourvitality.resources.profile_target_label
import com.katarem.yourvitality.resources.profile_target_value
import com.katarem.yourvitality.resources.profile_title
import com.katarem.yourvitality.resources.profile_weight_label
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** [footer] is shown below the profile form, e.g. the app updates section. */
@Composable
fun ProfileScreen(
    modifier: Modifier = Modifier,
    viewModel: ProfileViewModel = koinViewModel(),
    footer: @Composable () -> Unit = {},
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ProfileContent(state = state, modifier = modifier, onEvent = viewModel::onEvent, footer = footer)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileContent(
    state: ProfileUiState,
    modifier: Modifier = Modifier,
    footer: @Composable () -> Unit = {},
    onEvent: (ProfileEvent) -> Unit,
) {
    Scaffold(
        modifier = modifier,
        topBar = { TopAppBar(title = { Text(stringResource(Res.string.profile_title)) }) },
        // The app scaffold around this screen already consumes the navigation bar insets.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { padding ->
        ProfileForm(
            state = state,
            footer = footer,
            onEvent = onEvent,
            // The keyboard covers the form under edge-to-edge, so the scroll viewport shrinks by the IME height
            // not already taken by the bars around it (consumed as part of the scaffold padding).
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .consumeWindowInsets(padding)
                    .imePadding(),
        )
    }
}

@Composable
private fun ProfileForm(
    state: ProfileUiState,
    footer: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    onEvent: (ProfileEvent) -> Unit,
) {
    Column(
        modifier =
            modifier
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        BirthDateField(
            value = state.birthDate,
            error = state.errors.birthDate,
            picker = state.birthDatePicker,
            onEvent = onEvent,
        )
        SexSelector(
            selected = state.sex,
            error = state.errors.sex,
            onSelect = { onEvent(ProfileEvent.SexSelected(it)) },
        )
        NumberField(
            value = state.weightKg,
            label = Res.string.profile_weight_label,
            error = state.errors.weightKg,
            testTag = ProfileTags.WEIGHT,
            onValueChange = { onEvent(ProfileEvent.WeightChanged(it)) },
        )
        NumberField(
            value = state.heightCm,
            label = Res.string.profile_height_label,
            error = state.errors.heightCm,
            testTag = ProfileTags.HEIGHT,
            onValueChange = { onEvent(ProfileEvent.HeightChanged(it)) },
        )
        ActivityAndGoalSelectors(
            activityLevel = state.activityLevel,
            activityMeasured = state.activityMeasured,
            goal = state.goal,
            errors = state.errors,
            onEvent = onEvent,
        )
        SaveAndTarget(state = state, onEvent = onEvent)
        footer()
    }
}

/** The Save button, its storage error and the saved profile's target; emitted into the parent column. */
@Composable
private fun SaveAndTarget(
    state: ProfileUiState,
    onEvent: (ProfileEvent) -> Unit,
) {
    Button(
        onClick = { onEvent(ProfileEvent.Save) },
        enabled = !state.isSaving,
        modifier = Modifier.fillMaxWidth().testTag(ProfileTags.SAVE),
    ) {
        Text(stringResource(Res.string.profile_save))
    }
    if (state.storageError) {
        Text(
            text = stringResource(Res.string.profile_storage_error),
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.testTag(ProfileTags.STORAGE_ERROR),
        )
    }
    state.targetKcal?.let { targetKcal ->
        TargetCard(
            targetKcal = targetKcal,
            floorApplied = state.floorApplied,
            activityMeasured = state.activityMeasured,
        )
    }
}

/** Emitted into the parent column so they keep its spacing. */
@Composable
private fun ActivityAndGoalSelectors(
    activityLevel: ActivityLevel?,
    activityMeasured: Boolean,
    goal: WeightGoal?,
    errors: ProfileFormErrors,
    onEvent: (ProfileEvent) -> Unit,
) {
    if (activityMeasured) {
        Text(
            text = stringResource(Res.string.profile_activity_measured_notice),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.testTag(ProfileTags.ACTIVITY_MEASURED_NOTICE),
        )
    }
    RadioGroup(
        title = Res.string.profile_activity_label,
        options = ActivityLevel.entries,
        selected = activityLevel,
        error = errors.activityLevel,
        optionLabel = ::activityLevelLabel,
        optionTag = ProfileTags::activityLevel,
        modifier = Modifier.testTag(ProfileTags.ACTIVITY_LEVEL),
        onSelect = { onEvent(ProfileEvent.ActivityLevelSelected(it)) },
    )
    RadioGroup(
        title = Res.string.profile_goal_label,
        options = WeightGoal.entries,
        selected = goal,
        error = errors.goal,
        optionLabel = ::goalLabel,
        optionTag = ProfileTags::goal,
        modifier = Modifier.testTag(ProfileTags.GOAL),
        onSelect = { onEvent(ProfileEvent.GoalSelected(it)) },
    )
}

@Composable
private fun SexSelector(
    selected: Sex?,
    error: ProfileFieldError?,
    onSelect: (Sex) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(text = stringResource(Res.string.profile_sex_label), style = MaterialTheme.typography.titleSmall)
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth().testTag(ProfileTags.SEX)) {
            Sex.entries.forEachIndexed { index, sex ->
                SegmentedButton(
                    selected = sex == selected,
                    onClick = { onSelect(sex) },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = Sex.entries.size),
                    modifier = Modifier.testTag(ProfileTags.sex(sex)),
                ) {
                    Text(stringResource(sexLabel(sex)))
                }
            }
        }
        FieldError(error)
    }
}

@Composable
private fun NumberField(
    value: String,
    label: StringResource,
    error: ProfileFieldError?,
    testTag: String,
    onValueChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(stringResource(label)) },
        supportingText = error?.let { { Text(stringResource(errorMessage(it))) } },
        isError = error != null,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
        modifier = Modifier.fillMaxWidth().testTag(testTag),
    )
}

@Composable
private fun <T> RadioGroup(
    title: StringResource,
    options: List<T>,
    selected: T?,
    error: ProfileFieldError?,
    optionLabel: (T) -> StringResource,
    optionTag: (T) -> String,
    modifier: Modifier = Modifier,
    onSelect: (T) -> Unit,
) {
    Column(modifier = modifier.selectableGroup()) {
        Text(text = stringResource(title), style = MaterialTheme.typography.titleSmall)
        options.forEach { option ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .selectable(
                            selected = option == selected,
                            role = Role.RadioButton,
                            onClick = { onSelect(option) },
                        ).testTag(optionTag(option)),
            ) {
                RadioButton(selected = option == selected, onClick = null)
                Text(text = stringResource(optionLabel(option)), modifier = Modifier.padding(start = 16.dp))
            }
        }
        FieldError(error)
    }
}

@Composable
private fun FieldError(error: ProfileFieldError?) {
    if (error != null) {
        Text(
            text = stringResource(errorMessage(error)),
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
private fun TargetCard(
    targetKcal: Int,
    floorApplied: Boolean,
    activityMeasured: Boolean,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text =
                    stringResource(
                        if (activityMeasured) Res.string.profile_base_target_label else Res.string.profile_target_label,
                    ),
                style = MaterialTheme.typography.titleSmall,
            )
            Text(
                text = stringResource(Res.string.profile_target_value, targetKcal),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.testTag(ProfileTags.TARGET),
            )
            if (floorApplied) {
                Text(
                    text = stringResource(Res.string.profile_floor_notice),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.testTag(ProfileTags.FLOOR_NOTICE),
                )
            }
        }
    }
}
