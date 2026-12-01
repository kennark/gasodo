package com.gasodoapp.gasodo.core.database.repository

import androidx.paging.PagingData
import com.gasodoapp.gasodo.core.database.entity.RefuelEvent
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.util.UUID

/**
 * Repository interface for refueling events.
 */
interface RefuelRepository {
    /**
     * Paged events ordered by date, newest first.
     *
     * @param carId Id of the car to scope the read to, or `null` to read the events of every car
     *   (single car mode).
     */
    fun getAllByDatePaged(carId: UUID?): Flow<PagingData<RefuelEvent>>

    /**
     * Events of the given month.
     *
     * @param carId Id of the car to scope the read to, or `null` to read the events of every car
     *   (single car mode).
     */
    fun getAllByYearMonth(year: Int, month: Int, carId: UUID?): Flow<List<RefuelEvent>>

    /**
     * Events whose date falls in the inclusive [start] to [end] range.
     *
     * @param carId Id of the car to scope the read to, or `null` to read the events of every car
     *   (single car mode).
     */
    fun getAllWithinTime(start: LocalDate, end: LocalDate, carId: UUID?): Flow<List<RefuelEvent>>
    suspend fun getById(id: UUID): RefuelEvent?
    suspend fun upsert(event: RefuelEvent)
    suspend fun update(event: RefuelEvent)
    suspend fun delete(event: RefuelEvent)

    /**
     * Deletes every event whose id is in [ids]. Does nothing when [ids] is empty.
     */
    suspend fun deleteByIds(ids: Collection<UUID>)
}
