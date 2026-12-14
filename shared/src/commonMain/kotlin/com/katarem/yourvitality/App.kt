package com.katarem.yourvitality

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.navigation
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.katarem.yourvitality.domain.activity.StepTracking
import com.katarem.yourvitality.navigation.HomeRoute
import com.katarem.yourvitality.navigation.MealEntryEditorRoute
import com.katarem.yourvitality.navigation.MealLogRoute
import com.katarem.yourvitality.navigation.MealsGraph
import com.katarem.yourvitality.navigation.PlansGraph
import com.katarem.yourvitality.navigation.ProfileRoute
import com.katarem.yourvitality.navigation.TopLevelDestination
import com.katarem.yourvitality.navigation.WorkoutPlanEditorRoute
import com.katarem.yourvitality.navigation.WorkoutPlansRoute
import com.katarem.yourvitality.navigation.newMealEntryRoute
import com.katarem.yourvitality.navigation.toTarget
import com.katarem.yourvitality.ui.activity.StepTrackingSection
import com.katarem.yourvitality.ui.home.HomeScreen
import com.katarem.yourvitality.ui.meal.editor.MealEntryEditorScreen
import com.katarem.yourvitality.ui.meal.log.MealLogScreen
import com.katarem.yourvitality.ui.profile.ProfileScreen
import com.katarem.yourvitality.ui.reminder.WorkoutRemindersSection
import com.katarem.yourvitality.ui.theme.YourVitalityTheme
import com.katarem.yourvitality.ui.update.UpdateAvailableDialog
import com.katarem.yourvitality.ui.update.UpdatesEvent
import com.katarem.yourvitality.ui.update.UpdatesSection
import com.katarem.yourvitality.ui.update.UpdatesViewModel
import com.katarem.yourvitality.ui.workout.editor.WorkoutPlanEditorScreen
import com.katarem.yourvitality.ui.workout.list.WorkoutPlansScreen
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

/** [openHomeRequests] switches to the Home tab every time it grows, e.g. when a reminder notification is tapped. */
@Composable
fun App(openHomeRequests: Int = 0) {
    YourVitalityTheme {
        val navController = rememberNavController()
        LaunchedEffect(openHomeRequests) {
            if (openHomeRequests > 0) navController.navigateToTopLevel(TopLevelDestination.HOME)
        }
        RecordStepsWhileStarted()
        val backStackEntry by navController.currentBackStackEntryAsState()
        // Scoped to the activity: checks for updates once per launch and survives tab switches.
        val updatesViewModel: UpdatesViewModel = koinViewModel()
        val updatesState by updatesViewModel.state.collectAsStateWithLifecycle()
        Scaffold(
            bottomBar = {
                AppNavigationBar(
                    currentDestination = backStackEntry?.destination,
                    onNavigate = { destination -> navController.navigateToTopLevel(destination) },
                )
            },
            // Each screen draws its own top bar and status bar insets; here only the bottom bar and the side
            // insets (landscape navigation bar, display cutout) are reserved, then consumed for the screens.
            contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal),
        ) { padding ->
            AppNavHost(
                navController = navController,
                profileFooter = {
                    StepTrackingSection()
                    WorkoutRemindersSection()
                    UpdatesSection(state = updatesState, onEvent = updatesViewModel::onEvent)
                },
                modifier = Modifier.padding(padding).consumeWindowInsets(padding),
            )
        }
        val launchUpdate = updatesState.updates.firstOrNull()
        if (updatesState.showLaunchPrompt && launchUpdate != null) {
            UpdateAvailableDialog(
                update = launchUpdate,
                onView = {
                    updatesViewModel.onEvent(UpdatesEvent.LaunchPromptDismissed)
                    navController.navigateToTopLevel(TopLevelDestination.PROFILE)
                },
                onDismiss = { updatesViewModel.onEvent(UpdatesEvent.LaunchPromptDismissed) },
            )
        }
    }
}

/**
 * Records the step counter while the app is visible, so Home shows the steps as they are taken. The permission is
 * read again each time, as the user may have changed it in the system settings meanwhile.
 */
@Composable
private fun RecordStepsWhileStarted(stepTracking: StepTracking = koinInject()) {
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(lifecycleOwner, stepTracking) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            stepTracking.refreshPermission()
            // A reading that cannot be stored is not retried: the next one carries its steps, and Home shows the
            // storage error when it reads them. The app has no logger to report it to.
            stepTracking.recordWhileActive(onStorageError = {})
        }
    }
}

