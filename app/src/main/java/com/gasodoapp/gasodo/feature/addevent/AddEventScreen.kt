package com.gasodoapp.gasodo.feature.addevent

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.byValue
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DatePickerState
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.getSelectedDate
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gasodoapp.gasodo.R
import com.gasodoapp.gasodo.core.database.entity.InspectablePart
import com.gasodoapp.gasodo.core.database.entity.MaintenanceServiceType
import com.gasodoapp.gasodo.core.database.entity.SavedLocation
import com.gasodoapp.gasodo.core.enums.EventType
import com.gasodoapp.gasodo.core.enums.InspectionStatus
import com.gasodoapp.gasodo.core.enums.PaymentMethod
import com.gasodoapp.gasodo.core.settings.Units
import com.gasodoapp.gasodo.core.settings.liquidSingularLabel
import com.gasodoapp.gasodo.core.utils.BigDecimalUtils
import com.gasodoapp.gasodo.core.utils.toDisplayString
import com.gasodoapp.gasodo.ui.components.OptionButtonRow
import com.gasodoapp.gasodo.ui.components.TopBarScaffold
import com.gasodoapp.gasodo.ui.icons.add
import com.gasodoapp.gasodo.ui.icons.arrow_back
import com.gasodoapp.gasodo.ui.icons.check
import com.gasodoapp.gasodo.ui.icons.error
import com.gasodoapp.gasodo.ui.theme.GasodoTheme
import com.gasodoapp.gasodo.ui.theme.LocalIsDarkTheme
import java.math.BigDecimal
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle


@Composable
fun AddEventScreen(
    onDismiss: () -> Unit,
    onSnackbarMessage: () -> Unit,
    viewModel: AddEventScreenViewModel = hiltViewModel<AddEventScreenViewModel>()
) {

    val baseState by viewModel.baseUiState.collectAsStateWithLifecycle()
    val refuelState by viewModel.refuelUiState.collectAsStateWithLifecycle()
    val inspectionState by viewModel.inspectionUiState.collectAsStateWithLifecycle()
    val maintenanceState by viewModel.maintenanceUiState.collectAsStateWithLifecycle()
    val dismissDialog by viewModel.dismissDialog.collectAsStateWithLifecycle()
    val formErrors by viewModel.formErrors.collectAsStateWithLifecycle()
    val formType = viewModel.type
    val locations by viewModel.locations.collectAsStateWithLifecycle(initialValue = emptyList())
    val serviceTypes by viewModel.serviceTypes.collectAsStateWithLifecycle(initialValue = emptyList())
    val inspectableParts by viewModel.inspectableParts.collectAsStateWithLifecycle(initialValue = emptyList())
    val units by viewModel.units.collectAsStateWithLifecycle()

    val view = LocalView.current
    // Read the app's own theme rather than the device setting
    val darkIcons = !LocalIsDarkTheme.current

    // Fix white status bar icons on white mode dialog
    SideEffect {
        val dialogWindow = (view.parent as? DialogWindowProvider)?.window ?: return@SideEffect

        // Match icon appearance
        val controller = WindowCompat.getInsetsController(dialogWindow, view)
        controller.isAppearanceLightStatusBars = darkIcons
        controller.isAppearanceLightNavigationBars = darkIcons
    }

    LaunchedEffect(dismissDialog) {
        if (dismissDialog) {
            onSnackbarMessage()
            onDismiss()
        }
    }

    var showDiscardDialog by remember { mutableStateOf(false) }

    BackHandler(enabled = viewModel.isFormDirty) {
        showDiscardDialog = true
    }

    if (showDiscardDialog) {
        AlertDialog(
            { showDiscardDialog = false },
            { TextButton(onClick = { onDismiss() }) { Text(stringResource(R.string.common_leave)) } },
            dismissButton = {
                TextButton(onClick = {
                    showDiscardDialog = false
                }) { Text(stringResource(R.string.common_cancel)) }
            },
            title = { Text(stringResource(R.string.add_event_leave_title)) },
            text = { Text(stringResource(R.string.add_event_leave_message)) }
        )
    }

    fun checkConfirmOrDismiss() {
        if (viewModel.isFormDirty) {
            showDiscardDialog = true
        } else {
            onDismiss()
        }
    }

    TopBarScaffold(
        stringResource(
            if (viewModel.id == null) R.string.add_event_new_title
            else R.string.add_event_edit_title
        ),
        subtitle = formType.label(),
        navigationIcon = {
            IconButton(onClick = { checkConfirmOrDismiss() }) {
                Icon(
                    imageVector = arrow_back,
                    contentDescription = stringResource(R.string.cd_back)
                )
            }
        },
        actions = {
            Row(
                modifier = Modifier.padding(end = 4.dp)
            ) {
                FilledIconButton(
                    modifier = Modifier.size(
                        IconButtonDefaults.smallContainerSize(
                            IconButtonDefaults.IconButtonWidthOption.Wide
                        )
                    ),
                    onClick = viewModel::onSubmit
                ) {
                    Icon(
                        imageVector = check,
                        contentDescription = stringResource(R.string.cd_save_event)
                    )
                }
            }
        },
        applyBottomPadding = true
    ) { innerPadding ->
        FormContent(
            innerPadding,
            baseState,
            viewModel,
            refuelState,
            maintenanceState,
            inspectionState,
            locations,
            serviceTypes,
            inspectableParts,
            formErrors,
            units,
        )
    }
}

