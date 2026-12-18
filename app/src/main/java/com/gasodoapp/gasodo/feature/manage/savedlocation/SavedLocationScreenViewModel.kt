package com.gasodoapp.gasodo.feature.manage.savedlocation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gasodoapp.gasodo.core.database.entity.SavedLocation
import com.gasodoapp.gasodo.core.database.repository.SavedLocationRepository
import com.gasodoapp.gasodo.core.location.CurrentLocationResult
import com.gasodoapp.gasodo.core.location.LocationError
import com.gasodoapp.gasodo.core.location.LocationProvider
import com.gasodoapp.gasodo.ui.components.catalogue.NameError
import com.gasodoapp.gasodo.ui.components.catalogue.PendingCatalogueDelete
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
import javax.inject.Inject

/**
 * Manages the user defined [SavedLocation] catalogue: listing, filtering, creating, editing and deleting.
 */
@HiltViewModel
class SavedLocationScreenViewModel @Inject constructor(
    private val repository: SavedLocationRepository,
    private val locationProvider: LocationProvider,
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _editor = MutableStateFlow<SavedLocationEditorState?>(null)
    val editor: StateFlow<SavedLocationEditorState?> = _editor.asStateFlow()

    private val _pendingDelete = MutableStateFlow<PendingCatalogueDelete<SavedLocation>?>(null)
    val pendingDelete: StateFlow<PendingCatalogueDelete<SavedLocation>?> =
        _pendingDelete.asStateFlow()

    /**
     * Bumped every time the editor is opened or closed.
     *
     * Reading the position takes long enough for the user to dismiss the dialog and open another one, so a late fix is
     * only applied when the editor it was requested for is still the open one.
     */
    private var editorSession = 0

    /**
     * Every known location, kept hot because [onEditorConfirm] validates new names against it regardless of whether
     * the list is currently on screen.
     */
    private val allLocations: StateFlow<List<SavedLocation>> =
        repository.getAll()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.Eagerly,
                initialValue = emptyList(),
            )

    /**
     * Locations matching [searchQuery], ordered alphabetically and case insensitively.
     */
    val visibleLocations: StateFlow<List<SavedLocation>> =
        combine(allLocations, _searchQuery) { items, query ->
            items.asSequence()
                .filter { it.name.contains(query, ignoreCase = true) }
                .sortedBy { it.name.lowercase() }
                .toList()
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    fun onSearchQueryChange(value: String) {
        _searchQuery.value = value
    }

    fun onCreateClick() {
        editorSession++
        _editor.value = SavedLocationEditorState()
    }

    fun onEditClick(item: SavedLocation) {
        editorSession++
        _editor.value = SavedLocationEditorState(
            id = item.id,
            name = item.name,
            latitude = item.latitude,
            longitude = item.longitude,
            address = item.address
        )
    }

    fun onEditorDismiss() {
        editorSession++
        _editor.value = null
    }

    fun onEditorNameChange(value: String) {
        _editor.update { current ->
            // Clear a stale error as soon as the user starts fixing the name.
            current?.copy(name = value, nameError = null)
        }
    }

    /**
     * Reads the current position and stores it in the editor.
     *
     * The permission is not checked here: the dialog grants it before calling this, and the provider reports a missing
     * one as [CurrentLocationResult.Unavailable].
     */
    fun onSetCurrentLocationClick() {
        val current = _editor.value ?: return
        // Ignore repeated taps while the previous request is still running.
        if (current.isLocating) return

        val session = editorSession
        _editor.value = current.copy(isLocating = true, locationError = null)

        viewModelScope.launch {
            val result = locationProvider.getCurrentLocation()
            // The dialog may have been dismissed, saved or reopened in the meantime.
            if (session != editorSession) return@launch

            val coordinates = result.coordinatesOrNull()
            _editor.update { editor ->
                editor?.copy(
                    isLocating = false,
                    latitude = coordinates?.latitude ?: editor.latitude,
                    longitude = coordinates?.longitude ?: editor.longitude,
                    locationError = result.toLocationError(),
                )
            }
        }
    }

    /**
     * Reports a permission the user refused to grant, so the dialog can explain why nothing happens.
     */
    fun onLocationPermissionDenied() {
        _editor.update { current ->
            current?.copy(isLocating = false, locationError = LocationError.PERMISSION_DENIED)
        }
    }

    private fun CurrentLocationResult.coordinatesOrNull() =
        (this as? CurrentLocationResult.Success)?.coordinates

    private fun CurrentLocationResult.toLocationError(): LocationError? = when (this) {
        is CurrentLocationResult.Success -> null
        CurrentLocationResult.ServicesDisabled -> LocationError.SERVICES_DISABLED
        CurrentLocationResult.Unavailable -> LocationError.UNAVAILABLE
    }

    /**
     * Validates and persists the editor contents, then closes the dialog.
     *
     * Does nothing but set [SavedLocationEditorState.nameError] when the name is blank or taken by another entry.
     * Coordinates and address are written as they are in the editor, which is where the current position lands.
     */
    fun onEditorConfirm() {
        val current = _editor.value ?: return
        val name = current.name.trim()

        if (name.isBlank()) {
            _editor.value = current.copy(nameError = NameError.EMPTY)
            return
        }

        viewModelScope.launch {
            // Read the list straight from the source of truth instead of the cached state so the duplicate check is
            // correct even before the list has been rendered.
            val isDuplicate = repository.getAll().first().any { existing ->
                existing.id != current.id && existing.name.equals(name, ignoreCase = true)
            }
            if (isDuplicate) {
                _editor.value = current.copy(nameError = NameError.DUPLICATE)
                return@launch
            }

            val id = current.id
            if (id == null) {
                repository.insert(
                    SavedLocation(
                        name = name,
                        latitude = current.latitude,
                        longitude = current.longitude,
                        address = current.address,
                    )
                )
            } else {
                val existing = repository.getById(id) ?: return@launch
                repository.update(
                    existing.copy(
                        name = name,
                        latitude = current.latitude,
                        longitude = current.longitude,
                        address = current.address,
                    )
                )
            }
            editorSession++
            _editor.value = null
        }
    }

    /**
     * Opens the delete confirmation dialog. The usage count is resolved asynchronously so the user can be warned that
     * past events will lose this location.
     */
    fun onDeleteClick(item: SavedLocation) {
        _pendingDelete.value = PendingCatalogueDelete(target = item, usageCount = null)

        viewModelScope.launch {
            val count = repository.countUsage(item.id)
            _pendingDelete.update { current ->
                // Only fill in the count if the same item is still pending.
                if (current?.target?.id == item.id) current.copy(usageCount = count) else current
            }
        }
    }

    fun onDeleteDismiss() {
        _pendingDelete.value = null
    }

    /**
     * Deletes [target] and closes the confirmation dialog.
     *
     * The target is passed in rather than read from [pendingDelete] because the confirm button of
     * [com.gasodoapp.gasodo.ui.components.DeleteDialog] dismisses the dialog before confirming, which clears
     * [pendingDelete] first.
     */
    fun onDeleteConfirm(target: SavedLocation) {
        _pendingDelete.value = null

        viewModelScope.launch {
            repository.delete(target)
        }
    }
}
