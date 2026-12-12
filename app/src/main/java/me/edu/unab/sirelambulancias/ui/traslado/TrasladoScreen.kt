package me.edu.unab.sirelambulancias.ui.traslado

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import me.edu.unab.sirelambulancias.CrueApp
import me.edu.unab.sirelambulancias.data.local.EstadoRemision
import me.edu.unab.sirelambulancias.ui.AppViewModelProvider
import me.edu.unab.sirelambulancias.ui.components.Celda
import me.edu.unab.sirelambulancias.ui.components.Columna
import me.edu.unab.sirelambulancias.ui.components.CrueTopBar
import me.edu.unab.sirelambulancias.ui.components.EstadoBadge
import me.edu.unab.sirelambulancias.ui.components.FilaEncabezado
import me.edu.unab.sirelambulancias.ui.components.InfoBanner
import me.edu.unab.sirelambulancias.ui.components.RouteMap
import me.edu.unab.sirelambulancias.ui.components.TablaScrollbarHorizontal
import me.edu.unab.sirelambulancias.ui.components.TextoMono
import me.edu.unab.sirelambulancias.ui.components.tarjetaBorde
import me.edu.unab.sirelambulancias.util.Formatos

private val COLUMNAS_TRASLADO = listOf(
    Columna("Fecha/Hora Salida", 190.dp),
    Columna("Fecha/Hora Llegada", 190.dp),
    Columna("Tiempo Recorrido (min)", 190.dp),
    Columna("Distancia Recorrida (km)", 200.dp),
    Columna("Acciones", 230.dp),
)

@Composable
fun TrasladoRoute(
    onVolver: () -> Unit,
    onTerminado: (remisionId: Int) -> Unit,
    viewModel: TrasladoViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val permisoLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { resultado ->
        if (resultado.values.any { it }) viewModel.onPermisoConcedido() else viewModel.onPermisoDenegado()
    }

    LaunchedEffect(Unit) {
        val locationClient = (context.applicationContext as CrueApp).container.locationClient
        if (locationClient.tienePermiso()) {
            viewModel.onPermisoConcedido()
        } else {
            permisoLauncher.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION),
            )
        }
    }

    LaunchedEffect(state.finalizado) {
        if (state.finalizado) onTerminado(viewModel.remisionId)
    }

    TrasladoScreen(
        remisionId = viewModel.remisionId,
        state = state,
        onVolver = onVolver,
        onTerminar = viewModel::terminarRecorrido,
        onReintentar = viewModel::reintentar,
    )
}