@Composable
private fun FormContent(
    paddingValues: PaddingValues,
    baseState: AddEventTypeFormState,
    viewModel: AddEventScreenViewModel,
    refuelState: RefuelEventFormState,
    maintenanceState: MaintenanceEventFormState,
    inspectionState: InspectionEventFormState,
    locations: List<SavedLocation>,
    serviceTypes: List<MaintenanceServiceType>,
    inspectableParts: List<InspectablePart>,
    formErrors: AddEventFormErrors,
    units: Units
) {
    val scrollState = rememberScrollState()

    // The form level error is rendered above the fields, which can be scrolled out of view by the
    // time the user presses save at the bottom of a long form.
    LaunchedEffect(formErrors.form) {
        if (formErrors.form != null) scrollState.animateScrollTo(0)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues)
            .padding(horizontal = 16.dp)
            .verticalScroll(scrollState),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        formErrors.form?.let { formError ->
            FormErrorBanner(text = formError.message())
        }

        if (formErrors.errorCount > 0) {
            FormErrorBanner(
                text = pluralStringResource(
                    R.plurals.add_event_fields_need_attention,
                    formErrors.errorCount,
                    formErrors.errorCount
                ),
            )
        }

        BaseForm(
            state = baseState,
            mileageState = viewModel.mileageField,
            onLocationChange = viewModel::onLocationChange,
            notesState = viewModel.notesField,
            datePickerState = viewModel.datePickerState,
            locations = locations,
            errors = formErrors,
            units = units
        )

        when (baseState.type) {
            EventType.REFUEL -> {
                RefuelForm(
                    state = refuelState,
                    amountState = viewModel.amountTextField,
                    onCalculateCostChange = viewModel::onCalculateCostChange,
                    costState = viewModel.costTextField,
                    pricePerLiterState = viewModel.pricePerLiterTextField,
                    onPaymentMethodChange = viewModel::onRefuelPaymentMethodChange,
                    onFullFillUpChange = viewModel::onFullFillUpChange,
                    errors = formErrors,
                    units = units
                )
            }

            EventType.MAINTENANCE -> {
                MaintenanceForm(
                    state = maintenanceState,
                    costState = viewModel.costTextField,
                    serviceTypes = serviceTypes,
                    onServiceTypeChange = viewModel::onServiceTypeChange,
                    onCreateNewServiceType = viewModel::onCreateNewServiceType,
                    onPaymentMethodChange = viewModel::onMaintenancePaymentMethodChange,
                    errors = formErrors,
                    units = units
                )
            }

            EventType.INSPECTION -> {
                InspectionForm(
                    state = inspectionState,
                    inspectableParts = inspectableParts,
                    onInspectedPartChange = viewModel::onInspectedPartChange,
                    onCreateNewInspectablePart = viewModel::onCreateNewInspectablePart,
                    onStatusChange = viewModel::onStatusChange
                )
            }
        }
    }
}

/**
 * Shows a problem that belongs to the form as a whole instead of to one of its fields.
 *
 * The fields report their own problems through `supportingText`; an error such as the missing car
 * selection has no field to sit under, so it is announced above them in the error colours of the
 * theme.
 *
 * @param text the text to render
 */
