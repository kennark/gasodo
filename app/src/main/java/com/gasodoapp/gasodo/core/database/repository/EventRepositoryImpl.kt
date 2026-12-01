package com.gasodoapp.gasodo.core.database.repository

import com.gasodoapp.gasodo.core.database.dao.EventDao
import com.gasodoapp.gasodo.core.database.projections.DateMileage
import java.util.UUID
import javax.inject.Inject

/**
 * Implementation of [EventRepository] using Room DAO.
 */
class EventRepositoryImpl @Inject constructor(
    private val dao: EventDao
) : EventRepository {

    override suspend fun getHighestMileage(carId: UUID?): Long? =
        dao.getHighestMileage(carId)

    override suspend fun getDateWithHigherMileage(mileage: Long, carId: UUID?): DateMileage? =
        dao.getDateWithHigherMileage(mileage, carId)

    override suspend fun getDateWithLowerMileage(mileage: Long, carId: UUID?): DateMileage? =
        dao.getDateWithLowerMileage(mileage, carId)
}
