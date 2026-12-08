package com.gasodoapp.gasodo.feature.mainscreen.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.material3.FloatingActionButtonMenu
import androidx.compose.material3.FloatingActionButtonMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleFloatingActionButton
import androidx.compose.material3.ToggleFloatingActionButtonDefaults.animateIcon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.navigation.NavHostController
import com.gasodoapp.gasodo.core.enums.EventType
import com.gasodoapp.gasodo.ui.icons.add
import com.gasodoapp.gasodo.ui.icons.build
import com.gasodoapp.gasodo.ui.icons.close
import com.gasodoapp.gasodo.ui.icons.content_paste_search
import com.gasodoapp.gasodo.ui.icons.local_gas_station


@Composable
internal fun FAB(
    navController: NavHostController,
    fabMenuExpanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
) {
    BackHandler(fabMenuExpanded) { onExpandedChange(false) }

    FloatingActionButtonMenu(
        expanded = fabMenuExpanded,
        button = {
            ToggleFloatingActionButton(
                checked = fabMenuExpanded,
                onCheckedChange = onExpandedChange,
            ) {
                val imageVector by remember {
                    derivedStateOf {
                        if (checkedProgress > 0.5f) close else add
                    }
                }
                Icon(
                    painter = rememberVectorPainter(imageVector),
                    contentDescription = null,
                    modifier = Modifier.animateIcon({ checkedProgress }),
                )
            }
        }
    ) {
        FloatingActionButtonMenuItem(
            onClick = {
                onExpandedChange(false)
                navController.navigate(addEventRoute(EventType.REFUEL))
            },
            icon = { Icon(local_gas_station, null) },
            text = { Text(EventType.REFUEL.label()) }
        )
        FloatingActionButtonMenuItem(
            onClick = {
                onExpandedChange(false)
                navController.navigate(addEventRoute(EventType.MAINTENANCE))
            },
            icon = { Icon(build, null) },
            text = { Text(EventType.MAINTENANCE.label()) }
        )
        FloatingActionButtonMenuItem(
            onClick = {
                onExpandedChange(false)
                navController.navigate(addEventRoute(EventType.INSPECTION))
            },
            icon = { Icon(content_paste_search, null) },
            text = { Text(EventType.INSPECTION.label()) }
        )
    }
}
