package com.katarem.yourvitality.ui.meal.editor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.katarem.yourvitality.domain.food.FoodPhoto
import com.katarem.yourvitality.domain.food.FoodRecognition
import com.katarem.yourvitality.domain.food.FoodRecognizer
import com.katarem.yourvitality.domain.food.FoodSearch
import com.katarem.yourvitality.domain.food.FoodSearchProvider
import com.katarem.yourvitality.domain.food.pro.ProFoodModel
import com.katarem.yourvitality.domain.meal.MealEntry
import com.katarem.yourvitality.domain.meal.MealLogRepository
import com.katarem.yourvitality.ui.meal.editor.MealEntryEditorEvent.DeleteConfirmed
import com.katarem.yourvitality.ui.meal.editor.MealEntryEditorEvent.DeleteDismissed
import com.katarem.yourvitality.ui.meal.editor.MealEntryEditorEvent.DeleteEvent
import com.katarem.yourvitality.ui.meal.editor.MealEntryEditorEvent.DeleteRequested
import com.katarem.yourvitality.ui.meal.editor.MealEntryEditorEvent.FoodChosen
import com.katarem.yourvitality.ui.meal.editor.MealEntryEditorEvent.FoodPickEvent
import com.katarem.yourvitality.ui.meal.editor.MealEntryEditorEvent.FoodSearchClosed
import com.katarem.yourvitality.ui.meal.editor.MealEntryEditorEvent.FoodSearchOpened
import com.katarem.yourvitality.ui.meal.editor.MealEntryEditorEvent.FoodSearchQueryChanged
import com.katarem.yourvitality.ui.meal.editor.MealEntryEditorEvent.KcalChanged
import com.katarem.yourvitality.ui.meal.editor.MealEntryEditorEvent.MealTypeSelected
import com.katarem.yourvitality.ui.meal.editor.MealEntryEditorEvent.NameChanged
import com.katarem.yourvitality.ui.meal.editor.MealEntryEditorEvent.PhotoChosen
import com.katarem.yourvitality.ui.meal.editor.MealEntryEditorEvent.PhotoRecognitionDismissed
import com.katarem.yourvitality.ui.meal.editor.MealEntryEditorEvent.ProModelDownloadAccepted
import com.katarem.yourvitality.ui.meal.editor.MealEntryEditorEvent.ProModelDownloadDismissed
import com.katarem.yourvitality.ui.meal.editor.MealEntryEditorEvent.ProModelEvent
import com.katarem.yourvitality.ui.meal.editor.MealEntryEditorEvent.ProModelRemoved
import com.katarem.yourvitality.ui.meal.editor.MealEntryEditorEvent.RecognitionModeSelected
import com.katarem.yourvitality.ui.meal.editor.MealEntryEditorEvent.Save
import com.katarem.yourvitality.ui.meal.editor.MealEntryEditorEvent.SearchedFoodNamedByHand
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okio.IOException
import kotlin.time.Instant

/**
 * Creates or edits one meal entry. A new entry starts from its draft (date and, if known, the meal type); an
 * existing entry is read once and prefills the form. Save and a confirmed Delete finish the screen; leaving it
 * any other way discards the input. A new entry may also be filled from a photo: the recognised foods are offered as
 * suggestions. The whole food list can be searched too. Picking a food fills the name and the approximate kcal, which
 * stay editable.
 */
