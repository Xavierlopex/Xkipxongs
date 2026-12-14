package com.xaxuke.xkipxongs

import android.app.*
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.hardware.Sensor
import android.hardware.SensorManager
import android.media.AudioManager
import android.os.IBinder
import android.view.KeyEvent
import androidx.core.app.NotificationCompat

class VolumeService : Service() {

    private lateinit var audioManager: AudioManager
    private lateinit var prefs: SharedPreferences
    private lateinit var sensorManager: SensorManager
    private var accelerometer: Sensor? = null
    private var shakeDetector: ShakeDetector? = null
    private lateinit var vibrator: android.os.Vibrator

    // Tiempos para detectar doble pulsación
    private var lastVolumeUpTime = 0L
    private var lastVolumeDownTime = 0L
    private var doublePresDelay = 500L

    companion object {
        const val CHANNEL_ID = "XkipxongsChannel"
        const val NOTIF_ID = 1
        var isRunning = false
    }

    override fun onCreate() {
        super.onCreate()
        isRunning = true
        audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        prefs = getSharedPreferences("xkipxongs_prefs", MODE_PRIVATE)
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        vibrator = getSystemService(Context.VIBRATOR_SERVICE) as android.os.Vibrator

        createNotificationChannel()
        startForeground(NOTIF_ID, buildNotification())
        iniciarShakeDetector()
    }

    // ── SHAKE ────────────────────────────────────────────────────────

    private fun iniciarShakeDetector() {
        val shakeEnabled = prefs.getBoolean("shake_enabled", true)
        if (!shakeEnabled) return

        val sensitivity = prefs.getFloat("shake_sensitivity", 2.7f)
        val action = prefs.getString("shake_action", "next") ?: "next"
        val vibrate = prefs.getBoolean("shake_vibrate", true)

        shakeDetector = ShakeDetector {
            if (vibrate) vibrar()
            ejecutarAccion(action)
        }.also { detector ->
            detector.shakeThreshold = sensitivity
            accelerometer?.let {
                sensorManager.registerListener(detector, it, SensorManager.SENSOR_DELAY_UI)
            }
        }
    }

    private fun vibrar() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            vibrator.vibrate(
                android.os.VibrationEffect.createOneShot(
                    150, android.os.VibrationEffect.DEFAULT_AMPLITUDE
                )
            )
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(150)
        }
    }

    // ── BOTONES DE VOLUMEN (Gestionados ahora por AccessibilityService para soporte global) ──

    fun onHeadsetKeyEvent(keyCode: Int): Boolean {
        val auricularesEnabled = prefs.getBoolean("auriculares_enabled", true)
        if (!auricularesEnabled) return false

        val currentProfile = prefs.getString("current_headset_profile", "Estándar") ?: "Estándar"
        
        val actionKey = when (keyCode) {
            KeyEvent.KEYCODE_HEADSETHOOK,
            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> "profile_${currentProfile}_hook"
            KeyEvent.KEYCODE_MEDIA_NEXT       -> "profile_${currentProfile}_next"
            KeyEvent.KEYCODE_MEDIA_PREVIOUS   -> "profile_${currentProfile}_prev"
            else -> return false
        }

        val defaultAction = when (keyCode) {
            KeyEvent.KEYCODE_HEADSETHOOK,
            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> "play_pause"
            KeyEvent.KEYCODE_MEDIA_NEXT       -> "next"
            KeyEvent.KEYCODE_MEDIA_PREVIOUS   -> "previous"
            else -> "none"
        }

        val action = prefs.getString(actionKey, defaultAction)
        ejecutarAccion(action)
        return true
    }

    // ── ACCIONES COMUNES ─────────────────────────────────────────────

    fun ejecutarAccion(action: String?) {
        when (action) {
            "next"        -> skipToNext()
            "previous"    -> skipToPrevious()
            "play_pause"  -> dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
            "volume_up"   -> audioManager.adjustStreamVolume(
                AudioManager.STREAM_MUSIC, AudioManager.ADJUST_RAISE, AudioManager.FLAG_SHOW_UI)
            "volume_down" -> audioManager.adjustStreamVolume(
                AudioManager.STREAM_MUSIC, AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI)
        }
    }

    private fun skipToNext() = dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT)
    private fun skipToPrevious() = dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS)

    private fun dispatchMediaKey(keyCode: Int) {
        audioManager.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
        audioManager.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
    }

    // ── NOTIFICACIÓN ─────────────────────────────────────────────────

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID, "Xkipxongs activo", NotificationManager.IMPORTANCE_LOW
        )
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    private fun buildNotification(): Notification {
        val stopIntent = Intent(this, VolumeService::class.java).apply { action = "STOP" }
        val stopPending = PendingIntent.getService(
            this, 0, stopIntent, PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Xkipxongs activo")
            .setContentText("Controlando tu música en segundo plano")
            .setSmallIcon(android.R.drawable.ic_media_next)
            .addAction(android.R.drawable.ic_delete, "Parar", stopPending)
            .build()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == "STOP") stopSelf()
        return START_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        isRunning = false
        shakeDetector?.let { sensorManager.unregisterListener(it) }
    }

    override fun onBind(intent: Intent?): IBinder? = null
}