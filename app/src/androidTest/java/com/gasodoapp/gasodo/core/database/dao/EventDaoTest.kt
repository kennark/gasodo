package com.gasodoapp.gasodo.core.database.dao

import com.gasodoapp.gasodo.core.database.AppDatabase
import com.gasodoapp.gasodo.core.database.InMemoryDatabaseRule
import com.gasodoapp.gasodo.core.database.car
import com.gasodoapp.gasodo.core.database.inspectionEvent
import com.gasodoapp.gasodo.core.database.maintenanceEvent
import com.gasodoapp.gasodo.core.database.refuelEvent
import com.gasodoapp.gasodo.core.enums.EventType
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate
import java.util.UUID

/**
 * Tests [EventDao], which is the only DAO reading the hand written
 * [com.gasodoapp.gasodo.core.database.views.AllEventsBaseColumnsView] `UNION ALL` view.
 *
 * The view unions the three event tables, so every expectation here spans multiple tables. Every
 * query is scoped to a single car, so each test assigns the events a car id.
 */
class EventDaoTest {

    @get:Rule
    val dbRule = InMemoryDatabaseRule()

    private val db: AppDatabase get() = dbRule.database
    private val dao: EventDao get() = dbRule.database.eventDao()

    // region getHighestMileage

    @Test
    fun getHighestMileage_returnsMaximumAcrossAllThreeEventTables(): Unit = runBlocking {
        val car = car(name = "Car A")
        db.carDao().insert(car)
        insertRefuel(mileage = 1_000L, date = LocalDate.of(2025, 1, 1), carId = car.id)
        insertMaintenance(mileage = 5_000L, date = LocalDate.of(2025, 3, 1), carId = car.id)
        insertInspection(mileage = 9_000L, date = LocalDate.of(2025, 6, 1), carId = car.id)

        assertThat(dao.getHighestMileage(car.id)).isEqualTo(9_000L)
    }

    @Test
    fun getHighestMileage_returnsValueOfTheOnlyEvent(): Unit = runBlocking {
        val car = car(name = "Car A")
        db.carDao().insert(car)
        insertMaintenance(mileage = 42_000L, carId = car.id)

        assertThat(dao.getHighestMileage(car.id)).isEqualTo(42_000L)
    }

    @Test
    fun getHighestMileage_returnsNullWhenTheCarHasNoEvents(): Unit = runBlocking {
        val car = car(name = "Car A")
        db.carDao().insert(car)

        assertThat(dao.getHighestMileage(car.id)).isNull()
    }

    @Test
    fun getHighestMileage_ignoresEventsWithNullMileage(): Unit = runBlocking {
        val car = car(name = "Car A")
        db.carDao().insert(car)
        insertRefuel(mileage = null, carId = car.id)
        insertMaintenance(mileage = 2_500L, carId = car.id)

        assertThat(dao.getHighestMileage(car.id)).isEqualTo(2_500L)
    }

    @Test
    fun getHighestMileage_returnsNullWhenEveryMileageIsNull(): Unit = runBlocking {
        val car = car(name = "Car A")
        db.carDao().insert(car)
        insertRefuel(mileage = null, carId = car.id)
        insertInspection(mileage = null, carId = car.id)

        assertThat(dao.getHighestMileage(car.id)).isNull()
    }

    // endregion

    // region getDateWithHigherMileage

    @Test
    fun getDateWithHigherMileage_returnsClosestHigherMileageAcrossTables(): Unit = runBlocking {
        val car = car(name = "Car A")
        db.carDao().insert(car)
        insertRefuel(mileage = 1_000L, date = LocalDate.of(2025, 1, 1), carId = car.id)
        insertMaintenance(mileage = 6_000L, date = LocalDate.of(2025, 4, 1), carId = car.id)
        insertInspection(mileage = 9_000L, date = LocalDate.of(2025, 6, 1), carId = car.id)

        val result = dao.getDateWithHigherMileage(5_000L, car.id)

        assertThat(result).isNotNull()
        assertThat(result!!.mileage).isEqualTo(6_000L)
        assertThat(result.date).isEqualTo(LocalDate.of(2025, 4, 1))
    }

