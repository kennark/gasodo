package com.gasodoapp.gasodo.feature.mainscreen.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gasodoapp.gasodo.core.database.repository.CarRepository
import com.gasodoapp.gasodo.core.settings.SettingsRepository
import com.gasodoapp.gasodo.ui.components.car.CarEditorStateHolder
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/**
 * State the main screen has to know before it renders anything: whether there is a car at all, and
 * the dialog of the car that has to be created while there is none.
 *
 * Every page of the main screen lists the events of a car, so without one there is nothing to show
 * and no event that could be added. The screen gates its whole scaffold, including the bottom
 * navigation bar and the add event button, on [hasCars] instead of rendering a dead end.
 */
@HiltViewModel
class MainScreenViewModel @Inject constructor(
    carRepository: CarRepository,
    settingsRepository: SettingsRepository,
) : ViewModel() {

    /**
     * Whether a car exists, or `null` while the car table is still being read.
     *
     * Kept hot with [SharingStarted.Eagerly] so returning from a child destination does not reset
     * the value to `null` and flash the empty loading surface over the pages the user came back to.
     */
    val hasCars: StateFlow<Boolean?> =
        carRepository.getAll()
            .map { cars -> cars.isNotEmpty() }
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
}
