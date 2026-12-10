package com.gasodoapp.gasodo.feature.mainscreen.refuel

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.Wallpapers
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import com.gasodoapp.gasodo.R
import com.gasodoapp.gasodo.core.database.BaseColumns
import com.gasodoapp.gasodo.core.database.entity.RefuelEvent
import com.gasodoapp.gasodo.core.database.entity.SavedLocation
import com.gasodoapp.gasodo.core.enums.PaymentMethod
import com.gasodoapp.gasodo.core.settings.Units
import com.gasodoapp.gasodo.core.utils.ConsumptionInterval
import com.gasodoapp.gasodo.core.utils.toDisplayString
import com.gasodoapp.gasodo.feature.mainscreen.navigation.AppOverflowMenu
import com.gasodoapp.gasodo.feature.navigation.Destinations
import com.gasodoapp.gasodo.ui.components.DeleteDialog
import com.gasodoapp.gasodo.ui.components.ExtraDataText
import com.gasodoapp.gasodo.ui.components.LoadingPlaceholder
import com.gasodoapp.gasodo.ui.components.MediumLabelText
import com.gasodoapp.gasodo.ui.components.NoDataCard
import com.gasodoapp.gasodo.ui.components.OverflowMenuItem
import com.gasodoapp.gasodo.ui.components.TopBarScaffold
import com.gasodoapp.gasodo.ui.icons.check_box
import com.gasodoapp.gasodo.ui.icons.check_box_outline_blank
import com.gasodoapp.gasodo.ui.icons.close
import com.gasodoapp.gasodo.ui.icons.delete
import com.gasodoapp.gasodo.ui.icons.edit
import com.gasodoapp.gasodo.ui.icons.expand_circle_down
import java.math.BigDecimal
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.UUID

@Composable
fun RefuelScreen(
    onNavigateToManageDestination: (Destinations) -> Unit,
    viewModel: RefuelScreenViewModel = hiltViewModel<RefuelScreenViewModel>(),
    onNavigateToEdit: (id: UUID) -> Unit
) {
    val pagedItems = viewModel.pagedItems.collectAsLazyPagingItems()
    val units by viewModel.units.collectAsStateWithLifecycle()
    val selection by viewModel.selection.collectAsStateWithLifecycle()
    val expandedIds by viewModel.expandedIds.collectAsStateWithLifecycle()
    val fuelConsumptions by viewModel.fuelConsumptions.collectAsStateWithLifecycle()

    var showDeleteDialog by remember { mutableStateOf(false) }

    // Back leaves selection mode instead of the screen, matching the clear button.
    BackHandler(enabled = selection.active) { viewModel.onClearSelection() }

    // Leaving the screen always drops the selection and closes every card, so coming back starts
    // from a clean, fully collapsed list.
    DisposableEffect(Unit) {
        onDispose {
            viewModel.onClearSelection()
            viewModel.onCollapseAll()
        }
    }

    TopBarScaffold(
        title = if (selection.active) {
            pluralStringResource(
                R.plurals.common_selection_count,
                selection.count,
                selection.count
            )
        } else {
            stringResource(R.string.refuel_title)
        },
        navigationIcon = if (selection.active) {
            {
                IconButton(onClick = viewModel::onClearSelection) {
                    Icon(
                        imageVector = close,
                        contentDescription = stringResource(R.string.cd_clear_selection)
                    )
                }
            }
        } else {
            null
        },
        actions = {
            if (selection.active) {
                FilledIconButton(
                    onClick = { showDeleteDialog = true },
                    enabled = selection.count > 0,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Icon(
                        imageVector = delete,
                        contentDescription = stringResource(R.string.cd_delete_selected)
                    )
                }
            } else {
                AppOverflowMenu(
                    onNavigateToManageDestination = onNavigateToManageDestination,
                    extraItems = listOf(
                        OverflowMenuItem(
                            label = stringResource(R.string.common_select_event),
                            onClick = viewModel::onSelectClick
                        )
                    )
                )
            }
        }
    ) { paddingValues ->
        MainContent(
            Modifier.padding(paddingValues),
            pagedItems,
            viewModel::onDeleteEvent,
            onNavigateToEdit,
            getSavedLocation = viewModel::getSavedLocation,
            units = units,
            selection = selection,
            onEventTap = viewModel::onEventTap,
            onEventLongPress = viewModel::onEventLongPress,
            expandedIds = expandedIds,
            onToggleExpanded = viewModel::onToggleExpanded,
            fuelConsumptions = fuelConsumptions
        )
    }

    if (showDeleteDialog) {
        DeleteDialog(
            onDismissRequest = { showDeleteDialog = false },
            onConfirmRequest = { viewModel.onDeleteSelected() },
            title = pluralStringResource(
                R.plurals.common_delete_selected_title,
                selection.count,
                selection.count
            )
        )
    }
}

