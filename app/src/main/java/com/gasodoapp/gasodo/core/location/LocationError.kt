package com.gasodoapp.gasodo.core.location

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.gasodoapp.gasodo.R

/**
 * Reason why the current position could not be read for a saved location.
 */
enum class LocationError {

    /** The user did not grant the location permission. */
    PERMISSION_DENIED,

    /** Location services are switched off for the whole device. */
    SERVICES_DISABLED,

    /** Location services are on, but no provider delivered a fix. */
    UNAVAILABLE,
}

/**
 * User facing message for a [LocationError].
 */
@Composable
fun LocationError.message(): String = when (this) {
    LocationError.PERMISSION_DENIED -> stringResource(R.string.error_location_permission_denied)
    LocationError.SERVICES_DISABLED -> stringResource(R.string.error_location_services_disabled)
    LocationError.UNAVAILABLE -> stringResource(R.string.error_location_unavailable)
}
