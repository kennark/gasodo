package com.gasodoapp.gasodo.core.settings

import com.gasodoapp.gasodo.core.enums.DefaultTimePeriod
import com.gasodoapp.gasodo.core.enums.ThemeMode
import java.util.UUID

/**
 * Immutable snapshot of the general user configurable preferences.
 *
 * Grouping the values in a single data class keeps [SettingsRepository] stable when new settings
 * are introduced later on. Unit preferences live in their own [Units] class.
 */
data class AppSettings(

    // region theme
    /**
     * Colour scheme to render the app with.
     */
    val themeMode: ThemeMode = ThemeMode.DEFAULT,

    /**
     * Whether to derive the colour scheme from the wallpaper through Material You, instead of using
     * the app's own palette.
     *
     * Defaults to `true`. Ignored below Android 12, where the platform cannot provide
     * wallpaper colours.
     */
    val useDynamicTheme: Boolean = true,

    // endregion

    // region overview

    val overviewDefaultTimePeriod: DefaultTimePeriod = DefaultTimePeriod.DEFAULT,

    // endregion

    // region cars
    /**
     * Whether the app stores the events of more than one car on the device.
     *
     * Defaults to `false`: unless the user opts in, the app behaves exactly as it did before cars
     * existed, so nothing already stored has to be assigned to a car.
     */
    val multiCarMode: Boolean = false,

    /**
     * Id of the [com.gasodoapp.gasodo.core.database.entity.Car] the app currently shows events for.
     *
     * Defaults to `null`, which covers both "the user has not picked a car yet" and "no car has
     * been created yet". Single car mode relies on that: the selection can stay empty while the
     * user keeps logging events.
     */
    val selectedCarId: UUID? = null,

    // endregion

)

/**
 * Id used to scope event reads and writes.
 *
 * The selected car in multi car mode, `null` (no filter) otherwise, so single car mode keeps
 * reading every stored event.
 */
val AppSettings.eventCarId: UUID?
    get() = if (multiCarMode) selectedCarId else null
