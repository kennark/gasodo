package com.gasodoapp.gasodo.feature.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gasodoapp.gasodo.R
import com.gasodoapp.gasodo.core.database.entity.Car
import com.gasodoapp.gasodo.core.enums.FuelType
import com.gasodoapp.gasodo.core.enums.units.Currency
import com.gasodoapp.gasodo.core.enums.units.Distance
import com.gasodoapp.gasodo.core.enums.units.FuelConsumption
import com.gasodoapp.gasodo.core.enums.units.Liquid
import com.gasodoapp.gasodo.core.settings.Units
import com.gasodoapp.gasodo.ui.components.OptionButtonRow
import com.gasodoapp.gasodo.ui.components.car.CarEditorDialog
import com.gasodoapp.gasodo.ui.components.car.CarSetupCard
import com.gasodoapp.gasodo.ui.components.units.UnitsSection
import com.gasodoapp.gasodo.ui.theme.GasodoTheme
import kotlinx.coroutines.launch

/**
 * First run flow asking for the unit preferences and for the first car.
 *
 * Both stages live in a [HorizontalPager], which owns the position: swiping and the buttons below
 * drive the same state, and the pager state survives configuration changes, so there is no second
 * place that could disagree about the current stage.
 *
 * @param onFinished invoked once the flow has been finished and the stored flag is
 * written, so the caller can hand over to the main screen.
 */
@Composable
fun OnboardingScreen(
    onFinished: () -> Unit,
    viewModel: OnboardingScreenViewModel = hiltViewModel<OnboardingScreenViewModel>(),
) {
    val units by viewModel.units.collectAsStateWithLifecycle()
    val firstCar by viewModel.firstCar.collectAsStateWithLifecycle()
    val editor by viewModel.carEditor.state.collectAsStateWithLifecycle()
    // Resolved here because the dialog takes plain labels, not a composable lambda.
    val fuelTypeLabels = FuelType.entries.associateWith { stringResource(it.labelRes) }

    OnboardingContent(
        units = units,
        firstCar = firstCar,
        onPresetSelected = viewModel::onPresetSelected,
        onDistanceUnitChange = viewModel::onDistanceUnitChange,
        onLiquidUnitChange = viewModel::onLiquidUnitChange,
        onCurrencyChange = viewModel::onCurrencyChange,
        onFuelConsumptionUnitChange = viewModel::onFuelConsumptionUnitChange,
        onAddCarClick = viewModel.carEditor::startNew,
        onFinish = { viewModel.onFinish(onFinished) },
    )

    editor?.let { current ->
        CarEditorDialog(
            state = current,
            fuelTypeLabels = fuelTypeLabels,
            onNameChange = viewModel.carEditor::onNameChange,
            onMakeChange = viewModel.carEditor::onMakeChange,
            onModelChange = viewModel.carEditor::onModelChange,
            onFuelTypeChange = viewModel.carEditor::onFuelTypeChange,
            onPurchaseDateChange = viewModel.carEditor::onPurchaseDateChange,
            onVinChange = viewModel.carEditor::onVinChange,
            onLicensePlateChange = viewModel.carEditor::onLicensePlateChange,
            onDismiss = viewModel.carEditor::dismiss,
        ) {
            viewModel.carEditor.confirm()
        }
    }
}

/**
 * Stateless body of the flow.
 *
 * @param initialStep stage to open on, only used to preview the later stage.
 */
@Composable
private fun OnboardingContent(
    units: Units,
    firstCar: Car?,
    onPresetSelected: (UnitPreset) -> Unit,
    onDistanceUnitChange: (Distance) -> Unit,
    onLiquidUnitChange: (Liquid) -> Unit,
    onCurrencyChange: (Currency) -> Unit,
    onFuelConsumptionUnitChange: (FuelConsumption) -> Unit,
    onAddCarClick: () -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
    initialStep: OnboardingStep = OnboardingStep.START,
) {
    val pagerState = rememberPagerState(
        initialPage = initialStep.ordinal,
        pageCount = { OnboardingStep.entries.size },
    )
    val coroutineScope = rememberCoroutineScope()
    val step = OnboardingStep.entries[pagerState.currentPage]

    // System back steps back through the flow instead of leaving the app.
    BackHandler(enabled = pagerState.currentPage > 0) {
        coroutineScope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
    }

    Scaffold(contentWindowInsets = WindowInsets.safeDrawing) { innerPadding ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) { page ->
                when (OnboardingStep.entries[page]) {
                    OnboardingStep.START -> Start()

                    OnboardingStep.UNITS -> Stage(
                        title = stringResource(R.string.onboarding_units_title),
                        subtitle = stringResource(R.string.onboarding_units_subtitle),
                    ) {
                        OptionButtonRow(
                            label = stringResource(R.string.onboarding_preset_label),
                            options = UnitPreset.entries,
                            selectedOption = UnitPreset.of(units),
                            optionLabel = { stringResource(it.labelRes) },
                            onSelectionChange = onPresetSelected,
                        )
                        UnitsSection(
                            units = units,
                            onDistanceUnitChange = onDistanceUnitChange,
                            onLiquidUnitChange = onLiquidUnitChange,
                            onCurrencyChange = onCurrencyChange,
                            onFuelConsumptionUnitChange = onFuelConsumptionUnitChange,
                        )
                    }

                    OnboardingStep.CAR -> Stage(
                        title = stringResource(R.string.onboarding_car_title),
                        subtitle = stringResource(R.string.onboarding_car_subtitle),
                    ) {
                        CarSetupCard(
                            car = firstCar,
                            onAddCarClick = onAddCarClick,
                        )
                    }
                }
            }

            OnboardingBar(
                step = step,
                firstCar = firstCar,
                onBack = {
                    coroutineScope.launch {
                        pagerState.animateScrollToPage(pagerState.currentPage - 1)
                    }
                },
                onNext = {
                    coroutineScope.launch {
                        pagerState.animateScrollToPage(pagerState.currentPage + 1)
                    }
                },
                onFinish = onFinish,
            )
        }
    }
}