@Composable
private fun MainContent(
    modifier: Modifier = Modifier,
    pagedItems: LazyPagingItems<RefuelEvent>,
    onDeleteEvent: (RefuelEvent) -> Unit,
    onNavigateToEdit: (id: UUID) -> Unit,
    getSavedLocation: suspend (id: UUID) -> SavedLocation?,
    units: Units = Units(),
    selection: RefuelSelection = RefuelSelection(),
    onEventTap: (UUID) -> Unit = {},
    onEventLongPress: (UUID) -> Unit = {},
    expandedIds: Set<UUID> = emptySet(),
    onToggleExpanded: (UUID) -> Unit = {},
    fuelConsumptions: Map<UUID, ConsumptionInterval> = emptyMap(),
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        items(
            pagedItems.itemCount,
            key = pagedItems.itemKey { it.id }
        ) { index ->
            val refuel = pagedItems[index]
            if (refuel != null) {
                RefuelEventRow(
                    refuelEvent = refuel,
                    onDeleteEvent = onDeleteEvent,
                    onNavigateToEdit = onNavigateToEdit,
                    getSavedLocation = getSavedLocation,
                    units = units,
                    isSelected = refuel.id in selection.ids,
                    selectionMode = selection.active,
                    onClick = { onEventTap(refuel.id) },
                    onLongClick = { onEventLongPress(refuel.id) },
                    isExpanded = refuel.id in expandedIds,
                    onToggleExpand = { onToggleExpanded(refuel.id) },
                    consumption = fuelConsumptions[refuel.id]
                )
            } else {
                // Show placeholder for empty slots while paging
                LoadingPlaceholder()
            }
        }
        item {
            NoDataCard(
                title = stringResource(R.string.refuel_list_end_title),
                subtitle = stringResource(R.string.refuel_list_end_subtitle)
            )
        }
    }
}

/**
 * Displays a single refuel event row/card.
 */
