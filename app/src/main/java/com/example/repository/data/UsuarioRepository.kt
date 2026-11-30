package com.example.repository.data
import android.database.sqlite.SQLiteConstraintException
import android.util.Log
import androidx.room.withTransaction
import com.example.Retrofit.LoginRemoto
import com.example.Retrofit.RegistroUsuarioRemoto
import com.example.Retrofit.RetrofitClient
import com.example.repository.models.Usuario
import kotlinx.coroutines.flow.Flow

/**
 * Fuente de datos de usuarios (login, registro de clientes y perfil).
 * Room sigue siendo la copia local (funciona sin internet); la API en Render es la fuente principal
 * para iniciar sesión y registrar cuentas.
 */
class UsuarioRepository(private val db: AppDatabase) {

    private val usuarioDao = db.usuarioDao()

    /**
     * 1) Intenta el login en la API (POST /api/usuarios/login) y deja la cuenta copiada en Room
     *    con el MISMO id que tiene en el servidor.
     * 2) Si no hay conexión o el servidor no la conoce (ej. se reinició), usa la cuenta guardada en Room.
     */
    suspend fun login(email: String, password: String): Usuario? {
        try {
            val respuesta = RetrofitClient.instance.login(LoginRemoto(email, password))
            val remoto = respuesta.body()
            if (respuesta.isSuccessful && remoto != null) {
                return guardarLocal(remoto.aLocal(password))
            }
            Log.w(TAG, "login API: ${respuesta.code()} ${respuesta.errorBody()?.string()}")
        } catch (e: Exception) {
            Log.w(TAG, "login sin servidor, se usa Room: ${e.message}")
        }
        return usuarioDao.login(email, password)
    }

    /** Copia/actualiza en Room la cuenta que devolvió el servidor (conserva la foto local). */
    private suspend fun guardarLocal(remoto: Usuario): Usuario {
        val porEmail = usuarioDao.getByEmail(remoto.email)
        val conFoto = remoto.copy(fotoPerfilUri = porEmail?.fotoPerfilUri ?: remoto.fotoPerfilUri)
        when {
            porEmail == null -> usuarioDao.insert(conFoto)
            porEmail.id == conFoto.id -> usuarioDao.update(conFoto)
            else -> db.withTransaction { // cuenta local antigua con otro id: se re-crea con el id del servidor
                usuarioDao.deleteById(porEmail.id)
                usuarioDao.insert(conFoto)
            }
        }
        return conFoto
    }

    fun observar(id: Int): Flow<Usuario?> = usuarioDao.observarPorId(id)

    suspend fun obtener(id: Int): Usuario? = usuarioDao.getById(id)

    /** Lanza SQLiteConstraintException si el email ya existe (solo local). */
    suspend fun crear(usuario: Usuario): Long = usuarioDao.insert(usuario)

    /**
     * Registro: primero el servidor (POST /api/usuarios/registro) y luego Room con el id del servidor.
     * Si no hay internet queda solo en el teléfono (con id local).
     * Lanza SQLiteConstraintException si el email ya existe (en Room o en el servidor).
     */
    suspend fun registrar(nuevo: Usuario): Long {
        if (usuarioDao.getByEmail(nuevo.email) != null) {
            throw SQLiteConstraintException("Email duplicado")
        }
        var aGuardar = nuevo
        try {
            val respuesta = RetrofitClient.instance.registrarUsuario(
                RegistroUsuarioRemoto(
                    nombre = nuevo.nombre,
                    email = nuevo.email,
                    password = nuevo.password,
                    rol = nuevo.rol,
                    tipoCliente = nuevo.tipoCliente,
                    rangoEtario = nuevo.rangoEtario,
                    fotoPerfilUri = null // la ruta de la foto es del teléfono
                )
            )
            val remoto = respuesta.body()
            when {
                respuesta.code() == 409 -> throw SQLiteConstraintException("Email duplicado en el servidor")
                respuesta.isSuccessful && remoto != null -> {
                    aGuardar = nuevo.copy(id = remoto.id)
                    Log.d(TAG, "Usuario registrado en el servidor: ${nuevo.email} (id ${remoto.id})")
                }
                else -> Log.e(TAG, "registro: ${respuesta.code()} ${respuesta.errorBody()?.string()}")
            }
        } catch (e: SQLiteConstraintException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "registro sin conexión, solo local: ${e.message}")
        }
        return usuarioDao.insert(aGuardar)
    }

    suspend fun actualizar(usuario: Usuario) = usuarioDao.update(usuario)

    suspend fun actualizarFoto(id: Int, uri: String?) = usuarioDao.actualizarFoto(id, uri)
    private companion object {
        const val TAG = "API_USUARIOS"
    }
}


