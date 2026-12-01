package com.gasodoapp.gasodo.core.database.repository

import androidx.paging.PagingData
import com.gasodoapp.gasodo.core.database.entity.InspectablePart
import com.gasodoapp.gasodo.core.database.entity.InspectionEvent
import com.gasodoapp.gasodo.core.database.junctions.InspectionEventWithParts
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.util.UUID

/**
 * Repository interface for inspection events.
 */
interface InspectionRepository {
    /**
     * Every stored event.
     *
     * @param carId Id of the car to scope the read to, or `null` to read the events of every car
     *   (single car mode).
     */
    fun getAll(carId: UUID?): Flow<List<InspectionEvent>>

    /**
     * Paged events ordered by date, newest first.
     *
     * @param carId Id of the car to scope the read to, or `null` to read the events of every car
     *   (single car mode).
     */
    fun getAllByDatePaged(carId: UUID?): Flow<PagingData<InspectionEventWithParts>>
    suspend fun getById(id: UUID): InspectionEvent?
    suspend fun getByIdWithParts(id: UUID): InspectionEventWithParts?
    suspend fun insert(event: InspectionEvent)
    suspend fun update(event: InspectionEvent, parts: Set<InspectablePart>? = null)
    suspend fun delete(event: InspectionEvent)

    /**
     * Deletes every event whose id is in [ids]. Does nothing when [ids] is empty.
     */
    suspend fun deleteByIds(ids: Collection<UUID>)

    suspend fun insertWithUsedParts(
        event: InspectionEvent,
        parts: Set<InspectablePart> = emptySet()
    )

    /**
     * Events whose date falls in the inclusive [start] to [end] range.
     *
     * @param carId Id of the car to scope the read to, or `null` to read the events of every car
     *   (single car mode).
     */
    fun getAllWithinTime(
        start: LocalDate,
        end: LocalDate,
        carId: UUID?
    ): Flow<List<InspectionEventWithParts>>
}