@Composable
fun RefuelEventRow(
    refuelEvent: RefuelEvent,
    modifier: Modifier = Modifier,
    onDeleteEvent: (RefuelEvent) -> Unit,
    onNavigateToEdit: (id: UUID) -> Unit,
    getSavedLocation: suspend (id: UUID) -> SavedLocation?,
    units: Units = Units(),
    isSelected: Boolean = false,
    selectionMode: Boolean = false,
    onClick: () -> Unit = {},
    onLongClick: () -> Unit = {},
    isExpanded: Boolean = false,
    onToggleExpand: () -> Unit = {},
    consumption: ConsumptionInterval? = null,
) {
    val hapticFeedback = LocalHapticFeedback.current

    Card(
        modifier = modifier
            .fillMaxWidth()
            .semantics { selected = isSelected }
            .combinedClickable(
                onClick = {
                    // In selection mode a tap toggles the selection; outside of it the whole
                    // card mimics the expand button.
                    if (selectionMode) onClick() else onToggleExpand()
                },
                onLongClick = {
                    hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongClick()
                }
            ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(12.dp),
        colors = if (isSelected) {
            CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.tertiaryContainer
            )
        } else {
            CardDefaults.cardColors()
        }
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .animateContentSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(Modifier.weight(1f)) {
                    MediumLabelText(stringResource(R.string.common_date))
                    val dateString =
                        refuelEvent.base.date
                            ?.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))
                            .orEmpty()
                    Text(
                        text = dateString,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    if (refuelEvent.base.mileage != null) {
                        Text(
                            text = stringResource(
                                R.string.common_value_with_unit,
                                refuelEvent.base.mileage.toDisplayString(),
                                units.distanceLabel
                            ),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
                Column(Modifier.weight(0.7f)) {
                    MediumLabelText(stringResource(R.string.common_amount))
                    val amount = refuelEvent.amountLiters ?: BigDecimal.ZERO
                    Text(
                        text = stringResource(
                            R.string.common_value_with_unit,
                            amount.toDisplayString(2),
                            units.liquidLabel
                        ),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Column(Modifier.weight(0.5f)) {
                    MediumLabelText(stringResource(R.string.common_cost))

                    val total = refuelEvent.totalCost ?: BigDecimal.ZERO
                    Text(
                        text = stringResource(
                            R.string.common_value_with_unit,
                            total.toDisplayString(2),
                            units.currencyLabel
                        ),
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.primary
                    )

                    val price = refuelEvent.pricePerLiter ?: BigDecimal.ZERO
                    Text(
                        text = stringResource(
                            R.string.common_value_with_unit,
                            price.toDisplayString(3),
                            units.pricePerLiquidLabel
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Full Fill-Up with icon together at the back (right)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = stringResource(R.string.common_full_fill_up),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (refuelEvent.fullFillUp) {
                        Icon(
                            imageVector = check_box,
                            contentDescription = stringResource(R.string.cd_full_fill_up_yes)
                        )
                    } else {
                        Icon(
                            imageVector = check_box_outline_blank,
                            contentDescription = stringResource(R.string.cd_full_fill_up_no)
                        )
                    }
                }
                val rotation by animateFloatAsState(
                    targetValue = if (isExpanded) 180f else 0f,
                    animationSpec = tween(durationMillis = 250)
                )
                // Expand button for showing additional fuel consumption info
                FilledTonalIconButton(
                    onClick = onToggleExpand,
                    modifier = Modifier.rotate(rotation)
                ) {
                    Icon(
                        imageVector = expand_circle_down,
                        contentDescription = stringResource(
                            if (isExpanded) R.string.cd_collapse_details
                            else R.string.cd_expand_details
                        )
                    )
                }
            }

            if (isExpanded) {
                // Only the extra data that is actually set is rendered, so an event without a
                // payment method, location or notes shows just the action buttons.
                val hasPayment = refuelEvent.paymentMethod != null
                val hasLocation = refuelEvent.base.savedLocationId != null
                val hasNotes = refuelEvent.base.notes.isNotBlank()
                val hasExtraData = hasPayment || hasLocation || hasNotes

                // Resolved here rather than per row so the query only runs for open cards. The
                // visibility above is keyed off the id, so the layout does not shift once the
                // name arrives.
                var location: SavedLocation? by remember(refuelEvent.base.savedLocationId) {
                    mutableStateOf(null)
                }
                LaunchedEffect(refuelEvent.base.savedLocationId) {
                    location = refuelEvent.base.savedLocationId?.let {
                        getSavedLocation(it)
                    }
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Above the extra details and independent of them: the figure is the reason the
                    // card is opened, and it needs no payment method, location or notes to exist.
                    consumption?.let { FuelConsumptionDetails(it, units) }

                    if (hasExtraData) {
                        Text(
                            text = stringResource(R.string.common_extra_details),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )

                        if (hasPayment) {
                            Column(
                                Modifier.fillMaxWidth()
                            ) {
                                MediumLabelText(stringResource(R.string.common_payment))
                                ExtraDataText(refuelEvent.paymentMethod.label())
                            }
                        }

                        if (hasLocation) {
                            Column(
                                Modifier.fillMaxWidth()
                            ) {
                                MediumLabelText(stringResource(R.string.common_location))
                                location?.let { ExtraDataText(it.name) }
                            }
                        }

                        if (hasNotes) {
                            Column(
                                Modifier.fillMaxWidth()
                            ) {
                                MediumLabelText(stringResource(R.string.common_notes))
                                ExtraDataText(refuelEvent.base.notes)
                            }
                        }
                    }

                    var showDeleteDialog by remember { mutableStateOf(false) }

                    // Action buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        if (!selectionMode) {
                            FilledIconButton(
                                onClick = {
                                    showDeleteDialog = true
                                },
                                colors = IconButtonDefaults.filledIconButtonColors(containerColor = MaterialTheme.colorScheme.error)
                            ) {
                                Icon(
                                    imageVector = delete,
                                    contentDescription = stringResource(R.string.cd_delete_event)
                                )
                            }
                        }
                        FilledIconButton(onClick = {
                            onNavigateToEdit(refuelEvent.id)
                        }) {
                            Icon(
                                imageVector = edit,
                                contentDescription = stringResource(R.string.cd_edit_event)
                            )
                        }
                    }

                    if (showDeleteDialog)
                        DeleteDialog(
                            {
                                showDeleteDialog = false
                            },
                            onConfirmRequest = {
                                onDeleteEvent(refuelEvent)
                            })
                }
            }
        }
    }
}

/**
 * Fuel consumption measured between this event and the full fill-up below it in the list.
 *
 * Rendered above the extra details, because the figure is what the card is opened for. Only full
 * fill-ups that close a measurable interval reach here: the row is handed `null` for a partial
 * fill-up and for the oldest full fill-up, and the block is then omitted entirely rather than shown
 * with an inaccurate number.
 */
@Composable
private fun FuelConsumptionDetails(
    consumption: ConsumptionInterval,
    units: Units,
) {
    Column(Modifier.fillMaxWidth()) {
        MediumLabelText(stringResource(R.string.refuel_fuel_consumption))
        Text(
            text = stringResource(
                R.string.common_value_with_unit,
                consumption.value.toDisplayString(2),
                units.consumptionLabel
            ),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        // The span the figure was measured over, so the number explains itself.
        Text(
            text = stringResource(
                R.string.refuel_consumption_span,
                stringResource(
                    R.string.common_value_with_unit,
                    consumption.distance.toDisplayString(),
                    units.distanceLabel
                ),
                stringResource(
                    R.string.common_value_with_unit,
                    consumption.volume.toDisplayString(2),
                    units.liquidLabel
                )
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Preview(wallpaper = Wallpapers.NONE)
@Composable
fun RefuelCardPreview() {
    RefuelEventRow(
        refuelEvent = RefuelEvent(
            base = BaseColumns(
                date = LocalDate.of(2024, 1, 15),
                mileage = 123543,
            ),
            amountLiters = BigDecimal.TEN,
            pricePerLiter = BigDecimal("1.599"),
            totalCost = BigDecimal("12.22"),
            paymentMethod = PaymentMethod.CARD,
            fullFillUp = true
        ),
        onDeleteEvent = {},
        onNavigateToEdit = {},
        getSavedLocation = { return@RefuelEventRow SavedLocation(name = "name") }
    )
}

/**
 * Shows the card with its extra details and its measured consumption revealed, so the expanded
 * layout can be inspected.
 */
@Preview(wallpaper = Wallpapers.NONE)
@Composable
fun RefuelCardExpandedPreview() {
    RefuelEventRow(
        refuelEvent = RefuelEvent(
            base = BaseColumns(
                date = LocalDate.of(2024, 1, 15),
                mileage = 123543,
                savedLocationId = UUID.randomUUID(),
                notes = "Filled up before the long drive."
            ),
            amountLiters = BigDecimal.TEN,
            pricePerLiter = BigDecimal("1.599"),
            totalCost = BigDecimal("12.22"),
            paymentMethod = PaymentMethod.CARD,
            fullFillUp = true
        ),
        onDeleteEvent = {},
        onNavigateToEdit = {},
        getSavedLocation = { return@RefuelEventRow SavedLocation(name = "name") },
        isExpanded = true,
        consumption = ConsumptionInterval(
            distance = 412,
            volume = BigDecimal("31.20"),
            value = BigDecimal("7.57")
        )
    )
}

/**
 * Shows the expanded card of a partial fill-up: the consumption block is absent, because the tank
 * is not full at either end of the span and the figure would be inaccurate.
 */
@Preview(wallpaper = Wallpapers.NONE)
@Composable
fun RefuelCardExpandedPartialFillUpPreview() {
    RefuelEventRow(
        refuelEvent = RefuelEvent(
            base = BaseColumns(
                date = LocalDate.of(2024, 1, 15),
                mileage = 123543,
            ),
            amountLiters = BigDecimal("20.00"),
            pricePerLiter = BigDecimal("1.599"),
            totalCost = BigDecimal("31.98"),
            paymentMethod = PaymentMethod.CARD,
            fullFillUp = false
        ),
        onDeleteEvent = {},
        onNavigateToEdit = {},
        getSavedLocation = { return@RefuelEventRow SavedLocation(name = "name") },
        isExpanded = true,
        consumption = null
    )
}

/**
 * Shows the expanded card when no payment method, location or notes are set: the extra details
 * block disappears and only the action buttons remain.
 */
@Preview(wallpaper = Wallpapers.NONE)
@Composable
fun RefuelCardExpandedNoExtraDataPreview() {
    RefuelEventRow(
        refuelEvent = RefuelEvent(
            base = BaseColumns(
                date = LocalDate.of(2024, 1, 15),
                mileage = 123543,
            ),
            amountLiters = BigDecimal.TEN,
            pricePerLiter = BigDecimal("1.599"),
            totalCost = BigDecimal("12.22"),
            paymentMethod = null,
            fullFillUp = true
        ),
        onDeleteEvent = {},
        onNavigateToEdit = {},
        getSavedLocation = { return@RefuelEventRow SavedLocation(name = "name") },
        isExpanded = true
    )
}