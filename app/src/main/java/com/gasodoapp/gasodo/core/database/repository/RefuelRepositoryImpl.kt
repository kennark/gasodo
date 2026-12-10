package com.gasodoapp.gasodo.core.database.repository

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import com.gasodoapp.gasodo.core.database.dao.RefuelEventDao
import com.gasodoapp.gasodo.core.database.entity.RefuelEvent
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject

/**
 * Implementation of [RefuelRepository] using Room DAO.
 */
class RefuelRepositoryImpl @Inject constructor(
    private val dao: RefuelEventDao,
) : RefuelRepository {

    override fun getAllByDatePaged(carId: UUID?): Flow<PagingData<RefuelEvent>> {
        return Pager(
            config = PagingConfig(
                pageSize = 20,
                enablePlaceholders = false,
                prefetchDistance = 5
            ),
            pagingSourceFactory = { dao.getAllOrderByDate(carId) }
        ).flow
    }

    override fun getAllByDate(carId: UUID?): Flow<List<RefuelEvent>> {
        return dao.getAllOrderByDateFlow(carId)
    }

    override fun getAllByYearMonth(year: Int, month: Int, carId: UUID?): Flow<List<RefuelEvent>> {
        val startDate = LocalDate.of(year, month, 1)
        // The range is inclusive on both ends, so end on the last day of the month.
        val endDate = startDate.plusMonths(1).minusDays(1)

        return getAllWithinTime(startDate, endDate, carId)
    }

    override fun getAllWithinTime(
        start: LocalDate,
        end: LocalDate,
        carId: UUID?
    ): Flow<List<RefuelEvent>> {
        return dao.getAllInDateRange(start, end, carId)
    }

    override suspend fun getById(id: UUID): RefuelEvent? =
        dao.getById(id)

    override suspend fun upsert(event: RefuelEvent) {
        dao.upsert(event)
    }

    override suspend fun update(event: RefuelEvent) {
        dao.update(event)
    }

    override suspend fun delete(event: RefuelEvent) {
        dao.delete(event)
    }

    override suspend fun deleteByIds(ids: Collection<UUID>) {
        // An empty `IN ()` clause is a no-op for SQLite, but returning early avoids the round trip.
        if (ids.isEmpty()) return
        dao.deleteByIds(ids)
    }
}
