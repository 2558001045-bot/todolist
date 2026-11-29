package com.example.todolist.api

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path

interface TodoApiService {
    @POST("users")
    suspend fun registrar(@Body request: RegistroUsuarioRequest): Response<UsuarioApi>

    @GET("users")
    suspend fun obtenerUsuarios(): Response<List<UsuarioApi>>

    @POST("auth/login")
    suspend fun iniciarSesion(@Body request: InicioSesionRequest): Response<InicioSesionResponse>

    @GET("users/{id}/tasks")
    suspend fun obtenerTareas(@Path("id") userId: String): Response<List<TareaApi>>

    @POST("tasks")
    suspend fun crearTarea(@Body request: GuardarTareaRequest): Response<TareaApi>

    @PATCH("tasks/{id}")
    suspend fun actualizarTarea(
        @Path("id") id: String,
        @Body request: GuardarTareaRequest
    ): Response<TareaApi>

    @DELETE("tasks/{id}")
    suspend fun eliminarTarea(@Path("id") id: String): Response<Unit>
}
