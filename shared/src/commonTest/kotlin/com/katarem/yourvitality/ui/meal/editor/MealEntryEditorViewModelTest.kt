package com.katarem.yourvitality.ui.meal.editor

import com.katarem.yourvitality.domain.food.FakeFoodRecognizer
import com.katarem.yourvitality.domain.food.FakeFoodSearchProvider
import com.katarem.yourvitality.domain.food.FoodNameLanguage
import com.katarem.yourvitality.domain.food.FoodPhoto
import com.katarem.yourvitality.domain.food.FoodRecognition
import com.katarem.yourvitality.domain.food.FoodSuggestion
import com.katarem.yourvitality.domain.food.blackCoffee
import com.katarem.yourvitality.domain.food.blackRiceDish
import com.katarem.yourvitality.domain.food.milkCoffee
import com.katarem.yourvitality.domain.food.paellaDish
import com.katarem.yourvitality.domain.food.pro.FakeProFoodModel
import com.katarem.yourvitality.domain.food.pro.ProFoodModelDownloadException
import com.katarem.yourvitality.domain.meal.MealEntry
import com.katarem.yourvitality.domain.meal.MealType
import com.katarem.yourvitality.ui.meal.FakeMealLogRepository
import com.katarem.yourvitality.ui.meal.editor.MealEntryEditorEvent.DeleteConfirmed
import com.katarem.yourvitality.ui.meal.editor.MealEntryEditorEvent.DeleteDismissed
import com.katarem.yourvitality.ui.meal.editor.MealEntryEditorEvent.DeleteRequested
import com.katarem.yourvitality.ui.meal.editor.MealEntryEditorEvent.KcalChanged
import com.katarem.yourvitality.ui.meal.editor.MealEntryEditorEvent.MealTypeSelected
import com.katarem.yourvitality.ui.meal.editor.MealEntryEditorEvent.NameChanged
import com.katarem.yourvitality.ui.meal.editor.MealEntryEditorEvent.Save
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class MealEntryEditorViewModelTest {
    private val monday = LocalDate(2027, 1, 4)
    private val paella =
        MealEntry(
            id = 1,
            date = monday,
            mealType = MealType.LUNCH,
            name = "Paella",
            kcal = 650,
            loggedAt = Instant.parse("2027-01-04T12:00:00Z"),
        )
    private val photo = FoodPhoto(uri = "content://photos/1", isTemporary = false)

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun newEntryStartsEmptyWithThePresetDateAndMealType() =
        runTest {
            val viewModel = newEntryViewModel(FakeMealLogRepository(), mealType = MealType.LUNCH)
            advanceUntilIdle()

            assertEquals(
                MealEntryEditorUiState(isNew = true, date = monday, mealType = MealType.LUNCH),
                viewModel.state.value,
            )
        }

    @Test
    fun newEntryWithoutPresetMealTypeRequiresOne() =
        runTest {
            val repository = FakeMealLogRepository()
            val viewModel = newEntryViewModel(repository, mealType = null)
            viewModel.fill(name = "Paella", kcal = "650")

            viewModel.onEvent(Save)
            advanceUntilIdle()

            assertTrue(viewModel.state.value.errors.mealTypeMissing)
            assertEquals(emptyList(), repository.savedEntries)

            viewModel.onEvent(MealTypeSelected(MealType.DINNER))
            assertFalse(viewModel.state.value.errors.mealTypeMissing)
            viewModel.onEvent(Save)
            advanceUntilIdle()
            assertEquals(MealType.DINNER, repository.savedEntries.single().mealType)
        }

    @Test
    fun draftPrefillsTheForm() =
        runTest {
            val target =
                MealEntryEditorTarget.New(
                    monday,
                    MealEntryDraft(name = "Paella", kcal = 650, mealType = MealType.LUNCH),
                )
            val viewModel =
                MealEntryEditorViewModel(
                    target = target,
                    repository = FakeMealLogRepository(),
                    foodRecognizer = FakeFoodRecognizer(),
                    proFoodRecognizer = FakeFoodRecognizer(),
                    proFoodModel = FakeProFoodModel(),
                    foodSearchProvider = FakeFoodSearchProvider(),
                )

            val state = viewModel.state.value
            assertEquals(Triple("Paella", "650", MealType.LUNCH), Triple(state.name, state.kcal, state.mealType))
        }

    @Test
    fun invalidInputSavesNothingAndShowsFieldErrors() =
        runTest {
            val repository = FakeMealLogRepository()
            val viewModel = newEntryViewModel(repository)
            viewModel.fill(name = "   ", kcal = "12.5")

            viewModel.onEvent(Save)
            advanceUntilIdle()

            assertEquals(0, repository.savedEntries.size)
            assertEquals(
                MealEntryFormErrors(name = MealFieldError.REQUIRED, kcal = MealFieldError.INVALID_WHOLE_NUMBER),
                viewModel.state.value.errors,
            )
            assertFalse(viewModel.state.value.isSaved)

            // Typing in a field clears its error only.
            viewModel.onEvent(KcalChanged("650"))
            assertEquals(MealEntryFormErrors(name = MealFieldError.REQUIRED), viewModel.state.value.errors)
        }

    @Test
    fun validInputIsSavedOnceTrimmedForTheDayAndFinishes() =
        runTest {
            val repository = FakeMealLogRepository()
            val viewModel = newEntryViewModel(repository, mealType = MealType.LUNCH)
            viewModel.fill(name = "  Paella  ", kcal = "650")

            viewModel.onEvent(Save)
            advanceUntilIdle()

            val saved = repository.savedEntries.single()
            assertEquals(
                listOf(MealEntry.NEW_ENTRY_ID, monday, MealType.LUNCH, "Paella", 650),
                listOf(saved.id, saved.date, saved.mealType, saved.name, saved.kcal),
            )
            assertTrue(viewModel.state.value.isSaved)
            assertFalse(viewModel.state.value.isSaving)
        }

    @Test
    fun existingEntryPrefillsTheFormAndSavesTheChangeKeepingIdDateAndLoggingInstant() =
        runTest {
            val repository = FakeMealLogRepository(listOf(paella))
            val viewModel = existingEntryViewModel(repository)
            assertTrue(viewModel.state.value.isLoading)
            advanceUntilIdle()

            assertEquals(
                MealEntryEditorUiState(
                    isNew = false,
                    date = monday,
                    name = "Paella",
                    kcal = "650",
                    mealType = MealType.LUNCH,
                ),
                viewModel.state.value,
            )

            viewModel.onEvent(KcalChanged("700"))
            viewModel.onEvent(Save)
            advanceUntilIdle()

            assertEquals(listOf(paella.copy(kcal = 700)), repository.savedEntries)
            assertTrue(viewModel.state.value.isSaved)
        }

    @Test
    fun deleteAsksForConfirmationAndCancelKeepsTheEntry() =
        runTest {
            val repository = FakeMealLogRepository(listOf(paella))
            val viewModel = existingEntryViewModel(repository)
            advanceUntilIdle()

            viewModel.onEvent(DeleteRequested)
            assertTrue(viewModel.state.value.isDeleteConfirmationVisible)
            viewModel.onEvent(DeleteDismissed)
            advanceUntilIdle()

            assertFalse(viewModel.state.value.isDeleteConfirmationVisible)
            assertEquals(0, repository.deletedIds.size)
            assertFalse(viewModel.state.value.isDeleted)
        }

    @Test
    fun confirmedDeleteRemovesTheEntryOnceAndFinishes() =
        runTest {
            val repository = FakeMealLogRepository(listOf(paella))
            val viewModel = existingEntryViewModel(repository)
            advanceUntilIdle()

            viewModel.onEvent(DeleteRequested)
            viewModel.onEvent(DeleteConfirmed)
            advanceUntilIdle()

            assertEquals(listOf(paella.id), repository.deletedIds)
            assertTrue(viewModel.state.value.isDeleted)
            assertFalse(viewModel.state.value.isDeleteConfirmationVisible)
        }

    @Test
    fun newEntryCannotBeDeleted() =
        runTest {
            val repository = FakeMealLogRepository()
            val viewModel = newEntryViewModel(repository)

            viewModel.onEvent(DeleteRequested)
            viewModel.onEvent(DeleteConfirmed)
            advanceUntilIdle()

            assertFalse(viewModel.state.value.isDeleteConfirmationVisible)
            assertEquals(0, repository.deletedIds.size)
        }

    @Test
    fun unknownEntryIsNotFound() =
        runTest {
            val viewModel = existingEntryViewModel(FakeMealLogRepository(), entryId = 42)
            advanceUntilIdle()

            assertTrue(viewModel.state.value.notFound)
            assertTrue(viewModel.state.value.isFinished)
        }

    @Test
    fun savingAnEntryDeletedMeanwhileIsNotFound() =
        runTest {
            val repository = FakeMealLogRepository(listOf(paella))
            val viewModel = existingEntryViewModel(repository)
            advanceUntilIdle()
            repository.stored.value = emptyList()

            viewModel.onEvent(KcalChanged("700"))
            viewModel.onEvent(Save)
            advanceUntilIdle()

            val state = viewModel.state.value
            assertTrue(state.notFound)
            assertTrue(state.isFinished)
            assertFalse(state.isSaved)
            assertFalse(state.storageError)
            assertEquals(emptyList(), repository.stored.value)
        }

    @Test
    fun readFailureShowsStorageErrorAndBlocksSaving() =
        runTest {
            val repository = FakeMealLogRepository(listOf(paella)).apply { failOnRead = true }
            val viewModel = existingEntryViewModel(repository)
            advanceUntilIdle()

            assertTrue(viewModel.state.value.storageError)
            assertTrue(viewModel.state.value.isLoading)
            assertNull(viewModel.state.value.date)
            viewModel.onEvent(Save)
            advanceUntilIdle()
            assertEquals(0, repository.savedEntries.size)
        }

    @Test
    fun saveFailureShowsStorageErrorAndKeepsTheInput() =
        runTest {
            val repository = FakeMealLogRepository().apply { failOnSave = true }
            val viewModel = newEntryViewModel(repository, mealType = MealType.LUNCH)
            viewModel.fill(name = "Paella", kcal = "650")

            viewModel.onEvent(Save)
            advanceUntilIdle()

            val state = viewModel.state.value
            assertTrue(state.storageError)
            assertFalse(state.isSaved)
            assertFalse(state.isSaving)
            assertEquals("Paella" to "650", state.name to state.kcal)
        }

    @Test
    fun deleteFailureShowsStorageError() =
        runTest {
            val repository = FakeMealLogRepository(listOf(paella)).apply { failOnDelete = true }
            val viewModel = existingEntryViewModel(repository)
            advanceUntilIdle()

            viewModel.onEvent(DeleteRequested)
            viewModel.onEvent(DeleteConfirmed)
            advanceUntilIdle()

            assertTrue(viewModel.state.value.storageError)
            assertFalse(viewModel.state.value.isDeleted)
        }

    @Test
    fun choosingAPhotoShowsTheRecognisedDishes() =
        runTest {
            val suggestions = listOf(FoodSuggestion(paellaDish, 0.62f), FoodSuggestion(blackRiceDish, 0.21f))
            val recognizer = FakeFoodRecognizer(FoodRecognition.Recognized(suggestions))
            recognizer.answer = CompletableDeferred()
            val viewModel = newEntryViewModel(FakeMealLogRepository(), foodRecognizer = recognizer)

            viewModel.onEvent(MealEntryEditorEvent.PhotoChosen(photo))
            advanceUntilIdle()
            assertEquals(PhotoRecognitionUiState.Recognizing, viewModel.state.value.photoRecognition)

            recognizer.answer?.complete(FoodRecognition.Recognized(suggestions))
            advanceUntilIdle()
            assertEquals(
                PhotoRecognitionUiState.Suggestions(persistentListOf(*suggestions.toTypedArray())),
                viewModel.state.value.photoRecognition,
            )
            assertEquals(listOf(photo), recognizer.recognizedPhotos)
        }

    @Test
    fun choosingASuggestionFillsNameAndKcalAndKeepsTheMealType() =
        runTest {
            val repository = FakeMealLogRepository()
            val suggestion = FoodSuggestion(blackRiceDish, 0.4f)
            val recognizer = FakeFoodRecognizer(FoodRecognition.Recognized(listOf(suggestion)))
            val viewModel = newEntryViewModel(repository, mealType = MealType.DINNER, foodRecognizer = recognizer)
            viewModel.onEvent(Save)
            viewModel.onEvent(MealEntryEditorEvent.PhotoChosen(photo))
            advanceUntilIdle()

            viewModel.onEvent(MealEntryEditorEvent.FoodChosen(blackRiceDish, name = "Arroz negro"))

            val state = viewModel.state.value
            assertEquals(Triple("Arroz negro", "500", MealType.DINNER), Triple(state.name, state.kcal, state.mealType))
            assertEquals(MealEntryFormErrors(), state.errors)
            assertEquals(PhotoRecognitionUiState.Idle, state.photoRecognition)
            viewModel.onEvent(Save)
            advanceUntilIdle()
            assertEquals(listOf("Arroz negro" to 500), repository.savedEntries.map { it.name to it.kcal })
        }

    @Test
    fun aPhotoWithoutFoodLeavesTheFormAsItWas() =
        runTest {
            val viewModel =
                newEntryViewModel(
                    FakeMealLogRepository(),
                    foodRecognizer = FakeFoodRecognizer(FoodRecognition.NothingRecognized),
                )
            viewModel.fill(name = "Soup", kcal = "200")

            viewModel.onEvent(MealEntryEditorEvent.PhotoChosen(photo))
            advanceUntilIdle()

            val state = viewModel.state.value
            assertEquals(PhotoRecognitionUiState.NothingRecognized, state.photoRecognition)
            assertEquals("Soup" to "200", state.name to state.kcal)
            viewModel.onEvent(MealEntryEditorEvent.PhotoRecognitionDismissed)
            assertEquals(PhotoRecognitionUiState.Idle, viewModel.state.value.photoRecognition)
        }

    @Test
    fun aFailedRecognitionLeavesTheFormAsItWas() =
        runTest {
            val viewModel =
                newEntryViewModel(FakeMealLogRepository(), foodRecognizer = FakeFoodRecognizer(FoodRecognition.Failed))
            viewModel.fill(name = "Soup", kcal = "200")

            viewModel.onEvent(MealEntryEditorEvent.PhotoChosen(photo))
            advanceUntilIdle()

            val state = viewModel.state.value
            assertEquals(PhotoRecognitionUiState.Failed, state.photoRecognition)
            assertEquals("Soup" to "200", state.name to state.kcal)
        }

    @Test
    fun cameraUnavailableIsShownAndDropsThePhotoBeingRecognised() =
        runTest {
            val recognizer = FakeFoodRecognizer(FoodRecognition.Recognized(listOf(FoodSuggestion(paellaDish, 0.5f))))
            recognizer.answer = CompletableDeferred()
            val viewModel = newEntryViewModel(FakeMealLogRepository(), foodRecognizer = recognizer)
            viewModel.onEvent(MealEntryEditorEvent.PhotoChosen(photo))
            advanceUntilIdle()

            viewModel.onEvent(MealEntryEditorEvent.CameraUnavailable)
            recognizer.answer?.complete(FoodRecognition.Recognized(listOf(FoodSuggestion(paellaDish, 0.5f))))
            advanceUntilIdle()

            assertEquals(PhotoRecognitionUiState.CameraUnavailable, viewModel.state.value.photoRecognition)
        }

    @Test
    fun anExistingEntryIsNotRecognisedFromAPhoto() =
        runTest {
            val recognizer = FakeFoodRecognizer(FoodRecognition.Recognized(listOf(FoodSuggestion(paellaDish, 0.5f))))
            val viewModel = existingEntryViewModel(FakeMealLogRepository(listOf(paella)), foodRecognizer = recognizer)
            advanceUntilIdle()

            viewModel.onEvent(MealEntryEditorEvent.PhotoChosen(photo))
            advanceUntilIdle()

            assertEquals(PhotoRecognitionUiState.Idle, viewModel.state.value.photoRecognition)
            assertEquals(emptyList(), recognizer.recognizedPhotos)
        }

    @Test
    fun searchShowsTheWholeListAndThenTheMatches() =
        runTest {
            val provider = FakeFoodSearchProvider(listOf(paellaDish, milkCoffee, blackCoffee))
            provider.gate = CompletableDeferred()
            val viewModel = newEntryViewModel(FakeMealLogRepository(), foodSearchProvider = provider)

            viewModel.onEvent(MealEntryEditorEvent.FoodSearchOpened(FoodNameLanguage.SPANISH))
            advanceUntilIdle()
            assertEquals(FoodSearchUiState(FoodNameLanguage.SPANISH), viewModel.state.value.foodSearch)

            provider.gate?.complete(Unit)
            advanceUntilIdle()
            assertEquals(listOf(milkCoffee, blackCoffee, paellaDish), viewModel.searchResults())

            viewModel.onEvent(MealEntryEditorEvent.FoodSearchQueryChanged("CAFE"))
            assertEquals(
                "CAFE",
                viewModel.state.value.foodSearch
                    ?.query,
            )
            assertEquals(listOf(milkCoffee, blackCoffee), viewModel.searchResults())
        }

    @Test
    fun textTypedWhileTheListIsBeingReadIsSearchedOnceRead() =
        runTest {
            val provider = FakeFoodSearchProvider(listOf(paellaDish, milkCoffee))
            provider.gate = CompletableDeferred()
            val viewModel = newEntryViewModel(FakeMealLogRepository(), foodSearchProvider = provider)
            viewModel.onEvent(MealEntryEditorEvent.FoodSearchOpened(FoodNameLanguage.SPANISH))
            viewModel.onEvent(MealEntryEditorEvent.FoodSearchQueryChanged("leche"))

            provider.gate?.complete(Unit)
            advanceUntilIdle()

            assertEquals(listOf(milkCoffee), viewModel.searchResults())
        }

    @Test
    fun choosingAFoundFoodFillsNameAndKcalKeepsTheMealTypeAndDropsThePhoto() =
        runTest {
            val wrongSuggestions = FoodRecognition.Recognized(listOf(FoodSuggestion(paellaDish, 0.5f)))
            val recognizer = FakeFoodRecognizer(wrongSuggestions).apply { answer = CompletableDeferred() }
            val viewModel =
                newEntryViewModel(FakeMealLogRepository(), mealType = MealType.DINNER, foodRecognizer = recognizer)
            viewModel.onEvent(MealEntryEditorEvent.PhotoChosen(photo))
            viewModel.onEvent(MealEntryEditorEvent.FoodSearchOpened(FoodNameLanguage.SPANISH))
            advanceUntilIdle()

            viewModel.onEvent(MealEntryEditorEvent.FoodChosen(milkCoffee, name = "Café con leche"))
            recognizer.answer?.complete(wrongSuggestions)
            advanceUntilIdle()

            assertEquals(
                MealEntryEditorUiState(
                    isNew = true,
                    date = monday,
                    name = "Café con leche",
                    kcal = "110",
                    mealType = MealType.DINNER,
                    isKcalFromFood = true,
                ),
                viewModel.state.value,
            )
        }

    @Test
    fun aFoodThatIsNotInTheListIsNamedByHandWithTheTypedText() =
        runTest {
            val viewModel = newEntryViewModel(FakeMealLogRepository())
            viewModel.onEvent(KcalChanged("320"))
            viewModel.onEvent(MealEntryEditorEvent.FoodSearchOpened(FoodNameLanguage.SPANISH))
            advanceUntilIdle()
            viewModel.onEvent(MealEntryEditorEvent.FoodSearchQueryChanged(" Guiso de Lola "))
            assertEquals(emptyList(), viewModel.searchResults())

            viewModel.onEvent(MealEntryEditorEvent.SearchedFoodNamedByHand)

            val state = viewModel.state.value
            assertNull(state.foodSearch)
            assertEquals("Guiso de Lola" to "320", state.name to state.kcal)
        }

    @Test
    fun namingAFoodByHandDropsTheKcalOfTheFoodPickedBefore() =
        runTest {
            val viewModel = newEntryViewModel(FakeMealLogRepository())
            viewModel.onEvent(MealEntryEditorEvent.FoodChosen(paellaDish, name = "Paella"))
            viewModel.onEvent(MealEntryEditorEvent.FoodSearchOpened(FoodNameLanguage.SPANISH))
            viewModel.onEvent(MealEntryEditorEvent.FoodSearchQueryChanged("Guiso de Lola"))

            viewModel.onEvent(MealEntryEditorEvent.SearchedFoodNamedByHand)

            assertEquals("Guiso de Lola" to "", viewModel.state.value.let { it.name to it.kcal })
        }

    @Test
    fun closingTheSearchLeavesTheFormAndTheSuggestionsAsTheyWere() =
        runTest {
            val recognizer = FakeFoodRecognizer(FoodRecognition.Recognized(listOf(FoodSuggestion(paellaDish, 0.5f))))
            val viewModel = newEntryViewModel(FakeMealLogRepository(), foodRecognizer = recognizer)
            viewModel.fill(name = "Soup", kcal = "200")
            viewModel.onEvent(MealEntryEditorEvent.PhotoChosen(photo))
            advanceUntilIdle()
            val before = viewModel.state.value

            viewModel.onEvent(MealEntryEditorEvent.FoodSearchOpened(FoodNameLanguage.SPANISH))
            advanceUntilIdle()
            viewModel.onEvent(MealEntryEditorEvent.FoodSearchQueryChanged("cafe"))
            viewModel.onEvent(MealEntryEditorEvent.FoodSearchClosed)

            assertEquals(before, viewModel.state.value)
        }

    @Test
    fun anExistingEntryHasNoSearch() =
        runTest {
            val viewModel = existingEntryViewModel(FakeMealLogRepository(listOf(paella)))
            advanceUntilIdle()

            viewModel.onEvent(MealEntryEditorEvent.FoodSearchOpened(FoodNameLanguage.SPANISH))
            advanceUntilIdle()

            assertNull(viewModel.state.value.foodSearch)
        }

    @Test
    fun proModeAsksBeforeDownloadingAndDownloadsOnlyWhenAccepted() =
        runTest {
            val model = FakeProFoodModel()
            val viewModel = newEntryViewModel(FakeMealLogRepository(), proFoodModel = model)

            viewModel.onEvent(MealEntryEditorEvent.RecognitionModeSelected(FoodRecognitionMode.PRO))
            advanceUntilIdle()

            assertEquals(ProModelConsentUiState.Asking, viewModel.state.value.proModelConsent)
            assertEquals(FoodRecognitionMode.BASIC, viewModel.state.value.recognitionMode)
            assertEquals(0, model.downloads)

            viewModel.onEvent(MealEntryEditorEvent.ProModelDownloadAccepted)
            advanceUntilIdle()

            val state = viewModel.state.value
            assertEquals(1, model.downloads)
            assertEquals(ProModelConsentUiState.Hidden, state.proModelConsent)
            assertEquals(FoodRecognitionMode.PRO, state.recognitionMode)
            assertTrue(state.isProModelInstalled)
        }

    @Test
    fun refusingTheConsentDownloadsNothingAndStaysInBasicMode() =
        runTest {
            val model = FakeProFoodModel()
            val viewModel = newEntryViewModel(FakeMealLogRepository(), proFoodModel = model)
            viewModel.onEvent(MealEntryEditorEvent.RecognitionModeSelected(FoodRecognitionMode.PRO))

            viewModel.onEvent(MealEntryEditorEvent.ProModelDownloadDismissed)
            advanceUntilIdle()

            assertEquals(0, model.downloads)
            assertEquals(ProModelConsentUiState.Hidden, viewModel.state.value.proModelConsent)
            assertEquals(FoodRecognitionMode.BASIC, viewModel.state.value.recognitionMode)
            assertFalse(viewModel.state.value.isProModelInstalled)
        }

    @Test
    fun aFailedDownloadStaysInBasicModeAndCanBeRetried() =
        runTest {
            val model = FakeProFoodModel().apply { downloadFailure = ProFoodModelDownloadException("offline") }
            val viewModel = newEntryViewModel(FakeMealLogRepository(), proFoodModel = model)
            viewModel.onEvent(MealEntryEditorEvent.RecognitionModeSelected(FoodRecognitionMode.PRO))

            viewModel.onEvent(MealEntryEditorEvent.ProModelDownloadAccepted)
            advanceUntilIdle()

            assertEquals(ProModelConsentUiState.Failed, viewModel.state.value.proModelConsent)
            assertEquals(FoodRecognitionMode.BASIC, viewModel.state.value.recognitionMode)
            assertFalse(viewModel.state.value.isProModelInstalled)

            model.downloadFailure = null
            viewModel.onEvent(MealEntryEditorEvent.ProModelDownloadAccepted)
            advanceUntilIdle()

            assertEquals(FoodRecognitionMode.PRO, viewModel.state.value.recognitionMode)
            assertEquals(ProModelConsentUiState.Hidden, viewModel.state.value.proModelConsent)
        }

    @Test
    fun aModelAlreadyOnTheDeviceSwitchesToProWithoutAsking() =
        runTest {
            val model = FakeProFoodModel(installed = true)
            val viewModel = newEntryViewModel(FakeMealLogRepository(), proFoodModel = model)

            viewModel.onEvent(MealEntryEditorEvent.RecognitionModeSelected(FoodRecognitionMode.PRO))
            advanceUntilIdle()

            assertEquals(ProModelConsentUiState.Hidden, viewModel.state.value.proModelConsent)
            assertEquals(FoodRecognitionMode.PRO, viewModel.state.value.recognitionMode)
            assertEquals(0, model.downloads)
        }

    @Test
    fun removingTheProModelDeletesItAndReturnsToBasicMode() =
        runTest {
            val model = FakeProFoodModel(installed = true)
            val viewModel = newEntryViewModel(FakeMealLogRepository(), proFoodModel = model)
            viewModel.onEvent(MealEntryEditorEvent.RecognitionModeSelected(FoodRecognitionMode.PRO))

            viewModel.onEvent(MealEntryEditorEvent.ProModelRemoved)
            advanceUntilIdle()

            assertEquals(1, model.deletes)
            assertFalse(model.isInstalled())
            assertEquals(FoodRecognitionMode.BASIC, viewModel.state.value.recognitionMode)
            assertFalse(viewModel.state.value.isProModelInstalled)
        }

    @Test
    fun proModeRecognisesWithTheProRecognizerAndDoesNotShowMatchPercentages() =
        runTest {
            val proRecognizer =
                FakeFoodRecognizer(FoodRecognition.Recognized(listOf(FoodSuggestion(milkCoffee, confidence = 1f))))
            val basicRecognizer = FakeFoodRecognizer()
            val viewModel =
                newEntryViewModel(
                    FakeMealLogRepository(),
                    foodRecognizer = basicRecognizer,
                    proFoodRecognizer = proRecognizer,
                    proFoodModel = FakeProFoodModel(installed = true),
                )
            viewModel.onEvent(MealEntryEditorEvent.RecognitionModeSelected(FoodRecognitionMode.PRO))

            viewModel.onEvent(MealEntryEditorEvent.PhotoChosen(photo))
            advanceUntilIdle()

            assertEquals(listOf(photo), proRecognizer.recognizedPhotos)
            assertTrue(basicRecognizer.recognizedPhotos.isEmpty())
            val recognition = viewModel.state.value.photoRecognition as PhotoRecognitionUiState.Suggestions
            assertEquals(listOf(milkCoffee), recognition.suggestions.map { it.food })
            assertFalse(recognition.showsMatch)
        }

    private fun MealEntryEditorViewModel.searchResults() =
        state.value.foodSearch
            ?.results
            ?.toList()

    private fun MealEntryEditorViewModel.fill(
        name: String,
        kcal: String,
    ) {
        onEvent(NameChanged(name))
        onEvent(KcalChanged(kcal))
    }

    private fun newEntryViewModel(
        repository: FakeMealLogRepository,
        mealType: MealType? = MealType.LUNCH,
        foodRecognizer: FakeFoodRecognizer = FakeFoodRecognizer(),
        proFoodRecognizer: FakeFoodRecognizer = FakeFoodRecognizer(),
        proFoodModel: FakeProFoodModel = FakeProFoodModel(),
        foodSearchProvider: FakeFoodSearchProvider =
            FakeFoodSearchProvider(listOf(paellaDish, milkCoffee, blackCoffee)),
    ) = MealEntryEditorViewModel(
        target = MealEntryEditorTarget.New(date = monday, draft = MealEntryDraft(mealType = mealType)),
        repository = repository,
        foodRecognizer = foodRecognizer,
        proFoodRecognizer = proFoodRecognizer,
        proFoodModel = proFoodModel,
        foodSearchProvider = foodSearchProvider,
    )

    private fun existingEntryViewModel(
        repository: FakeMealLogRepository,
        entryId: Long = paella.id,
        foodRecognizer: FakeFoodRecognizer = FakeFoodRecognizer(),
        foodSearchProvider: FakeFoodSearchProvider =
            FakeFoodSearchProvider(listOf(paellaDish, milkCoffee, blackCoffee)),
    ) = MealEntryEditorViewModel(
        target = MealEntryEditorTarget.Existing(entryId),
        repository = repository,
        foodRecognizer = foodRecognizer,
        proFoodRecognizer = FakeFoodRecognizer(),
        proFoodModel = FakeProFoodModel(),
        foodSearchProvider = foodSearchProvider,
    )
}
