package com.gasodoapp.gasodo.feature.manage.carselect

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gasodoapp.gasodo.R
import com.gasodoapp.gasodo.core.database.entity.Car
import com.gasodoapp.gasodo.core.enums.FuelType
import com.gasodoapp.gasodo.ui.components.DeleteDialog
import com.gasodoapp.gasodo.ui.components.MediumLabelText
import com.gasodoapp.gasodo.ui.components.TopBarScaffold
import com.gasodoapp.gasodo.ui.components.catalogue.CatalogueList
import com.gasodoapp.gasodo.ui.icons.add
import com.gasodoapp.gasodo.ui.icons.arrow_back
import com.gasodoapp.gasodo.ui.theme.GasodoTheme
import java.time.LocalDate
import java.util.UUID

/**
 * Screen listing every [Car] with create, edit, delete and "make this the active car" actions.
 *
 * The active car is the one the rest of the app shows events for. It is only honoured while multi
 * car tracking is on, which is why the screen offers to turn that on when it is off.
 */
@Composable
fun CarSelectScreen(
    onBack: () -> Unit,
    viewModel: CarSelectScreenViewModel = hiltViewModel<CarSelectScreenViewModel>(),
) {
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val cars by viewModel.visibleCars.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val activeCarName by viewModel.activeCarName.collectAsStateWithLifecycle()
    val editor by viewModel.editor.collectAsStateWithLifecycle()
    val pendingDelete by viewModel.pendingDelete.collectAsStateWithLifecycle()
    // Resolved here because the row callbacks are plain lambdas, not composables.
    val fuelTypeLabels = FuelType.entries.associateWith { stringResource(it.labelRes) }

    TopBarScaffold(
        title = stringResource(R.string.manage_cars_title),
        applyBottomPadding = true,
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = arrow_back,
                    contentDescription = stringResource(R.string.cd_back)
                )
            }
        },
        actions = {
            FilledIconButton(
                modifier = Modifier
                    .padding(end = 4.dp)
                    .size(
                        IconButtonDefaults.smallContainerSize(
                            IconButtonDefaults.IconButtonWidthOption.Wide
                        )
                    ),
                onClick = viewModel::onCreateClick
            ) {
                Icon(
                    imageVector = add,
                    contentDescription = stringResource(R.string.manage_cars_add_cd)
                )
            }
        }
    ) { innerPadding ->
        CarSelectContent(
            cars = cars,
            activeCarName = activeCarName,
            selectedCarId = settings.selectedCarId,
            multiCarMode = settings.multiCarMode,
            searchQuery = searchQuery,
            fuelTypeLabels = fuelTypeLabels,
            onSearchQueryChange = viewModel::onSearchQueryChange,
            onSelectClick = viewModel::onSelectClick,
            onEditClick = viewModel::onEditClick,
            onDeleteClick = viewModel::onDeleteClick,
            onEnableMultiCarMode = viewModel::onEnableMultiCarMode,
            modifier = Modifier.padding(innerPadding)
        )
    }

    editor?.let { current ->
        CarEditorDialog(
            state = current,
            fuelTypeLabels = fuelTypeLabels,
            onNameChange = viewModel::onEditorNameChange,
            onMakeChange = viewModel::onEditorMakeChange,
            onModelChange = viewModel::onEditorModelChange,
            onFuelTypeChange = viewModel::onEditorFuelTypeChange,
            onPurchaseDateChange = viewModel::onEditorPurchaseDateChange,
            onVinChange = viewModel::onEditorVinChange,
            onLicensePlateChange = viewModel::onEditorLicensePlateChange,
            onDismiss = viewModel::onEditorDismiss,
            onConfirm = viewModel::onEditorConfirm
        )
    }

    pendingDelete?.let { pending ->
        DeleteDialog(
            onDismissRequest = viewModel::onDeleteDismiss,
            onConfirmRequest = { viewModel.onDeleteConfirm(pending.target) },
            title = stringResource(R.string.manage_delete_title, pending.target.name),
            message = deleteMessage(pending)
        )
    }
}

/**
 * Stateless body of the screen: the active car block, then the car list.
 */
@Composable
private fun CarSelectContent(
    cars: List<Car>,
    activeCarName: String?,
    selectedCarId: UUID?,
    multiCarMode: Boolean,
    searchQuery: String,
    fuelTypeLabels: Map<FuelType, String>,
    onSearchQueryChange: (String) -> Unit,
    onSelectClick: (Car) -> Unit,
    onEditClick: (Car) -> Unit,
    onDeleteClick: (Car) -> Unit,
    onEnableMultiCarMode: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ActiveCarCard(
            activeCarName = activeCarName,
            multiCarMode = multiCarMode,
            onEnableMultiCarMode = onEnableMultiCarMode,
        )

        CatalogueList(
            items = cars,
            searchQuery = searchQuery,
            searchLabel = stringResource(R.string.manage_cars_search_hint),
            emptyTitle = stringResource(R.string.manage_cars_empty_title),
            emptySubtitle = stringResource(R.string.manage_cars_empty_subtitle),
            key = { it.id },
            title = { it.name },
            notes = { carDetails(it, fuelTypeLabels) },
            onSearchQueryChange = onSearchQueryChange,
            onEditClick = onEditClick,
            onDeleteClick = onDeleteClick,
            modifier = Modifier.weight(1f),
            selected = { it.id == selectedCarId },
            onItemClick = onSelectClick
        )
    }
}

