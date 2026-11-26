package com.example.todolist.api

import retrofit2.Response

class TodoApiRepository(
    private val service: TodoApiService = RetrofitProvider.service
) {
    suspend fun registrar(request: RegistroUsuarioRequest): Response<SesionApiResponse> =
        service.registrar(request)

    suspend fun iniciarSesion(request: InicioSesionRequest): Response<SesionApiResponse> =
        service.iniciarSesion(request)

    suspend fun obtenerUsuario(token: String): Response<UsuarioApi> =
        service.obtenerUsuario(token.bearer())

    suspend fun actualizarUsuario(
        token: String,
        request: ActualizarUsuarioRequest
    ): Response<UsuarioApi> = service.actualizarUsuario(token.bearer(), request)

    suspend fun eliminarUsuario(token: String): Response<Unit> =
        service.eliminarUsuario(token.bearer())

    suspend fun obtenerTareas(token: String): Response<List<TareaApi>> =
        service.obtenerTareas(token.bearer())

    suspend fun crearTarea(
        token: String,
        request: GuardarTareaRequest
    ): Response<TareaApi> = service.crearTarea(token.bearer(), request)

    suspend fun actualizarTarea(
        token: String,
        id: Int,
        request: GuardarTareaRequest
    ): Response<TareaApi> = service.actualizarTarea(token.bearer(), id, request)

    suspend fun eliminarTarea(token: String, id: Int): Response<Unit> =
        service.eliminarTarea(token.bearer(), id)

    private fun String.bearer(): String {
        require(isNotBlank()) { "El token de sesión no puede estar vacío." }
        return "Bearer $this"
    }
}
