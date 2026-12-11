package com.gasodoapp.gasodo.feature.settings

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gasodoapp.gasodo.R
import com.gasodoapp.gasodo.core.enums.DefaultTimePeriod
import com.gasodoapp.gasodo.core.enums.ThemeMode
import com.gasodoapp.gasodo.core.enums.units.Currency
import com.gasodoapp.gasodo.core.enums.units.Distance
import com.gasodoapp.gasodo.core.enums.units.FuelConsumption
import com.gasodoapp.gasodo.core.enums.units.Liquid
import com.gasodoapp.gasodo.core.settings.AppSettings
import com.gasodoapp.gasodo.core.settings.Units
import com.gasodoapp.gasodo.ui.components.LabelledDropdown
import com.gasodoapp.gasodo.ui.components.RowOfTextAndSwitch
import com.gasodoapp.gasodo.ui.components.SectionCard
import com.gasodoapp.gasodo.ui.components.TopBarScaffold
import com.gasodoapp.gasodo.ui.components.units.UnitsSection
import com.gasodoapp.gasodo.ui.icons.arrow_back
import com.gasodoapp.gasodo.ui.theme.GasodoTheme

/**
 * Screen listing the user configurable preferences.
 */
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsScreenViewModel = hiltViewModel<SettingsScreenViewModel>(),
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val units by viewModel.units.collectAsStateWithLifecycle()

    TopBarScaffold(
        title = stringResource(R.string.settings_title),
        applyBottomPadding = true,
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = arrow_back,
                    contentDescription = stringResource(R.string.cd_back)
                )
            }
        },
    ) { innerPadding ->
        SettingsContent(
            settings = settings,
            units = units,
            onThemeModeChange = viewModel::onThemeModeChange,
            onDistanceUnitChange = viewModel::onDistanceUnitChange,
            onLiquidUnitChange = viewModel::onLiquidUnitChange,
            onCurrencyUnitChange = viewModel::onCurrencySymbolChange,
            onDynamicThemeSwitch = viewModel::onDynamicThemeChange,
            onFuelConsumptionUnitChange = viewModel::onFuelConsumptionUnitChange,
            onOverviewDefaultTimePeriodChange = viewModel::onOverviewDefaultTimePeriodChange,
            modifier = Modifier.padding(innerPadding),
        )
    }
}

@Composable
private fun SettingsContent(
    settings: AppSettings,
    units: Units,
    onThemeModeChange: (ThemeMode) -> Unit,
    onDistanceUnitChange: (Distance) -> Unit,
    onLiquidUnitChange: (Liquid) -> Unit,
    onCurrencyUnitChange: (Currency) -> Unit,
    onDynamicThemeSwitch: (Boolean) -> Unit,
    onFuelConsumptionUnitChange: (FuelConsumption) -> Unit,
    onOverviewDefaultTimePeriodChange: (DefaultTimePeriod) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SectionCard(title = stringResource(R.string.settings_appearance)) {
            ThemeModeSelector(
                themeMode = settings.themeMode,
                onThemeModeChange = onThemeModeChange,
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                DynamicThemeSwitch(
                    useDynamicTheme = settings.useDynamicTheme,
                    onDynamicThemeSwitch = onDynamicThemeSwitch
                )
            }
        }

        SectionCard(title = stringResource(R.string.settings_overview)) {
            LabelledDropdown(
                label = stringResource(R.string.settings_overview_default_time_period),
                options = DefaultTimePeriod.entries,
                selected = settings.overviewDefaultTimePeriod,
                optionLabel = { it.label() },
                onSelect = onOverviewDefaultTimePeriodChange,
            )
        }

        UnitsSection(
            units = units,
            onDistanceUnitChange = onDistanceUnitChange,
            onLiquidUnitChange = onLiquidUnitChange,
            onCurrencyChange = onCurrencyUnitChange,
            onFuelConsumptionUnitChange = onFuelConsumptionUnitChange,
        )
    }
}

@Composable
private fun ThemeModeSelector(
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.settings_theme),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = themeMode.description(),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            ThemeMode.entries.forEachIndexed { index, mode ->
                SegmentedButton(
                    selected = mode == themeMode,
                    onClick = { onThemeModeChange(mode) },
                    shape = SegmentedButtonDefaults.itemShape(
                        index = index,
                        count = ThemeMode.entries.size,
                    ),
                    label = { Text(mode.label()) },
                )
            }
        }
    }
}

/**
 * Toggle between the Material You wallpaper palette and the app's own colour scheme.
 *
 * The switch should be hidden below Android 12
 */
@Composable
private fun DynamicThemeSwitch(
    useDynamicTheme: Boolean,
    onDynamicThemeSwitch: (Boolean) -> Unit,
) {
    RowOfTextAndSwitch(
        text = stringResource(R.string.settings_dynamic_theme),
        checked = useDynamicTheme,
        onCheckedChange = onDynamicThemeSwitch
    )
}

@Preview(showBackground = true)
@Composable
private fun SettingsContentSystemPreview() {
    GasodoTheme(darkTheme = false) {
        SettingsContent(
            settings = AppSettings(themeMode = ThemeMode.SYSTEM),
            units = Units(),
            onThemeModeChange = {},
            onDistanceUnitChange = {},
            onLiquidUnitChange = {},
            onCurrencyUnitChange = {},
            onDynamicThemeSwitch = {},
            onFuelConsumptionUnitChange = {},
            onOverviewDefaultTimePeriodChange = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SettingsContentLightPreview() {
    GasodoTheme(darkTheme = false) {
        SettingsContent(
            settings = AppSettings(themeMode = ThemeMode.LIGHT),
            units = Units(),
            onThemeModeChange = {},
            onDistanceUnitChange = {},
            onLiquidUnitChange = {},
            onCurrencyUnitChange = {},
            onDynamicThemeSwitch = {},
            onFuelConsumptionUnitChange = {},
            onOverviewDefaultTimePeriodChange = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SettingsContentDarkPreview() {
    GasodoTheme(darkTheme = true) {
        SettingsContent(
            settings = AppSettings(themeMode = ThemeMode.DARK),
            units = Units(),
            onThemeModeChange = {},
            onDistanceUnitChange = {},
            onLiquidUnitChange = {},
            onCurrencyUnitChange = {},
            onDynamicThemeSwitch = {},
            onFuelConsumptionUnitChange = {},
            onOverviewDefaultTimePeriodChange = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SettingsContentImperialUnitsPreview() {
    GasodoTheme(darkTheme = false) {
        SettingsContent(
            settings = AppSettings(),
            units = Units(distance = Distance.MILE, liquid = Liquid.GALLON),
            onThemeModeChange = {},
            onDistanceUnitChange = {},
            onLiquidUnitChange = {},
            onCurrencyUnitChange = {},
            onDynamicThemeSwitch = {},
            onFuelConsumptionUnitChange = {},
            onOverviewDefaultTimePeriodChange = {},
        )
    }
}
