package com.gasodoapp.gasodo.core.database.repository

import com.gasodoapp.gasodo.core.database.AppDatabase
import com.gasodoapp.gasodo.core.database.InMemoryDatabaseRule
import com.gasodoapp.gasodo.core.database.car
import com.gasodoapp.gasodo.core.database.insertReturning
import com.gasodoapp.gasodo.core.database.inspectablePart
import com.gasodoapp.gasodo.core.database.inspectionEvent
import com.gasodoapp.gasodo.core.database.maintenanceEvent
import com.gasodoapp.gasodo.core.database.refuelEvent
import com.gasodoapp.gasodo.core.database.savedLocation
import com.gasodoapp.gasodo.core.database.serviceType
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate
import java.util.UUID

/**
 * Exercises the multi-statement repository logic against a real SQLite engine.
 *
 * The JVM repository tests mock the DAOs, so they cannot prove that
 * [MaintenanceRepositoryImpl.insertWithUsedServices] and its inspection counterpart behave
 * transactionally, nor that the junction tables really cascade.
 */
class RepositoryDatabaseTest {

    @get:Rule
    val dbRule = InMemoryDatabaseRule()

    private val db: AppDatabase get() = dbRule.database

    private fun maintenanceRepository() = MaintenanceRepositoryImpl(
        db = db,
        eventDao = db.maintenanceEventDao(),
        usedServiceDao = db.usedMaintenanceServiceDao(),
    )

    private fun inspectionRepository() = InspectionRepositoryImpl(
        db = db,
        dao = db.inspectionEventDao(),
        usedPartDao = db.usedInspectablePartDao(),
    )

    // region maintenance

    @Test
    fun insertWithUsedServices_persistsTheEventAndItsJunctionRows(): Unit = runBlocking {
        val repository = maintenanceRepository()
        val oil =
            db.maintenanceServiceTypeDao().insertReturning(serviceType(serviceName = "Oil Change"))
        val filter =
            db.maintenanceServiceTypeDao().insertReturning(serviceType(serviceName = "Air Filter"))
        val event = maintenanceEvent()

        repository.insertWithUsedServices(event, setOf(oil, filter))

        val stored = repository.getByIdWithServiceTypes(event.id)
        assertThat(stored).isNotNull()
        assertThat(stored!!.services.map { it.serviceName })
            .containsExactly("Oil Change", "Air Filter")
    }

    @Test
    fun update_replacesTheJunctionRowsInsteadOfDuplicatingThem(): Unit = runBlocking {
        val repository = maintenanceRepository()
        val oil =
            db.maintenanceServiceTypeDao().insertReturning(serviceType(serviceName = "Oil Change"))
        val filters =
            db.maintenanceServiceTypeDao().insertReturning(serviceType(serviceName = "Air Filter"))
        val event = maintenanceEvent()
        repository.insertWithUsedServices(event, setOf(oil))

        repository.update(event, setOf(filters))

        val stored = repository.getByIdWithServiceTypes(event.id)
        assertThat(stored!!.services.map { it.serviceName }).containsExactly("Air Filter")
    }

    @Test
    fun update_leavesTheJunctionRowsAloneWhenServicesAreNull(): Unit = runBlocking {
        val repository = maintenanceRepository()
        val oil =
            db.maintenanceServiceTypeDao().insertReturning(serviceType(serviceName = "Oil Change"))
        val event = maintenanceEvent()
        repository.insertWithUsedServices(event, setOf(oil))

        repository.update(event.copy(base = event.base.copy(mileage = 9_999L)), services = null)

        val stored = repository.getByIdWithServiceTypes(event.id)
        assertThat(stored!!.event.base.mileage).isEqualTo(9_999L)
        assertThat(stored.services).hasSize(1)
    }

    @Test
    fun deleteByIds_cascadesTheMaintenanceJunctionRows(): Unit = runBlocking {
        val repository = maintenanceRepository()
        val oil = db.maintenanceServiceTypeDao().insertReturning(serviceType())
        val event = maintenanceEvent()
        repository.insertWithUsedServices(event, setOf(oil))

        repository.deleteByIds(listOf(event.id))

        assertThat(repository.getById(event.id)).isNull()
        assertThat(db.usedMaintenanceServiceDao().countByServiceId(oil.id)).isEqualTo(0)
    }

