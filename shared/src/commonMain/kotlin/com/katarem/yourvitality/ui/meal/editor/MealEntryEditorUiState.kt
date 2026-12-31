package com.katarem.yourvitality.ui.meal.editor

import com.katarem.yourvitality.domain.food.Food
import com.katarem.yourvitality.domain.food.FoodNameLanguage
import com.katarem.yourvitality.domain.food.FoodPhoto
import com.katarem.yourvitality.domain.food.FoodSearch
import com.katarem.yourvitality.domain.food.FoodSuggestion
import com.katarem.yourvitality.domain.meal.MealType
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.datetime.LocalDate

/**
 * Entry form state. [name] and [kcal] hold the raw input; [date] is the day the entry belongs to (`null` while an
 * existing entry is loading). [isSaved], [isDeleted] and [notFound] tell the screen to leave. [photoRecognition] is the
 * food recognition from a photo and [foodSearch] the open search over the food list (`null` while closed), both offered
 * for new entries only. [isKcalFromFood] tells the calories of a picked food from those the user typed.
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
    val foodSearch: FoodSearchUiState? = null,
    val isKcalFromFood: Boolean = false,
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

/** Searching the food list by name in [language]. [results] is `null` until the list has been read. */
data class FoodSearchUiState(
    val language: FoodNameLanguage,
    val query: String = "",
    val results: ImmutableList<Food>? = null,
)

/** What [search] finds for the query; still loading while there is no search in this language. */
internal fun FoodSearchUiState.withResultsOf(search: FoodSearch?): FoodSearchUiState =
    copy(results = search?.takeIf { it.language == language }?.find(query)?.toImmutableList())

/** The form with the name and calories of [food], back from the search if it was open. */
internal fun MealEntryEditorUiState.filledWith(
    food: Food,
    foodName: String,
): MealEntryEditorUiState =
    copy(
        name = foodName,
        kcal = food.kcalPerServing.toString(),
        isKcalFromFood = true,
        errors = errors.copy(name = null, kcal = null),
        foodSearch = null,
    )

/** The form back from the search, with the searched text as the name and without the calories of another food. */
internal fun MealEntryEditorUiState.namedAsSearched(): MealEntryEditorUiState =
    copy(
        name = foodSearch?.query?.trim() ?: name,
        kcal = if (isKcalFromFood) "" else kcal,
        isKcalFromFood = false,
        errors = errors.copy(name = null),
        foodSearch = null,
    )

/** Recognising the food in a photo to fill the form. */
sealed interface PhotoRecognitionUiState {
    /** No photo is being recognised and nothing is shown. */
    data object Idle : PhotoRecognitionUiState

    data object Recognizing : PhotoRecognitionUiState

    /** Foods the user may pick, most likely first. */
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

    /** Picking a food instead of typing it: a suggestion, or one found in the food list. */
    sealed interface FoodPickEvent : MealEntryEditorEvent

    /** Fills the form with a suggested or found [food], shown to the user as [name] (its name in the app language). */
    data class FoodChosen(
        val food: Food,
        val name: String,
    ) : FoodPickEvent

    /** Hides the suggestions or the recognition message. */
    data object PhotoRecognitionDismissed : MealEntryEditorEvent

    /** Opens the search over the food list, whose names are in [language]. */
    data class FoodSearchOpened(
        val language: FoodNameLanguage,
    ) : FoodPickEvent

    data class FoodSearchQueryChanged(
        val text: String,
    ) : FoodPickEvent

    /** Goes back to the form as it was. */
    data object FoodSearchClosed : FoodPickEvent

    /** The food is not in the list: goes back to the form with the search text as the name. */
    data object SearchedFoodNamedByHand : FoodPickEvent

    /** Only for a stored entry: asks for confirmation before deleting. */
    data object DeleteRequested : MealEntryEditorEvent

    data object DeleteConfirmed : MealEntryEditorEvent

    data object DeleteDismissed : MealEntryEditorEvent
}
