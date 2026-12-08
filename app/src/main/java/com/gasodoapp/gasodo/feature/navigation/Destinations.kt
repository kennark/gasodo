package com.gasodoapp.gasodo.feature.navigation

import androidx.annotation.StringRes
import com.gasodoapp.gasodo.R

enum class Destinations(
    val route: String,
    @param:StringRes val labelRes: Int,
) {
    MANAGE_MAINTENANCE_SERVICE_TYPES(
        "manage/maintenance-service-types",
        R.string.nav_manage_service_types
    ),
    MANAGE_INSPECTABLE_PARTS(
        "manage/inspectable-parts",
        R.string.nav_manage_inspectable_parts
    ),
    MANAGE_SAVED_LOCATIONS(
        "manage/saved-locations",
        R.string.nav_manage_saved_locations
    ),
    MANAGE_ACTIVE_CAR(
        "manage/active-car",
        R.string.nav_manage_active_car
    ),
    SETTINGS(
        "settings",
        R.string.nav_settings
    ),
    ABOUT(
        "about",
        R.string.nav_about
    );

    companion object {
        /**
         * Resolves a navigation route back to its [Destinations] entry.
         *
         * Returns `null` for routes that don't belong to this enum (for example dialog
         * routes or a not-yet-initialized back stack).
         */
        fun getFromRoute(route: String?): Destinations? =
            entries.firstOrNull { it.route == route }
    }
}
