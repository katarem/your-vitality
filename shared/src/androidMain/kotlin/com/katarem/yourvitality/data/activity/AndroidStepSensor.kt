package com.katarem.yourvitality.data.activity

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.provider.Settings
import com.katarem.yourvitality.domain.activity.StepCounterReading
import com.katarem.yourvitality.domain.activity.StepSensor
import com.katarem.yourvitality.platform.ActivityRecognitionPermission
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate

/**
 * The hardware step counter (`TYPE_STEP_COUNTER`): a low-power sensor that keeps counting while the app is closed
 * and reports the steps since boot. The boot count (`Settings.Global.BOOT_COUNT`) identifies the boot each value
 * belongs to.
 */
class AndroidStepSensor(
    private val context: Context,
    private val permission: ActivityRecognitionPermission,
) : StepSensor {
    private val sensorManager: SensorManager? = context.getSystemService(SensorManager::class.java)

    override val isAvailable: Boolean
        get() = stepCounter() != null

    override fun readings(): Flow<StepCounterReading> =
        callbackFlow {
            val manager = sensorManager
            val sensor = stepCounter()
            if (manager == null || sensor == null || !permission.isGranted()) {
                close()
                return@callbackFlow
            }
            val bootCount = Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, 0)
            val listener =
                object : SensorEventListener {
                    override fun onSensorChanged(event: SensorEvent) {
                        trySend(StepCounterReading(counter = event.values[0].toLong(), bootCount = bootCount))
                    }

                    override fun onAccuracyChanged(
                        sensor: Sensor,
                        accuracy: Int,
                    ) = Unit
                }
            if (!manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_NORMAL)) {
                close()
                return@callbackFlow
            }
            awaitClose { manager.unregisterListener(listener) }
        }.conflate()

    private fun stepCounter(): Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
}
