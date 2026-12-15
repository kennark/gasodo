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
import java.util.UUID

/**
 * Unit tests for [MainScreenViewModel].
 * Tests cover the state the main screen is gated on: the unknown state before the car table and the
 * stored selection have been read, the combinations of "a car exists" and "a car is selected" that
 * either open the gate or ask for it, picking a car from the offered list, and the dialog that
 * creates a missing car.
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

        // The state reads the selection, and the editor holder reads it to decide whether a new car
        // becomes the active one. `selectedCarIdFlow` is an extension property on the interface, so
        // the real mapping runs as long as `settings` is stubbed.
        settings = MutableStateFlow(AppSettings())
        every { settingsRepository.settings } returns settings
        coEvery { settingsRepository.setSelectedCarId(any()) } just runs
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /**
     * Guessing here would show the car prompt on installations that do have an active car, so the
     * state has to stay unknown until the table and the selection have answered.
     */
    @Test
    fun `the state stays unknown until the car list is read`() = runTest {
        // Arrange
        every { carRepository.getAll() } returns MutableSharedFlow()
        val viewModel = MainScreenViewModel(carRepository, settingsRepository)

        // Act
        advanceUntilIdle()

        // Assert
        assertThat(viewModel.state.value).isNull()
    }

    @Test
    fun `an empty car list leaves the app without an active car`() = runTest {
        // Arrange
        val viewModel = MainScreenViewModel(carRepository, settingsRepository)

        // Act
        advanceUntilIdle()

        // Assert
        assertThat(viewModel.state.value?.hasActiveCar).isFalse()
    }

    /**
     * The case the prompt now also covers: cars exist, but the app has nothing to show events for
     * until one of them is picked, so the gate stays closed and the list is offered instead.
     */
    @Test
    fun `cars without a stored selection still need one to be picked`() = runTest {
        // Arrange
        val golf = Car(name = "Golf 7")
        cars.value = listOf(golf)
        val viewModel = MainScreenViewModel(carRepository, settingsRepository)

        // Act
        advanceUntilIdle()

        // Assert
        assertThat(viewModel.state.value?.hasActiveCar).isFalse()
        assertThat(viewModel.state.value?.cars).containsExactly(golf)
        assertThat(viewModel.state.value?.selectedCarId).isNull()
    }

    @Test
    fun `a car with a stored selection opens the gate`() = runTest {
        // Arrange
        val golf = Car(name = "Golf 7")
        cars.value = listOf(golf)
        settings.value = AppSettings(selectedCarId = golf.id)
        val viewModel = MainScreenViewModel(carRepository, settingsRepository)

        // Act
        advanceUntilIdle()

        // Assert
        assertThat(viewModel.state.value?.hasActiveCar).isTrue()
    }

    /**
     * Picking a car from the list has to be stored, because that is what every page reads its events
     * through and what opens the gate.
     */
    @Test
    fun `picking a car stores it as the active car`() = runTest {
        // Arrange
        val golf = Car(name = "Golf 7")
        cars.value = listOf(golf)
        val viewModel = MainScreenViewModel(carRepository, settingsRepository)
        advanceUntilIdle()

        // Act
        viewModel.onCarSelected(golf)
        advanceUntilIdle()

        // Assert
        coVerify(exactly = 1) { settingsRepository.setSelectedCarId(golf.id) }
    }

    @Test
    fun `picking a car opens the gate once the selection is stored`() = runTest {
        // Arrange
        val golf = Car(name = "Golf 7")
        cars.value = listOf(golf)
        val viewModel = MainScreenViewModel(carRepository, settingsRepository)
        advanceUntilIdle()
        assertThat(viewModel.state.value?.hasActiveCar).isFalse()

        // Act
        viewModel.onCarSelected(golf)
        // The repository round trip is what the screen waits for, so emulate it.
        settings.value = AppSettings(selectedCarId = golf.id)
        advanceUntilIdle()

        // Assert
        assertThat(viewModel.state.value?.hasActiveCar).isTrue()
    }

    /**
     * The list is offered while nothing is active, so tapping the row the app already shows events
     * for must not write the same preference again.
     */
    @Test
    fun `picking the car that is already active stores nothing`() = runTest {
        // Arrange
        val golf = Car(name = "Golf 7")
        cars.value = listOf(golf)
        settings.value = AppSettings(selectedCarId = golf.id)
        val viewModel = MainScreenViewModel(carRepository, settingsRepository)
        advanceUntilIdle()

        // Act
        viewModel.onCarSelected(golf)
        advanceUntilIdle()

        // Assert
        coVerify(exactly = 0) { settingsRepository.setSelectedCarId(any()) }
    }

    /**
     * Clearing the selection, which deleting the active car does, leaves the pages with nothing to
     * show, so the prompt has to come back instead of an empty dashboard.
     */
    @Test
    fun `clearing the selection closes the gate again`() = runTest {
        // Arrange
        val golf = Car(name = "Golf 7")
        cars.value = listOf(golf)
        settings.value = AppSettings(selectedCarId = golf.id)
        val viewModel = MainScreenViewModel(carRepository, settingsRepository)
        advanceUntilIdle()

        // Act
        settings.value = AppSettings(selectedCarId = null)
        advanceUntilIdle()

        // Assert
        assertThat(viewModel.state.value?.hasActiveCar).isFalse()
    }

    /**
     * Deleting the last car leaves the main screen with nothing to show even though a selection may
     * still be stored.
     */
    @Test
    fun `deleting the last car closes the gate again`() = runTest {
        // Arrange
        val golf = Car(name = "Golf 7")
        cars.value = listOf(golf)
        settings.value = AppSettings(selectedCarId = golf.id)
        val viewModel = MainScreenViewModel(carRepository, settingsRepository)
        advanceUntilIdle()

        // Act
        cars.value = emptyList()
        settings.value = AppSettings(selectedCarId = null)
        advanceUntilIdle()

        // Assert
        assertThat(viewModel.state.value?.hasActiveCar).isFalse()
        assertThat(viewModel.state.value?.cars).isEmpty()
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
     * The car created by the prompt is stored through the same repository the prompt observes, so
     * the dialog closing and the list growing are the same event.
     */
    @Test
    fun `confirming the dialog stores the car and closes it`() = runTest {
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
     * The first car of a fresh installation has no selection to inherit, so the prompt has to hand
     * it over as the active car the rest of the app reads events for.
     */
    @Test
    fun `the first car created by the prompt becomes the active car`() = runTest {
        // Arrange
        val inserted = slot<Car>()
        val selected = slot<UUID>()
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

    /**
     * A second car created while another one is already active is not forced on the user: the
     * selection is left alone so the pages keep showing the car that was already picked.
     */
    @Test
    fun `a car created while another one is active does not steal the selection`() = runTest {
        // Arrange
        val golf = Car(name = "Golf 7")
        cars.value = listOf(golf)
        settings.value = AppSettings(selectedCarId = golf.id)
        coEvery { carRepository.insert(any()) } just runs
        val viewModel = MainScreenViewModel(carRepository, settingsRepository)
        advanceUntilIdle()

        viewModel.carEditor.startNew()
        viewModel.carEditor.onNameChange("Family Wagon")

        // Act
        viewModel.carEditor.confirm()
        advanceUntilIdle()

        // Assert
        coVerify(exactly = 0) { settingsRepository.setSelectedCarId(any()) }
    }
}
