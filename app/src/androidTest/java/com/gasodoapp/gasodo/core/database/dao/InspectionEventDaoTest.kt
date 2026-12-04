package com.gasodoapp.gasodo.core.database.dao

import androidx.paging.PagingSource
import com.gasodoapp.gasodo.core.database.AppDatabase
import com.gasodoapp.gasodo.core.database.InMemoryDatabaseRule
import com.gasodoapp.gasodo.core.database.car
import com.gasodoapp.gasodo.core.database.entity.UsedInspectablePart
import com.gasodoapp.gasodo.core.database.insertReturning
import com.gasodoapp.gasodo.core.database.inspectablePart
import com.gasodoapp.gasodo.core.database.inspectionEvent
import com.gasodoapp.gasodo.core.enums.InspectionStatus
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate
import java.util.UUID

/**
 * Tests [InspectionEventDao], including the `@Relation` through `used_inspectable_parts`, the
 * `findings` list converter and the `ON DELETE CASCADE` behaviour of the junction table.
 */
class InspectionEventDaoTest {

    @get:Rule
    val dbRule = InMemoryDatabaseRule()

    private val db: AppDatabase get() = dbRule.database
    private val dao: InspectionEventDao get() = dbRule.database.inspectionEventDao()
    private val usedPartDao: UsedInspectablePartDao get() = dbRule.database.usedInspectablePartDao()

    @Test
    fun insert_andGetById_roundTripsTheFindingsList(): Unit = runBlocking {
        val event = inspectionEvent(
            date = LocalDate.of(2025, 8, 20),
            mileage = 54_321L,
            status = InspectionStatus.CONDITIONAL_PASS,
            findings = listOf("worn brakes", "low tread"),
            notes = "Annual inspection",
        )

        dao.insert(event)
        val stored = dao.getById(event.id)

        assertThat(stored).isNotNull()
        assertThat(stored!!.base.date).isEqualTo(LocalDate.of(2025, 8, 20))
        assertThat(stored.status).isEqualTo(InspectionStatus.CONDITIONAL_PASS)
        assertThat(stored.findings).containsExactly("worn brakes", "low tread").inOrder()
        assertThat(stored.base.notes).isEqualTo("Annual inspection")
    }

    @Test
    fun insert_andGetById_roundTripsAnEmptyFindingsList(): Unit = runBlocking {
        val event = inspectionEvent(findings = emptyList())
        dao.insert(event)

        assertThat(dao.getById(event.id)!!.findings).isEmpty()
    }

    @Test
    fun getByIdWithParts_resolvesTheManyToManyRelation(): Unit = runBlocking {
        val brakes = db.inspectablePartDao().insertReturning(inspectablePart(partName = "Brakes"))
        val tires = db.inspectablePartDao().insertReturning(inspectablePart(partName = "Tires"))
        val event = inspectionEvent()
        dao.insert(event)
        usedPartDao.insertAll(
            listOf(
                UsedInspectablePart(inspectionEventId = event.id, partId = brakes.id),
                UsedInspectablePart(inspectionEventId = event.id, partId = tires.id),
            )
        )

        val stored = dao.getByIdWithParts(event.id)

        assertThat(stored).isNotNull()
        assertThat(stored!!.event.id).isEqualTo(event.id)
        assertThat(stored.parts.map { it.partName }).containsExactly("Brakes", "Tires")
    }

    @Test
    fun getByIdWithParts_returnsAnEmptyListWhenThereAreNoJunctionRows(): Unit = runBlocking {
        val event = inspectionEvent()
        dao.insert(event)

        assertThat(dao.getByIdWithParts(event.id)!!.parts).isEmpty()
    }

    @Test
    fun getByIdWithParts_returnsNullForAnUnknownId(): Unit = runBlocking {
        assertThat(dao.getByIdWithParts(UUID.randomUUID())).isNull()
    }

    @Test
    fun getAll_emitsEveryInspectionEventOfTheGivenCar(): Unit = runBlocking {
        val car = car(name = "Car A")
        db.carDao().insert(car)
        dao.insertAll(
            listOf(
                inspectionEvent(carId = car.id),
                inspectionEvent(carId = car.id),
            ),
        )

        assertThat(dao.getAll(car.id).first()).hasSize(2)
    }

