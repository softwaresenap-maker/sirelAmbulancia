package me.edu.unab.sirelambulancias.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import me.edu.unab.sirelambulancias.ui.buzon.BuzonRoute
import me.edu.unab.sirelambulancias.ui.navigation.Destinations.KEY_MENSAJE
import me.edu.unab.sirelambulancias.ui.navigation.Destinations.RUTA_BUZON
import me.edu.unab.sirelambulancias.ui.navigation.Destinations.RUTA_TRASLADO
import me.edu.unab.sirelambulancias.ui.navigation.Destinations.crearRutaTraslado
import me.edu.unab.sirelambulancias.ui.traslado.TrasladoRoute
import me.edu.unab.sirelambulancias.ui.traslado.TrasladoViewModel

@Composable
fun CrueNavHost() {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = RUTA_BUZON) {
        // PANTALLA UNO: buzón de remisiones (tabla Room + API)
        composable(RUTA_BUZON) { entry ->
            val mensaje by entry.savedStateHandle.getStateFlow<String?>(KEY_MENSAJE, null)
                .collectAsStateWithLifecycle()
            BuzonRoute(
                onIniciarTraslado = { id -> navController.navigate(crearRutaTraslado(id)) },
                mensajeExterno = mensaje,
                onMensajeExternoConsumido = { entry.savedStateHandle[KEY_MENSAJE] = null },
            )
        }

        // PANTALLA DOS: traslado en curso (Room + GPS + Firebase)
        composable(
            RUTA_TRASLADO,
            arguments = listOf(navArgument(TrasladoViewModel.ARG_REMISION_ID) { type = NavType.IntType }),
        ) {
            TrasladoRoute(
                onVolver = { navController.popBackStack() },
                onTerminado = { id ->
                    navController.previousBackStackEntry?.savedStateHandle?.set(
                        KEY_MENSAJE,
                        "Recorrido de la remisión #$id terminado. Datos actualizados en ROOM, estado \"Terminada\" " +
                            "y copia respaldada en Firebase.",
                    )
                    navController.popBackStack(RUTA_BUZON, inclusive = false)
                },
            )
        }
    }
}
