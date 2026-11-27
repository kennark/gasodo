package com.gasodoapp.gasodo.core.database.repository

import com.gasodoapp.gasodo.core.database.dao.CarDao
import com.gasodoapp.gasodo.core.database.entity.Car
import com.gasodoapp.gasodo.core.enums.FuelType
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import java.util.UUID

/**
 * Unit tests for [CarRepositoryImpl].
 * Tests verify CRUD operations correctly delegate to [CarDao].
 */
class CarRepositoryImplTest {

    private lateinit var dao: CarDao
    private lateinit var repository: CarRepository

    @Before
    fun setup() {
        dao = mockk()
        repository = CarRepositoryImpl(dao)
    }

    @Test
    fun `getAll returns Flow from DAO`() = runTest {
        // Arrange
        val expectedCars = listOf(
            makeCar(name = "Test car 1"),
            makeCar(name = "Test car 2")
        )
        every { dao.getAll() } returns flowOf(expectedCars)

        // Act
        var result: List<Car> = emptyList()
        repository.getAll().collect { value -> result = value }

        // Assert
        assertThat(result).isEqualTo(expectedCars)
        assertThat(result).hasSize(2)
    }

    @Test
    fun `getAll returns empty list when DAO returns empty`() = runTest {
        // Arrange
        every { dao.getAll() } returns flowOf(emptyList())

        // Act
        var result: List<Car> = emptyList()
        repository.getAll().collect { value -> result = value }

        // Assert
        assertThat(result).isEmpty()
    }

    @Test
    fun `getById delegates to DAO and returns result`() = runTest {
        // Arrange
        val expectedId = UUID.randomUUID()
        val expected = makeCar(id = expectedId, name = "Test Car")
        coEvery { dao.getById(expectedId) } returns expected

        // Act
        val result = repository.getById(expectedId)

        // Assert
        assertThat(result).isEqualTo(expected)
        assertThat(result?.id).isEqualTo(expectedId)

        coVerify { dao.getById(expectedId) }
    }

    @Test
    fun `getById returns null when DAO returns null`() = runTest {
        // Arrange
        val id = UUID.randomUUID()
        coEvery { dao.getById(id) } returns null

        // Act
        val result = repository.getById(id)

        // Assert
        assertThat(result).isNull()

        coVerify { dao.getById(id) }
    }

    @Test
    fun `insert delegates to DAO`() = runTest {
        // Arrange
        val car = makeCar()
        coEvery { dao.insert(car) } returns 1L

        // Act
        repository.insert(car)

        // Assert
        coVerify { dao.insert(car) }
    }

    @Test
    fun `update delegates to DAO`() = runTest {
        // Arrange
        val car = makeCar()
        coEvery { dao.update(car) } returns Unit

        // Act
        repository.update(car)

        // Assert
        coVerify { dao.update(car) }
    }

    @Test
    fun `delete delegates to DAO`() = runTest {
        // Arrange
        val car = makeCar()
        coEvery { dao.delete(car) } returns Unit

        // Act
        repository.delete(car)

        // Assert
        coVerify { dao.delete(car) }
    }

    @Test
    fun `countUsage delegates to DAO`() = runTest {
        // Arrange
        val id = UUID.randomUUID()
        coEvery { dao.countUsage(id) } returns 3

        // Act
        val result = repository.countUsage(id)

        // Assert
        assertThat(result).isEqualTo(3)
        coVerify { dao.countUsage(id) }
    }

    private fun makeCar(
        id: UUID = UUID.randomUUID(),
        name: String = "Test Car",
        make: String? = "Toyota",
        model: String? = "Corolla",
        fuelType: FuelType? = FuelType.PETROL,
        purchaseDate: LocalDate? = LocalDate.of(2020, 1, 1),
        vin: String? = "JTDBR32E720123456",
        licensePlate: String? = "ABC 123"
    ): Car {
        return Car(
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
}
