package com.gasodoapp.gasodo.feature.manage.carselect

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
import java.time.LocalDate
import java.util.UUID

/**
 * Unit tests for [CarSelectScreenViewModel].
 * Tests cover listing/filtering, the active car selection, the create/edit dialog and the delete
 * confirmation flow.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class CarSelectScreenViewModelTest {

    private lateinit var repository: CarRepository
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var viewModel: CarSelectScreenViewModel
    private lateinit var stored: MutableStateFlow<List<Car>>
    private lateinit var settingsFlow: MutableStateFlow<AppSettings>

    @Before
    fun setup() {
        Dispatchers.setMain(StandardTestDispatcher())
        repository = mockk()
        settingsRepository = mockk()
        stored = MutableStateFlow(emptyList())
        every { repository.getAll() } returns stored
        coEvery { repository.countUsage(any()) } returns 0
        // By default the deleted car is the last one left in the catalogue.
        coEvery { repository.getNext(any()) } returns null

        // `settings` is exposed as a StateFlow backed by the repository flow, so stubbing it is
        // enough for the ViewModel to observe AppSettings.
        settingsFlow = MutableStateFlow(AppSettings())
        every { settingsRepository.settings } returns settingsFlow
        coEvery { settingsRepository.setSelectedCarId(any()) } just runs

        viewModel = CarSelectScreenViewModel(repository, settingsRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `visible cars are empty by default`() = runTest {
        // Arrange
        val job = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.visibleCars.collect {}
        }

        // Act
        advanceUntilIdle()

        // Assert
        assertThat(viewModel.visibleCars.value).isEmpty()
        assertThat(viewModel.searchQuery.value).isEmpty()
        assertThat(viewModel.editor.value).isNull()
        assertThat(viewModel.pendingDelete.value).isNull()

        job.cancel()
    }

    @Test
    fun `visible cars are sorted alphabetically ignoring case`() = runTest {
        // Arrange
        stored.value = listOf(
            makeCar(name = "golf"),
            makeCar(name = "Audi"),
            makeCar(name = "bmw")
        )
        val job = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.visibleCars.collect {}
        }

        // Act
        advanceUntilIdle()

        // Assert
        assertThat(viewModel.visibleCars.value.map { it.name })
            .containsExactly("Audi", "bmw", "golf")
            .inOrder()

        job.cancel()
    }

    @Test
    fun `search query filters cars case insensitively`() = runTest {
        // Arrange
        stored.value = listOf(
            makeCar(name = "Golf 7"),
            makeCar(name = "Passat"),
            makeCar(name = "golf variant")
        )
        val job = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.visibleCars.collect {}
        }

        // Act
        viewModel.onSearchQueryChange("GOLF")
        advanceUntilIdle()

        // Assert
        assertThat(viewModel.visibleCars.value.map { it.name })
            .containsExactly("Golf 7", "golf variant")
            .inOrder()

        job.cancel()
    }

    @Test
    fun `settings are exposed from the repository`() = runTest {
        // Arrange
        val carId = UUID.randomUUID()
        settingsFlow.value = AppSettings(selectedCarId = carId)
        val job = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.settings.collect {}
        }

        // Act
        advanceUntilIdle()

        // Assert
        assertThat(viewModel.settings.value.selectedCarId).isEqualTo(carId)

        job.cancel()
    }

    @Test
    fun `onCreateClick opens an empty new editor`() {
        // Act
        viewModel.onCreateClick()

        // Assert
        val editor = viewModel.editor.value
        assertThat(editor).isNotNull()
        assertThat(editor!!.isNew).isTrue()
        assertThat(editor.id).isNull()
        assertThat(editor.name).isEmpty()
        assertThat(editor.make).isEmpty()
        assertThat(editor.model).isEmpty()
        assertThat(editor.fuelType).isNull()
        assertThat(editor.purchaseDate).isNull()
        assertThat(editor.vin).isEmpty()
        assertThat(editor.licensePlate).isEmpty()
    }

    @Test
    fun `onEditClick opens an editor prefilled with the car`() {
        // Arrange
        val car = makeCar(
            name = "Golf 7",
            make = "Volkswagen",
            model = "7",
            fuelType = FuelType.DIESEL,
            purchaseDate = LocalDate.of(2021, 4, 1),
            vin = "WVWZZZ123",
            licensePlate = "B-AB 1234"
        )

        // Act
        viewModel.onEditClick(car)

        // Assert
        val editor = viewModel.editor.value
        assertThat(editor?.id).isEqualTo(car.id)
        assertThat(editor?.isNew).isFalse()
        assertThat(editor?.name).isEqualTo("Golf 7")
        assertThat(editor?.make).isEqualTo("Volkswagen")
        assertThat(editor?.model).isEqualTo("7")
        assertThat(editor?.fuelType).isEqualTo(FuelType.DIESEL)
        assertThat(editor?.purchaseDate).isEqualTo(LocalDate.of(2021, 4, 1))
        assertThat(editor?.vin).isEqualTo("WVWZZZ123")
        assertThat(editor?.licensePlate).isEqualTo("B-AB 1234")
    }

    @Test
    fun `onEditorConfirm inserts a trimmed car and closes the dialog`() = runTest {
        // Arrange
        val captured = slot<Car>()
        coEvery { repository.insert(capture(captured)) } just runs
        viewModel.onCreateClick()
        viewModel.onEditorNameChange("  New Car  ")
        viewModel.onEditorMakeChange("   ")
        viewModel.onEditorModelChange("   ")
        viewModel.onEditorVinChange("   ")
        viewModel.onEditorLicensePlateChange("   ")

        // Act
        viewModel.onEditorConfirm()
        advanceUntilIdle()

        // Assert
        assertThat(captured.captured.name).isEqualTo("New Car")
        assertThat(captured.captured.make).isNull()
        assertThat(captured.captured.model).isNull()
        assertThat(captured.captured.vin).isNull()
        assertThat(captured.captured.licensePlate).isNull()
        assertThat(viewModel.editor.value).isNull()
    }

    @Test
    fun `onEditorConfirm makes the first car active when nothing was selected`() = runTest {
        // Arrange: no car is selected yet, so the newly created car becomes the active one.
        val inserted = slot<Car>()
        // MockK can only capture non-null types, which is fine here: this case stores an id.
        val selected = slot<UUID>()
        val settingsJob = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.settings.collect {}
        }
        advanceUntilIdle()
        coEvery { repository.insert(capture(inserted)) } just runs
        coEvery { settingsRepository.setSelectedCarId(capture(selected)) } just runs
        viewModel.onCreateClick()
        viewModel.onEditorNameChange("Golf")

        // Act
        viewModel.onEditorConfirm()
        advanceUntilIdle()

        // Assert
        assertThat(selected.captured).isNotNull()
        assertThat(selected.captured).isEqualTo(inserted.captured.id)

        settingsJob.cancel()
    }

    @Test
    fun `onEditorConfirm keeps an existing selection when creating another car`() = runTest {
        // Arrange
        val activeId = UUID.randomUUID()
        settingsFlow.value = AppSettings(selectedCarId = activeId)
        val settingsJob = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.settings.collect {}
        }
        advanceUntilIdle()
        coEvery { repository.insert(any()) } just runs
        viewModel.onCreateClick()
        viewModel.onEditorNameChange("Golf")

        // Act
        viewModel.onEditorConfirm()
        advanceUntilIdle()

        // Assert
        coVerify(exactly = 0) { settingsRepository.setSelectedCarId(any()) }

        settingsJob.cancel()
    }

    @Test
    fun `onEditorConfirm updates an existing car keeping its id and purchase date`() = runTest {
        // Arrange
        val existing = makeCar(
            name = "Golf 7",
            make = "Volkswagen",
            model = "7",
            fuelType = FuelType.DIESEL,
            purchaseDate = LocalDate.of(2021, 4, 1),
            vin = "WVWZZZ123",
            licensePlate = "B-AB 1234"
        )
        val captured = slot<Car>()
        stored.value = listOf(existing)
        coEvery { repository.getById(existing.id) } returns existing
        coEvery { repository.update(capture(captured)) } just runs

        viewModel.onEditClick(existing)
        viewModel.onEditorNameChange("Golf 8")
        viewModel.onEditorModelChange("8")

        // Act
        viewModel.onEditorConfirm()
        advanceUntilIdle()

        // Assert
        assertThat(captured.captured.id).isEqualTo(existing.id)
        assertThat(captured.captured.name).isEqualTo("Golf 8")
        assertThat(captured.captured.model).isEqualTo("8")
        assertThat(captured.captured.purchaseDate).isEqualTo(LocalDate.of(2021, 4, 1))
        assertThat(captured.captured.fuelType).isEqualTo(FuelType.DIESEL)
        assertThat(captured.captured.vin).isEqualTo("WVWZZZ123")
        assertThat(captured.captured.licensePlate).isEqualTo("B-AB 1234")
        assertThat(viewModel.editor.value).isNull()
    }

    @Test
    fun `onEditorConfirm rejects a blank name`() = runTest {
        // Arrange
        viewModel.onCreateClick()
        viewModel.onEditorNameChange("   ")

        // Act
        viewModel.onEditorConfirm()
        advanceUntilIdle()

        // Assert
        assertThat(viewModel.editor.value?.nameError).isEqualTo(NameError.EMPTY)
        assertThat(viewModel.editor.value).isNotNull()
        coVerify(exactly = 0) { repository.insert(any()) }
    }

    @Test
    fun `onEditorConfirm rejects a duplicate name from another car`() = runTest {
        // Arrange
        stored.value = listOf(makeCar(name = "Golf 7"))
        every { repository.getAll() } returns flowOf(stored.value)
        viewModel.onCreateClick()
        viewModel.onEditorNameChange("golf 7")

        // Act
        viewModel.onEditorConfirm()
        advanceUntilIdle()

        // Assert
        assertThat(viewModel.editor.value?.nameError).isEqualTo(NameError.DUPLICATE)
        coVerify(exactly = 0) { repository.insert(any()) }
    }

    @Test
    fun `editing a car does not treat its own name as duplicate`() = runTest {
        // Arrange
        val existing = makeCar(name = "Golf 7")
        val updated = slot<Car>()
        stored.value = listOf(existing)
        coEvery { repository.getById(existing.id) } returns existing
        coEvery { repository.update(capture(updated)) } just runs

        viewModel.onEditClick(existing)
        viewModel.onEditorNameChange("Golf 7")

        // Act
        viewModel.onEditorConfirm()
        advanceUntilIdle()

        // Assert
        assertThat(viewModel.editor.value).isNull()
        coVerify(exactly = 1) { repository.update(any()) }
    }

    @Test
    fun `onEditorNameChange clears a previous error`() {
        // Arrange
        viewModel.onCreateClick()
        viewModel.onEditorNameChange(" ")
        viewModel.onEditorConfirm()

        // Act
        viewModel.onEditorNameChange("Fixed name")

        // Assert
        assertThat(viewModel.editor.value?.nameError).isNull()
    }

    @Test
    fun `onSelectClick stores the car as active`() = runTest {
        // Arrange
        val car = makeCar(name = "Golf 7")

        // Act
        viewModel.onSelectClick(car)
        advanceUntilIdle()

        // Assert
        coVerify(exactly = 1) { settingsRepository.setSelectedCarId(car.id) }
    }

    @Test
    fun `onSelectClick does nothing when the car is already active`() = runTest {
        // Arrange
        val car = makeCar(name = "Golf 7")
        settingsFlow.value = AppSettings(selectedCarId = car.id)
        val settingsJob = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.settings.collect {}
        }
        advanceUntilIdle()

        // Act
        viewModel.onSelectClick(car)
        advanceUntilIdle()

        // Assert
        coVerify(exactly = 0) { settingsRepository.setSelectedCarId(any()) }

        settingsJob.cancel()
    }

    @Test
    fun `onDeleteClick loads the usage count`() = runTest {
        // Arrange
        val car = makeCar(name = "Golf 7")
        coEvery { repository.countUsage(car.id) } returns 4

        // Act
        viewModel.onDeleteClick(car)
        advanceUntilIdle()

        // Assert
        val pending = viewModel.pendingDelete.value
        assertThat(pending?.target).isEqualTo(car)
        assertThat(pending?.usageCount).isEqualTo(4)
    }

    @Test
    fun `onDeleteClick flags that the active car will clear the selection`() = runTest {
        // Arrange
        val active = makeCar(name = "Golf 7")
        val other = makeCar(name = "Passat")
        settingsFlow.value = AppSettings(selectedCarId = active.id)
        val settingsJob = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.settings.collect {}
        }
        advanceUntilIdle()

        // Act
        viewModel.onDeleteClick(active)
        val activePending = viewModel.pendingDelete.value
        viewModel.onDeleteClick(other)
        val otherPending = viewModel.pendingDelete.value
        advanceUntilIdle()

        // Assert
        assertThat(activePending?.clearsSelection).isTrue()
        assertThat(otherPending?.clearsSelection).isFalse()

        settingsJob.cancel()
    }

    @Test
    fun `onDeleteConfirm deletes the active car and clears the selection when no car is left`() =
        runTest {
            // Arrange
            val car = makeCar(name = "Golf 7")
            settingsFlow.value = AppSettings(selectedCarId = car.id)
            val settingsJob = launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.settings.collect {}
            }
            advanceUntilIdle()
            coEvery { repository.delete(car) } just runs
            viewModel.onDeleteClick(car)
            advanceUntilIdle()

            // Act
            viewModel.onDeleteConfirm(car)
            advanceUntilIdle()

            // Assert
            coVerify(exactly = 1) { settingsRepository.setSelectedCarId(null) }
            coVerify(exactly = 1) { repository.delete(car) }
            assertThat(viewModel.pendingDelete.value).isNull()

            settingsJob.cancel()
        }

    @Test
    fun `onDeleteConfirm selects the next car when the active car is deleted`() = runTest {
        // Arrange
        val car = makeCar(name = "Golf 7")
        val next = makeCar(name = "Passat")
        settingsFlow.value = AppSettings(selectedCarId = car.id)
        val settingsJob = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.settings.collect {}
        }
        advanceUntilIdle()
        coEvery { repository.getNext(car.id) } returns next
        coEvery { repository.delete(car) } just runs
        viewModel.onDeleteClick(car)
        advanceUntilIdle()

        // Act
        viewModel.onDeleteConfirm(car)
        advanceUntilIdle()

        // Assert
        coVerify(exactly = 1) { settingsRepository.setSelectedCarId(next.id) }
        coVerify(exactly = 1) { repository.delete(car) }

        settingsJob.cancel()
    }

    @Test
    fun `onDeleteConfirm keeps the selection when deleting another car`() = runTest {
        // Arrange
        val other = makeCar(name = "Passat")
        val car = makeCar(name = "Golf 7")
        settingsFlow.value = AppSettings(selectedCarId = other.id)
        val settingsJob = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.settings.collect {}
        }
        advanceUntilIdle()
        coEvery { repository.delete(car) } just runs
        viewModel.onDeleteClick(car)
        advanceUntilIdle()

        // Act
        viewModel.onDeleteConfirm(car)
        advanceUntilIdle()

        // Assert
        coVerify(exactly = 0) { settingsRepository.setSelectedCarId(any()) }
        coVerify(exactly = 0) { repository.getNext(any()) }
        coVerify(exactly = 1) { repository.delete(car) }

        settingsJob.cancel()
    }

    @Test
    fun `onDeleteConfirm still deletes when the dialog already dismissed itself`() = runTest {
        // Arrange: DeleteDialog calls onDismissRequest before onConfirmRequest, so the pending
        // delete may already be cleared by the time the confirm runs.
        val car = makeCar(name = "Golf 7")
        coEvery { repository.delete(car) } just runs
        viewModel.onDeleteClick(car)
        advanceUntilIdle()
        viewModel.onDeleteDismiss()

        // Act
        viewModel.onDeleteConfirm(car)
        advanceUntilIdle()

        // Assert
        coVerify(exactly = 1) { repository.delete(car) }
    }

    @Test
    fun `onDeleteDismiss closes the dialog without deleting`() = runTest {
        // Arrange
        val car = makeCar(name = "Golf 7")
        viewModel.onDeleteClick(car)
        advanceUntilIdle()

        // Act
        viewModel.onDeleteDismiss()

        // Assert
        assertThat(viewModel.pendingDelete.value).isNull()
        coVerify(exactly = 0) { repository.delete(any()) }
    }

    @Test
    fun `onEditorDismiss closes the dialog without saving`() {
        // Arrange
        viewModel.onCreateClick()
        viewModel.onEditorNameChange("Discarded")

        // Act
        viewModel.onEditorDismiss()

        // Assert
        assertThat(viewModel.editor.value).isNull()
        coVerify(exactly = 0) { repository.insert(any()) }
    }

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
