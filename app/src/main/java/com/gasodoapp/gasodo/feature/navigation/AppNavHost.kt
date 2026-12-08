package com.gasodoapp.gasodo.feature.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.gasodoapp.gasodo.feature.about.AboutScreen
import com.gasodoapp.gasodo.feature.mainscreen.navigation.MainScreen
import com.gasodoapp.gasodo.feature.manage.carselect.CarSelectScreen
import com.gasodoapp.gasodo.feature.manage.inspectablepart.InspectablePartScreen
import com.gasodoapp.gasodo.feature.manage.maintenanceservicetype.MaintenanceServiceTypeScreen
import com.gasodoapp.gasodo.feature.manage.savedlocation.SavedLocationScreen
import com.gasodoapp.gasodo.feature.settings.SettingsScreen

const val MAIN_SCREEN_ROUTE = "mainscreen"

@Composable
fun AppNavHost(
    modifier: Modifier = Modifier
) {
    val navController = rememberNavController()

    NavHost(
        navController,
        startDestination = MAIN_SCREEN_ROUTE,
        modifier = modifier
    ) {
        val onNavigateToManageDestination: (Destinations) -> Unit = { destination ->
            navController.navigate(destination.route)
        }

        composable(MAIN_SCREEN_ROUTE) {
            MainScreen(
                onNavigateToManageDestination = onNavigateToManageDestination
            )
        }

        Destinations.entries.forEach { destination ->
            composable(destination.route) {
                when (destination) {
                    Destinations.MANAGE_ACTIVE_CAR -> CarSelectScreen(
                        onBack = { navController.popBackStack() }
                    )

                    Destinations.MANAGE_MAINTENANCE_SERVICE_TYPES -> MaintenanceServiceTypeScreen(
                        onBack = { navController.popBackStack() }
                    )

                    Destinations.MANAGE_INSPECTABLE_PARTS -> InspectablePartScreen(
                        onBack = { navController.popBackStack() }
                    )

                    Destinations.MANAGE_SAVED_LOCATIONS -> SavedLocationScreen(
                        onBack = { navController.popBackStack() }
                    )

                    Destinations.SETTINGS -> SettingsScreen(
                        onBack = { navController.popBackStack() }
                    )

                    Destinations.ABOUT -> AboutScreen(
                        onBack = { navController.popBackStack() }
                    )
                }
            }
        }
    }
}