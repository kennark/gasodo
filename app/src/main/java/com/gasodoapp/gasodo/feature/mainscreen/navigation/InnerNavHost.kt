package com.gasodoapp.gasodo.feature.mainscreen.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.DialogProperties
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
        modifier = modifier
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