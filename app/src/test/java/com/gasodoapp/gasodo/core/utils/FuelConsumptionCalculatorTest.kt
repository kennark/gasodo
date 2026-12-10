package com.gasodoapp.gasodo.core.utils

import com.gasodoapp.gasodo.core.database.BaseColumns
import com.gasodoapp.gasodo.core.database.entity.RefuelEvent
import com.gasodoapp.gasodo.core.enums.units.FuelConsumption
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate
import java.util.UUID

/**
 * Unit tests for [FuelConsumptionCalculator].
 *
 * The lists passed in are always in display order, newest first, because that is the order the
 * refuel screen shows and the order the calculator walks down.
 */
class FuelConsumptionCalculatorTest {

    @Test
    fun `a full fill-up reports the liquid bought after the previous full one`() {
        // Arrange - the closing fill-up only starts the measurement, so its 30 L are not counted
        val older = event(mileage = 1000, amount = "30", fullFillUp = true)
        val newer = event(mileage = 1500, amount = "20", fullFillUp = true)

        // Act
        val result = FuelConsumptionCalculator.calculateFor(
            listOf(newer, older),
            FuelConsumption.LIQUID_PER_100_DISTANCE
        )

        // Assert - 20 L over 500 km is 4 L/100 km
        assertThat(result.keys).containsExactly(newer.id)
        val interval = result.getValue(newer.id)
        assertThat(interval.distance).isEqualTo(500)
        assertThat(interval.volume).isEqualTo(BigDecimal("20"))
        assertThat(interval.value).isEqualTo(BigDecimal("4.00"))
    }

    @Test
    fun `partial fill-ups inside the span add their liquid to the figure`() {
        // Arrange
        val older = event(mileage = 1000, amount = "30", fullFillUp = true)
        val partial = event(mileage = 1200, amount = "10", fullFillUp = false)
        val newer = event(mileage = 1500, amount = "20", fullFillUp = true)

        // Act
        val result = FuelConsumptionCalculator.calculateFor(
            listOf(newer, partial, older),
            FuelConsumption.LIQUID_PER_100_DISTANCE
        )

        // Assert - 10 L + 20 L over 500 km is 6 L/100 km
        assertThat(result).hasSize(1)
        val interval = result.getValue(newer.id)
        assertThat(interval.volume).isEqualTo(BigDecimal("30"))
        assertThat(interval.value).isEqualTo(BigDecimal("6.00"))
    }

    @Test
    fun `a partial fill-up gets no figure of its own`() {
        // Arrange
        val older = event(mileage = 1000, amount = "30", fullFillUp = true)
        val partial = event(mileage = 1200, amount = "10", fullFillUp = false)
        val newer = event(mileage = 1500, amount = "20", fullFillUp = true)

        // Act
        val result = FuelConsumptionCalculator.calculateFor(
            listOf(newer, partial, older),
            FuelConsumption.LIQUID_PER_100_DISTANCE
        )

        // Assert - the tank is not full at the partial event, so no interval is anchored there
        assertThat(result.keys).doesNotContain(partial.id)
    }

    @Test
    fun `the oldest full fill-up gets no figure`() {
        // Arrange
        val older = event(mileage = 1000, amount = "30", fullFillUp = true)
        val newer = event(mileage = 1500, amount = "20", fullFillUp = true)

        // Act
        val result = FuelConsumptionCalculator.calculateFor(
            listOf(newer, older),
            FuelConsumption.LIQUID_PER_100_DISTANCE
        )

        // Assert - nothing below it closes an interval
        assertThat(result.keys).doesNotContain(older.id)
    }

    @Test
    fun `an event without mileage gets no figure`() {
        // Arrange
        val older = event(mileage = 1000, amount = "30", fullFillUp = true)
        val newer = event(mileage = null, amount = "20", fullFillUp = true)

        // Act
        val result = FuelConsumptionCalculator.calculateFor(
            listOf(newer, older),
            FuelConsumption.LIQUID_PER_100_DISTANCE
        )

        // Assert
        assertThat(result).isEmpty()
    }

    @Test
    fun `two full fill-ups on the same mileage get no figure`() {
        // Arrange
        val older = event(mileage = 1000, amount = "30", fullFillUp = true)
        val newer = event(mileage = 1000, amount = "20", fullFillUp = true)

        // Act
        val result = FuelConsumptionCalculator.calculateFor(
            listOf(newer, older),
            FuelConsumption.LIQUID_PER_100_DISTANCE
        )

        // Assert - dividing by a zero distance would not describe anything real
        assertThat(result).isEmpty()
    }

