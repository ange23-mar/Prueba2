package com.example.viewmodels

import com.example.repository.data.ConteoRepository
import com.example.repository.models.MovimientoCliente
import com.example.repository.models.TipoFlujo
import com.example.repository.models.TipoMovimiento
import com.example.testutil.Fixtures
import com.example.testutil.ViewModelTestBase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockkConstructor
import io.mockk.runs
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class MovimientoViewModelTest : ViewModelTestBase() {

    private lateinit var viewModel: MovimientoViewModel

    @Before
    fun setUp() {
        mockkConstructor(ConteoRepository::class)
        every { anyConstructed<ConteoRepository>().accesos() } returns flowOf(listOf(Fixtures.acceso1, Fixtures.acceso2))
        every { anyConstructed<ConteoRepository>().historialCliente(any()) } returns flowOf(emptyList())
        coEvery { anyConstructed<ConteoRepository>().sincronizarAccesos() } just runs
        coEvery { anyConstructed<ConteoRepository>().enviarMovimientoAlServidor(any(), any(), any(), any(), any()) } just runs
        viewModel = MovimientoViewModel(application)
    }

    private suspend fun avisoActual() = viewModel.uiState.first { it.aviso != null && !it.procesando }.aviso!!

    @Test
    fun `al crearse sincroniza los accesos con el servidor`() {
        coVerify(timeout = 2_000) { anyConstructed<ConteoRepository>().sincronizarAccesos() }
    }

    @Test
    fun `expone los accesos del repositorio`() = runTest {
        val estado = viewModel.uiState.first { it.accesos.isNotEmpty() }
        assertEquals(listOf(1, 2), estado.accesos.map { it.id })
    }

    @Test
    fun `sin sesion no se puede registrar`() = runTest {
        viewModel.registrar(TipoMovimiento.INGRESO, 1, TipoFlujo.COMPRA)

        assertEquals(Aviso("Sesión no válida", true), avisoActual())
        coVerify(exactly = 0) { anyConstructed<ConteoRepository>().registrarMovimiento(any(), any(), any(), any(), any()) }
    }

    @Test
    fun `exige seleccionar acceso`() = runTest {
        viewModel.setUsuario(Fixtures.cliente.id)
        viewModel.registrar(TipoMovimiento.INGRESO, null, TipoFlujo.COMPRA)

        assertEquals(Aviso("Seleccione el acceso", true), avisoActual())
    }

    @Test
    fun `exige seleccionar motivo`() = runTest {
        viewModel.setUsuario(Fixtures.cliente.id)
        viewModel.registrar(TipoMovimiento.INGRESO, 1, null)

        assertEquals(Aviso("Seleccione el motivo: Solo transita o Compra", true), avisoActual())
    }

    @Test
    fun `registro exitoso muestra confirmacion y se envia al servidor`() = runTest {
        coEvery { anyConstructed<ConteoRepository>().registrarMovimiento(2, 1, TipoMovimiento.INGRESO, TipoFlujo.COMPRA, any()) } returns null

        viewModel.setUsuario(Fixtures.cliente.id)
        viewModel.registrar(TipoMovimiento.INGRESO, 1, TipoFlujo.COMPRA)

        assertEquals(Aviso("Ingreso registrado · Compra", false), avisoActual())
        coVerify(timeout = 2_000) {
            anyConstructed<ConteoRepository>().enviarMovimientoAlServidor(2, 1, TipoMovimiento.INGRESO, TipoFlujo.COMPRA, any())
        }
    }

    @Test
    fun `error del repositorio se muestra y no se envia al servidor`() = runTest {
        val error = "Ya tienes un ingreso abierto. Marca tu salida primero."
        coEvery { anyConstructed<ConteoRepository>().registrarMovimiento(any(), any(), any(), any(), any()) } returns error

        viewModel.setUsuario(Fixtures.cliente.id)
        viewModel.registrar(TipoMovimiento.INGRESO, 1, TipoFlujo.TRANSITO)

        assertEquals(Aviso(error, true), avisoActual())
        coVerify(exactly = 0) { anyConstructed<ConteoRepository>().enviarMovimientoAlServidor(any(), any(), any(), any(), any()) }
    }

    @Test
    fun `el historial del usuario define si esta dentro`() = runTest {
        val ingreso = MovimientoCliente(
            id = 1, usuarioId = 2, accesoId = 1,
            tipoMovimiento = TipoMovimiento.INGRESO, motivo = TipoFlujo.COMPRA, fechaHora = 10
        )
        every { anyConstructed<ConteoRepository>().historialCliente(2) } returns flowOf(listOf(ingreso))

        viewModel.setUsuario(2)

        val estado = viewModel.uiState.first { it.historial.isNotEmpty() }
        assertTrue(estado.dentro)
        assertEquals(ingreso, estado.ultimo)
    }

    @Test
    fun `cerrar sesion vacia el historial`() = runTest {
        every { anyConstructed<ConteoRepository>().historialCliente(2) } returns flowOf(
            listOf(MovimientoCliente(1, 2, 1, TipoMovimiento.INGRESO, TipoFlujo.COMPRA, 10))
        )
        viewModel.setUsuario(2)
        viewModel.uiState.first { it.historial.isNotEmpty() }

        viewModel.setUsuario(null)

        val estado = viewModel.uiState.first { it.historial.isEmpty() }
        assertFalse(estado.dentro)
    }

    @Test
    fun `cerrarAviso y setUsuario limpian el aviso`() = runTest {
        viewModel.registrar(TipoMovimiento.INGRESO, 1, TipoFlujo.COMPRA)
        avisoActual()

        viewModel.cerrarAviso()
        assertNull(viewModel.uiState.first { it.aviso == null }.aviso)

        viewModel.registrar(TipoMovimiento.INGRESO, 1, TipoFlujo.COMPRA)
        avisoActual()
        viewModel.setUsuario(5)
        assertNull(viewModel.uiState.first { it.aviso == null }.aviso)
    }
}
