package com.katarem.yourvitality.ui.meal.editor

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.katarem.yourvitality.domain.food.FoodNameLanguage
import com.katarem.yourvitality.domain.food.FoodSuggestion
import com.katarem.yourvitality.resources.Res
import com.katarem.yourvitality.resources.food_name_language
import com.katarem.yourvitality.resources.meal_photo_approximate_note
import com.katarem.yourvitality.resources.meal_photo_camera_unavailable
import com.katarem.yourvitality.resources.meal_photo_choose
import com.katarem.yourvitality.resources.meal_photo_dismiss
import com.katarem.yourvitality.resources.meal_photo_failed
import com.katarem.yourvitality.resources.meal_photo_mode_basic
import com.katarem.yourvitality.resources.meal_photo_mode_pro
import com.katarem.yourvitality.resources.meal_photo_mode_pro_note
import com.katarem.yourvitality.resources.meal_photo_nothing_recognized
import com.katarem.yourvitality.resources.meal_photo_pro_remove
import com.katarem.yourvitality.resources.meal_photo_recognizing
import com.katarem.yourvitality.resources.meal_photo_suggestion_details
import com.katarem.yourvitality.resources.meal_photo_suggestion_kcal
import com.katarem.yourvitality.resources.meal_photo_suggestions_title
import com.katarem.yourvitality.resources.meal_photo_take
import com.katarem.yourvitality.resources.meal_photo_title
import com.katarem.yourvitality.resources.meal_search_open
import com.katarem.yourvitality.ui.meal.MealTags
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

private const val PERCENT = 100

/**
 * "Fill in from a photo": the take and choose buttons, what recognising the photo found and, always at hand in case it
 * is wrong, the button that searches the food list. Food names follow the
 * language of the app's strings, so they always match the rest of the screen.
 */
@Composable
internal fun PhotoRecognitionSection(
    recognition: PhotoRecognitionUiState,
    recognitionMode: FoodRecognitionMode,
    isProModelInstalled: Boolean,
    modifier: Modifier = Modifier,
    onTakePhoto: () -> Unit,
    onChoosePhoto: () -> Unit,
    onEvent: (MealEntryEditorEvent) -> Unit,
) {
    val language = FoodNameLanguage.fromTag(stringResource(Res.string.food_name_language))
    OutlinedCard(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(text = stringResource(Res.string.meal_photo_title), style = MaterialTheme.typography.titleSmall)
            val isRecognizing = recognition == PhotoRecognitionUiState.Recognizing
            RecognitionModeRow(
                mode = recognitionMode,
                isProModelInstalled = isProModelInstalled,
                enabled = !isRecognizing,
                onEvent = onEvent,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onTakePhoto,
                    enabled = !isRecognizing,
                    modifier = Modifier.testTag(MealTags.PHOTO_TAKE),
                ) {
                    Text(stringResource(Res.string.meal_photo_take))
                }
                OutlinedButton(
                    onClick = onChoosePhoto,
                    enabled = !isRecognizing,
                    modifier = Modifier.testTag(MealTags.PHOTO_CHOOSE),
                ) {
                    Text(stringResource(Res.string.meal_photo_choose))
                }
            }
            RecognitionResult(recognition = recognition, language = language, onEvent = onEvent)
            FilledTonalButton(
                onClick = { onEvent(MealEntryEditorEvent.FoodSearchOpened(language)) },
                modifier = Modifier.fillMaxWidth().testTag(MealTags.SEARCH_OPEN),
            ) {
                Text(stringResource(Res.string.meal_search_open))
            }
        }
    }
}

