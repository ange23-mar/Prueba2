package com.example.Retrofit

import com.example.repository.models.Acceso
import com.example.repository.models.RegistroFlujo
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface ApiService {

        // ==================== USUARIOS https://vscproyectoprueba3.onrender.com/api/usuarios ====================

        @GET("api/usuarios")
        suspend fun listarUsuarios(): Response<List<UsuarioRemoto>>

        @GET("api/usuarios/{id}")
        suspend fun obtenerUsuario(@Path("id") id: Int): Response<UsuarioRemoto>

        // POST: Registrar usuario nuevo (201 = creado, 409 = el email ya existe)
        @POST("api/usuarios/registro")
        suspend fun registrarUsuario(@Body usuario: RegistroUsuarioRemoto): Response<UsuarioRemoto>

        // POST: Iniciar sesión (401 = credenciales inválidas)
        @POST("api/usuarios/login")
        suspend fun login(@Body credenciales: LoginRemoto): Response<UsuarioRemoto>


        // ==================== ACCESOS https://vscproyectoprueba3.onrender.com/api/accesos ====================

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


        // ==================== FLUJOS https://vscproyectoprueba3.onrender.com/api/flujos ====================

        @GET("api/flujos")
        suspend fun listarFlujos(@Query("desde") desde: Long = 0): Response<List<RegistroFlujo>>

        @POST("api/flujos")
        suspend fun crearFlujo(@Body flujo: RegistroFlujoRemoto): Response<RegistroFlujo>

        @DELETE("api/flujos/{id}")
        suspend fun eliminarFlujo(@Path("id") id: Long): Response<Unit>


        // ==================== MOVIMIENTOS (ingreso / salida) https://vscproyectoprueba3.onrender.com/api/movimientos ====================

        // Un INGRESO además crea solo un registro en /api/flujos (lo hace el servidor).
        @POST("api/movimientos")
        suspend fun crearMovimiento(@Body movimiento: MovimientoRemoto): Response<MovimientoRemoto>

        @GET("api/movimientos")
        suspend fun listarMovimientos(
                @Query("desde") desde: Long = 0,
                @Query("usuarioId") usuarioId: Int? = null
        ): Response<List<MovimientoRemoto>>
}
