
package com.example.Retrofit

import com.example.Retrofit.Usuarios
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
//interface Es un contrato que indica qué métodos debe implementar una clase
// sin definir cómo funcionan por dentro
//funcion : Es un bloque de código reutilizable con un nombre que realiza una tarea específica,
// puede recibir datos de entrada (parámetros) y devolver un resultado
// suspend es la base de las corrutinas en Kotlin y sirve para ejecutar operaciones lentas
//// suspend fun Esta función puede pausarse mientras espera la respuesta del servidor
// interface: Es un contrato que indica qué métodos debe implementar una clase
// sin definir cómo funcionan por dentro.
// suspend fun: Esta función puede pausarse mientras espera la respuesta del servidor.
interface ApiService {

        // GET: Obtener todos los usuarios (lista)
        @GET("users")
        suspend fun obtenerUsuarios(): Response<List<Usuarios>>

        // GET: Obtener un usuario específico por su identificador
        @GET("users/{user}")
        suspend fun obtenerUsuario(@Path("user") user: String): Response<Usuarios>

        // POST: Crear o registrar un nuevo usuario enviando sus datos en el cuerpo (Body)
        @POST("users")
        suspend fun crearUsuario(@Body usuario: Usuarios): Response<Usuarios>

        // PUT: Actualizar todos los datos de un usuario existente
        @PUT("users/{user}")
        suspend fun actualizarUsuario(
                @Path("user") user: String,
                @Body usuario: Usuarios
        ): Response<Usuarios>

        // PATCH: Actualizar solo algunos campos de un usuario existente
        @PATCH("users/{user}")
        suspend fun actualizarUsuarioParcial(
                @Path("user") user: String,
                @Body usuario: Usuarios
        ): Response<Usuarios>

        // DELETE: Eliminar un usuario existente (Response<Unit> porque no devuelve cuerpo)
        @DELETE("users/{user}")
        suspend fun eliminarUsuario(@Path("user") user: String): Response<Unit>
}

