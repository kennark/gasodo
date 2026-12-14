package com.gasodoapp.gasodo.feature.mainscreen.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gasodoapp.gasodo.R
import com.gasodoapp.gasodo.core.enums.FuelType
import com.gasodoapp.gasodo.ui.components.car.CarEditorDialog
import com.gasodoapp.gasodo.ui.components.car.CarEditorStateHolder
import com.gasodoapp.gasodo.ui.components.car.CarSetupCard
import com.gasodoapp.gasodo.ui.theme.GasodoTheme

/**
 * What the user sees instead of the main screen while the app holds no car.
 *
 * There is nothing the pages, the bottom navigation bar or the add event button could offer without
 * a car, so this screen asks for the one thing that has to happen first. It is the same prompt the
 * onboarding flow ends on, reused here so the app never dead ends once a car is gone again.
 *
 * @param editor dialog state of the car being created, owned by [MainScreenViewModel] so the write
 * happens in a scope that outlives a configuration change.
 */
@Composable
fun FirstCarScreen(
    editor: CarEditorStateHolder,
) {
    val state by editor.state.collectAsStateWithLifecycle()
    // Resolved here because the dialog takes plain labels, not a composable lambda.
    val fuelTypeLabels = FuelType.entries.associateWith { stringResource(it.labelRes) }

    FirstCarContent(
        onAddCarClick = editor::startNew,
    )

    state?.let { current ->
        CarEditorDialog(
            state = current,
            fuelTypeLabels = fuelTypeLabels,
            onNameChange = editor::onNameChange,
            onMakeChange = editor::onMakeChange,
            onModelChange = editor::onModelChange,
            onFuelTypeChange = editor::onFuelTypeChange,
            onPurchaseDateChange = editor::onPurchaseDateChange,
            onVinChange = editor::onVinChange,
            onLicensePlateChange = editor::onLicensePlateChange,
            onDismiss = editor::dismiss,
        ) {
            // The gate opens by itself: the inserted car makes the main screen render its pages.
            editor.confirm()
        }
    }
}

/**
 * Stateless body of the screen: a heading over the card that explains why a car is needed and
 * opens the dialog.
 *
 * Centred rather than top aligned because there is nothing to fill in, matching the welcome stage
 * of the onboarding flow it replaces for existing installations.
 */
@Composable
private fun FirstCarContent(
    onAddCarClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // No outer main screen scaffold exists on this branch, so this screen owns its insets.
    Scaffold(contentWindowInsets = WindowInsets.safeDrawing) { innerPadding ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.onboarding_car_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            CarSetupCard(
                car = null,
                onAddCarClick = onAddCarClick,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun FirstCarContentPreview() {
    GasodoTheme(darkTheme = false) {
        FirstCarContent(onAddCarClick = {})
    }
}

@Preview(showBackground = true)
@Composable
private fun FirstCarContentDarkPreview() {
    GasodoTheme(darkTheme = true) {
        FirstCarContent(onAddCarClick = {})
    }
}
