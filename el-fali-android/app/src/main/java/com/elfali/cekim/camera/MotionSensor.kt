package com.elfali.cekim.camera

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlin.math.sqrt

/** Phone rotation speed from the gyroscope (rad/s), to tell whether a shot may be shaken. */
class MotionSensor(context: Context) : SensorEventListener {
    private val manager = context.getSystemService(SensorManager::class.java)
    private val gyro = manager?.getDefaultSensor(Sensor.TYPE_GYROSCOPE)

    val available: Boolean get() = gyro != null

    @Volatile var current = 0f
        private set

    @Volatile private var peak = 0f

    fun start() {
        gyro?.let { manager?.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME) }
    }

    fun stop() {
        manager?.unregisterListener(this)
    }

    fun resetPeak() { peak = current }

    /** Largest rotation speed since [resetPeak], or null without a gyroscope. */
    fun peak(): Float? = if (available) peak else null

    override fun onSensorChanged(e: SensorEvent) {
        val m = sqrt(e.values[0] * e.values[0] + e.values[1] * e.values[1] + e.values[2] * e.values[2])
        current = m
        if (m > peak) peak = m
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
}
