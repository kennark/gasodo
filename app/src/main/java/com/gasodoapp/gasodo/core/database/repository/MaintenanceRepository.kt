package com.gasodoapp.gasodo.core.database.repository

import androidx.paging.PagingData
import com.gasodoapp.gasodo.core.database.entity.MaintenanceEvent
import com.gasodoapp.gasodo.core.database.entity.MaintenanceServiceType
import com.gasodoapp.gasodo.core.database.junctions.MaintenanceEventWithServices
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.util.UUID

/**
 * Repository interface for maintenance events.
 */
interface MaintenanceRepository {
    /**
     * Paged events ordered by date, newest first.
     *
     * @param carId Id of the car to scope the read to, or `null` to read the events of every car
     *   (single car mode).
     */
    fun getAllByDatePaged(carId: UUID?): Flow<PagingData<MaintenanceEventWithServices>>
    suspend fun getById(id: UUID): MaintenanceEvent?
    suspend fun getByIdWithServiceTypes(id: UUID): MaintenanceEventWithServices?
    suspend fun insert(event: MaintenanceEvent)
    suspend fun update(event: MaintenanceEvent, services: Set<MaintenanceServiceType>? = null)
    suspend fun delete(event: MaintenanceEvent)

    /**
     * Deletes every event whose id is in [ids]. Does nothing when [ids] is empty.
     */
    suspend fun deleteByIds(ids: Collection<UUID>)
    suspend fun insertWithUsedServices(
        event: MaintenanceEvent,
        services: Set<MaintenanceServiceType> = emptySet()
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
    ): Flow<List<MaintenanceEventWithServices>>
}
