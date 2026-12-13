package com.katarem.yourvitality.navigation

import kotlinx.serialization.Serializable

@Serializable
data object HomeRoute

/** Nested graph of the Plans tab: the plan list and the editor. */
@Serializable
data object PlansGraph

@Serializable
data object WorkoutPlansRoute

/** Edits the plan [planId], or creates a new plan when it is `null`. */
@Serializable
data class WorkoutPlanEditorRoute(
    val planId: Long? = null,
)

@Serializable
data object ProfileRoute

/** Nested graph of the Meals tab: the day view and the entry form. */
@Serializable
data object MealsGraph

@Serializable
data object MealLogRoute

/**
 * The meal entry form: edits the entry [entryId], or creates an entry for the ISO date [dateIso] with the
 * `MealType` named [mealTypeName] preselected (none when `null`).
 */
@Serializable
data class MealEntryEditorRoute(
    val entryId: Long? = null,
    val dateIso: String? = null,
    val mealTypeName: String? = null,
)
