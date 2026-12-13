package com.katarem.yourvitality.ui.meal.log

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.katarem.yourvitality.domain.meal.DailyCalorieSummary
import com.katarem.yourvitality.domain.meal.MealType
import com.katarem.yourvitality.ui.theme.YourVitalityTheme
import kotlinx.collections.immutable.persistentListOf
import kotlinx.datetime.LocalDate

private val previewGroups =
    persistentListOf(
        MealGroupUi(
            mealType = MealType.BREAKFAST,
            entries = persistentListOf(MealEntryUi(id = 1, name = "Toast", kcal = 200)),
            subtotalKcal = 200,
        ),
        MealGroupUi(
            mealType = MealType.LUNCH,
            entries =
                persistentListOf(
                    MealEntryUi(id = 2, name = "Paella", kcal = 650),
                    MealEntryUi(id = 3, name = "Yogurt", kcal = 120),
                ),
            subtotalKcal = 770,
        ),
        MealGroupUi(mealType = MealType.DINNER, entries = persistentListOf(), subtotalKcal = 0),
        MealGroupUi(mealType = MealType.SNACK, entries = persistentListOf(), subtotalKcal = 0),
    )

private val previewState =
    MealLogUiState(
        date = LocalDate(2027, 1, 4),
        isToday = true,
        groups = previewGroups,
        summary = DailyCalorieSummary(consumedKcal = 970, targetKcal = 1542, remainingKcal = 572),
        isLoading = false,
    )

@Composable
private fun PreviewContent(state: MealLogUiState) {
    MealLogContent(
        state = state,
        onPreviousDay = {},
        onNextDay = {},
        onOpenEntry = {},
        onAddEntry = { _, _ -> },
        onSetUpProfile = {},
    )
}

@Preview
@Composable
private fun MealLogTodayPreview() {
    YourVitalityTheme(darkTheme = false) { PreviewContent(previewState) }
}

@Preview
@Composable
private fun MealLogTodayDarkPreview() {
    YourVitalityTheme(darkTheme = true) { PreviewContent(previewState) }
}

@Preview
@Composable
private fun MealLogPastDayOverTargetPreview() {
    YourVitalityTheme(darkTheme = false) {
        PreviewContent(
            previewState.copy(
                date = LocalDate(2027, 1, 3),
                isToday = false,
                summary = DailyCalorieSummary(consumedKcal = 1700, targetKcal = 1542, remainingKcal = -158),
            ),
        )
    }
}

@Preview
@Composable
private fun MealLogWithoutProfilePreview() {
    YourVitalityTheme(darkTheme = false) {
        PreviewContent(previewState.copy(summary = DailyCalorieSummary(970, targetKcal = null, remainingKcal = null)))
    }
}

@Preview
@Composable
private fun MealLogLoadingPreview() {
    YourVitalityTheme(darkTheme = false) { PreviewContent(MealLogUiState(date = LocalDate(2027, 1, 4))) }
}

@Preview
@Composable
private fun MealLogStorageErrorPreview() {
    YourVitalityTheme(darkTheme = false) {
        PreviewContent(MealLogUiState(date = LocalDate(2027, 1, 4), isLoading = false, storageError = true))
    }
}