@Composable
private fun AppNavHost(
    navController: NavHostController,
    profileFooter: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    NavHost(navController = navController, startDestination = HomeRoute, modifier = modifier) {
        // Navigation callbacks of a screen run only while its entry is resumed, so a double tap navigates once.
        composable<HomeRoute> { backStackEntry ->
            HomeScreen(
                // The form opens inside the Plans tab, so Cancel or back from it lands on the plan list. The tab's
                // restored screens above the list (a plan or an unsaved draft) are dropped: the form is always empty.
                onCreatePlan =
                    dropUnlessResumed {
                        navController.navigateToTopLevel(TopLevelDestination.PLANS)
                        navController.navigate(WorkoutPlanEditorRoute()) { popUpTo<WorkoutPlansRoute>() }
                    },
                // Same pattern for meals: the form for today opens over the Meals tab's day view, so Save,
                // Cancel or back land on the day view; no meal type is preselected. The tab's saved state is
                // cleared first, so the day view starts on today instead of a past day the user left it on.
                onLogMeal =
                    backStackEntry.dropUnlessResumed { date ->
                        navController.clearBackStack<MealsGraph>()
                        navController.navigateToTopLevel(TopLevelDestination.MEALS)
                        navController.navigate(newMealEntryRoute(date)) { popUpTo<MealLogRoute>() }
                    },
                onSetUpProfile = dropUnlessResumed { navController.navigateToTopLevel(TopLevelDestination.PROFILE) },
            )
        }
        navigation<PlansGraph>(startDestination = WorkoutPlansRoute) {
            composable<WorkoutPlansRoute> { backStackEntry ->
                WorkoutPlansScreen(
                    onOpenPlan =
                        backStackEntry.dropUnlessResumed { planId ->
                            navController.navigate(WorkoutPlanEditorRoute(planId))
                        },
                    onCreatePlan = dropUnlessResumed { navController.navigate(WorkoutPlanEditorRoute()) },
                )
            }
            composable<WorkoutPlanEditorRoute> { backStackEntry ->
                WorkoutPlanEditorScreen(
                    planId = backStackEntry.toRoute<WorkoutPlanEditorRoute>().planId,
                    // Ignores repeated taps once the editor starts leaving, so the list is not popped too.
                    onNavigateUp = dropUnlessResumed { navController.popBackStack() },
                    // Pops this editor only: a no-op if the user already left it, never another tab's screen.
                    // Not wrapped in dropUnlessResumed, which would drop it for good if it ran before RESUMED.
                    onFinished = { navController.popBackStack<WorkoutPlanEditorRoute>(inclusive = true) },
                )
            }
        }
        mealsGraph(navController)
        composable<ProfileRoute> { ProfileScreen(footer = profileFooter) }
    }
}

/** The Meals tab: the day view and, above it, the entry form. */
private fun NavGraphBuilder.mealsGraph(navController: NavHostController) {
    navigation<MealsGraph>(startDestination = MealLogRoute) {
        composable<MealLogRoute> { backStackEntry ->
            MealLogScreen(
                onOpenEntry =
                    backStackEntry.dropUnlessResumed { entryId ->
                        navController.navigate(MealEntryEditorRoute(entryId = entryId))
                    },
                onAddEntry =
                    backStackEntry.dropUnlessResumed { date, mealType ->
                        navController.navigate(newMealEntryRoute(date, mealType))
                    },
                onSetUpProfile =
                    dropUnlessResumed { navController.navigateToTopLevel(TopLevelDestination.PROFILE) },
            )
        }
        composable<MealEntryEditorRoute> { backStackEntry ->
            MealEntryEditorScreen(
                target = backStackEntry.toRoute<MealEntryEditorRoute>().toTarget(),
                onNavigateUp = dropUnlessResumed { navController.popBackStack() },
                // Pops this form only; not wrapped in dropUnlessResumed, like the plan editor's onFinished.
                onFinished = { navController.popBackStack<MealEntryEditorRoute>(inclusive = true) },
            )
        }
    }
}

@Composable
private fun AppNavigationBar(
    currentDestination: NavDestination?,
    onNavigate: (TopLevelDestination) -> Unit,
) {
    NavigationBar {
        TopLevelDestination.entries.forEach { destination ->
            val selected = currentDestination?.hierarchy?.any { it.hasRoute(destination.route::class) } == true
            NavigationBarItem(
                selected = selected,
                onClick = { onNavigate(destination) },
                icon = { Icon(painter = painterResource(destination.icon), contentDescription = null) },
                label = { Text(stringResource(destination.label)) },
                modifier = Modifier.testTag(destination.testTag),
            )
        }
    }
}

/** [dropUnlessResumed] for callbacks with an argument, which the lifecycle library only offers without one. */
private fun <T> NavBackStackEntry.dropUnlessResumed(block: (T) -> Unit): (T) -> Unit =
    { value -> if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) block(value) }

/** [dropUnlessResumed] for callbacks with two arguments. */
private fun <A, B> NavBackStackEntry.dropUnlessResumed(block: (A, B) -> Unit): (A, B) -> Unit =
    { first, second -> if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) block(first, second) }

/** Switches tab keeping a single copy of each tab on the back stack and restoring its state. */
private fun NavHostController.navigateToTopLevel(destination: TopLevelDestination) {
    navigate(destination.route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
