package com.gasodoapp.gasodo.feature.manage.carselect

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gasodoapp.gasodo.core.database.entity.Car
import com.gasodoapp.gasodo.core.database.repository.CarRepository
import com.gasodoapp.gasodo.core.enums.FuelType
import com.gasodoapp.gasodo.core.settings.AppSettings
import com.gasodoapp.gasodo.core.settings.SettingsRepository
import com.gasodoapp.gasodo.ui.components.catalogue.NameError
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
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

    private val _editor = MutableStateFlow<CarEditorState?>(null)
    val editor: StateFlow<CarEditorState?> = _editor.asStateFlow()

    private val _pendingDelete = MutableStateFlow<CarDeleteRequest?>(null)
    val pendingDelete: StateFlow<CarDeleteRequest?> = _pendingDelete.asStateFlow()

    /**
     * Current preferences. Read for the active car and for the single car mode flag, which decides
     * whether that selection has any effect on the rest of the app.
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

    /**
     * Turns multi car tracking on, so the active car starts scoping the event lists.
     */
    fun onEnableMultiCarMode() {
        viewModelScope.launch {
            settingsRepository.setMultiCarMode(true)
        }
    }

    fun onCreateClick() {
        _editor.value = CarEditorState()
    }

    fun onEditClick(car: Car) {
        _editor.value = CarEditorState(
            id = car.id,
            name = car.name,
            make = car.make.orEmpty(),
            model = car.model.orEmpty(),
            fuelType = car.fuelType,
            purchaseDate = car.purchaseDate,
            vin = car.vin.orEmpty(),
            licensePlate = car.licensePlate.orEmpty(),
        )
    }

    fun onEditorDismiss() {
        _editor.value = null
    }

    fun onEditorNameChange(value: String) {
        _editor.update { current ->
            // Clear a stale error as soon as the user starts fixing the name.
            current?.copy(name = value, nameError = null)
        }
    }

    fun onEditorMakeChange(value: String) {
        _editor.update { current -> current?.copy(make = value) }
    }

    fun onEditorModelChange(value: String) {
        _editor.update { current -> current?.copy(model = value) }
    }

    fun onEditorFuelTypeChange(value: FuelType?) {
        _editor.update { current -> current?.copy(fuelType = value) }
    }

    fun onEditorPurchaseDateChange(value: LocalDate?) {
        _editor.update { current -> current?.copy(purchaseDate = value) }
    }

    fun onEditorVinChange(value: String) {
        _editor.update { current -> current?.copy(vin = value) }
    }

    fun onEditorLicensePlateChange(value: String) {
        _editor.update { current -> current?.copy(licensePlate = value) }
    }

    /**
     * Validates and persists the editor contents, then closes the dialog.
     *
     * Does nothing but set [CarEditorState.nameError] when the name is blank or taken by another
     * car. The first car ever created also becomes the active one, so enabling multi car mode never
     * starts from a "no selection" state.
     */
    fun onEditorConfirm() {
        val current = _editor.value ?: return
        val name = current.name.trim()

        if (name.isBlank()) {
            _editor.value = current.copy(nameError = NameError.EMPTY)
            return
        }

        viewModelScope.launch {
            // Read the list straight from the source of truth instead of the cached state so the
            // duplicate check is correct even before the list has been rendered.
            val isDuplicate = repository.getAll().first().any { existing ->
                existing.id != current.id &&
                        existing.name.equals(name, ignoreCase = true)
            }
            if (isDuplicate) {
                _editor.value = current.copy(nameError = NameError.DUPLICATE)
                return@launch
            }

            val make = current.make.trim().ifEmpty { null }
            val model = current.model.trim().ifEmpty { null }
            val vin = current.vin.trim().ifEmpty { null }
            val licensePlate = current.licensePlate.trim().ifEmpty { null }

            val id = current.id
            if (id == null) {
                // The id is generated by the entity, so it has to be read back before inserting.
                val car = Car(
                    name = name,
                    make = make,
                    model = model,
                    fuelType = current.fuelType,
                    purchaseDate = current.purchaseDate,
                    vin = vin,
                    licensePlate = licensePlate,
                )
                repository.insert(car)

                if (settings.value.selectedCarId == null) {
                    settingsRepository.setSelectedCarId(car.id)
                }
            } else {
                val existing = repository.getById(id) ?: return@launch
                repository.update(
                    existing.copy(
                        name = name,
                        make = make,
                        model = model,
                        fuelType = current.fuelType,
                        purchaseDate = current.purchaseDate,
                        vin = vin,
                        licensePlate = licensePlate,
                    )
                )
            }
            _editor.value = null
        }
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
     * The selection is cleared first when it points at the deleted car, so no event list is left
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
                settingsRepository.setSelectedCarId(null)
            }
            repository.delete(target)
        }
    }
}
