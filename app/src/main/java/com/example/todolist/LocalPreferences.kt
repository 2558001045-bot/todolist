package com.example.todolist

import android.content.Context
import android.util.Base64
import androidx.appcompat.app.AppCompatDelegate

object LocalPreferences {
    private const val PREFERENCES = "preferencias_todolist"
    private const val KEY_EMAIL = "correo_sesion"
    private const val KEY_NAME = "nombre_sesion"
    private const val KEY_USER_ID = "id_usuario_servidor"
    private const val KEY_DARK_MODE = "modo_oscuro"
    private const val KEY_SHOW_COMPLETED = "mostrar_completadas"

    fun saveSession(context: Context, email: String, name: String, userId: String) {
        preferences(context).edit()
            .putString(KEY_EMAIL, email)
            .putString(KEY_NAME, name)
            .putString(KEY_USER_ID, userId)
            .apply()
    }

    fun clearSession(context: Context) {
        preferences(context).edit()
            .remove(KEY_EMAIL)
            .remove(KEY_NAME)
            .remove(KEY_USER_ID)
            .apply()
    }

    fun email(context: Context): String? =
        preferences(context).getString(KEY_EMAIL, null)

    fun name(context: Context): String? =
        preferences(context).getString(KEY_NAME, null)

    fun userId(context: Context): String? =
        preferences(context).getString(KEY_USER_ID, null)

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

    private fun preferences(context: Context) =
        context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
}
