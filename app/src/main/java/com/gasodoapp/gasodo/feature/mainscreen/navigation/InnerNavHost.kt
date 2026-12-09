package com.gasodoapp.gasodo.feature.mainscreen.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.window.DialogProperties
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.dialog
import androidx.navigation.navArgument
import com.gasodoapp.gasodo.R
import com.gasodoapp.gasodo.core.enums.EventType
import com.gasodoapp.gasodo.feature.addevent.AddEventScreen
import com.gasodoapp.gasodo.feature.mainscreen.inspection.InspectionScreen
import com.gasodoapp.gasodo.feature.mainscreen.maintenance.MaintenanceScreen
import com.gasodoapp.gasodo.feature.mainscreen.overview.OverviewScreen
import com.gasodoapp.gasodo.feature.mainscreen.refuel.RefuelScreen
import com.gasodoapp.gasodo.feature.navigation.Destinations
import java.util.UUID

private const val PAGE_TRANSITION_DURATION_MILLIS = 300

private val pageSlideSpec = tween<IntOffset>(
    durationMillis = PAGE_TRANSITION_DURATION_MILLIS,
    easing = FastOutSlowInEasing,
)

// Fallback used when either side of the transition isn't a main screen page; fade animations
// animate a Float alpha rather than an offset.
private val pageFadeSpec = tween<Float>(
    durationMillis = PAGE_TRANSITION_DURATION_MILLIS,
    easing = FastOutSlowInEasing,
)

/**
 * Horizontal direction of the slide between the initial and the target page of a transition.
 *
 * Pages are ordered by their declaration in [MainScreenDestinations], which matches the order of
 * the bottom navigation items, so moving to a page further right slides in from the right
 * ([SlideDirection.Start]) and moving back to the left slides in from the left
 * ([SlideDirection.End]). The same comparison covers pop transitions, where the ordinals are
 * simply inverted.
 *
 * Returns `null` when either side of the transition isn't a main screen page (e.g. the add/edit
 * dialogs) or when both sides are the same page, in which case the screens only cross fade.
 */
private fun AnimatedContentTransitionScope<NavBackStackEntry>.pageSlideDirection(): SlideDirection? {
    val from = MainScreenDestinations.getFromRoute(initialState.destination.route) ?: return null
    val to = MainScreenDestinations.getFromRoute(targetState.destination.route) ?: return null
    return when {
        to.ordinal > from.ordinal -> SlideDirection.Start
        to.ordinal < from.ordinal -> SlideDirection.End
        else -> null
    }
}

private fun AnimatedContentTransitionScope<NavBackStackEntry>.pageEnterTransition(): EnterTransition =
    pageSlideDirection()
        ?.let { slideIntoContainer(towards = it, animationSpec = pageSlideSpec) }
        ?: fadeIn(animationSpec = pageFadeSpec)

private fun AnimatedContentTransitionScope<NavBackStackEntry>.pageExitTransition(): ExitTransition =
    pageSlideDirection()
        ?.let { slideOutOfContainer(towards = it, animationSpec = pageSlideSpec) }
        ?: fadeOut(animationSpec = pageFadeSpec)




@Composable
fun InnerNavHost(
    navController: NavHostController,
    startDestination: MainScreenDestinations,
    modifier: Modifier,
    onNavigateToManageDestination: (Destinations) -> Unit,
) {
    // Resolved here because the snackbar payload is a plain String in the SavedStateHandle,
    // which outlives the composable that put it there.
    val eventSavedMessage = stringResource(R.string.snackbar_event_saved)
    val eventUpdatedMessage = stringResource(R.string.snackbar_event_updated)

    NavHost(
        navController,
        startDestination = startDestination.route,
        modifier = modifier,
        enterTransition = { pageEnterTransition() },
        exitTransition = { pageExitTransition() },
        popEnterTransition = { pageEnterTransition() },
        popExitTransition = { pageExitTransition() },
        predictivePopEnterTransition = { pageEnterTransition() },
        predictivePopExitTransition = { pageExitTransition() }
    ) {
        MainScreenDestinations.entries.forEach { destination ->
            composable(destination.route) {
                when (destination) {
                    MainScreenDestinations.OVERVIEW -> OverviewScreen(
                        onNavigateToManageDestination = onNavigateToManageDestination
                    )

                    MainScreenDestinations.REFUELS -> RefuelScreen(
                        onNavigateToManageDestination = onNavigateToManageDestination,
                        onNavigateToEdit = { id: UUID ->
                            navController.navigate(editEventRoute(EventType.REFUEL, id))
                        }
                    )

                    MainScreenDestinations.MAINTENANCE -> MaintenanceScreen(
                        onNavigateToManageDestination = onNavigateToManageDestination,
                        onNavigateToEdit = { id: UUID ->
                            navController.navigate(editEventRoute(EventType.MAINTENANCE, id))
                        }
                    )

                    MainScreenDestinations.INSPECTION -> InspectionScreen(
                        onNavigateToManageDestination = onNavigateToManageDestination,
                        onNavigateToEdit = { id: UUID ->
                            navController.navigate(editEventRoute(EventType.INSPECTION, id))
                        }
                    )
                }
            }
        }

        dialog(
            route = addEventRoutePattern,
            arguments = listOf(
                navArgument(ADD_EVENT_TYPE_ARG) {
                    type = NavType.EnumType(EventType::class.java)
                }
            ),
            dialogProperties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false,
            )
        ) {
            AddEventScreen(
                onDismiss = { navController.popBackStack() },
                onSnackbarMessage = {
                    navController.previousBackStackEntry
                        ?.savedStateHandle["snackbar_text"] = eventSavedMessage
                }
            )
        }

        dialog(
            route = editEventRoutePattern,
            arguments = listOf(
                navArgument(ADD_EVENT_TYPE_ARG) {
                    type = NavType.EnumType(EventType::class.java)
                },
                navArgument(EDIT_EVENT_ID_ARG) {
                    type = NavType.StringType
                }
            ),
            dialogProperties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false,
            )
        ) {
            AddEventScreen(
                onDismiss = { navController.popBackStack() },
                onSnackbarMessage = {
                    navController.previousBackStackEntry
                        ?.savedStateHandle["snackbar_text"] = eventUpdatedMessage
                }
            )
        }
    }
}