package com.example.repository.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.Retrofit.ApiService
import com.example.Retrofit.MovimientoRemoto
import com.example.Retrofit.RetrofitClient
import com.example.repository.models.Acceso
import com.example.repository.models.MovimientoCliente
import com.example.repository.models.RangoEtario
import com.example.repository.models.RegistroConteo
import com.example.repository.models.RegistroFlujo
import com.example.repository.models.TipoFlujo
import com.example.repository.models.TipoMovimiento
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
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import retrofit2.Response
import java.io.IOException

/**
 * Pruebas del ConteoRepository contra una base Room EN MEMORIA (SQLite real vía Robolectric).
 * La API de Render se reemplaza por un mock, así las pruebas no dependen de internet.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ConteoRepositoryTest {

    private lateinit var db: AppDatabase
    private lateinit var repository: ConteoRepository
    private val api: ApiService = mockk()

    @Before
    fun setUp() = runBlocking<Unit> {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = ConteoRepository(db)

        mockkObject(RetrofitClient)
        every { RetrofitClient.instance } returns api

        db.accesoDao().insertAcceso(Fixtures.acceso1)
        db.accesoDao().insertAcceso(Fixtures.acceso2)
        db.usuarioDao().insert(Fixtures.admin)
        db.usuarioDao().insert(Fixtures.cliente)

    }

    @After
    fun tearDown() {
        db.close()
        unmockkAll()
    }

    private val clienteId get() = Fixtures.cliente.id

    // ---------- registrarMovimiento ----------

    @Test
    fun `un INGRESO guarda el movimiento, suma al conteo y clasifica el flujo`() = runBlocking<Unit> {
        val error = repository.registrarMovimiento(clienteId, 1, TipoMovimiento.INGRESO, TipoFlujo.TRANSITO, ahora = 1_000L)

        assertNull(error)
        val historial = repository.historialCliente(clienteId).first()
        assertEquals(1, historial.size)
        assertEquals(TipoMovimiento.INGRESO, historial[0].tipoMovimiento)

        assertEquals(listOf(1 to 1), repository.totalesConteo(0).first().map { it.accesoId to it.total })

        val flujo = repository.flujos(0).first().single()
        assertEquals(TipoFlujo.TRANSITO, flujo.tipoFlujo)
        assertEquals(RangoEtario.ADULTO_30_44, flujo.rangoEtario) // se copia del perfil del cliente
        assertEquals(clienteId, flujo.usuarioId)
        assertEquals(1, flujo.cantidad)
    }

    @Test
    fun `no permite dos INGRESOS seguidos`() = runBlocking<Unit> {
        repository.registrarMovimiento(clienteId, 1, TipoMovimiento.INGRESO, TipoFlujo.COMPRA, 1L)
        val error = repository.registrarMovimiento(clienteId, 2, TipoMovimiento.INGRESO, TipoFlujo.COMPRA, 2L)

        assertEquals("Ya tienes un ingreso abierto. Marca tu salida primero.", error)
        assertEquals(1, repository.historialCliente(clienteId).first().size)
    }

    @Test
    fun `no permite SALIDA sin un INGRESO previo`() = runBlocking<Unit> {
        val error = repository.registrarMovimiento(clienteId, 1, TipoMovimiento.SALIDA, TipoFlujo.COMPRA, 1L)

        assertEquals("No tienes un ingreso registrado. Marca tu ingreso primero.", error)
        assertTrue(repository.historialCliente(clienteId).first().isEmpty())
    }

    @Test
    fun `la SALIDA cierra la visita sin sumar ingresos`() = runBlocking<Unit> {
        repository.registrarMovimiento(clienteId, 1, TipoMovimiento.INGRESO, TipoFlujo.COMPRA, 1L)
        val error = repository.registrarMovimiento(clienteId, 1, TipoMovimiento.SALIDA, TipoFlujo.COMPRA, 2L)

        assertNull(error)
        assertEquals(2, repository.historialCliente(clienteId).first().size)
        assertEquals(1, db.registroConteoDao().contar())
        assertEquals(1, repository.flujos(0).first().size)
    }

    @Test
    fun `un administrador no puede registrar movimientos`() = runBlocking<Unit> {
        val error = repository.registrarMovimiento(Fixtures.admin.id, 1, TipoMovimiento.INGRESO, TipoFlujo.COMPRA, 1L)
        assertEquals("Solo los clientes registran ingresos y salidas", error)
    }

    @Test
    fun `usuario inexistente devuelve error`() = runBlocking<Unit> {
        val error = repository.registrarMovimiento(999, 1, TipoMovimiento.INGRESO, TipoFlujo.COMPRA, 1L)
        assertEquals("Usuario no encontrado", error)
    }

    @Test
    fun `totalesMovimientos y clientesDentro reflejan los movimientos`() = runBlocking<Unit> {
        val otro = Fixtures.cliente.copy(id = 3, email = "otro@mail.cl")
        db.usuarioDao().insert(otro)

        repository.registrarMovimiento(clienteId, 1, TipoMovimiento.INGRESO, TipoFlujo.COMPRA, 1L)
        repository.registrarMovimiento(otro.id, 2, TipoMovimiento.INGRESO, TipoFlujo.TRANSITO, 2L)
        repository.registrarMovimiento(otro.id, 2, TipoMovimiento.SALIDA, TipoFlujo.TRANSITO, 3L)

        assertEquals(1, repository.clientesDentro().first())

        val totales = repository.totalesMovimientos(0).first()
            .associate { (it.tipoMovimiento to it.motivo) to it.total }
        assertEquals(1, totales[TipoMovimiento.INGRESO to TipoFlujo.COMPRA])
        assertEquals(1, totales[TipoMovimiento.INGRESO to TipoFlujo.TRANSITO])
        assertEquals(1, totales[TipoMovimiento.SALIDA to TipoFlujo.TRANSITO])
    }

    // ---------- flujos (CRUD del personal) ----------

    @Test
    fun `guardarFlujo y eliminarFlujo`() = runBlocking<Unit> {
        repository.guardarFlujo(1, TipoFlujo.COMPRA, RangoEtario.MAYOR_60, 5, "file:///foto.jpg")

        val guardado = repository.flujos(0).first().single()
        assertEquals(5, guardado.cantidad)
        assertEquals("file:///foto.jpg", guardado.fotoUri)
        assertNull(guardado.usuarioId)

        repository.eliminarFlujo(guardado)
        assertTrue(repository.flujos(0).first().isEmpty())
    }

    @Test
    fun `flujos filtra por fecha desde`() = runBlocking<Unit> {
        db.registroFlujoDao().insert(RegistroFlujo(accesoId = 1, fechaHora = 100, tipoFlujo = TipoFlujo.COMPRA, cantidad = 1))
        db.registroFlujoDao().insert(RegistroFlujo(accesoId = 1, fechaHora = 500, tipoFlujo = TipoFlujo.COMPRA, cantidad = 1))

        assertEquals(listOf(500L), repository.flujos(200).first().map { it.fechaHora })
    }

    @Test
    fun `totalesFlujo agrupa por acceso y tipo`() = runBlocking<Unit> {
        val dao = db.registroFlujoDao()
        dao.insert(RegistroFlujo(accesoId = 1, fechaHora = 10, tipoFlujo = TipoFlujo.TRANSITO, cantidad = 4))
        dao.insert(RegistroFlujo(accesoId = 1, fechaHora = 20, tipoFlujo = TipoFlujo.TRANSITO, cantidad = 6))
        dao.insert(RegistroFlujo(accesoId = 1, fechaHora = 20, tipoFlujo = TipoFlujo.COMPRA, cantidad = 3))
        dao.insert(RegistroFlujo(accesoId = 2, fechaHora = 20, tipoFlujo = TipoFlujo.COMPRA, cantidad = 7))

        val totales = repository.totalesFlujo(0).first().associate { (it.accesoId to it.tipoFlujo) to it.total }
        assertEquals(10, totales[1 to TipoFlujo.TRANSITO])
        assertEquals(3, totales[1 to TipoFlujo.COMPRA])
        assertEquals(7, totales[2 to TipoFlujo.COMPRA])
    }

    @Test
    fun `segmentacion solo cuenta TRANSITO y 0 significa todos los accesos`() = runBlocking<Unit> {
        val dao = db.registroFlujoDao()
        dao.insert(RegistroFlujo(accesoId = 1, fechaHora = 10, tipoFlujo = TipoFlujo.TRANSITO, rangoEtario = RangoEtario.MENOR_18, cantidad = 2))
        dao.insert(RegistroFlujo(accesoId = 2, fechaHora = 10, tipoFlujo = TipoFlujo.TRANSITO, rangoEtario = RangoEtario.MENOR_18, cantidad = 3))
        dao.insert(RegistroFlujo(accesoId = 2, fechaHora = 10, tipoFlujo = TipoFlujo.COMPRA, rangoEtario = RangoEtario.MENOR_18, cantidad = 50))

        val todos = repository.segmentacion(0, 0).first().associate { it.rangoEtario to it.total }
        assertEquals(mapOf(RangoEtario.MENOR_18 to 5), todos)

        val acceso2 = repository.segmentacion(2, 0).first().associate { it.rangoEtario to it.total }
        assertEquals(mapOf(RangoEtario.MENOR_18 to 3), acceso2)
    }

    // ---------- datos ficticios ----------

    @Test
    fun `cargarInitializer regenera los ficticios y conserva los registros de clientes`() = runBlocking<Unit> {
        // Los datos ficticios usan accesos 1..4
        db.accesoDao().insertAcceso(Acceso(3, "Acceso 3", "Tienda vecina"))
        db.accesoDao().insertAcceso(Acceso(4, "Acceso 4", "Estacionamiento"))
        repository.registrarMovimiento(clienteId, 1, TipoMovimiento.INGRESO, TipoFlujo.COMPRA, 1L)

        repository.cargarInitializer()
        val ficticios = db.registroConteoDao().contarFicticios()
        assertTrue(ficticios > 0)
        assertEquals(ficticios + 1, db.registroConteoDao().contar())

        // Regenerar no duplica
        repository.cargarInitializer()
        assertEquals(ficticios, db.registroConteoDao().contarFicticios())
        assertEquals(ficticios + 1, db.registroConteoDao().contar())
    }

    @Test
    fun `cargarSiEstaVacio no toca la base si ya hay datos ficticios`() = runBlocking<Unit> {
        db.registroConteoDao().insert(RegistroConteo(accesoId = 1, fechaHora = 1L, cantidad = 10))

        repository.cargarSiEstaVacio()

        assertEquals(1, db.registroConteoDao().contar())
    }

    // ---------- API (Render) ----------

    @Test
    fun `sincronizarAccesos inserta nuevos y actualiza existentes sin borrar sus registros`() = runBlocking<Unit> {
        repository.registrarMovimiento(clienteId, 1, TipoMovimiento.INGRESO, TipoFlujo.COMPRA, 1L)
        coEvery { api.listarAccesos() } returns Response.success(
            listOf(Acceso(1, "Entrada renombrada", "Mall"), Acceso(5, "Acceso 5", "Nuevo"))
        )

        repository.sincronizarAccesos()

        val accesos = repository.accesos().first().associateBy { it.id }
        assertEquals(setOf(1, 2, 5), accesos.keys)
        assertEquals("Entrada renombrada", accesos.getValue(1).nombreAcceso)
        // REPLACE habría borrado en cascada; IGNORE + UPDATE conserva el historial
        assertEquals(1, repository.historialCliente(clienteId).first().size)
    }

    @Test
    fun `sincronizarAccesos sin conexion mantiene los accesos locales`() = runBlocking<Unit> {
        coEvery { api.listarAccesos() } throws IOException("sin red")

        repository.sincronizarAccesos()

        assertEquals(listOf(1, 2), repository.accesos().first().map { it.id })
    }

    @Test
    fun `enviarMovimientoAlServidor envia el DTO correcto`() = runBlocking<Unit> {
        val enviado = slot<MovimientoRemoto>()
        coEvery { api.crearMovimiento(capture(enviado)) } answers { Response.success(enviado.captured.copy(id = 99)) }

        repository.enviarMovimientoAlServidor(clienteId, 2, TipoMovimiento.SALIDA, TipoFlujo.TRANSITO, 1234L)

        assertEquals(
            MovimientoRemoto(null, clienteId, 2, TipoMovimiento.SALIDA, TipoFlujo.TRANSITO, 1234L),
            enviado.captured
        )
    }

    @Test
    fun `enviarMovimientoAlServidor no propaga errores de red`() = runBlocking<Unit> {
        coEvery { api.crearMovimiento(any()) } throws IOException("timeout")

        repository.enviarMovimientoAlServidor(clienteId, 1, TipoMovimiento.INGRESO, TipoFlujo.COMPRA, 1L)

        coVerify(exactly = 1) { api.crearMovimiento(any()) }
    }

    @Test
    fun `historialCliente ordena del mas reciente al mas antiguo`() = runBlocking<Unit> {
        val dao = db.movimientoClienteDao()
        dao.insert(MovimientoCliente(usuarioId = clienteId, accesoId = 1, tipoMovimiento = TipoMovimiento.INGRESO, motivo = TipoFlujo.COMPRA, fechaHora = 10))
        dao.insert(MovimientoCliente(usuarioId = clienteId, accesoId = 1, tipoMovimiento = TipoMovimiento.SALIDA, motivo = TipoFlujo.COMPRA, fechaHora = 20))

        assertEquals(listOf(20L, 10L), repository.historialCliente(clienteId).first().map { it.fechaHora })
    }
}
