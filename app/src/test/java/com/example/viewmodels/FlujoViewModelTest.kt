package com.example.viewmodels

import com.example.Retrofit.RegistroFlujoRemoto
import com.example.repository.data.ConteoRepository
import com.example.repository.models.RangoEtario
import com.example.repository.models.RegistroFlujo
import com.example.repository.models.TipoFlujo
import com.example.testutil.Fixtures
import com.example.testutil.ViewModelTestBase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockkConstructor
import io.mockk.runs
import io.mockk.slot
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import retrofit2.Response
import java.io.IOException

class FlujoViewModelTest : ViewModelTestBase() {

    private lateinit var viewModel: FlujoViewModel

    private val registro = RegistroFlujo(
        id = 3, accesoId = 1, fechaHora = 100, tipoFlujo = TipoFlujo.COMPRA,
        rangoEtario = RangoEtario.ADULTO_18_29, cantidad = 10
    )

    private val mensajeCantidad = "Ingrese una cantidad entera entre 1 y ${Validaciones.MAX_CANTIDAD}"

    @Before
    fun setUp() {
        mockkConstructor(ConteoRepository::class)
        every { anyConstructed<ConteoRepository>().accesos() } returns flowOf(listOf(Fixtures.acceso1))
        every { anyConstructed<ConteoRepository>().flujos(any()) } returns flowOf(listOf(registro))
        coEvery { anyConstructed<ConteoRepository>().guardarFlujo(any(), any(), any(), any(), any()) } just runs
        coEvery { anyConstructed<ConteoRepository>().eliminarFlujo(any()) } just runs
        viewModel = FlujoViewModel(application)
    }

    @Test
    fun `expone accesos y flujos de los ultimos 30 dias`() = runTest {
        assertEquals(listOf(Fixtures.acceso1), viewModel.accesos.first { it.isNotEmpty() })
        assertEquals(listOf(registro), viewModel.flujos.first { it.isNotEmpty() })
        coVerify { anyConstructed<ConteoRepository>().flujos(Periodo.TREINTA_DIAS.desdeMillis()) }
    }

    @Test
    fun `guardar sin acceso devuelve error`() {
        assertEquals("Seleccione un acceso", viewModel.guardar(null, TipoFlujo.COMPRA, RangoEtario.SIN_DATO, "5", null))
        coVerify(exactly = 0) { anyConstructed<ConteoRepository>().guardarFlujo(any(), any(), any(), any(), any()) }
    }

    @Test
    fun `guardar con cantidad invalida devuelve error`() {
        listOf("", "abc", "0", "-1", "2.5", "100001").forEach { texto ->
            assertEquals(
                "cantidad '$texto'",
                mensajeCantidad,
                viewModel.guardar(1, TipoFlujo.COMPRA, RangoEtario.SIN_DATO, texto, null)
            )
        }
        coVerify(exactly = 0) { anyConstructed<ConteoRepository>().guardarFlujo(any(), any(), any(), any(), any()) }
    }

    @Test
    fun `guardar valido guarda en Room y envia al servidor sin foto ni usuario`() {
        val enviado = slot<RegistroFlujoRemoto>()
        coEvery { api.crearFlujo(capture(enviado)) } returns Response.success(registro)

        val error = viewModel.guardar(1, TipoFlujo.TRANSITO, RangoEtario.MAYOR_60, " 12 ", "file:///foto.jpg")

        assertNull(error)
        coVerify(timeout = 2_000) {
            anyConstructed<ConteoRepository>().guardarFlujo(1, TipoFlujo.TRANSITO, RangoEtario.MAYOR_60, 12, "file:///foto.jpg")
        }
        coVerify(timeout = 2_000) { api.crearFlujo(any()) }
        with(enviado.captured) {
            assertEquals(1, accesoId)
            assertEquals(TipoFlujo.TRANSITO, tipoFlujo)
            assertEquals(RangoEtario.MAYOR_60, rangoEtario)
            assertEquals(12, cantidad)
            assertNull(fotoUri)   // la ruta local no sirve en el servidor
            assertNull(usuarioId) // lo registra el personal
        }
    }

    @Test
    fun `si el servidor falla el registro igual queda guardado localmente`() {
        coEvery { api.crearFlujo(any()) } throws IOException("sin red")

        assertNull(viewModel.guardar(1, TipoFlujo.COMPRA, RangoEtario.SIN_DATO, "3", null))

        coVerify(timeout = 2_000) {
            anyConstructed<ConteoRepository>().guardarFlujo(1, TipoFlujo.COMPRA, RangoEtario.SIN_DATO, 3, null)
        }
    }

    @Test
    fun `eliminar borra el registro localmente`() {
        viewModel.eliminar(registro)

        coVerify(timeout = 2_000) { anyConstructed<ConteoRepository>().eliminarFlujo(registro) }
        coVerify(exactly = 0) { api.eliminarFlujo(any()) }
    }
}
