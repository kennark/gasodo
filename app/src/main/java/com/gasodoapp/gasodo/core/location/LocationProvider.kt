package com.gasodoapp.gasodo.core.location

/**
 * A single geographic position, in decimal degrees.
 */
data class Coordinates(
    val latitude: Double,
    val longitude: Double,
)

/**
 * Outcome of a one shot request for the current position.
 */
sealed interface CurrentLocationResult {

    /**
     * A fix was obtained.
     */
    data class Success(val coordinates: Coordinates) : CurrentLocationResult

    /**
     * Location services are switched off for the whole device, so no provider could deliver a fix.
     */
    data object ServicesDisabled : CurrentLocationResult

    /**
     * Location services are on but no provider delivered a fix in time, or the caller is not allowed to ask.
     */
    data object Unavailable : CurrentLocationResult
}

/**
 * Source of the device position.
 *
 * Kept behind an interface so the ViewModels stay testable and free of the Android location framework.
 */
interface LocationProvider {

    /**
     * Asks for a single current fix.
     *
     * Never throws: a failure is reported through [CurrentLocationResult] so callers only have to map it to a
     * user facing message.
     */
    suspend fun getCurrentLocation(): CurrentLocationResult
}
