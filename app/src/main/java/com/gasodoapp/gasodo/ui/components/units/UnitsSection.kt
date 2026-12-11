package com.gasodoapp.gasodo.ui.components.units

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.gasodoapp.gasodo.R
import com.gasodoapp.gasodo.core.enums.units.Currency
import com.gasodoapp.gasodo.core.enums.units.Distance
import com.gasodoapp.gasodo.core.enums.units.FuelConsumption
import com.gasodoapp.gasodo.core.enums.units.Liquid
import com.gasodoapp.gasodo.core.settings.Units
import com.gasodoapp.gasodo.ui.components.LabelledDropdown
import com.gasodoapp.gasodo.ui.components.SectionCard

/**
 * Card with every unit preference: distance, fuel volume, currency and the fuel consumption ratio.
 *
 * Rendered by the settings screen and by the onboarding flow, so the user is asked the same
 * questions in the same way in both places.
 */
@Composable
fun UnitsSection(
    units: Units,
    onDistanceUnitChange: (Distance) -> Unit,
    onLiquidUnitChange: (Liquid) -> Unit,
    onCurrencyChange: (Currency) -> Unit,
    onFuelConsumptionUnitChange: (FuelConsumption) -> Unit,
    modifier: Modifier = Modifier,
    title: String = stringResource(R.string.settings_units),
) {
    SectionCard(title = title, modifier = modifier) {
        LabelledDropdown(
            label = stringResource(R.string.settings_distance),
            options = Distance.entries,
            selected = units.distance,
            optionLabel = { stringResource(it.nameRes) },
            onSelect = onDistanceUnitChange,
        )
        LabelledDropdown(
            label = stringResource(R.string.settings_fuel_volume),
            options = Liquid.entries,
            selected = units.liquid,
            optionLabel = { stringResource(it.nameRes) },
            onSelect = onLiquidUnitChange,
        )
        LabelledDropdown(
            label = stringResource(R.string.settings_currency_symbol),
            options = Currency.entries,
            selected = units.currency,
            optionLabel = { stringResource(it.nameRes) },
            onSelect = onCurrencyChange,
        )
        LabelledDropdown(
            label = stringResource(R.string.settings_fuel_consumption),
            options = FuelConsumption.entries,
            selected = units.fuelConsumption,
            optionLabel = { it.getName(units.distance, units.liquid) },
            onSelect = onFuelConsumptionUnitChange,
        )
    }
}
