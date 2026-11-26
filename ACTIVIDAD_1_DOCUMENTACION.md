# Actividad 1: Administrador de preferencias

Esta guía describe el código implementado para la Actividad 1 en este proyecto Android. Incluye la ruta de cada archivo, los fragmentos utilizados y la función de cada parte.

## 1. Cómo se guardan las preferencias

La pantalla `ConfiguracionActivity` lee y cambia las preferencias mediante `AppSettingsRepository`. El repositorio las guarda en Preferences DataStore, que conserva los valores aunque se cierre la aplicación o se reinicie el dispositivo.

Las claves guardadas son:

| Clave en DataStore | Tipo | Valor predeterminado | Para qué sirve |
|---|---|---|---|
| `dark_mode` | Boolean | `false` | Seleccionar tema claro u oscuro |
| `notifications_enabled` | Boolean | `true` | Recordar si las notificaciones están activadas |
| `language` | String | `"es"` | Seleccionar español o inglés |
| `show_completed` | Boolean | `true` | Mostrar u ocultar tareas completadas |

El proyecto ya tenía la dependencia de DataStore en `app/build.gradle.kts`:

```kotlin
implementation(libs.androidx.datastore.preferences)
```

Por eso no fue necesario agregar una dependencia nueva.

## 2. Repositorio de preferencias

**Archivo:** `app/src/main/java/com/example/todolist/AppSettingsRepository.kt`

Este archivo define los valores iniciales, expone las preferencias como un `Flow` y contiene una función para guardar cada opción y otra para restablecerlas.

```kotlin
package com.example.todolist

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.appSettingsDataStore by preferencesDataStore(name = "app_settings")

data class AppSettings(
    val darkMode: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val language: String = DEFAULT_LANGUAGE,
    val showCompleted: Boolean = true
) {
    companion object {
        const val DEFAULT_LANGUAGE = "es"
    }
}

class AppSettingsRepository(context: Context) {
    private val appContext = context.applicationContext
    private val dataStore = appContext.appSettingsDataStore

    val settings: Flow<AppSettings> = dataStore.data.map { preferences ->
        AppSettings(
            darkMode = preferences[DARK_MODE] ?: LocalPreferences.isDarkMode(appContext),
            notificationsEnabled = preferences[NOTIFICATIONS_ENABLED] ?: true,
            language = preferences[LANGUAGE] ?: AppSettings.DEFAULT_LANGUAGE,
            showCompleted = preferences[SHOW_COMPLETED] ?: LocalPreferences.showCompleted(appContext)
        )
    }

    suspend fun setDarkMode(enabled: Boolean) {
        dataStore.edit { it[DARK_MODE] = enabled }
        LocalPreferences.setDarkMode(appContext, enabled)
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        dataStore.edit { it[NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setLanguage(language: String) {
        require(language == "es" || language == "en") { "Idioma no compatible: $language" }
        dataStore.edit { it[LANGUAGE] = language }
    }

    suspend fun setShowCompleted(enabled: Boolean) {
        dataStore.edit { it[SHOW_COMPLETED] = enabled }
        LocalPreferences.setShowCompleted(appContext, enabled)
    }

    suspend fun resetToDefaults() {
        dataStore.edit { it.clear() }
        LocalPreferences.resetSettingsCache(appContext)
    }

    private companion object {
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val LANGUAGE = stringPreferencesKey("language")
        val SHOW_COMPLETED = booleanPreferencesKey("show_completed")
    }
}
```

**Qué significa la parte principal:**

- `preferencesDataStore(name = "app_settings")` crea el almacén persistente de preferencias.
- `dataStore.data.map { ... }` convierte los valores guardados en un objeto `AppSettings` para que las pantallas puedan leerlos.
- `dataStore.edit { ... }` actualiza una preferencia. Cada interruptor llama a su función cuando cambia.
- `resetToDefaults()` elimina solo las preferencias de este DataStore y restablece la caché visual del tema/tareas. No borra la sesión ni la base de datos de tareas.

## 3. Pantalla de configuración y guardado automático

**Archivo:** `app/src/main/java/com/example/todolist/ConfiguracionActivity.kt`

