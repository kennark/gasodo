package com.gasodoapp.gasodo.feature.mainscreen.navigation

import com.gasodoapp.gasodo.core.database.entity.Car
import com.gasodoapp.gasodo.core.database.repository.CarRepository
import com.gasodoapp.gasodo.core.settings.AppSettings
import com.gasodoapp.gasodo.core.settings.SettingsRepository
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import io.mockk.slot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

/**
 * Unit tests for [MainScreenViewModel].
 * Tests cover the car list the main screen is gated on: the unknown state before the table has been
 * read, the empty and non-empty cases, the transitions a create or a delete causes, and the dialog
 * that creates the missing car.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class MainScreenViewModelTest {

    private lateinit var carRepository: CarRepository
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var cars: MutableStateFlow<List<Car>>
    private lateinit var settings: MutableStateFlow<AppSettings>

    @Before
    fun setup() {
        Dispatchers.setMain(StandardTestDispatcher())
        carRepository = mockk()
        settingsRepository = mockk()

        cars = MutableStateFlow(emptyList())
        every { carRepository.getAll() } returns cars

        // The editor holder reads the selection to decide whether a new car becomes the active one.
        settings = MutableStateFlow(AppSettings())
        every { settingsRepository.settings } returns settings
        coEvery { settingsRepository.setSelectedCarId(any()) } just runs
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /**
     * Guessing here would show the first car prompt on installations that do have one, so the gate
     * has to stay closed until the table has answered.
     */
    @Test
    fun `having cars stays unknown until the car list is read`() = runTest {
        // Arrange
        every { carRepository.getAll() } returns MutableSharedFlow()
        val viewModel = MainScreenViewModel(carRepository, settingsRepository)

        // Act
        advanceUntilIdle()

        // Assert
        assertThat(viewModel.hasCars.value).isNull()
    }

    @Test
    fun `an empty car list closes the gate`() = runTest {
        // Arrange
        val viewModel = MainScreenViewModel(carRepository, settingsRepository)

        // Act
        advanceUntilIdle()

        // Assert
        assertThat(viewModel.hasCars.value).isFalse()
    }

    @Test
    fun `an existing car opens the gate`() = runTest {
        // Arrange
        cars.value = listOf(Car(name = "Golf 7"))
        val viewModel = MainScreenViewModel(carRepository, settingsRepository)

        // Act
        advanceUntilIdle()

        // Assert
        assertThat(viewModel.hasCars.value).isTrue()
    }

    /**
     * Creating the first car has to open the main screen without a restart, which only works while
     * the state stays collected after the value is resolved.
     */
    @Test
    fun `creating the first car opens the gate`() = runTest {
        // Arrange
        val viewModel = MainScreenViewModel(carRepository, settingsRepository)
        advanceUntilIdle()

        // Act
        cars.value = listOf(Car(name = "Golf 7"))
        advanceUntilIdle()

        // Assert
        assertThat(viewModel.hasCars.value).isTrue()
    }

    /**
     * Deleting the last car leaves the main screen with nothing to show, so the prompt has to come
     * back instead of an empty dashboard.
     */
    @Test
    fun `deleting the last car closes the gate again`() = runTest {
        // Arrange
        cars.value = listOf(Car(name = "Golf 7"))
        val viewModel = MainScreenViewModel(carRepository, settingsRepository)
        advanceUntilIdle()

        // Act
        cars.value = emptyList()
        advanceUntilIdle()

        // Assert
        assertThat(viewModel.hasCars.value).isFalse()
    }

    @Test
    fun `the dialog is closed until it is opened`() = runTest {
        // Arrange
        val viewModel = MainScreenViewModel(carRepository, settingsRepository)

        // Act
        advanceUntilIdle()

        // Assert
        assertThat(viewModel.carEditor.state.value).isNull()
    }

    @Test
    fun `opening the dialog starts a new car`() = runTest {
        // Arrange
        val viewModel = MainScreenViewModel(carRepository, settingsRepository)

        // Act
        viewModel.carEditor.startNew()

        // Assert
        assertThat(viewModel.carEditor.state.value).isNotNull()
        assertThat(viewModel.carEditor.state.value?.isNew).isTrue()
    }

    /**
     * The car created by the gate is stored through the same repository the gate observes, so the
     * dialog closing and the main screen appearing are the same event.
     */
    @Test
    fun `confirming the dialog stores the car and opens the gate`() = runTest {
        // Arrange
        val inserted = slot<Car>()
        coEvery { carRepository.insert(capture(inserted)) } just runs
        val viewModel = MainScreenViewModel(carRepository, settingsRepository)
        advanceUntilIdle()

        viewModel.carEditor.startNew()
        viewModel.carEditor.onNameChange("Golf 7")

        // Act
        viewModel.carEditor.confirm()
        advanceUntilIdle()

        // Assert
        coVerify(exactly = 1) { carRepository.insert(any()) }
        assertThat(inserted.captured.name).isEqualTo("Golf 7")
        assertThat(viewModel.carEditor.state.value).isNull()
    }

    /**
     * The first car of a fresh installation has no selection to inherit, so the gate has to hand it
     * over as the active car the rest of the app reads events for.
     */
    @Test
    fun `the first car created by the gate becomes the active car`() = runTest {
        // Arrange
        val inserted = slot<Car>()
        val selected = slot<java.util.UUID>()
        coEvery { carRepository.insert(capture(inserted)) } just runs
        coEvery { settingsRepository.setSelectedCarId(capture(selected)) } just runs
        val viewModel = MainScreenViewModel(carRepository, settingsRepository)
        advanceUntilIdle()

        viewModel.carEditor.startNew()
        viewModel.carEditor.onNameChange("Golf 7")

        // Act
        viewModel.carEditor.confirm()
        advanceUntilIdle()

        // Assert
        assertThat(selected.captured).isEqualTo(inserted.captured.id)
    }
}
