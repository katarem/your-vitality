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
