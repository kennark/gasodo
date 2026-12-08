package com.gasodoapp.gasodo.core.database.repository

import com.gasodoapp.gasodo.core.database.dao.EventDao
import com.gasodoapp.gasodo.core.database.projections.DateMileage
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import java.util.UUID

/**
 * Unit tests for [EventRepositoryImpl].
 * Tests verify that the repository correctly delegates to the [EventDao].
 */
class EventRepositoryImplTest {

    private lateinit var dao: EventDao
    private lateinit var repository: EventRepository

    @Before
    fun setup() {
        dao = mockk()
        repository = EventRepositoryImpl(dao)
    }

    @Test
    fun `getDateWithHigherMileage delegates to DAO and returns result`() = runTest {
        // Arrange
        val expectedMileage = 50000L
        val expectedDate = LocalDate.of(2025, 6, 15)
        val expected = DateMileage(date = expectedDate, mileage = expectedMileage)
        val inputMileage = expectedMileage - 100

        coEvery { dao.getDateWithHigherMileage(inputMileage, null) } returns expected

        // Act
        val result = repository.getDateWithHigherMileage(inputMileage, null)

        // Assert
        assertThat(result).isEqualTo(expected)
        assertThat(result?.mileage).isEqualTo(expectedMileage)
        assertThat(result?.date).isEqualTo(expectedDate)

        coVerify { dao.getDateWithHigherMileage(inputMileage, null) }
    }

    @Test
    fun `getDateWithHigherMileage returns null when DAO returns null`() = runTest {
        // Arrange
        val inputMileage = 50000L
        coEvery { dao.getDateWithHigherMileage(inputMileage, null) } returns null

        // Act
        val result = repository.getDateWithHigherMileage(inputMileage, null)

        // Assert
        assertThat(result).isNull()

        coVerify { dao.getDateWithHigherMileage(inputMileage, null) }
    }

    @Test
    fun `getDateWithLowerMileage delegates to DAO and returns result`() = runTest {
        // Arrange
        val expectedMileage = 45000L
        val expectedDate = LocalDate.of(2025, 3, 20)
        val expected = DateMileage(date = expectedDate, mileage = expectedMileage)
        val inputMileage = expectedMileage + 100

        coEvery { dao.getDateWithLowerMileage(inputMileage, null) } returns expected

        // Act
        val result = repository.getDateWithLowerMileage(inputMileage, null)

        // Assert
        assertThat(result).isEqualTo(expected)
        assertThat(result?.mileage).isEqualTo(expectedMileage)
        assertThat(result?.date).isEqualTo(expectedDate)

        coVerify { dao.getDateWithLowerMileage(inputMileage, null) }
    }

    @Test
    fun `getDateWithLowerMileage returns null when DAO returns null`() = runTest {
        // Arrange
        val inputMileage = 50000L
        coEvery { dao.getDateWithLowerMileage(inputMileage, null) } returns null

        // Act
        val result = repository.getDateWithLowerMileage(inputMileage, null)

        // Assert
        assertThat(result).isNull()

        coVerify { dao.getDateWithLowerMileage(inputMileage, null) }
    }

    @Test
    fun `getHighestMileage delegates to DAO and returns result`() = runTest {
        // Arrange
        val expectedMileage = 98765L
        coEvery { dao.getHighestMileage(null) } returns expectedMileage

        // Act
        val result = repository.getHighestMileage(null)

        // Assert
        assertThat(result).isEqualTo(expectedMileage)

        coVerify { dao.getHighestMileage(null) }
    }

    @Test
    fun `getHighestMileage returns null when DAO returns null`() = runTest {
        // Arrange
        coEvery { dao.getHighestMileage(null) } returns null

        // Act
        val result = repository.getHighestMileage(null)

        // Assert
        assertThat(result).isNull()

        coVerify { dao.getHighestMileage(null) }
    }

    // region Car scoping

    @Test
    fun `getHighestMileage forwards the car id to DAO`() = runTest {
        // Arrange
        val carId = UUID.randomUUID()
        coEvery { dao.getHighestMileage(carId) } returns 1234L

        // Act
        val result = repository.getHighestMileage(carId)

        // Assert - the resolved car id is forwarded verbatim, and no unfiltered read happens
        coVerify(exactly = 1) { dao.getHighestMileage(carId) }
        coVerify(exactly = 0) { dao.getHighestMileage(null) }
        assertThat(result).isEqualTo(1234L)
    }

    @Test
    fun `getHighestMileage with a null car id passes null to DAO`() = runTest {
        // Arrange
        coEvery { dao.getHighestMileage(null) } returns null

        // Act
        repository.getHighestMileage(null)

        // Assert - null means "no filter", so the lookup spans every car's events
        coVerify(exactly = 1) { dao.getHighestMileage(null) }
    }

    @Test
    fun `getDateWithHigherMileage forwards the car id to DAO`() = runTest {
        // Arrange
        val carId = UUID.randomUUID()
        val mileage = 1000L
        coEvery {
            dao.getDateWithHigherMileage(mileage, carId)
        } returns DateMileage(date = LocalDate.of(2025, 1, 1), mileage = 2000L)

        // Act
        repository.getDateWithHigherMileage(mileage, carId)

        // Assert
        coVerify(exactly = 1) { dao.getDateWithHigherMileage(mileage, carId) }
        coVerify(exactly = 0) { dao.getDateWithHigherMileage(mileage, null) }
    }

    @Test
    fun `getDateWithLowerMileage forwards the car id to DAO`() = runTest {
        // Arrange
        val carId = UUID.randomUUID()
        val mileage = 1000L
        coEvery {
            dao.getDateWithLowerMileage(mileage, carId)
        } returns DateMileage(date = LocalDate.of(2024, 1, 1), mileage = 500L)

        // Act
        repository.getDateWithLowerMileage(mileage, carId)

        // Assert
        coVerify(exactly = 1) { dao.getDateWithLowerMileage(mileage, carId) }
        coVerify(exactly = 0) { dao.getDateWithLowerMileage(mileage, null) }
    }

    // endregion
}
