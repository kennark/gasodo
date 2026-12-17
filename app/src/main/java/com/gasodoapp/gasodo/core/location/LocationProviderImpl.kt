package com.gasodoapp.gasodo.core.location

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.SystemClock
import androidx.annotation.RequiresPermission
import androidx.core.content.ContextCompat
import androidx.core.location.LocationListenerCompat
import androidx.core.location.LocationManagerCompat
import androidx.core.location.LocationRequestCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/**
 * [LocationProvider] backed by the platform [LocationManager].
 *
 * The framework provider is used instead of the Play Services fused provider so the app needs no additional
 * dependency and keeps working on devices without Google Play services. Only a single fix is needed per saved
 * location, so the extra battery smartness of the fused provider buys nothing here.
 */
@Singleton
class LocationProviderImpl @Inject constructor(
    @ApplicationContext private val context: Context,
) : LocationProvider {

    @RequiresPermission(anyOf = [Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION])
    override suspend fun getCurrentLocation(): CurrentLocationResult =
        withContext(Dispatchers.Default) {
            val manager = context.getSystemService(LocationManager::class.java)
                ?: return@withContext CurrentLocationResult.Unavailable

            if (!LocationManagerCompat.isLocationEnabled(manager)) {
                return@withContext CurrentLocationResult.ServicesDisabled
            }

            val hasFine = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) ==
                    PackageManager.PERMISSION_GRANTED

            val providers = usableProviders(manager, hasFine)
            if (providers.isEmpty()) {
                return@withContext CurrentLocationResult.Unavailable
            }

            val location = manager.awaitBestLocation(providers, hasFine)
                ?: manager.recentLastKnownLocation(providers)

            location?.let { CurrentLocationResult.Success(Coordinates(it.latitude, it.longitude)) }
                ?: CurrentLocationResult.Unavailable
        }

    private fun usableProviders(manager: LocationManager, hasFine: Boolean): List<String> =
        buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(LocationManager.FUSED_PROVIDER)
            }
            // Before API 31 the GPS provider throws a SecurityException with only the coarse permission.
            if (hasFine || Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(LocationManager.GPS_PROVIDER)
            }
            add(LocationManager.NETWORK_PROVIDER)
        }.filter { provider ->
            LocationManagerCompat.hasProvider(manager, provider) &&
                    manager.isProviderEnabled(provider)
        }

    /**
     * Listens to all [providers] until a good enough fix arrives or [LOCATION_TIMEOUT] elapses, and returns the most
     * accurate fix seen. Without the fine permission accuracy can't improve much, so the first fix is taken.
     */
    @RequiresPermission(anyOf = [Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION])
    private suspend fun LocationManager.awaitBestLocation(
        providers: List<String>,
        hasFine: Boolean
    ): Location? {
        var best: Location? = null

        withTimeoutOrNull(LOCATION_TIMEOUT) {
            providers.map { locationUpdates(it) }
                .merge()
                .firstOrNull { location ->
                    val current = best
                    if (current == null || location.accuracyOrWorst <= current.accuracyOrWorst) best =
                        location
                    !hasFine || location.accuracyOrWorst <= GOOD_ACCURACY_METERS
                }
        }

        return best
    }

    /** Updates from one provider. The request is removed as soon as collection stops. */
    @RequiresPermission(anyOf = [Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION])
    private fun LocationManager.locationUpdates(provider: String): Flow<Location> = callbackFlow {
        val manager = this@locationUpdates
        val listener = LocationListenerCompat { location -> trySend(location) }
        val request = LocationRequestCompat.Builder(UPDATE_INTERVAL_MILLIS)
            .setQuality(LocationRequestCompat.QUALITY_HIGH_ACCURACY)
            .build()

        LocationManagerCompat.requestLocationUpdates(
            manager,
            provider,
            request,
            ContextCompat.getMainExecutor(context),
            listener,
        )

        awaitClose { LocationManagerCompat.removeUpdates(manager, listener) }
    }.catch {
        // One failing provider must not take down the others.
    }

    @RequiresPermission(anyOf = [Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION])
    private fun LocationManager.recentLastKnownLocation(providers: List<String>): Location? =
        providers
            .mapNotNull { runCatching { getLastKnownLocation(it) }.getOrNull() }
            .filter {
                SystemClock.elapsedRealtimeNanos() - it.elapsedRealtimeNanos <=
                        MAX_LAST_KNOWN_AGE.inWholeNanoseconds
            }
            .minByOrNull { it.accuracyOrWorst }

    private val Location.accuracyOrWorst: Float
        get() = if (hasAccuracy()) accuracy else Float.MAX_VALUE


    private companion object {
        const val UPDATE_INTERVAL_MILLIS = 1_000L
        const val GOOD_ACCURACY_METERS = 50f
        val LOCATION_TIMEOUT = 20.seconds
        val MAX_LAST_KNOWN_AGE = 1.minutes
    }
}
