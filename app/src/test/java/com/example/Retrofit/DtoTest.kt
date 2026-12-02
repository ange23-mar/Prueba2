package com.example.Retrofit

import com.example.repository.models.RangoEtario
import com.example.repository.models.RolUsuario
import com.example.repository.models.TipoFlujo
import com.example.repository.models.TipoMovimiento
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DtoTest {

    private val remoto = UsuarioRemoto(
        id = 15,
        nombre = "Ana",
        email = "ana@mail.cl",
        rol = RolUsuario.CLIENTE,
        tipoCliente = TipoFlujo.TRANSITO,
        rangoEtario = RangoEtario.ADULTO_18_29,
        fotoPerfilUri = "https://servidor/foto.jpg"
    )

    @Test
    fun `aLocal conserva el id del servidor y agrega la contrasena`() {
        val local = remoto.aLocal("secreta")

        assertEquals(15, local.id)
        assertEquals("Ana", local.nombre)
        assertEquals("ana@mail.cl", local.email)
        assertEquals("secreta", local.password)
        assertEquals(RolUsuario.CLIENTE, local.rol)
        assertEquals(TipoFlujo.TRANSITO, local.tipoCliente)
        assertEquals(RangoEtario.ADULTO_18_29, local.rangoEtario)
        assertEquals("https://servidor/foto.jpg", local.fotoPerfilUri)
    }

    @Test
    fun `aLocal prefiere la foto local cuando existe`() {
        val local = remoto.aLocal("x", fotoLocal = "file:///data/foto.jpg")
        assertEquals("file:///data/foto.jpg", local.fotoPerfilUri)
    }

    @Test
    fun `aLocal usa SIN_DATO cuando el servidor no envia rango etario`() {
        val local = remoto.copy(rangoEtario = null).aLocal("x")
        assertEquals(RangoEtario.SIN_DATO, local.rangoEtario)
    }

    @Test
    fun `MovimientoRemoto por defecto no envia id ni fecha`() {
        val mov = MovimientoRemoto(
            usuarioId = 1,
            accesoId = 2,
            tipoMovimiento = TipoMovimiento.INGRESO,
            motivo = TipoFlujo.COMPRA
        )
        assertNull(mov.id)
        assertNull(mov.fechaHora)
    }

    @Test
    fun `RegistroFlujoRemoto por defecto no envia foto ni usuario`() {
        val flujo = RegistroFlujoRemoto(
            accesoId = 1,
            fechaHora = 0L,
            tipoFlujo = TipoFlujo.TRANSITO,
            rangoEtario = RangoEtario.SIN_DATO,
            cantidad = 3
        )
        assertNull(flujo.fotoUri)
        assertNull(flujo.usuarioId)
    }
}
