@file:Suppress("UnusedFlow")

package com.gasodoapp.gasodo.core.database.repository

import androidx.paging.PagingSource
import com.gasodoapp.gasodo.core.database.BaseColumns
import com.gasodoapp.gasodo.core.database.dao.RefuelEventDao
import com.gasodoapp.gasodo.core.database.entity.RefuelEvent
import com.gasodoapp.gasodo.core.enums.PaymentMethod
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import io.mockk.verify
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
 * Unit tests for [RefuelRepositoryImpl].
 * Tests verify CRUD operations and date range queries correctly delegate to [RefuelEventDao].
 */
class RefuelRepositoryImplTest {

    private lateinit var dao: RefuelEventDao
    private lateinit var repository: RefuelRepository

    @Before
    fun setup() {
        dao = mockk()
        repository = RefuelRepositoryImpl(dao)
    }

    @Test
    fun `getAllByDate delegates to the DAO flow`() = runTest {
        // Arrange
        val carId = UUID.randomUUID()
        val expectedEvents = listOf(
            makeRefuelEvent(date = LocalDate.of(2025, 6, 20)),
            makeRefuelEvent(date = LocalDate.of(2025, 6, 10))
        )
        every { dao.getAllOrderByDateFlow(carId) } returns flowOf(expectedEvents)

        // Act
        var result: List<RefuelEvent> = emptyList()
        repository.getAllByDate(carId).collect { value -> result = value }

        // Assert
        verify(exactly = 1) { dao.getAllOrderByDateFlow(carId) }
        assertThat(result).isEqualTo(expectedEvents)
    }

    @Test
    fun `getAllByDate passes a null car id through, as single car mode does`() = runTest {
        // Arrange
        every { dao.getAllOrderByDateFlow(null) } returns flowOf(emptyList())

        // Act
        repository.getAllByDate(null).collect { }

        // Assert
        verify(exactly = 1) { dao.getAllOrderByDateFlow(null) }
    }

    @Test
    fun `getAllByYearMonth delegates to DAO with correct date range`() = runTest {
        // Arrange
        val year = 2025
        val month = 6
        val startDate = LocalDate.of(year, month, 1)
        // The DAO query uses `date BETWEEN :start AND :end`, which is inclusive on both ends,
        // so the end bound must be the last day of the month. Ending on the 1st of the next
        // month (the old behaviour) wrongly included events dated July 1st.
        val endDate = LocalDate.of(year, month, 30)
        val expectedEvents = listOf(
            makeRefuelEvent(date = LocalDate.of(2025, 6, 10)),
            makeRefuelEvent(date = LocalDate.of(2025, 6, 20))
        )
        every { dao.getAllInDateRange(startDate, endDate, carId = null) } returns flowOf(
            expectedEvents
        )

        // Act
        var result: List<RefuelEvent> = emptyList()
        repository.getAllByYearMonth(year, month, carId = null).collect { value -> result = value }

        // Assert - the query is scoped to the whole month but never spills into the next one
        verify(exactly = 1) { dao.getAllInDateRange(startDate, endDate, carId = null) }
        verify(exactly = 0) {
            dao.getAllInDateRange(startDate, LocalDate.of(2025, 7, 1), carId = null)
        }
        assertThat(result).isEqualTo(expectedEvents)
        assertThat(result).hasSize(2)
    }

    @Test
    fun `getAllWithinTime delegates to DAO with correct date range`() = runTest {
        // Arrange
        val start = LocalDate.of(2025, 1, 1)
        val end = LocalDate.of(2025, 6, 30)
        val expectedEvents = listOf(
            makeRefuelEvent(date = LocalDate.of(2025, 3, 15))
        )
        val carId = UUID.randomUUID()
        every { dao.getAllInDateRange(start, end, carId) } returns flowOf(expectedEvents)

        // Act
        var result: List<RefuelEvent> = emptyList()
        repository.getAllWithinTime(start, end, carId).collect { value -> result = value }

        // Assert
        verify(exactly = 1) { dao.getAllInDateRange(start, end, carId) }
        assertThat(result).isEqualTo(expectedEvents)
        assertThat(result).hasSize(1)
    }

    // region Car scoping

    @Test
    fun `getAllByDatePaged forwards the car id to the DAO paging source factory`() = runTest {
        // Arrange
        val carId = UUID.randomUUID()
        val pagingSource = mockk<PagingSource<Int, RefuelEvent>>()
        every { pagingSource.registerInvalidatedCallback(any()) } just runs
        every { dao.getAllOrderByDate(carId) } returns pagingSource

        // Act
        repository.getAllByDatePaged(carId).take(1).collect()

        // Assert
        verify(exactly = 1) { dao.getAllOrderByDate(carId) }
    }

