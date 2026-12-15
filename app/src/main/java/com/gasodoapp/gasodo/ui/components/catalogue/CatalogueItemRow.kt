package com.gasodoapp.gasodo.ui.components.catalogue

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gasodoapp.gasodo.R
import com.gasodoapp.gasodo.ui.components.MediumLabelText
import com.gasodoapp.gasodo.ui.icons.delete
import com.gasodoapp.gasodo.ui.icons.edit

/**
 * Card row shared by the catalogue management screens
 *
 * @param onEditClick when supplied, the row ends with an edit button.
 * @param onDeleteClick when supplied, the row ends with a destructive delete button.
 * @param selected whether this row is the current choice of the list. Only meaningful together
 * with [onItemClick].
 * @param onItemClick when supplied the card becomes selectable and shows a leading radio button,
 * turning the list into a radio group. The catalogue screens that only edit and delete pass
 * `null` and keep the plain card.
 */
@Composable
fun CatalogueItemRow(
    title: String,
    notes: String?,
    onEditClick: (() -> Unit)? = null,
    onDeleteClick: (() -> Unit)? = null,
    selected: Boolean = false,
    onItemClick: (() -> Unit)? = null,
) {
    val selectableModifier = if (onItemClick == null) {
        Modifier
    } else {
        Modifier.selectable(
            selected = selected,
            role = Role.RadioButton,
            onClick = onItemClick,
        )
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .then(selectableModifier),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // The row itself handles the click, so the button must not add a second one.
            if (onItemClick != null) {
                RadioButton(selected = selected, onClick = null)
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )

                if (!notes.isNullOrBlank()) {
                    MediumLabelText(notes)
                }
            }

            // Omitted entirely for pickers without edit/delete actions
            if (onEditClick != null || onDeleteClick != null) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onEditClick != null) {
                        FilledTonalIconButton(onClick = onEditClick) {
                            Icon(
                                imageVector = edit,
                                contentDescription = stringResource(R.string.cd_edit_item, title)
                            )
                        }
                    }
                    if (onDeleteClick != null) {
                        FilledTonalIconButton(
                            onClick = onDeleteClick,
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer
                            )
                        ) {
                            Icon(
                                imageVector = delete,
                                contentDescription = stringResource(R.string.cd_delete_item, title)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview
@Composable
private fun CatalogueItemRowPreview() {
    CatalogueItemRow(
        title = "Oil Change",
        notes = "Every 10k km",
        onEditClick = {},
        onDeleteClick = {}
    )
}

@Preview
@Composable
private fun CatalogueItemRowPickerPreview() {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        CatalogueItemRow(
            title = "Family Wagon",
            notes = "Volvo V70 · Diesel",
            onItemClick = {}
        )
        CatalogueItemRow(
            title = "Commuter",
            notes = "Toyota Corolla",
            onItemClick = {}
        )
    }
}

@Preview
@Composable
private fun CatalogueItemRowSelectablePreview() {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        CatalogueItemRow(
            title = "Family Wagon",
            notes = "Volvo V70 · Diesel",
            onEditClick = {},
            onDeleteClick = {},
            selected = true,
            onItemClick = {}
        )
        CatalogueItemRow(
            title = "Commuter",
            notes = "Toyota Corolla",
            onEditClick = {},
            onDeleteClick = {},
            onItemClick = {}
        )
    }
}
