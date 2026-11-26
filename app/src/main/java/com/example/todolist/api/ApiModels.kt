package com.example.todolist.api

data class UsuarioApi(
    val id: Int,
    val nombre: String,
    val correo: String
)

data class RegistroUsuarioRequest(
    val nombre: String,
    val correo: String,
    val contrasena: String
)

data class InicioSesionRequest(
    val correo: String,
    val contrasena: String
)

data class ActualizarUsuarioRequest(
    val nombre: String,
    val correo: String
)

data class SesionApiResponse(
    val usuario: UsuarioApi,
    val token: String
)

data class TareaApi(
    val id: Int,
    val titulo: String,
    val fechaHora: String,
    val completada: Boolean,
    val estado: String,
    val prioridad: String,
    val categoria: String
)

data class GuardarTareaRequest(
    val titulo: String,
    val fechaHora: String,
    val estado: String,
    val prioridad: String,
    val categoria: String
)

data class ErrorApiResponse(
    val codigo: String? = null,
    val mensaje: String? = null
)
