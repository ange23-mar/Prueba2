package com.example.Retrofit

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
// instancia concreta creada a partir de una clase, con valores reales en memoria
object RetrofitClient {
    private const val BASE_URL = "https://api.github.com/"

    val instance: ApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)
    }
}