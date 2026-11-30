package com.gasodoapp.gasodo.feature.settings

import com.gasodoapp.gasodo.core.enums.DefaultTimePeriod
import com.gasodoapp.gasodo.core.enums.ThemeMode
import com.gasodoapp.gasodo.core.enums.units.Currency
import com.gasodoapp.gasodo.core.enums.units.Distance
import com.gasodoapp.gasodo.core.enums.units.FuelConsumption
import com.gasodoapp.gasodo.core.enums.units.Liquid
import com.gasodoapp.gasodo.core.settings.AppSettings
import com.gasodoapp.gasodo.core.settings.SettingsRepository
import com.gasodoapp.gasodo.core.settings.Units
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

/**
 * Unit tests for [SettingsScreenViewModel].
 * Tests cover the initial state and the theme and unit selections.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class SettingsScreenViewModelTest {

    private lateinit var repository: SettingsRepository
    private lateinit var viewModel: SettingsScreenViewModel
    private lateinit var stored: MutableStateFlow<AppSettings>
    private lateinit var storedUnits: MutableStateFlow<Units>

    @Before
    fun setup() {
        Dispatchers.setMain(StandardTestDispatcher())
        repository = mockk()
        stored = MutableStateFlow(AppSettings())
        storedUnits = MutableStateFlow(Units())
        every { repository.settings } returns stored
        every { repository.units } returns storedUnits
        coEvery { repository.setThemeMode(any()) } just runs
        coEvery { repository.setDistanceUnit(any()) } just runs
        coEvery { repository.setLiquidUnit(any()) } just runs
        coEvery { repository.setCurrencySymbol(any()) } just runs
        coEvery { repository.setFuelConsumption(any()) } just runs
        coEvery { repository.setDynamicTheme(any()) } just runs
        coEvery { repository.setOverviewDefaultTimePeriod(any()) } just runs
        coEvery { repository.setMultiCarMode(any()) } just runs
        viewModel = SettingsScreenViewModel(repository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `settings default to SYSTEM`() = runTest {
        // Arrange
        val job = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.settings.collect {}
        }

        // Act
        advanceUntilIdle()

        // Assert
        assertThat(viewModel.settings.value).isEqualTo(AppSettings())
        assertThat(viewModel.settings.value.themeMode).isEqualTo(ThemeMode.SYSTEM)

        job.cancel()
    }

    @Test
    fun `stored theme mode is exposed by the settings state`() = runTest {
        // Arrange
        stored.value = AppSettings(themeMode = ThemeMode.DARK)
        val job = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.settings.collect {}
        }

        // Act
        advanceUntilIdle()

        // Assert
        assertThat(viewModel.settings.value.themeMode).isEqualTo(ThemeMode.DARK)

        job.cancel()
    }

    @Test
    fun `onThemeModeChange DARK stores the value in the repository`() = runTest {
        // Act
        viewModel.onThemeModeChange(ThemeMode.DARK)
        advanceUntilIdle()

        // Assert
        coVerify(exactly = 1) { repository.setThemeMode(ThemeMode.DARK) }
    }

    @Test
    fun `onThemeModeChange LIGHT stores the value in the repository`() = runTest {
        // Act
        viewModel.onThemeModeChange(ThemeMode.LIGHT)
        advanceUntilIdle()

        // Assert
        coVerify(exactly = 1) { repository.setThemeMode(ThemeMode.LIGHT) }
    }

    @Test
    fun `onThemeModeChange SYSTEM goes back to following the device`() = runTest {
        // Act
        viewModel.onThemeModeChange(ThemeMode.SYSTEM)
        advanceUntilIdle()

        // Assert
        coVerify(exactly = 1) { repository.setThemeMode(ThemeMode.SYSTEM) }
    }

    @Test
    fun `dynamic theme defaults to enabled`() = runTest {
        // Arrange
        val job = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.settings.collect {}
        }

        // Act
        advanceUntilIdle()

        // Assert
        assertThat(viewModel.settings.value.useDynamicTheme).isTrue()

        job.cancel()
    }

    @Test
    fun `stored dynamic theme is exposed by the settings state`() = runTest {
        // Arrange
        stored.value = AppSettings(useDynamicTheme = false)
        val job = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.settings.collect {}
        }

        // Act
        advanceUntilIdle()

        // Assert
        assertThat(viewModel.settings.value.useDynamicTheme).isFalse()

        job.cancel()
    }

    @Test
    fun `onDynamicThemeChange false stores the value in the repository`() = runTest {
        // Act
        viewModel.onDynamicThemeChange(false)
        advanceUntilIdle()

        // Assert
        coVerify(exactly = 1) { repository.setDynamicTheme(false) }
    }

    @Test
    fun `onDynamicThemeChange true stores the value in the repository`() = runTest {
        // Act
        viewModel.onDynamicThemeChange(true)
        advanceUntilIdle()

        // Assert
        coVerify(exactly = 1) { repository.setDynamicTheme(true) }
    }

    @Test
    fun `onDynamicThemeChange does not touch the theme mode or the units`() = runTest {
        // Act
        viewModel.onDynamicThemeChange(false)
        advanceUntilIdle()

        // Assert
        coVerify(exactly = 0) { repository.setThemeMode(any()) }
        coVerify(exactly = 0) { repository.setDistanceUnit(any()) }
        coVerify(exactly = 0) { repository.setLiquidUnit(any()) }
        coVerify(exactly = 0) { repository.setCurrencySymbol(any()) }
    }

    @Test
    fun `units default to KILOMETER and LITER`() = runTest {
        // Arrange
        val job = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.units.collect {}
        }

        // Act
        advanceUntilIdle()

        // Assert
        assertThat(viewModel.units.value).isEqualTo(Units())
        assertThat(viewModel.units.value.distance).isEqualTo(Distance.KILOMETER)
        assertThat(viewModel.units.value.liquid).isEqualTo(Liquid.LITER)

        job.cancel()
    }

    @Test
    fun `stored units are exposed by the units state`() = runTest {
        // Arrange
        storedUnits.value = Units(distance = Distance.MILE, liquid = Liquid.GALLON)
        val job = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.units.collect {}
        }

        // Act
        advanceUntilIdle()

        // Assert
        assertThat(viewModel.units.value.distance).isEqualTo(Distance.MILE)
        assertThat(viewModel.units.value.liquid).isEqualTo(Liquid.GALLON)

        job.cancel()
    }

    @Test
    fun `onDistanceUnitChange MILE stores the value in the repository`() = runTest {
        // Act
        viewModel.onDistanceUnitChange(Distance.MILE)
        advanceUntilIdle()

        // Assert
        coVerify(exactly = 1) { repository.setDistanceUnit(Distance.MILE) }
    }

    @Test
    fun `onLiquidUnitChange GALLON stores the value in the repository`() = runTest {
        // Act
        viewModel.onLiquidUnitChange(Liquid.GALLON)
        advanceUntilIdle()

        // Assert
        coVerify(exactly = 1) { repository.setLiquidUnit(Liquid.GALLON) }
    }

    @Test
    fun `units default to EUR`() = runTest {
        // Arrange
        val job = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.units.collect {}
        }

        // Act
        advanceUntilIdle()

        // Assert
        assertThat(viewModel.units.value.currency).isEqualTo(Currency.EUR)

        job.cancel()
    }

    @Test
    fun `stored currency is exposed by the units state`() = runTest {
        // Arrange
        storedUnits.value = Units(currency = Currency.EUR)
        val job = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.units.collect {}
        }

        // Act
        advanceUntilIdle()

        // Assert
        assertThat(viewModel.units.value.currency).isEqualTo(Currency.EUR)

        job.cancel()
    }

    @Test
    fun `onCurrencySymbolChange EUR stores the value in the repository`() = runTest {
        // Act
        viewModel.onCurrencySymbolChange(Currency.EUR)
        advanceUntilIdle()

        // Assert
        coVerify(exactly = 1) { repository.setCurrencySymbol(Currency.EUR) }
    }

    @Test
    fun `onCurrencySymbolChange does not touch the other units`() = runTest {
        // Act
        viewModel.onCurrencySymbolChange(Currency.GBP)
        advanceUntilIdle()

        // Assert
        coVerify(exactly = 0) { repository.setDistanceUnit(any()) }
        coVerify(exactly = 0) { repository.setLiquidUnit(any()) }
        coVerify(exactly = 0) { repository.setFuelConsumption(any()) }
    }

    @Test
    fun `fuel consumption defaults to LIQUID_PER_100_DISTANCE`() = runTest {
        // Arrange
        val job = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.units.collect {}
        }

        // Act
        advanceUntilIdle()

        // Assert
        assertThat(viewModel.units.value.fuelConsumption)
            .isEqualTo(FuelConsumption.LIQUID_PER_100_DISTANCE)

        job.cancel()
    }

    @Test
    fun `stored fuel consumption is exposed by the units state`() = runTest {
        // Arrange
        storedUnits.value = Units(fuelConsumption = FuelConsumption.DISTANCE_PER_LIQUID)
        val job = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.units.collect {}
        }

        // Act
        advanceUntilIdle()

        // Assert
        assertThat(viewModel.units.value.fuelConsumption)
            .isEqualTo(FuelConsumption.DISTANCE_PER_LIQUID)

        job.cancel()
    }

    @Test
    fun `onFuelConsumptionUnitChange stores the value in the repository`() = runTest {
        // Act
        viewModel.onFuelConsumptionUnitChange(FuelConsumption.DISTANCE_PER_LIQUID)
        advanceUntilIdle()

        // Assert
        coVerify(exactly = 1) {
            repository.setFuelConsumption(FuelConsumption.DISTANCE_PER_LIQUID)
        }
    }

    @Test
    fun `onFuelConsumptionUnitChange back to LIQUID_PER_100_DISTANCE is stored`() = runTest {
        // Act
        viewModel.onFuelConsumptionUnitChange(FuelConsumption.LIQUID_PER_100_DISTANCE)
        advanceUntilIdle()

        // Assert
        coVerify(exactly = 1) {
            repository.setFuelConsumption(FuelConsumption.LIQUID_PER_100_DISTANCE)
        }
    }

    @Test
    fun `onFuelConsumptionUnitChange does not touch the other preferences`() = runTest {
        // Act
        viewModel.onFuelConsumptionUnitChange(FuelConsumption.DISTANCE_PER_LIQUID)
        advanceUntilIdle()

        // Assert
        coVerify(exactly = 0) { repository.setDistanceUnit(any()) }
        coVerify(exactly = 0) { repository.setLiquidUnit(any()) }
        coVerify(exactly = 0) { repository.setCurrencySymbol(any()) }
        coVerify(exactly = 0) { repository.setThemeMode(any()) }
        coVerify(exactly = 0) { repository.setDynamicTheme(any()) }
    }

    @Test
    fun `overview default time period defaults to YEAR_TO_DATE`() = runTest {
        // Arrange
        val job = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.settings.collect {}
        }

        // Act
        advanceUntilIdle()

        // Assert
        assertThat(viewModel.settings.value.overviewDefaultTimePeriod)
            .isEqualTo(DefaultTimePeriod.YEAR_TO_DATE)

        job.cancel()
    }

    @Test
    fun `stored overview default time period is exposed by the settings state`() = runTest {
        // Arrange
        stored.value = AppSettings(overviewDefaultTimePeriod = DefaultTimePeriod.YEAR_TO_DATE)
        val job = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.settings.collect {}
        }

        // Act
        advanceUntilIdle()

        // Assert
        assertThat(viewModel.settings.value.overviewDefaultTimePeriod)
            .isEqualTo(DefaultTimePeriod.YEAR_TO_DATE)

        job.cancel()
    }

    @Test
    fun `onOverviewDefaultTimePeriodChange stores the value in the repository`() = runTest {
        // Act
        viewModel.onOverviewDefaultTimePeriodChange(DefaultTimePeriod.YEAR)
        advanceUntilIdle()

        // Assert
        coVerify(exactly = 1) {
            repository.setOverviewDefaultTimePeriod(DefaultTimePeriod.YEAR)
        }
    }

    @Test
    fun `onOverviewDefaultTimePeriodChange does not touch the other preferences`() = runTest {
        // Act
        viewModel.onOverviewDefaultTimePeriodChange(DefaultTimePeriod.SEVEN_DAYS)
        advanceUntilIdle()

        // Assert
        coVerify(exactly = 0) { repository.setThemeMode(any()) }
        coVerify(exactly = 0) { repository.setDynamicTheme(any()) }
        coVerify(exactly = 0) { repository.setDistanceUnit(any()) }
        coVerify(exactly = 0) { repository.setLiquidUnit(any()) }
        coVerify(exactly = 0) { repository.setCurrencySymbol(any()) }
        coVerify(exactly = 0) { repository.setFuelConsumption(any()) }
    }

    @Test
    fun `multi car mode defaults to disabled`() = runTest {
        // Arrange
        val job = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.settings.collect {}
        }

        // Act
        advanceUntilIdle()

        // Assert
        assertThat(viewModel.settings.value.multiCarMode).isFalse()

        job.cancel()
    }

    @Test
    fun `stored multi car mode is exposed by the settings state`() = runTest {
        // Arrange
        stored.value = AppSettings(multiCarMode = true)
        val job = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.settings.collect {}
        }

        // Act
        advanceUntilIdle()

        // Assert
        assertThat(viewModel.settings.value.multiCarMode).isTrue()

        job.cancel()
    }

    @Test
    fun `onMultiCarModeChange stores the value in the repository`() = runTest {
        // Act
        viewModel.onMultiCarModeChange(true)
        advanceUntilIdle()

        // Assert
        coVerify(exactly = 1) { repository.setMultiCarMode(true) }
    }

    @Test
    fun `onMultiCarModeChange false stores the value in the repository`() = runTest {
        // Act
        viewModel.onMultiCarModeChange(false)
        advanceUntilIdle()

        // Assert
        coVerify(exactly = 1) { repository.setMultiCarMode(false) }
    }

    @Test
    fun `onMultiCarModeChange does not touch the other preferences`() = runTest {
        // Act
        viewModel.onMultiCarModeChange(true)
        advanceUntilIdle()

        // Assert
        coVerify(exactly = 0) { repository.setThemeMode(any()) }
        coVerify(exactly = 0) { repository.setDynamicTheme(any()) }
        coVerify(exactly = 0) { repository.setOverviewDefaultTimePeriod(any()) }
        coVerify(exactly = 0) { repository.setDistanceUnit(any()) }
        coVerify(exactly = 0) { repository.setLiquidUnit(any()) }
        coVerify(exactly = 0) { repository.setCurrencySymbol(any()) }
        coVerify(exactly = 0) { repository.setFuelConsumption(any()) }
        coVerify(exactly = 0) { repository.setSelectedCarId(any()) }
    }
}
