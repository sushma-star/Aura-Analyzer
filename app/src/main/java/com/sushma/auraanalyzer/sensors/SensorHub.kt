package com.sushma.auraanalyzer.sensors

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.map
import kotlin.math.abs
import kotlin.math.sqrt

/** Wraps Android hardware sensors as Kotlin flows. */
class SensorHub(context: Context) {

    private val manager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager

    fun has(type: Int): Boolean = manager.getDefaultSensor(type) != null

    val hasProximity get() = has(Sensor.TYPE_PROXIMITY)
    val hasMagnetometer get() = has(Sensor.TYPE_MAGNETIC_FIELD)
    val hasLight get() = has(Sensor.TYPE_LIGHT)

    /** Maximum range of the proximity sensor in cm (many phones report only near/far). */
    val proximityRange: Float
        get() = manager.getDefaultSensor(Sensor.TYPE_PROXIMITY)?.maximumRange ?: 5f

    private fun raw(type: Int, rate: Int = SensorManager.SENSOR_DELAY_GAME): Flow<FloatArray> {
        val sensor = manager.getDefaultSensor(type) ?: return emptyFlow()
        return callbackFlow {
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    trySend(event.values.clone())
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }
            manager.registerListener(listener, sensor, rate)
            awaitClose { manager.unregisterListener(listener) }
        }
    }

    /** Total magnetic field strength in micro-tesla. */
    fun magneticField(): Flow<Float> = raw(Sensor.TYPE_MAGNETIC_FIELD).map { v ->
        sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2])
    }

    /** Ambient light in lux. */
    fun light(): Flow<Float> = raw(Sensor.TYPE_LIGHT, SensorManager.SENSOR_DELAY_UI).map { it[0] }

    /** Proximity distance in cm (0 = something touching the sensor). */
    fun proximity(): Flow<Float> = raw(Sensor.TYPE_PROXIMITY, SensorManager.SENSOR_DELAY_UI).map { it[0] }

    /** Movement magnitude of the phone in m/s² with gravity removed. */
    fun motion(): Flow<Float> =
        if (has(Sensor.TYPE_LINEAR_ACCELERATION)) {
            raw(Sensor.TYPE_LINEAR_ACCELERATION).map { v -> sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]) }
        } else {
            raw(Sensor.TYPE_ACCELEROMETER).map { v ->
                abs(sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]) - SensorManager.GRAVITY_EARTH)
            }
        }
}

/** Streaming mean / standard deviation without keeping every sample. */
class RunningStats {
    var count = 0
        private set
    private var mean = 0.0
    private var m2 = 0.0

    fun add(value: Float) {
        count++
        val delta = value - mean
        mean += delta / count
        m2 += delta * (value - mean)
    }

    val average: Float get() = if (count == 0) 0f else mean.toFloat()
    val stdDev: Float get() = if (count < 2) 0f else sqrt(m2 / (count - 1)).toFloat()

    fun reset() {
        count = 0; mean = 0.0; m2 = 0.0
    }
}
