package me.edu.unab.sirelambulancias.ui.buzon

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import me.edu.unab.sirelambulancias.data.local.EstadoRemision
import me.edu.unab.sirelambulancias.data.local.RemisionEntity
import me.edu.unab.sirelambulancias.ui.AppViewModelProvider
import me.edu.unab.sirelambulancias.ui.components.Celda
import me.edu.unab.sirelambulancias.ui.components.Columna
import me.edu.unab.sirelambulancias.ui.components.CrueTopBar
import me.edu.unab.sirelambulancias.ui.components.EstadoBadge
import me.edu.unab.sirelambulancias.ui.components.FilaEncabezado
import me.edu.unab.sirelambulancias.ui.components.InfoBanner
import me.edu.unab.sirelambulancias.ui.components.TablaScrollbarHorizontal
import me.edu.unab.sirelambulancias.ui.components.TextoMono
import me.edu.unab.sirelambulancias.ui.components.anchoTotal
import me.edu.unab.sirelambulancias.ui.components.tarjetaBorde
import me.edu.unab.sirelambulancias.ui.theme.SirelAmbulanciasTheme

private val COLUMNAS_BUZON = listOf(
    Columna("N Remi", 96.dp),
    Columna("Fecha/Hora", 190.dp),
    Columna("Paciente", 230.dp),
    Columna("Institución Acepta", 230.dp),
    Columna("Estado", 150.dp),
    Columna("Acciones", 420.dp),
)

@Composable
fun BuzonRoute(
    onIniciarTraslado: (Int) -> Unit,
    mensajeExterno: String?,
    onMensajeExternoConsumido: () -> Unit,
    viewModel: BuzonViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(mensajeExterno) {
        if (mensajeExterno != null) {
            viewModel.mostrarMensaje(mensajeExterno)
            onMensajeExternoConsumido()
        }
    }

    BuzonScreen(
        state = state,
        onSincronizar = viewModel::sincronizar,
        onCerrarMensaje = viewModel::cerrarMensaje,
        onIniciarTraslado = onIniciarTraslado,
        onVerDetalle = viewModel::abrirDetalle,
    )

    state.detalle?.let { DetalleTrasladoDialog(item = it, onCerrar = viewModel::cerrarDetalle) }
}

