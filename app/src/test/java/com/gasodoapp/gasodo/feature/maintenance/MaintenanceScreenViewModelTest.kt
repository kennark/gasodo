@file:Suppress("UnusedFlow")

package com.gasodoapp.gasodo.feature.maintenance

import androidx.paging.PagingData
import com.gasodoapp.gasodo.core.database.entity.MaintenanceEvent
import com.gasodoapp.gasodo.core.database.junctions.MaintenanceEventWithServices
import com.gasodoapp.gasodo.core.database.repository.MaintenanceRepository
import com.gasodoapp.gasodo.core.database.repository.SavedLocationRepository
import com.gasodoapp.gasodo.core.settings.AppSettings
import com.gasodoapp.gasodo.core.settings.SettingsRepository
import com.gasodoapp.gasodo.core.settings.Units
import com.google.common.truth.Truth.assertThat
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch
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
 * Unit tests for [MaintenanceScreenViewModel].
 * Tests cover the multi-select state machine and the bulk delete it triggers.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class MaintenanceScreenViewModelTest {

    private lateinit var maintenanceRepository: MaintenanceRepository
    private lateinit var locationRepository: SavedLocationRepository
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var settingsFlow: MutableStateFlow<AppSettings>
    private lateinit var viewModel: MaintenanceScreenViewModel

    @Before
    fun setup() {
        Dispatchers.setMain(StandardTestDispatcher())
        maintenanceRepository = mockk(relaxed = true)
        locationRepository = mockk(relaxed = true)
        settingsRepository = mockk()
        settingsFlow = MutableStateFlow(AppSettings())
        every { maintenanceRepository.getAllByDatePaged(any()) } returns
                emptyFlow<PagingData<MaintenanceEventWithServices>>()
        // `eventCarIdFlow` is an extension property on the interface, so it cannot be mocked: the
        // real implementation is exercised by stubbing the `settings` flow it maps from.
        every { settingsRepository.settings } returns settingsFlow
        every { settingsRepository.units } returns MutableStateFlow(Units())
        viewModel = MaintenanceScreenViewModel(
            maintenanceRepository,
            locationRepository,
            settingsRepository
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `selection starts inactive and empty`() = runTest {
        // Assert
        assertThat(viewModel.selection.value.active).isFalse()
        assertThat(viewModel.selection.value.ids).isEmpty()
        assertThat(viewModel.selection.value.count).isEqualTo(0)
    }

    @Test
    fun `onSelectClick activates selection mode without selecting anything`() = runTest {
        // Act
        viewModel.onSelectClick()

        // Assert
        assertThat(viewModel.selection.value.active).isTrue()
        assertThat(viewModel.selection.value.ids).isEmpty()
        assertThat(viewModel.selection.value.count).isEqualTo(0)
    }

    @Test
    fun `onEventLongPress activates selection mode and selects the event`() = runTest {
        // Arrange
        val id = UUID.randomUUID()

        // Act
        viewModel.onEventLongPress(id)

        // Assert
        assertThat(viewModel.selection.value.active).isTrue()
        assertThat(viewModel.selection.value.ids).containsExactly(id)
        assertThat(viewModel.selection.value.count).isEqualTo(1)
    }

    @Test
    fun `onEventLongPress on an already selected event keeps it selected once`() = runTest {
        // Arrange
        val id = UUID.randomUUID()

        // Act
        viewModel.onEventLongPress(id)
        viewModel.onEventLongPress(id)

        // Assert
        assertThat(viewModel.selection.value.ids).containsExactly(id)
        assertThat(viewModel.selection.value.count).isEqualTo(1)
    }

    @Test
    fun `onEventLongPress adds to an existing selection`() = runTest {
        // Arrange
        val first = UUID.randomUUID()
        val second = UUID.randomUUID()

        // Act
        viewModel.onEventLongPress(first)
        viewModel.onEventLongPress(second)

        // Assert
        assertThat(viewModel.selection.value.ids).containsExactly(first, second)
        assertThat(viewModel.selection.value.count).isEqualTo(2)
    }

    @Test
    fun `onEventTap does nothing while selection mode is off`() = runTest {
        // Act
        viewModel.onEventTap(UUID.randomUUID())

        // Assert
        assertThat(viewModel.selection.value.active).isFalse()
        assertThat(viewModel.selection.value.ids).isEmpty()
    }

    @Test
    fun `onEventTap deselects an already selected event`() = runTest {
        // Arrange
        val kept = UUID.randomUUID()
        val removed = UUID.randomUUID()
        viewModel.onEventLongPress(kept)
        viewModel.onEventLongPress(removed)

        // Act
        viewModel.onEventTap(removed)

        // Assert
        assertThat(viewModel.selection.value.active).isTrue()
        assertThat(viewModel.selection.value.ids).containsExactly(kept)
    }

    @Test
    fun `onEventTap selects an unselected event while in selection mode`() = runTest {
        // Arrange
        val id = UUID.randomUUID()
        viewModel.onSelectClick()

        // Act
        viewModel.onEventTap(id)

        // Assert
        assertThat(viewModel.selection.value.ids).containsExactly(id)
    }

    @Test
    fun `deselecting the last event leaves selection mode`() = runTest {
        // Arrange
        val id = UUID.randomUUID()
        viewModel.onEventLongPress(id)

        // Act
        viewModel.onEventTap(id)

        // Assert
        assertThat(viewModel.selection.value.active).isFalse()
        assertThat(viewModel.selection.value.ids).isEmpty()
    }

    @Test
    fun `onClearSelection returns to the initial state`() = runTest {
        // Arrange
        viewModel.onEventLongPress(UUID.randomUUID())
        viewModel.onEventLongPress(UUID.randomUUID())

        // Act
        viewModel.onClearSelection()

        // Assert
        assertThat(viewModel.selection.value.active).isFalse()
        assertThat(viewModel.selection.value.ids).isEmpty()
    }

    @Test
    fun `onDeleteSelected deletes exactly the selected events and clears the selection`() =
        runTest {
            // Arrange
            val first = UUID.randomUUID()
            val second = UUID.randomUUID()
            viewModel.onEventLongPress(first)
            viewModel.onEventLongPress(second)

            // Act
            viewModel.onDeleteSelected()
            advanceUntilIdle()

            // Assert
            coVerify(exactly = 1) {
                maintenanceRepository.deleteByIds(match<Collection<UUID>> {
                    it.toSet() == setOf(first, second)
                })
            }
            assertThat(viewModel.selection.value.active).isFalse()
            assertThat(viewModel.selection.value.ids).isEmpty()
        }

    @Test
    fun `onDeleteSelected does nothing when nothing is selected`() = runTest {
        // Act
        viewModel.onDeleteSelected()
        advanceUntilIdle()

        // Assert
        coVerify(exactly = 0) { maintenanceRepository.deleteByIds(any()) }
        assertThat(viewModel.selection.value.active).isFalse()
    }

    @Test
    fun `deleting a single event still delegates to the repository`() = runTest {
        // Arrange
        val eventWithServices = mockk<MaintenanceEventWithServices>(relaxed = true)

        // Act
        viewModel.onDeleteMaintenanceEvent(eventWithServices)
        advanceUntilIdle()

        // Assert
        coVerify(exactly = 1) { maintenanceRepository.delete(eventWithServices.event) }
        coVerify(exactly = 0) { maintenanceRepository.deleteByIds(any()) }
    }

    // region Car scoping

    @Test
    fun `single car mode reads every event by passing a null car id`() = runTest {
        // Arrange
        backgroundScope.launch { viewModel.pagedItems.collect() }

        // Act
        advanceUntilIdle()

        // Assert - null means "no filter", which is how single car mode behaves
        verify(exactly = 1) { maintenanceRepository.getAllByDatePaged(null) }
    }

    @Test
    fun `multi car mode reads the selected car only`() = runTest {
        // Arrange
        val carId = UUID.randomUUID()
        settingsFlow.value = AppSettings(multiCarMode = true, selectedCarId = carId)
        backgroundScope.launch { viewModel.pagedItems.collect() }

        // Act
        advanceUntilIdle()

        // Assert
        verify(exactly = 1) { maintenanceRepository.getAllByDatePaged(carId) }
        verify(exactly = 0) { maintenanceRepository.getAllByDatePaged(null) }
    }

    @Test
    fun `switching car rebuilds the pager with the newly selected car id`() = runTest {
        // Arrange
        val firstCar = UUID.randomUUID()
        val secondCar = UUID.randomUUID()
        backgroundScope.launch { viewModel.pagedItems.collect() }
        advanceUntilIdle()
        settingsFlow.value = AppSettings(multiCarMode = true, selectedCarId = firstCar)
        advanceUntilIdle()

        // Act
        settingsFlow.value = AppSettings(multiCarMode = true, selectedCarId = secondCar)
        advanceUntilIdle()

        // Assert - flatMapLatest rebuilt the pager for the new car
        verify(exactly = 1) { maintenanceRepository.getAllByDatePaged(firstCar) }
        verify(exactly = 1) { maintenanceRepository.getAllByDatePaged(secondCar) }
    }

    @Test
    fun `an unrelated settings change does not rebuild the pager`() = runTest {
        // Arrange
        val carId = UUID.randomUUID()
        backgroundScope.launch { viewModel.pagedItems.collect() }
        advanceUntilIdle()
        settingsFlow.value = AppSettings(multiCarMode = true, selectedCarId = carId)
        advanceUntilIdle()

        // Act - theme change leaves the resolved car id untouched
        settingsFlow.value = settingsFlow.value.copy(useDynamicTheme = false)
        advanceUntilIdle()

        // Assert
        verify(exactly = 1) { maintenanceRepository.getAllByDatePaged(carId) }
    }

    // endregion

    // region Expansion

    @Test
    fun `expanded ids start empty`() = runTest {
        // Assert
        assertThat(viewModel.expandedIds.value).isEmpty()
    }

    @Test
    fun `onToggleExpanded opens a closed event`() = runTest {
        // Arrange
        val id = UUID.randomUUID()

        // Act
        viewModel.onToggleExpanded(id)

        // Assert
        assertThat(viewModel.expandedIds.value).containsExactly(id)
    }

    @Test
    fun `onToggleExpanded closes an already open event`() = runTest {
        // Arrange
        val id = UUID.randomUUID()
        viewModel.onToggleExpanded(id)

        // Act
        viewModel.onToggleExpanded(id)

        // Assert
        assertThat(viewModel.expandedIds.value).isEmpty()
    }

    @Test
    fun `onToggleExpanded keeps several events open at once`() = runTest {
        // Arrange
        val first = UUID.randomUUID()
        val second = UUID.randomUUID()

        // Act
        viewModel.onToggleExpanded(first)
        viewModel.onToggleExpanded(second)

        // Assert
        assertThat(viewModel.expandedIds.value).containsExactly(first, second)
    }

    @Test
    fun `onCollapseAll closes every open event`() = runTest {
        // Arrange
        viewModel.onToggleExpanded(UUID.randomUUID())
        viewModel.onToggleExpanded(UUID.randomUUID())

        // Act
        viewModel.onCollapseAll()

        // Assert
        assertThat(viewModel.expandedIds.value).isEmpty()
    }

    @Test
    fun `deleting a single event closes it if it was open`() = runTest {
        // Arrange
        val id = UUID.randomUUID()
        val event = mockk<MaintenanceEvent>(relaxed = true)
        every { event.id } returns id
        val eventWithServices = mockk<MaintenanceEventWithServices>(relaxed = true)
        every { eventWithServices.event } returns event
        viewModel.onToggleExpanded(id)

        // Act
        viewModel.onDeleteMaintenanceEvent(eventWithServices)
        advanceUntilIdle()

        // Assert
        assertThat(viewModel.expandedIds.value).isEmpty()
    }

    @Test
    fun `onDeleteSelected closes every deleted event`() = runTest {
        // Arrange
        val first = UUID.randomUUID()
        val second = UUID.randomUUID()
        val kept = UUID.randomUUID()
        viewModel.onToggleExpanded(first)
        viewModel.onToggleExpanded(second)
        viewModel.onToggleExpanded(kept)
        viewModel.onEventLongPress(first)
        viewModel.onEventLongPress(second)

        // Act
        viewModel.onDeleteSelected()
        advanceUntilIdle()

        // Assert
        assertThat(viewModel.expandedIds.value).containsExactly(kept)
    }

    // endregion
}
