package com.xaxuke.xkipxongs

import android.content.Intent
import android.content.SharedPreferences
import android.content.res.Configuration
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import java.util.Locale

class OnboardingActivity : AppCompatActivity() {

    private var currentStep = -1 
    private lateinit var prefs: SharedPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = getSharedPreferences("xkipxongs_prefs", MODE_PRIVATE)
        
        val savedLang = prefs.getString("language", null)
        
        if (savedLang != null) {
            aplicarLocaleSinRecreate(savedLang)
            setContentView(R.layout.activity_onboarding)
            mostrarPaso(0)
        } else {
            setContentView(R.layout.activity_onboarding)
            mostrarSeleccionIdioma()
        }
    }

    private fun aplicarLocaleSinRecreate(langCode: String) {
        val locale = Locale.forLanguageTag(langCode)
        Locale.setDefault(locale)
        val config = Configuration(resources.configuration)
        config.setLocale(locale)
        @Suppress("DEPRECATION")
        resources.updateConfiguration(config, resources.displayMetrics)
    }

    private fun mostrarSeleccionIdioma() {
        findViewById<TextView>(R.id.tvEmoji).text = "🌐"
        findViewById<TextView>(R.id.tvTitulo).text = "Language / Idioma"
        findViewById<TextView>(R.id.tvDescripcion).text = getString(R.string.select_language)
        
        val btnSiguiente = findViewById<Button>(R.id.btnSiguiente)
        btnSiguiente.text = "Español"
        btnSiguiente.setOnClickListener {
            setLocale("es")
        }

        val btnEnglish = findViewById<Button>(R.id.btnSaltar)
        btnEnglish.text = "English"
        btnEnglish.visibility = View.VISIBLE
        btnEnglish.setOnClickListener {
            setLocale("en")
        }
        
        val dotsContainer = findViewById<TextView>(R.id.dot0).parent as View
        dotsContainer.visibility = View.GONE
    }

    private fun setLocale(langCode: String) {
        prefs.edit().putString("language", langCode).apply()
        recreate() 
    }

    private fun getSteps() = listOf(
        OnboardingStep("👋", getString(R.string.onboarding_title_1), getString(R.string.onboarding_desc_1), getString(R.string.onboarding_btn_1)),
        OnboardingStep("🔓", getString(R.string.onboarding_title_2), getString(R.string.onboarding_desc_2), getString(R.string.onboarding_btn_2), isAccessibility = true),
        OnboardingStep("👆", getString(R.string.onboarding_title_3), getString(R.string.onboarding_desc_3), getString(R.string.onboarding_btn_3)),
        OnboardingStep("🔊", getString(R.string.onboarding_title_4), getString(R.string.onboarding_desc_4), getString(R.string.onboarding_btn_4)),
        OnboardingStep("📳", getString(R.string.onboarding_title_5), getString(R.string.onboarding_desc_5), getString(R.string.onboarding_btn_5)),
        OnboardingStep("🔋", getString(R.string.onboarding_title_battery), getString(R.string.onboarding_desc_battery), getString(R.string.onboarding_btn_battery), isBattery = true),
        OnboardingStep("✅", getString(R.string.onboarding_title_6), getString(R.string.onboarding_desc_6), getString(R.string.onboarding_btn_6))
    )

    private fun mostrarPaso(index: Int) {
        val steps = getSteps()
        if (index >= steps.size) {
            terminarOnboarding()
            return
        }

        currentStep = index
        val paso = steps[index]

        val tvEmoji = findViewById<TextView>(R.id.tvEmoji)
        val imgLogo = findViewById<android.widget.ImageView>(R.id.imgLogoIcon)
        val tvLogoBrand = findViewById<TextView>(R.id.tvLogoBrand)

        if (index == 0 || index == steps.size - 1) {
            // Primer y último paso: Mostrar Logo de Marca
            tvEmoji.visibility = View.GONE
            imgLogo.visibility = View.VISIBLE
            tvLogoBrand.visibility = View.VISIBLE
        } else {
            // Pasos intermedios: Mostrar Emoji representativo
            tvEmoji.visibility = View.VISIBLE
            tvEmoji.text = paso.emoji
            imgLogo.visibility = View.GONE
            tvLogoBrand.visibility = View.GONE
        }

        findViewById<TextView>(R.id.tvTitulo).text = paso.titulo
        findViewById<TextView>(R.id.tvDescripcion).text = paso.descripcion
        
        val btnSiguiente = findViewById<Button>(R.id.btnSiguiente)
        btnSiguiente.text = paso.boton

        val dotsContainer = findViewById<TextView>(R.id.dot0).parent as View
        dotsContainer.visibility = View.VISIBLE
        val dots = listOf(R.id.dot0, R.id.dot1, R.id.dot2, R.id.dot3, R.id.dot4, R.id.dot5, R.id.dot6)
        dots.forEachIndexed { i, id ->
            findViewById<TextView>(id).alpha = if (i == index) 1f else 0.3f
        }

        val btnSaltar = findViewById<Button>(R.id.btnSaltar)
        btnSaltar.text = getString(R.string.btn_skip)
        btnSaltar.visibility = if (index == steps.size - 1) View.INVISIBLE else View.VISIBLE
        btnSaltar.setOnClickListener { terminarOnboarding() }

        btnSiguiente.setOnClickListener {
            if (paso.isAccessibility) {
                try {
                    startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                } catch (e: Exception) {}
            } else if (paso.isBattery) {
                try {
                    startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                } catch (e: Exception) {}
            }
            mostrarPaso(currentStep + 1)
        }
    }

    private fun terminarOnboarding() {
        prefs.edit().putBoolean("onboarding_completado", true).apply()
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }

    data class OnboardingStep(
        val emoji: String, 
        val titulo: String, 
        val descripcion: String, 
        val boton: String, 
        val isAccessibility: Boolean = false,
        val isBattery: Boolean = false
    )
}