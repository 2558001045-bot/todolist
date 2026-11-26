package com.example.todolist.api

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

interface TodoApiService {
    @POST("auth/register")
    suspend fun registrar(
        @Body request: RegistroUsuarioRequest
    ): Response<SesionApiResponse>

    @POST("auth/login")
    suspend fun iniciarSesion(
        @Body request: InicioSesionRequest
    ): Response<SesionApiResponse>

    @GET("users/me")
    suspend fun obtenerUsuario(
        @Header("Authorization") authorization: String
    ): Response<UsuarioApi>

    @PUT("users/me")
    suspend fun actualizarUsuario(
        @Header("Authorization") authorization: String,
        @Body request: ActualizarUsuarioRequest
    ): Response<UsuarioApi>

    @DELETE("users/me")
    suspend fun eliminarUsuario(
        @Header("Authorization") authorization: String
    ): Response<Unit>

    @GET("tasks")
    suspend fun obtenerTareas(
        @Header("Authorization") authorization: String
    ): Response<List<TareaApi>>

    @POST("tasks")
    suspend fun crearTarea(
        @Header("Authorization") authorization: String,
        @Body request: GuardarTareaRequest
    ): Response<TareaApi>

    @PUT("tasks/{id}")
    suspend fun actualizarTarea(
        @Header("Authorization") authorization: String,
        @Path("id") id: Int,
        @Body request: GuardarTareaRequest
    ): Response<TareaApi>

    @DELETE("tasks/{id}")
    suspend fun eliminarTarea(
        @Header("Authorization") authorization: String,
        @Path("id") id: Int
    ): Response<Unit>
}
