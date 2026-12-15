package com.gasodoapp.gasodo.feature.mainscreen.navigation

import com.gasodoapp.gasodo.core.database.entity.Car
import java.util.UUID

/**
 * Everything the main screen has to know before it renders anything: which cars exist and which of
 * them the app currently shows events for.
 *
 * Every page of the main screen lists the events of one car, so both a missing car and a missing
 * selection leave the pages, the bottom navigation bar and the add event button with nothing to
 * offer.
 *
 * @param cars every known car, offered by [FirstCarScreen] as long as none of them is active.
 * @param selectedCarId id of the car the app shows events for, or `null` while none is picked.
 */
data class MainScreenState(
    val cars: List<Car> = emptyList(),
    val selectedCarId: UUID? = null,
) {

    /**
     * Whether the pages can render, which needs a stored car *and* one of them being the active one.
     *
     * `false` covers both the fresh installation that never had a car and the one whose last car was
     * deleted or whose selection was cleared, so [FirstCarScreen] can ask for what is missing in
     * either case.
     */
    val hasActiveCar: Boolean
        get() = cars.isNotEmpty() && selectedCarId != null
}
