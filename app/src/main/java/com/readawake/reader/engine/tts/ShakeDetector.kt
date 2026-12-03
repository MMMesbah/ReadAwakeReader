package com.readawake.reader.engine.tts

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlin.math.sqrt

class ShakeDetectorLogic(
    private val shakeThresholdG: Float = 2.25f,
    private val strongSingleHitG: Float = 2.95f,
    private val requiredHits: Int = 2,
    private val hitWindowMs: Long = 550L,
    private val cooldownMs: Long = 1_500L
) {
    private var hitCount = 0
    private var firstHitTimeMs = 0L
    private var lastTriggerTimeMs = Long.MIN_VALUE

    fun onAcceleration(x: Float, y: Float, z: Float, timestampMs: Long): Boolean {
        if (lastTriggerTimeMs != Long.MIN_VALUE &&
            timestampMs - lastTriggerTimeMs < cooldownMs
        ) {
            return false
        }

        val magnitude = sqrt(x * x + y * y + z * z)
        val gForce = magnitude / GRAVITY_EARTH
        if (gForce < shakeThresholdG) {
            if (hitCount > 0 && timestampMs - firstHitTimeMs > hitWindowMs) {
                hitCount = 0
            }
            return false
        }

        if (gForce >= strongSingleHitG) {
            hitCount = 0
            lastTriggerTimeMs = timestampMs
            return true
        }

        if (hitCount == 0 || timestampMs - firstHitTimeMs > hitWindowMs) {
            hitCount = 1
            firstHitTimeMs = timestampMs
        } else {
            hitCount++
        }

        if (hitCount >= requiredHits) {
            hitCount = 0
            lastTriggerTimeMs = timestampMs
            return true
        }
        return false
    }

    fun reset() {
        hitCount = 0
        firstHitTimeMs = 0L
        lastTriggerTimeMs = Long.MIN_VALUE
    }

    companion object {
        const val GRAVITY_EARTH = 9.80665f
    }
}

class AccelerometerShakeMonitor(
    context: Context,
    private val onShake: () -> Unit
) : SensorEventListener {

    private val sensorManager =
        context.applicationContext.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val accelerometer: Sensor? =
        sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val logic = ShakeDetectorLogic()
    private var isRegistered = false

    fun start(): Boolean {
        if (isRegistered) return true
        val manager = sensorManager ?: return false
        val sensor = accelerometer ?: return false
        logic.reset()
        isRegistered = manager.registerListener(this, sensor, SensorManager.SENSOR_DELAY_UI)
        return isRegistered
    }

    fun stop() {
        if (!isRegistered) return
        sensorManager?.unregisterListener(this)
        logic.reset()
        isRegistered = false
    }

    override fun onSensorChanged(event: SensorEvent?) {
        val ev = event ?: return
        if (ev.sensor.type != Sensor.TYPE_ACCELEROMETER || ev.values.size < 3) return
        val timestampMs = ev.timestamp / 1_000_000L
        if (logic.onAcceleration(ev.values[0], ev.values[1], ev.values[2], timestampMs)) {
            onShake()
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
