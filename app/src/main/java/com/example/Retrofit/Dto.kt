package com.example.Retrofit


import com.example.repository.models.RangoEtario
import com.example.repository.models.RolUsuario
import com.example.repository.models.TipoFlujo
import com.example.repository.models.TipoMovimiento
import com.example.repository.models.Usuario

/*
 * Moldes (DTO) de lo que viaja por la API. Coinciden campo por campo con los records del
 * backend (LoginRequest, RegistroUsuarioRequest, UsuarioResponse, RegistroFlujoRequest,
 * MovimientoRequest/Response). Así no se envían ids de Room ni contraseñas vacías.
 */

data class LoginRemoto(val email: String, val password: String)

data class RegistroUsuarioRemoto(
    val nombre: String,
    val email: String,
    val password: String,
    val rol: RolUsuario,
    val tipoCliente: TipoFlujo?,
    val rangoEtario: RangoEtario,
    val fotoPerfilUri: String? = null
)

/** Respuesta del servidor: nunca trae la contraseña. */
data class UsuarioRemoto(
    val id: Int,
    val nombre: String,
    val email: String,
    val rol: RolUsuario,
    val tipoCliente: TipoFlujo?,
    val rangoEtario: RangoEtario?,
    val fotoPerfilUri: String?
) {
    /** El id local pasa a ser el del servidor, así los movimientos apuntan al mismo usuario. */
    fun aLocal(passwordPlano: String, fotoLocal: String? = null) = Usuario(
        id = id,
        nombre = nombre,
        email = email,
        password = passwordPlano,
        rol = rol,
        tipoCliente = tipoCliente,
        rangoEtario = rangoEtario ?: RangoEtario.SIN_DATO,
        fotoPerfilUri = fotoLocal ?: fotoPerfilUri
    )
}

data class RegistroFlujoRemoto(
    val accesoId: Int,
    val fechaHora: Long,
    val tipoFlujo: TipoFlujo,
    val rangoEtario: RangoEtario,
    val cantidad: Int,
    val fotoUri: String? = null,
    val usuarioId: Int? = null
)

/** Sirve para enviar (id = null) y para leer la respuesta del servidor. */
data class MovimientoRemoto(
    val id: Long? = null,
    val usuarioId: Int,
    val accesoId: Int,
    val tipoMovimiento: TipoMovimiento,
    val motivo: TipoFlujo,
    val fechaHora: Long? = null
)