    @Test
    fun deleteByIds_cascadesIntoTheJunctionTable(): Unit = runBlocking {
        val part = db.inspectablePartDao().insertReturning(inspectablePart())
        val event = inspectionEvent()
        dao.insert(event)
        usedPartDao.insert(UsedInspectablePart(inspectionEventId = event.id, partId = part.id))

        dao.deleteByIds(listOf(event.id))

        assertThat(dao.getById(event.id)).isNull()
        assertThat(usedPartDao.countByPartId(part.id)).isEqualTo(0)
    }

    @Test
    fun update_replacesTheStoredValues(): Unit = runBlocking {
        val event = inspectionEvent(status = InspectionStatus.PASS)
        dao.insert(event)

        dao.update(event.copy(status = InspectionStatus.FAIL, findings = listOf("rust")))

        val stored = dao.getById(event.id)
        assertThat(stored!!.status).isEqualTo(InspectionStatus.FAIL)
        assertThat(stored.findings).containsExactly("rust")
    }

    @Test
    fun getAllInDateRange_returnsEventsWithPartsOrderedByMileageDesc(): Unit = runBlocking {
        val part =
            db.inspectablePartDao().insertReturning(inspectablePart(partName = "Undercarriage"))
        val car = car(name = "Car A")
        db.carDao().insert(car)
        val start = LocalDate.of(2025, 5, 1)
        val end = LocalDate.of(2025, 5, 31)
        val lower = inspectionEvent(date = start, mileage = 1_000L, carId = car.id)
        val higher = inspectionEvent(date = end, mileage = 3_000L, carId = car.id)
        dao.insertAll(listOf(lower, higher))
        usedPartDao.insert(UsedInspectablePart(inspectionEventId = higher.id, partId = part.id))

        val result = dao.getAllInDateRange(start, end, car.id).first()

        assertThat(result.map { it.event.base.mileage }).containsExactly(3_000L, 1_000L).inOrder()
        assertThat(result.first().parts.map { it.partName }).containsExactly("Undercarriage")
    }

    // region Car scoping

    @Test
    fun getAll_scopedToACarReturnsOnlyThatCarsEvents(): Unit = runBlocking {
        val carA = car(name = "Car A")
        val carB = car(name = "Car B")
        db.carDao().insert(carA)
        db.carDao().insert(carB)
        val forA = inspectionEvent(mileage = 1_000L, carId = carA.id)
        val forB = inspectionEvent(mileage = 2_000L, carId = carB.id)
        dao.insertAll(listOf(forA, forB))

        assertThat(dao.getAll(carA.id).first().map { it.id }).containsExactly(forA.id)
    }

    @Test
    fun getAll_withANullCarIdReturnsNothing(): Unit = runBlocking {
        val carA = car(name = "Car A")
        val carB = car(name = "Car B")
        db.carDao().insert(carA)
        db.carDao().insert(carB)
        val forA = inspectionEvent(mileage = 1_000L, carId = carA.id)
        val forB = inspectionEvent(mileage = 2_000L, carId = carB.id)
        val noCar = inspectionEvent(mileage = 3_000L)
        dao.insertAll(listOf(forA, forB, noCar))

        // `car_id = NULL` never matches, so no car id reads nothing
        assertThat(dao.getAll(null).first()).isEmpty()
    }

    @Test
    fun getAll_ignoresEventsThatCarryNoCarId(): Unit = runBlocking {
        val car = car(name = "Car A")
        db.carDao().insert(car)
        val forCar = inspectionEvent(mileage = 1_000L, carId = car.id)
        // Recorded before multi car support, so it carries no car id at all
        val noCar = inspectionEvent(mileage = 2_000L)
        dao.insertAll(listOf(forCar, noCar))

        assertThat(dao.getAll(car.id).first().map { it.id }).containsExactly(forCar.id)
    }

    @Test
    fun getAllInDateRange_scopedToACarReturnsOnlyThatCarsEvents(): Unit = runBlocking {
        val carA = car(name = "Car A")
        val carB = car(name = "Car B")
        db.carDao().insert(carA)
        db.carDao().insert(carB)
        val start = LocalDate.of(2025, 5, 1)
        val end = LocalDate.of(2025, 5, 31)
        val forA =
            inspectionEvent(date = LocalDate.of(2025, 5, 10), mileage = 1_000L, carId = carA.id)
        val forB =
            inspectionEvent(date = LocalDate.of(2025, 5, 11), mileage = 2_000L, carId = carB.id)
        dao.insertAll(listOf(forA, forB))

        val result = dao.getAllInDateRange(start, end, carA.id).first()

        assertThat(result.map { it.event.id }).containsExactly(forA.id)
    }

