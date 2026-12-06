package com.example.todolist

import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import android.text.InputType
import android.view.View
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.appcompat.widget.SwitchCompat
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.lifecycleScope
import com.example.todolist.api.InicioSesionRequest
import com.example.todolist.api.TodoApiRepository
import com.google.gson.JsonParseException
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.IOException
import java.util.Locale

class ConfiguracionActivity : AppCompatActivity() {
    private lateinit var appSettingsRepository: AppSettingsRepository
    private lateinit var switchDarkMode: SwitchCompat
    private lateinit var switchNotifications: SwitchCompat
    private lateinit var switchCompleted: SwitchCompat
    private lateinit var spinnerLanguage: Spinner
    private lateinit var btnConsultarServidor: Button
    private lateinit var pbConsultaServidor: ProgressBar
    private lateinit var tvEstadoServidor: TextView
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
        btnConsultarServidor = findViewById(R.id.btnConsultarServidor)
        pbConsultaServidor = findViewById(R.id.pbConsultaServidor)
        tvEstadoServidor = findViewById(R.id.tvEstadoServidor)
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
        btnConsultarServidor.setOnClickListener { mostrarDialogoConsultaServidor() }

        cargarConfiguracion()
    }

    private fun mostrarDialogoConsultaServidor() {
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val horizontalPadding = (24 * resources.displayMetrics.density).toInt()
            val topPadding = (8 * resources.displayMetrics.density).toInt()
            setPadding(horizontalPadding, topPadding, horizontalPadding, 0)
        }
        val emailField = TextInputEditText(this).apply {
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
            setSingleLine()
            setText(LocalPreferences.email(this@ConfiguracionActivity).orEmpty())
        }
        val emailLayout = TextInputLayout(this).apply {
            hint = getString(R.string.api_email_hint)
            addView(emailField)
        }
        val passwordField = TextInputEditText(this).apply {
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            setSingleLine()
            isSaveEnabled = false
        }
        val passwordLayout = TextInputLayout(this).apply {
            hint = getString(R.string.api_password_hint)
            addView(passwordField)
        }
        content.addView(emailLayout)
        content.addView(passwordLayout)

        val dialog = AlertDialog.Builder(this)
            .setTitle(R.string.api_dialog_title)
            .setMessage(R.string.api_dialog_message)
            .setView(content)
            .setNegativeButton(android.R.string.cancel, null)
            .setPositiveButton(R.string.api_check_action, null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val email = emailField.text?.toString()?.trim().orEmpty()
                val password = passwordField.text?.toString().orEmpty()
                if (email.isBlank()) {
                    emailLayout.error = getString(R.string.api_email_required)
                    return@setOnClickListener
                }
                if (password.isBlank()) {
                    passwordLayout.error = getString(R.string.api_password_required)
                    return@setOnClickListener
                }
                emailLayout.error = null
                passwordLayout.error = null
                passwordField.text?.clear()
                dialog.dismiss()
                consultarServidor(email, password)
            }
        }
        dialog.show()
    }

    private fun consultarServidor(email: String, password: String) {
        btnConsultarServidor.isEnabled = false
        pbConsultaServidor.visibility = View.VISIBLE
        tvEstadoServidor.text = getString(R.string.api_loading)

        lifecycleScope.launch {
            try {
                val api = TodoApiRepository()
                val normalizedEmail = email.trim().lowercase(Locale.ROOT)
                val usersResponse = api.obtenerUsuarios()
                if (!usersResponse.isSuccessful) {
                    usersResponse.errorBody()?.close()
                    tvEstadoServidor.text =
                        getString(R.string.api_users_http_error, usersResponse.code())
                    return@launch
                }
                val users = usersResponse.body()
                if (users == null) {
                    tvEstadoServidor.text = getString(R.string.api_invalid_response)
                    return@launch
                }
                val user = users.firstOrNull {
                    it.email.trim().lowercase(Locale.ROOT) == normalizedEmail
                }
                if (user == null) {
                    tvEstadoServidor.text = getString(R.string.api_user_not_found)
                    return@launch
                }

                val login = api.iniciarSesion(InicioSesionRequest(user.name, password))
                if (!login.isSuccessful) {
                    login.errorBody()?.close()
                    tvEstadoServidor.text = getString(R.string.api_login_http_error, login.code())
                    return@launch
                }
                val loginResult = login.body()
                if (loginResult == null) {
                    tvEstadoServidor.text = getString(R.string.api_invalid_response)
                    return@launch
                }
                if (!loginResult.success) {
                    tvEstadoServidor.text = getString(R.string.api_login_rejected)
                    return@launch
                }

                val response = api.obtenerTareas(user.id)
                if (!response.isSuccessful) {
                    response.errorBody()?.close()
                    tvEstadoServidor.text = getString(R.string.api_tasks_http_error, response.code())
                    return@launch
                }
                val tasks = response.body()
                if (tasks == null) {
                    tvEstadoServidor.text = getString(R.string.api_invalid_response)
                    return@launch
                }
                if (tasks.isEmpty()) {
                    tvEstadoServidor.text = getString(R.string.api_empty_success, response.code())
                } else {
                    val preview = tasks.take(3).joinToString(" · ") { task ->
                        val state = task.estado?.takeIf { it.isNotBlank() }
                            ?: if (task.completed == true) "COMPLETADA" else "PENDIENTE"
                        "${task.title} ($state)"
                    }
                    tvEstadoServidor.text =
                        getString(R.string.api_success, response.code(), tasks.size, preview)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: IOException) {
                tvEstadoServidor.text = getString(R.string.api_connection_error)
            } catch (error: IllegalStateException) {
                tvEstadoServidor.text = getString(R.string.api_configuration_error)
            } catch (error: IllegalArgumentException) {
                tvEstadoServidor.text = getString(R.string.api_configuration_error)
            } catch (error: JsonParseException) {
                tvEstadoServidor.text = getString(R.string.api_invalid_response)
            } finally {
                if (!isDestroyed) {
                    btnConsultarServidor.isEnabled = true
                    pbConsultaServidor.visibility = View.GONE
                }
            }
        }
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
