package com.example.viewmodels

import com.example.repository.data.ConteoRepository
import com.example.repository.models.TipoFlujo
import com.example.repository.models.TipoMovimiento
import com.example.repository.models.TotalAcceso
import com.example.repository.models.TotalAccesoTipo
import com.example.repository.models.TotalMovimiento
import com.example.testutil.Fixtures
import com.example.testutil.ViewModelTestBase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockkConstructor
import io.mockk.runs
import io.mockk.verify
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class DashboardViewModelTest : ViewModelTestBase() {

    private lateinit var viewModel: DashboardViewModel

    @Before
    fun setUp() {
        mockkConstructor(ConteoRepository::class)
        every { anyConstructed<ConteoRepository>().accesos() } returns
            flowOf(listOf(Fixtures.acceso1, Fixtures.acceso2))
        every { anyConstructed<ConteoRepository>().totalesConteo(any()) } returns
            flowOf(listOf(TotalAcceso(1, 100), TotalAcceso(2, 10)))
        every { anyConstructed<ConteoRepository>().totalesFlujo(any()) } returns flowOf(
            listOf(
                TotalAccesoTipo(1, TipoFlujo.TRANSITO, 60),
                TotalAccesoTipo(1, TipoFlujo.COMPRA, 30),
                TotalAccesoTipo(2, TipoFlujo.TRANSITO, 8),
                TotalAccesoTipo(2, TipoFlujo.COMPRA, 5)
            )
        )
        every { anyConstructed<ConteoRepository>().totalesMovimientos(any()) } returns flowOf(
            listOf(
                TotalMovimiento(TipoMovimiento.INGRESO, TipoFlujo.TRANSITO, 3),
                TotalMovimiento(TipoMovimiento.INGRESO, TipoFlujo.COMPRA, 2),
                TotalMovimiento(TipoMovimiento.SALIDA, TipoFlujo.TRANSITO, 1),
                TotalMovimiento(TipoMovimiento.SALIDA, TipoFlujo.COMPRA, 1)
            )
        )
        every { anyConstructed<ConteoRepository>().clientesDentro() } returns flowOf(3)
        coEvery { anyConstructed<ConteoRepository>().sincronizarAccesos() } just runs
        coEvery { anyConstructed<ConteoRepository>().cargarSiEstaVacio() } just runs
        coEvery { anyConstructed<ConteoRepository>().cargarInitializer() } just runs

        viewModel = DashboardViewModel(application)
    }

    @Test
    fun `al abrirse sincroniza accesos y genera datos si no hay`() {
        coVerify(timeout = 2_000) { anyConstructed<ConteoRepository>().sincronizarAccesos() }
        coVerify(timeout = 2_000) { anyConstructed<ConteoRepository>().cargarSiEstaVacio() }
    }

    @Test
    fun `calcula transito, compra y sin clasificar por acceso`() = runTest {
        val estado = viewModel.uiState.first { it.resumen.isNotEmpty() }

        val acceso1 = estado.resumen.first { it.acceso.id == 1 }
        assertEquals(60, acceso1.transito)
        assertEquals(30, acceso1.compra)
        assertEquals(10, acceso1.sinClasificar) // 100 contados - 90 clasificados
        assertEquals(100, acceso1.total)
    }

    @Test
    fun `sin clasificar nunca es negativo`() = runTest {
        val estado = viewModel.uiState.first { it.resumen.isNotEmpty() }

        val acceso2 = estado.resumen.first { it.acceso.id == 2 }
        assertEquals(0, acceso2.sinClasificar) // 10 contados - 13 clasificados -> 0
        assertEquals(13, acceso2.total)
    }

    @Test
    fun `un acceso sin registros aparece en cero`() = runTest {
        every { anyConstructed<ConteoRepository>().totalesConteo(any()) } returns flowOf(emptyList())
        every { anyConstructed<ConteoRepository>().totalesFlujo(any()) } returns flowOf(emptyList())
        val vm = DashboardViewModel(application)

        val estado = vm.uiState.first { it.resumen.isNotEmpty() }
        estado.resumen.forEach { assertEquals(0, it.total) }
    }

    @Test
    fun `resume los movimientos de clientes`() = runTest {
        val clientes = viewModel.uiState.first { it.resumen.isNotEmpty() }.clientes

        assertEquals(3, clientes.ingresosTransito)
        assertEquals(2, clientes.ingresosCompra)
        assertEquals(5, clientes.ingresos)
        assertEquals(2, clientes.salidas) // suma ambos motivos
        assertEquals(3, clientes.dentroAhora)
    }

    @Test
    fun `cambiar periodo vuelve a consultar con la nueva fecha`() = runTest {
        viewModel.uiState.first { it.resumen.isNotEmpty() }

        viewModel.cambiarPeriodo(Periodo.TODOS)

        assertEquals(Periodo.TODOS, viewModel.uiState.first { it.periodo == Periodo.TODOS }.periodo)
        verify { anyConstructed<ConteoRepository>().totalesConteo(0L) }
        verify { anyConstructed<ConteoRepository>().totalesFlujo(0L) }
        verify { anyConstructed<ConteoRepository>().totalesMovimientos(0L) }
    }

    @Test
    fun `cargarDatosEjemplo regenera y muestra un mensaje`() = runTest {
        viewModel.cargarDatosEjemplo()

        val estado = viewModel.uiState.first { it.mensaje != null && !it.ocupado }
        assertEquals(
            "Datos de ejemplo regenerados (30 días). Se conservaron los registros de clientes.",
            estado.mensaje
        )
        coVerify { anyConstructed<ConteoRepository>().cargarInitializer() }

        viewModel.cerrarMensaje()
        val cerrado = viewModel.uiState.first { it.mensaje == null }
        assertNull(cerrado.mensaje)
        assertFalse(cerrado.ocupado)
    }
}
