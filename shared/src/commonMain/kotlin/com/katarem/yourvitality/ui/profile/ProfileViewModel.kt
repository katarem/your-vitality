package com.katarem.yourvitality.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.katarem.yourvitality.domain.profile.ActivityLevel
import com.katarem.yourvitality.domain.profile.AgeCalculator
import com.katarem.yourvitality.domain.profile.CalorieTargetCalculator
import com.katarem.yourvitality.domain.profile.UserProfile
import com.katarem.yourvitality.domain.profile.UserProfileRepository
import com.katarem.yourvitality.platform.TimeZoneProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.toLocalDateTime
import okio.IOException
import kotlin.time.Clock

/**
 * The profile form and the target of the saved profile. While activity is measured ([activityMeasuredChanges], step
 * tracking active) the target shown is the base target, with the sedentary factor instead of the activity level,
 * to which each day adds its measured activity.
 */
class ProfileViewModel(
    private val repository: UserProfileRepository,
    private val clock: Clock,
    private val timeZoneProvider: TimeZoneProvider,
    private val activityMeasuredChanges: Flow<Boolean>,
) : ViewModel() {
    private val mutableState = MutableStateFlow(ProfileUiState())
    val state: StateFlow<ProfileUiState> = mutableState.asStateFlow()

    // The last saved profile, whose target is recomputed when activity starts or stops being measured.
    private var savedProfile: UserProfile? = null

    init {
        loadSavedProfile()
        viewModelScope.launch {
            // Without a logger, a failure to read the tracking settings keeps the target of the profile alone.
            activityMeasuredChanges
                .catch { error -> if (error !is IOException) throw error }
                .collect { measured ->
                    mutableState.update { current ->
                        val withMode = current.copy(activityMeasured = measured)
                        savedProfile?.let { withMode.withTargetOf(it) } ?: withMode
                    }
                }
        }
    }

    fun onEvent(event: ProfileEvent) {
        when (event) {
            is ProfileEvent.BirthDateChanged -> {
                updateBirthDate(event.text)
            }

            ProfileEvent.BirthDatePickerOpened -> {
                openBirthDatePicker()
            }

            ProfileEvent.BirthDatePickerDismissed -> {
                mutableState.update { it.copy(birthDatePicker = null) }
            }

            is ProfileEvent.BirthDatePicked -> {
                updateBirthDate(DatePickerDates.toLocalDate(event.utcEpochMillis).toString())
                mutableState.update { it.copy(birthDatePicker = null) }
            }

            is ProfileEvent.SexSelected -> {
                mutableState.update { it.copy(sex = event.sex, errors = it.errors.copy(sex = null)) }
            }

            is ProfileEvent.WeightChanged -> {
                mutableState.update { it.copy(weightKg = event.text, errors = it.errors.copy(weightKg = null)) }
            }

            is ProfileEvent.HeightChanged -> {
                mutableState.update { it.copy(heightCm = event.text, errors = it.errors.copy(heightCm = null)) }
            }

            is ProfileEvent.ActivityLevelSelected -> {
                mutableState.update {
                    it.copy(activityLevel = event.activityLevel, errors = it.errors.copy(activityLevel = null))
                }
            }

            is ProfileEvent.GoalSelected -> {
                mutableState.update { it.copy(goal = event.goal, errors = it.errors.copy(goal = null)) }
            }

            ProfileEvent.Save -> {
                save()
            }
        }
    }

    /** Fills the form once with the stored profile; later edits are not overwritten by storage updates. */
    private fun loadSavedProfile() {
        viewModelScope.launch {
            repository.profile
                .catch { error ->
                    if (error !is IOException) throw error
                    mutableState.update { it.copy(storageError = true) }
                    emit(null)
                }.firstOrNull()
                ?.let { profile ->
                    savedProfile = profile
                    mutableState.update { it.withProfile(profile) }
                }
        }
    }

    private fun save() {
        val current = state.value
        if (current.isSaving) return
        when (val validation = ProfileFormValidator.validate(current, today())) {
            is ProfileValidation.Invalid -> mutableState.update { it.copy(errors = validation.errors) }
            is ProfileValidation.Valid -> persist(validation.profile)
        }
    }

    // A write failure is surfaced to the user through storageError; the app has no logger to report it to.
    @Suppress("SwallowedException")
    private fun persist(profile: UserProfile) {
        mutableState.update { it.copy(errors = ProfileFormErrors(), isSaving = true, storageError = false) }
        viewModelScope.launch {
            try {
                repository.save(profile)
                savedProfile = profile
                mutableState.update { it.withTargetOf(profile).copy(isSaving = false) }
            } catch (error: IOException) {
                mutableState.update { it.copy(isSaving = false, storageError = true) }
            }
        }
    }

    /** Opens the picker on the typed date when it is a valid past date, and limits it to today. */
    private fun openBirthDatePicker() {
        val today = today()
        mutableState.update { current ->
            val typedDate =
                LocalDate.Formats.ISO
                    .parseOrNull(current.birthDate.trim())
                    ?.takeIf { it <= today }
            current.copy(
                birthDatePicker =
                    BirthDatePickerUiState(
                        initialSelectedDateMillis = typedDate?.let(DatePickerDates::toUtcEpochMillis),
                        maxSelectableDateMillis = DatePickerDates.toUtcEpochMillis(today),
                        maxSelectableYear = today.year,
                    ),
            )
        }
    }

    private fun updateBirthDate(text: String) {
        mutableState.update { it.copy(birthDate = text, errors = it.errors.copy(birthDate = null)) }
    }

    private fun ProfileUiState.withProfile(profile: UserProfile): ProfileUiState =
        copy(
            birthDate = profile.birthDate.toString(),
            sex = profile.sex,
            weightKg = profile.weightKg.toInputText(),
            heightCm = profile.heightCm.toInputText(),
            activityLevel = profile.activityLevel,
            goal = profile.goal,
        ).withTargetOf(profile)

    private fun ProfileUiState.withTargetOf(profile: UserProfile): ProfileUiState {
        val target =
            CalorieTargetCalculator.dailyTarget(
                profile = profile,
                ageYears = AgeCalculator.ageInYears(profile.birthDate, today()),
                activityLevel = if (activityMeasured) ActivityLevel.SEDENTARY else profile.activityLevel,
            )
        return copy(targetKcal = target.kcal, floorApplied = target.floorApplied)
    }

    private fun today(): LocalDate = clock.now().toLocalDateTime(timeZoneProvider.current()).date

    /** Shows whole numbers without a trailing `.0`, as the user typed them. */
    private fun Double.toInputText(): String = if (this % 1.0 == 0.0) toLong().toString() else toString()
}
