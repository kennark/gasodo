@file:Suppress("UnusedFlow")

package com.gasodoapp.gasodo.core.database.repository

import androidx.paging.PagingSource
import com.gasodoapp.gasodo.core.database.AppDatabase
import com.gasodoapp.gasodo.core.database.BaseColumns
import com.gasodoapp.gasodo.core.database.dao.MaintenanceEventDao
import com.gasodoapp.gasodo.core.database.dao.UsedMaintenanceServiceDao
import com.gasodoapp.gasodo.core.database.entity.MaintenanceEvent
import com.gasodoapp.gasodo.core.database.junctions.MaintenanceEventWithServices
import com.gasodoapp.gasodo.core.enums.PaymentMethod
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import io.mockk.verify
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate
import java.util.UUID

/**
 * Unit tests for [MaintenanceRepositoryImpl].
 * Tests verify CRUD operations correctly delegate to [MaintenanceEventDao].
 */
class MaintenanceRepositoryImplTest {

    private lateinit var db: AppDatabase
    private lateinit var eventDao: MaintenanceEventDao
    private lateinit var usedServiceDao: UsedMaintenanceServiceDao
    private lateinit var repository: MaintenanceRepository

    @Before
    fun setup() {
        db = mockk()
        eventDao = mockk()
        usedServiceDao = mockk()
        repository = MaintenanceRepositoryImpl(db, eventDao, usedServiceDao)
    }

    @Test
    fun `getAll delegates to DAO and returns Flow`() = runTest {
        // Arrange
        val pagingSource = mockk<PagingSource<Int, MaintenanceEventWithServices>>()
        every { pagingSource.registerInvalidatedCallback(any()) } just runs
        every { eventDao.getAllWithServiceTypesOrderByDate(null) } returns pagingSource

        // Act
        val result = repository.getAllByDatePaged(null)
        // trigger a collection from DAO
        result.take(1).collect()

        // Assert
        assertThat(result).isInstanceOf(Flow::class.java)
        verify(exactly = 1) { eventDao.getAllWithServiceTypesOrderByDate(null) }
    }

    // region Car scoping

    @Test
    fun `getAllByDatePaged forwards the car id to the DAO paging source factory`() = runTest {
        // Arrange
        val carId = UUID.randomUUID()
        val pagingSource = mockk<PagingSource<Int, MaintenanceEventWithServices>>()
        every { pagingSource.registerInvalidatedCallback(any()) } just runs
        every { eventDao.getAllWithServiceTypesOrderByDate(carId) } returns pagingSource

        // Act
        repository.getAllByDatePaged(carId).take(1).collect()

        // Assert
        verify(exactly = 1) { eventDao.getAllWithServiceTypesOrderByDate(carId) }
    }

    @Test
    fun `getAllByDatePaged with a null car id asks the DAO for every event`() = runTest {
        // Arrange
        val pagingSource = mockk<PagingSource<Int, MaintenanceEventWithServices>>()
        every { pagingSource.registerInvalidatedCallback(any()) } just runs
        every { eventDao.getAllWithServiceTypesOrderByDate(null) } returns pagingSource

        // Act
        repository.getAllByDatePaged(null).take(1).collect()

        // Assert - null means "no filter", so single car mode keeps reading every stored event
        verify(exactly = 1) { eventDao.getAllWithServiceTypesOrderByDate(null) }
    }

    @Test
    fun `getAllWithinTime forwards the car id to the DAO`() = runTest {
        // Arrange
        val start = LocalDate.of(2025, 1, 1)
        val end = LocalDate.of(2025, 12, 31)
        val carId = UUID.randomUUID()
        every { eventDao.getAllInDateRange(start, end, carId) } returns flowOf(emptyList())

        // Act
        var result: List<MaintenanceEventWithServices> = emptyList()
        repository.getAllWithinTime(start, end, carId).collect { value -> result = value }

        // Assert
        verify(exactly = 1) { eventDao.getAllInDateRange(start, end, carId) }
        assertThat(result).isEmpty()
    }

