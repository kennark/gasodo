package com.gasodoapp.gasodo.ui.components.car

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gasodoapp.gasodo.R
import com.gasodoapp.gasodo.core.database.entity.Car
import com.gasodoapp.gasodo.ui.components.MediumLabelText
import com.gasodoapp.gasodo.ui.icons.add
import com.gasodoapp.gasodo.ui.icons.check_circle
import com.gasodoapp.gasodo.ui.theme.GasodoTheme

/**
 * Card that walks the user towards creating the car the app logs events for.
 *
 * Without a car no event can be added, so the card explains that before offering the way out. Once
 * a car exists it turns into its summary.
 *
 * Used by the onboarding flow and reusable from any empty state that needs the same prompt.
 *
 * @param car the car that already exists, or `null` while there is none.
 */
@Composable
fun CarSetupCard(
    car: Car?,
    onAddCarClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.car_setup_title),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
            )

            if (car == null) {
                Text(
                    text = stringResource(R.string.car_setup_explanation),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(
                    onClick = onAddCarClick,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = add,
                        contentDescription = null,
                        modifier = Modifier.size(ButtonDefaults.IconSize)
                    )
                    Spacer(modifier = Modifier.size(ButtonDefaults.IconSpacing))
                    Text(stringResource(R.string.car_setup_add))
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = check_circle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(32.dp)
                    )
                    Column {
                        Text(
                            text = car.name,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        car.makeAndModel()?.let { details -> MediumLabelText(details) }
                    }
                }
                Text(
                    text = stringResource(R.string.car_setup_add_extra),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/**
 * Make and model joined into a single line, or `null` when neither was filled in.
 */
private fun Car.makeAndModel(): String? =
    listOfNotNull(make, model).joinToString(" ").ifBlank { null }

@Preview(showBackground = true)
@Composable
private fun CarSetupCardEmptyPreview() {
    GasodoTheme(darkTheme = false) {
        CarSetupCard(car = null, onAddCarClick = {})
    }
}

@Preview(showBackground = true)
@Composable
private fun CarSetupCardFilledPreview() {
    GasodoTheme(darkTheme = false) {
        CarSetupCard(
            car = Car(name = "Family Wagon", make = "Volvo", model = "V70"),
            onAddCarClick = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun CarSetupCardFilledDarkPreview() {
    GasodoTheme(darkTheme = true) {
        CarSetupCard(
            car = Car(name = "Commuter"),
            onAddCarClick = {}
        )
    }
}
