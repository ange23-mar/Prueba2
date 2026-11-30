package com.example.viewmodels

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.Retrofit.RegistroFlujoRemoto
import com.example.Retrofit.RetrofitClient
import com.example.repository.data.AppDatabase
import com.example.repository.data.ConteoRepository
import com.example.repository.models.Acceso
import com.example.repository.models.RangoEtario
import com.example.repository.models.RegistroFlujo
import com.example.repository.models.TipoFlujo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Lista y registro (crear / eliminar) de clasificaciones de flujo hechas por el personal. */
class FlujoViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ConteoRepository(AppDatabase.getDatabase(application))

    val accesos: StateFlow<List<Acceso>> = repository.accesos()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // READ: últimos 30 días, reactivo
    val flujos: StateFlow<List<RegistroFlujo>> =
        repository.flujos(Periodo.TREINTA_DIAS.desdeMillis())
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /**
     * CREATE. Guarda localmente en Room y envía el POST al servidor en Render.
     */
    fun guardar(accesoId: Int?, tipo: TipoFlujo, rango: RangoEtario, cantidadTexto: String, fotoUri: String?): String? {
        if (accesoId == null) return "Seleccione un acceso"
        val cantidad = Validaciones.cantidadValida(cantidadTexto)
            ?: return "Ingrese una cantidad entera entre 1 y ${Validaciones.MAX_CANTIDAD}"

        viewModelScope.launch(Dispatchers.IO) {
            // 1. Guarda localmente en Room (actualiza la UI al instante)
            repository.guardarFlujo(accesoId, tipo, rango, cantidad, fotoUri)

            // 2. Envía el registro al servidor Spring Boot en Render
            try {
                val flujoRemoto = RegistroFlujoRemoto(
                    accesoId = accesoId,
                    fechaHora = System.currentTimeMillis(),
                    tipoFlujo = tipo,
                    rangoEtario = rango,
                    cantidad = cantidad,
                    fotoUri = null,   // la ruta de la foto es del teléfono, no sirve en el servidor
                    usuarioId = null  // lo registra el personal, no un cliente
                )
                val respuesta = RetrofitClient.instance.crearFlujo(flujoRemoto)
                if (respuesta.isSuccessful) {
                    Log.d("API_FLUJOS", "Flujo guardado en Render: ${respuesta.body()}")
                } else {
                    Log.e("API_FLUJOS", "Error Render (${respuesta.code()}): ${respuesta.errorBody()?.string()}")
                }
            } catch (e: Exception) {
                Log.e("API_FLUJOS", "Error de red al enviar flujo: ${e.message}")
            }
        }
        return null
    }

    // DELETE: solo local. El id de Room no coincide con el id del servidor.
    fun eliminar(registro: RegistroFlujo) {
        viewModelScope.launch(Dispatchers.IO) { repository.eliminarFlujo(registro) }
    }
}