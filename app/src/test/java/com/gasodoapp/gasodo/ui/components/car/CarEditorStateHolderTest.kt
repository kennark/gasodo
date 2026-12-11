package com.gasodoapp.gasodo.ui.components.car

import com.gasodoapp.gasodo.core.database.entity.Car
import com.gasodoapp.gasodo.core.database.repository.CarRepository
import com.gasodoapp.gasodo.core.enums.FuelType
import com.gasodoapp.gasodo.core.settings.AppSettings
import com.gasodoapp.gasodo.core.settings.SettingsRepository
import com.gasodoapp.gasodo.ui.components.catalogue.NameError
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import java.util.UUID

/**
 * Unit tests for [CarEditorStateHolder].
 * Tests cover opening the dialog, editing its fields, the validation and the persistence, including
 * the "the first car becomes the active car" rule shared by every caller.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class CarEditorStateHolderTest {

    private lateinit var carRepository: CarRepository
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var stored: MutableStateFlow<List<Car>>
    private lateinit var settingsFlow: MutableStateFlow<AppSettings>

    @Before
    fun setup() {
        Dispatchers.setMain(StandardTestDispatcher())
        carRepository = mockk()
        settingsRepository = mockk()
        stored = MutableStateFlow(emptyList())
        every { carRepository.getAll() } returns stored
        coEvery { settingsRepository.setSelectedCarId(any()) } just runs

        settingsFlow = MutableStateFlow(AppSettings())
        every { settingsRepository.settings } returns settingsFlow
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `the dialog starts closed`() = runTest {
        // Arrange
        val holder = holder(this)

        // Assert
        assertThat(holder.state.value).isNull()
    }

    @Test
    fun `startNew opens the dialog for a car without id`() = runTest {
        // Arrange
        val holder = holder(this)

        // Act
        holder.startNew()

        // Assert
        val state = holder.state.value
        assertThat(state).isNotNull()
        assertThat(state?.isNew).isTrue()
        assertThat(state?.name).isEmpty()
    }

    @Test
    fun `startEdit prefills every attribute`() = runTest {
        // Arrange
        val car = makeCar(
            name = "Golf 7",
            make = "Volkswagen",
            model = "Golf",
            fuelType = FuelType.DIESEL,
            purchaseDate = LocalDate.of(2021, 4, 30),
            vin = "WVWZZZ",
            licensePlate = "123 ABC",
        )
        val holder = holder(this)

        // Act
        holder.startEdit(car)

        // Assert
        val state = holder.state.value
        assertThat(state?.id).isEqualTo(car.id)
        assertThat(state?.isNew).isFalse()
        assertThat(state?.name).isEqualTo("Golf 7")
        assertThat(state?.make).isEqualTo("Volkswagen")
        assertThat(state?.model).isEqualTo("Golf")
        assertThat(state?.fuelType).isEqualTo(FuelType.DIESEL)
        assertThat(state?.purchaseDate).isEqualTo(LocalDate.of(2021, 4, 30))
        assertThat(state?.vin).isEqualTo("WVWZZZ")
        assertThat(state?.licensePlate).isEqualTo("123 ABC")
    }

    @Test
    fun `startEdit fills absent optional attributes with empty strings`() = runTest {
        // Arrange
        val holder = holder(this)

        // Act
        holder.startEdit(Car(name = "Commuter"))

        // Assert
        val state = holder.state.value
        assertThat(state?.make).isEmpty()
        assertThat(state?.model).isEmpty()
        assertThat(state?.vin).isEmpty()
        assertThat(state?.licensePlate).isEmpty()
    }

    @Test
    fun `dismiss closes the dialog without saving`() = runTest {
        // Arrange
        val holder = holder(this)
        holder.startNew()
        holder.onNameChange("Discarded")

        // Act
        holder.dismiss()

        // Assert
        assertThat(holder.state.value).isNull()
        coVerify(exactly = 0) { carRepository.insert(any()) }
    }

    @Test
    fun `onNameChange clears a previous error`() = runTest {
        // Arrange
        val holder = holder(this)
        holder.startNew()
        holder.onNameChange(" ")
        holder.confirm()

        // Act
        holder.onNameChange("Fixed name")

        // Assert
        assertThat(holder.state.value?.nameError).isNull()
    }

    @Test
    fun `confirm with a blank name reports EMPTY and does not insert`() = runTest {
        // Arrange
        val holder = holder(this)
        holder.startNew()
        holder.onNameChange("   ")

        // Act
        holder.confirm()
        advanceUntilIdle()

        // Assert
        assertThat(holder.state.value?.nameError).isEqualTo(NameError.EMPTY)
        coVerify(exactly = 0) { carRepository.insert(any()) }
    }

    @Test
    fun `confirm rejects a duplicate name ignoring case`() = runTest {
        // Arrange
        stored.value = listOf(makeCar(name = "Golf 7"))
        every { carRepository.getAll() } returns flowOf(stored.value)
        val holder = holder(this)
        holder.startNew()
        holder.onNameChange("golf 7")

        // Act
        holder.confirm()
        advanceUntilIdle()

        // Assert
        assertThat(holder.state.value?.nameError).isEqualTo(NameError.DUPLICATE)
        coVerify(exactly = 0) { carRepository.insert(any()) }
    }

    @Test
    fun `confirm inserts a new car and closes the dialog`() = runTest {
        // Arrange
        val inserted = slot<Car>()
        coEvery { carRepository.insert(capture(inserted)) } just runs
        val holder = holder(this)
        holder.startNew()
        holder.onNameChange("Golf 7")

        // Act
        holder.confirm()
        advanceUntilIdle()

        // Assert
        assertThat(holder.state.value).isNull()
        assertThat(inserted.captured.name).isEqualTo("Golf 7")
    }

    /**
     * Keeps the onboarding flow working: the car created there has to be the one the app shows
     * events for, without the screen having to select it separately.
     */
    @Test
    fun `confirm makes the first car the active one`() = runTest {
        // Arrange
        coEvery { carRepository.insert(any()) } just runs
        val holder = holder(this)
        holder.startNew()
        holder.onNameChange("Golf 7")

        // Act
        holder.confirm()
        advanceUntilIdle()

        // Assert
        coVerify(exactly = 1) { settingsRepository.setSelectedCarId(any()) }
    }

    @Test
    fun `confirm keeps an existing selection`() = runTest {
        // Arrange
        coEvery { carRepository.insert(any()) } just runs
        val active = UUID.randomUUID()
        val activeCar = makeCar(id = active, name = "Passat")
        stored.value = listOf(activeCar)
        settingsFlow.value = AppSettings(selectedCarId = active)
        val holder = holder(this)
        holder.startNew()
        holder.onNameChange("Golf 7")

        // Act
        holder.confirm()
        advanceUntilIdle()

        // Assert
        coVerify(exactly = 0) { settingsRepository.setSelectedCarId(any()) }
    }

    @Test
    fun `confirm trims whitespace and stores blank optional fields as null`() = runTest {
        // Arrange
        val inserted = slot<Car>()
        coEvery { carRepository.insert(capture(inserted)) } just runs
        val holder = holder(this)
        holder.startNew()
        holder.onNameChange("  Golf 7  ")
        holder.onMakeChange("  ")
        holder.onModelChange("  Golf  ")

        // Act
        holder.confirm()
        advanceUntilIdle()

        // Assert
        assertThat(inserted.captured.name).isEqualTo("Golf 7")
        assertThat(inserted.captured.make).isNull()
        assertThat(inserted.captured.model).isEqualTo("Golf")
    }

    @Test
    fun `confirm updates an existing car instead of inserting it`() = runTest {
        // Arrange
        val existing = makeCar(name = "Golf 7")
        val updated = slot<Car>()
        coEvery { carRepository.getById(existing.id) } returns existing
        coEvery { carRepository.update(capture(updated)) } just runs
        val holder = holder(this)
        holder.startEdit(existing)
        holder.onNameChange("Golf 8")

        // Act
        holder.confirm()
        advanceUntilIdle()

        // Assert
        assertThat(holder.state.value).isNull()
        assertThat(updated.captured.id).isEqualTo(existing.id)
        assertThat(updated.captured.name).isEqualTo("Golf 8")
        coVerify(exactly = 0) { carRepository.insert(any()) }
    }

    @Test
    fun `editing a car does not treat its own name as duplicate`() = runTest {
        // Arrange
        val existing = makeCar(name = "Golf 7")
        stored.value = listOf(existing)
        coEvery { carRepository.getById(existing.id) } returns existing
        coEvery { carRepository.update(any()) } just runs
        val holder = holder(this)
        holder.startEdit(existing)

        // Act
        holder.confirm()
        advanceUntilIdle()

        // Assert
        assertThat(holder.state.value).isNull()
        coVerify(exactly = 1) { carRepository.update(any()) }
    }

    @Test
    fun `confirm reports the stored car to the caller`() = runTest {
        // Arrange
        coEvery { carRepository.insert(any()) } just runs
        val holder = holder(this)
        holder.startNew()
        holder.onNameChange("Golf 7")
        var saved: Car? = null

        // Act
        holder.confirm { car -> saved = car }
        advanceUntilIdle()

        // Assert
        assertThat(saved?.name).isEqualTo("Golf 7")
    }

    @Test
    fun `confirm without an open dialog does nothing`() = runTest {
        // Arrange
        val holder = holder(this)
        var saved: Car? = null

        // Act
        holder.confirm { car -> saved = car }
        advanceUntilIdle()

        // Assert
        assertThat(saved).isNull()
        coVerify(exactly = 0) { carRepository.insert(any()) }
    }

    private fun holder(scope: TestScope) = CarEditorStateHolder(
        scope = scope,
        carRepository = carRepository,
        settingsRepository = settingsRepository,
    )

    private fun makeCar(
        id: UUID = UUID.randomUUID(),
        name: String,
        make: String? = null,
        model: String? = null,
        fuelType: FuelType? = null,
        purchaseDate: LocalDate? = null,
        vin: String? = null,
        licensePlate: String? = null,
    ) = Car(
        id = id,
        name = name,
        make = make,
        model = model,
        fuelType = fuelType,
        purchaseDate = purchaseDate,
        vin = vin,
        licensePlate = licensePlate
    )
}
