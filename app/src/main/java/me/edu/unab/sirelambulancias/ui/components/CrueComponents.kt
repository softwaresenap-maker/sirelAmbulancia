package me.edu.unab.sirelambulancias.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import me.edu.unab.sirelambulancias.data.local.EstadoRemision
import me.edu.unab.sirelambulancias.ui.theme.CrueOnSuccessContainer
import me.edu.unab.sirelambulancias.ui.theme.CrueOnWarningContainer
import me.edu.unab.sirelambulancias.ui.theme.CrueSuccess
import me.edu.unab.sirelambulancias.ui.theme.CrueSuccessContainer
import me.edu.unab.sirelambulancias.ui.theme.CrueWarning
import me.edu.unab.sirelambulancias.ui.theme.CrueWarningContainer

/** Barra superior institucional con fondo primario. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CrueTopBar(
    titulo: String,
    subtitulo: String,
    navigationIcon: @Composable () -> Unit = {
        Box(
            Modifier
                .padding(start = 12.dp, end = 4.dp)
                .size(40.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Filled.LocalHospital, contentDescription = null)
        }
    },
    actions: @Composable RowScope.() -> Unit = {},
) {
    TopAppBar(
        title = {
            Column {
                Text(titulo, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitulo, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f),
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        },
        navigationIcon = navigationIcon,
        actions = actions,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.primary,
            titleContentColor = MaterialTheme.colorScheme.onPrimary,
            navigationIconContentColor = MaterialTheme.colorScheme.onPrimary,
            actionIconContentColor = MaterialTheme.colorScheme.onPrimary,
        ),
    )
}

/** Badge de estado de la remisión: "Por Iniciar" (ámbar), "En Curso" (azul), "Terminada" (verde). */
@Composable
fun EstadoBadge(estado: String, modifier: Modifier = Modifier) {
    val (fondo, texto, punto) = when (estado) {
        EstadoRemision.TERMINADA -> Triple(CrueSuccessContainer, CrueOnSuccessContainer, CrueSuccess)
        EstadoRemision.EN_CURSO -> Triple(
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer,
            MaterialTheme.colorScheme.primaryContainer,
        )
        else -> Triple(CrueWarningContainer, CrueOnWarningContainer, CrueWarning)
    }
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(fondo)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(punto))
        Text(estado, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = texto)
    }
}

/** Banner informativo descartable. */
@Composable
fun InfoBanner(
    texto: String,
    icono: ImageVector,
    contenedor: Color,
    contenido: Color,
    modifier: Modifier = Modifier,
    onCerrar: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(contenedor)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
            .padding(start = 16.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(icono, contentDescription = null, tint = contenido, modifier = Modifier.size(20.dp))
        Text(texto, style = MaterialTheme.typography.bodyMedium, color = contenido, modifier = Modifier.weight(1f)
            .padding(vertical = 6.dp))
        if (onCerrar != null) {
            IconButton(onClick = onCerrar) {
                Icon(Icons.Filled.Close, contentDescription = "Cerrar aviso", tint = contenido)
            }
        }
    }
}

// ---------- Tabla ("buzón") ----------

data class Columna(val titulo: String, val ancho: Dp)

fun List<Columna>.anchoTotal(): Dp = fold(0.dp) { acc, c -> acc + c.ancho }

@Composable
fun FilaEncabezado(columnas: List<Columna>) {
    Row(
        Modifier
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(vertical = 10.dp),
    ) {
        columnas.forEach { col ->
            Text(
                col.titulo.uppercase(),
                modifier = Modifier.width(col.ancho).padding(horizontal = 16.dp),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Celda de tabla con ancho fijo. */
@Composable
fun Celda(ancho: Dp, content: @Composable () -> Unit) {
    Box(Modifier.width(ancho).padding(horizontal = 16.dp, vertical = 14.dp)) { content() }
}

/** Texto tabular (monoespaciado) para fechas, minutos y kilómetros. */
@Composable
fun TextoMono(texto: String, color: Color = MaterialTheme.colorScheme.onSurface, negrita: Boolean = false) {
    Text(
        texto,
        fontFamily = FontFamily.Monospace,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = if (negrita) FontWeight.SemiBold else FontWeight.Medium,
        color = color,
    )
}

/** Contenedor con borde redondeado usado por las tablas y el mapa. */
@Composable
fun Modifier.tarjetaBorde(): Modifier {
    val borde = MaterialTheme.colorScheme.outlineVariant
    val fondo = MaterialTheme.colorScheme.surfaceContainerLowest
    return this
        .clip(RoundedCornerShape(12.dp))
        .border(1.dp, borde, RoundedCornerShape(12.dp))
        .background(fondo)
}

/** Indicador visual de scrollbar horizontal para tablas anchas. */
@Composable
fun TablaScrollbarHorizontal(
    scrollState: androidx.compose.foundation.ScrollState,
    modifier: Modifier = Modifier,
) {
    if (scrollState.maxValue > 0) {
        val proporcion = (scrollState.value.toFloat() / scrollState.maxValue.toFloat()).coerceIn(0f, 1f)
        Box(
            modifier = modifier
                .padding(vertical = 4.dp)
                .size(width = 120.dp, height = 6.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        ) {
            Box(
                Modifier
                    .size(width = 36.dp, height = 6.dp)
                    .align(Alignment.CenterStart)
                    .offset(x = (proporcion * 84).dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
            )
        }
    }
}
