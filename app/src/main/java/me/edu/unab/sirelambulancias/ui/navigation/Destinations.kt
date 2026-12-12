package me.edu.unab.sirelambulancias.ui.navigation

import me.edu.unab.sirelambulancias.ui.traslado.TrasladoViewModel

/** Destinos y rutas de la Navegación de la aplicación. */
object Destinations {
    const val RUTA_BUZON = "buzon"
    const val RUTA_TRASLADO = "traslado/{${TrasladoViewModel.ARG_REMISION_ID}}"
    const val KEY_MENSAJE = "mensaje_buzon"

    fun crearRutaTraslado(remisionId: Int): String = "traslado/$remisionId"
}
