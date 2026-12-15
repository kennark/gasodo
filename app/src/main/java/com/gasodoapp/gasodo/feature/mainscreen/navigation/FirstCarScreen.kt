package com.gasodoapp.gasodo.feature.mainscreen.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import com.gasodoapp.gasodo.core.database.entity.Car
import com.gasodoapp.gasodo.core.database.entity.details
import com.gasodoapp.gasodo.core.enums.FuelType
import com.gasodoapp.gasodo.ui.components.car.CarEditorDialog
import com.gasodoapp.gasodo.ui.components.car.CarEditorStateHolder
import com.gasodoapp.gasodo.ui.components.car.CarSetupCard
import com.gasodoapp.gasodo.ui.components.catalogue.CatalogueItemRow
import com.gasodoapp.gasodo.ui.theme.GasodoTheme

/**
 * What the user sees instead of the main screen while the app has no car to show events for.
 *
 * There is nothing the pages, the bottom navigation bar or the add event button could offer without
 * an active car, so this screen asks for the one thing that has to happen first. Two situations end
 * up here: a fresh installation without any car, which is invited to create its first one, and an
 * installation whose cars exist but none of them is selected, which gets the list to pick from plus
 * the same create dialog for adding another.
 *
 * @param cars cars that already exist and can be made the active one. Empty on the first run.
 * @param editor dialog state of the car being created, owned by [MainScreenViewModel] so the write
 * happens in a scope that outlives a configuration change.
 * @param onCarSelected makes the picked car the active one, which is also what opens the gate.
 */
@Composable
fun FirstCarScreen(
    cars: List<Car>,
    editor: CarEditorStateHolder,
    onCarSelected: (Car) -> Unit,
) {
    val state by editor.state.collectAsStateWithLifecycle()
    // Resolved here because the dialog takes plain labels, not a composable lambda.
    val fuelTypeLabels = FuelType.entries.associateWith { stringResource(it.labelRes) }

    FirstCarContent(
        cars = cars,
        fuelTypeLabels = fuelTypeLabels,
        onAddCarClick = editor::startNew,
        onCarSelected = onCarSelected,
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
            // The gate opens by itself: the stored car either becomes the active one or joins the
            // list this screen already shows.
            editor.confirm()
        }
    }
}

/**
 * Stateless body of the screen, which owns its insets because no outer main screen scaffold exists
 * on this branch.
 *
 * The two situations are laid out differently on purpose: with nothing to choose from the prompt is
 * centred, while the picker grows from the top so the list can scroll under a fixed heading.
 */
@Composable
private fun FirstCarContent(
    cars: List<Car>,
    fuelTypeLabels: Map<FuelType, String>,
    onAddCarClick: () -> Unit,
    onCarSelected: (Car) -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(contentWindowInsets = WindowInsets.safeDrawing) { innerPadding ->
        if (cars.isEmpty()) {
            CreateFirstCarContent(
                onAddCarClick = onAddCarClick,
                modifier = modifier.padding(innerPadding),
            )
        } else {
            CarPickerContent(
                cars = cars,
                fuelTypeLabels = fuelTypeLabels,
                onCarSelected = onCarSelected,
                modifier = modifier.padding(innerPadding),
            )
        }
    }
}

/**
 * Head over the card that explains why a car is needed and opens the dialog.
 *
 * Centred rather than top aligned because there is nothing to fill in, matching the welcome stage
 * of the onboarding flow it replaces for existing installations.
 */
@Composable
private fun CreateFirstCarContent(
    onAddCarClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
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

/**
 * One selectable row per existing car, with the create dialog offered below the list so the choice
 * does not disappear once a car exists.
 */
@Composable
private fun CarPickerContent(
    cars: List<Car>,
    fuelTypeLabels: Map<FuelType, String>,
    onCarSelected: (Car) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = stringResource(R.string.car_pick_title),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            text = stringResource(R.string.car_pick_explanation),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 8.dp),
        ) {
            items(cars, key = { it.id }) { car ->
                CatalogueItemRow(
                    title = car.name,
                    notes = car.details(fuelTypeLabels),
                    onItemClick = { onCarSelected(car) },
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun FirstCarContentPreview() {
    GasodoTheme(darkTheme = false) {
        FirstCarContent(
            cars = emptyList(),
            fuelTypeLabels = FuelType.entries.associateWith { stringResource(it.labelRes) },
            onAddCarClick = {},
            onCarSelected = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun FirstCarContentDarkPreview() {
    GasodoTheme(darkTheme = true) {
        FirstCarContent(
            cars = emptyList(),
            fuelTypeLabels = FuelType.entries.associateWith { stringResource(it.labelRes) },
            onAddCarClick = {},
            onCarSelected = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun CarPickerContentPreview() {
    GasodoTheme(darkTheme = false) {
        FirstCarContent(
            cars = listOf(
                Car(
                    name = "Family Wagon",
                    make = "Volvo",
                    model = "V70",
                    fuelType = FuelType.DIESEL
                ),
                Car(
                    name = "Commuter",
                    make = "Toyota",
                    model = "Corolla",
                    licensePlate = "123 ABC"
                ),
            ),
            fuelTypeLabels = FuelType.entries.associateWith { stringResource(it.labelRes) },
            onAddCarClick = {},
            onCarSelected = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun CarPickerContentDarkPreview() {
    GasodoTheme(darkTheme = true) {
        FirstCarContent(
            cars = listOf(
                Car(
                    name = "Family Wagon",
                    make = "Volvo",
                    model = "V70",
                    fuelType = FuelType.DIESEL
                ),
            ),
            fuelTypeLabels = FuelType.entries.associateWith { stringResource(it.labelRes) },
            onAddCarClick = {},
            onCarSelected = {},
        )
    }
}
