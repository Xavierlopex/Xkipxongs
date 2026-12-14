package com.xaxuke.xkipxongs

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager

class ShakeDetector(private val onShake: () -> Unit) : SensorEventListener {

    // Umbral de fuerza en G:
    // 1.5 = muy sensible (se activa fácil, puede activarse en el bolsillo)
    // 2.7 = normal (recomendado)
    // 4.0 = muy fuerte (hay que agitar con fuerza)
    var shakeThreshold = 2.7f

    private val SHAKE_SLOP_TIME_MS = 500     // mínimo ms entre agites
    private val SHAKE_COUNT_RESET_MS = 3000  // reset si no agita en 3 seg
    private var shakeTimestamp = 0L
    private var shakeCount = 0

    override fun onSensorChanged(event: SensorEvent) {
        val x = event.values[0]
        val y = event.values[1]
        val z = event.values[2]

        val gX = x / SensorManager.GRAVITY_EARTH
        val gY = y / SensorManager.GRAVITY_EARTH
        val gZ = z / SensorManager.GRAVITY_EARTH

        // Fuerza G resultante (1.0 = sin movimiento)
        val gForce = Math.sqrt((gX * gX + gY * gY + gZ * gZ).toDouble()).toFloat()

        if (gForce > shakeThreshold) {
            val now = System.currentTimeMillis()

            if (shakeTimestamp + SHAKE_SLOP_TIME_MS > now) return

            if (shakeTimestamp + SHAKE_COUNT_RESET_MS < now) {
                shakeCount = 0
            }

            shakeTimestamp = now
            shakeCount++
            onShake()
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
}