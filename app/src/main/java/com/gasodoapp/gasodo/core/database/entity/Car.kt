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


/**
 * Make and model joined into a single line, or `null` when neither was filled in.
 *
 * The name of a car is the only required attribute, so the summary of a row has to stay quiet about
 * the ones the user never filled in instead of rendering blank separators.
 */
fun Car.makeAndModel(): String? =
    listOfNotNull(make, model).joinToString(" ").ifBlank { null }

/**
 * Secondary line of a car row: make and model, fuel type and license plate, skipping the ones that
 * were never filled in. Returns `null` when nothing is set so the row stays single line.
 *
 * @param fuelTypeLabels display label of every fuel type, resolved by the screen so this stays
 * usable outside composition.
 */
fun Car.details(fuelTypeLabels: Map<FuelType, String>): String? =
    listOfNotNull(
        makeAndModel(),
        fuelType?.let { fuelTypeLabels[it] },
        licensePlate,
    ).joinToString(" · ").ifBlank { null }