@Composable
fun BuzonScreen(
    state: BuzonUiState,
    onSincronizar: () -> Unit,
    onCerrarMensaje: () -> Unit,
    onIniciarTraslado: (Int) -> Unit,
    onVerDetalle: (Int) -> Unit,
) {
    Scaffold(
        topBar = {
            CrueTopBar(
                titulo = "CRUE Córdoba",
                subtitulo = "Centro Regulador de Urgencias y Emergencias — Módulo de Traslados",
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            EncabezadoBuzon(total = state.items.size, sincronizando = state.sincronizando, onSincronizar = onSincronizar)

            state.mensaje?.let { msg ->
                InfoBanner(
                    texto = msg,
                    icono = if (state.esError) Icons.Filled.ErrorOutline else Icons.Filled.Storage,
                    contenedor = if (state.esError) MaterialTheme.colorScheme.errorContainer
                    else MaterialTheme.colorScheme.secondaryContainer,
                    contenido = if (state.esError) MaterialTheme.colorScheme.onErrorContainer
                    else MaterialTheme.colorScheme.onSecondaryContainer,
                    onCerrar = onCerrarMensaje,
                )
            }

            TablaRemisiones(
                items = state.items,
                cargando = state.sincronizando,
                onIniciarTraslado = onIniciarTraslado,
                onVerDetalle = onVerDetalle,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun EncabezadoBuzon(total: Int, sincronizando: Boolean, onSincronizar: () -> Unit) {
    FlowRow(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.padding(end = 16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Buzón de Remisiones", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
                Box(
                    Modifier
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.secondaryContainer)
                        .padding(horizontal = 10.dp, vertical = 2.dp),
                ) {
                    Text("$total", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer)
                }
            }
            Text(
                "Remisiones sincronizadas desde la API externa y almacenadas en la tabla temporal ROOM.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        OutlinedButton(
            onClick = onSincronizar,
            enabled = !sincronizando,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            if (sincronizando) {
                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
            } else {
                Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
            }
            Text("Sincronizar API", Modifier.padding(start = 8.dp), fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun TablaRemisiones(
    items: List<RemisionItem>,
    cargando: Boolean,
    onIniciarTraslado: (Int) -> Unit,
    onVerDetalle: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val anchoTabla = COLUMNAS_BUZON.anchoTotal()
    val scrollHorizontalState = rememberScrollState()

    Column(modifier = modifier.fillMaxWidth().tarjetaBorde()) {
        if (scrollHorizontalState.maxValue > 0) {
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
                TablaScrollbarHorizontal(scrollState = scrollHorizontalState)
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }

        Box(Modifier.weight(1f).fillMaxWidth()) {
            Column(
                Modifier
                    .fillMaxHeight()
                    .horizontalScroll(scrollHorizontalState),
            ) {
                FilaEncabezado(COLUMNAS_BUZON)
                HorizontalDivider(Modifier.width(anchoTabla), color = MaterialTheme.colorScheme.outlineVariant)
                if (items.isEmpty()) {
                    Box(Modifier.width(anchoTabla).padding(32.dp)) {
                        Text(
                            if (cargando) "Consultando la API externa…" else "No hay remisiones en la tabla temporal ROOM.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    LazyColumn(Modifier.width(anchoTabla).weight(1f), contentPadding = PaddingValues(bottom = 8.dp)) {
                        items(items, key = { it.remision.id }) { item ->
                            FilaRemision(item.remision, onIniciarTraslado, onVerDetalle)
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilaRemision(
    remision: RemisionEntity,
    onIniciarTraslado: (Int) -> Unit,
    onVerDetalle: (Int) -> Unit,
) {
    val c = COLUMNAS_BUZON
    Row(verticalAlignment = Alignment.CenterVertically) {
        Celda(c[0].ancho) { TextoMono("${remision.id}", color = MaterialTheme.colorScheme.primary, negrita = true) }
        Celda(c[1].ancho) { TextoMono(remision.fechaRemi) }
        Celda(c[2].ancho) { Text(remision.paciente, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold) }
        Celda(c[3].ancho) { Text(remision.institucionAcepta, style = MaterialTheme.typography.bodyMedium) }
        Celda(c[4].ancho) { EstadoBadge(remision.estado) }
        Celda(c[5].ancho) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val terminada = remision.estado == EstadoRemision.TERMINADA
                Button(
                    onClick = { onIniciarTraslado(remision.id) },
                    enabled = !terminada,
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
                ) {
                    Icon(Icons.Filled.LocalShipping, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(
                        if (remision.estado == EstadoRemision.EN_CURSO) "Continuar traslado" else "Iniciar traslado",
                        Modifier.padding(start = 6.dp),
                        fontWeight = FontWeight.Bold,
                    )
                }
                OutlinedButton(
                    onClick = { onVerDetalle(remision.id) },
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Text("Ver detalle traslado", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 900, heightDp = 600)
@Composable
private fun BuzonScreenPreview() {
    val ejemplo = listOf(
        RemisionEntity(123, "2026-12-11 14:30:00", "Juan Carlos", "Pérez Gómez",
            "HOSP SAN JERONIMO DE MONTERIA", "Hospital San Jerónimo"),
        RemisionEntity(122, "2026-12-11 11:20:00", "Ana Lucía", "Madera Cogollo",
            "ESE CAMU", "Hospital San Jerónimo", EstadoRemision.TERMINADA),
    ).map { RemisionItem(it, null) }
    SirelAmbulanciasTheme {
        BuzonScreen(
            state = BuzonUiState(items = ejemplo, mensaje = "4 registros guardados en tabla temporal ROOM."),
            onSincronizar = {}, onCerrarMensaje = {}, onIniciarTraslado = {}, onVerDetalle = {},
        )
    }
}
