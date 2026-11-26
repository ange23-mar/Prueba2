package com.example

import android.os.Bundle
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
                val respuesta = RetrofitClient.instance.obtenerUsuario("Usuarios")
                if (respuesta.isSuccessful) {
                    val usuario = respuesta.body()
                    // Usa los datos del usuario aquí
                }
            } catch (e: Exception) {
                // Manejo de errores de red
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