Esta actividad conecta los controles del XML con el repositorio. Al abrir la pantalla, carga los valores guardados. Al cambiar una opción, la guarda sin esperar a pulsar un botón.

```kotlin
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
```

`lifecycleScope.launch` ejecuta las operaciones suspendidas de DataStore ligadas al ciclo de vida de la pantalla. `first()` obtiene el valor actual para rellenar los controles. `loadingSettings` evita tratar la carga inicial como si el usuario acabara de cambiar una opción.

## 4. XML de los controles

**Archivo:** `app/src/main/res/layout/activity_configuracion.xml`

El layout organiza la pantalla en tarjetas. Estos son los controles que la actividad busca por sus IDs:

```xml
<androidx.appcompat.widget.SwitchCompat
    android:id="@+id/switchModoOscuro"
    android:layout_width="wrap_content"
    android:layout_height="wrap_content"
    android:contentDescription="@string/settings_dark_mode" />

<androidx.appcompat.widget.SwitchCompat
    android:id="@+id/switchNotificaciones"
    android:layout_width="wrap_content"
    android:layout_height="wrap_content"
    android:contentDescription="@string/settings_notifications" />

<Spinner
    android:id="@+id/spinnerIdioma"
    android:layout_width="wrap_content"
    android:layout_height="wrap_content"
    android:contentDescription="@string/settings_language" />

<androidx.appcompat.widget.SwitchCompat
    android:id="@+id/switchMostrarCompletadas"
    android:layout_width="wrap_content"
    android:layout_height="wrap_content"
    android:contentDescription="@string/settings_show_completed" />

<com.google.android.material.button.MaterialButton
    android:id="@+id/btnRestablecerConfiguracion"
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:text="@string/settings_reset_defaults" />
```

El archivo también conserva la tarjeta de perfil, el botón de cerrar sesión y los contenedores Material Design para presentar los controles.

## 5. Sesión y caché del tema

**Archivo:** `app/src/main/java/com/example/todolist/LocalPreferences.kt`

Este archivo ya guardaba el correo y nombre de la sesión en SharedPreferences. Se conservó esa parte porque la app la usa para identificar al usuario en la pantalla de tareas. El botón de restablecer preferencias no llama a `clearSession`.

Los métodos relevantes son:

```kotlin
fun saveSession(context: Context, user: UsuarioEntity) {
    preferences(context).edit()
        .putString(KEY_EMAIL, user.correo)
        .putString(KEY_NAME, user.nombre)
        .apply()
}

fun clearSession(context: Context) {
    preferences(context).edit()
        .remove(KEY_EMAIL)
        .remove(KEY_NAME)
        .apply()
}

fun email(context: Context): String? =
    preferences(context).getString(KEY_EMAIL, null)

fun name(context: Context): String? =
    preferences(context).getString(KEY_NAME, null)

fun isDarkMode(context: Context): Boolean =
    preferences(context).getBoolean(KEY_DARK_MODE, false)

fun setDarkMode(context: Context, enabled: Boolean) {
    preferences(context).edit().putBoolean(KEY_DARK_MODE, enabled).apply()
    applyTheme(context)
}

fun applyTheme(context: Context) {
    AppCompatDelegate.setDefaultNightMode(
        if (isDarkMode(context)) AppCompatDelegate.MODE_NIGHT_YES
        else AppCompatDelegate.MODE_NIGHT_NO
    )
}

fun showCompleted(context: Context): Boolean =
    preferences(context).getBoolean(KEY_SHOW_COMPLETED, true)

fun setShowCompleted(context: Context, enabled: Boolean) {
    preferences(context).edit().putBoolean(KEY_SHOW_COMPLETED, enabled).apply()
}

fun resetSettingsCache(context: Context) {
    preferences(context).edit()
        .remove(KEY_DARK_MODE)
        .remove(KEY_SHOW_COMPLETED)
        .apply()
    applyTheme(context)
}
```

El tema y la visibilidad de tareas también se reflejan en SharedPreferences como caché local para que la app pueda leerlos inmediatamente al abrir una pantalla. DataStore es el almacenamiento que actualiza el repositorio para las preferencias de esta actividad.

## 6. Restaurar la sesión al abrir la app

