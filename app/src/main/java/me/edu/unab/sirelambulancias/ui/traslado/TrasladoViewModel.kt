package me.edu.unab.sirelambulancias.ui.traslado

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import me.edu.unab.sirelambulancias.data.CrueRepository
import me.edu.unab.sirelambulancias.data.local.RemisionEntity
import me.edu.unab.sirelambulancias.data.local.TrasladoEntity
import me.edu.unab.sirelambulancias.data.location.LocationClient
import me.edu.unab.sirelambulancias.util.Geo
import me.edu.unab.sirelambulancias.util.GeoPunto

data class TrasladoUiState(
    val remision: RemisionEntity? = null,
    val traslado: TrasladoEntity? = null,
    val ruta: List<GeoPunto> = emptyList(),
    val tiempoMin: Long? = null,
    val distanciaKm: Double? = null,
    val iniciando: Boolean = false,
    val terminando: Boolean = false,
    val error: String? = null,
    val finalizado: Boolean = false,
)

private data class Extras(
    val iniciando: Boolean = false,
    val terminando: Boolean = false,
    val error: String? = null,
    val finalizado: Boolean = false,
)

class TrasladoViewModel(
    savedStateHandle: SavedStateHandle,
    private val repository: CrueRepository,
    private val locationClient: LocationClient,
) : ViewModel() {

    val remisionId: Int = checkNotNull(savedStateHandle[ARG_REMISION_ID])

    private val extras = MutableStateFlow(Extras())
    private val ahora = MutableStateFlow(System.currentTimeMillis())
    private var inicioSolicitado = false
    private var seguimientoJob: Job? = null

    val uiState: StateFlow<TrasladoUiState> = combine(
        repository.observarRemision(remisionId),
        repository.observarTraslado(remisionId),
        ahora,
        extras,
    ) { remision, traslado, now, ex ->
        val ruta = traslado?.puntosRuta.orEmpty()
        TrasladoUiState(
            remision = remision,
            traslado = traslado,
            ruta = ruta,
            // En curso: valores parciales en vivo. Terminado: valores calculados y guardados en ROOM.
            tiempoMin = traslado?.let { it.tiempoRecorridoMin ?: ((now - it.fechaHoraSalida) / 60_000).coerceAtLeast(0) },
            distanciaKm = traslado?.let { it.distanciaRecorridaKm ?: Geo.distanciaRutaKm(ruta) },
            iniciando = ex.iniciando,
            terminando = ex.terminando,
            error = ex.error,
            finalizado = ex.finalizado,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TrasladoUiState())

    init {
        viewModelScope.launch {
            while (isActive) {
                ahora.value = System.currentTimeMillis()
                delay(10_000)
            }
        }
    }

    /** Se llama cuando el permiso de ubicación está concedido: registra el punto A e inicia el seguimiento GPS. */
    fun onPermisoConcedido() {
        if (inicioSolicitado) return
        inicioSolicitado = true
        viewModelScope.launch {
            val existente = repository.obtenerTraslado(remisionId)
            if (existente?.terminado == true) return@launch

            if (existente == null) {
                extras.update { it.copy(iniciando = true, error = null) }
                val puntoA = locationClient.ubicacionActual()
                if (puntoA == null) {
                    inicioSolicitado = false
                    extras.update {
                        it.copy(
                            iniciando = false,
                            error = "No fue posible obtener la ubicación inicial (Punto A). Verifique que el GPS esté activo.",
                        )
                    }
                    return@launch
                }
                repository.iniciarTraslado(remisionId, puntoA)
                extras.update { it.copy(iniciando = false) }
            }
            iniciarSeguimiento()
        }
    }

    fun onPermisoDenegado() {
        extras.update {
            it.copy(error = "Se requiere el permiso de ubicación para capturar el geoposicionamiento del traslado.")
        }
    }

    fun reintentar() {
        extras.update { it.copy(error = null) }
        onPermisoConcedido()
    }

    private fun iniciarSeguimiento() {
        if (seguimientoJob?.isActive == true) return
        seguimientoJob = viewModelScope.launch {
            locationClient.actualizaciones().collect { punto -> repository.registrarPunto(remisionId, punto) }
        }
    }

    /** Captura el punto B, calcula minutos/kilómetros, marca "Terminada" y respalda en Firebase. */
    fun terminarRecorrido() {
        if (extras.value.terminando) return
        extras.update { it.copy(terminando = true, error = null) }
        viewModelScope.launch {
            seguimientoJob?.cancel()
            runCatching {
                val puntoB = locationClient.ubicacionActual()
                repository.terminarTraslado(remisionId, puntoB)
            }.onSuccess {
                extras.update { it.copy(terminando = false, finalizado = true) }
            }.onFailure { e ->
                iniciarSeguimiento()
                extras.update { it.copy(terminando = false, error = "No se pudo terminar el recorrido: ${e.message}") }
            }
        }
    }

    companion object {
        const val ARG_REMISION_ID = "remisionId"
    }
}
