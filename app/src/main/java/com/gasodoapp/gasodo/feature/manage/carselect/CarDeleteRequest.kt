package com.gasodoapp.gasodo.feature.manage.carselect

import com.gasodoapp.gasodo.core.database.entity.Car

/**
 * A delete request waiting for confirmation.
 *
 * @property usageCount number of events belonging to the car, or `null` while it is still being
 * looked up.
 * @property clearsSelection whether the car is the active one, in which case deleting it moves the
 * selection to the next car of the catalogue, or clears it when no car is left. The confirmation
 * dialog says so before the user commits.
 */
data class CarDeleteRequest(
    val target: Car,
    val usageCount: Int? = null,
    val clearsSelection: Boolean = false,
)
