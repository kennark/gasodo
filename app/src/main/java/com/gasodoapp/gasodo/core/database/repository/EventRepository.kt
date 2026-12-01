package com.gasodoapp.gasodo.core.database.repository

import com.gasodoapp.gasodo.core.database.projections.DateMileage
import java.util.UUID

/**
 * Repository interface for reading common data of all events.
 */
interface EventRepository {

    /**
     * Highest mileage recorded by any event.
     *
     * @param carId Id of the car to scope the read to, or `null` to read the events of every car
     *   (single car mode).
     */
    suspend fun getHighestMileage(carId: UUID?): Long?

    /**
     * [DateMileage] of the closest event above [mileage].
     *
     * @param carId Id of the car to scope the read to, or `null` to read the events of every car
     *   (single car mode).
     */
    suspend fun getDateWithHigherMileage(mileage: Long, carId: UUID?): DateMileage?

    /**
     * [DateMileage] of the closest event below [mileage].
     *
     * @param carId Id of the car to scope the read to, or `null` to read the events of every car
     *   (single car mode).
     */
    suspend fun getDateWithLowerMileage(mileage: Long, carId: UUID?): DateMileage?
}
