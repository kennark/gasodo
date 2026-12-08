package com.gasodoapp.gasodo.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.gasodoapp.gasodo.core.enums.FuelType
import java.time.LocalDate
import java.util.UUID

/**
 * Room entity representing a car the user tracks events for.
 *
 * Only [name] is required; every other attribute is optional because most users will not bother filling them in and the app
 * never depends on them for its calculations.
 *
 * [id] is referenced by the `car_id` column of the event tables, whose foreign keys cascade: deleting a car deletes its events.
 */
@Entity(tableName = "cars")
data class Car(
    @PrimaryKey val id: UUID = UUID.randomUUID(),
    @ColumnInfo("name") val name: String,
    @ColumnInfo("make") val make: String? = null,
    @ColumnInfo("model") val model: String? = null,
    @ColumnInfo("fuel_type") val fuelType: FuelType? = null,
    @ColumnInfo("purchase_date") val purchaseDate: LocalDate? = null,
    @ColumnInfo("vin") val vin: String? = null,
    @ColumnInfo("license_plate") val licensePlate: String? = null,
)
