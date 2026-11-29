package com.example.todolist.api

import org.json.JSONObject
import retrofit2.Response
import java.io.IOException

class ApiHttpException(message: String) : Exception(message)

class TodoApiRepository(
    private val service: TodoApiService = RetrofitProvider.service
) {
    suspend fun registrar(request: RegistroUsuarioRequest): UsuarioApi =
        networkCall { service.registrar(request).requiredBody() }

    suspend fun obtenerUsuarios(): List<UsuarioApi> =
        networkCall { service.obtenerUsuarios().requiredBody() }

    suspend fun iniciarSesion(request: InicioSesionRequest): InicioSesionResponse =
        networkCall { service.iniciarSesion(request).requiredBody() }

    suspend fun obtenerTareas(userId: String): List<TareaApi> =
        networkCall { service.obtenerTareas(userId).requiredBody() }

    suspend fun crearTarea(request: GuardarTareaRequest): TareaApi =
        networkCall { service.crearTarea(request).requiredBody() }

    suspend fun actualizarTarea(id: String, request: GuardarTareaRequest): TareaApi =
        networkCall { service.actualizarTarea(id, request).requiredBody() }

    suspend fun eliminarTarea(id: String) {
        networkCall { service.eliminarTarea(id).requireSuccess() }
    }

    private fun <T> Response<T>.requiredBody(): T {
        requireSuccess()
        return body() ?: throw ApiHttpException("El servidor devolvió una respuesta vacía.")
    }

    private fun Response<*>.requireSuccess() {
        if (isSuccessful) return
        val errorText = errorBody()?.string().orEmpty()
        val message = runCatching {
            val json = JSONObject(errorText)
            json.optString("message").takeIf(String::isNotBlank)
                ?: json.optString("error").takeIf(String::isNotBlank)
        }.getOrNull()
        throw ApiHttpException(
            message ?: errorText.takeIf(String::isNotBlank)
            ?: "El servidor respondió con el código HTTP ${code()}."
        )
    }

    private suspend fun <T> networkCall(call: suspend () -> T): T = try {
        call()
    } catch (error: ApiHttpException) {
        throw error
    } catch (error: IOException) {
        throw IOException(
            "No se pudo conectar con el servidor. Verifica la conexión y vuelve a intentarlo.",
            error
        )
    }
}