/**
 * Shows which car the app currently uses, and offers to turn multi car tracking on while it is off.
 *
 * The active car has no effect in single car mode, so the explanation only appears in that case.
 */
@Composable
private fun ActiveCarCard(
    activeCarName: String?,
    multiCarMode: Boolean,
    onEnableMultiCarMode: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp),
        shape = RoundedCornerShape(12.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.manage_cars_active_title),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
            )

            if (activeCarName == null) {
                MediumLabelText(stringResource(R.string.manage_cars_active_none))
            } else {
                Text(
                    text = activeCarName,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            if (!multiCarMode) {
                MediumLabelText(stringResource(R.string.manage_cars_single_mode_body))
                FilledTonalButton(onClick = onEnableMultiCarMode) {
                    Text(stringResource(R.string.manage_cars_single_mode_action))
                }
            }
        }
    }
}

/**
 * Secondary line of a row: make and model, fuel type and license plate, skipping the ones that were
 * never filled in. Returns `null` when nothing is set so the row stays single line.
 */
private fun carDetails(car: Car, fuelTypeLabels: Map<FuelType, String>): String? =
    listOfNotNull(
        listOfNotNull(car.make, car.model).joinToString(" ").ifBlank { null },
        car.fuelType?.let { fuelTypeLabels[it] },
        car.licensePlate,
    ).joinToString(" · ").ifBlank { null }

/**
 * Explains the consequences of removing a car: its events are deleted with it, and the app loses
 * its active car when it was the selected one.
 */
@Composable
private fun deleteMessage(pending: CarDeleteRequest): String {
    val usageCount = pending.usageCount
    val baseMessage = when {
        usageCount == null -> stringResource(R.string.delete_dialog_message)
        usageCount == 0 -> stringResource(R.string.manage_cars_delete_unused)
        else -> pluralStringResource(R.plurals.manage_cars_delete_used, usageCount, usageCount)
    }

    return if (pending.clearsSelection) {
        "$baseMessage\n\n${stringResource(R.string.manage_cars_delete_active_note)}"
    } else {
        baseMessage
    }
}

@Preview(showBackground = true)
@Composable
private fun CarSelectContentPreview() {
    val familyWagon = Car(
        name = "Family Wagon",
        make = "Volvo",
        model = "V70",
        fuelType = FuelType.DIESEL,
        purchaseDate = LocalDate.of(2021, 4, 30),
        licensePlate = "123 ABC"
    )
    GasodoTheme(darkTheme = false) {
        CarSelectContent(
            cars = listOf(familyWagon, Car(name = "Commuter", make = "Toyota")),
            activeCarName = familyWagon.name,
            selectedCarId = familyWagon.id,
            multiCarMode = true,
            searchQuery = "",
            fuelTypeLabels = FuelType.entries.associateWith { stringResource(it.labelRes) },
            onSearchQueryChange = {},
            onSelectClick = {},
            onEditClick = {},
            onDeleteClick = {},
            onEnableMultiCarMode = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun CarSelectContentSingleCarModePreview() {
    GasodoTheme(darkTheme = false) {
        CarSelectContent(
            cars = listOf(Car(name = "Family Wagon", make = "Volvo", model = "V70")),
            activeCarName = null,
            selectedCarId = null,
            multiCarMode = false,
            searchQuery = "",
            fuelTypeLabels = FuelType.entries.associateWith { stringResource(it.labelRes) },
            onSearchQueryChange = {},
            onSelectClick = {},
            onEditClick = {},
            onDeleteClick = {},
            onEnableMultiCarMode = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun CarSelectContentEmptyPreview() {
    GasodoTheme(darkTheme = false) {
        CarSelectContent(
            cars = emptyList(),
            activeCarName = null,
            selectedCarId = null,
            multiCarMode = true,
            searchQuery = "",
            fuelTypeLabels = FuelType.entries.associateWith { stringResource(it.labelRes) },
            onSearchQueryChange = {},
            onSelectClick = {},
            onEditClick = {},
            onDeleteClick = {},
            onEnableMultiCarMode = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ActiveCarCardPreview() {
    GasodoTheme(darkTheme = false) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ActiveCarCard(
                activeCarName = null,
                multiCarMode = true,
                onEnableMultiCarMode = {}
            )
            ActiveCarCard(
                activeCarName = "Family Wagon",
                multiCarMode = false,
                onEnableMultiCarMode = {}
            )
        }
    }
}
