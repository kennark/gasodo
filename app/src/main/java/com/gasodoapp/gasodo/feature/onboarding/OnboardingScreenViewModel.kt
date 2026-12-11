package com.gasodoapp.gasodo.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gasodoapp.gasodo.core.database.entity.Car
import com.gasodoapp.gasodo.core.database.repository.CarRepository
import com.gasodoapp.gasodo.core.enums.units.Currency
import com.gasodoapp.gasodo.core.enums.units.Distance
import com.gasodoapp.gasodo.core.enums.units.FuelConsumption
import com.gasodoapp.gasodo.core.enums.units.Liquid
import com.gasodoapp.gasodo.core.settings.SettingsRepository
import com.gasodoapp.gasodo.core.settings.Units
import com.gasodoapp.gasodo.ui.components.car.CarEditorStateHolder
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * First run onboarding: the unit preferences and the first car.
 *
 * The stage the user is on is not part of this state on purpose. It lives in the pager state of
 * [OnboardingScreen], which survives configuration changes on its own, so a swipe and the buttons
 * can never disagree about where the user is.
 *
 * Unit changes are stored as they are made, exactly like the settings screen, so the flow has no
 * separate "save" step: leaving it any way, like process death, keeps the picks.
 */
@HiltViewModel
class OnboardingScreenViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    carRepository: CarRepository,
) : ViewModel() {

    /**
     * Current unit preferences, defaulting to the stored defaults until the first read finishes.
     */
    val units: StateFlow<Units> =
        settingsRepository.units
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = Units(),
            )

    /**
     * The car the app logs events for, or `null` while none exists.
     *
     * Onboarding runs before the app has more than one car, so the first one is also the relevant
     * one. [CarEditorStateHolder] already makes it the active car when it is created.
     */
    val firstCar: StateFlow<Car?> =
        carRepository.getAll()
            .map { cars -> cars.firstOrNull() }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = null,
            )

    /**
     * Dialog state of the "add car" action, shared with the car catalogue.
     */
    val carEditor: CarEditorStateHolder = CarEditorStateHolder(
        scope = viewModelScope,
        carRepository = carRepository,
        settingsRepository = settingsRepository,
    )

    /**
     * Guards [onFinish] against a double tap firing the completion twice.
     */
    private var finishing = false

    /**
     * Applies the three units of [preset] at once. Unknown presets do nothing.
     */
    fun onPresetSelected(preset: UnitPreset) {
        val updated = preset.applyTo(units.value)
        viewModelScope.launch {
            settingsRepository.setDistanceUnit(updated.distance)
            settingsRepository.setLiquidUnit(updated.liquid)
            settingsRepository.setFuelConsumption(updated.fuelConsumption)
        }
    }

    /**
     * Stores the unit distances and mileage are shown in.
     */
    fun onDistanceUnitChange(unit: Distance) {
        viewModelScope.launch {
            settingsRepository.setDistanceUnit(unit)
        }
    }

    /**
     * Stores the unit fuel volumes are shown in.
     */
    fun onLiquidUnitChange(unit: Liquid) {
        viewModelScope.launch {
            settingsRepository.setLiquidUnit(unit)
        }
    }

    /**
     * Stores the currency prices and totals are shown in.
     */
    fun onCurrencyChange(symbol: Currency) {
        viewModelScope.launch {
            settingsRepository.setCurrencySymbol(symbol)
        }
    }

    /**
     * Stores the ratio fuel consumption is presented as.
     */
    fun onFuelConsumptionUnitChange(unit: FuelConsumption) {
        viewModelScope.launch {
            settingsRepository.setFuelConsumption(unit)
        }
    }

    /**
     * Marks the flow as done, and then invokes [onComplete].
     *
     * The callback runs after the flag is stored, so a navigation triggered by it cannot outrun the
     * write and show onboarding again after a restart.
     */
    fun onFinish(onComplete: () -> Unit) {
        if (finishing) return
        finishing = true

        viewModelScope.launch {
            settingsRepository.setOnboardingCompleted(true)
            onComplete()
        }
    }
}