    @Test
    fun `getAllWithinTime with a null car id passes null to the DAO`() = runTest {
        // Arrange
        val start = LocalDate.of(2025, 1, 1)
        val end = LocalDate.of(2025, 12, 31)
        every { eventDao.getAllInDateRange(start, end, null) } returns flowOf(emptyList())

        // Act
        repository.getAllWithinTime(start, end, null).collect { }

        // Assert - null means "no filter", so the DAO must not be scoped to any car
        verify(exactly = 1) { eventDao.getAllInDateRange(start, end, null) }
    }

    // endregion

    @Test
    fun `getById delegates to DAO and returns result`() = runTest {
        // Arrange
        val expectedId = UUID.randomUUID()
        val expected = makeMaintenanceEvent(
            id = expectedId,
            paymentMethod = PaymentMethod.MOBILE_PAYMENT
        )
        coEvery { eventDao.getById(expectedId) } returns expected

        // Act
        val result = repository.getById(expectedId)

        // Assert
        assertThat(result).isEqualTo(expected)
        assertThat(result?.id).isEqualTo(expectedId)
        assertThat(result?.paymentMethod).isEqualTo(PaymentMethod.MOBILE_PAYMENT)

        coVerify { eventDao.getById(expectedId) }
    }

    @Test
    fun `getById returns null when DAO returns null`() = runTest {
        // Arrange
        val id = UUID.randomUUID()
        coEvery { eventDao.getById(id) } returns null

        // Act
        val result = repository.getById(id)

        // Assert
        assertThat(result).isNull()

        coVerify { eventDao.getById(id) }
    }

    @Test
    fun `insert delegates to DAO`() = runTest {
        // Arrange
        val event = makeMaintenanceEvent()
        coEvery { eventDao.insert(event) } returns 1L

        // Act
        repository.insert(event)

        // Assert
        coVerify { eventDao.insert(event) }
    }

    @Test
    fun `update without services delegates to DAO`() = runTest {
        // Arrange
        val event = makeMaintenanceEvent()
        coEvery { eventDao.update(event) } returns Unit

        // Act
        repository.update(event)

        // Assert
        coVerify { eventDao.update(event) }
    }

    @Test
    fun `update with services delegates to 2 DAOs`() = runTest {
        val event = makeMaintenanceEvent()
        coEvery { eventDao.update(event) } returns Unit
        coEvery { usedServiceDao.deleteByEventId(event.id) } returns Unit
        coEvery { usedServiceDao.insertAll(any()) } returns Unit

        repository.update(event, emptySet())

        coVerify(exactly = 1) { eventDao.update(event) }
        coVerify(exactly = 1) { usedServiceDao.deleteByEventId(event.id) }
        coVerify(exactly = 1) { usedServiceDao.insertAll(emptyList()) }

    }

    @Test
    fun `delete delegates to DAO`() = runTest {
        // Arrange
        val event = makeMaintenanceEvent()
        coEvery { eventDao.delete(event) } returns Unit

        // Act
        repository.delete(event)

        // Assert
        coVerify { eventDao.delete(event) }
    }

    @Test
    fun `deleteByIds delegates the ids to DAO`() = runTest {
        // Arrange
        val ids = listOf(UUID.randomUUID(), UUID.randomUUID())
        coEvery { eventDao.deleteByIds(ids) } returns Unit

        // Act
        repository.deleteByIds(ids)

        // Assert
        coVerify(exactly = 1) { eventDao.deleteByIds(ids) }
    }

    @Test
    fun `deleteByIds with an empty collection does not touch the DAO`() = runTest {
        // Act
        repository.deleteByIds(emptyList())

        // Assert
        coVerify(exactly = 0) { eventDao.deleteByIds(any()) }
    }

    private fun makeMaintenanceEvent(
        id: UUID = UUID.randomUUID(),
        date: LocalDate? = LocalDate.of(2025, 6, 15),
        mileage: Long = 50000,
        totalCost: BigDecimal? = BigDecimal("89.99"),
        paymentMethod: PaymentMethod? = PaymentMethod.CARD
    ): MaintenanceEvent {
        return MaintenanceEvent(
            id = id,
            base = BaseColumns(
                date = date,
                mileage = mileage,
                savedLocationId = null,
                photoUris = emptyList(),
                notes = ""
            ),
            totalCost = totalCost,
            paymentMethod = paymentMethod
        )
    }
}
