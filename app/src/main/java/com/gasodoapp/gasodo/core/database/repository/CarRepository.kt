package com.gasodoapp.gasodo.core.database.repository

import com.gasodoapp.gasodo.core.database.entity.Car
import kotlinx.coroutines.flow.Flow
import java.util.UUID

/**
 * Repository interface for cars.
 */
interface CarRepository {
    fun getAll(): Flow<List<Car>>
    suspend fun getById(id: UUID): Car?
    suspend fun getNext(id: UUID): Car?
    suspend fun insert(car: Car)
    suspend fun update(car: Car)
    suspend fun delete(car: Car)

    /**
     * Number of events belonging to the car [id]. Those events are deleted with the car.
     */
    suspend fun countUsage(id: UUID): Int
}
