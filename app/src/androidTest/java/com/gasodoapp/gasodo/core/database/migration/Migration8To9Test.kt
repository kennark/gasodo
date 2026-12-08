package com.gasodoapp.gasodo.core.database.migration

import androidx.room.migration.AutoMigrationSpec
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.gasodoapp.gasodo.core.database.AppDatabase
import com.gasodoapp.gasodo.core.database.AutoMigration8To9
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

/**
 * Tests the post-migration work of [com.gasodoapp.gasodo.core.database.AutoMigration8To9], which adopts the events recorded before
 * multi-car support existed into a single default car.
 *
 * The version 8 databases are built by [MigrationTestHelper] from the exported schemas, so the
 * events are inserted into the real pre-migration tables rather than into the current ones.
 * [com.gasodoapp.gasodo.core.database.AutoMigration8To9] is handed to the helper because Room only runs
 * [AutoMigrationSpec.onPostMigrate] when it is given the spec instance.
 */
@RunWith(AndroidJUnit4::class)
class Migration8To9Test {

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        AppDatabase::class.java,
        listOf<AutoMigrationSpec>(AutoMigration8To9()),
    )

    @Test
    fun migratesEventsOfEveryTypeOntoOneDefaultCar() {
        lateinit var refuelId: String
        lateinit var maintenanceId: String
        lateinit var inspectionId: String

        helper.createDatabase(TEST_DB, 8).use { db ->
            refuelId = db.insertEvent(
                "INSERT INTO refuel_events (id, full_fill_up, photo_uris, notes) " +
                        "VALUES (?, 1, '', '')",
            )
            maintenanceId = db.insertEvent(
                "INSERT INTO maintenance_events (event_id, photo_uris, notes) " +
                        "VALUES (?, '', '')",
            )
            inspectionId = db.insertEvent(
                "INSERT INTO inspection_events (id, findings, photo_uris, notes) " +
                        "VALUES (?, '', '', '')",
            )
        }

        val db = helper.runMigrationsAndValidate(TEST_DB, 9, validateDroppedTables = true)

        val cars = db.cars()
        assertThat(cars).hasSize(1)
        val (defaultCarId, defaultCarName) = cars.single()
        assertThat(defaultCarName).isEqualTo("Default car")

        // Only the required name is filled in, every optional attribute stays null.
        assertThat(db.nullableCarColumns()).containsExactly(
            "make", "model", "fuel_type", "purchase_date", "vin", "license_plate",
        )

        assertThat(db.carIdOf("refuel_events", "id", refuelId)).isEqualTo(defaultCarId)
        assertThat(db.carIdOf("maintenance_events", "event_id", maintenanceId))
            .isEqualTo(defaultCarId)
        assertThat(db.carIdOf("inspection_events", "id", inspectionId)).isEqualTo(defaultCarId)
    }

    @Test
    fun migratesEventsWhenOnlyOneOfTheTablesHasAny() {
        lateinit var inspectionId: String

        helper.createDatabase(TEST_DB, 8).use { db ->
            inspectionId = db.insertEvent(
                "INSERT INTO inspection_events (id, findings, photo_uris, notes) " +
                        "VALUES (?, '', '', '')",
            )
        }

        val db = helper.runMigrationsAndValidate(TEST_DB, 9, validateDroppedTables = true)

        assertThat(db.cars()).hasSize(1)
        val (defaultCarId, _) = db.cars().single()
        assertThat(db.carIdOf("inspection_events", "id", inspectionId)).isEqualTo(defaultCarId)
    }

    @Test
    fun createsNoCarWhenThereAreNoEvents() {
        helper.createDatabase(TEST_DB, 8).close()

        val db = helper.runMigrationsAndValidate(TEST_DB, 9, validateDroppedTables = true)

        assertThat(db.cars()).isEmpty()
        assertThat(db.countOf("refuel_events")).isEqualTo(0)
        assertThat(db.countOf("maintenance_events")).isEqualTo(0)
        assertThat(db.countOf("inspection_events")).isEqualTo(0)
    }

    /** Inserts one event through [sql], whose single `?` argument is the event id, and returns it. */
    private fun SupportSQLiteDatabase.insertEvent(sql: String): String {
        val id = UUID.randomUUID().toString()
        execSQL(sql, arrayOf(id))
        return id
    }

    /** Id and name of every row in `cars`, in insertion order. */
    private fun SupportSQLiteDatabase.cars(): List<Pair<String, String>> =
        query("SELECT id, name FROM cars").use { cursor ->
            buildList {
                while (cursor.moveToNext()) add(cursor.getString(0) to cursor.getString(1))
            }
        }

    private fun SupportSQLiteDatabase.countOf(table: String): Int =
        query("SELECT COUNT(*) FROM $table").use { cursor ->
            cursor.moveToFirst()
            cursor.getInt(0)
        }

    private fun SupportSQLiteDatabase.carIdOf(
        table: String,
        idColumn: String,
        id: String,
    ): String? = query("SELECT car_id FROM $table WHERE $idColumn = ?", arrayOf(id)).use { cursor ->
        check(cursor.moveToFirst()) { "No row in $table with $idColumn = $id" }
        if (cursor.isNull(0)) null else cursor.getString(0)
    }

    private fun SupportSQLiteDatabase.nullableCarColumns(): List<String> =
        query("PRAGMA table_info(cars)").use { cursor ->
            val notNullIndex = cursor.getColumnIndexOrThrow("notnull")
            val nameIndex = cursor.getColumnIndexOrThrow("name")
            buildList {
                while (cursor.moveToNext()) {
                    if (cursor.getInt(notNullIndex) == 0) add(cursor.getString(nameIndex))
                }
            }
        }

    private companion object {
        const val TEST_DB = "migration-8-9-test"
    }
}
