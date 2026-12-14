package com.katarem.yourvitality.domain.activity

/**
 * The saved settings plus what the phone allows. Steps are only counted, and the calorie target only uses measured
 * activity, while tracking [isActive]: the user turned it on, the phone has a step counter and the permission is given.
 */
data class StepTrackingStatus(
    val settings: StepTrackingSettings,
    val sensorAvailable: Boolean,
    val permissionGranted: Boolean,
) {
    val isActive: Boolean
        get() = settings.enabled && sensorAvailable && permissionGranted
}
