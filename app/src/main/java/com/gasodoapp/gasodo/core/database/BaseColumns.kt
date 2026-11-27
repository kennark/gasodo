package com.gasodoapp.gasodo.core.database

import androidx.room.ColumnInfo
import java.time.LocalDate
import java.util.UUID

data class BaseColumns(
    @ColumnInfo("date") val date: LocalDate? = null,
    @ColumnInfo("mileage") val mileage: Long? = null,
    @ColumnInfo("saved_location_id") val savedLocationId: UUID? = null,
    @ColumnInfo("photo_uris") val photoUris: List<String> = emptyList(),
    @ColumnInfo("notes") val notes: String = "",
    /**
     * Car this event belongs to.
     *
     * Nullable because events recorded before multi-car support existed are not associated with any car, and because the
     * add-event flow does not pick a car yet. Declared last so the column order matches the order the `8 -> 9` migration
     * produces when it appends the column with `ALTER TABLE`.
     */
    @ColumnInfo("car_id") val carId: UUID? = null,
)