/**
 * Welcome stage: what the app does, before the flow asks for anything.
 *
 * Centred instead of using [Stage] because there is nothing to fill in here, and the flow is meant
 * to open on a calm screen rather than on a form.
 */
@Composable
private fun Start(modifier: Modifier = Modifier) {

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Surface(
            shape = CircleShape,
            color = colorResource(R.color.launcher_icon_background),
            modifier = Modifier.size(96.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Image(
                    painter = painterResource(R.drawable.launcher_icon_foreground),
                    contentDescription = null,
                    modifier = Modifier.size(142.dp),
                    contentScale = ContentScale.None
                )
            }
        }

        Text(
            text = stringResource(R.string.onboarding_start_title),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.onboarding_start_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * Scrollable body of a single stage: a heading, an explanation and the stage specific content.
 */
@Composable
private fun Stage(
    title: String,
    subtitle: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
            .padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        content()
    }
}

/**
 * Back and continue actions.
 */
@Composable
private fun OnboardingBar(
    step: OnboardingStep,
    firstCar: Car?,
    onBack: () -> Unit,
    onNext: () -> Unit,
    onFinish: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (step != OnboardingStep.START) {
            OutlinedButton(onClick = onBack) {
                Text(stringResource(R.string.onboarding_back))
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        if (step == OnboardingStep.CAR) {
            Button(
                enabled = firstCar != null,
                onClick = onFinish
            ) {
                Text(stringResource(R.string.onboarding_get_started))
            }
        } else {
            Button(onClick = onNext) {
                Text(stringResource(R.string.onboarding_next))
            }
        }
    }
}

@Preview(showBackground = true, heightDp = 720)
@Composable
private fun OnboardingStartStagePreview() {
    GasodoTheme(darkTheme = false) {
        OnboardingContent(
            units = Units(),
            firstCar = null,
            onPresetSelected = {},
            onDistanceUnitChange = {},
            onLiquidUnitChange = {},
            onCurrencyChange = {},
            onFuelConsumptionUnitChange = {},
            onAddCarClick = {},
            onFinish = {},
        )
    }
}

@Preview(showBackground = true, heightDp = 720)
@Composable
private fun OnboardingStartStageDarkPreview() {
    GasodoTheme(darkTheme = true) {
        OnboardingContent(
            units = Units(),
            firstCar = null,
            onPresetSelected = {},
            onDistanceUnitChange = {},
            onLiquidUnitChange = {},
            onCurrencyChange = {},
            onFuelConsumptionUnitChange = {},
            onAddCarClick = {},
            onFinish = {},
        )
    }
}

@Preview(showBackground = true, heightDp = 720)
@Composable
private fun OnboardingUnitsStageImperialPreview() {
    GasodoTheme(darkTheme = true) {
        OnboardingContent(
            units = Units(distance = Distance.MILE, liquid = Liquid.GALLON),
            firstCar = null,
            onPresetSelected = {},
            onDistanceUnitChange = {},
            onLiquidUnitChange = {},
            onCurrencyChange = {},
            onFuelConsumptionUnitChange = {},
            onAddCarClick = {},
            onFinish = {},
            initialStep = OnboardingStep.UNITS,
        )
    }
}

@Preview(showBackground = true, heightDp = 720)
@Composable
private fun OnboardingCarStageEmptyPreview() {
    GasodoTheme(darkTheme = false) {
        OnboardingContent(
            units = Units(),
            firstCar = null,
            onPresetSelected = {},
            onDistanceUnitChange = {},
            onLiquidUnitChange = {},
            onCurrencyChange = {},
            onFuelConsumptionUnitChange = {},
            onAddCarClick = {},
            onFinish = {},
            initialStep = OnboardingStep.CAR,
        )
    }
}

@Preview(showBackground = true, heightDp = 720)
@Composable
private fun OnboardingCarStageFilledPreview() {
    GasodoTheme(darkTheme = true) {
        OnboardingContent(
            units = Units(),
            firstCar = Car(name = "Family Wagon", make = "Volvo", model = "V70"),
            onPresetSelected = {},
            onDistanceUnitChange = {},
            onLiquidUnitChange = {},
            onCurrencyChange = {},
            onFuelConsumptionUnitChange = {},
            onAddCarClick = {},
            onFinish = {},
            initialStep = OnboardingStep.CAR,
        )
    }
}
