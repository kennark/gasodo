package com.gasodoapp.gasodo.core.database.views

import androidx.room.ColumnInfo
import androidx.room.DatabaseView
import com.gasodoapp.gasodo.core.enums.EventType
import java.time.LocalDate
import java.util.UUID

/**
 * View consisting of [com.gasodoapp.gasodo.core.database.BaseColumns] from 3 tables.
 */
@DatabaseView(
    """
        SELECT id, 'REFUEL' as eventType, date, mileage, saved_location_id, photo_uris, notes, car_id
        FROM refuel_events
        UNION ALL
        SELECT event_id, 'MAINTENANCE' as eventType, date, mileage, saved_location_id, photo_uris, notes, car_id
        FROM maintenance_events
        UNION ALL
        SELECT id, 'INSPECTION' as eventType, date, mileage, saved_location_id, photo_uris, notes, car_id
        FROM inspection_events
    """
)
data class AllEventsBaseColumnsView(
    val id: UUID,
    val eventType: EventType,
    @ColumnInfo("date") val date: LocalDate?,
    @ColumnInfo("mileage") val mileage: Long?,
    @ColumnInfo("saved_location_id") val savedLocationId: UUID?,
    @ColumnInfo("photo_uris") val photoUris: List<String>,
    @ColumnInfo("notes") val notes: String,
    @ColumnInfo("car_id") val carId: UUID?,
)
