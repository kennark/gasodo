package com.gasodoapp.gasodo.ui.components.car

import com.gasodoapp.gasodo.core.database.entity.Car
import com.gasodoapp.gasodo.core.enums.FuelType
import com.gasodoapp.gasodo.ui.components.catalogue.NameError
import java.time.LocalDate
import java.util.UUID

/**
 * State of the create/edit dialog of a car.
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
