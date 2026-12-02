package com.example.Retrofit

import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object RetrofitClient {

   // https://vscproyectoprueba3.onrender.com/api/usuarios
    //https://vscproyectoprueba3.onrender.com/api/movimientos
    //https://vscproyectoprueba3.onrender.com/api/accesos
    //https://vscproyectoprueba3.onrender.com/api/flujos
    //https://vscproyectoprueba3.onrender.com/api/accesos/1
    // URL exacta de Render conexion con backend
    //retrofit app que consume microservicios
    //libreria de codigo abierto que sirve para conectarse con una api(backend)
    //conecta la peticion http y transforma la respuesta en json o xml
    // y lo transforma a un objeto kotlin
    private const val BASE_URL = "https://vscproyectoprueba3.onrender.com/"

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    val instance: ApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)
    }
}