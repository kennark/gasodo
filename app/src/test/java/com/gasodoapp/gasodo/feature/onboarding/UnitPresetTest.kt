package com.gasodoapp.gasodo.feature.onboarding

import com.gasodoapp.gasodo.core.enums.units.Currency
import com.gasodoapp.gasodo.core.enums.units.Distance
import com.gasodoapp.gasodo.core.enums.units.FuelConsumption
import com.gasodoapp.gasodo.core.enums.units.Liquid
import com.gasodoapp.gasodo.core.settings.Units
import com.google.common.truth.Truth.assertThat
import org.junit.Test

/**
 * Unit tests for [UnitPreset].
 * Tests cover applying a preset and deriving which one the stored units describe.
 */
class UnitPresetTest {

    @Test
    fun `metric applies kilometers liters and volume per distance`() {
        // Arrange
        val units = Units(distance = Distance.MILE, liquid = Liquid.GALLON)

        // Act
        val result = UnitPreset.METRIC.applyTo(units)

        // Assert
        assertThat(result.distance).isEqualTo(Distance.KILOMETER)
        assertThat(result.liquid).isEqualTo(Liquid.LITER)
        assertThat(result.fuelConsumption).isEqualTo(FuelConsumption.LIQUID_PER_100_DISTANCE)
    }

    @Test
    fun `imperial applies miles gallons and distance per volume`() {
        // Arrange
        val units = Units()

        // Act
        val result = UnitPreset.IMPERIAL.applyTo(units)

        // Assert
        assertThat(result.distance).isEqualTo(Distance.MILE)
        assertThat(result.liquid).isEqualTo(Liquid.GALLON)
        assertThat(result.fuelConsumption).isEqualTo(FuelConsumption.DISTANCE_PER_LIQUID)
    }

    /**
     * The currency is a manual choice, so switching preset must not change it.
     */
    @Test
    fun `applying a preset keeps the currency`() {
        // Arrange
        val units = Units(currency = Currency.JPY)

        // Act
        val result = UnitPreset.IMPERIAL.applyTo(units)

        // Assert
        assertThat(result.currency).isEqualTo(Currency.JPY)
    }

    @Test
    fun `units are recognised as metric`() {
        // Arrange
        val units = UnitPreset.METRIC.applyTo(Units())

        // Act
        val preset = UnitPreset.of(units)

        // Assert
        assertThat(preset).isEqualTo(UnitPreset.METRIC)
    }

    @Test
    fun `units are recognised as imperial`() {
        // Arrange
        val units = UnitPreset.IMPERIAL.applyTo(Units())

        // Act
        val preset = UnitPreset.of(units)

        // Assert
        assertThat(preset).isEqualTo(UnitPreset.IMPERIAL)
    }

    @Test
    fun `the currency is ignored when deriving the preset`() {
        // Arrange
        val units = UnitPreset.IMPERIAL.applyTo(Units(currency = Currency.GBP))

        // Act
        val preset = UnitPreset.of(units)

        // Assert
        assertThat(preset).isEqualTo(UnitPreset.IMPERIAL)
    }

    /**
     * Mixed units match neither preset, so the shortcut row has to be able to show no selection.
     */
    @Test
    fun `mixed units match no preset`() {
        // Arrange
        val units = Units(distance = Distance.MILE, liquid = Liquid.LITER)

        // Act
        val preset = UnitPreset.of(units)

        // Assert
        assertThat(preset).isNull()
    }
}
