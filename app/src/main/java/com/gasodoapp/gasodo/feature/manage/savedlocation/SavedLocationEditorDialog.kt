package com.gasodoapp.gasodo.feature.manage.savedlocation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gasodoapp.gasodo.R
import com.gasodoapp.gasodo.core.location.LocationError
import com.gasodoapp.gasodo.core.location.message
import com.gasodoapp.gasodo.core.utils.toDisplayString
import com.gasodoapp.gasodo.ui.components.MediumLabelText
import com.gasodoapp.gasodo.ui.components.catalogue.message
import java.math.BigDecimal

/**
 * Create/edit dialog for a saved location.
 *
 * The name is typed by the user and the position is read from the device, so the dialog owns no map. The address is
 * only displayed when the stored entry already carries one, nothing derives it from the coordinates.
 */
@Composable
fun SavedLocationEditorDialog(
    state: SavedLocationEditorState,
    onNameChange: (String) -> Unit,
    onSetCurrentLocation: () -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(
                    if (state.isNew) R.string.manage_locations_new_title
                    else R.string.manage_locations_edit_title
                )
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = state.name,
                    onValueChange = onNameChange,
                    label = { Text(stringResource(R.string.common_name)) },
                    singleLine = true,
                    isError = state.nameError != null,
                    supportingText = state.nameError?.let { error ->
                        { Text(error.message(R.string.noun_location)) }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                    modifier = Modifier.fillMaxWidth(),
                )

                CurrentLocationSection(state = state, onSetCurrentLocation = onSetCurrentLocation)
            }
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                enabled = state.name.isNotBlank() && !state.isLocating,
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

@Composable
private fun CurrentLocationSection(
    state: SavedLocationEditorState,
    onSetCurrentLocation: () -> Unit,
) {
    val coordinates = state.coordinates

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        MediumLabelText(
            if (coordinates != null) formatCoordinates(coordinates.latitude, coordinates.longitude)
            else stringResource(R.string.manage_locations_no_coordinates)
        )

        state.address?.takeIf { it.isNotBlank() }?.let { address -> MediumLabelText(address) }

        OutlinedButton(
            onClick = onSetCurrentLocation,
            // Reading a fix takes a while and stacks requests, so the button rests until it is done.
            enabled = !state.isLocating,
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (state.isLocating) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(
                stringResource(
                    if (state.isLocating) R.string.manage_locations_locating
                    else R.string.manage_locations_set_current_location
                )
            )
        }

        state.locationError?.let { error ->
            Text(
                text = error.message(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

/**
 * Renders the pair in the device locale, with the decimals a consumer map needs, and without grouping so the numbers
 * never grow thousands separators.
 */
@Composable
private fun formatCoordinates(latitude: Double, longitude: Double): String = stringResource(
    R.string.manage_locations_coordinates,
    BigDecimal(latitude).toDisplayString(COORDINATE_DECIMALS, groupingUsed = false),
    BigDecimal(longitude).toDisplayString(COORDINATE_DECIMALS, groupingUsed = false),
)

/**
 * Six decimals are roughly 10 cm on the ground, far beyond what a phone fix resolves.
 */
private const val COORDINATE_DECIMALS = 6

@Preview
@Composable
private fun SavedLocationEditorDialogPreview() {
    Surface(Modifier.fillMaxSize()) {
        SavedLocationEditorDialog(
            state = SavedLocationEditorState(
                name = "Shell Berlin",
                latitude = 52.52,
                longitude = 13.405,
                address = "Hauptstraße 1, 10115 Berlin"
            ),
            onNameChange = {},
            onSetCurrentLocation = {},
            onDismiss = {},
            onConfirm = {},
        )
    }

}

@Preview
@Composable
private fun SavedLocationEditorDialogLocatingPreview() {
    Surface(Modifier.fillMaxSize()) {
        SavedLocationEditorDialog(
            state = SavedLocationEditorState(name = "Shell Berlin", isLocating = true),
            onNameChange = {},
            onSetCurrentLocation = {},
            onDismiss = {},
            onConfirm = {},
        )
    }
}

@Preview
@Composable
private fun SavedLocationEditorDialogLocationErrorPreview() {
    Surface(Modifier.fillMaxSize()) {
        SavedLocationEditorDialog(
            state = SavedLocationEditorState(
                name = "Shell Berlin",
                locationError = LocationError.PERMISSION_DENIED
            ),
            onNameChange = {},
            onSetCurrentLocation = {},
            onDismiss = {},
            onConfirm = {},
        )
    }
}
