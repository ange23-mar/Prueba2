package com.example.viewmodels

import com.example.repository.models.MovimientoCliente
import com.example.repository.models.RangoEtario
import com.example.repository.models.TipoFlujo
import com.example.repository.models.TipoMovimiento
import com.example.testutil.Fixtures
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Propiedades calculadas de los estados de UI (sin ViewModel ni Android). */
class UiStateTest {

    // ---------- ResumenAcceso ----------

    @Test
    fun `ResumenAcceso suma transito, compra y sin clasificar`() {
        val r = ResumenAcceso(Fixtures.acceso1, transito = 60, compra = 30, sinClasificar = 10)
        assertEquals(100, r.total)
        assertEquals(0.6f, r.porcentajeTransito, 0.0001f)
    }

    @Test
    fun `ResumenAcceso sin datos tiene porcentaje cero`() {
        val r = ResumenAcceso(Fixtures.acceso1, 0, 0, 0)
        assertEquals(0, r.total)
        assertEquals(0f, r.porcentajeTransito, 0f)
    }

    // ---------- ResumenClientes ----------

    @Test
    fun `ResumenClientes suma ingresos de ambos motivos`() {
        val r = ResumenClientes(ingresosTransito = 4, ingresosCompra = 6, salidas = 3, dentroAhora = 7)
        assertEquals(10, r.ingresos)
    }

    // ---------- MovimientoUiState ----------

    private fun mov(tipo: TipoMovimiento, fecha: Long) = MovimientoCliente(
        usuarioId = 2, accesoId = 1, tipoMovimiento = tipo, motivo = TipoFlujo.COMPRA, fechaHora = fecha
    )

    @Test
    fun `MovimientoUiState sin historial esta fuera`() {
        val s = MovimientoUiState()
        assertNull(s.ultimo)
        assertFalse(s.dentro)
    }

    @Test
    fun `MovimientoUiState esta dentro si el ultimo movimiento es INGRESO`() {
        val s = MovimientoUiState(historial = listOf(mov(TipoMovimiento.INGRESO, 2), mov(TipoMovimiento.SALIDA, 1)))
        assertEquals(TipoMovimiento.INGRESO, s.ultimo?.tipoMovimiento)
        assertTrue(s.dentro)
    }

    @Test
    fun `MovimientoUiState esta fuera si el ultimo movimiento es SALIDA`() {
        val s = MovimientoUiState(historial = listOf(mov(TipoMovimiento.SALIDA, 2), mov(TipoMovimiento.INGRESO, 1)))
        assertFalse(s.dentro)
    }

    // ---------- SegmentacionUiState ----------

    @Test
    fun `SegmentacionUiState sin transito no tiene rango predominante`() {
        val s = SegmentacionUiState(
            totalTransito = 0,
            filas = RangoEtario.entries.map { FilaSegmento(it, 0, 0f) }
        )
        assertNull(s.predominante)
    }

    @Test
    fun `SegmentacionUiState elige el rango con mas personas`() {
        val s = SegmentacionUiState(
            totalTransito = 40,
            filas = listOf(
                FilaSegmento(RangoEtario.MENOR_18, 10, 0.25f),
                FilaSegmento(RangoEtario.ADULTO_18_29, 30, 0.75f)
            )
        )
        assertEquals(RangoEtario.ADULTO_18_29, s.predominante?.rango)
    }

    // ---------- Valores por defecto ----------

    @Test
    fun `estados iniciales`() {
        assertEquals(Periodo.TREINTA_DIAS, DashboardUiState().periodo)
        assertEquals(Periodo.TREINTA_DIAS, SegmentacionUiState().periodo)
        assertEquals(0, SegmentacionUiState().accesoId) // 0 = todos los accesos
        val login = LoginUiState()
        assertFalse(login.isLoading)
        assertNull(login.loggedUser)
        assertNull(login.error)
    }
}
