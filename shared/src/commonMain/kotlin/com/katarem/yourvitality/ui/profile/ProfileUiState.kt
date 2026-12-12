package com.katarem.yourvitality.ui.profile

import com.katarem.yourvitality.domain.profile.ActivityLevel
import com.katarem.yourvitality.domain.profile.Sex
import com.katarem.yourvitality.domain.profile.WeightGoal

/**
 * Profile form as typed by the user plus the target of the last saved profile.
 * [birthDate] is an ISO `yyyy-MM-dd` text; numeric fields keep the raw input so the user can edit freely.
 */
data class ProfileUiState(
    val birthDate: String = "",
    val sex: Sex? = null,
    val weightKg: String = "",
    val heightCm: String = "",
    val activityLevel: ActivityLevel? = null,
    val goal: WeightGoal? = null,
    val errors: ProfileFormErrors = ProfileFormErrors(),
    val targetKcal: Int? = null,
    val floorApplied: Boolean = false,
    val isSaving: Boolean = false,
    val storageError: Boolean = false,
)

/** Validation error per form field; `null` means the field is valid. */
data class ProfileFormErrors(
    val birthDate: ProfileFieldError? = null,
    val sex: ProfileFieldError? = null,
    val weightKg: ProfileFieldError? = null,
    val heightCm: ProfileFieldError? = null,
    val activityLevel: ProfileFieldError? = null,
    val goal: ProfileFieldError? = null,
) {
    val hasErrors: Boolean
        get() = listOf(birthDate, sex, weightKg, heightCm, activityLevel, goal).any { it != null }
}

enum class ProfileFieldError {
    REQUIRED,
    INVALID_DATE,
    FUTURE_DATE,
    AGE_OUT_OF_RANGE,
    INVALID_NUMBER,
    WEIGHT_OUT_OF_RANGE,
    HEIGHT_OUT_OF_RANGE,
}

sealed interface ProfileEvent {
    data class BirthDateChanged(
        val text: String,
    ) : ProfileEvent

    /** Date chosen in the date picker, as UTC midnight epoch milliseconds (Material 3 convention). */
    data class BirthDatePicked(
        val utcEpochMillis: Long,
    ) : ProfileEvent

    data class SexSelected(
        val sex: Sex,
    ) : ProfileEvent

    data class WeightChanged(
        val text: String,
    ) : ProfileEvent

    data class HeightChanged(
        val text: String,
    ) : ProfileEvent

    data class ActivityLevelSelected(
        val activityLevel: ActivityLevel,
    ) : ProfileEvent

    data class GoalSelected(
        val goal: WeightGoal,
    ) : ProfileEvent

    data object Save : ProfileEvent
}
