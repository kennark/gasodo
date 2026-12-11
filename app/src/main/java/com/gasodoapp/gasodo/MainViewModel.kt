package com.gasodoapp.gasodo

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gasodoapp.gasodo.core.database.repository.CarRepository
import com.gasodoapp.gasodo.core.enums.ThemeMode
import com.gasodoapp.gasodo.core.settings.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/**
 * Exposes the state that has to be known before the UI tree is composed: the theme preferences and
 * whether the first run onboarding still has to be shown.
 */
@HiltViewModel
class MainViewModel @Inject constructor(
    settingsRepository: SettingsRepository,
    carRepository: CarRepository,
) : ViewModel() {

    /**
     * Stored theme choice.
     *
     * Resolving [ThemeMode.SYSTEM] to the actual device setting is left to the composable, because
     * `isSystemInDarkTheme()` has to be read there to react to configuration changes.
     */
    val themeMode: StateFlow<ThemeMode> =
        settingsRepository.settings
            .map { it.themeMode }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.Eagerly,
                initialValue = ThemeMode.SYSTEM,
            )

    /**
     * Stored choice between the Material You wallpaper colours and the app's own colour scheme.
     *
     * Defaults to `true`, so installations that never touched the new setting keep the palette
     * they had before it existed. Whether the platform can actually serve wallpaper colours is
     * checked in [com.gasodoapp.gasodo.ui.theme.GasodoTheme], not here.
     */
    val useDynamicTheme: StateFlow<Boolean> =
        settingsRepository.settings
            .map { it.useDynamicTheme }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.Eagerly,
                initialValue = true
            )

    /**
     * Whether the app has to open on the onboarding flow, or `null` while the stored preferences
     * and the car list are still being read.
     *
     * A car existing counts as "already onboarded": those installations predate the
     * `onboarding_completed` flag and must not be sent through the flow by an update. Once the flow
     * has been finished the flag is written, which is also what keeps onboarding from
     * reappearing when a user deletes every car later on.
     */
    val onboardingRequired: StateFlow<Boolean?> =
        combine(
            settingsRepository.onboardingCompleted,
            carRepository.getAll().map { cars -> cars.isNotEmpty() }.distinctUntilChanged(),
        ) { completed, hasCars ->
            !completed && !hasCars
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = null,
        )
}