@Composable
fun TrasladoScreen(
    remisionId: Int,
    state: TrasladoUiState,
    onVolver: () -> Unit,
    onTerminar: () -> Unit,
    onReintentar: () -> Unit,
) {
    var mostrarConfirmacion by rememberSaveable { mutableStateOf(false) }
    val remision = state.remision
    val traslado = state.traslado

    Scaffold(
        topBar = {
            CrueTopBar(
                titulo = "Traslado en Curso — Remisión #$remisionId",
                subtitulo = "Paciente: ${remision?.paciente.orEmpty()} • Destino: ${remision?.institucionAcepta.orEmpty()}",
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver al buzón de remisiones")
                    }
                },
                actions = {
                    EstadoBadge(
                        remision?.estado ?: EstadoRemision.EN_CURSO,
                        Modifier.padding(end = 12.dp),
                    )
                },
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (state.iniciando || state.terminando) {
                LinearProgressIndicator(Modifier.fillMaxWidth())
            }

            state.error?.let { error ->
                InfoBanner(
                    texto = error,
                    icono = Icons.Filled.ErrorOutline,
                    contenedor = MaterialTheme.colorScheme.errorContainer,
                    contenido = MaterialTheme.colorScheme.onErrorContainer,
                )
                if (traslado == null) {
                    OutlinedButton(onClick = onReintentar) { Text("Reintentar captura del Punto A") }
                }
            }

            // Geoposicionamiento A y B
            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                maxItemsInEachRow = 2,
            ) {
                TarjetaCoordenada(
                    modifier = Modifier.weight(1f),
                    icono = Icons.Filled.MyLocation,
                    titulo = "Geoposicionamiento Punto A (Ubicación inicial)",
                    valor = traslado?.puntoA?.texto() ?: if (state.iniciando) "Capturando ubicación…" else "Pendiente",
                    estado = if (traslado != null) "Capturado al salir" else "Pendiente",
                    activo = traslado != null,
                )
                TarjetaCoordenada(
                    modifier = Modifier.weight(1f),
                    icono = Icons.Filled.LocationOn,
                    titulo = "Geoposicionamiento Punto B (Ubicación final)",
                    valor = traslado?.puntoB?.texto() ?: "Capturando al llegar…",
                    estado = if (traslado?.puntoB != null) "Capturado al llegar" else "Pendiente",
                    activo = traslado?.puntoB != null,
                )
            }

            // 2.1 Buzón del traslado actual
            val scrollHorizontalTraslado = rememberScrollState()
            Text("Registro del traslado actual", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            Column(Modifier.fillMaxWidth().tarjetaBorde()) {
                if (scrollHorizontalTraslado.maxValue > 0) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            "← Desliza horizontalmente para ver todas las columnas →",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                        )
                        TablaScrollbarHorizontal(scrollState = scrollHorizontalTraslado)
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
                Column(Modifier.fillMaxWidth().horizontalScroll(scrollHorizontalTraslado)) {
                    FilaEncabezado(COLUMNAS_TRASLADO)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val c = COLUMNAS_TRASLADO
                        Celda(c[0].ancho) { TextoMono(traslado?.let { Formatos.fechaHora(it.fechaHoraSalida) } ?: "—") }
                        Celda(c[1].ancho) {
                            TextoMono(
                                traslado?.fechaHoraLlegada?.let(Formatos::fechaHora) ?: "En curso…",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Celda(c[2].ancho) { TextoMono(state.tiempoMin?.let(Formatos::minutos) ?: "—") }
                        Celda(c[3].ancho) { TextoMono(state.distanciaKm?.let(Formatos::km) ?: "—") }
                        Celda(c[4].ancho) {
                            Button(
                                onClick = { mostrarConfirmacion = true },
                                enabled = traslado != null && !traslado.terminado && !state.terminando,
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.error,
                                    contentColor = MaterialTheme.colorScheme.onError,
                                ),
                                contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
                            ) {
                                if (state.terminando) {
                                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onError)
                                } else {
                                    Icon(Icons.Filled.Flag, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                                Text("Terminar recorrido", Modifier.padding(start = 6.dp), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // 2.2 Mapa del recorrido
            Column(Modifier.fillMaxWidth().tarjetaBorde()) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Filled.Map, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Mapa de recorrido en tiempo real (Punto A → Punto B)",
                        style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                RouteMap(
                    ruta = state.ruta,
                    puntoA = traslado?.puntoA,
                    puntoB = traslado?.puntoB,
                    posicionActual = state.ruta.lastOrNull(),
                    etiquetaDestino = remision?.institucionAcepta ?: "Punto B (Destino)",
                    modifier = Modifier.fillMaxWidth().height(320.dp),
                )
            }
        }
    }

    // 2.3 Confirmación
    if (mostrarConfirmacion) {
        AlertDialog(
            onDismissRequest = { mostrarConfirmacion = false },
            icon = { Icon(Icons.Filled.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = { Text("¿Está seguro de terminar el recorrido?") },
            text = {
                Text(
                    "Al confirmar, se guardará la fecha/hora de llegada y el punto B en ROOM, se calcularán los " +
                        "minutos y kilómetros recorridos, se enviará una copia a Firebase y regresará al buzón " +
                        "con estado \"Terminada\".",
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        mostrarConfirmacion = false
                        onTerminar()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                ) { Text("Sí, terminar recorrido") }
            },
            dismissButton = {
                TextButton(onClick = { mostrarConfirmacion = false }) { Text("No, continuar") }
            },
        )
    }
}

@Composable
private fun TarjetaCoordenada(
    icono: ImageVector,
    titulo: String,
    valor: String,
    estado: String,
    activo: Boolean,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier.tarjetaBorde().padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val (fondo, tinte) = if (activo) {
            MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainer to MaterialTheme.colorScheme.onSurfaceVariant
        }
        Box(Modifier.size(40.dp).background(fondo, CircleShape), contentAlignment = Alignment.Center) {
            Icon(icono, contentDescription = null, tint = tinte, modifier = Modifier.size(20.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(titulo, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            TextoMono(valor)
            Text(estado, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
