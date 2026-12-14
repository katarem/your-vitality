package com.katarem.yourvitality.ui.meal.editor

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.katarem.yourvitality.domain.food.Dish
import com.katarem.yourvitality.domain.food.FoodSuggestion
import com.katarem.yourvitality.domain.meal.MealType
import com.katarem.yourvitality.ui.theme.YourVitalityTheme
import kotlinx.collections.immutable.persistentListOf
import kotlinx.datetime.LocalDate

private val previewDate = LocalDate(2027, 1, 4)

@Preview
@Composable
private fun MealEntryEditorNewPreview() {
    YourVitalityTheme(darkTheme = false) {
        MealEntryEditorContent(
            state = MealEntryEditorUiState(isNew = true, date = previewDate, mealType = MealType.LUNCH),
            onNavigateUp = {},
            onTakePhoto = {},
            onChoosePhoto = {},
            onEvent = {},
        )
    }
}

@Preview
@Composable
private fun MealEntryEditorEditDarkPreview() {
    YourVitalityTheme(darkTheme = true) {
        MealEntryEditorContent(
            state =
                MealEntryEditorUiState(
                    isNew = false,
                    date = previewDate,
                    name = "Paella",
                    kcal = "650",
                    mealType = MealType.LUNCH,
                ),
            onNavigateUp = {},
            onTakePhoto = {},
            onChoosePhoto = {},
            onEvent = {},
        )
    }
}

@Preview
@Composable
private fun MealEntryEditorErrorsPreview() {
    YourVitalityTheme(darkTheme = false) {
        MealEntryEditorContent(
            state =
                MealEntryEditorUiState(
                    isNew = true,
                    date = previewDate,
                    kcal = "12.5",
                    errors =
                        MealEntryFormErrors(
                            name = MealFieldError.REQUIRED,
                            kcal = MealFieldError.INVALID_WHOLE_NUMBER,
                            mealTypeMissing = true,
                        ),
                ),
            onNavigateUp = {},
            onTakePhoto = {},
            onChoosePhoto = {},
            onEvent = {},
        )
    }
}

@Preview
@Composable
private fun MealEntryEditorLoadingPreview() {
    YourVitalityTheme(darkTheme = false) {
        MealEntryEditorContent(
            state = MealEntryEditorUiState(isNew = false, isLoading = true),
            onNavigateUp = {},
            onTakePhoto = {},
            onChoosePhoto = {},
            onEvent = {},
        )
    }
}

@Preview
@Composable
private fun MealEntryEditorStorageErrorPreview() {
    YourVitalityTheme(darkTheme = false) {
        MealEntryEditorContent(
            state = MealEntryEditorUiState(isNew = false, isLoading = true, storageError = true),
            onNavigateUp = {},
            onTakePhoto = {},
            onChoosePhoto = {},
            onEvent = {},
        )
    }
}

@Preview
@Composable
private fun MealEntryEditorPhotoSuggestionsPreview() {
    YourVitalityTheme(darkTheme = false) {
        MealEntryEditorContent(
            state =
                MealEntryEditorUiState(
                    isNew = true,
                    date = previewDate,
                    mealType = MealType.LUNCH,
                    photoRecognition =
                        PhotoRecognitionUiState.Suggestions(
                            persistentListOf(
                                FoodSuggestion(Dish(1660, 550, "Paella", "Paella"), confidence = 0.62f),
                                FoodSuggestion(Dish(1176, 500, "Arròs negre", "Arroz negro"), confidence = 0.21f),
                                FoodSuggestion(Dish(266, 500, "Fideuà", "Fideuà"), confidence = 0.11f),
                            ),
                        ),
                ),
            onNavigateUp = {},
            onTakePhoto = {},
            onChoosePhoto = {},
            onEvent = {},
        )
    }
}

@Preview
@Composable
private fun MealEntryEditorPhotoRecognizingDarkPreview() {
    YourVitalityTheme(darkTheme = true) {
        MealEntryEditorContent(
            state =
                MealEntryEditorUiState(
                    isNew = true,
                    date = previewDate,
                    photoRecognition = PhotoRecognitionUiState.Recognizing,
                ),
            onNavigateUp = {},
            onTakePhoto = {},
            onChoosePhoto = {},
            onEvent = {},
        )
    }
}

@Preview
@Composable
private fun MealEntryEditorNothingRecognizedPreview() {
    YourVitalityTheme(darkTheme = false) {
        MealEntryEditorContent(
            state =
                MealEntryEditorUiState(
                    isNew = true,
                    date = previewDate,
                    photoRecognition = PhotoRecognitionUiState.NothingRecognized,
                ),
            onNavigateUp = {},
            onTakePhoto = {},
            onChoosePhoto = {},
            onEvent = {},
        )
    }
}
