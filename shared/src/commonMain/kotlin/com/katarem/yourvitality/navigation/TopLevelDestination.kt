package com.katarem.yourvitality.navigation

import com.katarem.yourvitality.resources.Res
import com.katarem.yourvitality.resources.ic_fitness
import com.katarem.yourvitality.resources.ic_home
import com.katarem.yourvitality.resources.ic_person
import com.katarem.yourvitality.resources.ic_restaurant
import com.katarem.yourvitality.resources.nav_home
import com.katarem.yourvitality.resources.nav_meals
import com.katarem.yourvitality.resources.nav_plans
import com.katarem.yourvitality.resources.nav_profile
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource

/** Tabs of the bottom navigation bar, in display order. */
enum class TopLevelDestination(
    val route: Any,
    val label: StringResource,
    val icon: DrawableResource,
    val testTag: String,
) {
    HOME(route = HomeRoute, label = Res.string.nav_home, icon = Res.drawable.ic_home, testTag = "nav_home"),
    PLANS(route = PlansGraph, label = Res.string.nav_plans, icon = Res.drawable.ic_fitness, testTag = "nav_plans"),
    MEALS(route = MealsGraph, label = Res.string.nav_meals, icon = Res.drawable.ic_restaurant, testTag = "nav_meals"),
    PROFILE(
        route = ProfileRoute,
        label = Res.string.nav_profile,
        icon = Res.drawable.ic_person,
        testTag = "nav_profile",
    ),
}
