package com.gasodoapp.gasodo.feature.onboarding

import com.gasodoapp.gasodo.core.database.entity.Car
import com.gasodoapp.gasodo.core.database.repository.CarRepository
import com.gasodoapp.gasodo.core.enums.units.Currency
import com.gasodoapp.gasodo.core.enums.units.Distance
import com.gasodoapp.gasodo.core.enums.units.FuelConsumption
import com.gasodoapp.gasodo.core.enums.units.Liquid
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
 * Unit tests for [OnboardingScreenViewModel].
 * Tests cover the unit preferences, the presets, the car the flow points the user at and the
 * completion of the flow. The stage the user is on is pager state owned by the screen, so it is not
 * covered here.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class OnboardingScreenViewModelTest {

    private lateinit var settingsRepository: SettingsRepository
    private lateinit var carRepository: CarRepository
    private lateinit var unitsFlow: MutableStateFlow<Units>
    private lateinit var cars: MutableStateFlow<List<Car>>

    @Before
    fun setup() {
        Dispatchers.setMain(StandardTestDispatcher())
        settingsRepository = mockk()
        carRepository = mockk()

        unitsFlow = MutableStateFlow(Units())
        every { settingsRepository.units } returns unitsFlow
        coEvery { settingsRepository.setDistanceUnit(any()) } just runs
        coEvery { settingsRepository.setLiquidUnit(any()) } just runs
        coEvery { settingsRepository.setCurrencySymbol(any()) } just runs
        coEvery { settingsRepository.setFuelConsumption(any()) } just runs
        coEvery { settingsRepository.setOnboardingCompleted(any()) } just runs

        cars = MutableStateFlow(emptyList())
        every { carRepository.getAll() } returns cars
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `units default to the stored defaults`() = runTest {
        // Arrange
        val viewModel = OnboardingScreenViewModel(settingsRepository, carRepository)
        val job = launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.units.collect {} }

        // Act
        advanceUntilIdle()

        // Assert
        assertThat(viewModel.units.value).isEqualTo(Units())

        job.cancel()
    }

    @Test
    fun `stored units are exposed`() = runTest {
        // Arrange
        unitsFlow.value = Units(distance = Distance.MILE, liquid = Liquid.GALLON)
        val viewModel = OnboardingScreenViewModel(settingsRepository, carRepository)
        val job = launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.units.collect {} }

        // Act
        advanceUntilIdle()

        // Assert
        assertThat(viewModel.units.value.distance).isEqualTo(Distance.MILE)
        assertThat(viewModel.units.value.liquid).isEqualTo(Liquid.GALLON)

        job.cancel()
    }

    @Test
    fun `onDistanceUnitChange stores the unit`() = runTest {
        // Arrange
        val viewModel = OnboardingScreenViewModel(settingsRepository, carRepository)

        // Act
        viewModel.onDistanceUnitChange(Distance.MILE)
        advanceUntilIdle()

        // Assert
        coVerify(exactly = 1) { settingsRepository.setDistanceUnit(Distance.MILE) }
    }

    @Test
    fun `onLiquidUnitChange stores the unit`() = runTest {
        // Arrange
        val viewModel = OnboardingScreenViewModel(settingsRepository, carRepository)

        // Act
        viewModel.onLiquidUnitChange(Liquid.GALLON)
        advanceUntilIdle()

        // Assert
        coVerify(exactly = 1) { settingsRepository.setLiquidUnit(Liquid.GALLON) }
    }

    @Test
    fun `onCurrencyChange stores the symbol`() = runTest {
        // Arrange
        val viewModel = OnboardingScreenViewModel(settingsRepository, carRepository)

        // Act
        viewModel.onCurrencyChange(Currency.USD)
        advanceUntilIdle()

        // Assert
        coVerify(exactly = 1) { settingsRepository.setCurrencySymbol(Currency.USD) }
    }

    @Test
    fun `onFuelConsumptionUnitChange stores the ratio`() = runTest {
        // Arrange
        val viewModel = OnboardingScreenViewModel(settingsRepository, carRepository)

        // Act
        viewModel.onFuelConsumptionUnitChange(FuelConsumption.DISTANCE_PER_LIQUID)
        advanceUntilIdle()

        // Assert
        coVerify(exactly = 1) {
            settingsRepository.setFuelConsumption(FuelConsumption.DISTANCE_PER_LIQUID)
        }
    }

    /**
     * The preset shortcut has to store all three units it consists of, otherwise the flow would look
     * right while the app still formats values the other way round.
     */
    @Test
    fun `onPresetSelected stores every unit of the preset`() = runTest {
        // Arrange
        val viewModel = OnboardingScreenViewModel(settingsRepository, carRepository)

        // Act
        viewModel.onPresetSelected(UnitPreset.IMPERIAL)
        advanceUntilIdle()

        // Assert
        coVerify(exactly = 1) { settingsRepository.setDistanceUnit(Distance.MILE) }
        coVerify(exactly = 1) { settingsRepository.setLiquidUnit(Liquid.GALLON) }
        coVerify(exactly = 1) {
            settingsRepository.setFuelConsumption(FuelConsumption.DISTANCE_PER_LIQUID)
        }
    }

    @Test
    fun `onPresetSelected leaves the currency alone`() = runTest {
        // Arrange
        unitsFlow.value = Units(currency = Currency.GBP)
        val viewModel = OnboardingScreenViewModel(settingsRepository, carRepository)

        // Act
        viewModel.onPresetSelected(UnitPreset.METRIC)
        advanceUntilIdle()

        // Assert
        coVerify(exactly = 0) { settingsRepository.setCurrencySymbol(any()) }
    }

    @Test
    fun `firstCar is null while no car exists`() = runTest {
        // Arrange
        val viewModel = OnboardingScreenViewModel(settingsRepository, carRepository)
        val job = launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.firstCar.collect {} }

        // Act
        advanceUntilIdle()

        // Assert
        assertThat(viewModel.firstCar.value).isNull()

        job.cancel()
    }

    @Test
    fun `firstCar follows the stored cars`() = runTest {
        // Arrange
        val viewModel = OnboardingScreenViewModel(settingsRepository, carRepository)
        val job = launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.firstCar.collect {} }

        // Act
        cars.value = listOf(Car(name = "Golf 7"))
        advanceUntilIdle()

        // Assert
        assertThat(viewModel.firstCar.value?.name).isEqualTo("Golf 7")

        job.cancel()
    }

    /**
     * The stored flag has to be written before the screen navigates, otherwise a restart right after
     * onboarding would show the flow again.
     */
    @Test
    fun `onFinish stores the flag before handing over`() = runTest {
        // Arrange
        val viewModel = OnboardingScreenViewModel(settingsRepository, carRepository)
        val calls = mutableListOf<String>()
        coEvery { settingsRepository.setOnboardingCompleted(true) } answers { calls += "store" }

        // Act
        viewModel.onFinish { calls += "complete" }
        advanceUntilIdle()

        // Assert
        assertThat(calls).containsExactly("store", "complete").inOrder()
    }

    @Test
    fun `a second onFinish is ignored`() = runTest {
        // Arrange
        val viewModel = OnboardingScreenViewModel(settingsRepository, carRepository)
        var completions = 0

        // Act
        viewModel.onFinish { completions++ }
        viewModel.onFinish { completions++ }
        advanceUntilIdle()

        // Assert
        assertThat(completions).isEqualTo(1)
        coVerify(exactly = 1) { settingsRepository.setOnboardingCompleted(true) }
    }
}
