package com.gasodoapp.gasodo.feature.onboarding

import androidx.annotation.StringRes
import com.gasodoapp.gasodo.R
import com.gasodoapp.gasodo.core.enums.units.Distance
import com.gasodoapp.gasodo.core.enums.units.FuelConsumption
import com.gasodoapp.gasodo.core.enums.units.Liquid
import com.gasodoapp.gasodo.core.settings.Units

/**
 * Ready made combination of distance, fuel volume and consumption units, offered as a shortcut at
 * the top of [OnboardingStep.UNITS].
 *
 * The currency is not part of a preset because neither of them implies one; it stays a manual
 * choice in the unit list below the shortcuts.
 */
enum class UnitPreset(
    private val distance: Distance,
    private val liquid: Liquid,
    private val fuelConsumption: FuelConsumption,
    @param:StringRes val labelRes: Int,
) {
    METRIC(
        Distance.KILOMETER,
        Liquid.LITER,
        FuelConsumption.LIQUID_PER_100_DISTANCE,
        R.string.onboarding_preset_metric,
    ),
    IMPERIAL(
        Distance.MILE,
        Liquid.GALLON,
        FuelConsumption.DISTANCE_PER_LIQUID,
        R.string.onboarding_preset_imperial,
    );

    /**
     * [units] with the three units of this preset, keeping the currency.
     */
    fun applyTo(units: Units): Units = units.copy(
        distance = distance,
        liquid = liquid,
        fuelConsumption = fuelConsumption,
    )

    /**
     * Whether [units] already describes this preset. The currency is ignored, as it is not part of
     * one.
     */
    fun matches(units: Units): Boolean =
        distance == units.distance &&
                liquid == units.liquid &&
                fuelConsumption == units.fuelConsumption

    companion object {

        /**
         * Preset [units] describes, or `null` when the units were picked individually and match
         * none of them.
         */
        fun of(units: Units): UnitPreset? = entries.firstOrNull { it.matches(units) }
    }
}