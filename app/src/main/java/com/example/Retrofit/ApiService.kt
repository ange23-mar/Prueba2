package com.example.Retrofit

import com.example.repository.models.Acceso
import com.example.repository.models.RegistroFlujo
import com.example.repository.models.Usuario
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface ApiService {

        // ==================== USUARIOS (/api/usuarios) ====================

        @POST("api/usuarios/registro")
        suspend fun registrarUsuario(@Body usuario: Usuario): Response<Usuario>

        @POST("api/usuarios/login")
        suspend fun login(@Body usuario: Usuario): Response<Usuario>

        @GET("api/usuarios/{id}")
        suspend fun obtenerUsuario(@Path("id") id: Int): Response<Usuario>


        // ==================== ACCESOS (/api/accesos) ====================

        @GET("api/accesos")
        suspend fun listarAccesos(): Response<List<Acceso>>

        @GET("api/accesos/{id}")
        suspend fun obtenerAcceso(@Path("id") id: Int): Response<Acceso>

        @POST("api/accesos")
        suspend fun crearAcceso(@Body acceso: Acceso): Response<Acceso>

        @PUT("api/accesos/{id}")
        suspend fun actualizarAcceso(
                @Path("id") id: Int,
                @Body acceso: Acceso
        ): Response<Acceso>

        @DELETE("api/accesos/{id}")
        suspend fun eliminarAcceso(@Path("id") id: Int): Response<Unit>


        // ==================== REGISTRO DE FLUJO (/api/flujos) ====================

        @GET("api/flujos")
        suspend fun listarFlujos(@Query("desde") desde: Long = 0): Response<List<RegistroFlujo>>

        @POST("api/flujos")
        suspend fun crearFlujo(@Body flujo: RegistroFlujo): Response<RegistroFlujo>

        @DELETE("api/flujos/{id}")
        suspend fun eliminarFlujo(@Path("id") id: Long): Response<Unit>
}