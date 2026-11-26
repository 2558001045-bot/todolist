package com.example.todolist

import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.appcompat.widget.SwitchCompat
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.IOException

class ConfiguracionActivity : AppCompatActivity() {
    private lateinit var appSettingsRepository: AppSettingsRepository
    private lateinit var switchDarkMode: SwitchCompat
    private lateinit var switchNotifications: SwitchCompat
    private lateinit var switchCompleted: SwitchCompat
    private lateinit var spinnerLanguage: Spinner
    private var loadingSettings = true

    override fun onCreate(savedInstanceState: Bundle?) {
        LocalPreferences.applyTheme(this)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_configuracion)
        appSettingsRepository = AppSettingsRepository(this)

        findViewById<TextView>(R.id.tvNombreCuenta).text =
            LocalPreferences.name(this) ?: getString(R.string.account_default)
        findViewById<TextView>(R.id.tvCorreoCuenta).text =
            LocalPreferences.email(this).orEmpty()

        switchDarkMode = findViewById(R.id.switchModoOscuro)
        switchNotifications = findViewById(R.id.switchNotificaciones)
        switchCompleted = findViewById(R.id.switchMostrarCompletadas)
        spinnerLanguage = findViewById(R.id.spinnerIdioma)
        spinnerLanguage.adapter = ArrayAdapter.createFromResource(
            this,
            R.array.settings_languages,
            android.R.layout.simple_spinner_item
        ).also { it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item) }

        findViewById<Button>(R.id.btnRestablecerConfiguracion).setOnClickListener {
            confirmarRestablecimiento()
        }
        findViewById<Button>(R.id.btnCerrarSesion).setOnClickListener {
            LocalPreferences.clearSession(this)
            val intent = Intent(this, MainActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
        }

        cargarConfiguracion()
    }

    private fun cargarConfiguracion() {
        lifecycleScope.launch {
            try {
                mostrarConfiguracion(appSettingsRepository.settings.first())
                configurarCambios()
            } catch (error: IOException) {
                mostrarError(error)
            }
        }
    }

    private fun mostrarConfiguracion(settings: AppSettings) {
        loadingSettings = true
        switchDarkMode.isChecked = settings.darkMode
        switchNotifications.isChecked = settings.notificationsEnabled
        switchCompleted.isChecked = settings.showCompleted
        spinnerLanguage.setSelection(if (settings.language == "en") 1 else 0)
        loadingSettings = false
    }

    private fun configurarCambios() {
        switchDarkMode.setOnCheckedChangeListener { _, enabled ->
            if (!loadingSettings) guardarCambio { appSettingsRepository.setDarkMode(enabled) }
        }
        switchNotifications.setOnCheckedChangeListener { _, enabled ->
            if (!loadingSettings) {
                guardarCambio { appSettingsRepository.setNotificationsEnabled(enabled) }
            }
        }
        switchCompleted.setOnCheckedChangeListener { _, enabled ->
            if (!loadingSettings) guardarCambio { appSettingsRepository.setShowCompleted(enabled) }
        }
        spinnerLanguage.onItemSelectedListener =
            object : android.widget.AdapterView.OnItemSelectedListener {
                override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = Unit

                override fun onItemSelected(
                    parent: android.widget.AdapterView<*>?,
                    view: android.view.View?,
                    position: Int,
                    id: Long
                ) {
                    if (loadingSettings) return
                    val language = if (position == 1) "en" else "es"
                    guardarCambio {
                        appSettingsRepository.setLanguage(language)
                        AppCompatDelegate.setApplicationLocales(
                            LocaleListCompat.forLanguageTags(language)
                        )
                    }
                }
            }
    }

    private fun guardarCambio(change: suspend () -> Unit) {
        lifecycleScope.launch {
            try {
                change()
            } catch (error: IOException) {
                mostrarError(error)
            }
        }
    }

    private fun confirmarRestablecimiento() {
        AlertDialog.Builder(this)
            .setTitle(R.string.reset_settings_title)
            .setMessage(R.string.reset_settings_message)
            .setNegativeButton(android.R.string.cancel, null)
            .setPositiveButton(R.string.settings_reset_defaults) { _, _ ->
                lifecycleScope.launch {
                    try {
                        appSettingsRepository.resetToDefaults()
                        AppCompatDelegate.setApplicationLocales(
                            LocaleListCompat.forLanguageTags(AppSettings.DEFAULT_LANGUAGE)
                        )
                        mostrarConfiguracion(AppSettings())
                    } catch (error: IOException) {
                        mostrarError(error)
                    }
                }
            }
            .show()
    }

    private fun mostrarError(error: IOException) {
        Toast.makeText(
            this,
            error.message ?: getString(R.string.settings_save_error),
            Toast.LENGTH_LONG
        ).show()
    }
}