    @Test
    fun getDateWithHigherMileage_isStrictlyGreaterAndSkipsAnEqualMileage(): Unit = runBlocking {
        val car = car(name = "Car A")
        db.carDao().insert(car)
        insertRefuel(mileage = 5_000L, date = LocalDate.of(2025, 2, 1), carId = car.id)
        insertMaintenance(mileage = 5_500L, date = LocalDate.of(2025, 3, 1), carId = car.id)

        val result = dao.getDateWithHigherMileage(5_000L, car.id)

        assertThat(result!!.mileage).isEqualTo(5_500L)
    }

    @Test
    fun getDateWithHigherMileage_breaksMileageTieByEarliestDate(): Unit = runBlocking {
        val car = car(name = "Car A")
        db.carDao().insert(car)
        insertRefuel(mileage = 6_000L, date = LocalDate.of(2025, 4, 1), carId = car.id)
        insertInspection(mileage = 6_000L, date = LocalDate.of(2025, 2, 1), carId = car.id)

        val result = dao.getDateWithHigherMileage(5_000L, car.id)

        assertThat(result!!.mileage).isEqualTo(6_000L)
        assertThat(result.date).isEqualTo(LocalDate.of(2025, 2, 1))
    }

    @Test
    fun getDateWithHigherMileage_returnsNullWhenNothingIsHigher(): Unit = runBlocking {
        val car = car(name = "Car A")
        db.carDao().insert(car)
        insertRefuel(mileage = 5_000L, carId = car.id)
        insertInspection(mileage = 4_000L, carId = car.id)

        assertThat(dao.getDateWithHigherMileage(5_000L, car.id)).isNull()
    }

    // endregion

    // region getDateWithLowerMileage

    @Test
    fun getDateWithLowerMileage_returnsClosestLowerMileageAcrossTables(): Unit = runBlocking {
        val car = car(name = "Car A")
        db.carDao().insert(car)
        insertRefuel(mileage = 1_000L, date = LocalDate.of(2025, 1, 1), carId = car.id)
        insertMaintenance(mileage = 4_000L, date = LocalDate.of(2025, 3, 1), carId = car.id)
        insertInspection(mileage = 9_000L, date = LocalDate.of(2025, 6, 1), carId = car.id)

        val result = dao.getDateWithLowerMileage(5_000L, car.id)

        assertThat(result).isNotNull()
        assertThat(result!!.mileage).isEqualTo(4_000L)
        assertThat(result.date).isEqualTo(LocalDate.of(2025, 3, 1))
    }

    @Test
    fun getDateWithLowerMileage_isStrictlyLowerAndSkipsAnEqualMileage(): Unit = runBlocking {
        val car = car(name = "Car A")
        db.carDao().insert(car)
        insertRefuel(mileage = 5_000L, date = LocalDate.of(2025, 2, 1), carId = car.id)
        insertMaintenance(mileage = 4_500L, date = LocalDate.of(2025, 1, 15), carId = car.id)

        val result = dao.getDateWithLowerMileage(5_000L, car.id)

        assertThat(result!!.mileage).isEqualTo(4_500L)
    }

    @Test
    fun getDateWithLowerMileage_breaksMileageTieByLatestDate(): Unit = runBlocking {
        val car = car(name = "Car A")
        db.carDao().insert(car)
        insertRefuel(mileage = 2_000L, date = LocalDate.of(2025, 1, 1), carId = car.id)
        insertInspection(mileage = 2_000L, date = LocalDate.of(2025, 1, 20), carId = car.id)

        val result = dao.getDateWithLowerMileage(5_000L, car.id)

        assertThat(result!!.mileage).isEqualTo(2_000L)
        assertThat(result.date).isEqualTo(LocalDate.of(2025, 1, 20))
    }

    @Test
    fun getDateWithLowerMileage_returnsNullWhenNothingIsLower(): Unit = runBlocking {
        val car = car(name = "Car A")
        db.carDao().insert(car)
        insertRefuel(mileage = 5_000L, carId = car.id)
        insertInspection(mileage = 6_000L, carId = car.id)

        assertThat(dao.getDateWithLowerMileage(5_000L, car.id)).isNull()
    }

