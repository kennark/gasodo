@file:Suppress("UnusedFlow")

package com.gasodoapp.gasodo.core.database.repository

import androidx.paging.PagingSource
import com.gasodoapp.gasodo.core.database.AppDatabase
import com.gasodoapp.gasodo.core.database.BaseColumns
import com.gasodoapp.gasodo.core.database.dao.InspectionEventDao
import com.gasodoapp.gasodo.core.database.dao.UsedInspectablePartDao
import com.gasodoapp.gasodo.core.database.entity.InspectablePart
import com.gasodoapp.gasodo.core.database.entity.InspectionEvent
import com.gasodoapp.gasodo.core.database.junctions.InspectionEventWithParts
import com.gasodoapp.gasodo.core.enums.InspectionStatus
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
import java.time.LocalDate
import java.util.UUID

/**
 * Unit tests for [InspectionRepositoryImpl].
 * Tests verify CRUD operations correctly delegate to [InspectionEventDao].
 */
class InspectionRepositoryImplTest {

    private lateinit var db: AppDatabase
    private lateinit var dao: InspectionEventDao
    private lateinit var usedPartDao: UsedInspectablePartDao
    private lateinit var repository: InspectionRepository

    @Before
    fun setup() {
        db = mockk()
        dao = mockk()
        usedPartDao = mockk()
        repository = InspectionRepositoryImpl(db, dao, usedPartDao)
    }

    @Test
    fun `getAll returns Flow from DAO`() = runTest {
        // Arrange
        val expectedEvents = listOf(
            makeInspectionEvent(date = LocalDate.of(2025, 6, 1)),
            makeInspectionEvent(date = LocalDate.of(2025, 5, 15))
        )

        every { dao.getAll(null) } returns flowOf(expectedEvents)

        // Act
        var result: List<InspectionEvent> = emptyList()
        repository.getAll(null).collect { value -> result = value }

        // Assert
        verify(exactly = 1) { dao.getAll(null) }
        assertThat(result).isEqualTo(expectedEvents)
        assertThat(result).hasSize(2)
    }

    @Test
    fun `getAll returns empty list when DAO returns empty`() = runTest {
        // Arrange
        every { dao.getAll(null) } returns flowOf(emptyList())

        // Act
        var result: List<InspectionEvent> = emptyList()
        repository.getAll(null).collect { value -> result = value }

        // Assert
        assertThat(result).isEmpty()
    }

    @Test
    fun `getAllByDatePaged delegates to DAO and returns Flow`() = runTest {
        // Arrange
        val pagingSource = mockk<PagingSource<Int, InspectionEventWithParts>>()
        every { pagingSource.registerInvalidatedCallback(any()) } just runs
        every { dao.getAllWithPartsOrderByDate(null) } returns pagingSource

        // Act
        val result = repository.getAllByDatePaged(null)
        result.take(1).collect()

        // Assert
        assertThat(result).isInstanceOf(Flow::class.java)
        verify(exactly = 1) { dao.getAllWithPartsOrderByDate(null) }
    }

    // region Car scoping

    @Test
    fun `getAll forwards the car id to the DAO`() = runTest {
        // Arrange
        val carId = UUID.randomUUID()
        val expectedEvents = listOf(makeInspectionEvent())
        every { dao.getAll(carId) } returns flowOf(expectedEvents)

        // Act
        var result: List<InspectionEvent> = emptyList()
        repository.getAll(carId).collect { value -> result = value }

        // Assert - the resolved car id is forwarded verbatim
        verify(exactly = 1) { dao.getAll(carId) }
        assertThat(result).isEqualTo(expectedEvents)
    }

    @Test
    fun `getAll with a null car id asks the DAO for every event`() = runTest {
        // Arrange
        every { dao.getAll(null) } returns flowOf(emptyList())

        // Act
        repository.getAll(null).collect { }

        // Assert - null means "no filter", so single car mode keeps reading every stored event
        verify(exactly = 1) { dao.getAll(null) }
    }

    @Test
    fun `getAllByDatePaged forwards the car id to the DAO paging source factory`() = runTest {
        // Arrange
        val carId = UUID.randomUUID()
        val pagingSource = mockk<PagingSource<Int, InspectionEventWithParts>>()
        every { pagingSource.registerInvalidatedCallback(any()) } just runs
        every { dao.getAllWithPartsOrderByDate(carId) } returns pagingSource

        // Act
        repository.getAllByDatePaged(carId).take(1).collect()

        // Assert
        verify(exactly = 1) { dao.getAllWithPartsOrderByDate(carId) }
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

        // Assert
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

    // endregion

    @Test
    fun `getById delegates to DAO and returns result`() = runTest {
        // Arrange
        val expectedId = UUID.randomUUID()
        val expected = makeInspectionEvent(id = expectedId)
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
    fun `getByIdWithParts delegates to DAO and returns result`() = runTest {
        // Arrange
        val expectedId = UUID.randomUUID()
        val expected = InspectionEventWithParts(
            event = makeInspectionEvent(id = expectedId),
            parts = listOf(makeInspectablePart())
        )
        coEvery { dao.getByIdWithParts(expectedId) } returns expected

        // Act
        val result = repository.getByIdWithParts(expectedId)

        // Assert
        assertThat(result).isEqualTo(expected)
        assertThat(result?.event?.id).isEqualTo(expectedId)

        coVerify { dao.getByIdWithParts(expectedId) }
    }

    @Test
    fun `insert delegates to DAO`() = runTest {
        // Arrange
        val event = makeInspectionEvent()
        coEvery { dao.insert(event) } returns 1L

        // Act
        repository.insert(event)

        // Assert
        coVerify { dao.insert(event) }
    }

    @Test
    fun `update delegates to DAO`() = runTest {
        // Arrange
        val event = makeInspectionEvent()
        coEvery { dao.update(event) } returns Unit
        coEvery { usedPartDao.deleteByInspectionEventId(event.id) } just runs
        coEvery { usedPartDao.insertAll(any()) } returns Unit

        // Act
        repository.update(event, parts = emptySet())

        // Assert
        coVerify { dao.update(event) }
        coVerify { usedPartDao.deleteByInspectionEventId(event.id) }
        coVerify { usedPartDao.insertAll(any()) }
    }

    @Test
    fun `update without parts only delegates to DAO`() = runTest {
        // Arrange
        val event = makeInspectionEvent()
        coEvery { dao.update(event) } returns Unit

        // Act
        repository.update(event)

        // Assert
        coVerify { dao.update(event) }
        coVerify(exactly = 0) { usedPartDao.deleteByInspectionEventId(any()) }
        coVerify(exactly = 0) { usedPartDao.insertAll(any()) }
    }

    @Test
    fun `delete delegates to DAO`() = runTest {
        // Arrange
        val event = makeInspectionEvent()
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

    private fun makeInspectionEvent(
        id: UUID = UUID.randomUUID(),
        date: LocalDate? = LocalDate.of(2025, 6, 15),
        mileage: Long = 50000,
        status: InspectionStatus = InspectionStatus.PASS,
        findings: List<String> = listOf("All systems nominal")
    ): InspectionEvent {
        return InspectionEvent(
            id = id,
            base = BaseColumns(
                date = date,
                mileage = mileage,
                savedLocationId = null,
                photoUris = emptyList(),
                notes = ""
            ),
            status = status,
            findings = findings
        )
    }

    private fun makeInspectablePart(
        id: Long = 1L,
        partName: String = "Brake Pads"
    ): InspectablePart {
        return InspectablePart(
            id = id,
            partName = partName,
            notes = null
        )
    }
}