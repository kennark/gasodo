package com.gasodoapp.gasodo

import com.gasodoapp.gasodo.core.database.entity.Car
import com.gasodoapp.gasodo.core.database.repository.CarRepository
import com.gasodoapp.gasodo.core.enums.ThemeMode
import com.gasodoapp.gasodo.core.settings.AppSettings
import com.gasodoapp.gasodo.core.settings.SettingsRepository
import com.google.common.truth.Truth.assertThat
import io.mockk.every
import io.mockk.mockk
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
 * Unit tests for [MainViewModel].
 * Tests cover the preferences the theme is resolved from and the decision whether the first run
 * onboarding still has to be shown, both of which have to be known before the UI tree is composed.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModelTest {

    private lateinit var repository: SettingsRepository
    private lateinit var carRepository: CarRepository
    private lateinit var stored: MutableStateFlow<AppSettings>
    private lateinit var onboardingStored: MutableStateFlow<Boolean>
    private lateinit var cars: MutableStateFlow<List<Car>>

    @Before
    fun setup() {
        Dispatchers.setMain(StandardTestDispatcher())
        repository = mockk()
        carRepository = mockk()
        stored = MutableStateFlow(AppSettings())
        onboardingStored = MutableStateFlow(false)
        cars = MutableStateFlow(emptyList())
        every { repository.settings } returns stored
        every { repository.onboardingCompleted } returns onboardingStored
        every { carRepository.getAll() } returns cars
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /**
     * The flow is started eagerly, so the value is available without an active collector.
     */
    @Test
    fun `theme mode defaults to SYSTEM`() = runTest {
        // Arrange
        val viewModel = MainViewModel(repository, carRepository)
        advanceUntilIdle()

        // Act
        val themeMode = viewModel.themeMode.value

        // Assert
        assertThat(themeMode).isEqualTo(ThemeMode.SYSTEM)
    }

    @Test
    fun `stored theme mode is exposed before collection starts`() = runTest {
        // Arrange
        stored.value = AppSettings(themeMode = ThemeMode.DARK)
        val viewModel = MainViewModel(repository, carRepository)

        // Act
        advanceUntilIdle()

        // Assert
        assertThat(viewModel.themeMode.value).isEqualTo(ThemeMode.DARK)
    }

    @Test
    fun `dynamic theme defaults to enabled`() = runTest {
        // Arrange
        val viewModel = MainViewModel(repository, carRepository)
        advanceUntilIdle()

        // Act
        val useDynamicTheme = viewModel.useDynamicTheme.value

        // Assert
        assertThat(useDynamicTheme).isTrue()
    }

    @Test
    fun `stored dynamic theme is exposed before collection starts`() = runTest {
        // Arrange
        stored.value = AppSettings(useDynamicTheme = false)
        val viewModel = MainViewModel(repository, carRepository)

        // Act
        advanceUntilIdle()

        // Assert
        assertThat(viewModel.useDynamicTheme.value).isFalse()
    }

    /**
     * A change stored by the settings screen has to reach the already running activity, otherwise
     * toggling the switch would need a restart to take effect.
     */
    @Test
    fun `a stored change is picked up by the exposed state`() = runTest {
        // Arrange
        val viewModel = MainViewModel(repository, carRepository)
        advanceUntilIdle()

        // Act
        stored.value = AppSettings(themeMode = ThemeMode.LIGHT, useDynamicTheme = false)
        advanceUntilIdle()

        // Assert
        assertThat(viewModel.themeMode.value).isEqualTo(ThemeMode.LIGHT)
        assertThat(viewModel.useDynamicTheme.value).isFalse()
    }

    /**
     * The two appearance settings are independent, so one must not overwrite the other.
     */
    @Test
    fun `theme mode and dynamic theme are resolved independently`() = runTest {
        // Arrange
        stored.value = AppSettings(themeMode = ThemeMode.DARK, useDynamicTheme = true)
        val viewModel = MainViewModel(repository, carRepository)

        // Act
        advanceUntilIdle()

        // Assert
        assertThat(viewModel.themeMode.value).isEqualTo(ThemeMode.DARK)
        assertThat(viewModel.useDynamicTheme.value).isTrue()
    }

    /**
     * A fresh installation has no flag and no car, which is exactly the state the onboarding flow is
     * there for.
     */
    @Test
    fun `onboarding is required on a fresh installation`() = runTest {
        // Arrange
        val viewModel = MainViewModel(repository, carRepository)

        // Act
        advanceUntilIdle()

        // Assert
        assertThat(viewModel.onboardingRequired.value).isTrue()
    }

    @Test
    fun `onboarding is not required once the flag is stored`() = runTest {
        // Arrange
        onboardingStored.value = true
        val viewModel = MainViewModel(repository, carRepository)

        // Act
        advanceUntilIdle()

        // Assert
        assertThat(viewModel.onboardingRequired.value).isFalse()
    }

    /**
     * Installations that predate the flag already hold a car, so an update must not send them
     * through onboarding again.
     */
    @Test
    fun `an existing car makes onboarding unnecessary`() = runTest {
        // Arrange
        cars.value = listOf(Car(name = "Golf 7"))
        val viewModel = MainViewModel(repository, carRepository)

        // Act
        advanceUntilIdle()

        // Assert
        assertThat(viewModel.onboardingRequired.value).isFalse()
    }

    /**
     * Deleting the last car must not bring the flow back, because finishing stored the
     * flag.
     */
    @Test
    fun `deleting every car does not bring onboarding back`() = runTest {
        // Arrange
        onboardingStored.value = true
        cars.value = listOf(Car(name = "Golf 7"))
        val viewModel = MainViewModel(repository, carRepository)
        advanceUntilIdle()

        // Act
        cars.value = emptyList()
        advanceUntilIdle()

        // Assert
        assertThat(viewModel.onboardingRequired.value).isFalse()
    }

    /**
     * The start destination cannot be picked before both sources have answered, otherwise a stored
     * car would be ignored and onboarding would flash on an existing installation.
     */
    @Test
    fun `the decision stays unknown until the stored flag is read`() = runTest {
        // Arrange
        every { repository.onboardingCompleted } returns MutableSharedFlow()
        val viewModel = MainViewModel(repository, carRepository)

        // Act
        advanceUntilIdle()

        // Assert
        assertThat(viewModel.onboardingRequired.value).isNull()
    }
}