**Archivo:** `app/src/main/java/com/example/todolist/MainActivity.kt`

La pantalla de inicio ahora comprueba si existe un correo de sesión. Si existe, abre las tareas; si se cerró sesión, deja visible el formulario de inicio de sesión.

```kotlin
LocalPreferences.applyTheme(this)
super.onCreate(savedInstanceState)
setContentView(R.layout.activity_main)

if (!LocalPreferences.email(this).isNullOrBlank()) {
    startActivity(Intent(this, TareasActivity::class.java))
    finish()
    return
}
```

Al cerrar sesión se eliminan el correo y el nombre guardados; el restablecimiento de preferencias no los elimina.

## 7. Aplicar el filtro de tareas desde DataStore

**Archivo:** `app/src/main/java/com/example/todolist/TareasActivity.kt`

La pantalla de tareas observa el `Flow` de preferencias. Cuando cambia `showCompleted`, actualiza el ViewModel para mostrar u ocultar las tareas completadas:

```kotlin
appSettingsRepository = AppSettingsRepository(this)

lifecycleScope.launch {
    appSettingsRepository.settings.collect { settings ->
        viewModel.definirVisibilidadCompletadas(settings.showCompleted)
    }
}
viewModel.iniciar(correoUsuario)
```

Así, la misma preferencia que se guarda desde Configuración controla el filtro real de la lista.

## 8. Textos en español e inglés

**Archivos:**

- `app/src/main/res/values/strings.xml`
- `app/src/main/res/values-en/strings.xml`

Android selecciona los textos del directorio `values-en` cuando el idioma de la aplicación es inglés. En español se usan los de `values`.

Ejemplo de `values/strings.xml`:

```xml
<resources>
    <string name="app_name">Lista de tareas</string>
    <string name="settings_title">Configuración</string>
    <string name="settings_section_preferences">PREFERENCIAS</string>
    <string name="settings_dark_mode">Modo oscuro</string>
    <string name="settings_notifications">Notificaciones</string>
    <string name="settings_language">Idioma</string>
    <string name="settings_section_tasks">TAREAS</string>
    <string name="settings_show_completed">Mostrar tareas completadas</string>
    <string name="settings_reset_defaults">Restablecer configuración</string>
    <string name="settings_logout">CERRAR SESIÓN</string>
    <string name="account_default">Mi cuenta</string>
    <string name="account_profile">Perfil de la cuenta</string>
    <string name="reset_settings_title">Restablecer configuración</string>
    <string name="reset_settings_message">Se restaurarán las preferencias predeterminadas. Tu sesión y tus tareas no se modificarán.</string>
    <string name="settings_save_error">No se pudo guardar la configuración.</string>
    <string-array name="settings_languages">
        <item>Español</item>
        <item>English</item>
    </string-array>
</resources>
```

En `values-en/strings.xml` se definen los mismos nombres con sus textos en inglés, por ejemplo `Settings`, `Dark mode`, `Notifications`, `Language` y `Reset settings`.

## 9. Cómo probar la actividad

1. Abre en Android Studio la carpeta `C:\Users\freef\OneDrive\Documentos\TodoList_AndroidStudio`.
2. Ejecuta la aplicación e inicia sesión.
3. Abre Configuración y cambia tema, notificaciones, idioma y visibilidad de tareas completadas.
4. Cierra y vuelve a abrir la app. Revisa que la sesión y las preferencias sigan guardadas.
5. Pulsa **Restablecer configuración** y confirma. Comprueba que se restauren las opciones predeterminadas y que permanezcan la sesión y las tareas.

En el entorno de desarrollo se ejecutaron `testDebugUnitTest` y `lintDebug`: las pruebas finalizaron correctamente y lint reportó cero errores. La pantalla no se probó en un dispositivo o emulador.

## 10. Límites actuales

- La opción **Notificaciones** guarda si el usuario las quiere activadas. La aplicación todavía no implementa el envío de notificaciones, así que el interruptor aún no activa ni bloquea notificaciones reales.
- El selector configura español e inglés, pero solo están traducidos el nombre de la app y los textos de configuración. Otras pantallas todavía contienen textos escritos directamente en español.
