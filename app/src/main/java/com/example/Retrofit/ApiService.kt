package com.example.Retrofit

import com.example.Retrofit.Usuarios
import com.example.repository.models.Usuario
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path

//interface Es un contrato que indica qué métodos debe implementar una clase
// sin definir cómo funcionan por dentro
//funcion : Es un bloque de código reutilizable con un nombre que realiza una tarea específica,
// puede recibir datos de entrada (parámetros) y devolver un resultado
// suspend es la base de las corrutinas en Kotlin y sirve para ejecutar operaciones lentas
//// suspend fun Esta función puede pausarse mientras espera la respuesta del servidor
interface ApiService {
        @GET("users/{user}")
        suspend fun obtenerUsuario(@Path("user") user: String): Response<Usuarios>
}