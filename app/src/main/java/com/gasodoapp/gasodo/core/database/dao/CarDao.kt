package com.gasodoapp.gasodo.core.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.gasodoapp.gasodo.core.database.entity.Car
import kotlinx.coroutines.flow.Flow
import java.util.UUID

/**
 * Data Access Object for Car entities.
 */
@Dao
interface CarDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entity: Car): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(entities: List<Car>)

    @Delete
    suspend fun delete(entity: Car)

    @Update
    suspend fun update(entity: Car)

    @Query("SELECT * FROM cars WHERE id = :id")
    suspend fun getById(id: UUID): Car?

    @Query("SELECT * FROM cars ORDER BY name ASC")
    fun getAll(): Flow<List<Car>>

    /**
     * The first car (by name) other than [id], or `null` when it is the only one left.
     */
    @Query("SELECT * FROM cars WHERE ID != :id ORDER BY name ASC LIMIT 1")
    suspend fun getNext(id: UUID): Car?

    @Query("DELETE FROM cars WHERE id = :id")
    suspend fun deleteById(id: UUID)

    /**
     * Number of events (of any type) currently belonging to the car [id].
     *
     * Events cascade on delete, so this exists to warn the user how much goes with the car rather
     * than to block the deletion.
     */
    @Query(
        """
        SELECT COUNT(*) FROM (
            SELECT car_id FROM refuel_events WHERE car_id = :id
            UNION ALL
            SELECT car_id FROM maintenance_events WHERE car_id = :id
            UNION ALL
            SELECT car_id FROM inspection_events WHERE car_id = :id
        )
        """,
    )
    suspend fun countUsage(id: UUID): Int
}