@Composable
private fun FormErrorBanner(
    text: String,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = error,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun FormErrorBannerPreview() {
    GasodoTheme {
        // Padded like the form that hosts it, which is where the banner gets its insets from.
        Column(modifier = Modifier.padding(16.dp)) {
            FormErrorBanner(
                text = FieldError.NO_CAR_SELECTED.message(),
            )
        }
    }
}

@Composable
fun BaseForm(
    state: AddEventTypeFormState,
    mileageState: TextFieldState,
    onLocationChange: (SavedLocation) -> Unit,
    notesState: TextFieldState,
    datePickerState: DatePickerState,
    locations: List<SavedLocation>,
    errors: AddEventFormErrors = AddEventFormErrors(),
    units: Units = Units(),
) {
    Column(
        modifier = Modifier
            .fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Mileage Field
        OutlinedTextField(
            state = mileageState,
            label = { Text(stringResource(R.string.common_mileage)) },
            lineLimits = TextFieldLineLimits.SingleLine,
            modifier = Modifier.fillMaxWidth(),
            trailingIcon = { Text(units.distanceLabel) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            isError = errors.mileage != null,
            supportingText = errors.mileage?.let { error -> { Text(error.message()) } },
            inputTransformation = InputTransformation.byValue { current, proposed ->
                if ("""\D""".toRegex() in proposed) current else proposed
            }

        )

        // Date Picker
        var showDateModal by remember { mutableStateOf(false) }
        OutlinedTextField(
            value = datePickerState.getSelectedDate()?.format(
                DateTimeFormatter.ofLocalizedDate(
                    FormatStyle.MEDIUM
                )
            ) ?: "",
            onValueChange = {},
            label = { Text(stringResource(R.string.common_date)) },
            readOnly = true,
            singleLine = true,
            isError = errors.date != null,
            supportingText = errors.date?.let { error -> { Text(error.message()) } },
            modifier = Modifier
                .fillMaxWidth()
                .pointerInput(datePickerState) {
                    awaitEachGesture {
                        // Modifier.clickable doesn't work for text fields, so we use Modifier.pointerInput
                        // in the Initial pass to observe events before the text field consumes them
                        // in the Main pass.
                        awaitFirstDown(pass = PointerEventPass.Initial)
                        val upEvent = waitForUpOrCancellation(pass = PointerEventPass.Initial)
                        if (upEvent != null) {
                            showDateModal = true
                        }
                    }
                },
        )
        if (showDateModal) {
            DatePickerDialog(
                onDismissRequest = { showDateModal = false },
                confirmButton = {
                    TextButton(onClick = {
                        showDateModal = false
                    }) {
                        Text(stringResource(R.string.common_ok))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDateModal = false }) {
                        Text(stringResource(R.string.common_cancel))
                    }
                }
            ) {
                DatePicker(state = datePickerState)
            }
        }

        // Location Field
        var showLocationDialog by remember { mutableStateOf(false) }
        OutlinedTextField(
            value = state.location?.name ?: "",
            onValueChange = {},
            label = { Text(stringResource(R.string.common_location)) },
            readOnly = true,
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .pointerInput(state.location?.name) {
                    awaitEachGesture {
                        // Modifier.clickable doesn't work for text fields, so we use Modifier.pointerInput
                        // in the Initial pass to observe events before the text field consumes them
                        // in the Main pass.
                        awaitFirstDown(pass = PointerEventPass.Initial)
                        val upEvent = waitForUpOrCancellation(pass = PointerEventPass.Initial)
                        if (upEvent != null) {
                            showLocationDialog = true
                        }
                    }
                },
        )
        val selectedLocation = remember { mutableStateOf(state.location) }

        if (showLocationDialog) {
            LocationSelectDialog(
                locations = locations,
                onLocationChange = onLocationChange,
                onDismissDialog = {
                    showLocationDialog = false
                },
                selectedLocation = selectedLocation
            )
        }

        // Notes Field
        OutlinedTextField(
            state = notesState,
            label = { Text(stringResource(R.string.common_notes)) },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
fun RefuelForm(
    state: RefuelEventFormState,
    amountState: TextFieldState,
    onCalculateCostChange: (Boolean) -> Unit,
    costState: TextFieldState,
    pricePerLiterState: TextFieldState,
    onPaymentMethodChange: (PaymentMethod) -> Unit,
    onFullFillUpChange: (Boolean) -> Unit,
    errors: AddEventFormErrors = AddEventFormErrors(),
    units: Units = Units(),
) {
    Column(
        modifier = Modifier
            .fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            stringResource(R.string.add_event_section_refuel_details),
            style = MaterialTheme.typography.titleMedium
        )

        // Amount Field (fuel volume)
        OutlinedTextField(
            state = amountState,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            label = { Text(stringResource(R.string.common_amount)) },
            lineLimits = TextFieldLineLimits.SingleLine,
            modifier = Modifier.fillMaxWidth(),
            trailingIcon = { Text(units.liquidLabel) },
            isError = errors.amount != null,
            supportingText = errors.amount?.let { error -> { Text(error.message()) } },
            inputTransformation = InputTransformation.byValue { current, proposed ->
                if ("""[^0-9,.]""".toRegex() in proposed) current else proposed
            }
        )

        // Tank fill type: partial or full
        OptionButtonRow(
            label = stringResource(R.string.add_event_fill_type),
            options = listOf(false, true),
            selectedOption = state.fullFillUp,
            optionLabel = { fullFillUp ->
                stringResource(
                    if (fullFillUp) R.string.add_event_full_tank
                    else R.string.add_event_partial_tank
                )
            },
            onSelectionChange = onFullFillUpChange,
        )

        // Which value the user enters and which one is derived from it
        OptionButtonRow(
            label = stringResource(R.string.add_event_calculate_from),
            options = listOf(false, true),
            selectedOption = state.calculateCost,
            optionLabel = { calculateCost ->
                if (calculateCost) {
                    stringResource(
                        R.string.add_event_price_per_liquid,
                        units.liquidSingularLabel()
                    )
                } else {
                    stringResource(R.string.common_cost)
                }
            },
            onSelectionChange = onCalculateCostChange,
        )

        if (state.calculateCost) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Price per volume unit Field
                OutlinedTextField(
                    state = pricePerLiterState,
                    label = {
                        Text(
                            stringResource(
                                R.string.add_event_price_per_liquid,
                                units.liquidSingularLabel()
                            )
                        )
                    },
                    lineLimits = TextFieldLineLimits.SingleLine,
                    modifier = Modifier.weight(2f),
                    trailingIcon = { Text(units.pricePerLiquidLabel) },
                    isError = errors.pricePerLiter != null,
                    supportingText = errors.pricePerLiter?.let { error ->
                        { Text(error.message(units.liquid)) }
                    },
                    inputTransformation = InputTransformation.byValue { current, proposed ->
                        if ("""[^0-9,.]""".toRegex() in proposed) current else proposed
                    }
                )

                // Display calculated total cost (read-only)
                OutlinedTextField(
                    value = amountState.text.toString().toBigDecimalOrNull()?.multiply(
                        pricePerLiterState.text.toString().toBigDecimalOrNull() ?: BigDecimal.ZERO
                    )?.toDisplayString(2)
                        ?: BigDecimal.ZERO.toDisplayString(2),
                    onValueChange = {},
                    label = { Text(stringResource(R.string.add_event_total_cost)) },
                    readOnly = true,
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Total Cost Field (manual entry)
                OutlinedTextField(
                    state = costState,
                    label = { Text(stringResource(R.string.add_event_total_cost)) },
                    lineLimits = TextFieldLineLimits.SingleLine,
                    modifier = Modifier.weight(2f),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    trailingIcon = { Text(units.currencyLabel) },
                    isError = errors.cost != null,
                    supportingText = errors.cost?.let { error -> { Text(error.message()) } },
                    inputTransformation = InputTransformation.byValue { current, proposed ->
                        if ("""[^0-9,.]""".toRegex() in proposed) current else proposed
                    }
                )

                // Display calculated price per volume unit (read-only)
                OutlinedTextField(
                    value = costState.text.toString().toBigDecimalOrNull()?.divide(
                        amountState.text.toString().toBigDecimalOrNull() ?: BigDecimal.ONE,
                        BigDecimalUtils.SCALE, BigDecimalUtils.ROUNDING_MODE
                    )?.toDisplayString(3)
                        ?: BigDecimal.ZERO.toDisplayString(3),
                    onValueChange = {},
                    label = {
                        Text(
                            stringResource(
                                R.string.add_event_price_per_liquid,
                                units.liquidSingularLabel()
                            )
                        )
                    },
                    readOnly = true,
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        PaymentMethodDropdown(
            selectedValue = state.paymentMethod,
            onPaymentMethodChange = onPaymentMethodChange
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun RefuelFormPreview() {
    GasodoTheme {
        RefuelForm(
            state = RefuelEventFormState(),
            amountState = rememberTextFieldState(),
            onCalculateCostChange = {},
            costState = rememberTextFieldState(),
            pricePerLiterState = rememberTextFieldState(),
            onPaymentMethodChange = {},
            onFullFillUpChange = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun RefuelFormPricePerLiquidPreview() {
    GasodoTheme {
        RefuelForm(
            state = RefuelEventFormState(calculateCost = true, fullFillUp = false),
            amountState = rememberTextFieldState(),
            onCalculateCostChange = {},
            costState = rememberTextFieldState(),
            pricePerLiterState = rememberTextFieldState(),
            onPaymentMethodChange = {},
            onFullFillUpChange = {},
        )
    }
}

@Composable
fun InspectionForm(
    state: InspectionEventFormState,
    inspectableParts: List<InspectablePart>,
    onInspectedPartChange: (InspectablePart) -> Unit,
    onCreateNewInspectablePart: (InspectablePart) -> Unit,
    onStatusChange: (InspectionStatus) -> Unit
) {
    val searchTextFieldState = rememberTextFieldState()
    Column(
        modifier = Modifier
            .fillMaxWidth()
    ) {
        Text(
            stringResource(R.string.add_event_section_inspection_result),
            style = MaterialTheme.typography.titleMedium
        )
        Spacer(Modifier.height(12.dp))

        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
        ) {
            InspectionStatus.entries.forEachIndexed { index, status ->
                ToggleButton(
                    checked = status == state.status,
                    onCheckedChange = { onStatusChange(status) },
                    shapes =
                        when (index) {
                            0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                            InspectionStatus.entries.lastIndex ->
                                ButtonGroupDefaults.connectedTrailingButtonShapes()

                            else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                        },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = status.label(),
                        softWrap = false,
                        maxLines = 1,
                        overflow = TextOverflow.Visible,
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        Text(
            stringResource(R.string.add_event_section_inspected_areas),
            style = MaterialTheme.typography.titleMedium
        )

        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            state = searchTextFieldState,
            label = { Text(stringResource(R.string.common_search_or_enter_new_name)) },
            modifier = Modifier.fillMaxWidth()
        )

        if (searchTextFieldState.text.isNotEmpty())
            ListItem(
                leadingContent = { Icon(imageVector = add, contentDescription = null) },
                content = { Text(stringResource(R.string.common_create_new_item)) },
                onClick = {
                    onCreateNewInspectablePart(InspectablePart(partName = searchTextFieldState.text.toString()))
                    searchTextFieldState.clearText()
                }
            )

        val filteredParts = inspectableParts.filter {
            it.partName.contains(
                searchTextFieldState.text,
                true
            )
        }
        for (part in filteredParts) {
            ListItem(
                leadingContent = {
                    Checkbox(
                        checked = part in state.inspectedParts,
                        onCheckedChange = { onInspectedPartChange(part) })
                },
                content = { Text(part.partName) },
                onClick = { onInspectedPartChange(part) }
            )
        }
    }
}

@Composable
fun MaintenanceForm(
    state: MaintenanceEventFormState,
    costState: TextFieldState,
    serviceTypes: List<MaintenanceServiceType>,
    onServiceTypeChange: (MaintenanceServiceType) -> Unit,
    onCreateNewServiceType: (MaintenanceServiceType) -> Unit,
    onPaymentMethodChange: (PaymentMethod) -> Unit,
    errors: AddEventFormErrors = AddEventFormErrors(),
    units: Units = Units(),
) {
    val searchTextFieldState = rememberTextFieldState()
    Column(
        modifier = Modifier
            .fillMaxWidth()
    ) {
        OutlinedTextField(
            state = costState,
            label = { Text(stringResource(R.string.add_event_total_cost)) },
            lineLimits = TextFieldLineLimits.SingleLine,
            modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            trailingIcon = { Text(units.currencyLabel) },
            isError = errors.cost != null,
            supportingText = errors.cost?.let { error -> { Text(error.message()) } },
            inputTransformation = InputTransformation.byValue { current, proposed ->
                if ("""[^0-9,.]""".toRegex() in proposed) current else proposed
            }
        )
        Spacer(Modifier.height(12.dp))

        PaymentMethodDropdown(
            selectedValue = state.paymentMethod,
            onPaymentMethodChange = onPaymentMethodChange
        )

        Spacer(Modifier.height(12.dp))

        Text(
            stringResource(R.string.add_event_section_done_work),
            style = MaterialTheme.typography.titleMedium
        )
        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            state = searchTextFieldState,
            label = { Text(stringResource(R.string.common_search_or_enter_new_name)) },
            modifier = Modifier.fillMaxWidth()
        )

        if (searchTextFieldState.text.isNotEmpty())
            ListItem(
                leadingContent = { Icon(imageVector = add, contentDescription = null) },
                content = { Text(stringResource(R.string.common_create_new_item)) },
                onClick = {
                    onCreateNewServiceType(MaintenanceServiceType(serviceName = searchTextFieldState.text.toString()))
                    searchTextFieldState.clearText()
                }
            )

        val filteredTypes = serviceTypes.filter {
            it.serviceName.contains(
                searchTextFieldState.text,
                true
            )
        }
        for (type in filteredTypes) {
            ListItem(
                leadingContent = {
                    Checkbox(
                        checked = type in state.doneWork,
                        onCheckedChange = { onServiceTypeChange(type) })
                },
                content = { Text(type.serviceName) },
                onClick = { onServiceTypeChange(type) }
            )
        }
    }
}

@Composable
fun <T> RadioGroup(
    options: List<T>,
    selectedOption: T?,
    onSelectionChanged: (T) -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { option ->
            Row(
                horizontalArrangement = Arrangement.Start,
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(
                    selected = selectedOption == option,
                    onClick = { onSelectionChanged(option) }
                )
                if (option is SavedLocation) {
                    Text(option.name)
                } else {
                    Text(option.toString())
                }
            }
        }
    }
}


@Composable
fun LocationSelectDialog(
    locations: List<SavedLocation>,
    onLocationChange: (SavedLocation) -> Unit,
    onDismissDialog: () -> Unit,
    selectedLocation: MutableState<SavedLocation?>
) {
    val searchTextFieldState = rememberTextFieldState()
    Dialog(
        onDismissRequest = {
            onDismissDialog()
        }
    ) {
        Card(
            Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column {
                Text(
                    modifier = Modifier.padding(start = 24.dp, top = 24.dp, end = 24.dp),
                    text = stringResource(R.string.add_event_select_location_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(16.dp))
                HorizontalDivider()

                Column(
                    Modifier
                        .height(240.dp)
                        .padding(horizontal = 24.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {

                    OutlinedTextField(
                        label = { Text(stringResource(R.string.common_search_or_enter_new_name)) },
                        state = searchTextFieldState,
                    )

                    Row(
                        horizontalArrangement = Arrangement.Start,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedLocation.value == null,
                            onClick = { selectedLocation.value = null }
                        )
                        Text(stringResource(R.string.common_create_new))
                    }
                    locations.filter { location ->
                        location.name.contains(
                            searchTextFieldState.text.toString(),
                            ignoreCase = true
                        )
                    }.let { filteredLocations ->
                        if (filteredLocations.isEmpty())
                        // If user enters a new name, auto-select "Create new"
                            selectedLocation.value = null
                        RadioGroup<SavedLocation>(
                            options = filteredLocations,
                            selectedOption = selectedLocation.value,
                            onSelectionChanged = { option -> selectedLocation.value = option }
                        )
                    }


                }
                HorizontalDivider()

                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = { onDismissDialog() }
                    ) {
                        Text(stringResource(R.string.common_cancel))
                    }
                    TextButton(
                        onClick = {
                            selectedLocation.value?.let { onLocationChange(it) }
                            if (selectedLocation.value == null && searchTextFieldState.text.isNotEmpty()) {
                                onLocationChange(SavedLocation(name = searchTextFieldState.text.toString()))
                            }
                            onDismissDialog()
                        },
                        enabled = selectedLocation.value != null || searchTextFieldState.text.isNotEmpty()
                    ) {
                        Text(stringResource(R.string.common_select))
                    }
                }
            }
        }
    }
}


@Composable
private fun PaymentMethodDropdown(
    selectedValue: PaymentMethod?,
    onPaymentMethodChange: (PaymentMethod) -> Unit
) {
    var paymentExpanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = paymentExpanded,
        onExpandedChange = { paymentExpanded = !paymentExpanded }) {
        OutlinedTextField(
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
            value = selectedValue?.label() ?: "",
            onValueChange = {},
            label = { Text(stringResource(R.string.add_event_payment_method)) },
            readOnly = true,
            singleLine = true,
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = paymentExpanded) }
        )
        ExposedDropdownMenu(
            expanded = paymentExpanded,
            onDismissRequest = { paymentExpanded = false }
        ) {
            PaymentMethod.entries.forEach { method ->
                DropdownMenuItem(
                    text = { Text(method.label()) },
                    onClick = {
                        onPaymentMethodChange(method)
                        paymentExpanded = false
                    }
                )
            }
        }
    }
}