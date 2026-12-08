package com.gasodoapp.gasodo.core.database.dao

import android.database.sqlite.SQLiteConstraintException
import com.gasodoapp.gasodo.core.database.AppDatabase
import com.gasodoapp.gasodo.core.database.InMemoryDatabaseRule
import com.gasodoapp.gasodo.core.database.car
import com.gasodoapp.gasodo.core.database.inspectionEvent
import com.gasodoapp.gasodo.core.database.maintenanceEvent
import com.gasodoapp.gasodo.core.database.refuelEvent
import com.gasodoapp.gasodo.core.enums.FuelType
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate
import java.util.UUID

/**
 * Tests [CarDao]: CRUD, ordering, the `countUsage` union that lists what a delete would take with it
 * and the cascading foreign key from the three event tables.
 */
class CarDaoTest {

    @get:Rule
    val dbRule = InMemoryDatabaseRule()

    private val db: AppDatabase get() = dbRule.database
    private val dao: CarDao get() = dbRule.database.carDao()

    @Test
    fun insert_andGetById_roundTripsEveryColumnThroughItsConverter(): Unit = runBlocking {
        val car = car(
            name = "Family Wagon",
            make = "Volvo",
            model = "V70",
            fuelType = FuelType.DIESEL,
            purchaseDate = LocalDate.of(2021, 4, 30),
            vin = "YV1BW123456789012",
            licensePlate = "123 ABC",
        )

        dao.insert(car)
        val stored = dao.getById(car.id)

        assertThat(stored).isEqualTo(car)
        assertThat(stored!!.name).isEqualTo("Family Wagon")
        assertThat(stored.make).isEqualTo("Volvo")
        assertThat(stored.model).isEqualTo("V70")
        assertThat(stored.fuelType).isEqualTo(FuelType.DIESEL)
        assertThat(stored.purchaseDate).isEqualTo(LocalDate.of(2021, 4, 30))
        assertThat(stored.vin).isEqualTo("YV1BW123456789012")
        assertThat(stored.licensePlate).isEqualTo("123 ABC")
    }

    @Test
    fun insert_andGetById_roundTripsACarWithOnlyTheNameSet(): Unit = runBlocking {
        val car = car(name = "Track toy")
        dao.insert(car)

        val stored = dao.getById(car.id)

        assertThat(stored).isEqualTo(car)
        assertThat(stored!!.name).isEqualTo("Track toy")
        assertThat(stored.make).isNull()
        assertThat(stored.model).isNull()
        assertThat(stored.fuelType).isNull()
        assertThat(stored.purchaseDate).isNull()
        assertThat(stored.vin).isNull()
        assertThat(stored.licensePlate).isNull()
    }

    @Test
    fun getAll_ordersByNameAscending(): Unit = runBlocking {
        dao.insertAll(
            listOf(
                car(name = "Weekend car"),
                car(name = "Commuter"),
                car(name = "Family car"),
            ),
        )

        val names = dao.getAll().first().map { it.name }

        assertThat(names).containsExactly("Commuter", "Family car", "Weekend car").inOrder()
    }

    @Test
    fun getById_returnsNullForAnUnknownId(): Unit = runBlocking {
        assertThat(dao.getById(UUID.randomUUID())).isNull()
    }

    @Test
    fun deleteById_removesOnlyThatCar(): Unit = runBlocking {
        val keep = car(name = "Keep")
        val remove = car(name = "Remove")
        dao.insertAll(listOf(keep, remove))

        dao.deleteById(remove.id)

        assertThat(dao.getById(remove.id)).isNull()
        assertThat(dao.getById(keep.id)).isNotNull()
    }

    @Test
    fun update_persistsTheChangedFields(): Unit = runBlocking {
        val car = car(name = "Old name", licensePlate = "OLD 1")
        dao.insert(car)

        dao.update(
            car.copy(
                name = "New name",
                make = "Toyota",
                model = "Corolla",
                fuelType = FuelType.HYBRID,
                purchaseDate = LocalDate.of(2024, 2, 29),
                vin = "JTDBR32E720123456",
                licensePlate = "NEW 2",
            ),
        )

        val stored = dao.getById(car.id)
        assertThat(stored!!.name).isEqualTo("New name")
        assertThat(stored.make).isEqualTo("Toyota")
        assertThat(stored.model).isEqualTo("Corolla")
        assertThat(stored.fuelType).isEqualTo(FuelType.HYBRID)
        assertThat(stored.purchaseDate).isEqualTo(LocalDate.of(2024, 2, 29))
        assertThat(stored.vin).isEqualTo("JTDBR32E720123456")
        assertThat(stored.licensePlate).isEqualTo("NEW 2")
    }

    // region countUsage

    @Test
    fun countUsage_sumsReferencesAcrossAllThreeEventTables(): Unit = runBlocking {
        val car = car()
        dao.insert(car)
        db.refuelEventDao().upsert(refuelEvent(carId = car.id))
        db.maintenanceEventDao().insert(maintenanceEvent(carId = car.id))
        db.inspectionEventDao().insert(inspectionEvent(carId = car.id))

        assertThat(dao.countUsage(car.id)).isEqualTo(3)
    }

    @Test
    fun countUsage_returnsZeroForACarWithoutEvents(): Unit = runBlocking {
        val used = car(name = "Used")
        val unused = car(name = "Unused")
        dao.insertAll(listOf(used, unused))
        db.refuelEventDao().upsert(refuelEvent(carId = used.id))

        assertThat(dao.countUsage(used.id)).isEqualTo(1)
        assertThat(dao.countUsage(unused.id)).isEqualTo(0)
    }

    // endregion

    // region cascade

    @Test
    fun deletingTheCar_cascadesToEveryEventTable(): Unit = runBlocking {
        val car = car()
        dao.insert(car)
        val refuel = refuelEvent(carId = car.id)
        val maintenance = maintenanceEvent(carId = car.id)
        val inspection = inspectionEvent(carId = car.id)
        db.refuelEventDao().upsert(refuel)
        db.maintenanceEventDao().insert(maintenance)
        db.inspectionEventDao().insert(inspection)

        dao.delete(car)

        assertThat(dao.getById(car.id)).isNull()
        assertThat(db.refuelEventDao().getById(refuel.id)).isNull()
        assertThat(db.maintenanceEventDao().getById(maintenance.id)).isNull()
        assertThat(db.inspectionEventDao().getById(inspection.id)).isNull()
    }

    @Test
    fun deletingTheCar_keepsEventsWithoutACarId(): Unit = runBlocking {
        val car = car()
        dao.insert(car)
        val orphan = refuelEvent(carId = null)
        db.refuelEventDao().upsert(orphan)

        dao.deleteById(car.id)

        val stored = db.refuelEventDao().getById(orphan.id)
        assertThat(stored).isNotNull()
        assertThat(stored!!.base.carId).isNull()
    }

    // endregion

    @Test
    fun insertingAnEventWithAnUnknownCar_throws(): Unit = runBlocking {
        val error = runCatching {
            db.refuelEventDao().upsert(refuelEvent(carId = UUID.randomUUID()))
        }.exceptionOrNull()

        assertThat(error).isInstanceOf(SQLiteConstraintException::class.java)
    }
}
