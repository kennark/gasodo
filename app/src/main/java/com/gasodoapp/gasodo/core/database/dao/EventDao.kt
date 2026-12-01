package com.gasodoapp.gasodo.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import com.gasodoapp.gasodo.core.database.projections.DateMileage
import java.util.UUID

/**
 * Data Access Object for Event view.
 */
@Dao
interface EventDao {
    @Query("SELECT mileage FROM alleventsbasecolumnsview WHERE (:carId IS NULL OR car_id = :carId) ORDER BY mileage DESC LIMIT 1")
    suspend fun getHighestMileage(carId: UUID?): Long?

    @Query("SELECT date, mileage FROM alleventsbasecolumnsview WHERE mileage > :mileage AND (:carId IS NULL OR car_id = :carId) ORDER BY mileage ASC, date ASC LIMIT 1")
    suspend fun getDateWithHigherMileage(mileage: Long, carId: UUID?): DateMileage?

    @Query("SELECT date, mileage FROM alleventsbasecolumnsview WHERE mileage < :mileage AND (:carId IS NULL OR car_id = :carId) ORDER BY mileage DESC, date DESC LIMIT 1")
    suspend fun getDateWithLowerMileage(mileage: Long, carId: UUID?): DateMileage?
}