    @Test
    fun `getAllByDatePaged with a null car id asks the DAO for every event`() = runTest {
        // Arrange
        val pagingSource = mockk<PagingSource<Int, RefuelEvent>>()
        every { pagingSource.registerInvalidatedCallback(any()) } just runs
        every { dao.getAllOrderByDate(null) } returns pagingSource

        // Act
        repository.getAllByDatePaged(null).take(1).collect()

        // Assert - null means "no filter", so single car mode keeps reading every stored event
        verify(exactly = 1) { dao.getAllOrderByDate(null) }
    }

    @Test
    fun `getAllWithinTime forwards the car id to the DAO`() = runTest {
        // Arrange
        val start = LocalDate.of(2025, 1, 1)
        val end = LocalDate.of(2025, 12, 31)
        val carId = UUID.randomUUID()
        every { dao.getAllInDateRange(start, end, carId) } returns flowOf(emptyList())

        // Act
        repository.getAllWithinTime(start, end, carId).collect { }

        // Assert - the resolved car id is forwarded verbatim, not swallowed by a filter
        verify(exactly = 1) { dao.getAllInDateRange(start, end, carId) }
    }

    @Test
    fun `getAllWithinTime with a null car id passes null to the DAO`() = runTest {
        // Arrange
        val start = LocalDate.of(2025, 1, 1)
        val end = LocalDate.of(2025, 12, 31)
        every { dao.getAllInDateRange(start, end, null) } returns flowOf(emptyList())

        // Act
        repository.getAllWithinTime(start, end, null).collect { }

        // Assert - null means "no filter", so the DAO must not be scoped to any car
        verify(exactly = 1) { dao.getAllInDateRange(start, end, null) }
    }

    @Test
    fun `getAllByYearMonth forwards the car id to the DAO`() = runTest {
        // Arrange
        val start = LocalDate.of(2025, 6, 1)
        val end = LocalDate.of(2025, 6, 30)
        val carId = UUID.randomUUID()
        every { dao.getAllInDateRange(start, end, carId) } returns flowOf(emptyList())

        // Act
        repository.getAllByYearMonth(2025, 6, carId).collect { }

        // Assert
        verify(exactly = 1) { dao.getAllInDateRange(start, end, carId) }
    }

    @Test
    fun `getAllByYearMonth with a null car id passes null to the DAO`() = runTest {
        // Arrange
        val start = LocalDate.of(2025, 6, 1)
        val end = LocalDate.of(2025, 6, 30)
        every { dao.getAllInDateRange(start, end, null) } returns flowOf(emptyList())

        // Act
        repository.getAllByYearMonth(2025, 6, null).collect { }

        // Assert
        verify(exactly = 1) { dao.getAllInDateRange(start, end, null) }
    }

    // endregion

    @Test
    fun `getById delegates to DAO and returns result`() = runTest {
        // Arrange
        val expectedId = UUID.randomUUID()
        val expected = makeRefuelEvent(id = expectedId)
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
        val event = makeRefuelEvent()
        coEvery { dao.upsert(event) } returns 1L

        // Act
        repository.upsert(event)

        // Assert
        coVerify { dao.upsert(event) }
    }

    @Test
    fun `update delegates to DAO`() = runTest {
        // Arrange
        val event = makeRefuelEvent()
        coEvery { dao.update(event) } returns Unit

        // Act
        repository.update(event)

        // Assert
        coVerify { dao.update(event) }
    }

    @Test
    fun `delete delegates to DAO`() = runTest {
        // Arrange
        val event = makeRefuelEvent()
        coEvery { dao.delete(event) } returns Unit

        // Act
        repository.delete(event)

        // Assert
        coVerify { dao.delete(event) }
    }

    @Test
    fun `deleteByIds delegates the ids to DAO`() = runTest {
        // Arrange
        val ids = listOf(UUID.randomUUID(), UUID.randomUUID())
        coEvery { dao.deleteByIds(ids) } returns Unit

        // Act
        repository.deleteByIds(ids)

        // Assert
        coVerify(exactly = 1) { dao.deleteByIds(ids) }
    }

    @Test
    fun `deleteByIds with an empty collection does not touch the DAO`() = runTest {
        // Act
        repository.deleteByIds(emptyList())

        // Assert
        coVerify(exactly = 0) { dao.deleteByIds(any()) }
    }

    private fun makeRefuelEvent(
        id: UUID = UUID.randomUUID(),
        date: LocalDate? = LocalDate.of(2025, 6, 15),
        mileage: Long = 50000,
        amountLiters: BigDecimal? = BigDecimal("45.5"),
        pricePerLiter: BigDecimal? = BigDecimal("6.50"),
        totalCost: BigDecimal? = BigDecimal("295.75"),
        paymentMethod: PaymentMethod? = PaymentMethod.CARD,
        fullFillUp: Boolean = true
    ): RefuelEvent {
        return RefuelEvent(
            id = id,
            base = BaseColumns(
                date = date,
                mileage = mileage,
                savedLocationId = null,
                photoUris = emptyList(),
                notes = ""
            ),
            amountLiters = amountLiters,
            pricePerLiter = pricePerLiter,
            totalCost = totalCost,
            paymentMethod = paymentMethod,
            fullFillUp = fullFillUp
        )
    }
}
