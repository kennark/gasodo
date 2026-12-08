package com.gasodoapp.gasodo.core.database

import androidx.room.migration.AutoMigrationSpec
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import java.util.UUID

/**
 * Number of milliseconds in a day, used to convert the legacy stored representation.
 */
private const val MILLIS_PER_DAY = 86_400_000L

/**
 * Converts the `date` column of the event tables from UTC-midnight epoch milliseconds to
 * epoch days.
 *
 * Every stored value was written from the Material3 date pickers, which always represent a
 * selected day as midnight UTC, so each value is an exact multiple of [MILLIS_PER_DAY] and the
 * division is lossless.
 */
val MIGRATION_6_7 = object : Migration(6, 7) {
    override fun migrate(db: SupportSQLiteDatabase) {
        listOf("refuel_events", "maintenance_events", "inspection_events").forEach { table ->
            db.execSQL(
                "UPDATE $table SET date = date / $MILLIS_PER_DAY WHERE date IS NOT NULL",
            )
        }
    }
}

/**
 * Multi-car support was added in version 9: a new `cars` table plus a `car_id` column on every
 * event table, which starts out `null` for all pre-existing rows.
 *
 * If the database contains any event at all, a single default car is created and every event is
 * assigned to it, so that the user keeps seeing their history after the upgrade instead of an
 * empty list caused by events that belong to no car. A database without events stays car-less.
 */
class AutoMigration8To9 : AutoMigrationSpec {

    override fun onPostMigrate(db: SupportSQLiteDatabase) {
        val eventTables = listOf("refuel_events", "maintenance_events", "inspection_events")

        val hasEvents = eventTables.any { table ->
            db.query("SELECT EXISTS(SELECT 1 FROM $table)").use { cursor ->
                cursor.moveToFirst() && (cursor.getInt(0) == 1)
            }
        }
        if (!hasEvents) return

        val carId = UUID.randomUUID().toString()
        db.execSQL(
            "INSERT INTO cars (id, name) VALUES (?, ?)",
            arrayOf(carId, "Default car"),
        )
        eventTables.forEach { table ->
            db.execSQL("UPDATE $table SET car_id = ?", arrayOf(carId))
        }
    }

}
