package com.xaxuke.xkipxongs

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private var isRunning = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Si es la primera vez, mostrar tutorial
        val prefs = getSharedPreferences("xkipxongs_prefs", MODE_PRIVATE)
        if (!prefs.getBoolean("onboarding_completado", false)) {
            startActivity(Intent(this, OnboardingActivity::class.java))
            finish()
            return
        }

        setContentView(R.layout.activity_main)

        val btnToggle = findViewById<Button>(R.id.btnToggle)
        val btnSettings = findViewById<Button>(R.id.btnSettings)
        val btnAccessibility = findViewById<Button>(R.id.btnAccessibility)
        val tvStatus = findViewById<TextView>(R.id.tvStatus)

        // Botón activar/desactivar
        btnToggle.setOnClickListener {
            if (!isRunning) {
                startForegroundService(Intent(this, VolumeService::class.java))
                isRunning = true
                btnToggle.text = getString(R.string.btn_deactivate)
                tvStatus.text = getString(R.string.status_active)
            } else {
                startService(Intent(this, VolumeService::class.java).apply {
                    action = "STOP"
                })
                isRunning = false
                btnToggle.text = getString(R.string.btn_activate)
                tvStatus.text = getString(R.string.status_inactive)
            }
        }

        // Botón ajustes
        btnSettings.setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }

        // Botón accesibilidad (para activar gestos de huella)
        btnAccessibility.setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
    }

    override fun onResume() {
        super.onResume()
        actualizarEstadoUI()
    }

    private fun actualizarEstadoUI() {
        val btnToggle = findViewById<Button>(R.id.btnToggle)
        val tvStatus = findViewById<TextView>(R.id.tvStatus)

        if (VolumeService.isRunning) {
            isRunning = true
            btnToggle.text = getString(R.string.btn_deactivate)
            tvStatus.text = getString(R.string.status_active)
        } else {
            isRunning = false
            btnToggle.text = getString(R.string.btn_activate)
            tvStatus.text = getString(R.string.status_inactive)
        }
    }
}