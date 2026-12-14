package com.gasodoapp.gasodo.core.database.repository

import com.gasodoapp.gasodo.core.database.dao.CarDao
import com.gasodoapp.gasodo.core.database.entity.Car
import kotlinx.coroutines.flow.Flow
import java.util.UUID
import javax.inject.Inject

/**
 * Implementation of [CarRepository] using Room DAO.
 */
class CarRepositoryImpl @Inject constructor(
    private val dao: CarDao,
) : CarRepository {

    override fun getAll(): Flow<List<Car>> =
        dao.getAll()

    override suspend fun getById(id: UUID): Car? =
        dao.getById(id)

    override suspend fun getNext(id: UUID): Car? =
        dao.getNext(id)

    override suspend fun insert(car: Car) {
        dao.insert(car)
    }

    override suspend fun update(car: Car) {
        dao.update(car)
    }

    override suspend fun delete(car: Car) {
        dao.delete(car)
    }

    override suspend fun countUsage(id: UUID): Int =
        dao.countUsage(id)
}
