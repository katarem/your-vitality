package com.katarem.yourvitality.navigation

import com.katarem.yourvitality.domain.meal.MealType
import com.katarem.yourvitality.ui.meal.editor.MealEntryDraft
import com.katarem.yourvitality.ui.meal.editor.MealEntryEditorTarget
import kotlinx.datetime.LocalDate

/** Route that opens the form for a new entry of [date], with [mealType] preselected if given. */
fun newMealEntryRoute(
    date: LocalDate,
    mealType: MealType? = null,
): MealEntryEditorRoute = MealEntryEditorRoute(dateIso = date.toString(), mealTypeName = mealType?.name)

/** The routes are only built by [newMealEntryRoute] or with an entry id, so the values always parse. */
fun MealEntryEditorRoute.toTarget(): MealEntryEditorTarget {
    val id = entryId
    if (id != null) return MealEntryEditorTarget.Existing(id)
    val date = LocalDate.parse(requireNotNull(dateIso) { "A new meal entry needs a date" })
    return MealEntryEditorTarget.New(
        date = date,
        draft = MealEntryDraft(mealType = mealTypeName?.let(MealType::valueOf)),
    )
}
