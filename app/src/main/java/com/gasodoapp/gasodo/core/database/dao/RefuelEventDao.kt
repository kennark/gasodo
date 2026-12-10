package com.gasodoapp.gasodo.core.database.dao

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.gasodoapp.gasodo.core.database.entity.RefuelEvent
import com.gasodoapp.gasodo.core.database.projections.DateMileage
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.util.UUID

/**
 * Data Access Object for RefuelEvent entities.
 */
@Dao
interface RefuelEventDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: RefuelEvent): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(entities: List<RefuelEvent>)

    @Delete
    suspend fun delete(entity: RefuelEvent)

    @Update
    suspend fun update(entity: RefuelEvent)

    @Query("SELECT * FROM refuel_events WHERE id = :id")
    suspend fun getById(id: UUID): RefuelEvent?

    @Query("DELETE FROM refuel_events WHERE id = :id")
    suspend fun deleteById(id: UUID)

    /**
     * Deletes every event whose id is in [ids] in a single statement.
     *
     * The [UUID] type converter is applied to each element of the collection, so Room can bind the
     * list to the `IN` clause directly.
     */
    @Query("DELETE FROM refuel_events WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: Collection<UUID>)

    @Query("SELECT * FROM refuel_events WHERE car_id = :carId ORDER BY date DESC")
    fun getAllOrderByDate(carId: UUID?): PagingSource<Int, RefuelEvent>

    /**
     * Every event of [carId], newest first, as one list instead of a paged stream.
     *
     * The ordering matches [getAllOrderByDate] so a figure measured from this list describes the
     * very same neighbours the user sees in the paged list. Used where a neighbour outside the
     * loaded page is needed, which the pager cannot provide.
     */
    @Query("SELECT * FROM refuel_events WHERE car_id = :carId ORDER BY date DESC")
    fun getAllOrderByDateFlow(carId: UUID?): Flow<List<RefuelEvent>>

    @Query("SELECT * FROM refuel_events WHERE date BETWEEN :startRange AND :endRange AND car_id = :carId ORDER BY mileage DESC")
    fun getAllInDateRange(
        startRange: LocalDate,
        endRange: LocalDate,
        carId: UUID?,
    ): Flow<List<RefuelEvent>>

    @Query("SELECT date, mileage FROM refuel_events WHERE mileage >= :mileage ORDER BY mileage ASC LIMIT 1")
    suspend fun getDateWithHigherMileage(mileage: Long): DateMileage?

    @Query("SELECT date, mileage FROM refuel_events WHERE mileage <= :mileage ORDER BY mileage DESC LIMIT 1")
    suspend fun getDateWithLowerMileage(mileage: Long): DateMileage?
}
