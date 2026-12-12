package me.edu.unab.sirelambulancias.ui.buzon

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import me.edu.unab.sirelambulancias.data.CrueRepository
import me.edu.unab.sirelambulancias.data.local.RemisionEntity
import me.edu.unab.sirelambulancias.data.local.TrasladoEntity
import me.edu.unab.sirelambulancias.util.Formatos

data class RemisionItem(val remision: RemisionEntity, val traslado: TrasladoEntity?)

data class BuzonUiState(
    val items: List<RemisionItem> = emptyList(),
    val sincronizando: Boolean = false,
    val mensaje: String? = null,
    val esError: Boolean = false,
    val detalle: RemisionItem? = null,
)

private data class Extras(
    val sincronizando: Boolean = false,
    val mensaje: String? = null,
    val esError: Boolean = false,
    val detalleId: Int? = null,
)

class BuzonViewModel(private val repository: CrueRepository) : ViewModel() {

    private val extras = MutableStateFlow(Extras())

    val uiState: StateFlow<BuzonUiState> = combine(
        repository.remisiones,
        repository.traslados,
        extras,
    ) { remisiones, traslados, ex ->
        val porRemision = traslados.associateBy { it.remisionId }
        val items = remisiones.map { RemisionItem(it, porRemision[it.id]) }
        BuzonUiState(
            items = items,
            sincronizando = ex.sincronizando,
            mensaje = ex.mensaje,
            esError = ex.esError,
            detalle = ex.detalleId?.let { id -> items.firstOrNull { it.remision.id == id } },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BuzonUiState())

    init {
        sincronizar()
    }

    fun sincronizar() {
        if (extras.value.sincronizando) return
        extras.update { it.copy(sincronizando = true) }
        viewModelScope.launch {
            val resultado = runCatching { repository.sincronizarRemisiones() }
            extras.update { ex ->
                resultado.fold(
                    onSuccess = { total ->
                        ex.copy(
                            sincronizando = false,
                            esError = false,
                            mensaje = "Última consulta API externa: ${Formatos.fechaHora(System.currentTimeMillis())}" +
                                " — $total registros guardados en tabla temporal ROOM.",
                        )
                    },
                    onFailure = { e ->
                        ex.copy(
                            sincronizando = false,
                            esError = true,
                            mensaje = "No se pudo consultar la API externa (${e.message ?: e.javaClass.simpleName})." +
                                " Se muestran los datos guardados en ROOM.",
                        )
                    },
                )
            }
        }
    }

    fun mostrarMensaje(mensaje: String) = extras.update { it.copy(mensaje = mensaje, esError = false) }
    fun cerrarMensaje() = extras.update { it.copy(mensaje = null) }
    fun abrirDetalle(remisionId: Int) = extras.update { it.copy(detalleId = remisionId) }
    fun cerrarDetalle() = extras.update { it.copy(detalleId = null) }
}
