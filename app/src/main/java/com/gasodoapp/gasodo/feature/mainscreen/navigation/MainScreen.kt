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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.gasodoapp.gasodo.feature.navigation.Destinations

/**
 * Separate navigation for the main screen (the 4 bottom bar pages, and the add/edit event dialogs)
 */
@Composable
fun MainScreen(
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