class MealEntryEditorViewModel(
    target: MealEntryEditorTarget,
    private val repository: MealLogRepository,
    private val foodRecognizer: FoodRecognizer,
    private val proFoodRecognizer: FoodRecognizer,
    private val proFoodModel: ProFoodModel,
    private val foodSearchProvider: FoodSearchProvider,
) : ViewModel() {
    private val mutableState = MutableStateFlow(initialState(target))
    val state: StateFlow<MealEntryEditorUiState> = mutableState.asStateFlow()

    /** The stored entry being edited, `null` for a new entry or until it has been read. */
    private var storedEntry: MealEntry? = null

    private var recognition: Job? = null

    /** The search over the food list, kept once read; `null` until the user first opens it. */
    private var foodSearch: FoodSearch? = null

    init {
        if (target is MealEntryEditorTarget.Existing) load(target.entryId)
        mutableState.update { it.copy(isProModelInstalled = proFoodModel.isInstalled()) }
    }

    fun onEvent(event: MealEntryEditorEvent) {
        when (event) {
            is NameChanged -> {
                mutableState.update { it.copy(name = event.text, errors = it.errors.copy(name = null)) }
            }

            is KcalChanged -> {
                mutableState.update {
                    it.copy(
                        kcal = event.text,
                        isKcalFromFood = false,
                        errors = it.errors.copy(kcal = null),
                    )
                }
            }

            is MealTypeSelected -> {
                mutableState.update {
                    it.copy(mealType = event.mealType, errors = it.errors.copy(mealTypeMissing = false))
                }
            }

            Save -> {
                save()
            }

            is DeleteEvent -> {
                onDeleteEvent(event)
            }

            is PhotoChosen -> {
                recognize(event.photo)
            }

            MealEntryEditorEvent.CameraUnavailable -> {
                showRecognition(PhotoRecognitionUiState.CameraUnavailable)
            }

            is FoodPickEvent -> {
                onFoodPickEvent(event)
            }

            PhotoRecognitionDismissed -> {
                showRecognition(PhotoRecognitionUiState.Idle)
            }

            is ProModelEvent -> {
                onProModelEvent(event)
            }
        }
    }

    /**
     * Recognition mode and the Pro model; basic mode always applies, Pro asks for the model first if it is missing.
     * A failed download is surfaced to the user by the consent dialog; the app has no logger to report it to.
     */
    @Suppress("SwallowedException")
    private fun onProModelEvent(event: ProModelEvent) {
        when (event) {
            is RecognitionModeSelected -> {
                when {
                    event.mode == FoodRecognitionMode.BASIC -> {
                        mutableState.update { it.copy(recognitionMode = FoodRecognitionMode.BASIC) }
                    }

                    state.value.isProModelInstalled -> {
                        mutableState.update { it.copy(recognitionMode = FoodRecognitionMode.PRO) }
                    }

                    else -> {
                        mutableState.update { it.copy(proModelConsent = ProModelConsentUiState.Asking) }
                    }
                }
            }

            ProModelDownloadAccepted -> {
                mutableState.update {
                    it.copy(proModelConsent = ProModelConsentUiState.Downloading(downloadedBytes = 0L))
                }
                viewModelScope.launch {
                    try {
                        proFoodModel.download { downloadedBytes ->
                            mutableState.update {
                                it.copy(proModelConsent = ProModelConsentUiState.Downloading(downloadedBytes))
                            }
                        }
                        mutableState.update {
                            it.copy(
                                isProModelInstalled = true,
                                recognitionMode = FoodRecognitionMode.PRO,
                                proModelConsent = ProModelConsentUiState.Hidden,
                            )
                        }
                    } catch (error: IOException) {
                        // The form keeps working in basic mode; the dialog offers the download again.
                        mutableState.update { it.copy(proModelConsent = ProModelConsentUiState.Failed) }
                    }
                }
            }

            ProModelDownloadDismissed -> {
                mutableState.update { it.copy(proModelConsent = ProModelConsentUiState.Hidden) }
            }

            ProModelRemoved -> {
                viewModelScope.launch {
                    proFoodModel.delete()
                    mutableState.update {
                        it.copy(isProModelInstalled = false, recognitionMode = FoodRecognitionMode.BASIC)
                    }
                }
            }
        }
    }

    private fun onDeleteEvent(event: DeleteEvent) {
        when (event) {
            DeleteRequested -> {
                mutableState.update {
                    it.copy(isDeleteConfirmationVisible = !it.isNew && it.canWrite && storedEntry != null)
                }
            }

            DeleteConfirmed -> {
                confirmDelete()
            }

            DeleteDismissed -> {
                mutableState.update { it.copy(isDeleteConfirmationVisible = false) }
            }
        }
    }

    private fun recognize(photo: FoodPhoto) {
        if (!state.value.isNew) return
        val mode = state.value.recognitionMode
        val recognizer = if (mode == FoodRecognitionMode.PRO) proFoodRecognizer else foodRecognizer
        showRecognition(PhotoRecognitionUiState.Recognizing)
        recognition =
            viewModelScope.launch {
                val recognized =
                    when (val result = recognizer.recognize(photo)) {
                        is FoodRecognition.Recognized -> {
                            PhotoRecognitionUiState.Suggestions(
                                suggestions = result.suggestions.toImmutableList(),
                                showsMatch = mode == FoodRecognitionMode.BASIC,
                            )
                        }

                        FoodRecognition.NothingRecognized -> {
                            PhotoRecognitionUiState.NothingRecognized
                        }

                        FoodRecognition.Failed -> {
                            PhotoRecognitionUiState.Failed
                        }
                    }
                mutableState.update { it.copy(photoRecognition = recognized) }
            }
    }

    private fun onFoodPickEvent(event: FoodPickEvent) {
        when (event) {
            is FoodChosen -> {
                showRecognition(PhotoRecognitionUiState.Idle)
                mutableState.update { it.filledWith(event.food, event.name) }
            }

            is FoodSearchOpened -> {
                if (state.value.isNew) {
                    val language = event.language
                    mutableState.update { it.copy(foodSearch = FoodSearchUiState(language).withResultsOf(foodSearch)) }
                    if (foodSearch?.language != language) {
                        viewModelScope.launch {
                            foodSearch = foodSearchProvider.search(language)
                            // The user may have typed, or closed the search, while the list was being read.
                            mutableState.update { it.copy(foodSearch = it.foodSearch?.withResultsOf(foodSearch)) }
                        }
                    }
                }
            }

            is FoodSearchQueryChanged -> {
                mutableState.update {
                    it.copy(
                        foodSearch = it.foodSearch?.copy(query = event.text)?.withResultsOf(foodSearch),
                    )
                }
            }

            FoodSearchClosed -> {
                mutableState.update { it.copy(foodSearch = null) }
            }

            SearchedFoodNamedByHand -> {
                showRecognition(PhotoRecognitionUiState.Idle)
                mutableState.update { it.namedAsSearched() }
            }
        }
    }

    /** Shows [recognition] instead of the photo being recognised, if any, whose result is then dropped. */
    private fun showRecognition(recognition: PhotoRecognitionUiState) {
        this.recognition?.cancel()
        this.recognition = null
        mutableState.update { it.copy(photoRecognition = recognition) }
    }

    // A read failure is surfaced to the user through storageError; the app has no logger to report it to.
    @Suppress("SwallowedException")
    private fun load(entryId: Long) {
        viewModelScope.launch {
            try {
                val entry = repository.entry(entryId)
                if (entry == null) {
                    mutableState.update { it.copy(isLoading = false, notFound = true) }
                } else {
                    storedEntry = entry
                    mutableState.update { it.withDraft(entry.toDraft()).copy(date = entry.date, isLoading = false) }
                }
            } catch (error: IOException) {
                // Stays loading: an entry that was never read can be neither saved nor deleted.
                mutableState.update { it.copy(storageError = true) }
            }
        }
    }

    private fun save() {
        val current = state.value
        val date = current.date
        if (!current.canWrite || date == null) return
        when (val validation = MealEntryFormValidator.validate(current.name, current.kcal, current.mealType)) {
            is MealEntryValidation.Invalid -> {
                mutableState.update { it.copy(errors = validation.errors) }
            }

            is MealEntryValidation.Valid -> {
                val stored = storedEntry
                if (stored == null) {
                    persist {
                        repository.add(
                            MealEntry(
                                id = MealEntry.NEW_ENTRY_ID,
                                date = date,
                                mealType = validation.mealType,
                                name = validation.name,
                                kcal = validation.kcal,
                                // Stamped by the repository when the entry is inserted.
                                loggedAt = Instant.DISTANT_PAST,
                            ),
                        )
                        true
                    }
                } else {
                    persist {
                        repository.update(
                            stored.copy(name = validation.name, kcal = validation.kcal, mealType = validation.mealType),
                        )
                    }
                }
            }
        }
    }

    // [write] returns false when the entry no longer exists. A write failure is surfaced to the user through
    // storageError; the app has no logger to report it to.
    @Suppress("SwallowedException")
    private fun persist(write: suspend () -> Boolean) {
        mutableState.update { it.copy(errors = MealEntryFormErrors(), isSaving = true, storageError = false) }
        viewModelScope.launch {
            try {
                // An entry deleted meanwhile is not found, as when opening an unknown entry: the screen leaves.
                val written = write()
                mutableState.update { it.copy(isSaving = false, isSaved = written, notFound = !written) }
            } catch (error: IOException) {
                // Keeps the user's input so nothing typed is lost.
                mutableState.update { it.copy(isSaving = false, storageError = true) }
            }
        }
    }

    // A delete failure is surfaced to the user through storageError; the app has no logger to report it to.
    @Suppress("SwallowedException")
    private fun confirmDelete() {
        val current = state.value
        mutableState.update { it.copy(isDeleteConfirmationVisible = false) }
        val entry = storedEntry
        if (entry == null || !current.canWrite) return
        mutableState.update { it.copy(isSaving = true, storageError = false) }
        viewModelScope.launch {
            try {
                val deleted = repository.delete(entry.id)
                mutableState.update { it.copy(isSaving = false, isDeleted = deleted, notFound = !deleted) }
            } catch (error: IOException) {
                mutableState.update { it.copy(isSaving = false, storageError = true) }
            }
        }
    }

    private companion object {
        fun initialState(target: MealEntryEditorTarget): MealEntryEditorUiState =
            when (target) {
                is MealEntryEditorTarget.New -> {
                    MealEntryEditorUiState(isNew = true, date = target.date).withDraft(target.draft)
                }

                is MealEntryEditorTarget.Existing -> {
                    MealEntryEditorUiState(isNew = false, isLoading = true)
                }
            }

        fun MealEntryEditorUiState.withDraft(draft: MealEntryDraft): MealEntryEditorUiState =
            copy(name = draft.name, kcal = draft.kcal?.toString().orEmpty(), mealType = draft.mealType)
    }
}