    // endregion

    // region the union view itself

    @Test
    fun view_exposesOneRowPerEventAcrossTheThreeEventTables(): Unit = runBlocking {
        insertRefuel(mileage = 1_000L)
        insertRefuel(mileage = 1_100L)
        insertMaintenance(mileage = 2_000L)
        insertInspection(mileage = 3_000L)

        assertThat(viewRows()).hasSize(4)
    }

    @Test
    fun view_mapsEachTableToItsEventTypeAndIdColumn(): Unit = runBlocking {
        val refuel = refuelEvent(mileage = 1_000L)
        val maintenance = maintenanceEvent(mileage = 2_000L)
        val inspection = inspectionEvent(mileage = 3_000L)
        db.refuelEventDao().upsert(refuel)
        db.maintenanceEventDao().insert(maintenance)
        db.inspectionEventDao().insert(inspection)

        val rows = viewRows()

        assertThat(rows.map { it.eventType })
            .containsExactly("REFUEL", "MAINTENANCE", "INSPECTION")
            .inOrder()
        // `maintenance_events` keeps its primary key in `event_id`; the view normalises it to `id`.
        assertThat(rows.map { it.id })
            .containsExactly(
                refuel.id.toString(),
                maintenance.id.toString(),
                inspection.id.toString()
            )
            .inOrder()
    }

    @Test
    fun view_eventTypeLiteralsConvertBackToTheEnum(): Unit = runBlocking {
        insertRefuel(mileage = 1_000L)
        insertMaintenance(mileage = 2_000L)
        insertInspection(mileage = 3_000L)

        assertThat(viewRows().map { EventType.valueOf(it.eventType) })
            .containsExactly(EventType.REFUEL, EventType.MAINTENANCE, EventType.INSPECTION)
            .inOrder()
    }

    // endregion

    // region car scoping

    @Test
    fun getHighestMileage_scopedToACarIgnoresTheOtherCarsEvents(): Unit = runBlocking {
        val carA = car(name = "Car A")
        val carB = car(name = "Car B")
        db.carDao().insert(carA)
        db.carDao().insert(carB)
        insertRefuel(mileage = 1_000L, carId = carA.id)
        insertMaintenance(mileage = 5_000L, carId = carA.id)
        insertInspection(mileage = 90_000L, carId = carB.id)

        assertThat(dao.getHighestMileage(carA.id)).isEqualTo(5_000L)
        assertThat(dao.getHighestMileage(carB.id)).isEqualTo(90_000L)
    }

    @Test
    fun getHighestMileage_scopedToACarWithNoEventsReturnsNull(): Unit = runBlocking {
        val carA = car(name = "Car A")
        val carB = car(name = "Car B")
        db.carDao().insert(carA)
        db.carDao().insert(carB)
        insertRefuel(mileage = 1_000L, carId = carB.id)

        assertThat(dao.getHighestMileage(carA.id)).isNull()
    }

    @Test
    fun getHighestMileage_ignoresEventsThatCarryNoCarId(): Unit = runBlocking {
        val car = car(name = "Car A")
        db.carDao().insert(car)
        // Recorded before multi car support, so it carries no car id at all
        insertRefuel(mileage = 9_000L)
        insertMaintenance(mileage = 5_000L, carId = car.id)

        assertThat(dao.getHighestMileage(car.id)).isEqualTo(5_000L)
    }

    @Test
    fun getDateWithHigherMileage_scopedToACarOnlyLooksAtThatCarsEvents(): Unit = runBlocking {
        val carA = car(name = "Car A")
        val carB = car(name = "Car B")
        db.carDao().insert(carA)
        db.carDao().insert(carB)
        insertRefuel(mileage = 1_000L, date = LocalDate.of(2025, 1, 1), carId = carA.id)
        // Closest higher mileage overall, but it belongs to the other car
        insertMaintenance(mileage = 6_000L, date = LocalDate.of(2025, 4, 1), carId = carB.id)
        insertInspection(mileage = 8_000L, date = LocalDate.of(2025, 6, 1), carId = carA.id)

        val result = dao.getDateWithHigherMileage(5_000L, carA.id)

        assertThat(result).isNotNull()
        assertThat(result!!.mileage).isEqualTo(8_000L)
    }

