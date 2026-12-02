package com.example.repository.data

import com.example.repository.models.TipoFlujo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class DatosInicialesTest {

    private val zona = ZoneId.systemDefault()

    /** Mañana a medianoche: todas las lecturas de hoy (13:00 y 19:00) ya ocurrieron. */
    private val finDeHoy = LocalDate.now(zona).plusDays(1).atStartOfDay(zona).toInstant().toEpochMilli()

    @Test
    fun `genera 2 lecturas por dia en cada uno de los 4 accesos`() {
        val (conteos, _) = DatosIniciales.generar(dias = 30, ahora = finDeHoy)

        assertEquals(30 * 2 * 4, conteos.size)
        assertEquals(setOf(1, 2, 3, 4), conteos.map { it.accesoId }.toSet())
    }

    @Test
    fun `los flujos de cada lectura suman exactamente el conteo`() {
        val (conteos, flujos) = DatosIniciales.generar(dias = 30, ahora = finDeHoy)
        val flujosPorLectura = flujos.groupBy { it.accesoId to it.fechaHora }

        conteos.forEach { conteo ->
            val suma = flujosPorLectura[conteo.accesoId to conteo.fechaHora].orEmpty().sumOf { it.cantidad }
            assertEquals("acceso ${conteo.accesoId} @ ${conteo.fechaHora}", conteo.cantidad, suma)
        }
    }

    @Test
    fun `todos los registros son ficticios y con cantidades positivas`() {
        val (conteos, flujos) = DatosIniciales.generar(dias = 30, ahora = finDeHoy)

        assertTrue(conteos.all { it.usuarioId == null && it.cantidad > 0 && it.id == 0L })
        assertTrue(flujos.all { it.usuarioId == null && it.cantidad > 0 && it.fotoUri == null })
    }

    @Test
    fun `es determinista gracias a la semilla fija`() {
        val primera = DatosIniciales.generar(dias = 10, ahora = finDeHoy)
        val segunda = DatosIniciales.generar(dias = 10, ahora = finDeHoy)
        assertEquals(primera, segunda)
    }

    @Test
    fun `no genera lecturas en el futuro`() {
        // "ahora" = hoy a las 12:00 -> las lecturas de hoy (13:00 y 19:00) aún no ocurren
        val mediodia = LocalDate.now(zona).atTime(12, 0).atZone(zona).toInstant().toEpochMilli()
        val (conteos, flujos) = DatosIniciales.generar(dias = 3, ahora = mediodia)

        assertTrue(conteos.all { it.fechaHora <= mediodia })
        assertTrue(flujos.all { it.fechaHora <= mediodia })
        assertEquals(2 * 2 * 4, conteos.size) // solo los 2 días anteriores
    }

    @Test
    fun `cero dias no genera datos`() {
        val (conteos, flujos) = DatosIniciales.generar(dias = 0, ahora = finDeHoy)
        assertTrue(conteos.isEmpty())
        assertTrue(flujos.isEmpty())
    }

    @Test
    fun `respeta la proporcion de transito definida por acceso`() {
        val (_, flujos) = DatosIniciales.generar(dias = 30, ahora = finDeHoy)
        val esperado = mapOf(1 to 0.62, 2 to 0.55, 3 to 0.72, 4 to 0.40)

        esperado.forEach { (accesoId, porcentaje) ->
            val delAcceso = flujos.filter { it.accesoId == accesoId }
            val transito = delAcceso.filter { it.tipoFlujo == TipoFlujo.TRANSITO }.sumOf { it.cantidad }
            val ratio = transito.toDouble() / delAcceso.sumOf { it.cantidad }
            assertEquals("acceso $accesoId", porcentaje, ratio, 0.01)
        }
    }

    @Test
    fun `el acceso 1 tiene mas ingresos que el estacionamiento`() {
        val (conteos, _) = DatosIniciales.generar(dias = 30, ahora = finDeHoy)
        val total1 = conteos.filter { it.accesoId == 1 }.sumOf { it.cantidad }
        val total4 = conteos.filter { it.accesoId == 4 }.sumOf { it.cantidad }
        assertTrue(total1 > total4)
    }
}
