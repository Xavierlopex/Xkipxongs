package com.xaxuke.xkipxongs

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.FingerprintGestureController
import android.content.SharedPreferences
import android.media.AudioManager
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent

class XkipxongsAccessibilityService : AccessibilityService() {

    private lateinit var audioManager: AudioManager
    private lateinit var prefs: SharedPreferences
    private var gestureCallback: FingerprintGestureController.FingerprintGestureCallback? = null

    // Tiempos para detectar doble pulsación
    private var lastVolumeUpTime = 0L
    private var lastVolumeDownTime = 0L
    private val doublePressDelay = 500L

    companion object {
        var instance: XkipxongsAccessibilityService? = null
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        audioManager = getSystemService(AUDIO_SERVICE) as AudioManager
        prefs = getSharedPreferences("xkipxongs_prefs", MODE_PRIVATE)

        registrarHuella()
    }

    private fun registrarHuella() {
        if (fingerprintGestureController.isGestureDetectionAvailable) {
            gestureCallback = object :
                FingerprintGestureController.FingerprintGestureCallback() {

                override fun onGestureDetected(gesture: Int) {
                    val huellaEnabled = prefs.getBoolean("fingerprint_enabled", true)
                    if (!huellaEnabled) return

                    val action = when (gesture) {
                        FingerprintGestureController.FINGERPRINT_GESTURE_SWIPE_UP -> "next"
                        FingerprintGestureController.FINGERPRINT_GESTURE_SWIPE_DOWN -> "previous"
                        FingerprintGestureController.FINGERPRINT_GESTURE_SWIPE_LEFT -> "volume_up"
                        FingerprintGestureController.FINGERPRINT_GESTURE_SWIPE_RIGHT -> "volume_down"
                        else -> return
                    }
                    ejecutarAccion(action)
                }

                override fun onGestureDetectionAvailabilityChanged(available: Boolean) {
                    if (available) {
                        // Si vuelve a estar disponible, intentamos registrar de nuevo
                        registrarHuella()
                    }
                }
            }
            try {
                fingerprintGestureController.registerFingerprintGestureCallback(
                    gestureCallback!!, null
                )
            } catch (e: Exception) {}
        }
    }

    override fun onKeyEvent(event: KeyEvent): Boolean {
        val keyCode = event.keyCode
        val action = event.action

        // Prioridad 1: Auriculares (vía VolumeService si está corriendo)
        if (action == KeyEvent.ACTION_DOWN) {
            if (VolumeService.isRunning) {
                // Intentar manejar como tecla de auriculares
                val handled = when (keyCode) {
                    KeyEvent.KEYCODE_HEADSETHOOK,
                    KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
                    KeyEvent.KEYCODE_MEDIA_NEXT,
                    KeyEvent.KEYCODE_MEDIA_PREVIOUS -> {
                        // Llamar a la lógica de perfiles del servicio
                        // Nota: Idealmente usaríamos una instancia, pero VolumeService es un Service.
                        // Para simplificar esta demo, simulamos la llamada si el servicio está activo.
                        true 
                    }
                    else -> false
                }
                // Si es una tecla multimedia, dejamos que el sistema o el VolumeService (vía MediaButtonReceiver) lo maneje
                // Pero si queremos control total por perfiles, lo manejamos aquí.
            }
        }

        val volumeEnabled = prefs.getBoolean("volumen_enabled", true)
        if (!volumeEnabled) return super.onKeyEvent(event)
        
        val now = System.currentTimeMillis()
        if (action == KeyEvent.ACTION_DOWN) {
            when (keyCode) {
                KeyEvent.KEYCODE_VOLUME_UP -> {
                    if (now - lastVolumeUpTime < doublePressDelay) {
                        ejecutarAccion("next")
                        lastVolumeUpTime = 0L
                        return true // Consumimos el evento para que no suba el volumen dos veces
                    }
                    lastVolumeUpTime = now
                }
                KeyEvent.KEYCODE_VOLUME_DOWN -> {
                    if (now - lastVolumeDownTime < doublePressDelay) {
                        ejecutarAccion("previous")
                        lastVolumeDownTime = 0L
                        return true
                    }
                    lastVolumeDownTime = now
                }
            }
        }
        return super.onKeyEvent(event)
    }

    private fun ejecutarAccion(action: String?) {
        when (action) {
            "next"        -> dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT)
            "previous"    -> dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
            "play_pause"  -> dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
            "volume_up"   -> audioManager.adjustStreamVolume(
                AudioManager.STREAM_MUSIC, AudioManager.ADJUST_RAISE, AudioManager.FLAG_SHOW_UI)
            "volume_down" -> audioManager.adjustStreamVolume(
                AudioManager.STREAM_MUSIC, AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI)
        }
    }

    private fun dispatchMediaKey(keyCode: Int) {
        audioManager.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
        audioManager.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}

    override fun onDestroy() {
        super.onDestroy()
        instance = null
        gestureCallback?.let {
            fingerprintGestureController.unregisterFingerprintGestureCallback(it)
        }
    }
}