    @Test
    fun getAllInDateRange_withANullCarIdReturnsNothing(): Unit = runBlocking {
        val carA = car(name = "Car A")
        val carB = car(name = "Car B")
        db.carDao().insert(carA)
        db.carDao().insert(carB)
        val start = LocalDate.of(2025, 5, 1)
        val end = LocalDate.of(2025, 5, 31)
        val forA =
            inspectionEvent(date = LocalDate.of(2025, 5, 10), mileage = 1_000L, carId = carA.id)
        val forB =
            inspectionEvent(date = LocalDate.of(2025, 5, 11), mileage = 2_000L, carId = carB.id)
        dao.insertAll(listOf(forA, forB))

        // `car_id = NULL` never matches, so no car id reads an empty range
        assertThat(dao.getAllInDateRange(start, end, null).first()).isEmpty()
    }

    @Test
    fun getAllWithPartsOrderByDate_scopedToACarReturnsOnlyThatCarsEvents(): Unit = runBlocking {
        val carA = car(name = "Car A")
        val carB = car(name = "Car B")
        db.carDao().insert(carA)
        db.carDao().insert(carB)
        val forA =
            inspectionEvent(date = LocalDate.of(2025, 5, 10), mileage = 1_000L, carId = carA.id)
        val forB =
            inspectionEvent(date = LocalDate.of(2025, 5, 11), mileage = 2_000L, carId = carB.id)
        dao.insertAll(listOf(forA, forB))

        val page = dao.getAllWithPartsOrderByDate(carA.id).load(
            PagingSource.LoadParams.Refresh(key = null, loadSize = 10, placeholdersEnabled = false)
        )

        val ids = (page as PagingSource.LoadResult.Page).data.map { it.event.id }
        assertThat(ids).containsExactly(forA.id)
    }

    @Test
    fun getAllWithPartsOrderByDate_withANullCarIdReturnsNothing(): Unit = runBlocking {
        val carA = car(name = "Car A")
        val carB = car(name = "Car B")
        db.carDao().insert(carA)
        db.carDao().insert(carB)
        val forA =
            inspectionEvent(date = LocalDate.of(2025, 5, 10), mileage = 1_000L, carId = carA.id)
        val forB =
            inspectionEvent(date = LocalDate.of(2025, 5, 11), mileage = 2_000L, carId = carB.id)
        dao.insertAll(listOf(forA, forB))

        val page = dao.getAllWithPartsOrderByDate(null).load(
            PagingSource.LoadParams.Refresh(key = null, loadSize = 10, placeholdersEnabled = false)
        )

        // `car_id = NULL` never matches, so no car id reads an empty page
        val ids = (page as PagingSource.LoadResult.Page).data.map { it.event.id }
        assertThat(ids).isEmpty()
    }

    @Test
    fun getAllWithPartsOrderByDate_ignoresEventsThatCarryNoCarId(): Unit = runBlocking {
        val car = car(name = "Car A")
        db.carDao().insert(car)
        val forCar =
            inspectionEvent(date = LocalDate.of(2025, 5, 10), mileage = 1_000L, carId = car.id)
        // Recorded before multi car support, so it carries no car id at all
        val noCar = inspectionEvent(date = LocalDate.of(2025, 5, 11), mileage = 2_000L)
        dao.insertAll(listOf(forCar, noCar))

        val page = dao.getAllWithPartsOrderByDate(car.id).load(
            PagingSource.LoadParams.Refresh(key = null, loadSize = 10, placeholdersEnabled = false)
        )

        val ids = (page as PagingSource.LoadResult.Page).data.map { it.event.id }
        assertThat(ids).containsExactly(forCar.id)
    }

    // endregion

    @Test
    fun deleteByIds_withAnEmptyCollectionDeletesNothing(): Unit = runBlocking {
        val event = inspectionEvent()
        dao.insert(event)

        dao.deleteByIds(emptyList())

        assertThat(dao.getById(event.id)).isNotNull()
    }
}