    @Test
    fun deleteByIds_withAnEmptyCollectionDoesNotHitTheDao(): Unit = runBlocking {
        val repository = maintenanceRepository()
        val event = maintenanceEvent()
        db.maintenanceEventDao().insert(event)

        repository.deleteByIds(emptyList())

        assertThat(repository.getById(event.id)).isNotNull()
    }

    @Test
    fun getAllWithinTime_returnsEventsWithTheirServices(): Unit = runBlocking {
        val repository = maintenanceRepository()
        val oil =
            db.maintenanceServiceTypeDao().insertReturning(serviceType(serviceName = "Oil Change"))
        val car = car(name = "Car A")
        db.carDao().insert(car)
        val event = maintenanceEvent(date = LocalDate.of(2025, 3, 15), carId = car.id)
        repository.insertWithUsedServices(event, setOf(oil))

        val result = repository.getAllWithinTime(
            start = LocalDate.of(2025, 3, 1),
            end = LocalDate.of(2025, 3, 31),
            carId = car.id,
        ).first()

        assertThat(result).hasSize(1)
        assertThat(result.single().services.map { it.serviceName }).containsExactly("Oil Change")
    }

    // endregion

    // region inspection

    @Test
    fun insertWithUsedParts_persistsTheEventAndItsJunctionRows(): Unit = runBlocking {
        val repository = inspectionRepository()
        val brakes = db.inspectablePartDao().insertReturning(inspectablePart(partName = "Brakes"))
        val tires = db.inspectablePartDao().insertReturning(inspectablePart(partName = "Tires"))
        val event = inspectionEvent()

        repository.insertWithUsedParts(event, setOf(brakes, tires))

        val stored = repository.getByIdWithParts(event.id)
        assertThat(stored).isNotNull()
        assertThat(stored!!.parts.map { it.partName }).containsExactly("Brakes", "Tires")
    }

    @Test
    fun update_replacesTheInspectionJunctionRowsInsteadOfDuplicatingThem(): Unit = runBlocking {
        val repository = inspectionRepository()
        val brakes = db.inspectablePartDao().insertReturning(inspectablePart(partName = "Brakes"))
        val tires = db.inspectablePartDao().insertReturning(inspectablePart(partName = "Tires"))
        val event = inspectionEvent()
        repository.insertWithUsedParts(event, setOf(brakes))

        repository.update(event, setOf(tires))

        val stored = repository.getByIdWithParts(event.id)
        assertThat(stored!!.parts.map { it.partName }).containsExactly("Tires")
    }

    @Test
    fun deleteByIds_cascadesTheInspectionJunctionRows(): Unit = runBlocking {
        val repository = inspectionRepository()
        val brakes = db.inspectablePartDao().insertReturning(inspectablePart())
        val event = inspectionEvent()
        repository.insertWithUsedParts(event, setOf(brakes))

        repository.deleteByIds(listOf(event.id))

        assertThat(repository.getById(event.id)).isNull()
        assertThat(db.usedInspectablePartDao().countByPartId(brakes.id)).isEqualTo(0)
    }

    // endregion

    // region car scoping

    @Test
    fun refuelRepository_getAllWithinTime_roundTripsOnlyTheScopedCarsEvents(): Unit = runBlocking {
        val repository = RefuelRepositoryImpl(db.refuelEventDao())
        val carA = car(name = "Car A")
        val carB = car(name = "Car B")
        db.carDao().insert(carA)
        db.carDao().insert(carB)
        val start = LocalDate.of(2025, 3, 1)
        val end = LocalDate.of(2025, 3, 31)
        repository.upsert(
            refuelEvent(date = LocalDate.of(2025, 3, 10), mileage = 1_000L, carId = carA.id),
        )
        repository.upsert(
            refuelEvent(date = LocalDate.of(2025, 3, 11), mileage = 2_000L, carId = carB.id),
        )

        val forCarA = repository.getAllWithinTime(start, end, carA.id).first()

        assertThat(forCarA.map { it.base.mileage }).containsExactly(1_000L)
        // `car_id = NULL` never matches, so no car id reads nothing
        assertThat(repository.getAllWithinTime(start, end, null).first()).isEmpty()
    }

