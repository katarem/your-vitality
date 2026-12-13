package com.katarem.yourvitality.ui.meal.editor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.katarem.yourvitality.domain.meal.MealEntry
import com.katarem.yourvitality.domain.meal.MealLogRepository
import com.katarem.yourvitality.ui.meal.editor.MealEntryEditorEvent.DeleteConfirmed
import com.katarem.yourvitality.ui.meal.editor.MealEntryEditorEvent.DeleteDismissed
import com.katarem.yourvitality.ui.meal.editor.MealEntryEditorEvent.DeleteRequested
import com.katarem.yourvitality.ui.meal.editor.MealEntryEditorEvent.KcalChanged
import com.katarem.yourvitality.ui.meal.editor.MealEntryEditorEvent.MealTypeSelected
import com.katarem.yourvitality.ui.meal.editor.MealEntryEditorEvent.NameChanged
import com.katarem.yourvitality.ui.meal.editor.MealEntryEditorEvent.Save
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
 * any other way discards the input.
 */
class MealEntryEditorViewModel(
    target: MealEntryEditorTarget,
    private val repository: MealLogRepository,
) : ViewModel() {
    private val mutableState = MutableStateFlow(initialState(target))
    val state: StateFlow<MealEntryEditorUiState> = mutableState.asStateFlow()

    /** The stored entry being edited, `null` for a new entry or until it has been read. */
    private var storedEntry: MealEntry? = null

    init {
        if (target is MealEntryEditorTarget.Existing) load(target.entryId)
    }

    fun onEvent(event: MealEntryEditorEvent) {
        when (event) {
            is NameChanged -> {
                mutableState.update { it.copy(name = event.text, errors = it.errors.copy(name = null)) }
            }

            is KcalChanged -> {
                mutableState.update { it.copy(kcal = event.text, errors = it.errors.copy(kcal = null)) }
            }

            is MealTypeSelected -> {
                mutableState.update {
                    it.copy(mealType = event.mealType, errors = it.errors.copy(mealTypeMissing = false))
                }
            }

            Save -> {
                save()
            }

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
