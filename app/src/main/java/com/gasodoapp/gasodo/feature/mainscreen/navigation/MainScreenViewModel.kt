package com.gasodoapp.gasodo.feature.mainscreen.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gasodoapp.gasodo.core.database.entity.Car
import com.gasodoapp.gasodo.core.database.repository.CarRepository
import com.gasodoapp.gasodo.core.settings.SettingsRepository
import com.gasodoapp.gasodo.core.settings.selectedCarIdFlow
import com.gasodoapp.gasodo.ui.components.car.CarEditorStateHolder
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * State the main screen has to know before it renders anything: which cars exist, which of them is
 * the active one, and the dialog of the car that has to be created while there is none.
 *
 * Every page of the main screen lists the events of a car, so without a car - or without one of the
 * stored cars being selected - there is nothing to show and no event that could be added. The screen
 * gates its whole scaffold, including the bottom navigation bar and the add event button, on
 * [MainScreenState.hasActiveCar] instead of rendering a dead end.
 */
@HiltViewModel
class MainScreenViewModel @Inject constructor(
    carRepository: CarRepository,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    /**
     * The cars of the app together with the stored selection, or `null` while either is still being
     * read.
     *
     * The selection is a stored preference, so it is read through [selectedCarIdFlow] rather than
     * derived from the car table. Both sources are needed at once: cars alone cannot tell whether an
     * active one was picked, and a selection alone cannot be offered as a list to pick from.
     *
     * Kept hot with [SharingStarted.Eagerly] so returning from a child destination does not reset
     * the value to `null` and flash the empty loading surface over the pages the user came back to.
     */
    val state: StateFlow<MainScreenState?> =
        combine(
            carRepository.getAll(),
            settingsRepository.selectedCarIdFlow,
        ) { cars, selectedCarId ->
            MainScreenState(cars = cars, selectedCarId = selectedCarId)
        }
            .distinctUntilChanged()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.Eagerly,
                initialValue = null,
            )

    /**
     * Dialog state of the first car the main screen offers to create. Shared with the onboarding
     * flow and the car catalogue through [CarEditorStateHolder], so the validation, the name
     * uniqueness check and the "the first car becomes the active car" rule exist exactly once.
     */
    val carEditor: CarEditorStateHolder = CarEditorStateHolder(
        scope = viewModelScope,
        carRepository = carRepository,
        settingsRepository = settingsRepository,
    )

    /**
     * Makes [car] the car the app shows events for, which is also what closes [FirstCarScreen] once
     * [state] catches up.
     *
     * Selecting the car that is already active does nothing, matching the car catalogue.
     */
    fun onCarSelected(car: Car) {
        if (state.value?.selectedCarId == car.id) return

        viewModelScope.launch {
            settingsRepository.setSelectedCarId(car.id)
        }
    }
}
