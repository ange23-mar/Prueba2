package com.example.viewmodels

import com.example.repository.data.ConteoRepository
import com.example.repository.models.RangoEtario
import com.example.repository.models.TotalRango
import com.example.testutil.Fixtures
import com.example.testutil.ViewModelTestBase
import io.mockk.every
import io.mockk.mockkConstructor
import io.mockk.verify
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class SegmentacionViewModelTest : ViewModelTestBase() {

    @Before
    fun setUp() {
        mockkConstructor(ConteoRepository::class)
        every { anyConstructed<ConteoRepository>().accesos() } returns flowOf(listOf(Fixtures.acceso1, Fixtures.acceso2))
        every { anyConstructed<ConteoRepository>().segmentacion(any(), any()) } returns flowOf(
            listOf(TotalRango(RangoEtario.ADULTO_18_29, 30), TotalRango(RangoEtario.MENOR_18, 10))
        )
    }

    @Test
    fun `lista todos los rangos con su porcentaje`() = runTest {
        val estado = SegmentacionViewModel(application).uiState.first { it.totalTransito > 0 }

        assertEquals(40, estado.totalTransito)
        assertEquals(RangoEtario.entries, estado.filas.map { it.rango }) // incluye los rangos en 0
        val porRango = estado.filas.associateBy { it.rango }
        assertEquals(30, porRango.getValue(RangoEtario.ADULTO_18_29).total)
        assertEquals(0.75f, porRango.getValue(RangoEtario.ADULTO_18_29).porcentaje, 0.0001f)
        assertEquals(0.25f, porRango.getValue(RangoEtario.MENOR_18).porcentaje, 0.0001f)
        assertEquals(0, porRango.getValue(RangoEtario.MAYOR_60).total)
        assertEquals(1f, estado.filas.sumOf { it.porcentaje.toDouble() }.toFloat(), 0.0001f)
        assertEquals(RangoEtario.ADULTO_18_29, estado.predominante?.rango)
    }

    @Test
    fun `sin datos no hay rango predominante`() = runTest {
        every { anyConstructed<ConteoRepository>().segmentacion(any(), any()) } returns flowOf(emptyList())

        val estado = SegmentacionViewModel(application).uiState.first { it.filas.isNotEmpty() }

        assertEquals(0, estado.totalTransito)
        assertTrue(estado.filas.all { it.total == 0 && it.porcentaje == 0f })
        assertNull(estado.predominante)
    }

    @Test
    fun `por defecto consulta todos los accesos en 30 dias`() = runTest {
        val vm = SegmentacionViewModel(application)
        val estado = vm.uiState.first { it.totalTransito > 0 }

        assertEquals(0, estado.accesoId)
        assertEquals(Periodo.TREINTA_DIAS, estado.periodo)
        assertEquals(2, estado.accesos.size)
        verify { anyConstructed<ConteoRepository>().segmentacion(0, Periodo.TREINTA_DIAS.desdeMillis()) }
    }

    @Test
    fun `seleccionar acceso y periodo vuelve a consultar`() = runTest {
        val vm = SegmentacionViewModel(application)
        vm.uiState.first { it.totalTransito > 0 }

        vm.seleccionarAcceso(2)
        vm.cambiarPeriodo(Periodo.TODOS)

        val estado = vm.uiState.first { it.accesoId == 2 && it.periodo == Periodo.TODOS }
        assertEquals(2, estado.accesoId)
        verify { anyConstructed<ConteoRepository>().segmentacion(2, 0L) }
    }
}
