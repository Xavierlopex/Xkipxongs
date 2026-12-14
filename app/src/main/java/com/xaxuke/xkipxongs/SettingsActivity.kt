package com.xaxuke.xkipxongs

import android.content.Intent
import android.content.SharedPreferences
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import java.util.*

class SettingsActivity : AppCompatActivity() {

    private lateinit var prefs: SharedPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Cargar idioma guardado antes de inflar el layout
        prefs = getSharedPreferences("xkipxongs_prefs", MODE_PRIVATE)
        val lang = prefs.getString("language", "es") ?: "es"
        actualizarLocale(lang)
        
        setContentView(R.layout.activity_settings)

        configurarSeccionIdioma()
        configurarSeccionVolumen()
        configurarSeccionAuriculares()
        configurarSeccionHuella()
        configurarSeccionShake()

        findViewById<Button>(R.id.btnSave).setOnClickListener {
            Toast.makeText(this, getString(R.string.msg_config_saved), Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    private fun actualizarLocale(lang: String) {
        val locale = Locale.forLanguageTag(lang)
        Locale.setDefault(locale)
        val config = Configuration(resources.configuration)
        config.setLocale(locale)
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            createConfigurationContext(config)
        }
        
        @Suppress("DEPRECATION")
        resources.updateConfiguration(config, resources.displayMetrics)
    }

    private fun configurarSeccionIdioma() {
        val rg = findViewById<RadioGroup>(R.id.rgLanguage)
        val currentLang = prefs.getString("language", "es")
        
        if (currentLang == "en") rg.check(R.id.rbEnglish)
        else rg.check(R.id.rbSpanish)

        rg.setOnCheckedChangeListener { _, checkedId ->
            val newLang = if (checkedId == R.id.rbEnglish) "en" else "es"
            if (newLang != prefs.getString("language", "es")) {
                prefs.edit().putString("language", newLang).apply()
                // Reiniciar actividad para aplicar cambios de idioma
                recreate()
            }
        }

        findViewById<Button>(R.id.btnRepeatTutorial).setOnClickListener {
            val intent = Intent(this, OnboardingActivity::class.java)
            startActivity(intent)
        }
    }

    // ── VOLUMEN ──────────────────────────────────────────────────────

    private fun configurarSeccionVolumen() {
        val check = findViewById<CheckBox>(R.id.checkVolumen)
        val contenido = findViewById<LinearLayout>(R.id.contenidoVolumen)

        check.isChecked = prefs.getBoolean("volumen_enabled", true)
        contenido.visibility = vis(check.isChecked)

        check.setOnCheckedChangeListener { _, checked ->
            prefs.edit().putBoolean("volumen_enabled", checked).apply()
            contenido.visibility = vis(checked)
        }

        val seek = findViewById<SeekBar>(R.id.seekVolumenDelay)
        val tvMsg = findViewById<TextView>(R.id.tvVolumenDelay)
        val saved = prefs.getInt("volumen_delay", 500)
        seek.progress = saved - 300
        tvMsg.text = getString(R.string.label_press_time, saved)

        seek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar, p: Int, fromUser: Boolean) {
                val ms = p + 300
                prefs.edit().putInt("volumen_delay", ms).apply()
                tvMsg.text = getString(R.string.label_press_time, ms)
            }
            override fun onStartTrackingTouch(sb: SeekBar) {}
            override fun onStopTrackingTouch(sb: SeekBar) {}
        })
    }

    // ── AURICULARES (ESTILO XINPUT / PERFILES) ──────────────────────

    private var isMappingMode = false
    private lateinit var profileAdapter: ArrayAdapter<String>
    private val profileList = mutableListOf<String>()

    private fun configurarSeccionAuriculares() {
        val check = findViewById<CheckBox>(R.id.checkAuriculares)
        val contenido = findViewById<LinearLayout>(R.id.contenidoAuriculares)
        val btnMapping = findViewById<Button>(R.id.btnStartMapping)
        val tvStatus = findViewById<TextView>(R.id.tvMappingStatus)
        val spinnerProfiles = findViewById<Spinner>(R.id.spinnerHeadsetProfiles)
        val btnNew = findViewById<Button>(R.id.btnNewProfile)

        check.isChecked = prefs.getBoolean("auriculares_enabled", true)
        contenido.visibility = vis(check.isChecked)
        check.setOnCheckedChangeListener { _, checked ->
            prefs.edit().putBoolean("auriculares_enabled", checked).apply()
            contenido.visibility = vis(checked)
        }

        // Cargar perfiles
        val savedProfiles = prefs.getString("headset_profiles_list", "Estándar") ?: "Estándar"
        profileList.clear()
        profileList.addAll(savedProfiles.split(","))
        profileAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, profileList)
        spinnerProfiles.adapter = profileAdapter

        val currentProfile = prefs.getString("current_headset_profile", "Estándar")
        spinnerProfiles.setSelection(profileList.indexOf(currentProfile).coerceAtLeast(0))

        spinnerProfiles.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p0: AdapterView<*>?, p1: android.view.View?, pos: Int, p3: Long) {
                val selected = profileList[pos]
                prefs.edit().putString("current_headset_profile", selected).apply()
                cargarConfiguracionPerfil(selected)
            }
            override fun onNothingSelected(p0: AdapterView<*>?) {}
        }

        btnNew.setOnClickListener {
            mostrarDialogoNuevoPerfil()
        }

        btnMapping.setOnClickListener {
            isMappingMode = !isMappingMode
            if (isMappingMode) {
                btnMapping.text = "DETENER MAPEO"
                btnMapping.backgroundTintList = android.content.res.ColorStateList.valueOf(android.graphics.Color.RED)
                tvStatus.text = getString(R.string.headset_test_active)
            } else {
                btnMapping.text = getString(R.string.btn_test_headset)
                btnMapping.backgroundTintList = android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#282828"))
                tvStatus.text = getString(R.string.headset_test_inactive)
            }
        }

        setupSpinnerMapping(R.id.spinnerActionHook, "hook")
        setupSpinnerMapping(R.id.spinnerActionNext, "next")
        setupSpinnerMapping(R.id.spinnerActionPrev, "prev")
    }

    private fun cargarConfiguracionPerfil(profileName: String) {
        val hook = prefs.getString("profile_${profileName}_hook", "play_pause")
        val next = prefs.getString("profile_${profileName}_next", "next")
        val prev = prefs.getString("profile_${profileName}_prev", "previous")

        updateSpinnerSelection(R.id.spinnerActionHook, hook)
        updateSpinnerSelection(R.id.spinnerActionNext, next)
        updateSpinnerSelection(R.id.spinnerActionPrev, prev)
    }

    private fun updateSpinnerSelection(spinnerId: Int, value: String?) {
        val spinner = findViewById<Spinner>(spinnerId)
        val valores = arrayOf("next", "previous", "play_pause", "volume_up", "volume_down", "none")
        spinner.setSelection(valores.indexOf(value).coerceAtLeast(0))
    }

    private fun setupSpinnerMapping(id: Int, keySuffix: String) {
        val spinner = findViewById<Spinner>(id)
        val opciones = arrayOf(
            getString(R.string.action_next), getString(R.string.action_previous),
            getString(R.string.action_play_pause), getString(R.string.action_vol_up),
            getString(R.string.action_vol_down), getString(R.string.action_none)
        )
        val valores = arrayOf("next", "previous", "play_pause", "volume_up", "volume_down", "none")
        spinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, opciones)
        
        spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: AdapterView<*>, v: android.view.View?, pos: Int, id: Long) {
                val currentProfile = prefs.getString("current_headset_profile", "Estándar")
                prefs.edit().putString("profile_${currentProfile}_$keySuffix", valores[pos]).apply()
            }
            override fun onNothingSelected(p: AdapterView<*>) {}
        }
    }

    private fun mostrarDialogoNuevoPerfil() {
        val input = EditText(this)
        input.hint = "Nombre del perfil (ej. AirPods)"
        android.app.AlertDialog.Builder(this)
            .setTitle("Nuevo Perfil")
            .setView(input)
            .setPositiveButton("Crear") { _, _ ->
                val name = input.text.toString().trim()
                if (name.isNotEmpty() && !profileList.contains(name)) {
                    profileList.add(name)
                    prefs.edit().putString("headset_profiles_list", profileList.joinToString(",")).apply()
                    profileAdapter.notifyDataSetChanged()
                    findViewById<Spinner>(R.id.spinnerHeadsetProfiles).setSelection(profileList.size - 1)
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    // Interceptar botones físicos para el "Mapeo Visual"
    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (isMappingMode) {
            when (keyCode) {
                KeyEvent.KEYCODE_HEADSETHOOK -> highlightKey(R.id.labelKeyHook, "HOOK / CENTRAL")
                KeyEvent.KEYCODE_MEDIA_NEXT -> highlightKey(R.id.labelKeyNext, "SIGUIENTE >>")
                KeyEvent.KEYCODE_MEDIA_PREVIOUS -> highlightKey(R.id.labelKeyPrev, "<< ANTERIOR")
            }
            return true // Bloqueamos la acción real mientras mapeamos
        }
        return super.onKeyDown(keyCode, event)
    }

    private fun highlightKey(viewId: Int, name: String) {
        val view = findViewById<TextView>(viewId)
        val originalColor = view.currentTextColor
        view.setTextColor(android.graphics.Color.parseColor("#1DB954"))
        view.textSize = 18f
        findViewById<TextView>(R.id.tvMappingStatus).text = "DETECTADO: $name"
        
        view.postDelayed({
            view.setTextColor(originalColor)
            view.textSize = 14f
        }, 500)
    }


    // ── HUELLA ───────────────────────────────────────────────────────

    private fun configurarSeccionHuella() {
        val check = findViewById<CheckBox>(R.id.checkHuella)
        val contenido = findViewById<LinearLayout>(R.id.contenidoHuella)

        check.isChecked = prefs.getBoolean("fingerprint_enabled", true)
        contenido.visibility = vis(check.isChecked)

        check.setOnCheckedChangeListener { _, checked ->
            prefs.edit().putBoolean("fingerprint_enabled", checked).apply()
            contenido.visibility = vis(checked)
        }

        setupSpinner(R.id.spinnerFingerUp, "fingerprint_swipe_up", "next")
        setupSpinner(R.id.spinnerFingerDown, "fingerprint_swipe_down", "previous")
        setupSpinner(R.id.spinnerFingerLeft, "fingerprint_swipe_left", "volume_up")
        setupSpinner(R.id.spinnerFingerRight, "fingerprint_swipe_right", "volume_down")
    }

    // ── SHAKE ────────────────────────────────────────────────────────

    private fun configurarSeccionShake() {
        val check = findViewById<CheckBox>(R.id.checkShake)
        val contenido = findViewById<LinearLayout>(R.id.contenidoShake)

        check.isChecked = prefs.getBoolean("shake_enabled", true)
        contenido.visibility = vis(check.isChecked)

        check.setOnCheckedChangeListener { _, checked ->
            prefs.edit().putBoolean("shake_enabled", checked).apply()
            contenido.visibility = vis(checked)
        }

        setupSpinner(R.id.spinnerShakeAction, "shake_action", "next")

        val checkVibrar = findViewById<CheckBox>(R.id.checkShakeVibrar)
        checkVibrar.isChecked = prefs.getBoolean("shake_vibrate", true)
        checkVibrar.setOnCheckedChangeListener { _, checked ->
            prefs.edit().putBoolean("shake_vibrate", checked).apply()
        }

        val seek = findViewById<SeekBar>(R.id.seekShakeSensitivity)
        val tvSens = findViewById<TextView>(R.id.tvShakeSensitivity)
        val savedVal = prefs.getFloat("shake_sensitivity", 2.7f)
        seek.progress = ((savedVal - 1.5f) * 10).toInt()
        tvSens.text = textoSensibilidad(savedVal)

        seek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar, p: Int, fromUser: Boolean) {
                val valor = 1.5f + (p / 10f)
                prefs.edit().putFloat("shake_sensitivity", valor).apply()
                tvSens.text = textoSensibilidad(valor)
            }
            override fun onStartTrackingTouch(sb: SeekBar) {}
            override fun onStopTrackingTouch(sb: SeekBar) {}
        })
    }

    // ── HELPERS ──────────────────────────────────────────────────────

    private fun setupSpinner(id: Int, prefKey: String, default: String) {
        val spinner = findViewById<Spinner>(id)
        
        // Obtener las opciones localizadas del array de strings
        val opciones = arrayOf(
            getString(R.string.action_next),
            getString(R.string.action_previous),
            getString(R.string.action_play_pause),
            getString(R.string.action_vol_up),
            getString(R.string.action_vol_down),
            getString(R.string.action_none)
        )
        val valores = arrayOf("next", "previous", "play_pause", "volume_up", "volume_down", "none")

        spinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, opciones)
        val saved = prefs.getString(prefKey, default)
        spinner.setSelection(valores.indexOf(saved).coerceAtLeast(0))
        
        spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: AdapterView<*>, v: android.view.View?, pos: Int, id: Long) {
                prefs.edit().putString(prefKey, valores[pos]).apply()
            }
            override fun onNothingSelected(p: AdapterView<*>) {}
        }
    }

    private fun vis(visible: Boolean) = if (visible) android.view.View.VISIBLE else android.view.View.GONE

    private fun textoSensibilidad(v: Float) = when {
        v < 2.0f -> getString(R.string.sens_very_high)
        v < 2.7f -> getString(R.string.sens_high)
        v < 3.2f -> getString(R.string.sens_normal)
        v < 3.7f -> getString(R.string.sens_low)
        else -> getString(R.string.sens_very_low)
    }
}