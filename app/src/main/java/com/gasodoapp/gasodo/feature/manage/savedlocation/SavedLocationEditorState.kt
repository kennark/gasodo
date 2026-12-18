package com.gasodoapp.gasodo.feature.manage.savedlocation

import com.gasodoapp.gasodo.core.location.Coordinates
import com.gasodoapp.gasodo.core.location.LocationError
import com.gasodoapp.gasodo.ui.components.catalogue.NameError
import java.util.UUID

/**
 * State of the create/edit dialog of the saved location screen.
 *
 * @property id identifier of the edited location, or `null` when a new location is being created.
 * @property latitude current latitude of the edited location, kept untouched until the current position is read.
 * @property longitude current longitude of the edited location, kept untouched until the current position is read.
 * @property address current address of the edited location. Only carried over from stored data, the app never derives
 * one from the coordinates.
 * @property isLocating whether a position request is in flight, used to disable the button and show a spinner.
 * @property locationError reason why the last position request failed, or `null` when it succeeded or was never run.
 */
data class SavedLocationEditorState(
    val id: UUID? = null,
    val name: String = "",
    val nameError: NameError? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val address: String? = null,
    val isLocating: Boolean = false,
    val locationError: LocationError? = null,
) {
    val isNew: Boolean
        get() = id == null

    /**
     * Position of the edited location, or `null` while it has none.
     */
    val coordinates: Coordinates?
        get() = if (latitude != null && longitude != null) Coordinates(
            latitude,
            longitude
        ) else null
}
