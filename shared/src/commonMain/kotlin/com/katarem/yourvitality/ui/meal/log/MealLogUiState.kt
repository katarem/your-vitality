package com.katarem.yourvitality.ui.meal.log

import com.katarem.yourvitality.domain.meal.DailyCalorieSummary
import com.katarem.yourvitality.domain.meal.MealType
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.datetime.LocalDate

/**
 * The meal log of [date]: always the four [groups] in display order, and the day's calorie [summary] (`null` while
 * loading or when the day could not be read, [storageError]). [isToday] disables moving to a later day.
 */
data class MealLogUiState(
    val date: LocalDate,
    val isToday: Boolean = true,
    val groups: ImmutableList<MealGroupUi> = persistentListOf(),
    val summary: DailyCalorieSummary? = null,
    val isLoading: Boolean = true,
    val storageError: Boolean = false,
)

/** The entries of one meal type in logging order, with their kcal subtotal. */
data class MealGroupUi(
    val mealType: MealType,
    val entries: ImmutableList<MealEntryUi>,
    val subtotalKcal: Int,
)

data class MealEntryUi(
    val id: Long,
    val name: String,
    val kcal: Int,
)
