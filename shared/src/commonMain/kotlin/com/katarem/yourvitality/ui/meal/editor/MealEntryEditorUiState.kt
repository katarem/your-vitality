package com.katarem.yourvitality.ui.meal.editor

import com.katarem.yourvitality.domain.food.FoodPhoto
import com.katarem.yourvitality.domain.food.FoodSuggestion
import com.katarem.yourvitality.domain.meal.MealType
import kotlinx.collections.immutable.ImmutableList
import kotlinx.datetime.LocalDate

/**
 * Entry form state. [name] and [kcal] hold the raw input; [date] is the day the entry belongs to (`null` while an
 * existing entry is loading). [isSaved], [isDeleted] and [notFound] tell the screen to leave. [photoRecognition] is the
 * dish recognition from a photo, offered for new entries only.
 */
data class MealEntryEditorUiState(
    val isNew: Boolean,
    val date: LocalDate? = null,
    val name: String = "",
    val kcal: String = "",
    val mealType: MealType? = null,
    val errors: MealEntryFormErrors = MealEntryFormErrors(),
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val isDeleteConfirmationVisible: Boolean = false,
    val isSaved: Boolean = false,
    val isDeleted: Boolean = false,
    val notFound: Boolean = false,
    val storageError: Boolean = false,
    val photoRecognition: PhotoRecognitionUiState = PhotoRecognitionUiState.Idle,
) {
    val isFinished: Boolean
        get() = isSaved || isDeleted || notFound

    /** Saving and deleting need the entry loaded and no other write in progress. */
    val canWrite: Boolean
        get() = !isLoading && !isSaving && date != null
}

/** Validation errors of the form; `null` and `false` mean valid. */
data class MealEntryFormErrors(
    val name: MealFieldError? = null,
    val kcal: MealFieldError? = null,
    val mealTypeMissing: Boolean = false,
) {
    val hasErrors: Boolean
        get() = name != null || kcal != null || mealTypeMissing
}

/** Recognising the dish in a photo to fill the form. */
sealed interface PhotoRecognitionUiState {
    /** No photo is being recognised and nothing is shown. */
    data object Idle : PhotoRecognitionUiState

    data object Recognizing : PhotoRecognitionUiState

    /** Dishes the user may pick, most likely first. */
    data class Suggestions(
        val suggestions: ImmutableList<FoodSuggestion>,
    ) : PhotoRecognitionUiState

    data object NothingRecognized : PhotoRecognitionUiState

    data object Failed : PhotoRecognitionUiState

    data object CameraUnavailable : PhotoRecognitionUiState
}

enum class MealFieldError {
    REQUIRED,
    NAME_TOO_LONG,
    INVALID_WHOLE_NUMBER,
    KCAL_OUT_OF_RANGE,
}

sealed interface MealEntryEditorEvent {
    data class NameChanged(
        val text: String,
    ) : MealEntryEditorEvent

    data class KcalChanged(
        val text: String,
    ) : MealEntryEditorEvent

    data class MealTypeSelected(
        val mealType: MealType,
    ) : MealEntryEditorEvent

    data object Save : MealEntryEditorEvent

    /** A photo was picked or taken; recognising it replaces any earlier suggestions. */
    data class PhotoChosen(
        val photo: FoodPhoto,
    ) : MealEntryEditorEvent

    data object CameraUnavailable : MealEntryEditorEvent

    /** Fills the form with [suggestion], shown to the user as [name] (the dish name in the app language). */
    data class SuggestionChosen(
        val suggestion: FoodSuggestion,
        val name: String,
    ) : MealEntryEditorEvent

    /** Hides the suggestions or the recognition message. */
    data object PhotoRecognitionDismissed : MealEntryEditorEvent

    /** Only for a stored entry: asks for confirmation before deleting. */
    data object DeleteRequested : MealEntryEditorEvent

    data object DeleteConfirmed : MealEntryEditorEvent

    data object DeleteDismissed : MealEntryEditorEvent
}