    @Test
    fun getDateWithHigherMileage_ignoresEventsThatCarryNoCarId(): Unit = runBlocking {
        val car = car(name = "Car A")
        db.carDao().insert(car)
        // Closest higher mileage overall, but it carries no car id at all
        insertRefuel(mileage = 9_000L, date = LocalDate.of(2025, 5, 1))
        insertMaintenance(mileage = 6_000L, date = LocalDate.of(2025, 3, 1), carId = car.id)

        val result = dao.getDateWithHigherMileage(5_000L, car.id)

        assertThat(result).isNotNull()
        assertThat(result!!.mileage).isEqualTo(6_000L)
    }

    @Test
    fun getDateWithLowerMileage_scopedToACarOnlyLooksAtThatCarsEvents(): Unit = runBlocking {
        val carA = car(name = "Car A")
        val carB = car(name = "Car B")
        db.carDao().insert(carA)
        db.carDao().insert(carB)
        insertRefuel(mileage = 1_000L, date = LocalDate.of(2025, 1, 1), carId = carA.id)
        // Closest lower mileage overall, but it belongs to the other car
        insertMaintenance(mileage = 4_000L, date = LocalDate.of(2025, 3, 1), carId = carB.id)
        insertInspection(mileage = 2_000L, date = LocalDate.of(2025, 2, 1), carId = carA.id)

        val result = dao.getDateWithLowerMileage(5_000L, carA.id)

        assertThat(result).isNotNull()
        assertThat(result!!.mileage).isEqualTo(2_000L)
    }

    @Test
    fun getDateWithLowerMileage_ignoresEventsThatCarryNoCarId(): Unit = runBlocking {
        val car = car(name = "Car A")
        db.carDao().insert(car)
        // Closest lower mileage overall, but it carries no car id at all
        insertRefuel(mileage = 4_000L, date = LocalDate.of(2025, 5, 1))
        insertMaintenance(mileage = 2_000L, date = LocalDate.of(2025, 3, 1), carId = car.id)

        val result = dao.getDateWithLowerMileage(5_000L, car.id)

        assertThat(result).isNotNull()
        assertThat(result!!.mileage).isEqualTo(2_000L)
    }

    // endregion

    // region helpers

    private suspend fun insertRefuel(
        mileage: Long?,
        date: LocalDate? = LocalDate.of(2025, 1, 1),
        carId: UUID? = null,
    ) {
        db.refuelEventDao().upsert(refuelEvent(mileage = mileage, date = date, carId = carId))
    }

    private suspend fun insertMaintenance(
        mileage: Long?,
        date: LocalDate? = LocalDate.of(2025, 1, 1),
        carId: UUID? = null,
    ) {
        db.maintenanceEventDao()
            .insert(maintenanceEvent(mileage = mileage, date = date, carId = carId))
    }

    private suspend fun insertInspection(
        mileage: Long?,
        date: LocalDate? = LocalDate.of(2025, 1, 1),
        carId: UUID? = null,
    ) {
        db.inspectionEventDao()
            .insert(inspectionEvent(mileage = mileage, date = date, carId = carId))
    }

    /**
     * Reads the union view directly: no DAO exposes the view rows, only aggregates derived from it.
     */
    private fun viewRows(): List<ViewRow> =
        db.openHelper.readableDatabase
            .query("SELECT id, eventType FROM alleventsbasecolumnsview ORDER BY mileage ASC")
            .use { cursor ->
                buildList {
                    while (cursor.moveToNext()) {
                        add(ViewRow(id = cursor.getString(0), eventType = cursor.getString(1)))
                    }
                }
            }

    private data class ViewRow(val id: String, val eventType: String)

    // endregion
}
