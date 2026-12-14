package com.gasodoapp.gasodo.feature.manage.carselect

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gasodoapp.gasodo.core.database.entity.Car
import com.gasodoapp.gasodo.core.database.repository.CarRepository
import com.gasodoapp.gasodo.core.enums.FuelType
import com.gasodoapp.gasodo.core.settings.AppSettings
import com.gasodoapp.gasodo.core.settings.SettingsRepository
import com.gasodoapp.gasodo.ui.components.car.CarEditorState
import com.gasodoapp.gasodo.ui.components.car.CarEditorStateHolder
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

/**
 * Manages the [Car] catalogue: listing, filtering, creating, editing, deleting and picking the car
 * the rest of the app shows events for.
 *
 * The selection itself is a stored preference, so it goes through [SettingsRepository] rather than
 * the car table; every event and statistics query reads it back through
 * [com.gasodoapp.gasodo.core.settings.eventCarId].
 */
@HiltViewModel
class CarSelectScreenViewModel @Inject constructor(
    private val repository: CarRepository,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    /**
     * Dialog state. Shared with the onboarding flow through [CarEditorStateHolder], so creating a
     * car behaves the same wherever it is offered.
     */
    private val carEditor = CarEditorStateHolder(
        scope = viewModelScope,
        carRepository = repository,
        settingsRepository = settingsRepository,
    )

    val editor: StateFlow<CarEditorState?> = carEditor.state

    private val _pendingDelete = MutableStateFlow<CarDeleteRequest?>(null)
    val pendingDelete: StateFlow<CarDeleteRequest?> = _pendingDelete.asStateFlow()

    /**
     * Current preferences. Read for the active car.
     */
    val settings: StateFlow<AppSettings> =
        settingsRepository.settings
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = AppSettings(),
            )

    /**
     * Every known car, kept hot because [onEditorConfirm] validates new names against it regardless
     * of whether the list is currently on screen.
     */
    private val allCars: StateFlow<List<Car>> =
        repository.getAll()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.Eagerly,
                initialValue = emptyList(),
            )

    /**
     * Cars matching [searchQuery], ordered alphabetically and case insensitively.
     */
    val visibleCars: StateFlow<List<Car>> =
        combine(allCars, _searchQuery) { items, query ->
            items.asSequence()
                .filter { it.name.contains(query, ignoreCase = true) }
                .sortedBy { it.name.lowercase() }
                .toList()
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    /**
     * Name of the active car, or `null` while nothing is selected or the selected id no longer
     * exists.
     *
     * Resolved from the full car list rather than [visibleCars] so typing in the search field does
     * not blank out the header.
     */
    val activeCarName: StateFlow<String?> =
        combine(allCars, settings) { cars, current ->
            cars.firstOrNull { it.id == current.selectedCarId }?.name
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null,
        )

    fun onSearchQueryChange(value: String) {
        _searchQuery.value = value
    }

    /**
     * Makes [car] the car the app shows events for. Selecting the active car again does nothing.
     */
    fun onSelectClick(car: Car) {
        if (settings.value.selectedCarId == car.id) return

        viewModelScope.launch {
            settingsRepository.setSelectedCarId(car.id)
        }
    }

    fun onCreateClick() {
        carEditor.startNew()
    }

    fun onEditClick(car: Car) {
        carEditor.startEdit(car)
    }

    fun onEditorDismiss() {
        carEditor.dismiss()
    }

    fun onEditorNameChange(value: String) {
        carEditor.onNameChange(value)
    }

    fun onEditorMakeChange(value: String) {
        carEditor.onMakeChange(value)
    }

    fun onEditorModelChange(value: String) {
        carEditor.onModelChange(value)
    }

    fun onEditorFuelTypeChange(value: FuelType?) {
        carEditor.onFuelTypeChange(value)
    }

    fun onEditorPurchaseDateChange(value: LocalDate?) {
        carEditor.onPurchaseDateChange(value)
    }

    fun onEditorVinChange(value: String) {
        carEditor.onVinChange(value)
    }

    fun onEditorLicensePlateChange(value: String) {
        carEditor.onLicensePlateChange(value)
    }

    /**
     * Validates and persists the editor contents, then closes the dialog. A first car also becomes
     * the active one, which both live in [CarEditorStateHolder].
     */
    fun onEditorConfirm() {
        carEditor.confirm()
    }

    /**
     * Opens the delete confirmation dialog. The usage count is resolved asynchronously so the user
     * can be warned that the events of the car are deleted with it.
     */
    fun onDeleteClick(car: Car) {
        _pendingDelete.value = CarDeleteRequest(
            target = car,
            usageCount = null,
            clearsSelection = settings.value.selectedCarId == car.id,
        )

        viewModelScope.launch {
            val count = repository.countUsage(car.id)
            _pendingDelete.update { current ->
                // Only fill in the count if the same car is still pending.
                if (current?.target?.id == car.id) current.copy(usageCount = count) else current
            }
        }
    }

    fun onDeleteDismiss() {
        _pendingDelete.value = null
    }

    /**
     * Deletes [target] and closes the confirmation dialog.
     *
     * The selection is updated to the next car, if it points at the deleted car, so no event list is left
     * filtering on an id that no longer exists.
     *
     * The target is passed in rather than read from [pendingDelete] because the confirm button of
     * [com.gasodoapp.gasodo.ui.components.DeleteDialog] dismisses the dialog before confirming,
     * which clears [pendingDelete] first.
     */
    fun onDeleteConfirm(target: Car) {
        _pendingDelete.value = null

        viewModelScope.launch {
            if (settings.value.selectedCarId == target.id) {
                settingsRepository.setSelectedCarId(repository.getNext(target.id)?.id)
            }
            repository.delete(target)
        }
    }
}
