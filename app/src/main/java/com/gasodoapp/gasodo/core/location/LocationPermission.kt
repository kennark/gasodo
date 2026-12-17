package com.gasodoapp.gasodo.core.location

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat

/**
 * Both permissions are requested together so the user can answer with the approximate position on Android 12+, where
 * requesting the precise one alone would hide that choice.
 */
private val LOCATION_PERMISSIONS = arrayOf(
    Manifest.permission.ACCESS_FINE_LOCATION,
    Manifest.permission.ACCESS_COARSE_LOCATION,
)

/**
 * Builds the click action behind the "Set current location" button.
 *
 * The returned lambda asks for the location permission when it is still missing and only then calls [onGranted], so the
 * caller can request a position without checking permissions itself. [onDenied] is called when the user refuses.
 */
@Composable
fun rememberCurrentLocationRequester(
    onGranted: () -> Unit,
    onDenied: () -> Unit,
): () -> Unit {
    val context = LocalContext.current
    // The screen may recompose with fresh callbacks, so the remembered lambda reads them through the state instead of
    // capturing the instances it was built with.
    val grantedCallbacks = rememberUpdatedState(onGranted)
    val deniedCallbacks = rememberUpdatedState(onDenied)

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) grantedCallbacks.value() else deniedCallbacks.value()
    }

    return remember(context, launcher) {
        {
            if (context.hasLocationPermission()) {
                grantedCallbacks.value()
            } else {
                launcher.launch(LOCATION_PERMISSIONS)
            }
        }
    }
}

/**
 * Whether either location permission is already granted. Precision is not the app's business: a coarse position is
 * enough to remember where a station is.
 */
private fun Context.hasLocationPermission(): Boolean =
    ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
