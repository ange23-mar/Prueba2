package com.example

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.lifecycle.lifecycleScope
import com.example.Retrofit.RetrofitClient
import com.example.navegations.AppNavigation
import com.example.view.theme.AppTheme
import com.example.viewmodels.DashboardViewModel
import com.example.viewmodels.FlujoViewModel
import com.example.viewmodels.LoginViewModel
import com.example.viewmodels.MovimientoViewModel
import com.example.viewmodels.PerfilViewModel
import com.example.viewmodels.SegmentacionViewModel
import com.example.viewmodels.UsuarioViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val loginViewModel: LoginViewModel by viewModels()
    private val usuarioViewModel: UsuarioViewModel by viewModels()
    private val dashboardViewModel: DashboardViewModel by viewModels()
    private val segmentacionViewModel: SegmentacionViewModel by viewModels()
    private val flujoViewModel: FlujoViewModel by viewModels()
    private val perfilViewModel: PerfilViewModel by viewModels()
    private val movimientoViewModel: MovimientoViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState) // Siempre debe ir en la primera línea
        enableEdgeToEdge()

        lifecycleScope.launch {
            try {
                // 1. Traer TODOS los usuarios (GET /api/usuarios)
                val respuestaLista = RetrofitClient.instance.listarUsuarios()
                if (respuestaLista.isSuccessful) {
                    val listaUsuarios = respuestaLista.body()
                    Log.d("API_TEST", "Lista de usuarios: $listaUsuarios")
                } else {
                    Log.e("API_TEST", "Error al listar usuarios: ${respuestaLista.code()}")
                }

                // 2. Traer UN usuario por su ID numérico (GET /api/usuarios/1)
                val respuestaUno = RetrofitClient.instance.obtenerUsuario(1)
                if (respuestaUno.isSuccessful) {
                    val usuario = respuestaUno.body()
                    Log.d("API_TEST", "Usuario 1: $usuario")
                } else {
                    Log.e("API_TEST", "Usuario 1 no encontrado: ${respuestaUno.code()}")
                }
            } catch (e: Exception) {
                Log.e("API_TEST", "Error de red: ${e.message}")
            }
        }

        setContent {
            AppTheme {
                AppNavigation(
                    loginViewModel = loginViewModel,
                    usuarioViewModel = usuarioViewModel,
                    dashboardViewModel = dashboardViewModel,
                    segmentacionViewModel = segmentacionViewModel,
                    flujoViewModel = flujoViewModel,
                    perfilViewModel = perfilViewModel,
                    movimientoViewModel = movimientoViewModel
                )
            }
        }
    }
}