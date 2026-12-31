package com.katarem.yourvitality.ui.meal.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.katarem.yourvitality.domain.meal.MealType
import com.katarem.yourvitality.resources.Res
import com.katarem.yourvitality.resources.ic_close
import com.katarem.yourvitality.resources.ic_delete
import com.katarem.yourvitality.resources.meal_editor_delete
import com.katarem.yourvitality.resources.meal_editor_delete_cancel
import com.katarem.yourvitality.resources.meal_editor_delete_confirm
import com.katarem.yourvitality.resources.meal_editor_delete_message
import com.katarem.yourvitality.resources.meal_editor_delete_title
import com.katarem.yourvitality.resources.meal_editor_discard
import com.katarem.yourvitality.resources.meal_editor_kcal_label
import com.katarem.yourvitality.resources.meal_editor_name_label
import com.katarem.yourvitality.resources.meal_editor_save
import com.katarem.yourvitality.resources.meal_editor_storage_error
import com.katarem.yourvitality.resources.meal_editor_title_edit
import com.katarem.yourvitality.resources.meal_editor_title_new
import com.katarem.yourvitality.resources.meal_editor_type_label
import com.katarem.yourvitality.resources.meal_error_type_required
import com.katarem.yourvitality.ui.meal.MealTags
import com.katarem.yourvitality.ui.meal.dayLabel
import com.katarem.yourvitality.ui.meal.errorMessage
import com.katarem.yourvitality.ui.meal.mealTypeLabel
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * The meal entry form. [onNavigateUp] is the close icon, which discards the input (as the system back does);
 * [onFinished] leaves the screen once the entry was saved or deleted, or no longer exists.
 */
@Composable
fun MealEntryEditorScreen(
    target: MealEntryEditorTarget,
    onNavigateUp: () -> Unit,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: MealEntryEditorViewModel = koinViewModel { parametersOf(target) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.isFinished) {
        if (state.isFinished) onFinished()
    }
    // While searching, the system back closes the search like its arrow; in the form it navigates back as usual.
    NavigationBackHandler(
        state = rememberNavigationEventState(currentInfo = NavigationEventInfo.None),
        isBackEnabled = state.foodSearch != null,
        onBackCompleted = { viewModel.onEvent(MealEntryEditorEvent.FoodSearchClosed) },
    )
    val photoLauncher =
        rememberFoodPhotoLauncher(
            onPhoto = { viewModel.onEvent(MealEntryEditorEvent.PhotoChosen(it)) },
            onCameraUnavailable = { viewModel.onEvent(MealEntryEditorEvent.CameraUnavailable) },
        )
    MealEntryEditorContent(
        state = state,
        modifier = modifier,
        onNavigateUp = onNavigateUp,
        onTakePhoto = photoLauncher::takePhoto,
        onChoosePhoto = photoLauncher::choosePhoto,
        onEvent = viewModel::onEvent,
    )
}

/** [onTakePhoto] and [onChoosePhoto] open the camera app and the photo picker to fill a new entry from a photo. */
@Composable
fun MealEntryEditorContent(
    state: MealEntryEditorUiState,
    modifier: Modifier = Modifier,
    onNavigateUp: () -> Unit,
    onTakePhoto: () -> Unit,
    onChoosePhoto: () -> Unit,
    onEvent: (MealEntryEditorEvent) -> Unit,
) {
    val foodSearch = state.foodSearch
    if (foodSearch != null) {
        FoodSearchContent(state = foodSearch, modifier = modifier, onEvent = onEvent)
        return
    }
    Scaffold(
        modifier = modifier,
        topBar = { EditorTopBar(state = state, onNavigateUp = onNavigateUp, onEvent = onEvent) },
        // The app scaffold around this screen already consumes the navigation bar insets.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { padding ->
        // The keyboard covers the form under edge-to-edge, so the viewport shrinks by the IME height.
        val bodyModifier =
            Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
                .imePadding()
        val date = state.date
        if (state.isLoading || date == null) {
            Box(modifier = bodyModifier.padding(16.dp), contentAlignment = Alignment.Center) {
                if (state.storageError) StorageError() else CircularProgressIndicator()
            }
        } else {
            EditorForm(
                state = state,
                dateLabel = dayLabel(date, today = false),
                onTakePhoto = onTakePhoto,
                onChoosePhoto = onChoosePhoto,
                onEvent = onEvent,
                modifier = bodyModifier,
            )
        }
    }
    if (state.isDeleteConfirmationVisible) {
        DeleteConfirmationDialog(entryName = state.name, onEvent = onEvent)
    }
    ProModelConsentDialog(consent = state.proModelConsent, onEvent = onEvent)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditorTopBar(
    state: MealEntryEditorUiState,
    onNavigateUp: () -> Unit,
    onEvent: (MealEntryEditorEvent) -> Unit,
) {
    TopAppBar(
        title = {
            val title = if (state.isNew) Res.string.meal_editor_title_new else Res.string.meal_editor_title_edit
            Text(stringResource(title))
        },
        navigationIcon = {
            IconButton(
                onClick = onNavigateUp,
                enabled = !state.isSaving,
                modifier = Modifier.testTag(MealTags.CANCEL),
            ) {
                Icon(
                    painter = painterResource(Res.drawable.ic_close),
                    contentDescription = stringResource(Res.string.meal_editor_discard),
                )
            }
        },
        actions = {
            if (!state.isNew) {
                IconButton(
                    onClick = { onEvent(MealEntryEditorEvent.DeleteRequested) },
                    enabled = state.canWrite,
                    modifier = Modifier.testTag(MealTags.DELETE),
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_delete),
                        contentDescription = stringResource(Res.string.meal_editor_delete),
                    )
                }
            }
        },
    )
}

