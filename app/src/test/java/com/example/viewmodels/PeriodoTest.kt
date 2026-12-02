package com.example.viewmodels

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class PeriodoTest {

    private val zona = ZoneId.systemDefault()

    private fun inicioDe(fecha: LocalDate) = fecha.atStartOfDay(zona).toInstant().toEpochMilli()

    @Test
    fun `HOY empieza a medianoche de hoy`() {
        assertEquals(inicioDe(LocalDate.now(zona)), Periodo.HOY.desdeMillis())
    }

    @Test
    fun `SIETE_DIAS incluye hoy y los 6 dias anteriores`() {
        assertEquals(inicioDe(LocalDate.now(zona).minusDays(6)), Periodo.SIETE_DIAS.desdeMillis())
    }

    @Test
    fun `TREINTA_DIAS incluye hoy y los 29 dias anteriores`() {
        assertEquals(inicioDe(LocalDate.now(zona).minusDays(29)), Periodo.TREINTA_DIAS.desdeMillis())
    }

    @Test
    fun `TODOS no filtra por fecha`() {
        assertEquals(0L, Periodo.TODOS.desdeMillis())
    }

    @Test
    fun `los periodos mas largos empiezan antes`() {
        assertTrue(Periodo.TODOS.desdeMillis() < Periodo.TREINTA_DIAS.desdeMillis())
        assertTrue(Periodo.TREINTA_DIAS.desdeMillis() < Periodo.SIETE_DIAS.desdeMillis())
        assertTrue(Periodo.SIETE_DIAS.desdeMillis() < Periodo.HOY.desdeMillis())
        assertTrue(Periodo.HOY.desdeMillis() <= System.currentTimeMillis())
    }

    @Test
    fun `cada periodo tiene su etiqueta`() {
        assertEquals("Hoy", Periodo.HOY.etiqueta)
        assertEquals("7 días", Periodo.SIETE_DIAS.etiqueta)
        assertEquals("30 días", Periodo.TREINTA_DIAS.etiqueta)
        assertEquals("Todo", Periodo.TODOS.etiqueta)
    }
}
