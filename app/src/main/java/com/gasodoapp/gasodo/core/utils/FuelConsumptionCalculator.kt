package com.gasodoapp.gasodo.core.utils

import com.gasodoapp.gasodo.core.database.entity.RefuelEvent
import com.gasodoapp.gasodo.core.enums.units.FuelConsumption
import java.math.BigDecimal
import java.util.UUID

/**
 * Fuel burnt over the distance covered between two full fill-ups.
 *
 * [distance] and [volume] are the raw measurement, kept alongside [value] so a card can show what
 * the figure was measured over instead of an orphan number. [value] is already expressed in the
 * requested [FuelConsumption] ratio.
 */
data class ConsumptionInterval(
    val distance: Long,
    val volume: BigDecimal,
    val value: BigDecimal,
)

/**
 * Measures fuel consumption between the full fill-ups of a list of refuel events.
 *
 * Consumption can only be measured between two full fill-ups: the tank must be full at both ends,
 * otherwise the volume refuelled in between says nothing about what the engine burnt. A partial
 * fill-up therefore never anchors a measurement of its own — it only adds its volume to the figure
 * of the full fill-up that closes the interval it sits in.
 *
 * The same ratio math backs the overview screen's consumption card and chart, so the two can never
 * report different numbers for the same fill-ups.
 */
object FuelConsumptionCalculator {

    /**
     * One entry per full fill-up of [events] that closes a measurable interval, keyed by its id.
     *
     * [events] must be in display order, newest first, exactly as the list shows them: the interval
     * of an event is closed by the nearest full fill-up *below* it. Events that cannot anchor or
     * close a measurement are absent from the result rather than mapped to a wrong figure, so a
     * caller can simply omit the block when its id is missing.
     */
    fun calculateFor(
        events: List<RefuelEvent>,
        unit: FuelConsumption,
    ): Map<UUID, ConsumptionInterval> {
        if (events.size < 2) {
            return emptyMap()
        }

        val intervals = LinkedHashMap<UUID, ConsumptionInterval>()
        events.forEachIndexed { index, event ->
            val interval = intervalAt(events, index, unit) ?: return@forEachIndexed
            intervals[event.id] = interval
        }
        return intervals
    }

    /**
     * Interval ending at the event at [index], or `null` when that event does not delimit one.
     */
    private fun intervalAt(
        events: List<RefuelEvent>,
        index: Int,
        unit: FuelConsumption,
    ): ConsumptionInterval? {
        val opening = events[index]
        if (!opening.canAnchorInterval()) {
            return null
        }

        // The nearest full fill-up below this one closes the interval. The last full fill-up of the
        // list has nothing below it, so it opens nothing and no figure is reported for it.
        val closingIndex = (index + 1 until events.size).firstOrNull { candidate ->
            events[candidate].canAnchorInterval()
        } ?: return null
        val closing = events[closingIndex]

        val distance = opening.base.mileage!! - closing.base.mileage!!

        // Two fill-ups logged at the same mileage, or a back-dated entry that inverts the order,
        // describe no stretch of road; any ratio built from them would be meaningless.
        if (distance <= 0) {
            return null
        }

        // The tank was full when the closing fill-up was recorded, so every litre bought after it
        // and up to the opening fill-up is fuel the engine burnt over this distance. The closing
        // fill-up itself only starts the measurement.
        val refills = events.subList(index, closingIndex)
        if (refills.any { event -> event.amountLiters == null }) {
            return null
        }

        val volume = refills.sumOf { event -> event.amountLiters!! }

        return ConsumptionInterval(
            distance = distance,
            volume = volume,
            value = convert(unit, volume, BigDecimal(distance)),
        )
    }

    /**
     * Turns a [volume] burnt over a [distance] into a figure for [unit].
     *
     * Both values must describe the same stretch of road, so the two branches only differ by the
     * ratio they build from them.
     */
    fun convert(
        unit: FuelConsumption,
        volume: BigDecimal,
        distance: BigDecimal,
    ): BigDecimal = when (unit) {
        // Liquid burnt per hundred distance units: volume / distance * 100.
        FuelConsumption.LIQUID_PER_100_DISTANCE -> volume
            .divide(distance, BigDecimalUtils.CONTEXT)
            .multiply(BigDecimal(100))

        // Distance covered per liquid unit, the inverse ratio: distance / volume.
        FuelConsumption.DISTANCE_PER_LIQUID -> distance
            .divide(volume, BigDecimalUtils.CONTEXT)
    }.setScale(2, BigDecimalUtils.ROUNDING_MODE)

    /**
     * Whether this event can open or close a measured interval.
     *
     * A consumption figure needs two full fill-ups and the mileage between them, so an event
     * missing either cannot take part. The volume is checked too: an event without it cannot be a
     * full fill-up the user actually recorded, and an interval containing one has no total to
     * divide.
     */
    private fun RefuelEvent.canAnchorInterval(): Boolean =
        fullFillUp && base.mileage != null && amountLiters != null
}