@Composable
private fun EditorForm(
    state: MealEntryEditorUiState,
    dateLabel: String,
    modifier: Modifier = Modifier,
    onTakePhoto: () -> Unit,
    onChoosePhoto: () -> Unit,
    onEvent: (MealEntryEditorEvent) -> Unit,
) {
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (state.storageError) StorageError()
        Text(
            text = dateLabel,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.testTag(MealTags.DATE),
        )
        if (state.isNew) {
            PhotoRecognitionSection(
                recognition = state.photoRecognition,
                recognitionMode = state.recognitionMode,
                isProModelInstalled = state.isProModelInstalled,
                onTakePhoto = onTakePhoto,
                onChoosePhoto = onChoosePhoto,
                onEvent = onEvent,
            )
        }
        OutlinedTextField(
            value = state.name,
            onValueChange = { onEvent(MealEntryEditorEvent.NameChanged(it)) },
            label = { Text(stringResource(Res.string.meal_editor_name_label)) },
            supportingText = state.errors.name?.let { { Text(stringResource(errorMessage(it))) } },
            isError = state.errors.name != null,
            singleLine = true,
            keyboardOptions =
                KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth().testTag(MealTags.NAME),
        )
        OutlinedTextField(
            value = state.kcal,
            onValueChange = { onEvent(MealEntryEditorEvent.KcalChanged(it)) },
            label = { Text(stringResource(Res.string.meal_editor_kcal_label)) },
            supportingText = state.errors.kcal?.let { { Text(stringResource(errorMessage(it))) } },
            isError = state.errors.kcal != null,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
            modifier = Modifier.fillMaxWidth().testTag(MealTags.KCAL),
        )
        MealTypeSelector(
            selected = state.mealType,
            showMissingError = state.errors.mealTypeMissing,
            onSelect = { onEvent(MealEntryEditorEvent.MealTypeSelected(it)) },
        )
        Button(
            onClick = { onEvent(MealEntryEditorEvent.Save) },
            enabled = !state.isSaving,
            modifier = Modifier.fillMaxWidth().testTag(MealTags.SAVE),
        ) {
            Text(stringResource(Res.string.meal_editor_save))
        }
    }
}

@Composable
private fun MealTypeSelector(
    selected: MealType?,
    showMissingError: Boolean,
    onSelect: (MealType) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(text = stringResource(Res.string.meal_editor_type_label), style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MealType.entries.forEach { mealType ->
                FilterChip(
                    selected = mealType == selected,
                    onClick = { onSelect(mealType) },
                    label = { Text(stringResource(mealTypeLabel(mealType))) },
                    modifier = Modifier.testTag(MealTags.type(mealType)),
                )
            }
        }
        if (showMissingError) {
            Text(
                text = stringResource(Res.string.meal_error_type_required),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.testTag(MealTags.TYPE_ERROR),
            )
        }
    }
}

@Composable
private fun DeleteConfirmationDialog(
    entryName: String,
    onEvent: (MealEntryEditorEvent) -> Unit,
) {
    AlertDialog(
        onDismissRequest = { onEvent(MealEntryEditorEvent.DeleteDismissed) },
        title = { Text(stringResource(Res.string.meal_editor_delete_title)) },
        text = { Text(stringResource(Res.string.meal_editor_delete_message, entryName.trim())) },
        confirmButton = {
            TextButton(
                onClick = { onEvent(MealEntryEditorEvent.DeleteConfirmed) },
                modifier = Modifier.testTag(MealTags.DELETE_CONFIRM),
            ) {
                Text(stringResource(Res.string.meal_editor_delete_confirm))
            }
        },
        dismissButton = {
            TextButton(
                onClick = { onEvent(MealEntryEditorEvent.DeleteDismissed) },
                modifier = Modifier.testTag(MealTags.DELETE_CANCEL),
            ) {
                Text(stringResource(Res.string.meal_editor_delete_cancel))
            }
        },
        modifier = Modifier.testTag(MealTags.DELETE_DIALOG),
    )
}

@Composable
private fun StorageError() {
    Text(
        text = stringResource(Res.string.meal_editor_storage_error),
        color = MaterialTheme.colorScheme.error,
        modifier = Modifier.testTag(MealTags.EDITOR_STORAGE_ERROR),
    )
}