/** Basic or Pro recognition, and removing the Pro model from the device when it is installed. */
@Composable
private fun RecognitionModeRow(
    mode: FoodRecognitionMode,
    isProModelInstalled: Boolean,
    enabled: Boolean,
    onEvent: (MealEntryEditorEvent) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = mode == FoodRecognitionMode.BASIC,
                onClick = { onEvent(MealEntryEditorEvent.RecognitionModeSelected(FoodRecognitionMode.BASIC)) },
                enabled = enabled,
                label = { Text(stringResource(Res.string.meal_photo_mode_basic)) },
                modifier = Modifier.testTag(MealTags.PHOTO_MODE_BASIC),
            )
            FilterChip(
                selected = mode == FoodRecognitionMode.PRO,
                onClick = { onEvent(MealEntryEditorEvent.RecognitionModeSelected(FoodRecognitionMode.PRO)) },
                enabled = enabled,
                label = { Text(stringResource(Res.string.meal_photo_mode_pro)) },
                modifier = Modifier.testTag(MealTags.PHOTO_MODE_PRO),
            )
        }
        if (mode == FoodRecognitionMode.PRO) {
            Text(
                text = stringResource(Res.string.meal_photo_mode_pro_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (isProModelInstalled) {
            TextButton(
                onClick = { onEvent(MealEntryEditorEvent.ProModelRemoved) },
                enabled = enabled,
                modifier = Modifier.testTag(MealTags.PHOTO_PRO_REMOVE),
            ) {
                Text(stringResource(Res.string.meal_photo_pro_remove))
            }
        }
    }
}

@Composable
private fun RecognitionResult(
    recognition: PhotoRecognitionUiState,
    language: FoodNameLanguage,
    onEvent: (MealEntryEditorEvent) -> Unit,
) {
    when (recognition) {
        // Nothing to show until a photo is picked.
        PhotoRecognitionUiState.Idle -> {}

        PhotoRecognitionUiState.Recognizing -> {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.testTag(MealTags.PHOTO_RECOGNIZING),
            ) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp))
                Text(stringResource(Res.string.meal_photo_recognizing))
            }
        }

        is PhotoRecognitionUiState.Suggestions -> {
            SuggestionList(suggestions = recognition, language = language, onEvent = onEvent)
        }

        PhotoRecognitionUiState.NothingRecognized -> {
            RecognitionMessage(Res.string.meal_photo_nothing_recognized, onEvent)
        }

        PhotoRecognitionUiState.Failed -> {
            RecognitionMessage(Res.string.meal_photo_failed, onEvent)
        }

        PhotoRecognitionUiState.CameraUnavailable -> {
            RecognitionMessage(Res.string.meal_photo_camera_unavailable, onEvent)
        }
    }
}

@Composable
private fun SuggestionList(
    suggestions: PhotoRecognitionUiState.Suggestions,
    language: FoodNameLanguage,
    onEvent: (MealEntryEditorEvent) -> Unit,
) {
    Column(modifier = Modifier.testTag(MealTags.PHOTO_SUGGESTIONS)) {
        Text(
            text = stringResource(Res.string.meal_photo_suggestions_title),
            style = MaterialTheme.typography.bodyMedium,
        )
        suggestions.suggestions.forEachIndexed { position, suggestion ->
            SuggestionItem(
                suggestion = suggestion,
                name = suggestion.food.name(language),
                showsMatch = suggestions.showsMatch,
                modifier = Modifier.testTag(MealTags.photoSuggestion(position)),
                onEvent = onEvent,
            )
        }
        Text(
            text = stringResource(Res.string.meal_photo_approximate_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        DismissButton(onEvent)
    }
}

@Composable
private fun SuggestionItem(
    suggestion: FoodSuggestion,
    name: String,
    showsMatch: Boolean,
    modifier: Modifier = Modifier,
    onEvent: (MealEntryEditorEvent) -> Unit,
) {
    ListItem(
        supportingContent = {
            if (showsMatch) {
                Text(
                    stringResource(
                        Res.string.meal_photo_suggestion_details,
                        suggestion.food.kcalPerServing,
                        (suggestion.confidence * PERCENT).roundToInt(),
                    ),
                )
            } else {
                Text(stringResource(Res.string.meal_photo_suggestion_kcal, suggestion.food.kcalPerServing))
            }
        },
        modifier =
            modifier.fillMaxWidth().clickable {
                onEvent(MealEntryEditorEvent.FoodChosen(food = suggestion.food, name = name))
            },
    ) {
        Text(name)
    }
}

@Composable
private fun RecognitionMessage(
    message: StringResource,
    onEvent: (MealEntryEditorEvent) -> Unit,
) {
    Column(modifier = Modifier.testTag(MealTags.PHOTO_MESSAGE)) {
        Text(text = stringResource(message), color = MaterialTheme.colorScheme.onSurfaceVariant)
        DismissButton(onEvent)
    }
}

@Composable
private fun DismissButton(onEvent: (MealEntryEditorEvent) -> Unit) {
    TextButton(
        onClick = { onEvent(MealEntryEditorEvent.PhotoRecognitionDismissed) },
        modifier = Modifier.testTag(MealTags.PHOTO_DISMISS),
    ) {
        Text(stringResource(Res.string.meal_photo_dismiss))
    }
}
