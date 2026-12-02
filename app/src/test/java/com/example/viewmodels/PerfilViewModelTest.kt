package com.example.viewmodels

import android.app.Application
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.example.repository.data.UsuarioRepository
import com.example.repository.models.RangoEtario
import com.example.repository.models.TipoFlujo
import com.example.repository.models.Usuario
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

// Robolectric: se necesita un filesDir real y android.net.Uri para probar el borrado de la foto anterior
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PerfilViewModelTest : ViewModelTestBase() {

    private lateinit var app: Application
    private lateinit var viewModel: PerfilViewModel

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        mockkConstructor(UsuarioRepository::class)
        every { anyConstructed<UsuarioRepository>().observar(any()) } returns flowOf(Fixtures.cliente)
        coEvery { anyConstructed<UsuarioRepository>().actualizarFoto(any(), any()) } just runs
        coEvery { anyConstructed<UsuarioRepository>().actualizar(any()) } just runs
        viewModel = PerfilViewModel(app)
    }

    @Test
    fun `sin sesion el usuario es null y no se actualiza nada`() = runTest {
        assertNull(viewModel.usuario.value)

        viewModel.actualizarFoto("file:///x.jpg")
        viewModel.actualizarPerfilCliente(TipoFlujo.COMPRA, RangoEtario.MAYOR_60)

        coVerify(exactly = 0) { anyConstructed<UsuarioRepository>().actualizarFoto(any(), any()) }
        coVerify(exactly = 0) { anyConstructed<UsuarioRepository>().actualizar(any()) }
        assertNull(viewModel.mensaje.value)
    }

    @Test
    fun `al iniciar sesion observa al usuario`() = runTest {
        viewModel.setUsuario(Fixtures.cliente.id)

        assertEquals(Fixtures.cliente, viewModel.usuario.first { it != null })
    }

    @Test
    fun `actualizarFoto guarda la nueva y borra la anterior del almacenamiento interno`() = runTest {
        val anterior = File(app.filesDir, "perfil_viejo.jpg").apply { writeText("x") }
        coEvery { anyConstructed<UsuarioRepository>().obtener(2) } returns
            Fixtures.cliente.copy(fotoPerfilUri = Uri.fromFile(anterior).toString())

        viewModel.setUsuario(2)
        viewModel.actualizarFoto("file:///nueva.jpg")

        assertEquals("Foto de perfil actualizada", viewModel.mensaje.first { it != null })
        coVerify { anyConstructed<UsuarioRepository>().actualizarFoto(2, "file:///nueva.jpg") }
        assertFalse(anterior.exists())
    }

    @Test
    fun `actualizarFoto no borra archivos fuera de la app`() = runTest {
        val externo = File.createTempFile("externo", ".jpg").apply { deleteOnExit() }
        coEvery { anyConstructed<UsuarioRepository>().obtener(2) } returns
            Fixtures.cliente.copy(fotoPerfilUri = Uri.fromFile(externo).toString())

        viewModel.setUsuario(2)
        viewModel.actualizarFoto("file:///nueva.jpg")
        viewModel.mensaje.first { it != null }

        assertTrue(externo.exists())
    }

    @Test
    fun `actualizarPerfilCliente cambia tipo y rango conservando el resto`() = runTest {
        val guardado = slot<Usuario>()
        coEvery { anyConstructed<UsuarioRepository>().obtener(2) } returns Fixtures.cliente
        coEvery { anyConstructed<UsuarioRepository>().actualizar(capture(guardado)) } just runs

        viewModel.setUsuario(2)
        viewModel.actualizarPerfilCliente(TipoFlujo.TRANSITO, RangoEtario.MAYOR_60)

        assertEquals("Perfil actualizado", viewModel.mensaje.first { it != null })
        assertEquals(
            Fixtures.cliente.copy(tipoCliente = TipoFlujo.TRANSITO, rangoEtario = RangoEtario.MAYOR_60),
            guardado.captured
        )

        viewModel.cerrarMensaje()
        assertNull(viewModel.mensaje.value)
    }
}
