package com.example.repository.data

import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.Retrofit.ApiService
import com.example.Retrofit.LoginRemoto
import com.example.Retrofit.RegistroUsuarioRemoto
import com.example.Retrofit.RetrofitClient
import com.example.Retrofit.UsuarioRemoto
import com.example.repository.models.RangoEtario
import com.example.repository.models.RolUsuario
import com.example.repository.models.TipoFlujo
import com.example.repository.models.Usuario
import com.example.testutil.Fixtures
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.slot
import io.mockk.unmockkAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import retrofit2.Response
import java.io.IOException

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class UsuarioRepositoryTest {

    private lateinit var db: AppDatabase
    private lateinit var repository: UsuarioRepository
    private val api: ApiService = mockk()

    private fun remotoDe(u: Usuario, id: Int = u.id) = UsuarioRemoto(
        id = id,
        nombre = u.nombre,
        email = u.email,
        rol = u.rol,
        tipoCliente = u.tipoCliente,
        rangoEtario = u.rangoEtario,
        fotoPerfilUri = null
    )

    private fun <T> errorHttp(codigo: Int): Response<T> = Response.error(codigo, "".toResponseBody(null))

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = UsuarioRepository(db)

        mockkObject(RetrofitClient)
        every { RetrofitClient.instance } returns api
    }

    @After
    fun tearDown() {
        db.close()
        unmockkAll()
    }

    // ---------- login ----------

    @Test
    fun `login con la API guarda la cuenta en Room con el id del servidor`() = runBlocking<Unit> {
        coEvery { api.login(LoginRemoto(Fixtures.cliente.email, "cliente123")) } returns
            Response.success(remotoDe(Fixtures.cliente, id = 40))

        val usuario = repository.login(Fixtures.cliente.email, "cliente123")

        assertEquals(40, usuario?.id)
        assertEquals("cliente123", usuario?.password) // el servidor no la devuelve; se guarda la ingresada
        assertEquals(usuario, repository.obtener(40))
    }

    @Test
    fun `login con la API actualiza la cuenta local sin perder la foto`() = runBlocking<Unit> {
        db.usuarioDao().insert(Fixtures.cliente.copy(id = 7, fotoPerfilUri = "file:///foto.jpg"))
        coEvery { api.login(any()) } returns
            Response.success(remotoDe(Fixtures.cliente.copy(nombre = "Nombre Nuevo"), id = 40))

        val usuario = repository.login(Fixtures.cliente.email, "cliente123")

        assertEquals(40, usuario?.id)
        assertEquals("file:///foto.jpg", usuario?.fotoPerfilUri)
        assertNull(repository.obtener(7))                       // la cuenta con id antiguo se reemplaza
        assertEquals("Nombre Nuevo", repository.obtener(40)?.nombre)
    }

    @Test
    fun `login usa Room si la API responde 401`() = runBlocking<Unit> {
        db.usuarioDao().insert(Fixtures.cliente)
        coEvery { api.login(any()) } returns errorHttp(401)

        assertEquals(Fixtures.cliente, repository.login(Fixtures.cliente.email, Fixtures.cliente.password))
    }

    @Test
    fun `login usa Room si no hay conexion`() = runBlocking<Unit> {
        db.usuarioDao().insert(Fixtures.admin)
        coEvery { api.login(any()) } throws IOException("sin red")

        assertEquals(Fixtures.admin, repository.login(Fixtures.admin.email, Fixtures.admin.password))
    }

    @Test
    fun `login con contrasena incorrecta devuelve null`() = runBlocking<Unit> {
        db.usuarioDao().insert(Fixtures.admin)
        coEvery { api.login(any()) } throws IOException("sin red")

        assertNull(repository.login(Fixtures.admin.email, "otra"))
    }

    // ---------- registrar ----------

    private val nuevo = Usuario(
        nombre = "Ana Pérez",
        email = "ana@mail.cl",
        password = "secreta1",
        rol = RolUsuario.CLIENTE,
        tipoCliente = TipoFlujo.TRANSITO,
        rangoEtario = RangoEtario.ADULTO_18_29
    )

    @Test
    fun `registrar envia el usuario al servidor y lo guarda con el id remoto`() = runBlocking<Unit> {
        val enviado = slot<RegistroUsuarioRemoto>()
        coEvery { api.registrarUsuario(capture(enviado)) } returns Response.success(remotoDe(nuevo, id = 77))

        val id = repository.registrar(nuevo)

        assertEquals(77L, id)
        assertEquals(nuevo.copy(id = 77), repository.obtener(77))
        assertEquals("ana@mail.cl", enviado.captured.email)
        assertNull(enviado.captured.fotoPerfilUri) // la foto local no viaja al servidor
    }

    @Test
    fun `registrar sin conexion guarda solo en Room`() = runBlocking<Unit> {
        coEvery { api.registrarUsuario(any()) } throws IOException("sin red")

        val id = repository.registrar(nuevo)

        assertNotNull(repository.obtener(id.toInt()))
    }

    @Test
    fun `registrar con email duplicado local lanza excepcion sin llamar a la API`() = runBlocking<Unit> {
        db.usuarioDao().insert(nuevo)

        try {
            repository.registrar(nuevo.copy(nombre = "Otra"))
            fail("Se esperaba SQLiteConstraintException")
        } catch (e: SQLiteConstraintException) {
            // esperado
        }
        coVerify(exactly = 0) { api.registrarUsuario(any()) }
    }

    @Test
    fun `registrar con 409 del servidor lanza excepcion y no guarda`() = runBlocking<Unit> {
        coEvery { api.registrarUsuario(any()) } returns errorHttp(409)

        try {
            repository.registrar(nuevo)
            fail("Se esperaba SQLiteConstraintException")
        } catch (e: SQLiteConstraintException) {
            // esperado
        }
        assertNull(db.usuarioDao().getByEmail(nuevo.email))
    }

    // ---------- perfil ----------

    @Test
    fun `actualizarFoto se refleja en observar`() = runBlocking<Unit> {
        db.usuarioDao().insert(Fixtures.cliente)

        repository.actualizarFoto(Fixtures.cliente.id, "file:///nueva.jpg")

        assertEquals("file:///nueva.jpg", repository.observar(Fixtures.cliente.id).first()?.fotoPerfilUri)
    }

    @Test
    fun `actualizar modifica los datos del usuario`() = runBlocking<Unit> {
        db.usuarioDao().insert(Fixtures.cliente)

        repository.actualizar(Fixtures.cliente.copy(tipoCliente = TipoFlujo.TRANSITO))

        assertEquals(TipoFlujo.TRANSITO, repository.obtener(Fixtures.cliente.id)?.tipoCliente)
    }

    @Test
    fun `crear lanza excepcion si el email ya existe`() = runBlocking<Unit> {
        repository.crear(Fixtures.cliente)
        try {
            repository.crear(Fixtures.cliente.copy(id = 0))
            fail("Se esperaba SQLiteConstraintException")
        } catch (e: SQLiteConstraintException) {
            // esperado: índice único en email
        }
    }
}
