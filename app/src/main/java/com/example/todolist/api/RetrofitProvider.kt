package com.example.todolist.api

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object RetrofitProvider {
    // URL de ejemplo; reemplazarla cuando el servidor real esté disponible.
    private const val BASE_URL = "https://api.example.com/v1/"

    val service: TodoApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(TodoApiService::class.java)
    }
}
