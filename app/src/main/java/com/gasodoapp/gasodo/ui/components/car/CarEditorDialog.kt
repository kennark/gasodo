package com.gasodoapp.gasodo.ui.components.car

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CalendarLocale
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DatePickerState
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.getSelectedDate
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gasodoapp.gasodo.R
import com.gasodoapp.gasodo.core.enums.FuelType
import com.gasodoapp.gasodo.ui.components.catalogue.message
import com.gasodoapp.gasodo.ui.icons.close
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/**
 * Create/edit dialog for a car.
 *
 * Only the name is required, every other attribute is optional and stored as `null` when the user
 * leaves it empty.
 *
 * Shared by every screen that lets the user create a car: the car catalogue and the onboarding
 * flow. The state and the persistence behind it live in [CarEditorStateHolder].
 *
 * @param fuelTypeLabels localised name of every fuel type, resolved by the caller so the dialog
 * itself stays free of resource lookups for the dropdown labels.
 */
@Composable
fun CarEditorDialog(
    state: CarEditorState,
    fuelTypeLabels: Map<FuelType, String>,
    onNameChange: (String) -> Unit,
    onMakeChange: (String) -> Unit,
    onModelChange: (String) -> Unit,
    onFuelTypeChange: (FuelType?) -> Unit,
    onPurchaseDateChange: (LocalDate?) -> Unit,
    onVinChange: (String) -> Unit,
    onLicensePlateChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(
                    if (state.isNew) R.string.manage_cars_new_title
                    else R.string.manage_cars_edit_title,
                )
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 480.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = state.name,
                    onValueChange = onNameChange,
                    label = { Text(stringResource(R.string.common_name)) },
                    singleLine = true,
                    isError = state.nameError != null,
                    supportingText = state.nameError?.let { error ->
                        { Text(error.message(R.string.noun_car)) }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = state.make,
                    onValueChange = onMakeChange,
                    label = { Text(stringResource(R.string.manage_cars_make)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = state.model,
                    onValueChange = onModelChange,
                    label = { Text(stringResource(R.string.manage_cars_model)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                FuelTypeField(
                    selected = state.fuelType,
                    labels = fuelTypeLabels,
                    onSelect = onFuelTypeChange,
                )

                PurchaseDateField(
                    purchaseDate = state.purchaseDate,
                    onSelect = onPurchaseDateChange,
                )

                OutlinedTextField(
                    value = state.vin,
                    onValueChange = onVinChange,
                    label = { Text(stringResource(R.string.manage_cars_vin)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = state.licensePlate,
                    onValueChange = onLicensePlateChange,
                    label = { Text(stringResource(R.string.manage_cars_license_plate)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                enabled = state.name.isNotBlank(),
            ) {
                Text(stringResource(R.string.common_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.common_cancel))
            }
        }
    )
}

/**
 * Read only dropdown for the optional fuel type.
 *
 * "Not specified" is the first entry so an already set value can be cleared again.
 */
@Composable
private fun FuelTypeField(
    selected: FuelType?,
    labels: Map<FuelType, String>,
    onSelect: (FuelType?) -> Unit,
) {
    var expanded by remember { mutableStateOf(value = false) }
    val noneLabel = stringResource(R.string.manage_cars_fuel_type_none)
    val selectedLabel = selected?.let { labels[it] } ?: noneLabel

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = Modifier.fillMaxWidth(),
    ) {
        OutlinedTextField(
            value = selectedLabel,
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            label = { Text(stringResource(R.string.manage_cars_fuel_type)) },
            trailingIcon = {
                ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
            },
            modifier = Modifier
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth(),
        )

        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            DropdownMenuItem(
                text = { Text(noneLabel) },
                onClick = {
                    onSelect(null)
                    expanded = false
                },
            )
            FuelType.entries.forEach { fuelType ->
                DropdownMenuItem(
                    text = { Text(labels.getValue(fuelType)) },
                    onClick = {
                        onSelect(fuelType)
                        expanded = false
                    },
                )
            }
        }
    }
}

/**
 * Read only field that opens a [DatePicker]. The trailing button clears the date again, which the
 * picker itself can not express.
 */
@Composable
private fun PurchaseDateField(
    purchaseDate: LocalDate?,
    onSelect: (LocalDate?) -> Unit,
) {
    var showPicker by remember { mutableStateOf(false) }
    // Recreated whenever the stored date changes, so the picker always opens on it.
    val datePickerState = remember(purchaseDate) {
        DatePickerState(
            locale = CalendarLocale.getDefault(),
            initialSelectedDate = purchaseDate,
        )
    }

    OutlinedTextField(
        value = purchaseDate?.format(
            DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
        ).orEmpty(),
        onValueChange = {},
        label = { Text(stringResource(R.string.manage_cars_purchase_date)) },
        readOnly = true,
        singleLine = true,
        trailingIcon = {
            if (purchaseDate != null) {
                IconButton(onClick = { onSelect(null) }) {
                    Icon(
                        imageVector = close,
                        contentDescription = stringResource(R.string.manage_cars_clear_purchase_date)
                    )
                }
            }
        },
        // Modifier.clickable doesn't work for text fields, so the tap is observed in the Initial
        // pass before the text field consumes it. Same approach as the date field of the event form.
        modifier = Modifier
            .fillMaxWidth()
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(pass = PointerEventPass.Initial)
                    val upEvent = waitForUpOrCancellation(pass = PointerEventPass.Initial)
                    if (upEvent != null) {
                        showPicker = true
                    }
                }
            },
    )

    if (showPicker) {
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        showPicker = false
                        datePickerState.getSelectedDate()?.let(onSelect)
                    }
                ) {
                    Text(stringResource(R.string.common_ok))
                }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) {
                    Text(stringResource(R.string.common_cancel))
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Preview
@Composable
private fun CarEditorDialogPreview() {
    CarEditorDialog(
        state = CarEditorState(
            name = "Family Wagon",
            make = "Volvo",
            model = "V70",
            fuelType = FuelType.DIESEL,
            purchaseDate = LocalDate.of(2021, 4, 30),
            licensePlate = "123 ABC"
        ),
        fuelTypeLabels = FuelType.entries.associateWith { it.name },
        onNameChange = {},
        onMakeChange = {},
        onModelChange = {},
        onFuelTypeChange = {},
        onPurchaseDateChange = {},
        onVinChange = {},
        onLicensePlateChange = {},
        onDismiss = {},
        onConfirm = {}
    )
}
