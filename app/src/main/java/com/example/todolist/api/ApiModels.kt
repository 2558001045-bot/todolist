package com.example.todolist.api

data class UsuarioApi(
    val id: String,
    val name: String,
    val email: String,
    val photoUrl: String? = null
)

data class RegistroUsuarioRequest(
    val name: String,
    val email: String,
    val password: String,
    val photoUrl: String = ""
)

data class InicioSesionRequest(
    val name: String,
    val password: String
)

data class InicioSesionResponse(
    val success: Boolean,
    val access: String? = null
)

typealias InicioSesionApiResponse = InicioSesionResponse

data class TareaApi(
    val id: String,
    val title: String,
    val userId: String,
    val description: String? = null,
    val completed: Boolean? = null,
    val fechaHora: String? = null,
    val estado: String? = null,
    val prioridad: String? = null,
    val categoria: String? = null
)

data class GuardarTareaRequest(
    val title: String,
    val userId: String? = null,
    val description: String? = null,
    val completed: Boolean? = null,
    val fechaHora: String? = null,
    val estado: String? = null,
    val prioridad: String? = null,
    val categoria: String? = null
)
