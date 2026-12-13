package com.katarem.yourvitality.ui.meal.editor

import com.katarem.yourvitality.domain.meal.MealEntry
import com.katarem.yourvitality.domain.meal.MealType
import kotlinx.datetime.LocalDate

/**
 * Initial values of the entry form. Anything that proposes an entry (a stored entry, the meal group the user tapped,
 * later a food recognition result) fills the form through a draft; `null` fields start empty.
 */
data class MealEntryDraft(
    val name: String = "",
    val kcal: Int? = null,
    val mealType: MealType? = null,
)

internal fun MealEntry.toDraft(): MealEntryDraft = MealEntryDraft(name = name, kcal = kcal, mealType = mealType)

/** What the entry form works on: a new entry for a day, or an existing entry. */
sealed interface MealEntryEditorTarget {
    data class New(
        val date: LocalDate,
        val draft: MealEntryDraft = MealEntryDraft(),
    ) : MealEntryEditorTarget

    data class Existing(
        val entryId: Long,
    ) : MealEntryEditorTarget
}
