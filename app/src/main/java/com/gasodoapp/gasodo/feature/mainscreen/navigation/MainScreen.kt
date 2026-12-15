package com.gasodoapp.gasodo.feature.mainscreen.navigation

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.gasodoapp.gasodo.feature.navigation.Destinations

/**
 * Entry point of the logged in app: the 4 bottom bar pages, the add/edit event dialogs, and the
 * prompt that has to be cleared before any of that can be used.
 *
 * Every page lists the events of a car, so unless a car exists *and* one of them is the active one
 * the whole scaffold is replaced by [FirstCarScreen]: no pages, no bottom navigation bar and no add
 * event button, because all three would lead nowhere. The pages are only composed once an active car
 * is known, which also means creating or picking one opens the flow on its start destination without
 * any navigation reset.
 *
 * @param onNavigateToManageDestination navigates to one of the management screens of the app.
 */
@Composable
fun MainScreen(
    onNavigateToManageDestination: (Destinations) -> Unit,
    viewModel: MainScreenViewModel = hiltViewModel<MainScreenViewModel>(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    when (val current = state) {
        // The car list and the stored selection are still being read. Rendering an empty surface in
        // the theme's background colour avoids flashing the first car prompt on installations that
        // do have an active car.
        null -> Surface(modifier = Modifier.fillMaxSize()) {}

        else -> if (current.hasActiveCar) {
            MainScreenContent(
                onNavigateToManageDestination = onNavigateToManageDestination,
            )
        } else {
            // No car at all, or cars without one of them being selected: the screen offers to
            // create the missing car or to pick one of the existing ones.
            FirstCarScreen(
                cars = current.cars,
                editor = viewModel.carEditor,
                onCarSelected = viewModel::onCarSelected,
            )
        }
    }
}

/**
 * Separate navigation for the main screen (the 4 bottom bar pages, and the add/edit event dialogs)
 *
 * @param onNavigateToManageDestination navigates to one of the management screens of the app.
 */
@Composable
private fun MainScreenContent(
    onNavigateToManageDestination: (Destinations) -> Unit
) {

    val navController = rememberNavController()
    val startDestination = MainScreenDestinations.OVERVIEW
    val currentBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = currentBackStackEntry?.destination?.route
    val snackbarHostState = remember { SnackbarHostState() }

    var fabMenuExpanded by remember { mutableStateOf(false) }
    val scrimAlpha by animateFloatAsState(if (fabMenuExpanded) 0.8f else 0f, label = "scrim")

    LaunchedEffect(currentBackStackEntry) {
        val handle = currentBackStackEntry?.savedStateHandle ?: return@LaunchedEffect
        handle.getStateFlow<String?>("snackbar_text", null).collect { message ->
            if (message != null) {
                handle["snackbar_text"] = null
                snackbarHostState.showSnackbar(message, duration = SnackbarDuration.Short)
            }
        }
    }
    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            FAB(
                navController = navController,
                fabMenuExpanded = fabMenuExpanded,
                onExpandedChange = { fabMenuExpanded = it }
            )
        },
        bottomBar = {
            BottomNavigationBar(currentRoute, navController)
        }
    ) { innerPadding ->
        InnerNavHost(
            navController,
            startDestination,
            modifier = Modifier.padding(innerPadding),
            onNavigateToManageDestination
        )
        // FAB background
        if (scrimAlpha > 0f) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background.copy(alpha = scrimAlpha))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { fabMenuExpanded = false }
            )
        }
    }
}
