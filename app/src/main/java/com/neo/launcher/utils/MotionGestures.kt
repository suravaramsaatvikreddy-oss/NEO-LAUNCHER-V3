package com.neo.launcher.utils

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.os.SystemClock
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Detects two gestures from the motion sensors:
 *  - chop twice: two sharp linear-acceleration spikes within about a second (accelerometer)
 *  - twist twice: four quick alternating wrist rotations about the phone's long axis (gyroscope)
 * Thresholds are tuned per sensitivity level by the caller.
 */
class MotionGestures(
    private val onChop: () -> Unit,
    private val onTwist: () -> Unit
) : SensorEventListener {

    var chopThreshold = 17f
    var twistThreshold = 4.5f
    var chopEnabled = true
    var twistEnabled = true

    private val gravity = FloatArray(3)
    private var gravityReady = false
    private var lastSpikeAt = 0L
    private var lastChopAt = 0L
    private var chopCount = 0

    private var peakCount = 0
    private var lastPeakAt = 0L
    private var lastSign = 0

    private var cooldownUntil = 0L

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    override fun onSensorChanged(event: SensorEvent) {
        val now = SystemClock.elapsedRealtime()
        if (now < cooldownUntil) return
        when (event.sensor.type) {
            Sensor.TYPE_ACCELEROMETER -> if (chopEnabled) handleAccelerometer(event.values, now)
            Sensor.TYPE_GYROSCOPE -> if (twistEnabled) handleGyroscope(event.values, now)
        }
    }

    private fun handleAccelerometer(v: FloatArray, now: Long) {
        if (!gravityReady) {
            for (i in 0..2) gravity[i] = v[i]
            gravityReady = true
            return
        }
        var sum = 0f
        for (i in 0..2) {
            gravity[i] = 0.9f * gravity[i] + 0.1f * v[i]
            val linear = v[i] - gravity[i]
            sum += linear * linear
        }
        val magnitude = sqrt(sum)
        if (magnitude > chopThreshold && now - lastSpikeAt > 250L) {
            lastSpikeAt = now
            if (now - lastChopAt > 1100L) chopCount = 0
            chopCount++
            lastChopAt = now
            if (chopCount >= 2) {
                chopCount = 0
                cooldownUntil = now + 1500L
                onChop()
            }
        }
    }

    private fun handleGyroscope(v: FloatArray, now: Long) {
        val rate = v[1]
        if (abs(rate) < twistThreshold) {
            if (now - lastPeakAt > 700L) {
                peakCount = 0
                lastSign = 0
            }
            return
        }
        val sign = if (rate > 0f) 1 else -1
        if (sign == lastSign) {
            lastPeakAt = now
            return
        }
        if (now - lastPeakAt > 700L) peakCount = 0
        if (peakCount > 0 && now - lastPeakAt < 60L) return
        peakCount++
        lastSign = sign
        lastPeakAt = now
        if (peakCount >= 4) {
            peakCount = 0
            lastSign = 0
            cooldownUntil = now + 1500L
            onTwist()
        }
    }
}
