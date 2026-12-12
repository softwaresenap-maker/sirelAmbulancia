package me.edu.unab.sirelambulancias.ui.buzon

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import me.edu.unab.sirelambulancias.ui.components.Celda
import me.edu.unab.sirelambulancias.ui.components.Columna
import me.edu.unab.sirelambulancias.ui.components.FilaEncabezado
import me.edu.unab.sirelambulancias.ui.components.RouteMap
import me.edu.unab.sirelambulancias.ui.components.TextoMono
import me.edu.unab.sirelambulancias.ui.components.tarjetaBorde
import me.edu.unab.sirelambulancias.util.Formatos
import me.edu.unab.sirelambulancias.util.Geo

private val COLUMNAS_DETALLE = listOf(
    Columna("Institución Destino", 230.dp),
    Columna("Fecha/Hora Salida", 190.dp),
    Columna("Fecha/Hora Llegada", 190.dp),
    Columna("Tiempo Recorrido", 160.dp),
    Columna("Distancia Recorrida", 180.dp),
)

/** Modal "Ver detalle traslado": resumen en tabla + mapa del recorrido A → B. */
@Composable
fun DetalleTrasladoDialog(item: RemisionItem, onCerrar: () -> Unit) {
    val remision = item.remision
    val traslado = item.traslado
    val ruta = traslado?.puntosRuta.orEmpty()

    val salida = traslado?.let { Formatos.fechaHora(it.fechaHoraSalida) } ?: "Pendiente de inicio"
    val llegada = when {
        traslado == null -> "Pendiente"
        traslado.fechaHoraLlegada == null -> "En curso…"
        else -> Formatos.fechaHora(traslado.fechaHoraLlegada)
    }
    val tiempo = traslado?.tiempoRecorridoMin?.let(Formatos::minutos) ?: if (traslado == null) "0 min" else "En curso"
    val distancia = Formatos.km(traslado?.distanciaRecorridaKm ?: Geo.distanciaRutaKm(ruta))

    Dialog(onDismissRequest = onCerrar, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.94f).padding(vertical = 24.dp),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            tonalElevation = 6.dp,
        ) {
            Column {
                // Encabezado
                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .padding(start = 24.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(Modifier.weight(1f).padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Detalle del traslado — Remisión #${remision.id}",
                            style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                        Text("Paciente: ${remision.paciente}. Resumen registrado en ROOM y trazado de ruta desde punto A hasta punto B.",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = onCerrar) { Icon(Icons.Filled.Close, contentDescription = "Cerrar modal") }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Column(
                    Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(24.dp),
                ) {
                    // 3.1 Tabla resumen
                    Column(Modifier.fillMaxWidth().tarjetaBorde().horizontalScroll(rememberScrollState())) {
                        FilaEncabezado(COLUMNAS_DETALLE)
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Celda(COLUMNAS_DETALLE[0].ancho) {
                                Text(remision.institucionAcepta, fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.bodyMedium)
                            }
                            Celda(COLUMNAS_DETALLE[1].ancho) { TextoMono(salida) }
                            Celda(COLUMNAS_DETALLE[2].ancho) { TextoMono(llegada) }
                            Celda(COLUMNAS_DETALLE[3].ancho) { TextoMono(tiempo, negrita = true) }
                            Celda(COLUMNAS_DETALLE[4].ancho) { TextoMono(distancia, negrita = true) }
                        }
                    }

                    // 3.2 Mapa del recorrido
                    Column(Modifier.fillMaxWidth().tarjetaBorde()) {
                        FlowRow(
                            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text("Recorrido georreferenciado (Punto A → Punto B)",
                                style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            traslado?.let {
                                TextoMono("A: ${it.puntoA.texto()}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                TextoMono("B: ${it.puntoB?.texto() ?: "Pendiente"}",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        RouteMap(
                            ruta = ruta,
                            puntoA = traslado?.puntoA,
                            puntoB = traslado?.puntoB,
                            posicionActual = if (traslado?.terminado == false) ruta.lastOrNull() else null,
                            etiquetaDestino = remision.institucionAcepta,
                            modifier = Modifier.fillMaxWidth().height(220.dp),
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .padding(horizontal = 24.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.End,
                ) {
                    Button(onClick = onCerrar, shape = RoundedCornerShape(8.dp)) {
                        Text("Cerrar", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
