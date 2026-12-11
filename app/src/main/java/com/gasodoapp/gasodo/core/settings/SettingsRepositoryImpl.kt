package com.gasodoapp.gasodo.core.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import com.gasodoapp.gasodo.core.enums.DefaultTimePeriod
import com.gasodoapp.gasodo.core.enums.ThemeMode
import com.gasodoapp.gasodo.core.enums.units.Currency
import com.gasodoapp.gasodo.core.enums.units.Distance
import com.gasodoapp.gasodo.core.enums.units.FuelConsumption
import com.gasodoapp.gasodo.core.enums.units.Liquid
import com.gasodoapp.gasodo.core.settings.SettingsRepositoryKeys.CURRENCY_SYMBOL_KEY
import com.gasodoapp.gasodo.core.settings.SettingsRepositoryKeys.DISTANCE_UNIT_KEY
import com.gasodoapp.gasodo.core.settings.SettingsRepositoryKeys.DYNAMIC_THEME_KEY
import com.gasodoapp.gasodo.core.settings.SettingsRepositoryKeys.FUEL_CONSUMPTION_KEY
import com.gasodoapp.gasodo.core.settings.SettingsRepositoryKeys.LIQUID_UNIT_KEY
import com.gasodoapp.gasodo.core.settings.SettingsRepositoryKeys.ONBOARDING_COMPLETED_KEY
import com.gasodoapp.gasodo.core.settings.SettingsRepositoryKeys.OVERVIEW_DEFAULT_TIME_PERIOD_KEY
import com.gasodoapp.gasodo.core.settings.SettingsRepositoryKeys.SELECTED_CAR_ID_KEY
import com.gasodoapp.gasodo.core.settings.SettingsRepositoryKeys.THEME_MODE_KEY
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.io.IOException
import java.util.UUID
import javax.inject.Inject

/**
 * Implementation of [SettingsRepository] backed by Preferences DataStore.
 */
class SettingsRepositoryImpl @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) : SettingsRepository {

    override val settings: Flow<AppSettings> =
        readablePreferences()
            .map { preferences ->
                AppSettings(
                    themeMode = ThemeMode.fromName(preferences[THEME_MODE_KEY]),
                    useDynamicTheme = preferences[DYNAMIC_THEME_KEY] ?: true,
                    overviewDefaultTimePeriod = DefaultTimePeriod.fromName(
                        preferences[OVERVIEW_DEFAULT_TIME_PERIOD_KEY]
                    ),
                    selectedCarId = preferences[SELECTED_CAR_ID_KEY].toUuidOrNull(),
                )
            }

    override val units: Flow<Units> =
        readablePreferences()
            .map { preferences ->
                Units(
                    distance = Distance.fromName(preferences[DISTANCE_UNIT_KEY]),
                    liquid = Liquid.fromName(preferences[LIQUID_UNIT_KEY]),
                    currency = Currency.fromName(preferences[CURRENCY_SYMBOL_KEY]),
                    fuelConsumption = FuelConsumption.fromName(preferences[FUEL_CONSUMPTION_KEY])
                )
            }

    override val onboardingCompleted: Flow<Boolean> =
        readablePreferences()
            // Absent means "never ran", which reads the same as not completed yet.
            .map { preferences -> preferences[ONBOARDING_COMPLETED_KEY] ?: false }
            .distinctUntilChanged()

    override suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { preferences ->
            preferences[THEME_MODE_KEY] = mode.name
        }
    }

    override suspend fun setDynamicTheme(dynamic: Boolean) {
        dataStore.edit { preferences ->
            preferences[DYNAMIC_THEME_KEY] = dynamic
        }
    }

    override suspend fun setOverviewDefaultTimePeriod(period: DefaultTimePeriod) {
        dataStore.edit { preferences ->
            preferences[OVERVIEW_DEFAULT_TIME_PERIOD_KEY] = period.name
        }
    }

    override suspend fun setDistanceUnit(unit: Distance) {
        dataStore.edit { preferences ->
            preferences[DISTANCE_UNIT_KEY] = unit.name
        }
    }

    override suspend fun setLiquidUnit(unit: Liquid) {
        dataStore.edit { preferences ->
            preferences[LIQUID_UNIT_KEY] = unit.name
        }
    }

    override suspend fun setCurrencySymbol(symbol: Currency) {
        dataStore.edit { preferences ->
            preferences[CURRENCY_SYMBOL_KEY] = symbol.name
        }
    }

    override suspend fun setFuelConsumption(unit: FuelConsumption) {
        dataStore.edit { preferences ->
            preferences[FUEL_CONSUMPTION_KEY] = unit.name
        }
    }

    override suspend fun setSelectedCarId(id: UUID?) {
        dataStore.edit { preferences ->
            // Clearing removes the key instead of storing an empty string, so "never selected"
            // and "selection cleared" read identically and `toUuidOrNull` has one less case.
            if (id == null) {
                preferences.remove(SELECTED_CAR_ID_KEY)
            } else {
                preferences[SELECTED_CAR_ID_KEY] = id.toString()
            }
        }
    }

    override suspend fun setOnboardingCompleted(completed: Boolean) {
        dataStore.edit { preferences ->
            preferences[ONBOARDING_COMPLETED_KEY] = completed
        }
    }

    /**
     * Parses a stored car id, returning `null` when the key is absent or its value is not a UUID.
     *
     * The second case can only happen after a hand edited preferences file or a downgrade, and a
     * corrupt value must not crash the app, so it is treated the same as no selection at all.
     */
    private fun String?.toUuidOrNull(): UUID? =
        this?.let { value -> runCatching { UUID.fromString(value) }.getOrNull() }

    /**
     * Raw preferences, with unreadable files replaced by an empty set.
     *
     * A corrupt or unreadable file must not crash the app, falling back to the defaults lets every
     * `map` below resolve its own default through the enum `fromName` helpers.
     */
    private fun readablePreferences(): Flow<Preferences> =
        dataStore.data
            .catch { error ->
                if (error is IOException) emit(emptyPreferences()) else throw error
            }
}
