package com.example.viewmodels

import android.database.sqlite.SQLiteConstraintException
import androidx.test.core.app.ApplicationProvider
import com.example.repository.data.UsuarioRepository
import com.example.repository.models.RangoEtario
import com.example.repository.models.RolUsuario
import com.example.repository.models.TipoFlujo
import com.example.repository.models.Usuario
import com.example.testutil.ViewModelTestBase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockkConstructor
import io.mockk.slot
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

// Robolectric: el ViewModel captura android.database.sqlite.SQLiteConstraintException
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class UsuarioViewModelTest : ViewModelTestBase() {

    private lateinit var viewModel: UsuarioViewModel
    private var emailRegistrado: String? = null

    @Before
    fun setUp() {
        mockkConstructor(UsuarioRepository::class)
        viewModel = UsuarioViewModel(ApplicationProvider.getApplicationContext())
        emailRegistrado = null
    }

    private fun registrar(
        nombre: String = "Ana Pérez",
        email: String = "ana@mail.cl",
        password: String = "secreta1",
        confirmacion: String = password
    ) = viewModel.registrarCliente(
        nombre, email, password, confirmacion,
        TipoFlujo.COMPRA, RangoEtario.ADULTO_30_44
    ) { emailRegistrado = it }

    private fun assertRechazado(mensaje: String) {
        assertEquals(mensaje, viewModel.message.value)
        assertNull(emailRegistrado)
        coVerify(exactly = 0) { anyConstructed<UsuarioRepository>().registrar(any()) }
    }

    @Test
    fun `nombre con numeros es rechazado`() {
        registrar(nombre = "Ana 2")
        assertRechazado("El nombre solo puede contener letras y un espacio entre palabras")
    }

    @Test
    fun `email invalido es rechazado`() {
        registrar(email = "ana@mail")
        assertRechazado("Ingrese un email válido")
    }

    @Test
    fun `contrasena corta es rechazada`() {
        registrar(password = "123")
        assertRechazado("La contraseña debe tener al menos ${Validaciones.MIN_PASSWORD} caracteres")
    }

    @Test
    fun `contrasenas distintas son rechazadas`() {
        registrar(confirmacion = "otra-clave")
        assertRechazado("Las contraseñas no coinciden")
    }

    @Test
    fun `registro exitoso crea un CLIENTE y avisa con el email normalizado`() = runTest {
        val guardado = slot<Usuario>()
        coEvery { anyConstructed<UsuarioRepository>().registrar(capture(guardado)) } returns 10L

        registrar(nombre = "  Ana Pérez ", email = " Ana@Mail.CL ")
        viewModel.guardando.first { !it }
        val esperado = Usuario(
            nombre = "Ana Pérez",
            email = "ana@mail.cl",
            password = "secreta1",
            rol = RolUsuario.CLIENTE,
            tipoCliente = TipoFlujo.COMPRA,
            rangoEtario = RangoEtario.ADULTO_30_44
        )

        coVerify(timeout = 2_000) { anyConstructed<UsuarioRepository>().registrar(any()) }
        assertEquals(esperado, guardado.captured)
        assertEquals("ana@mail.cl", emailRegistrado)
        assertNull(viewModel.message.value)
    }

    @Test
    fun `email duplicado muestra mensaje y no llama a onSuccess`() = runTest {
        coEvery { anyConstructed<UsuarioRepository>().registrar(any()) } throws SQLiteConstraintException("dup")

        registrar()

        val mensaje = viewModel.message.first { it != null }
        assertEquals("Ya existe una cuenta con el email ana@mail.cl", mensaje)
        assertNull(emailRegistrado)
        viewModel.guardando.first { !it } // el indicador se apaga aunque falle
        assertFalse(viewModel.guardando.value)
    }

    @Test
    fun `clearMessage borra el mensaje`() {
        registrar(email = "malo")
        viewModel.clearMessage()
        assertNull(viewModel.message.value)
    }
}