    @Test
    fun `a back-dated entry that inverts the order gets no figure`() {
        // Arrange - the newer event carries the lower mileage
        val older = event(mileage = 1500, amount = "30", fullFillUp = true)
        val newer = event(mileage = 1000, amount = "20", fullFillUp = true)

        // Act
        val result = FuelConsumptionCalculator.calculateFor(
            listOf(newer, older),
            FuelConsumption.LIQUID_PER_100_DISTANCE
        )

        // Assert
        assertThat(result).isEmpty()
    }

    @Test
    fun `a span holding an event without an amount gets no figure`() {
        // Arrange
        val older = event(mileage = 1000, amount = "30", fullFillUp = true)
        val partial = event(mileage = 1200, amount = null, fullFillUp = false)
        val newer = event(mileage = 1500, amount = "20", fullFillUp = true)

        // Act
        val result = FuelConsumptionCalculator.calculateFor(
            listOf(newer, partial, older),
            FuelConsumption.LIQUID_PER_100_DISTANCE
        )

        // Assert - the total would silently understate the fuel burnt
        assertThat(result).isEmpty()
    }

    @Test
    fun `a full fill-up without an amount cannot anchor an interval`() {
        // Arrange
        val older = event(mileage = 1000, amount = "30", fullFillUp = true)
        val newer = event(mileage = 1500, amount = null, fullFillUp = true)

        // Act
        val result = FuelConsumptionCalculator.calculateFor(
            listOf(newer, older),
            FuelConsumption.LIQUID_PER_100_DISTANCE
        )

        // Assert
        assertThat(result).isEmpty()
    }

    @Test
    fun `the inverted unit reports the distance covered per liquid unit`() {
        // Arrange
        val older = event(mileage = 1000, amount = "30", fullFillUp = true)
        val newer = event(mileage = 1500, amount = "20", fullFillUp = true)

        // Act
        val result = FuelConsumptionCalculator.calculateFor(
            listOf(newer, older),
            FuelConsumption.DISTANCE_PER_LIQUID
        )

        // Assert - 500 km on 20 L is 25 km/L
        assertThat(result.getValue(newer.id).value).isEqualTo(BigDecimal("25.00"))
    }

    @Test
    fun `every full fill-up that closes an interval is reported`() {
        // Arrange
        val oldest = event(mileage = 1000, amount = "30", fullFillUp = true)
        val middle = event(mileage = 1500, amount = "20", fullFillUp = true)
        val newest = event(mileage = 2000, amount = "25", fullFillUp = true)

        // Act
        val result = FuelConsumptionCalculator.calculateFor(
            listOf(newest, middle, oldest),
            FuelConsumption.LIQUID_PER_100_DISTANCE
        )

        // Assert - each event closes the interval opened by the one below it
        assertThat(result.keys).containsExactly(newest.id, middle.id)
        assertThat(result.getValue(middle.id).value).isEqualTo(BigDecimal("4.00"))
        assertThat(result.getValue(newest.id).value).isEqualTo(BigDecimal("5.00"))
    }

    @Test
    fun `a list with fewer than two events yields nothing`() {
        // Arrange
        val only = event(mileage = 1000, amount = "30", fullFillUp = true)

        // Act & Assert
        assertThat(
            FuelConsumptionCalculator.calculateFor(
                listOf(only),
                FuelConsumption.LIQUID_PER_100_DISTANCE
            )
        ).isEmpty()
        assertThat(
            FuelConsumptionCalculator.calculateFor(
                emptyList(),
                FuelConsumption.LIQUID_PER_100_DISTANCE
            )
        ).isEmpty()
    }

    private fun event(
        id: UUID = UUID.randomUUID(),
        mileage: Long?,
        amount: String?,
        fullFillUp: Boolean,
    ): RefuelEvent = RefuelEvent(
        id = id,
        base = BaseColumns(
            date = LocalDate.of(2025, 1, 1),
            mileage = mileage
        ),
        amountLiters = amount?.let(::BigDecimal),
        pricePerLiter = null,
        totalCost = null,
        paymentMethod = null,
        fullFillUp = fullFillUp
    )
}
