package com.example.viewmodels

import com.example.repository.data.UsuarioRepository
import com.example.testutil.Fixtures
import com.example.testutil.ViewModelTestBase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockkConstructor
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class LoginViewModelTest : ViewModelTestBase() {

    private lateinit var viewModel: LoginViewModel

    @Before
    fun setUp() {
        mockkConstructor(UsuarioRepository::class)
        viewModel = LoginViewModel(application)
    }

    @Test
    fun `campos vacios muestran error sin consultar el repositorio`() {
        viewModel.onEmailChange("  ")
        viewModel.login()

        assertEquals("Ingrese email y contraseña", viewModel.uiState.value.error)
        coVerify(exactly = 0) { anyConstructed<UsuarioRepository>().login(any(), any()) }
    }

    @Test
    fun `escribir limpia el error anterior`() {
        viewModel.login()
        viewModel.onEmailChange("a")
        assertNull(viewModel.uiState.value.error)

        viewModel.login()
        viewModel.onPasswordChange("b")
        assertNull(viewModel.uiState.value.error)
    }

    @Test
    fun `login exitoso normaliza el email y guarda el usuario`() = runTest {
        coEvery { anyConstructed<UsuarioRepository>().login("admin@rinconsur.cl", "admin123") } returns Fixtures.admin

        viewModel.onEmailChange("  Admin@RinconSur.CL ")
        viewModel.onPasswordChange("admin123")
        viewModel.login()
        assertTrue(viewModel.uiState.value.isLoading) // se muestra el indicador mientras espera

        val estado = viewModel.uiState.first { !it.isLoading }

        assertEquals(Fixtures.admin, estado.loggedUser)
        assertEquals("", estado.password) // no se deja la contraseña en memoria
        assertNull(estado.error)
    }

    @Test
    fun `credenciales invalidas muestran error`() = runTest {
        coEvery { anyConstructed<UsuarioRepository>().login(any(), any()) } returns null

        viewModel.onEmailChange("x@mail.cl")
        viewModel.onPasswordChange("mala")
        viewModel.login()

        val estado = viewModel.uiState.first { !it.isLoading }
        assertEquals("Credenciales inválidas", estado.error)
        assertNull(estado.loggedUser)
        assertEquals("mala", estado.password)
    }

    @Test
    fun `logout reinicia el estado`() = runTest {
        coEvery { anyConstructed<UsuarioRepository>().login(any(), any()) } returns Fixtures.cliente
        viewModel.onEmailChange(Fixtures.cliente.email)
        viewModel.onPasswordChange(Fixtures.cliente.password)
        viewModel.login()
        viewModel.uiState.first { it.loggedUser != null }

        viewModel.logout()

        assertEquals(LoginUiState(), viewModel.uiState.value)
        assertFalse(viewModel.uiState.value.isLoading)
    }
}