    @Test
    fun maintenanceRepository_getAllWithinTime_roundTripsOnlyTheScopedCarsEvents():
            Unit = runBlocking {
        val repository = maintenanceRepository()
        val carA = car(name = "Car A")
        val carB = car(name = "Car B")
        db.carDao().insert(carA)
        db.carDao().insert(carB)
        val start = LocalDate.of(2025, 3, 1)
        val end = LocalDate.of(2025, 3, 31)
        val forA = maintenanceEvent(
            date = LocalDate.of(2025, 3, 10),
            mileage = 1_000L,
            carId = carA.id,
        )
        val forB = maintenanceEvent(
            date = LocalDate.of(2025, 3, 11),
            mileage = 2_000L,
            carId = carB.id,
        )
        db.maintenanceEventDao().insertAll(listOf(forA, forB))

        val scoped = repository.getAllWithinTime(start, end, carA.id).first()

        assertThat(scoped.map { it.event.id }).containsExactly(forA.id)
        // `car_id = NULL` never matches, so no car id reads nothing
        assertThat(repository.getAllWithinTime(start, end, null).first()).isEmpty()
    }

    @Test
    fun inspectionRepository_getAllWithinTime_roundTripsOnlyTheScopedCarsEvents(): Unit =
        runBlocking {
            val repository = inspectionRepository()
            val carA = car(name = "Car A")
            val carB = car(name = "Car B")
            db.carDao().insert(carA)
            db.carDao().insert(carB)
            val start = LocalDate.of(2025, 3, 1)
            val end = LocalDate.of(2025, 3, 31)
            val forA = inspectionEvent(
                date = LocalDate.of(2025, 3, 10),
                mileage = 1_000L,
                carId = carA.id,
            )
            val forB = inspectionEvent(
                date = LocalDate.of(2025, 3, 11),
                mileage = 2_000L,
                carId = carB.id,
            )
            db.inspectionEventDao().insertAll(listOf(forA, forB))

            val scoped = repository.getAllWithinTime(start, end, carA.id).first()

            assertThat(scoped.map { it.event.id }).containsExactly(forA.id)
            // `car_id = NULL` never matches, so no car id reads nothing
            assertThat(repository.getAllWithinTime(start, end, null).first()).isEmpty()
        }

    @Test
    fun eventRepository_getHighestMileage_readsOnlyTheScopedCarsEvents(): Unit =
        runBlocking {
            val repository = EventRepositoryImpl(db.eventDao())
            val carA = car(name = "Car A")
            val carB = car(name = "Car B")
            db.carDao().insert(carA)
            db.carDao().insert(carB)
            db.refuelEventDao().upsert(refuelEvent(mileage = 1_000L, carId = carA.id))
            db.maintenanceEventDao().insert(maintenanceEvent(mileage = 50_000L, carId = carB.id))

            assertThat(repository.getHighestMileage(carA.id)).isEqualTo(1_000L)
            assertThat(repository.getHighestMileage(carB.id)).isEqualTo(50_000L)
            // `car_id = NULL` never matches, so no car id reads no mileage at all
            assertThat(repository.getHighestMileage(null)).isNull()
        }

    // endregion

    // region saved location

    @Test
    fun savedLocationRepository_countUsage_bridgesUuidAndString(): Unit = runBlocking {
        val repository = SavedLocationRepositoryImpl(db.savedLocationDao())
        val location = savedLocation()
        repository.insert(location)
        db.refuelEventDao().upsert(refuelEvent(savedLocationId = location.id))
        db.maintenanceEventDao().insert(maintenanceEvent(savedLocationId = location.id))

        assertThat(repository.countUsage(location.id)).isEqualTo(2)
        assertThat(repository.countUsage(UUID.randomUUID())).isEqualTo(0)
    }

    // endregion
}
