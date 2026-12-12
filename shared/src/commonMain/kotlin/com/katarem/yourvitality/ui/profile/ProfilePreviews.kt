package com.katarem.yourvitality.ui.profile

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.katarem.yourvitality.domain.profile.ActivityLevel
import com.katarem.yourvitality.domain.profile.Sex
import com.katarem.yourvitality.domain.profile.WeightGoal
import com.katarem.yourvitality.ui.theme.YourVitalityTheme

private val previewFilledState =
    ProfileUiState(
        birthDate = "1996-06-15",
        sex = Sex.MALE,
        weightKg = "80",
        heightCm = "180",
        activityLevel = ActivityLevel.MODERATE,
        goal = WeightGoal.MAINTAIN,
        targetKcal = 2759,
    )

@Preview
@Composable
private fun ProfileContentEmptyPreview() {
    YourVitalityTheme(darkTheme = false) {
        ProfileContent(state = ProfileUiState(), onEvent = {})
    }
}

@Preview
@Composable
private fun ProfileContentWithTargetPreview() {
    YourVitalityTheme(darkTheme = false) {
        ProfileContent(state = previewFilledState, onEvent = {})
    }
}

@Preview
@Composable
private fun ProfileContentFloorAppliedDarkPreview() {
    YourVitalityTheme(darkTheme = true) {
        ProfileContent(
            state =
                previewFilledState.copy(
                    birthDate = "2001-06-15",
                    sex = Sex.FEMALE,
                    weightKg = "60",
                    heightCm = "165",
                    activityLevel = ActivityLevel.SEDENTARY,
                    goal = WeightGoal.LOSE,
                    targetKcal = 1345,
                    floorApplied = true,
                ),
            onEvent = {},
        )
    }
}

@Preview
@Composable
private fun ProfileContentErrorsPreview() {
    YourVitalityTheme(darkTheme = false) {
        ProfileContent(
            state =
                ProfileUiState(
                    birthDate = "2030-01-01",
                    weightKg = "20",
                    heightCm = "abc",
                    errors =
                        ProfileFormErrors(
                            birthDate = ProfileFieldError.FUTURE_DATE,
                            sex = ProfileFieldError.REQUIRED,
                            weightKg = ProfileFieldError.WEIGHT_OUT_OF_RANGE,
                            heightCm = ProfileFieldError.INVALID_NUMBER,
                            activityLevel = ProfileFieldError.REQUIRED,
                            goal = ProfileFieldError.REQUIRED,
                        ),
                    storageError = true,
                ),
            onEvent = {},
        )
    }
}

@Preview
@Composable
private fun ProfileContentBirthDatePickerPreview() {
    YourVitalityTheme(darkTheme = false) {
        ProfileContent(
            state =
                previewFilledState.copy(
                    birthDatePicker =
                        BirthDatePickerUiState(
                            // 1996-06-15 and 2027-01-04 as UTC midnight epoch milliseconds.
                            initialSelectedDateMillis = 834_796_800_000L,
                            maxSelectableDateMillis = 1_799_020_800_000L,
                            maxSelectableYear = 2027,
                        ),
                ),
            onEvent = {},
        )
    }
}
