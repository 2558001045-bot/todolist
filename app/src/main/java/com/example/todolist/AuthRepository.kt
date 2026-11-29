package com.example.todolist

import android.os.Handler
import android.os.Looper
import android.util.Patterns
import com.example.todolist.api.InicioSesionRequest
import com.example.todolist.api.RegistroUsuarioRequest
import com.example.todolist.api.TodoApiRepository
import com.example.todolist.api.UsuarioApi
import java.io.IOException
import java.util.Locale
import java.util.concurrent.Executors
import kotlinx.coroutines.runBlocking

class AuthRepository(
    private val api: TodoApiRepository = TodoApiRepository()
) {
    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())

    fun autenticar(
        correo: String,
        password: CharArray,
        callback: (Result<UsuarioApi>) -> Unit
    ) {
        executor.execute {
            val result = try {
                captureResult {
                    val email = normalizarCorreo(correo)
                    require(Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                        "Ingresa un correo válido."
                    }
                    require(password.isNotEmpty() && password.size <= 128) {
                        "La contraseña no es válida."
                    }
                    runBlocking {
                        val user = api.obtenerUsuarios().singleOrNull {
                            it.email.trim().equals(email, ignoreCase = true)
                        } ?: throw IOException("Correo o contraseña incorrectos.")
                        val login = api.iniciarSesion(
                            InicioSesionRequest(name = user.name, password = String(password))
                        )
                        if (!login.success) throw IOException("Correo o contraseña incorrectos.")
                        user
                    }
                }
            } finally {
                password.fill('\u0000')
            }
            mainHandler.post { callback(result) }
        }
    }

    fun registrar(
        nombre: String,
        correo: String,
        password: CharArray,
        callback: (Result<UsuarioApi>) -> Unit
    ) {
        executor.execute {
            val result = try {
                captureResult {
                    val name = nombre.trim()
                    val email = normalizarCorreo(correo)
                    require(name.isNotBlank()) { "Escribe tu nombre." }
                    require(name.length <= 80) { "El nombre no puede superar 80 caracteres." }
                    require(Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                        "Ingresa un correo válido."
                    }
                    require(password.size >= 8) { "La contraseña debe tener al menos 8 caracteres." }
                    require(password.size <= 128) { "La contraseña no puede superar 128 caracteres." }
                    runBlocking {
                        api.registrar(
                            RegistroUsuarioRequest(
                                name = name,
                                email = email,
                                password = String(password)
                            )
                        )
                    }
                }
            } finally {
                password.fill('\u0000')
            }
            mainHandler.post { callback(result) }
        }
    }

    fun close() {
        executor.shutdown()
    }

    private fun normalizarCorreo(correo: String) = correo.trim().lowercase(Locale.ROOT)
}
