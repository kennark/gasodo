package com.gasodoapp.gasodo.core.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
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
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.util.UUID

/**
 * Unit tests for [SettingsRepositoryImpl].
 * Tests run against a real [Preferences] data store backed by a temporary file.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class SettingsRepositoryImplTest {

    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private lateinit var dataStore: DataStore<Preferences>
    private lateinit var repository: SettingsRepository

    @Before
    fun setup() {
        dataStore = PreferenceDataStoreFactory.create(
            scope = TestScope(UnconfinedTestDispatcher()),
            produceFile = { temporaryFolder.newFile("settings.preferences_pb") }
        )
        repository = SettingsRepositoryImpl(dataStore)
    }

    @Test
    fun `theme mode defaults to SYSTEM`() = runTest {
        // Act
        val settings = repository.settings.first()

        // Assert
        assertThat(settings.themeMode).isEqualTo(ThemeMode.SYSTEM)
    }

    @Test
    fun `setThemeMode DARK is emitted by the settings flow`() = runTest {
        // Act
        repository.setThemeMode(ThemeMode.DARK)
        val settings = repository.settings.first()

        // Assert
        assertThat(settings.themeMode).isEqualTo(ThemeMode.DARK)
    }

    @Test
    fun `setThemeMode LIGHT is emitted by the settings flow`() = runTest {
        // Act
        repository.setThemeMode(ThemeMode.LIGHT)
        val settings = repository.settings.first()

        // Assert
        assertThat(settings.themeMode).isEqualTo(ThemeMode.LIGHT)
    }

    @Test
    fun `setThemeMode overwrites the previously stored value`() = runTest {
        // Act
        repository.setThemeMode(ThemeMode.DARK)
        repository.setThemeMode(ThemeMode.LIGHT)
        val settings = repository.settings.first()

        // Assert
        assertThat(settings.themeMode).isEqualTo(ThemeMode.LIGHT)
    }

    @Test
    fun `setThemeMode SYSTEM is stored like any other mode`() = runTest {
        // Act
        repository.setThemeMode(ThemeMode.DARK)
        repository.setThemeMode(ThemeMode.SYSTEM)
        val settings = repository.settings.first()

        // Assert
        assertThat(settings.themeMode).isEqualTo(ThemeMode.SYSTEM)
    }

    @Test
    fun `an unknown stored value falls back to SYSTEM`() = runTest {
        // Arrange
        dataStore.edit { preferences ->
            preferences[THEME_MODE_KEY] = "SEPIA"
        }

        // Act
        val settings = repository.settings.first()

        // Assert
        assertThat(settings.themeMode).isEqualTo(ThemeMode.SYSTEM)
    }

    @Test
    fun `dynamic theme defaults to enabled`() = runTest {
        // Act
        val settings = repository.settings.first()

        // Assert
        assertThat(settings.useDynamicTheme).isTrue()
    }

    @Test
    fun `setDynamicTheme false is emitted by the settings flow`() = runTest {
        // Act
        repository.setDynamicTheme(false)
        val settings = repository.settings.first()

        // Assert
        assertThat(settings.useDynamicTheme).isFalse()
    }

    @Test
    fun `setDynamicTheme overwrites the previously stored value`() = runTest {
        // Act
        repository.setDynamicTheme(false)
        repository.setDynamicTheme(true)
        val settings = repository.settings.first()

        // Assert
        assertThat(settings.useDynamicTheme).isTrue()
    }

    /**
     * The two appearance settings are stored under separate keys, so toggling one must leave the
     * other alone.
     */
    @Test
    fun `storing the dynamic theme does not change the theme mode`() = runTest {
        // Act
        repository.setThemeMode(ThemeMode.DARK)
        repository.setDynamicTheme(false)
        val settings = repository.settings.first()

        // Assert
        assertThat(settings.themeMode).isEqualTo(ThemeMode.DARK)
        assertThat(settings.useDynamicTheme).isFalse()
    }

    @Test
    fun `storing the theme mode does not change the dynamic theme`() = runTest {
        // Act
        repository.setDynamicTheme(false)
        repository.setThemeMode(ThemeMode.LIGHT)
        val settings = repository.settings.first()

        // Assert
        assertThat(settings.themeMode).isEqualTo(ThemeMode.LIGHT)
        assertThat(settings.useDynamicTheme).isFalse()
    }

    /**
     * Covers preferences written before the dynamic theme existed, where the key is simply absent.
     */
    @Test
    fun `settings without a stored dynamic theme fall back to enabled`() = runTest {
        // Arrange
        dataStore.edit { preferences ->
            preferences[THEME_MODE_KEY] = ThemeMode.DARK.name
        }

        // Act
        val settings = repository.settings.first()

        // Assert
        assertThat(settings.useDynamicTheme).isTrue()
        assertThat(settings.themeMode).isEqualTo(ThemeMode.DARK)
    }

    @Test
    fun `storing the dynamic theme does not change the units`() = runTest {
        // Act
        repository.setCurrencySymbol(Currency.CHF)
        repository.setDynamicTheme(false)
        val units = repository.units.first()

        // Assert
        assertThat(units.currency).isEqualTo(Currency.CHF)
        assertThat(units.distance).isEqualTo(Distance.KILOMETER)
        assertThat(units.liquid).isEqualTo(Liquid.LITER)
        assertThat(units.fuelConsumption).isEqualTo(FuelConsumption.LIQUID_PER_100_DISTANCE)
    }

    /**
     * Guards the persisted key name, so a rename does not silently reset every user's choice.
     */
    @Test
    fun `the dynamic theme is stored under the use_dynamic_theme key`() {
        assertThat(DYNAMIC_THEME_KEY.name).isEqualTo("use_dynamic_theme")
    }

    @Test
    fun `units default to KILOMETER and LITER`() = runTest {
        // Act
        val units = repository.units.first()

        // Assert
        assertThat(units.distance).isEqualTo(Distance.KILOMETER)
        assertThat(units.liquid).isEqualTo(Liquid.LITER)
    }

    @Test
    fun `setDistanceUnit MILE is emitted by the units flow`() = runTest {
        // Act
        repository.setDistanceUnit(Distance.MILE)
        val units = repository.units.first()

        // Assert
        assertThat(units.distance).isEqualTo(Distance.MILE)
    }

    @Test
    fun `setLiquidUnit GALLON is emitted by the units flow`() = runTest {
        // Act
        repository.setLiquidUnit(Liquid.GALLON)
        val units = repository.units.first()

        // Assert
        assertThat(units.liquid).isEqualTo(Liquid.GALLON)
    }

    @Test
    fun `setDistanceUnit overwrites the previously stored value`() = runTest {
        // Act
        repository.setDistanceUnit(Distance.MILE)
        repository.setDistanceUnit(Distance.KILOMETER)
        val units = repository.units.first()

        // Assert
        assertThat(units.distance).isEqualTo(Distance.KILOMETER)
    }

    @Test
    fun `setLiquidUnit overwrites the previously stored value`() = runTest {
        // Act
        repository.setLiquidUnit(Liquid.GALLON)
        repository.setLiquidUnit(Liquid.LITER)
        val units = repository.units.first()

        // Assert
        assertThat(units.liquid).isEqualTo(Liquid.LITER)
    }

    @Test
    fun `storing one unit does not change the other`() = runTest {
        // Act
        repository.setDistanceUnit(Distance.MILE)
        repository.setLiquidUnit(Liquid.GALLON)
        val units = repository.units.first()

        // Assert
        assertThat(units.distance).isEqualTo(Distance.MILE)
        assertThat(units.liquid).isEqualTo(Liquid.GALLON)
    }

    @Test
    fun `an unknown stored distance unit falls back to KILOMETER`() = runTest {
        // Arrange
        dataStore.edit { preferences ->
            preferences[DISTANCE_UNIT_KEY] = "FURLONG"
        }

        // Act
        val units = repository.units.first()

        // Assert
        assertThat(units.distance).isEqualTo(Distance.KILOMETER)
    }

    @Test
    fun `an unknown stored liquid unit falls back to LITER`() = runTest {
        // Arrange
        dataStore.edit { preferences ->
            preferences[LIQUID_UNIT_KEY] = "PINT"
        }

        // Act
        val units = repository.units.first()

        // Assert
        assertThat(units.liquid).isEqualTo(Liquid.LITER)
    }

    @Test
    fun `currency defaults to EUR`() = runTest {
        // Act
        val units = repository.units.first()

        // Assert
        assertThat(units.currency).isEqualTo(Currency.EUR)
    }

    @Test
    fun `setCurrencySymbol EUR is emitted by the units flow`() = runTest {
        // Act
        repository.setCurrencySymbol(Currency.EUR)
        val units = repository.units.first()

        // Assert
        assertThat(units.currency).isEqualTo(Currency.EUR)
    }

    @Test
    fun `setCurrencySymbol overwrites the previously stored value`() = runTest {
        // Act
        repository.setCurrencySymbol(Currency.EUR)
        repository.setCurrencySymbol(Currency.GBP)
        val units = repository.units.first()

        // Assert
        assertThat(units.currency).isEqualTo(Currency.GBP)
    }

    @Test
    fun `storing a currency does not change the distance or liquid unit`() = runTest {
        // Act
        repository.setCurrencySymbol(Currency.JPY)
        val units = repository.units.first()

        // Assert
        assertThat(units.currency).isEqualTo(Currency.JPY)
        assertThat(units.distance).isEqualTo(Distance.KILOMETER)
        assertThat(units.liquid).isEqualTo(Liquid.LITER)
    }

    @Test
    fun `storing a distance or liquid unit does not change the currency`() = runTest {
        // Act
        repository.setCurrencySymbol(Currency.CHF)
        repository.setDistanceUnit(Distance.MILE)
        repository.setLiquidUnit(Liquid.GALLON)
        val units = repository.units.first()

        // Assert
        assertThat(units.currency).isEqualTo(Currency.CHF)
        assertThat(units.distance).isEqualTo(Distance.MILE)
        assertThat(units.liquid).isEqualTo(Liquid.GALLON)
    }

    @Test
    fun `an unknown stored currency falls back to EUR`() = runTest {
        // Arrange
        dataStore.edit { preferences ->
            preferences[CURRENCY_SYMBOL_KEY] = "XYZ"
        }

        // Act
        val units = repository.units.first()

        // Assert
        assertThat(units.currency).isEqualTo(Currency.EUR)
    }

    @Test
    fun `a currency stored as its display name falls back to EUR`() = runTest {
        // Arrange
        dataStore.edit { preferences ->
            preferences[CURRENCY_SYMBOL_KEY] = "US Dollar"
        }

        // Act
        val units = repository.units.first()

        // Assert
        assertThat(units.currency).isEqualTo(Currency.EUR)
    }

    /**
     * Guards the persisted key name, so a rename does not silently reset every user's choice.
     */
    @Test
    fun `the fuel consumption is stored under the fuel_consumption key`() {
        assertThat(FUEL_CONSUMPTION_KEY.name).isEqualTo("fuel_consumption")
    }

    @Test
    fun `fuel consumption defaults to LIQUID_PER_100_DISTANCE`() = runTest {
        // Act
        val units = repository.units.first()

        // Assert
        assertThat(units.fuelConsumption).isEqualTo(FuelConsumption.LIQUID_PER_100_DISTANCE)
    }

    @Test
    fun `setFuelConsumption DISTANCE_PER_LIQUID is emitted by the units flow`() = runTest {
        // Act
        repository.setFuelConsumption(FuelConsumption.DISTANCE_PER_LIQUID)
        val units = repository.units.first()

        // Assert
        assertThat(units.fuelConsumption).isEqualTo(FuelConsumption.DISTANCE_PER_LIQUID)
    }

    @Test
    fun `setFuelConsumption overwrites the previously stored value`() = runTest {
        // Act
        repository.setFuelConsumption(FuelConsumption.DISTANCE_PER_LIQUID)
        repository.setFuelConsumption(FuelConsumption.LIQUID_PER_100_DISTANCE)
        val units = repository.units.first()

        // Assert
        assertThat(units.fuelConsumption).isEqualTo(FuelConsumption.LIQUID_PER_100_DISTANCE)
    }

    /**
     * The four unit settings live under separate keys, so storing one must leave the others alone.
     */
    @Test
    fun `storing a fuel consumption does not change the other units`() = runTest {
        // Act
        repository.setDistanceUnit(Distance.MILE)
        repository.setLiquidUnit(Liquid.GALLON)
        repository.setCurrencySymbol(Currency.USD)
        repository.setFuelConsumption(FuelConsumption.DISTANCE_PER_LIQUID)
        val units = repository.units.first()

        // Assert
        assertThat(units.fuelConsumption).isEqualTo(FuelConsumption.DISTANCE_PER_LIQUID)
        assertThat(units.distance).isEqualTo(Distance.MILE)
        assertThat(units.liquid).isEqualTo(Liquid.GALLON)
        assertThat(units.currency).isEqualTo(Currency.USD)
    }

    @Test
    fun `storing the other units does not change the fuel consumption`() = runTest {
        // Act
        repository.setFuelConsumption(FuelConsumption.DISTANCE_PER_LIQUID)
        repository.setDistanceUnit(Distance.MILE)
        repository.setLiquidUnit(Liquid.GALLON)
        repository.setCurrencySymbol(Currency.USD)
        val units = repository.units.first()

        // Assert
        assertThat(units.fuelConsumption).isEqualTo(FuelConsumption.DISTANCE_PER_LIQUID)
    }

    @Test
    fun `an unknown stored fuel consumption falls back to LIQUID_PER_100_DISTANCE`() = runTest {
        // Arrange
        dataStore.edit { preferences ->
            preferences[FUEL_CONSUMPTION_KEY] = "KILOMETERS_PER_TANK"
        }

        // Act
        val units = repository.units.first()

        // Assert
        assertThat(units.fuelConsumption).isEqualTo(FuelConsumption.LIQUID_PER_100_DISTANCE)
    }

    @Test
    fun `storing the fuel consumption does not change the theme settings`() = runTest {
        // Act
        repository.setThemeMode(ThemeMode.DARK)
        repository.setFuelConsumption(FuelConsumption.DISTANCE_PER_LIQUID)
        val settings = repository.settings.first()

        // Assert
        assertThat(settings.themeMode).isEqualTo(ThemeMode.DARK)
    }

    /**
     * Guards the persisted key name, so a rename does not silently reset every user's choice.
     */
    @Test
    fun `the overview default time period is stored under the overview_default_time_period key`() {
        assertThat(OVERVIEW_DEFAULT_TIME_PERIOD_KEY.name).isEqualTo("overview_default_time_period")
    }

    @Test
    fun `overview default time period defaults to YEAR_TO_DATE`() = runTest {
        // Act
        val settings = repository.settings.first()

        // Assert
        assertThat(settings.overviewDefaultTimePeriod).isEqualTo(DefaultTimePeriod.YEAR_TO_DATE)
    }

    @Test
    fun `setOverviewDefaultTimePeriod SEVEN_DAYS is emitted by the settings flow`() = runTest {
        // Act
        repository.setOverviewDefaultTimePeriod(DefaultTimePeriod.SEVEN_DAYS)
        val settings = repository.settings.first()

        // Assert
        assertThat(settings.overviewDefaultTimePeriod).isEqualTo(DefaultTimePeriod.SEVEN_DAYS)
    }

    @Test
    fun `setOverviewDefaultTimePeriod overwrites the previously stored value`() = runTest {
        // Act
        repository.setOverviewDefaultTimePeriod(DefaultTimePeriod.YEAR)
        repository.setOverviewDefaultTimePeriod(DefaultTimePeriod.THIS_MONTH)
        val settings = repository.settings.first()

        // Assert
        assertThat(settings.overviewDefaultTimePeriod).isEqualTo(DefaultTimePeriod.THIS_MONTH)
    }

    @Test
    fun `an unknown stored default time period falls back to YEAR_TO_DATE`() = runTest {
        // Arrange
        dataStore.edit { preferences ->
            preferences[OVERVIEW_DEFAULT_TIME_PERIOD_KEY] = "LAST_DECADE"
        }

        // Act
        val settings = repository.settings.first()

        // Assert
        assertThat(settings.overviewDefaultTimePeriod).isEqualTo(DefaultTimePeriod.YEAR_TO_DATE)
    }

    /**
     * The overview period lives under its own key, so storing it must leave the appearance settings
     * alone and vice versa.
     */
    @Test
    fun `storing the default time period does not change the appearance settings`() = runTest {
        // Act
        repository.setThemeMode(ThemeMode.DARK)
        repository.setDynamicTheme(false)
        repository.setOverviewDefaultTimePeriod(DefaultTimePeriod.YEAR_TO_DATE)
        val settings = repository.settings.first()

        // Assert
        assertThat(settings.overviewDefaultTimePeriod).isEqualTo(DefaultTimePeriod.YEAR_TO_DATE)
        assertThat(settings.themeMode).isEqualTo(ThemeMode.DARK)
        assertThat(settings.useDynamicTheme).isFalse()
    }

    @Test
    fun `storing the appearance settings does not change the default time period`() = runTest {
        // Act
        repository.setOverviewDefaultTimePeriod(DefaultTimePeriod.YEAR)
        repository.setThemeMode(ThemeMode.LIGHT)
        repository.setDynamicTheme(false)
        val settings = repository.settings.first()

        // Assert
        assertThat(settings.overviewDefaultTimePeriod).isEqualTo(DefaultTimePeriod.YEAR)
    }

    @Test
    fun `storing the default time period does not change the units`() = runTest {
        // Act
        repository.setDistanceUnit(Distance.MILE)
        repository.setOverviewDefaultTimePeriod(DefaultTimePeriod.SEVEN_DAYS)
        val units = repository.units.first()

        // Assert
        assertThat(units.distance).isEqualTo(Distance.MILE)
    }

    @Test
    fun `selected car defaults to null`() = runTest {
        // Act
        val settings = repository.settings.first()

        // Assert
        assertThat(settings.selectedCarId).isNull()
    }

    @Test
    fun `setSelectedCarId is emitted by the settings flow`() = runTest {
        // Arrange
        val carId = UUID.randomUUID()

        // Act
        repository.setSelectedCarId(carId)
        val settings = repository.settings.first()

        // Assert
        assertThat(settings.selectedCarId).isEqualTo(carId)
    }

    @Test
    fun `setSelectedCarId overwrites the previously stored value`() = runTest {
        // Arrange
        val first = UUID.randomUUID()
        val second = UUID.randomUUID()

        // Act
        repository.setSelectedCarId(first)
        repository.setSelectedCarId(second)
        val settings = repository.settings.first()

        // Assert
        assertThat(settings.selectedCarId).isEqualTo(second)
    }

    @Test
    fun `setSelectedCarId null clears the stored selection`() = runTest {
        // Arrange
        repository.setSelectedCarId(UUID.randomUUID())

        // Act
        repository.setSelectedCarId(null)
        val settings = repository.settings.first()

        // Assert
        assertThat(settings.selectedCarId).isNull()
    }

    /**
     * A hand edited or downgraded preferences file can hold anything; it must read as no selection
     * rather than crash on `UUID.fromString`.
     */
    @Test
    fun `an unparseable stored car id falls back to null`() = runTest {
        // Arrange
        dataStore.edit { preferences ->
            preferences[SELECTED_CAR_ID_KEY] = "not-a-uuid"
        }

        // Act
        val settings = repository.settings.first()

        // Assert
        assertThat(settings.selectedCarId).isNull()
    }

    /**
     * Guards the persisted key name, so a rename does not silently drop the user's selection.
     */
    @Test
    fun `the selected car is stored under the selected_car_id key`() {
        assertThat(SELECTED_CAR_ID_KEY.name).isEqualTo("selected_car_id")
    }

    /**
     * The car settings live under their own keys, so storing them must leave every other preference
     * alone and vice versa.
     */
    @Test
    fun `storing the car settings does not change the other preferences`() = runTest {
        // Arrange
        repository.setThemeMode(ThemeMode.DARK)
        repository.setDynamicTheme(false)
        repository.setOverviewDefaultTimePeriod(DefaultTimePeriod.YEAR)
        repository.setDistanceUnit(Distance.MILE)

        // Act
        repository.setSelectedCarId(UUID.randomUUID())
        val settings = repository.settings.first()
        val units = repository.units.first()

        // Assert
        assertThat(settings.themeMode).isEqualTo(ThemeMode.DARK)
        assertThat(settings.useDynamicTheme).isFalse()
        assertThat(settings.overviewDefaultTimePeriod).isEqualTo(DefaultTimePeriod.YEAR)
        assertThat(units.distance).isEqualTo(Distance.MILE)
    }

    @Test
    fun `storing the other preferences does not change the car settings`() = runTest {
        // Arrange
        val carId = UUID.randomUUID()
        repository.setSelectedCarId(carId)

        // Act
        repository.setThemeMode(ThemeMode.LIGHT)
        repository.setDynamicTheme(false)
        repository.setOverviewDefaultTimePeriod(DefaultTimePeriod.THIS_MONTH)
        repository.setDistanceUnit(Distance.MILE)
        val settings = repository.settings.first()

        // Assert
        assertThat(settings.selectedCarId).isEqualTo(carId)
    }

    /**
     * An installation that never ran the flow must read as "not completed", which is what makes
     * the app open on onboarding.
     */
    @Test
    fun `onboarding completion defaults to false`() = runTest {
        // Act
        val completed = repository.onboardingCompleted.first()

        // Assert
        assertThat(completed).isFalse()
    }

    @Test
    fun `setOnboardingCompleted true is emitted by the flow`() = runTest {
        // Act
        repository.setOnboardingCompleted(true)
        val completed = repository.onboardingCompleted.first()

        // Assert
        assertThat(completed).isTrue()
    }

    @Test
    fun `setOnboardingCompleted overwrites the previously stored value`() = runTest {
        // Act
        repository.setOnboardingCompleted(true)
        repository.setOnboardingCompleted(false)
        val completed = repository.onboardingCompleted.first()

        // Assert
        assertThat(completed).isFalse()
    }

    /**
     * Guards the persisted key name, so a rename does not silently send every existing user through
     * onboarding again.
     */
    @Test
    fun `the onboarding flag is stored under the onboarding_completed key`() {
        assertThat(ONBOARDING_COMPLETED_KEY.name).isEqualTo("onboarding_completed")
    }

    /**
     * The flag is app state, not a preference, so writing it must leave the user's settings alone.
     */
    @Test
    fun `storing the onboarding flag does not change the other preferences`() = runTest {
        // Arrange
        repository.setThemeMode(ThemeMode.DARK)
        repository.setOverviewDefaultTimePeriod(DefaultTimePeriod.YEAR)
        repository.setDistanceUnit(Distance.MILE)

        // Act
        repository.setOnboardingCompleted(true)
        val settings = repository.settings.first()
        val units = repository.units.first()

        // Assert
        assertThat(settings.themeMode).isEqualTo(ThemeMode.DARK)
        assertThat(settings.overviewDefaultTimePeriod).isEqualTo(DefaultTimePeriod.YEAR)
        assertThat(units.distance).isEqualTo(Distance.MILE)
    }
}
