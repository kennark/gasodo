package com.gasodoapp.gasodo.feature.manage.carselect

import com.gasodoapp.gasodo.core.database.entity.Car
import com.gasodoapp.gasodo.core.enums.FuelType
import com.gasodoapp.gasodo.ui.components.catalogue.NameError
import java.time.LocalDate
import java.util.UUID

/**
 * State of the create/edit dialog of the car screen.
 *
 * Every attribute except [name] is optional, mirroring [Car]: the text fields hold empty strings
 * instead of `null` because that is what an `OutlinedTextField` needs, and the ViewModel maps them
 * back to `null` when saving.
 *
 * @property id identifier of the edited car, or `null` when a new car is being created.
 */
data class CarEditorState(
    val id: UUID? = null,
    val name: String = "",
    val nameError: NameError? = null,
    val make: String = "",
    val model: String = "",
    val fuelType: FuelType? = null,
    val purchaseDate: LocalDate? = null,
    val vin: String = "",
    val licensePlate: String = "",
) {
    val isNew: Boolean
        get() = id == null
}

/**
 * A delete request waiting for confirmation.
 *
 * @property usageCount number of events belonging to the car, or `null` while it is still being
 * looked up.
 * @property clearsSelection whether the car is the active one, in which case deleting it leaves the
 * app without a selection. The confirmation dialog says so before the user commits.
 */
data class CarDeleteRequest(
    val target: Car,
    val usageCount: Int? = null,
    val clearsSelection: Boolean = false,
)
